package id.andreasmbngaol.agallery.perf

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import androidx.paging.PagingSource
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.data.local.mediastore.MediaStoreDataSource
import id.andreasmbngaol.agallery.data.paging.MediaPagingSource
import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.AfterClass
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Micro-benchmarks for the "data layer" optimisations (batch 1).
 *
 * These run against a real MediaStore on the device/emulator, so they measure
 * end-to-end behaviour (cursor + provider round-trips), not a synthetic mock.
 *
 * The same class is run twice — once on the pre-optimisation code and once on
 * the optimised code — and every measurement is printed as a single line:
 *
 * ```
 * PERF|batch1|<name>|<k=v>|<k=v>...
 * ```
 *
 * Pull the numbers with `adb logcat -s Batch1Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch1PerfTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dataSource = MediaStoreDataSource(context)

    @Test
    fun contentChanges_coalescesBurst() = runBlocking {
        val emissions = AtomicInteger(0)
        val collector = launch(Dispatchers.IO) {
            dataSource.contentChanges().collect { emissions.incrementAndGet() }
        }

        // Let the initial snapshot arrive before the burst starts.
        delay(750)
        val initial = emissions.get()

        val uris = (1..BURST).map { insertPng("perf_burst_$it") }
        // Debounce is 400 ms; wait well past it, then a little more so a stray
        // trailing notification cannot be mistaken for a second batch.
        delay(3_000)
        val total = emissions.get()

        collector.cancel()
        deleteAll(uris)

        perf("contentChanges", "initial" to initial, "total" to total, "burst" to BURST)
        assertTrue(
            "burst of $BURST inserts produced $total emissions (initial=$initial); " +
                "expected the burst to coalesce into one",
            total <= 3,
        )
    }

    @Test
    fun queryAlbums_duration() = runBlocking {
        val seeded = ensureSeeded()

        // Warm up JIT + cursor window before sampling.
        dataSource.queryAlbums(favoriteIds = emptySet())

        val samples = (1..SAMPLES).map {
            measureTimeMillis { dataSource.queryAlbums(favoriteIds = emptySet()) }
        }
        perf(
            "queryAlbums",
            "rows" to seeded,
            "samples" to SAMPLES,
            "medianMs" to samples.median(),
            "avgMs" to samples.average().roundToInt(),
            "minMs" to samples.min(),
            "maxMs" to samples.max(),
        )
        assertTrue("queryAlbums returned no albums", dataSource.queryAlbums(emptySet()).isNotEmpty())
    }

    /**
     * Cost of one full COUNT. Paging used to run this on EVERY page load; the
     * optimisation runs it once per generation, so this number is the upper
     * bound of what each skipped page load saves.
     */
    @Test
    fun countMedia_duration() = runBlocking {
        val seeded = ensureSeeded()

        dataSource.countMedia()
        val samples = (1..SAMPLES).map {
            measureTimeMillis { dataSource.countMedia() }
        }
        perf(
            "countMedia",
            "rows" to seeded,
            "samples" to SAMPLES,
            "medianMs" to samples.median(),
            "avgMs" to samples.average().roundToInt(),
            "minMs" to samples.min(),
            "maxMs" to samples.max(),
        )
        assertTrue("countMedia returned 0", dataSource.countMedia() > 0)
    }

    @Test
    fun paging_load_duration() = runBlocking {
        val seeded = ensureSeeded()

        val source = MediaPagingSource(
            dataSource = dataSource,
            sortOrder = GallerySortOrder.DateDesc,
            scope = MediaScope.Camera,
        )
        val pages = PAGES

        // First page pays the one-time COUNT; the rest show whether the count
        // is repeated per page.
        val first = measureTimeMillis { source.load(refresh(0)) }
        val rest = (1 until pages).map { page ->
            measureTimeMillis { source.load(refresh(page)) }
        }
        source.invalidate()

        perf(
            "pagingLoad",
            "rows" to seeded,
            "pages" to pages,
            "pageSize" to MediaPagingSource.PAGE_SIZE,
            "firstPageMs" to first,
            "restTotalMs" to rest.sum(),
            "restAvgMs" to rest.average().roundToInt(),
        )
        assertTrue("paging load produced no items", rest.isNotEmpty())
    }

    // ---------------------------------------------------------------- helpers

    private fun refresh(page: Int) = PagingSource.LoadParams.Refresh(
        key = page,
        loadSize = MediaPagingSource.PAGE_SIZE,
        placeholdersEnabled = true,
    )

    /** Idempotently seeds [SEED_COUNT] images into DCIM/Camera. */
    private suspend fun ensureSeeded(): Int {
        val existing = countPerfRows()
        if (existing >= SEED_COUNT) return existing
        for (i in existing until SEED_COUNT) {
            insertPng("perf_seed_$i")
        }
        return countPerfRows()
    }

    private fun countPerfRows(): Int {
        context.contentResolver.query(
            collectionUri,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?",
            arrayOf("perf_seed_%"),
            null,
        )?.use { return it.count }
        return 0
    }

    private fun insertPng(displayName: String): Uri {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$displayName.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/Camera/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(collectionUri, values)
            ?: error("insert failed for $displayName")
        context.contentResolver.openOutputStream(uri)?.use { it.write(PNG_BYTES) }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        return uri
    }

    private fun deleteAll(uris: List<Uri>) {
        uris.forEach { uri ->
            runCatching { context.contentResolver.delete(uri, null, null) }
        }
    }

    private val collectionUri: Uri
        get() = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    private fun List<Long>.median(): Long = sorted()[size / 2]

    private fun perf(name: String, vararg pairs: Pair<String, Any>) {
        val payload = pairs.joinToString("|") { (k, v) -> "$k=$v" }
        Log.i(TAG, "PERF|batch1|$name|$payload")
    }

    companion object {
        private const val TAG = "Batch1Perf"
        private const val BURST = 20
        private const val SEED_COUNT = 3_000
        private const val SAMPLES = 20
        private const val PAGES = 45

        /** 1x1 PNG — the smallest valid payload MediaStore will index. */
        private val PNG_BYTES: ByteArray = Base64.decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
            Base64.DEFAULT,
        )

        @AfterClass
        @JvmStatic
        fun cleanUp() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val resolver = context.contentResolver
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            resolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?",
                arrayOf("perf_%"),
                null,
            )?.use { cursor ->
                val ids = buildList {
                    val col = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    while (cursor.moveToNext()) add(cursor.getLong(col))
                }
                ids.forEach { id ->
                    runCatching {
                        resolver.delete(ContentUris.withAppendedId(collection, id), null, null)
                    }
                }
            }
        }
    }
}
