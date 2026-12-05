package id.andreasmbngaol.agallery.perf

import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.core.ai.DeviceBenchmark
import kotlin.system.measureTimeMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Benchmark for batch 6 (`DeviceBenchmark`).
 *
 * Before the change every `measure()` call ran the 8M-operation CPU loop
 * (1 warm-up + 3 measured passes of 2M). After the change the score is computed
 * once per instance and reused, while RAM is still re-read each time.
 *
 * One instance is reused across calls, mirroring the Koin singleton.
 *
 * Read the result with `adb logcat -s Batch6Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch6PerfTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun deviceBenchmark_caching() {
        val benchmark = DeviceBenchmark(context)

        var firstScore = 0.0
        val firstMs = measureTimeMillis { firstScore = benchmark.measure().cpuScore }

        // The rest should only pay for ActivityManager.getMemoryInfo().
        val repeats = (1..REPEATS).map {
            var score = 0.0
            val ms = measureTimeMillis { score = benchmark.measure().cpuScore }
            ms to score
        }

        val repeatMs = repeats.map { it.first }
        val scores = listOf(firstScore) + repeats.map { it.second }

        perf(
            "deviceBenchmark",
            "firstCallMs" to firstMs,
            "repeatMedianMs" to repeatMs.sorted()[repeatMs.size / 2],
            "repeatMaxMs" to repeatMs.max(),
            "repeats" to REPEATS,
            "score" to "%.3f".format(firstScore),
        )

        // Every call must report the same score, and the cached path must be
        // clearly cheaper than the benchmark itself.
        assertEquals("cached score must not change", scores.first(), scores.last(), 0.0)
        assertTrue(
            "repeated measure() ($repeatMs) should be faster than the first ($firstMs ms)",
            repeatMs.max() < firstMs,
        )
    }

    private fun perf(name: String, vararg pairs: Pair<String, Any>) {
        val payload = pairs.joinToString("|") { (k, v) -> "$k=$v" }
        Log.i(TAG, "PERF|batch6|$name|$payload")
    }

    private companion object {
        const val TAG = "Batch6Perf"
        const val REPEATS = 5
    }
}
