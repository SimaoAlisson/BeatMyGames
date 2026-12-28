package com.beatmygames.data.ra

import android.content.Context
import com.beatmygames.data.Game
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Normalizer
import java.util.Locale

class RaRepository(
    context: Context,
    private val store: RaStore,
    private val api: RaApi = RaApi()
) {
    private val cacheDir = File(context.filesDir, "ra").apply { mkdirs() }

    fun settings(): RaSettings = store.settings.value

    fun validate(username: String, apiKey: String): String {
        val profile = api.getUserProfile(username.trim(), apiKey.trim())
        return profile.str("User", "user").ifBlank { username.trim() }
    }

    fun loadProgress(game: Game): RaGameProgress {
        val settings = store.settings.value
        if (!settings.configured) error("not_configured")
        val match = findGame(game, settings) ?: error("not_found")
        val json = api.getGameInfoAndUserProgress(settings.username, match.id, settings.apiKey)
        return parseProgress(json)
    }

    private fun findGame(game: Game, settings: RaSettings): RaMatch? {
        val consoleId = consoleIdFor(game.platform)
        val catalog = if (consoleId != null) catalog(consoleId, settings.apiKey) else emptyList()
        val catalogMatch = bestMatch(game.title, catalog)
        if (catalogMatch != null && catalogMatch.score >= 80) return catalogMatch

        val played = completionCatalog(settings)
        val playedMatch = bestMatch(game.title, played.filter { consoleId == null || it.consoleId == consoleId })
            ?: bestMatch(game.title, played)
        return listOfNotNull(catalogMatch, playedMatch).maxByOrNull { it.score }?.takeIf { it.score >= 72 }
    }

    private fun catalog(consoleId: Int, apiKey: String): List<RaMatch> {
        val file = File(cacheDir, "console-$consoleId.json")
        val array = if (file.exists() && System.currentTimeMillis() - file.lastModified() < CATALOG_TTL_MS) {
            JSONArray(file.readText())
        } else {
            api.getGameList(consoleId, apiKey).also { file.writeText(it.toString()) }
        }
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.int("ID", "id")
                val title = item.str("Title", "title")
                if (id > 0 && title.isNotBlank()) {
                    add(RaMatch(id, title, item.int("ConsoleID", "consoleId"), score = 0))
                }
            }
        }
    }

    private fun completionCatalog(settings: RaSettings): List<RaMatch> {
        val file = File(cacheDir, "progress-${settings.username.lowercase(Locale.US)}.json")
        val array = if (file.exists() && System.currentTimeMillis() - file.lastModified() < PROGRESS_TTL_MS) {
            JSONArray(file.readText())
        } else {
            val collected = JSONArray()
            var offset = 0
            var total = Int.MAX_VALUE
            while (offset < total && offset < 2000) {
                val page = api.getUserCompletionProgress(settings.username, settings.apiKey, offset, 500)
                total = page.int("Total", "total")
                val results = page.optJSONArray("Results") ?: page.optJSONArray("results") ?: JSONArray()
                for (i in 0 until results.length()) collected.put(results.get(i))
                if (results.length() == 0) break
                offset += results.length()
            }
            file.writeText(collected.toString())
            collected
        }
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.int("GameID", "gameId")
                val title = item.str("Title", "title")
                if (id > 0 && title.isNotBlank()) {
                    add(RaMatch(id, title, item.int("ConsoleID", "consoleId"), score = 0))
                }
            }
        }
    }

    private fun parseProgress(json: JSONObject): RaGameProgress {
        val achievementsJson = json.optJSONObject("Achievements") ?: json.optJSONObject("achievements") ?: JSONObject()
        val earned = buildList {
            val keys = achievementsJson.keys()
            while (keys.hasNext()) {
                val item = achievementsJson.optJSONObject(keys.next()) ?: continue
                val earnedAt = item.str("DateEarned", "dateEarned")
                val earnedHardcore = item.str("DateEarnedHardcore", "dateEarnedHardcore")
                if (earnedAt.isBlank() && earnedHardcore.isBlank()) continue
                val badge = item.str("BadgeName", "badgeName")
                add(
                    RaAchievement(
                        id = item.int("ID", "id"),
                        title = item.str("Title", "title"),
                        description = item.str("Description", "description"),
                        points = item.int("Points", "points"),
                        badgeUrl = if (badge.isBlank()) "" else "https://media.retroachievements.org/Badge/$badge.png",
                        earnedAt = earnedHardcore.ifBlank { earnedAt },
                        hardcore = earnedHardcore.isNotBlank()
                    )
                )
            }
        }.sortedByDescending { it.earnedAt }
        return RaGameProgress(
            gameId = json.int("ID", "id"),
            title = json.str("Title", "title"),
            consoleName = json.str("ConsoleName", "consoleName"),
            earnedCount = json.int("NumAwardedToUser", "numAwardedToUser").takeIf { it > 0 } ?: earned.size,
            totalCount = json.int("NumAchievements", "numAchievements"),
            completion = json.str("UserCompletion", "userCompletion"),
            achievements = earned
        )
    }

    private fun bestMatch(title: String, games: List<RaMatch>): RaMatch? {
        val needle = normalize(title)
        if (needle.isBlank() || games.isEmpty()) return null
        return games.maxByOrNull { score(needle, normalize(it.title)) }
            ?.let { it.copy(score = score(needle, normalize(it.title))) }
            ?.takeIf { it.score > 0 }
    }

    private fun score(needle: String, candidate: String): Int {
        if (candidate.isBlank()) return 0
        if (needle == candidate) return 100
        if (candidate.startsWith(needle) || needle.startsWith(candidate)) return 88
        if (candidate.contains(needle) || needle.contains(candidate)) return 80
        val left = needle.split(' ').filter { it.length > 1 }.toSet()
        val right = candidate.split(' ').filter { it.length > 1 }.toSet()
        if (left.isEmpty() || right.isEmpty()) return 0
        val overlap = left.intersect(right).size.toFloat() / left.union(right).size
        return (overlap * 78).toInt()
    }

    private fun normalize(raw: String): String {
        val stripped = Normalizer.normalize(raw.lowercase(Locale.US), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^]]*]"), " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        return stripped.removePrefix("the ").trim()
    }

    companion object {
        private const val CATALOG_TTL_MS = 7L * 24 * 60 * 60 * 1000
        private const val PROGRESS_TTL_MS = 6L * 60 * 60 * 1000

        fun consoleIdFor(platform: String): Int? {
            val key = platform.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), " ")
                .trim()
            if (MODERN.any { key == it || key.startsWith("$it ") }) return null
            return CONSOLES.entries.firstOrNull { (alias, _) ->
                key == alias || (alias.length >= 4 && key.contains(alias))
            }?.value
        }

        private val MODERN = setOf(
            "pc",
            "playstation 5",
            "playstation 4",
            "ps5",
            "ps4",
            "xbox series",
            "xbox one",
            "nintendo switch",
            "switch 2",
            "steam deck",
            "mobile"
        )

        private val CONSOLES = linkedMapOf(
            "mega drive" to 1,
            "genesis" to 1,
            "nintendo 64" to 2,
            "n64" to 2,
            "super nintendo" to 3,
            "super famicom" to 3,
            "snes" to 3,
            "game boy advance" to 5,
            "gba" to 5,
            "game boy color" to 6,
            "gbc" to 6,
            "game boy" to 4,
            "gb" to 4,
            "nes" to 7,
            "famicom" to 7,
            "pc engine" to 8,
            "turbografx" to 8,
            "sega cd" to 9,
            "mega cd" to 9,
            "32x" to 10,
            "master system" to 11,
            "playstation 2" to 21,
            "ps2" to 21,
            "playstation portable" to 41,
            "psp" to 41,
            "playstation" to 12,
            "ps1" to 12,
            "psx" to 12,
            "atari lynx" to 13,
            "neo geo pocket" to 14,
            "game gear" to 15,
            "gamecube" to 16,
            "nintendo ds" to 18,
            "nds" to 18,
            "dsi" to 78,
            "wii" to 19,
            "dreamcast" to 40,
            "saturn" to 39,
            "arcade" to 27,
            "atari 2600" to 25,
            "virtual boy" to 28,
            "msx" to 29,
            "neo geo" to 56
        )
    }
}

private data class RaMatch(
    val id: Int,
    val title: String,
    val consoleId: Int,
    val score: Int
)

private fun JSONObject.str(vararg keys: String): String {
    keys.forEach { key ->
        val value = optString(key)
        if (value.isNotBlank() && value != "null") return value
    }
    return ""
}

private fun JSONObject.int(vararg keys: String): Int {
    keys.forEach { key ->
        if (has(key) && !isNull(key)) return optInt(key)
    }
    return 0
}
