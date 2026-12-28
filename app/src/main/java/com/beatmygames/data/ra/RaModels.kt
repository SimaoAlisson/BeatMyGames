package com.beatmygames.data.ra

data class RaSettings(
    val enabled: Boolean = false,
    val username: String = "",
    val apiKey: String = ""
) {
    val configured: Boolean
        get() = enabled && username.isNotBlank() && apiKey.isNotBlank()
}

data class RaAchievement(
    val id: Int,
    val title: String,
    val description: String,
    val points: Int,
    val badgeUrl: String,
    val earnedAt: String,
    val hardcore: Boolean
)

data class RaGameProgress(
    val gameId: Int,
    val title: String,
    val consoleName: String,
    val earnedCount: Int,
    val totalCount: Int,
    val completion: String,
    val achievements: List<RaAchievement>
)

sealed class RaLoadState {
    data object Hidden : RaLoadState()
    data object Loading : RaLoadState()
    data class Ready(val progress: RaGameProgress) : RaLoadState()
    data class Message(val text: String) : RaLoadState()
}
