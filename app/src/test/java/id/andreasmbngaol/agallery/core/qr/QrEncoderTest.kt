package id.andreasmbngaol.agallery.core.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrEncoderTest {

    @Test
    fun `blank content encodes to null`() {
        assertNull(QrEncoder.encode(""))
        assertNull(QrEncoder.encode("   "))
        assertNull(QrEncoder.encode("\n\t"))
    }

    @Test
    fun `short content yields a version-1 sized matrix`() {
        val matrix = QrEncoder.encode("HELLO")
        assertNotNull(matrix)
        // QR version 1 is 21 modules; sizes grow by 4 per version.
        assertEquals(21, matrix!!.size)
    }

    @Test
    fun `longer content yields a larger matrix`() {
        val small = QrEncoder.encode("HELLO")!!
        val large = QrEncoder.encode("https://example.com/a/rather/long/path?with=query&params=123456")!!
        assertTrue(large.size > small.size)
        assertEquals(1, large.size % 4)
    }

    @Test
    fun `finder patterns occupy the three corners`() {
        val m = QrEncoder.encode("finder check")!!
        // Top-left, top-right and bottom-left finder squares start dark.
        assertTrue(m.isDark(0, 0))
        assertTrue(m.isDark(m.size - 1, 0))
        assertTrue(m.isDark(0, m.size - 1))
        // Center of the top-left finder is dark too.
        assertTrue(m.isDark(3, 3))
    }

    @Test
    fun `encoding is deterministic`() {
        val a = QrEncoder.encode("same input")!!
        val b = QrEncoder.encode("same input")!!
        assertEquals(a.size, b.size)
        for (y in 0 until a.size) {
            for (x in 0 until a.size) {
                assertEquals(a.isDark(x, y), b.isDark(x, y))
            }
        }
    }

    @Test
    fun `different content produces a different matrix`() {
        val a = QrEncoder.encode("alpha")!!
        val b = QrEncoder.encode("beta!")!!
        var differs = a.size != b.size
        if (a.size == b.size) {
            outer@ for (y in 0 until a.size) {
                for (x in 0 until a.size) {
                    if (a.isDark(x, y) != b.isDark(x, y)) {
                        differs = true
                        break@outer
                    }
                }
            }
        }
        assertTrue(differs)
    }

    @Test
    fun `out of bounds modules are light`() {
        val m = QrEncoder.encode("bounds")!!
        assertEquals(false, m.isDark(-1, 0))
        assertEquals(false, m.isDark(0, -1))
        assertEquals(false, m.isDark(m.size, 0))
        assertEquals(false, m.isDark(0, m.size))
    }
}
