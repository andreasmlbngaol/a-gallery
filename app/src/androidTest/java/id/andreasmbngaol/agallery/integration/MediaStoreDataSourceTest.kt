package id.andreasmbngaol.agallery.integration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.data.local.mediastore.MediaStoreDataSource
import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.e2e.TestSetup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real MediaStore integration over the seeded DCIM/Camera photos: counts,
 * paged windows, ordering symmetry, the viewer's count-before-tapped math
 * (Batch 5), and album aggregation.
 */
@RunWith(AndroidJUnit4::class)
class MediaStoreDataSourceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dataSource = MediaStoreDataSource(context)

    @Before
    fun setUp() {
        TestSetup.grantAllPermissions(context)
        TestSetup.ensureSeeded(context)
    }

    @Test
    fun countMatchesFullQuery() = runBlocking {
        val counted = dataSource.countMedia(emptySet(), MediaScope.Camera, null)
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        assertTrue("expected at least the seeded photos", counted >= TestSetup.SEED_COUNT)
        assertEquals(all.size, counted)
    }

    @Test
    fun pagedWindowsConcatToFullOrderedList() = runBlocking {
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val page1 = dataSource.queryMedia(5, 0, GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val page2 = dataSource.queryMedia(5, 5, GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)

        assertEquals(all.take(5).map { it.id }, page1.map { it.id })
        assertEquals(all.drop(5).take(5).map { it.id }, page2.map { it.id })
    }

    @Test
    fun ascendingOrderIsExactReverseOfDescending() = runBlocking {
        val desc = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val asc = dataSource.queryAllMedia(GallerySortOrder.DateAsc, emptySet(), MediaScope.Camera, null)
        assertEquals(desc.map { it.id }.reversed(), asc.map { it.id })
    }

    @Test
    fun countBeforeTappedEqualsIndexInBothDirections() = runBlocking {
        val desc = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val midIndex = desc.size / 2
        val tapped = desc[midIndex]

        val beforeDesc = dataSource.countMediaBeforeTapped(
            GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null, tapped.id,
        )
        assertEquals(midIndex, beforeDesc)

        val asc = dataSource.queryAllMedia(GallerySortOrder.DateAsc, emptySet(), MediaScope.Camera, null)
        val ascIndex = asc.indexOfFirst { it.id == tapped.id }
        val beforeAsc = dataSource.countMediaBeforeTapped(
            GallerySortOrder.DateAsc, emptySet(), MediaScope.Camera, null, tapped.id,
        )
        assertEquals(ascIndex, beforeAsc)
    }

    @Test
    fun countBeforeTappedIsNullForMissingItem() = runBlocking {
        assertNull(
            dataSource.countMediaBeforeTapped(
                GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null, Long.MAX_VALUE,
            ),
        )
    }

    @Test
    fun exclusionsRemoveItemsFromCountAndQuery() = runBlocking {
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val excludedId = all.first().id

        val counted = dataSource.countMedia(setOf(excludedId), MediaScope.Camera, null)
        val filtered = dataSource.queryAllMedia(
            GallerySortOrder.DateDesc, setOf(excludedId), MediaScope.Camera, null,
        )
        assertEquals(all.size - 1, counted)
        assertEquals(all.size - 1, filtered.size)
        assertTrue(filtered.none { it.id == excludedId })
    }

    @Test
    fun albumsContainCameraBucketWithSeededCount() = runBlocking {
        val albums = dataSource.queryAlbums(emptySet(), emptySet(), emptyMap())
        val camera = albums.firstOrNull { it.name == "Camera" }
        assertTrue("Camera album missing from $albums", camera != null)
        assertTrue(camera!!.itemCount >= TestSetup.SEED_COUNT)
    }
}
