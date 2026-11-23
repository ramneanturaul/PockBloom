package com.pockbloom.app.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import com.pockbloom.app.domain.repository.GoalImageStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Goal photos copied from the system photo picker into `filesDir/goal_images/`, downscaled to at most
 * [MAX_SIDE_PX] and re-encoded as JPEG (DATA_MODEL "Files"). The picker's URI is not kept, so no
 * long-term media permission is needed and the photo survives being deleted from the gallery (D5.7).
 */
class FileGoalImageStore(context: Context) : GoalImageStore {

    private val appContext = context.applicationContext
    private val filesDir: File = appContext.filesDir

    override suspend fun import(sourceUri: String): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decode(sourceUri.toUri()) ?: return@withContext null
            val relative = "$DIRECTORY/${UUID.randomUUID()}.jpg"
            val target = File(filesDir, relative)
            target.parentFile?.mkdirs()
            target.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out) }
            bitmap.recycle()
            relative
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // unreadable or unsupported image: the caller shows a friendly message
        }
    }

    override fun delete(path: String) {
        resolve(path)?.delete()
    }

    /** R13.1 "Delete all data": removes the whole image folder. */
    fun deleteAll() {
        File(filesDir, DIRECTORY).deleteRecursively()
    }

    /** The stored file, or null if it is missing (the UI then shows a placeholder). */
    fun fileFor(path: String): File? = resolve(path)?.takeIf { it.isFile }

    /** Decodes a stored image at most [maxSidePx] wide or high, for display. */
    suspend fun loadForDisplay(path: String, maxSidePx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val file = fileFor(path) ?: return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSidePx) }
            BitmapFactory.decodeFile(file.path, options)
        }.getOrNull()
    }

    /** Only paths inside our own folder are accepted, so a stored value can never point elsewhere. */
    private fun resolve(path: String): File? {
        val dir = File(filesDir, DIRECTORY).canonicalFile
        val file = File(filesDir, path).canonicalFile
        return file.takeIf { it.parentFile == dir }
    }

    private fun decode(uri: Uri): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder also applies the photo's EXIF rotation.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(appContext.contentResolver, uri)) { decoder, info, _ ->
                val (w, h) = info.size.width to info.size.height
                val scale = minOf(1.0, MAX_SIDE_PX.toDouble() / maxOf(w, h))
                decoder.setTargetSize(maxOf(1, (w * scale).toInt()), maxOf(1, (h * scale).toInt()))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val resolver = appContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE_PX) }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }

    private fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= maxSide) sample *= 2
        return sample
    }

    companion object {
        const val DIRECTORY = "goal_images"
        const val MAX_SIDE_PX = 1080
        private const val JPEG_QUALITY = 85
    }
}
