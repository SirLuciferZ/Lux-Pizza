package com.lux.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copies a recipe photo the user picked into app storage as a JPEG, scaled down so its longer
 * side is at most [MAX_SIDE] pixels. Returns the absolute file path that the database keeps.
 */
@Singleton
class RecipeImageStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun import(source: String?): String? = withContext(Dispatchers.IO) {
        if (source.isNullOrBlank()) return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@runCatching null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = openStream(source)?.use { stream ->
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
            val file = File(directory, "recipe_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
            file.absolutePath
        }.getOrNull()
    }

    /** Deletes a photo file that this store created. Other paths are ignored. */
    suspend fun delete(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        val directory = File(context.filesDir, DIRECTORY).absolutePath
        val file = File(path)
        if (file.parent == directory) {
            runCatching { file.delete() }
        }
    }

    private fun openStream(source: String) =
        if (source.startsWith("content://")) {
            context.contentResolver.openInputStream(Uri.parse(source))
        } else {
            val path = if (source.startsWith("file://")) {
                Uri.parse(source).path.orEmpty()
            } else {
                source
            }
            runCatching { File(path).inputStream() }.getOrNull()
        }

    private companion object {
        const val DIRECTORY = "recipe_images"
        const val MAX_SIDE = 1600
        const val JPEG_QUALITY = 88
    }
}
