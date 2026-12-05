package id.andreasmbngaol.agallery.perf

import android.util.Log
import androidx.compose.runtime.mutableStateMapOf
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Benchmarks for batch 3 (gallery grid).
 *
 * The two changes only remove *repeated* work, so they are measured per call and
 * combined with how often the call used to happen:
 *
 * - `formatTitleDate` used to build a `DateTimeFormatter` on every title update
 *   (every time the first visible row changes while scrolling). It now uses one
 *   remembered formatter.
 * - `allSelected` used to scan every loaded item on every recomposition of the
 *   selection bar. It is now a `derivedStateOf` that only re-runs when the map
 *   or the loaded page actually changes.
 *
 * Read the result with `adb logcat -s Batch3Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch3PerfTest {

    @Test
    fun formatTitleDate_cost() {
        val formatter = DateTimeFormatter.ofPattern(PATTERN, Locale.getDefault())

        repeat(WARMUP) { formatWithNewFormatter(EPOCH_SECONDS, formatter) }

        // Interleaved: measuring one implementation for 500 calls and then the
        // other lets CPU/JIT drift leak into the difference.
        val pairs = (1..SAMPLES).map {
            val old = measureMicros { formatWithFreshFormatter(EPOCH_SECONDS) }
            val new = measureMicros { formatWithNewFormatter(EPOCH_SECONDS, formatter) }
            old to new
        }
        val oldSamples = pairs.map { it.first }
        val newSamples = pairs.map { it.second }
        val delta = pairs.map { it.first - it.second }

        perf(
            "formatTitleDate",
            "samples" to SAMPLES,
            "oldMedianUs" to oldSamples.median(),
            "newMedianUs" to newSamples.median(),
            "medianDeltaUs" to delta.median(),
        )
        assertTrue("new implementation must be faster", delta.median() > 0.0)
    }

    @Test
    fun formatterCreation_cost() {
        repeat(WARMUP) { DateTimeFormatter.ofPattern(PATTERN, Locale.getDefault()) }

        val samples = (1..SAMPLES).map {
            measureMicros { DateTimeFormatter.ofPattern(PATTERN, Locale.getDefault()) }
        }
        perf(
            "formatterCreation",
            "samples" to SAMPLES,
            "medianUs" to samples.median(),
            "minUs" to samples.min(),
            "maxUs" to samples.max(),
        )
        assertTrue(samples.median() > 0.0)
    }

    @Test
    fun allSelectedScan_cost() {
        val items = List(ITEM_COUNT) { it.toLong() }
        val selected = mutableStateMapOf<Long, Long>().apply {
            items.forEach { put(it, it) }
        }

        repeat(WARMUP) { items.all { selected.containsKey(it) } }

        val samples = (1..SAMPLES).map {
            measureMicros { items.all { selected.containsKey(it) } }
        }
        perf(
            "allSelectedScan",
            "items" to ITEM_COUNT,
            "samples" to SAMPLES,
            "medianUs" to samples.median(),
            "minUs" to samples.min(),
            "maxUs" to samples.max(),
        )
        assertTrue(items.all { selected.containsKey(it) })
    }

    // ---------------------------------------------------------------- helpers

    /** Pre-batch 3: a fresh formatter on every call. */
    private fun formatWithFreshFormatter(epochSeconds: Long): String =
        Instant.ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern(PATTERN, Locale.getDefault()))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

    /** Post-batch 3: formatter built once and reused. */
    private fun formatWithNewFormatter(epochSeconds: Long, formatter: DateTimeFormatter): String =
        Instant.ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

    private inline fun measureMicros(block: () -> Any?): Double {
        val start = System.nanoTime()
        val result = block()
        val elapsed = System.nanoTime() - start
        // Keep the result alive so the JIT cannot eliminate the call.
        sink += result?.hashCode() ?: 0
        return elapsed / 1_000.0
    }

    @Volatile
    private var sink: Int = 0

    private fun List<Double>.median(): Double = sorted()[size / 2]

    private fun perf(name: String, vararg pairs: Pair<String, Any>) {
        val payload = pairs.joinToString("|") { (k, v) -> "$k=$v" }
        Log.i(TAG, "PERF|batch3|$name|$payload")
    }

    private companion object {
        const val TAG = "Batch3Perf"
        const val PATTERN = "MMMM yyyy"
        const val EPOCH_SECONDS = 1_796_448_294L
        const val WARMUP = 200
        const val SAMPLES = 500
        const val ITEM_COUNT = 3_000
    }
}
