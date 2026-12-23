package com.beatmygames.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Capas ficam só no armazenamento interno.
 * O lado maior vai a 1440 px e o arquivo sai em WebP (JPEG em aparelhos antigos), qualidade 85.
 */
class CoverStorage(private val context: Context) {

    private val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
    private val stagingDir = File(context.cacheDir, "cover-staging").apply { mkdirs() }

    fun permanentFile(fileName: String?): File? = resolve(coversDir, fileName)

    fun stagedFile(fileName: String?): File? = resolve(stagingDir, fileName)

    fun newCameraUri(): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture.jpg")
        if (file.exists()) file.delete()
        file.createNewFile()
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun import(uri: Uri): String {
        val temp = File(stagingDir, "import_${UUID.randomUUID()}.bin")
        try {
            copyUri(uri, temp)
            return stageFromFile(temp)
        } finally {
            temp.delete()
            deleteCameraCaptureIfOurs(uri)
        }
    }

    fun importFromUrl(imageUrl: String): String {
        val temp = File(stagingDir, "remote_${UUID.randomUUID()}.bin")
        try {
            download(imageUrl, temp)
            return stageFromFile(temp)
        } finally {
            temp.delete()
        }
    }

    fun promote(stagedName: String): String {
        val src = File(stagingDir, File(stagedName).name)
        if (!src.exists()) error("Capa temporária não encontrada")
        val ext = src.extension.ifBlank { extension() }
        val destName = "cover_${UUID.randomUUID()}.$ext"
        val dest = File(coversDir, destName)
        src.copyTo(dest, overwrite = true)
        src.delete()
        return destName
    }

    fun discardStaged(fileName: String?) {
        resolve(stagingDir, fileName)?.delete()
    }

    fun deletePermanent(fileName: String?) {
        resolve(coversDir, fileName)?.delete()
    }

    private fun stageFromFile(source: File): String {
        val bitmap = decode(source)
        try {
            val name = "staged_${UUID.randomUUID()}.${extension()}"
            write(bitmap, File(stagingDir, name))
            return name
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun copyUri(uri: Uri, destination: File) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destination).use { output -> input.copyTo(output) }
        } ?: error("Não foi possível ler a imagem")
        if (!destination.exists() || destination.length() <= 0L) {
            error("Não foi possível ler a imagem")
        }
    }

    private fun download(imageUrl: String, destination: File) {
        val connection = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Não foi possível baixar a capa")
            val length = connection.contentLengthLong
            if (length > MAX_DOWNLOAD_BYTES) error("A imagem é grande demais")
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_DOWNLOAD_BYTES) error("A imagem é grande demais")
                        output.write(buffer, 0, read)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        if (!destination.exists() || destination.length() <= 0L) {
            error("Não foi possível baixar a capa")
        }
    }

    private fun resolve(dir: File, fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val safe = File(fileName).name
        if (safe != fileName) return null
        return File(dir, safe).takeIf { it.exists() }
    }

    private fun deleteCameraCaptureIfOurs(uri: Uri) {
        if (uri.authority != "${context.packageName}.fileprovider") return
        File(context.cacheDir, "camera/capture.jpg").delete()
    }

    private fun decode(file: File): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching { decodeWithImageDecoder(file) }.getOrNull()
            if (decoded != null) return decoded
        }
        return decodeWithBitmapFactory(file)
    }

    private fun decodeWithImageDecoder(file: File): Bitmap {
        val source = ImageDecoder.createSource(file)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }
    }

    private fun decodeWithBitmapFactory(file: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Imagem inválida")

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE)
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: error("Não foi possível ler a imagem")
        val oriented = applyExif(file, decoded)
        return limitSide(oriented, MAX_SIDE)
    }

    private fun applyExif(file: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(file).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrNull() ?: return bitmap

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun limitSide(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val scale = maxSide.toFloat() / longest
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
        if (scaled != bitmap) bitmap.recycle()
        return scaled
    }

    private fun write(bitmap: Bitmap, destination: File) {
        try {
            FileOutputStream(destination).use { output ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    Bitmap.CompressFormat.JPEG
                }
                val ok = bitmap.compress(format, QUALITY, output)
                if (!ok) error("Não foi possível salvar a imagem")
            }
        } catch (thrown: Throwable) {
            destination.delete()
            throw thrown
        }
    }

    private fun extension(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "webp" else "jpg"

    companion object {
        const val MAX_SIDE = 1440
        const val QUALITY = 85
        const val USER_AGENT = "BeatMyGames/1.0 (Android; cover search)"
        private const val MAX_DOWNLOAD_BYTES = 12L * 1024L * 1024L

        private fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
            var sample = 1
            var w = width
            var h = height
            while (w > maxSide * 2 || h > maxSide * 2) {
                w /= 2
                h /= 2
                sample *= 2
            }
            return sample
        }
    }
}
