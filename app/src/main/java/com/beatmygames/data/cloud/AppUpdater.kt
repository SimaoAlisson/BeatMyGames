package com.beatmygames.data.cloud

import com.beatmygames.BuildConfig
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdate(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val apkPath: String
)

class AppUpdater(private val session: SessionStore) {

    fun check(): AppUpdate? {
        val body = getJson("/app/update") ?: return null
        val versionCode = body.optInt("versionCode")
        if (versionCode <= BuildConfig.VERSION_CODE) return null
        return AppUpdate(
            versionCode = versionCode,
            versionName = body.optString("versionName"),
            notes = body.optString("notes"),
            apkPath = body.optString("apkUrl").ifBlank { "/app/download" }
        )
    }

    fun download(update: AppUpdate, target: File, onProgress: (Int) -> Unit) {
        target.parentFile?.mkdirs()
        val connection = open(update.apkPath)
        connection.connectTimeout = 15_000
        connection.readTimeout = 120_000
        val code = connection.responseCode
        if (code !in 200..299) {
            throw ApiException(code, "Não foi possível baixar a atualização.")
        }
        val total = connection.contentLengthLong.takeIf { it > 0 } ?: -1L
        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                var readTotal = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    readTotal += read
                    if (total > 0) {
                        onProgress(((readTotal * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
        }
        onProgress(100)
        if (target.length() < 1024) {
            target.delete()
            throw ApiException(500, "O arquivo da atualização veio incompleto.")
        }
    }

    private fun getJson(path: String): JSONObject? {
        val connection = open(path)
        val code = connection.responseCode
        val text = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()
        if (code == 404) return null
        if (code !in 200..299) return null
        return runCatching { JSONObject(text) }.getOrNull()
    }

    private fun open(path: String): HttpURLConnection {
        val url = if (path.startsWith("http://") || path.startsWith("https://")) {
            path
        } else {
            session.baseUrl.trimEnd('/') + path
        }
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("Accept", "*/*")
        return connection
    }
}
