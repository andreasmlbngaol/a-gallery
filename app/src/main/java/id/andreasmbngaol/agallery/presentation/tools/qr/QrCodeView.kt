package id.andreasmbngaol.agallery.presentation.tools.qr

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import id.andreasmbngaol.agallery.core.qr.QrMatrix
import id.andreasmbngaol.agallery.domain.model.qr.QrDotStyle
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Custom QR renderer. The matrix is rasterised once into an [ImageBitmap] per
 * (content, style, colours, logo, size) combination and then drawn as a single
 * image on the Compose Canvas.
 *
 * Drawing one rect/circle per module every frame was the original cost; the call
 * site also records the content into a [androidx.compose.ui.graphics.layer.GraphicsLayer]
 * on every invalidation (typing, slider changes, animation), so the per-module
 * display list was re-recorded constantly. One `drawImage` keeps both the draw and
 * the record cheap.
 *
 * Drawing per module with the [dotStyle] style (square / dot). For the dot style,
 * the three finder-pattern "eyes" are drawn as rounded shapes (not loose dots) so
 * they stay scanner-readable and look modern.
 *
 * The center logo (photo OR icon) is drawn SEAMLESSLY: QR modules in the logo
 * area are skipped (not drawn) so the logo blends with the background without a
 * white box -- important for transparent PNGs so no boxed "background" appears.
 * ECC level H (in [QrMatrix]) keeps the QR readable even when the center is
 * covered. The photo is center-cropped so it is not stretched.
 */
@Composable
fun QrCodeView(
    matrix: QrMatrix,
    dotStyle: QrDotStyle,
    darkColor: Color,
    lightColor: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    logoBitmap: ImageBitmap? = null,
    logoIcon: ImageVector? = null,
) {
    val logoPainter = logoIcon?.let { rememberVectorPainter(it) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val bitmap = remember(
        matrix, dotStyle, darkColor, lightColor, logoBitmap, logoPainter,
        sizePx, density, layoutDirection,
    ) {
        if (sizePx.width == 0 || sizePx.height == 0) {
            null
        } else {
            renderQrBitmap(
                matrix = matrix,
                dotStyle = dotStyle,
                darkColor = darkColor,
                lightColor = lightColor,
                logoBitmap = logoBitmap,
                logoPainter = logoPainter,
                density = density,
                layoutDirection = layoutDirection,
                widthPx = (sizePx.width * QR_RENDER_SCALE).roundToInt().coerceIn(1, QR_MAX_BITMAP_PX),
                heightPx = (sizePx.height * QR_RENDER_SCALE).roundToInt().coerceIn(1, QR_MAX_BITMAP_PX),
            )
        }
    }

    Spacer(
        modifier = modifier
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            )
            .onSizeChanged { sizePx = it }
            .drawBehind {
                bitmap?.let {
                    drawImage(
                        image = it,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    )
                }
            },
    )
}

/**
 * Renders the QR into a software bitmap. [QR_RENDER_SCALE] supersamples the
 * layout size so the export layer (recorded at up to 4x) does not upscale a
 * low-res bitmap; capped to bound memory.
 */
private fun renderQrBitmap(
    matrix: QrMatrix,
    dotStyle: QrDotStyle,
    darkColor: Color,
    lightColor: Color,
    logoBitmap: ImageBitmap?,
    logoPainter: Painter?,
    density: Density,
    layoutDirection: LayoutDirection,
    widthPx: Int,
    heightPx: Int,
): ImageBitmap {
    val bitmap = ImageBitmap(widthPx, heightPx)
    CanvasDrawScope().draw(
        density = density,
        layoutDirection = layoutDirection,
        canvas = Canvas(bitmap),
        size = Size(widthPx.toFloat(), heightPx.toFloat()),
    ) {
        drawQr(
            matrix = matrix,
            dotStyle = dotStyle,
            darkColor = darkColor,
            lightColor = lightColor,
            logoBitmap = logoBitmap,
            logoPainter = logoPainter,
        )
    }
    return bitmap
}

private fun DrawScope.drawQr(
    matrix: QrMatrix,
    dotStyle: QrDotStyle,
    darkColor: Color,
    lightColor: Color,
    logoBitmap: ImageBitmap?,
    logoPainter: Painter?,
) {
    val quiet = 2
    val n = matrix.size
    val dim = size.minDimension
    val total = n + quiet * 2
    val cell = dim / total
    val originX = (size.width - dim) / 2f
    val originY = (size.height - dim) / 2f

    fun left(x: Int): Float = originX + (quiet + x) * cell
    fun top(y: Int): Float = originY + (quiet + y) * cell
    fun isFinder(x: Int, y: Int): Boolean =
        (x < 7 && y < 7) || (x >= n - 7 && y < 7) || (x < 7 && y >= n - 7)

    val logoPresent = logoBitmap != null || logoPainter != null
    val logoSize = if (logoPresent) dim * 0.24f else 0f
    val logoLeft = originX + (dim - logoSize) / 2f
    val logoTop = originY + (dim - logoSize) / 2f
    val clearPad = cell * 0.6f
    val clearLeft = logoLeft - clearPad
    val clearTop = logoTop - clearPad
    val clearRight = logoLeft + logoSize + clearPad
    val clearBottom = logoTop + logoSize + clearPad

    drawRect(color = lightColor, topLeft = Offset(originX, originY), size = Size(dim, dim))

    for (y in 0 until n) {
        for (x in 0 until n) {
            if (!matrix.isDark(x, y)) continue
            if (dotStyle != QrDotStyle.SQUARE && isFinder(x, y)) continue
            val l = left(x)
            val t = top(y)
            if (logoPresent) {
                val cx = l + cell / 2f
                val cy = t + cell / 2f
                if (cx in clearLeft..clearRight && cy in clearTop..clearBottom) continue
            }
            when (dotStyle) {
                QrDotStyle.SQUARE ->
                    drawRect(darkColor, Offset(l, t), Size(cell, cell))
                QrDotStyle.DOTS ->
                    drawCircle(
                        color = darkColor,
                        radius = cell * 0.46f,
                        center = Offset(l + cell / 2f, t + cell / 2f),
                    )
            }
        }
    }

    if (dotStyle != QrDotStyle.SQUARE) {
        val eyes = listOf(0 to 0, n - 7 to 0, 0 to (n - 7))
        eyes.forEach { (fx, fy) ->
            val ringLeft = left(fx) + cell / 2f
            val ringTop = top(fy) + cell / 2f
            val ringSize = cell * 6f
            drawRoundRect(
                color = darkColor,
                topLeft = Offset(ringLeft, ringTop),
                size = Size(ringSize, ringSize),
                cornerRadius = CornerRadius(cell * 1.75f),
                style = Stroke(width = cell),
            )
            val inLeft = left(fx + 2)
            val inTop = top(fy + 2)
            val inSize = cell * 3f
            drawRoundRect(
                color = darkColor,
                topLeft = Offset(inLeft, inTop),
                size = Size(inSize, inSize),
                cornerRadius = CornerRadius(cell),
            )
        }
    }

    if (logoBitmap != null) {
        val srcDim = min(logoBitmap.width, logoBitmap.height)
        val srcX = (logoBitmap.width - srcDim) / 2
        val srcY = (logoBitmap.height - srcDim) / 2
        drawImage(
            image = logoBitmap,
            srcOffset = IntOffset(srcX, srcY),
            srcSize = IntSize(srcDim, srcDim),
            dstOffset = IntOffset(logoLeft.roundToInt(), logoTop.roundToInt()),
            dstSize = IntSize(logoSize.roundToInt(), logoSize.roundToInt()),
        )
    } else if (logoPainter != null) {
        translate(left = logoLeft, top = logoTop) {
            with(logoPainter) {
                draw(size = Size(logoSize, logoSize), colorFilter = ColorFilter.tint(darkColor))
            }
        }
    }
}

private const val QR_RENDER_SCALE = 2f
private const val QR_MAX_BITMAP_PX = 2048
