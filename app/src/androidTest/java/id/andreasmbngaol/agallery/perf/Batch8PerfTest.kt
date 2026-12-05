package id.andreasmbngaol.agallery.perf

import android.util.Log
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import android.widget.FrameLayout
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.core.qr.QrEncoder
import id.andreasmbngaol.agallery.core.qr.QrMatrix
import id.andreasmbngaol.agallery.domain.model.qr.QrDotStyle
import kotlin.system.measureNanoTime
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Benchmark for batch 8 (QR rendering).
 *
 * Reproduces the pre-batch `QrCodeView` draw (one drawRect/drawCircle per dark
 * module, ~500 for a 33x33 matrix, plus the finder eyes) and compares it with a
 * single `drawImage` of a pre-rendered bitmap of the same QR.
 *
 * Read the result with `adb logcat -s Batch8Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch8PerfTest {

    @Test
    fun qrDraw_cost() {
        val matrix = QrEncoder.encode(PAYLOAD)
        assertNotNull("QR encoding failed", matrix)
        val qr = requireNotNull(matrix)

        val target = ImageBitmap(CANVAS_PX, CANVAS_PX)
        val canvas = Canvas(target)
        val scope = CanvasDrawScope()
        val size = Size(CANVAS_PX.toFloat(), CANVAS_PX.toFloat())

        // Pre-render once, as the optimised QrCodeView would.
        val prerendered = ImageBitmap(CANVAS_PX, CANVAS_PX)
        val preCanvas = Canvas(prerendered)
        val renderMs = measureNanoTime {
            scope.draw(DENSITY, LayoutDirection.Ltr, preCanvas, size) {
                drawModules(qr, QrDotStyle.DOTS, withEyes = true)
            }
        } / 1_000_000.0

        repeat(WARMUP) {
            scope.draw(DENSITY, LayoutDirection.Ltr, canvas, size) {
                drawModules(qr, QrDotStyle.DOTS, withEyes = true)
            }
            scope.draw(DENSITY, LayoutDirection.Ltr, canvas, size) {
                drawImage(prerendered)
            }
        }

        val oldSamples = (1..SAMPLES).map {
            measureNanoTime {
                scope.draw(DENSITY, LayoutDirection.Ltr, canvas, size) {
                    drawModules(qr, QrDotStyle.DOTS, withEyes = true)
                }
            } / 1_000.0
        }
        val newSamples = (1..SAMPLES).map {
            measureNanoTime {
                scope.draw(DENSITY, LayoutDirection.Ltr, canvas, size) {
                    drawImage(prerendered)
                }
            } / 1_000.0
        }

        // The on-screen path records a display list (no rasterisation yet), so
        // measure that too: it is what a frame actually pays.
        val host = FrameLayout(ApplicationProvider.getApplicationContext())
        val layer = GraphicsContext(host).createGraphicsLayer()
        val recordOld = (1..SAMPLES).map {
            measureNanoTime {
                layer.record(DENSITY, LayoutDirection.Ltr, IntSize(CANVAS_PX, CANVAS_PX)) {
                    drawModules(qr, QrDotStyle.DOTS, withEyes = true)
                }
            } / 1_000.0
        }
        val recordNew = (1..SAMPLES).map {
            measureNanoTime {
                layer.record(DENSITY, LayoutDirection.Ltr, IntSize(CANVAS_PX, CANVAS_PX)) {
                    drawImage(prerendered)
                }
            } / 1_000.0
        }

        perf(
            "qrDraw",
            "matrix" to "${qr.size}x${qr.size}",
            "canvasPx" to CANVAS_PX,
            "renderOnceMs" to "%.2f".format(renderMs),
            "rasterModulesMedianUs" to "%.1f".format(oldSamples.median()),
            "rasterDrawImageMedianUs" to "%.1f".format(newSamples.median()),
            "recordModulesMedianUs" to "%.1f".format(recordOld.median()),
            "recordDrawImageMedianUs" to "%.1f".format(recordNew.median()),
            "samples" to SAMPLES,
        )
    }

    /**
     * Copy of the pre-batch draw loop from `QrCodeView` (square canvas, quiet
     * zone 2, same geometry) so the comparison is apples to apples.
     */
    private fun DrawScope.drawModules(matrix: QrMatrix, style: QrDotStyle, withEyes: Boolean) {
        val quiet = 2
        val n = matrix.size
        val dim = size.minDimension
        val total = n + quiet * 2
        val cell = dim / total
        val originX = (size.width - dim) / 2f
        val originY = (size.height - dim) / 2f
        val dark = Color(0xFF111111)

        fun left(x: Int): Float = originX + (quiet + x) * cell
        fun top(y: Int): Float = originY + (quiet + y) * cell
        fun isFinder(x: Int, y: Int): Boolean =
            (x < 7 && y < 7) || (x >= n - 7 && y < 7) || (x < 7 && y >= n - 7)

        drawRect(color = Color.White, topLeft = Offset(originX, originY), size = Size(dim, dim))

        for (y in 0 until n) {
            for (x in 0 until n) {
                if (!matrix.isDark(x, y)) continue
                if (style != QrDotStyle.SQUARE && isFinder(x, y)) continue
                val l = left(x)
                val t = top(y)
                when (style) {
                    QrDotStyle.SQUARE -> drawRect(dark, Offset(l, t), Size(cell, cell))
                    QrDotStyle.DOTS -> drawCircle(
                        color = dark,
                        radius = cell * 0.46f,
                        center = Offset(l + cell / 2f, t + cell / 2f),
                    )
                }
            }
        }

        if (withEyes && style != QrDotStyle.SQUARE) {
            listOf(0 to 0, n - 7 to 0, 0 to (n - 7)).forEach { (fx, fy) ->
                drawRoundRect(
                    color = dark,
                    topLeft = Offset(left(fx) + cell / 2f, top(fy) + cell / 2f),
                    size = Size(cell * 6f, cell * 6f),
                    cornerRadius = CornerRadius(cell * 1.75f),
                    style = Stroke(width = cell),
                )
                drawRoundRect(
                    color = dark,
                    topLeft = Offset(left(fx + 2), top(fy + 2)),
                    size = Size(cell * 3f, cell * 3f),
                    cornerRadius = CornerRadius(cell),
                )
            }
        }
    }

    private fun List<Double>.median(): Double = sorted()[size / 2]

    private fun perf(name: String, vararg pairs: Pair<String, Any>) {
        val payload = pairs.joinToString("|") { (k, v) -> "$k=$v" }
        Log.i(TAG, "PERF|batch8|$name|$payload")
    }

    private companion object {
        const val TAG = "Batch8Perf"
        const val PAYLOAD = "https://example.com/agallery/qr-benchmark-payload"
        const val CANVAS_PX = 900
        const val WARMUP = 5
        const val SAMPLES = 20
        val DENSITY = Density(2.75f)
    }
}
