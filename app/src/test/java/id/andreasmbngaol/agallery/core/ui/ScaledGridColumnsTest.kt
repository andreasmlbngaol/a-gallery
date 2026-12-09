package id.andreasmbngaol.agallery.core.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ScaledGridColumnsTest {

    @Test
    fun `phone width keeps the base column count`() {
        assertEquals(4, scaledGridColumns(base = 4, windowWidth = 360.dp))
        assertEquals(3, scaledGridColumns(base = 3, windowWidth = 411.dp))
    }

    @Test
    fun `widths below phone width never shrink below base`() {
        assertEquals(4, scaledGridColumns(base = 4, windowWidth = 320.dp))
        assertEquals(4, scaledGridColumns(base = 4, windowWidth = 180.dp))
    }

    @Test
    fun `tablet width doubles the columns`() {
        assertEquals(8, scaledGridColumns(base = 4, windowWidth = 720.dp))
        assertEquals(6, scaledGridColumns(base = 3, windowWidth = 720.dp))
    }

    @Test
    fun `half steps round to the nearest factor`() {
        // 540dp is exactly 1.5x the 360dp base -> rounds up to 2x.
        assertEquals(8, scaledGridColumns(base = 4, windowWidth = 540.dp))
        // 500dp is ~1.39x -> rounds down to 1x.
        assertEquals(4, scaledGridColumns(base = 4, windowWidth = 500.dp))
    }

    @Test
    fun `very wide windows are capped at 16 columns`() {
        assertEquals(16, scaledGridColumns(base = 4, windowWidth = 1920.dp))
        assertEquals(16, scaledGridColumns(base = 10, windowWidth = 1080.dp))
        assertEquals(16, scaledGridColumns(base = 3, windowWidth = 2560.dp))
    }

    @Test
    fun `cell size stays roughly constant across widths`() {
        // 4 columns at 360dp ~= 90dp cells; the scaled result at 1080dp
        // must land in the same ballpark (72-120dp).
        val cols = scaledGridColumns(base = 4, windowWidth = 1080.dp)
        val cell = 1080.dp / cols
        assertEquals(true, cell >= 72.dp && cell <= 120.dp)
    }
}
