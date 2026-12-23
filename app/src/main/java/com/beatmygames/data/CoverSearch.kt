package com.beatmygames.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class CoverCandidate(
    val id: String,
    val title: String,
    val subtitle: String,
    val previewUrl: String,
    val downloadUrl: String
)

class CoverSearch {

    suspend fun search(rawQuery: String): List<CoverCandidate> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.length < 2) return@withContext emptyList()

        coroutineScope {
            val steam = async { runCatching { searchSteam(query) } }
            val wikiGame = async { runCatching { searchWikipedia("en", "$query video game") } }
            val wikiEn = async { runCatching { searchWikipedia("en", query) } }
            val wikiPtGame = async { runCatching { searchWikipedia("pt", "$query jogo eletrônico") } }
            val wikiPt = async { runCatching { searchWikipedia("pt", query) } }

            val steamResult = steam.await()
            val wikiGameResult = wikiGame.await()
            val wikiEnResult = wikiEn.await()
            val wikiPtGameResult = wikiPtGame.await()
            val wikiPtResult = wikiPt.await()

            val merged = merge(
                query,
                steamResult.getOrDefault(emptyList()) +
                    wikiGameResult.getOrDefault(emptyList()) +
                    wikiPtGameResult.getOrDefault(emptyList()) +
                    wikiEnResult.getOrDefault(emptyList()) +
                    wikiPtResult.getOrDefault(emptyList())
            )
            if (merged.isEmpty()) {
                val attempts = listOf(
                    steamResult,
                    wikiGameResult,
                    wikiEnResult,
                    wikiPtGameResult,
                    wikiPtResult
                )
                val failure = attempts.firstOrNull { it.isFailure }?.exceptionOrNull()
                if (failure != null && attempts.all { it.isFailure }) {
                    throw failure
                }
            }
            merged
        }
    }

    private fun searchSteam(query: String): List<CoverCandidate> {
        val encoded = encode(query)
        val json = getJson(
            "https://store.steampowered.com/api/storesearch/?term=$encoded&l=brazilian&cc=BR"
        )
        val items = json.optJSONArray("items") ?: return emptyList()
        val results = mutableListOf<CoverCandidate>()
        for (index in 0 until items.length()) {
            if (results.size >= 6) break
            val item = items.optJSONObject(index) ?: continue
            if (item.optString("type") != "app") continue
            val name = item.optString("name").trim()
            val appId = item.optInt("id")
            if (name.isEmpty() || appId <= 0) continue
            if (isSteamExtra(name)) continue
            val portrait = "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/library_600x900.jpg"
            val header = item.optString("tiny_image").ifBlank {
                "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/header.jpg"
            }
            val image = if (urlLooksAvailable(portrait)) portrait else header
            results += CoverCandidate(
                id = "steam-$appId",
                title = name,
                subtitle = "Steam",
                previewUrl = image,
                downloadUrl = image
            )
        }
        return results
    }

    private fun searchWikipedia(language: String, query: String): List<CoverCandidate> {
        val encoded = encode(query)
        val json = getJson(
            "https://$language.wikipedia.org/w/api.php?action=query&generator=search" +
                "&gsrsearch=$encoded&gsrlimit=8&prop=pageimages|description" +
                "&piprop=thumbnail|original|name&pithumbsize=700&pilicense=any" +
                "&format=json&formatversion=2"
        )
        val pages = json.optJSONObject("query")?.optJSONArray("pages") ?: return emptyList()
        val ranked = mutableListOf<Pair<Int, CoverCandidate>>()
        for (index in 0 until pages.length()) {
            val page = pages.optJSONObject(index) ?: continue
            val title = page.optString("title").trim()
            if (title.isEmpty() || isWikiNoise(title)) continue
            val thumbnail = page.optJSONObject("thumbnail") ?: continue
            val preview = thumbnail.optString("source")
            if (preview.isBlank() || preview.contains(".svg", ignoreCase = true)) continue
            val original = page.optJSONObject("original")?.optString("source").orEmpty()
            val download = original.ifBlank { preview }
            val description = page.optString("description")
            if (!looksLikeGame("$title $description") && !title.contains(query, ignoreCase = true)) {
                continue
            }
            val candidate = CoverCandidate(
                id = "wiki-$language-${page.optInt("pageid")}",
                title = title,
                subtitle = if (language == "pt") "Wikipedia PT" else "Wikipedia",
                previewUrl = preview,
                downloadUrl = download
            )
            ranked += wikiScore(title, description, query) to candidate
        }
        return ranked
            .sortedByDescending { it.first }
            .map { it.second }
            .take(6)
    }

    private fun merge(query: String, candidates: List<CoverCandidate>): List<CoverCandidate> {
        val seen = linkedSetOf<String>()
        val unique = mutableListOf<CoverCandidate>()
        for (candidate in candidates) {
            val key = candidate.downloadUrl.substringBefore('?')
            if (!seen.add(key)) continue
            unique += candidate
        }
        return unique
            .sortedByDescending { candidate ->
                var score = 0
                if (candidate.title.equals(query, ignoreCase = true)) score += 12
                if (candidate.title.contains(query, ignoreCase = true)) score += 6
                if (candidate.subtitle == "Steam") score += 2
                score
            }
            .take(16)
    }

    private fun wikiScore(title: String, description: String, query: String): Int {
        val haystack = "$title $description".lowercase()
        var score = 0
        if (looksLikeGame(haystack)) score += 8
        val needle = query.lowercase()
        if (title.equals(query, ignoreCase = true)) score += 6
        if (title.lowercase().contains(needle)) score += 3
        if (description.isBlank()) score -= 1
        return score
    }

    private fun looksLikeGame(text: String): Boolean {
        val markers = listOf(
            "video game",
            "videogame",
            "jogo eletrônico",
            "jogo eletronico",
            "jogo de",
            "vídeojogo",
            "videojogo"
        )
        return markers.any { text.contains(it) }
    }

    private fun isWikiNoise(title: String): Boolean {
        val lower = title.lowercase()
        return lower.startsWith("list of ") ||
            lower.startsWith("lista de ") ||
            lower.startsWith("category:") ||
            lower.contains("soundtrack")
    }

    private fun isSteamExtra(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains("soundtrack") ||
            lower.contains("ost") && lower.contains("original")
    }

    private fun urlLooksAvailable(url: String): Boolean {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", CoverStorage.USER_AGENT)
            setRequestProperty("Range", "bytes=0-0")
        }
        return try {
            connection.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            connection.disconnect()
        }
    }

    private fun getJson(url: String): JSONObject {
        val body = getText(url)
        return JSONObject(body)
    }

    private fun getText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", CoverStorage.USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("Falha na busca ($code)")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())
}
