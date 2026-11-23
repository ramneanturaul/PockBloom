package com.pockbloom.app.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Goal photos are copied into app storage, downscaled, and survive the original being deleted (D5.7). */
@RunWith(AndroidJUnit4::class)
class GoalImageStoreTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = FileGoalImageStore(context)

    private fun sourceImage(width: Int, height: Int): File {
        val file = File(context.cacheDir, "source_${width}x$height.png")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFA98BFA.toInt()) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    @Test fun importCopiesAndDownscalesThePhoto() = runBlocking {
        val source = sourceImage(3000, 2000)
        val path = store.import(Uri.fromFile(source).toString())
        assertNotNull(path)
        assertTrue(path!!.startsWith("goal_images/") && path.endsWith(".jpg"))
        val stored = store.fileFor(path)!!
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(stored.path, bounds)
        assertEquals(1080, maxOf(bounds.outWidth, bounds.outHeight))
        assertEquals(720, minOf(bounds.outWidth, bounds.outHeight))

        // MT-11: the original can be deleted; the goal keeps its own copy.
        source.delete()
        assertNotNull(store.loadForDisplay(path, 512))

        store.delete(path)
        assertNull(store.fileFor(path))
        assertNull(store.loadForDisplay(path, 512)) // missing file → the UI shows a placeholder
    }

    @Test fun smallPhotosAreNotEnlarged() = runBlocking {
        val path = store.import(Uri.fromFile(sourceImage(400, 300)).toString())!!
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(store.fileFor(path)!!.path, bounds)
        assertEquals(400, bounds.outWidth)
        store.delete(path)
    }

    @Test fun unreadableFilesAreRefused() = runBlocking {
        val text = File(context.cacheDir, "not_an_image.txt").apply { writeText("hello") }
        assertNull(store.import(Uri.fromFile(text).toString()))
        assertNull(store.import("content://com.pockbloom.app.missing/none"))
    }

    @Test fun storedPathsCannotPointOutsideTheImageFolder() {
        val outside = File(context.filesDir, "secret.txt").apply { writeText("keep me") }
        store.delete("goal_images/../secret.txt")
        assertTrue(outside.exists())
        assertNull(store.fileFor("../secret.txt"))
        assertFalse(store.fileFor("goal_images/../secret.txt") != null)
        outside.delete()
    }
}
