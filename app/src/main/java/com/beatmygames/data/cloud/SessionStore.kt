package com.beatmygames.data.cloud

import android.content.Context
import org.json.JSONObject

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("beat_my_games_session", Context.MODE_PRIVATE)

    init {
        val stored = prefs.getString(KEY_BASE, null)
        if (stored.isNullOrBlank() || stored in LEGACY_BASES) {
            prefs.edit().putString(KEY_BASE, DEFAULT_BASE).apply()
        }
    }

    var baseUrl: String
        get() = prefs.getString(KEY_BASE, DEFAULT_BASE) ?: DEFAULT_BASE
        set(value) = prefs.edit().putString(KEY_BASE, value.trim().trimEnd('/')).apply()

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS, null)
        set(value) = prefs.edit().putString(KEY_ACCESS, value).apply()

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH, null)
        set(value) = prefs.edit().putString(KEY_REFRESH, value).apply()

    var userJson: String?
        get() = prefs.getString(KEY_USER, null)
        set(value) = prefs.edit().putString(KEY_USER, value).apply()

    var lastSyncAt: Long
        get() = prefs.getLong(KEY_SYNC, 0L)
        set(value) = prefs.edit().putLong(KEY_SYNC, value).apply()

    val loggedIn: Boolean get() = !accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank()

    fun user(): JSONObject? = userJson?.let { runCatching { JSONObject(it) }.getOrNull() }

    fun saveSession(access: String, refresh: String, user: JSONObject) {
        prefs.edit()
            .putString(KEY_ACCESS, access)
            .putString(KEY_REFRESH, refresh)
            .putString(KEY_USER, user.toString())
            .apply()
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_ACCESS)
            .remove(KEY_REFRESH)
            .remove(KEY_USER)
            .remove(KEY_SYNC)
            .apply()
    }

    companion object {
        const val DEFAULT_BASE = "https://beatmygames.31.97.167.15.sslip.io"
        private val LEGACY_BASES = setOf(
            "http://10.0.2.2:8787",
            "http://127.0.0.1:8787",
            "http://localhost:8787"
        )
        private const val KEY_BASE = "base_url"
        private const val KEY_ACCESS = "access"
        private const val KEY_REFRESH = "refresh"
        private const val KEY_USER = "user"
        private const val KEY_SYNC = "last_sync"
    }
}
