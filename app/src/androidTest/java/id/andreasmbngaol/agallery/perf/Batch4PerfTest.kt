package id.andreasmbngaol.agallery.perf

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Benchmarks for batch 4 (photo viewer subject-lift drag).
 *
 * The production path needs a real AI model to produce a cutout, so it cannot be
 * driven end-to-end in a test. Instead this reproduces the exact Compose
 * mechanism that batch 4 changed:
 *
 * - before: `offset.value` was read during **composition**, so every drag delta
 *   recomposed the whole viewer;
 * - after: it is read inside `graphicsLayer {}` / `Modifier.offset {}`, which only
 *   re-runs draw/layout.
 *
 * The second measurement is the de-duplicated `indexOfFirst` scan.
 *
 * Read the result with `adb logcat -s Batch4Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch4PerfTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun offsetReadInComposition_vsLayoutPhase() {
        val offset = mutableStateOf(Offset.Zero)
        val compositionReads = AtomicInteger()
        val layoutReads = AtomicInteger()

        compose.setContent {
            Row {
                CompositionReadProbe(offset) { compositionReads.incrementAndGet() }
                LayoutReadProbe(offset) { layoutReads.incrementAndGet() }
            }
        }
        compose.waitForIdle()

        val compositionStart = compositionReads.get()
        val layoutStart = layoutReads.get()

        repeat(UPDATES) { i ->
            // +1 so the very first update is not a no-op write of the initial value.
            offset.value = Offset((i + 1).toFloat(), (i + 1).toFloat())
            compose.waitForIdle()
        }

        val compositionDelta = compositionReads.get() - compositionStart
        val layoutDelta = layoutReads.get() - layoutStart

        perf(
            "offsetRead",
            "updates" to UPDATES,
            "compositionRecompositions" to compositionDelta,
            "layoutPhaseRecompositions" to layoutDelta,
        )
        assertEquals("composition-phase read must recompose once per update", UPDATES, compositionDelta)
        assertEquals("layout-phase read must not recompose", 0, layoutDelta)
    }

    @Test
    fun indexOfFirstScan_cost() {
        val ids = List(ITEM_COUNT) { it.toLong() }
        val target = ids.last()

        repeat(WARMUP) { ids.indexOfFirst { it == target } }

        val samples = (1..SAMPLES).map {
            measureMicros { ids.indexOfFirst { it == target } }
        }
        perf(
            "indexOfFirst",
            "items" to ITEM_COUNT,
            "samples" to SAMPLES,
            "medianUs" to samples.median(),
        )
        assertEquals(ITEM_COUNT - 1, ids.indexOfFirst { it == target })
    }

    // ---------------------------------------------------------------- probes

    /** Pre-batch 4: the value is read while composing. */
    @Composable
    private fun CompositionReadProbe(offset: State<Offset>, onCompose: () -> Unit) {
        val current = offset.value
        onCompose()
        Box(
            Modifier
                .size(48.dp)
                .graphicsLayer {
                    translationX = current.x
                    translationY = current.y
                },
        )
    }

    /** Post-batch 4: the value is read in the layout phase. */
    @Composable
    private fun LayoutReadProbe(offset: State<Offset>, onCompose: () -> Unit) {
        onCompose()
        Box(
            Modifier
                .size(48.dp)
                .offset {
                    val current = offset.value
                    IntOffset(current.x.roundToInt(), current.y.roundToInt())
                },
        )
    }

    // ---------------------------------------------------------------- helpers

    private inline fun measureMicros(block: () -> Any?): Double {
        val start = System.nanoTime()
        val result = block()
        val elapsed = System.nanoTime() - start
        sink += result?.hashCode() ?: 0
        return elapsed / 1_000.0
    }

    @Volatile
    private var sink: Int = 0

    private fun List<Double>.median(): Double = sorted()[size / 2]

    private fun perf(name: String, vararg pairs: Pair<String, Any>) {
        val payload = pairs.joinToString("|") { (k, v) -> "$k=$v" }
        Log.i(TAG, "PERF|batch4|$name|$payload")
    }

    private companion object {
        const val TAG = "Batch4Perf"
        const val UPDATES = 100
        const val ITEM_COUNT = 3_000
        const val WARMUP = 200
        const val SAMPLES = 500
    }
}
