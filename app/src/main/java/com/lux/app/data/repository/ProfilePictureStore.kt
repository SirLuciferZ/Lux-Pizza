package com.lux.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copies the profile picture the user picked (gallery or camera) into app storage as a JPEG,
 * scaled down so it is at most [MAX_SIDE] pixels on its longer side. Returns the absolute file
 * path that the profile keeps. Same idea as [CategoryPictureStore] with a smaller size.
 */
@Singleton
class ProfilePictureStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = openWithRetry(uri) ?: return@runCatching null
            boundsStream.use { stream -> BitmapFactory.decodeStream(stream, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = openWithRetry(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return@runCatching null

            val longest = maxOf(decoded.width, decoded.height)
            val bitmap = if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / longest
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                decoded
            }

            val directory = File(context.filesDir, DIRECTORY).apply { mkdirs() }
            val file = File(directory, "profile_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
            file.absolutePath
        }.getOrNull()
    }

    /** The photo picker can briefly return no stream right after it closes, so try a few times. */
    private fun openWithRetry(uri: Uri): InputStream? {
        repeat(OPEN_ATTEMPTS) { attempt ->
            val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            if (stream != null) return stream
            if (attempt < OPEN_ATTEMPTS - 1) runCatching { Thread.sleep(OPEN_RETRY_DELAY_MS) }
        }
        return null
    }

    /** Deletes a picture file that this store created. Paths outside app storage are ignored. */
    suspend fun delete(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        val directory = File(context.filesDir, DIRECTORY).absolutePath
        val file = File(path)
        if (file.parent == directory) {
            runCatching { file.delete() }
        }
    }

    private companion object {
        const val DIRECTORY = "profile"
        const val MAX_SIDE = 512
        const val JPEG_QUALITY = 88
        const val OPEN_ATTEMPTS = 3
        const val OPEN_RETRY_DELAY_MS = 150L
    }
}
