package id.andreasmbngaol.agallery.perf

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Size
import id.andreasmbngaol.agallery.core.image.MediaStoreThumbnail
import kotlin.math.roundToInt
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.runBlocking
import org.junit.AfterClass
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Benchmarks for batch 5 (albums).
 *
 * The album covers used to be requested as a plain `content://` string, which
 * routes through Coil's default fetcher (decode the original photo). They now use
 * [MediaStoreThumbnail], which calls `ContentResolver.loadThumbnail` with the
 * target size. Both paths are measured with the caches disabled so the numbers
 * reflect the actual decode work.
 *
 * Requires a large photo in DCIM/Camera/perf_cover.jpg; the test generates a
 * 4000x3000 one when it is missing and deletes it in `@AfterClass`.
 *
 * Read the result with `adb logcat -s Batch5Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch5PerfTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun albumCoverDecode_cost() = runBlocking {
        val uri = ensurePerfCover()
        val loader = SingletonImageLoader.get(context)
        val size = Size(COVER_PX, COVER_PX)

        // Warm both paths: the provider generates its thumbnail on the first call.
        load(loader, uri, size, thumbnail = false)
        load(loader, uri, size, thumbnail = true)

        val pairs = (1..SAMPLES).map {
            val plain = measureTimeMillis { load(loader, uri, size, thumbnail = false) }
            val thumb = measureTimeMillis { load(loader, uri, size, thumbnail = true) }
            plain to thumb
        }
        val plainSamples = pairs.map { it.first }
        val thumbSamples = pairs.map { it.second }

        perf(
            "albumCoverDecode",
            "sourcePx" to "4000x3000",
            "targetPx" to COVER_PX,
            "samples" to SAMPLES,
            "plainMedianMs" to plainSamples.median(),
            "thumbnailMedianMs" to thumbSamples.median(),
            "plainMinMs" to plainSamples.min(),
            "thumbnailMinMs" to thumbSamples.min(),
        )
        assertTrue(
            "loadThumbnail must not be slower than decoding the original",
            thumbSamples.median() <= plainSamples.median(),
        )
    }

    @Test
    fun albumSort_cost() {
        val names = List(ALBUM_COUNT) { "Album ${(it * 37) % ALBUM_COUNT} Folder" }

        repeat(WARMUP) { names.sortedBy { it.lowercase() } }

        val pairs = (1..SAMPLES).map {
            val old = measureMicros { names.sortedBy { name -> name.lowercase() } }
            val new = measureMicros { names.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { name -> name }) }
            old to new
        }
        val oldSamples = pairs.map { it.first }
        val newSamples = pairs.map { it.second }

        perf(
            "albumSort",
            "albums" to ALBUM_COUNT,
            "samples" to SAMPLES,
            "lowercaseMedianUs" to oldSamples.median(),
            "comparatorMedianUs" to newSamples.median(),
        )
        assertTrue(oldSamples.median() > 0.0)
    }

    // ---------------------------------------------------------------- helpers

    private suspend fun load(
        loader: coil3.ImageLoader,
        uri: Uri,
        size: Size,
        thumbnail: Boolean,
    ) {
        val data: Any = if (thumbnail) MediaStoreThumbnail(uri.toString(), isVideo = false) else uri
        val request = ImageRequest.Builder(context)
            .data(data)
            .size(size)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = loader.execute(request)
        assertNotNull(result)
        // Touch the image so the decode cannot be skipped, then drop the result.
        (result as? SuccessResult)?.image?.width
    }

    private fun findPerfCover(): Uri? {
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
            arrayOf("perf_cover.jpg"),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                return ContentUris.withAppendedId(collection, cursor.getLong(0))
            }
        }
        return null
    }

    /** Creates a large JPEG in DCIM/Camera so both decode paths face a real photo. */
    private fun ensurePerfCover(): Uri {
        findPerfCover()?.let { return it }

        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "perf_cover.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/Camera/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(collection, values)
            ?: error("could not insert perf_cover.jpg")

        val bitmap = Bitmap.createBitmap(SOURCE_W, SOURCE_H, Bitmap.Config.ARGB_8888)
        try {
            Canvas(bitmap).drawRect(
                0f, 0f, SOURCE_W.toFloat(), SOURCE_H.toFloat(),
                Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, SOURCE_W.toFloat(), SOURCE_H.toFloat(),
                        intArrayOf(0xFF1E88E5.toInt(), 0xFFE53935.toInt(), 0xFF43A047.toInt()),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                },
            )
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
        } finally {
            bitmap.recycle()
        }

        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        return uri
    }

    private inline fun measureMicros(block: () -> Any?): Double {
        val start = System.nanoTime()
        val result = block()
        val elapsed = System.nanoTime() - start
        sink += result?.hashCode() ?: 0
        return elapsed / 1_000.0
    }

    @Volatile
    private var sink: Int = 0

    private fun List<Long>.median(): Long = sorted()[size / 2]

    private fun List<Double>.median(): Double = sorted()[size / 2]

    private fun perf(name: String, vararg pairs: Pair<String, Any>) {
        val payload = pairs.joinToString("|") { (k, v) -> "$k=$v" }
        Log.i(TAG, "PERF|batch5|$name|$payload")
    }

    private companion object {
        const val TAG = "Batch5Perf"
        const val COVER_PX = 600
        const val SOURCE_W = 4000
        const val SOURCE_H = 3000
        const val SAMPLES = 10
        const val ALBUM_COUNT = 500
        const val WARMUP = 50

        @AfterClass
        @JvmStatic
        fun cleanUp() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf("perf_cover.jpg"),
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val uri = ContentUris.withAppendedId(collection, cursor.getLong(0))
                    runCatching { context.contentResolver.delete(uri, null, null) }
                }
            }
        }
    }
}
