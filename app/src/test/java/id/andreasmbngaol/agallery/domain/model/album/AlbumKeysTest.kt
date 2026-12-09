package id.andreasmbngaol.agallery.domain.model.album

import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumKeysTest {

    @Test
    fun `smart scopes round-trip through their keys`() {
        val scopes = listOf(
            MediaScope.AllMedia,
            MediaScope.Camera,
            MediaScope.AllVideos,
            MediaScope.Screenshots,
            MediaScope.ScreenRecordings,
            MediaScope.Favorites,
            MediaScope.Trash,
        )
        for (scope in scopes) {
            assertEquals(scope, mediaScopeFromKey(scope.albumKey()))
        }
    }

    @Test
    fun `bucket scopes round-trip through their keys`() {
        val scope = MediaScope.Bucket(123456789L)
        assertEquals("bucket:123456789", scope.albumKey())
        assertEquals(scope, mediaScopeFromKey(scope.albumKey()))
        assertEquals("bucket:42", bucketAlbumKey(42L))
    }

    @Test
    fun `unknown keys fall back to Camera`() {
        assertEquals(MediaScope.Camera, mediaScopeFromKey("nope"))
        assertEquals(MediaScope.Camera, mediaScopeFromKey(""))
        assertEquals(MediaScope.Camera, mediaScopeFromKey("RECENT"))
    }

    @Test
    fun `malformed bucket keys resolve to bucket zero`() {
        assertEquals(MediaScope.Bucket(0L), mediaScopeFromKey("bucket:abc"))
        assertEquals(MediaScope.Bucket(0L), mediaScopeFromKey("bucket:"))
        assertEquals(MediaScope.Bucket(-5L), mediaScopeFromKey("bucket:-5"))
    }

    @Test
    fun `locked keys are exactly recent videos favorites`() {
        assertEquals(
            setOf(ALBUM_KEY_RECENT, ALBUM_KEY_VIDEOS, ALBUM_KEY_FAVORITES),
            LOCKED_PIN_ALBUM_KEYS,
        )
    }

    @Test
    fun `default pins exclude recordings and include every locked key`() {
        assertFalse(DEFAULT_PINNED_ALBUM_KEYS.contains(ALBUM_KEY_RECORDINGS))
        assertTrue(DEFAULT_PINNED_ALBUM_KEYS.containsAll(LOCKED_PIN_ALBUM_KEYS))
        assertEquals(DEFAULT_PINNED_ALBUM_KEYS.size, DEFAULT_PINNED_ALBUM_KEYS.distinct().size)
    }
}
