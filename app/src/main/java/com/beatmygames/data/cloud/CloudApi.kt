package com.beatmygames.data.cloud

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class ApiException(val status: Int, message: String) : Exception(message)

class CloudApi(private val session: SessionStore) {

    fun register(username: String, email: String, password: String): JSONObject =
        auth("/auth/register", JSONObject().put("username", username).put("email", email).put("password", password))

    fun login(login: String, password: String): JSONObject =
        auth("/auth/login", JSONObject().put("login", login).put("password", password))

    fun forgotPassword(email: String) {
        request("POST", "/auth/forgot-password", JSONObject().put("email", email), auth = false)
    }

    fun resetPassword(token: String, password: String) {
        request("POST", "/auth/reset-password", JSONObject().put("token", token).put("password", password), auth = false)
    }

    fun logout() {
        val refresh = session.refreshToken ?: return
        runCatching { request("POST", "/auth/logout", JSONObject().put("refreshToken", refresh), auth = false) }
    }

    fun me(): JSONObject = request("GET", "/auth/me", null, auth = true)

    fun updateProfile(username: String, bio: String): JSONObject =
        request("PATCH", "/me", JSONObject().put("username", username).put("bio", bio), auth = true)

    fun deleteAccount() {
        request("DELETE", "/me", null, auth = true)
    }

    fun profile(): JSONObject = request("GET", "/me/profile", null, auth = true)

    fun userByCode(code: String): JSONObject = request("GET", "/users/${code.uppercase()}", null, auth = true)

    fun friendLibrary(code: String): JSONObject = request("GET", "/users/${code.uppercase()}/library", null, auth = true)

    fun friends(): JSONObject = request("GET", "/friends", null, auth = true)

    fun requestFriend(code: String): JSONObject =
        request("POST", "/friends/requests", JSONObject().put("code", code.uppercase()), auth = true)

    fun acceptFriend(requestId: String) {
        request("POST", "/friends/requests/$requestId/accept", JSONObject(), auth = true)
    }

    fun declineFriend(requestId: String) {
        request("POST", "/friends/requests/$requestId/decline", JSONObject(), auth = true)
    }

    fun removeFriend(userId: String) {
        request("DELETE", "/friends/$userId", null, auth = true)
    }

    fun comments(gameId: String): JSONObject = request("GET", "/games/$gameId/comments", null, auth = true)

    fun addComment(gameId: String, body: String, parentId: String?): JSONObject {
        val payload = JSONObject().put("body", body)
        if (!parentId.isNullOrBlank()) payload.put("parentId", parentId)
        return request("POST", "/games/$gameId/comments", payload, auth = true)
    }

    fun deleteComment(commentId: String) {
        request("DELETE", "/comments/$commentId", null, auth = true)
    }

    fun sharedLibraries(): JSONObject = request("GET", "/shared-libraries", null, auth = true)

    fun createSharedLibrary(name: String, friendId: String): JSONObject =
        request("POST", "/shared-libraries", JSONObject().put("name", name).put("friendId", friendId), auth = true)

    fun renameSharedLibrary(id: String, name: String): JSONObject =
        request("PATCH", "/shared-libraries/$id", JSONObject().put("name", name), auth = true)

    fun addSharedMember(id: String, friendId: String): JSONObject =
        request("POST", "/shared-libraries/$id/members", JSONObject().put("friendId", friendId), auth = true)

    fun addSharedGame(id: String, title: String, platform: String, status: String): JSONObject =
        request(
            "POST",
            "/shared-libraries/$id/games",
            JSONObject().put("title", title).put("platform", platform).put("status", status),
            auth = true
        )

    fun updateSharedGame(libraryId: String, gameId: String, payload: JSONObject): JSONObject =
        request("PATCH", "/shared-libraries/$libraryId/games/$gameId", payload, auth = true)

    fun deleteSharedGame(libraryId: String, gameId: String): JSONObject =
        request("DELETE", "/shared-libraries/$libraryId/games/$gameId", null, auth = true)

    fun sharedGame(libraryId: String, gameId: String): JSONObject =
        request("GET", "/shared-libraries/$libraryId/games/$gameId", null, auth = true)

    fun rateSharedGame(libraryId: String, gameId: String, rating: Int, comment: String) {
        request(
            "PUT",
            "/shared-libraries/$libraryId/games/$gameId/rating",
            JSONObject().put("rating", rating).put("comment", comment),
            auth = true
        )
    }

    fun commentSharedGame(libraryId: String, gameId: String, body: String): JSONObject =
        request(
            "POST",
            "/shared-libraries/$libraryId/games/$gameId/comments",
            JSONObject().put("body", body),
            auth = true
        )

    fun deleteSharedComment(commentId: String) {
        request("DELETE", "/shared-comments/$commentId", null, auth = true)
    }

    fun sharedHistory(libraryId: String): JSONObject =
        request("GET", "/shared-libraries/$libraryId/history", null, auth = true)

    fun pullLibrary(): JSONObject = request("GET", "/sync/library", null, auth = true)

    fun pushLibrary(games: JSONArray): JSONObject =
        request("POST", "/sync/library", JSONObject().put("games", games), auth = true)

    fun uploadCover(cloudId: String, file: File): String {
        val response = upload("/sync/library/$cloudId/cover", file, "cover")
        return response.getString("coverUrl")
    }

    fun uploadProfileImage(kind: String, file: File): JSONObject = upload("/me/$kind", file, "file")

    fun absolute(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        return session.baseUrl.trimEnd('/') + path
    }

    private fun auth(path: String, body: JSONObject): JSONObject {
        val response = request("POST", path, body, auth = false)
        session.saveSession(
            response.getString("accessToken"),
            response.getString("refreshToken"),
            response.getJSONObject("user")
        )
        return response
    }

    private fun request(method: String, path: String, body: JSONObject?, auth: Boolean, retry: Boolean = true): JSONObject {
        val connection = open(method, path, auth)
        connection.setRequestProperty("Content-Type", "application/json")
        if (body != null) {
            connection.doOutput = true
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
        }
        return read(connection, retry) { request(method, path, body, auth, retry = false) }
    }

    private fun upload(path: String, file: File, field: String): JSONObject {
        val boundary = "----BeatMyGames${UUID.randomUUID()}"
        val connection = open("POST", path, auth = true)
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        connection.doOutput = true
        connection.outputStream.use { output ->
            val header = "--$boundary\r\nContent-Disposition: form-data; name=\"$field\"; filename=\"${file.name}\"\r\nContent-Type: image/jpeg\r\n\r\n"
            output.write(header.toByteArray())
            file.inputStream().use { it.copyTo(output) }
            output.write("\r\n--$boundary--\r\n".toByteArray())
        }
        return read(connection, true) { upload(path, file, field) }
    }

    private fun open(method: String, path: String, auth: Boolean): HttpURLConnection {
        val connection = URL(session.baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 12_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("Accept", "application/json")
        if (auth) {
            val token = session.accessToken ?: throw ApiException(401, "Faça login para continuar.")
            connection.setRequestProperty("Authorization", "Bearer $token")
        }
        return connection
    }

    private fun read(connection: HttpURLConnection, retry: Boolean, retryCall: () -> JSONObject): JSONObject {
        val code = connection.responseCode
        val text = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()
        if (code == 401 && retry && session.refreshToken != null && !connection.url.path.endsWith("/auth/refresh")) {
            refresh()
            return retryCall()
        }
        if (code !in 200..299) {
            val message = runCatching { JSONObject(text).optString("error") }.getOrNull().orEmpty()
            throw ApiException(code, message.ifBlank { "Não foi possível falar com o servidor." })
        }
        if (text.isBlank()) return JSONObject()
        return JSONObject(text)
    }

    private fun refresh() {
        val refresh = session.refreshToken ?: throw ApiException(401, "Sessão expirada. Entre de novo.")
        val connection = open("POST", "/auth/refresh", auth = false)
        connection.setRequestProperty("Content-Type", "application/json")
        connection.doOutput = true
        connection.outputStream.use {
            it.write(JSONObject().put("refreshToken", refresh).toString().toByteArray())
        }
        val code = connection.responseCode
        val text = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            session.clear()
            throw ApiException(401, "Sessão expirada. Entre de novo.")
        }
        val body = JSONObject(text)
        session.saveSession(body.getString("accessToken"), body.getString("refreshToken"), body.getJSONObject("user"))
    }
}
