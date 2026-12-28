package com.beatmygames.data.ra

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RaStore(context: Context) {
    private val prefs = context.getSharedPreferences("beat_my_games_ra", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<RaSettings> = _settings.asStateFlow()

    fun save(enabled: Boolean, username: String, apiKey: String) {
        val next = RaSettings(
            enabled = enabled,
            username = username.trim(),
            apiKey = apiKey.trim()
        )
        prefs.edit()
            .putBoolean(KEY_ENABLED, next.enabled)
            .putString(KEY_USERNAME, next.username)
            .putString(KEY_API_KEY, next.apiKey)
            .apply()
        _settings.value = next
    }

    private fun read(): RaSettings = RaSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        username = prefs.getString(KEY_USERNAME, "").orEmpty(),
        apiKey = prefs.getString(KEY_API_KEY, "").orEmpty()
    )

    companion object {
        private const val KEY_ENABLED = "enabled"
        private const val KEY_USERNAME = "username"
        private const val KEY_API_KEY = "api_key"
    }
}
