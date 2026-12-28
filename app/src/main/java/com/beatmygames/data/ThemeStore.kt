package com.beatmygames.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.beatmygames.ui.theme.ThemeCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream

data class ThemeSettings(
    val dark: Boolean = true,
    val paletteId: String = "xbox",
    val backgroundPath: String? = null
)

class ThemeStore(context: Context) {
    private val prefs = context.getSharedPreferences("beat_my_games_theme", Context.MODE_PRIVATE)
    private val themeDir = File(context.filesDir, "theme").apply { mkdirs() }
    private val appContext = context.applicationContext

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    fun setDark(dark: Boolean) = update(_settings.value.copy(dark = dark))

    fun setPalette(id: String) = update(_settings.value.copy(paletteId = ThemeCatalog.family(id).id))

    fun backgroundFile(): File? {
        val path = _settings.value.backgroundPath ?: return null
        val file = File(path)
        return file.takeIf { it.exists() }
    }

    fun setBackground(uri: Uri) {
        val dest = File(themeDir, "background.jpg")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            val bitmap = BitmapFactory.decodeStream(input) ?: return
            val scaled = scale(bitmap, 1920)
            FileOutputStream(dest).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, output)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
        } ?: return
        update(_settings.value.copy(backgroundPath = dest.absolutePath))
    }

    fun clearBackground() {
        backgroundFile()?.delete()
        update(_settings.value.copy(backgroundPath = null))
    }

    private fun update(settings: ThemeSettings) {
        prefs.edit()
            .putBoolean(KEY_DARK, settings.dark)
            .putString(KEY_PALETTE, settings.paletteId)
            .putString(KEY_BACKGROUND, settings.backgroundPath)
            .apply()
        _settings.value = settings
    }

    private fun read(): ThemeSettings {
        val path = prefs.getString(KEY_BACKGROUND, null)
        val existing = path?.takeIf { File(it).exists() }
        return ThemeSettings(
            dark = prefs.getBoolean(KEY_DARK, true),
            paletteId = prefs.getString(KEY_PALETTE, "xbox") ?: "xbox",
            backgroundPath = existing
        )
    }

    private fun scale(bitmap: Bitmap, maxSide: Int): Bitmap {
        val side = maxOf(bitmap.width, bitmap.height)
        if (side <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / side
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    companion object {
        private const val KEY_DARK = "dark"
        private const val KEY_PALETTE = "palette"
        private const val KEY_BACKGROUND = "background"
    }
}
