package app.vitune.android.service

import android.content.Context
import android.net.Uri
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong

/**
 * Keeps a lightweight, latest-track artwork preview for the optional wallpaper action.
 * This never changes the system wallpaper by itself.
 */
object WallpaperArtworkStore {
    private val generation = AtomicLong(0L)

    val fileName = "smzz_album_art_wallpaper.jpg"

    suspend fun update(context: Context, artworkUri: Uri?, mediaKey: String) {
        val requestGeneration = generation.incrementAndGet()
        if (artworkUri == null || mediaKey.isBlank()) {
            withContext(Dispatchers.IO) {
                File(context.cacheDir, fileName).delete()
                File(context.cacheDir, "$fileName.key").delete()
            }
            return
        }

        withContext(Dispatchers.IO) {
            runCatching {
                val output = File(context.cacheDir, fileName)
                val keyFile = File(context.cacheDir, "$fileName.key")
                if (keyFile.exists() && keyFile.readText() == mediaKey && output.exists() && output.length() > 0L) {
                    return@runCatching
                }

                val request = ImageRequest.Builder(context.applicationContext)
                    .data(artworkUri)
                    .size(1080, 1920)
                    .allowHardware(false)
                    .build()
                val result = context.applicationContext.imageLoader.execute(request)
                if (result !is SuccessResult || requestGeneration != generation.get()) return@runCatching

                val bitmap = result.image.run { toBitmap(width, height) }
                val temporary = File(context.cacheDir, "$fileName.tmp")
                FileOutputStream(temporary).use { stream ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, stream)
                    stream.flush()
                }
                if (requestGeneration == generation.get()) {
                    if (output.exists()) output.delete()
                    temporary.renameTo(output)
                    keyFile.writeText(mediaKey)
                } else {
                    temporary.delete()
                }
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }
}
