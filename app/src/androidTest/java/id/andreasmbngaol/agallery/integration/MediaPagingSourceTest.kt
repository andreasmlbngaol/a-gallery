package id.andreasmbngaol.agallery.integration

import android.content.Context
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.data.local.mediastore.MediaStoreDataSource
import id.andreasmbngaol.agallery.data.paging.MediaPagingSource
import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.e2e.TestSetup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Placeholder arithmetic of [MediaPagingSource] against the real seeded
 * library: itemsBefore/itemsAfter must line up with the full ordering so a
 * grid tap index is valid in the viewer, and the refresh key must map an
 * anchor position back to its page.
 */
@RunWith(AndroidJUnit4::class)
class MediaPagingSourceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dataSource = MediaStoreDataSource(context)

    @Before
    fun setUp() {
        TestSetup.grantAllPermissions(context)
        TestSetup.ensureSeeded(context)
    }

    private fun source() = MediaPagingSource(
        dataSource = dataSource,
        sortOrder = GallerySortOrder.DateDesc,
        excludeIds = emptySet(),
        scope = MediaScope.Camera,
        includeIds = null,
    )

    @Test
    fun refreshLoadsFirstPageWithPlaceholders() = runBlocking {
        val total = dataSource.countMedia(emptySet(), MediaScope.Camera, null)
        val page = source().load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = MediaPagingSource.PAGE_SIZE, placeholdersEnabled = true),
        ) as PagingSource.LoadResult.Page

        assertNull(page.prevKey)
        assertEquals(0, page.itemsBefore)
        assertEquals(minOf(MediaPagingSource.PAGE_SIZE, total), page.data.size)
        assertEquals(total - page.data.size, page.itemsAfter)
        if (total > MediaPagingSource.PAGE_SIZE) {
            assertEquals(1, page.nextKey)
        } else {
            assertNull(page.nextKey)
        }
    }

    @Test
    fun appendLoadReportsAbsolutePosition() = runBlocking {
        val total = dataSource.countMedia(emptySet(), MediaScope.Camera, null)
        val src = source()
        if (total <= MediaPagingSource.PAGE_SIZE) return@runBlocking // not enough items on this device

        val page = src.load(
            PagingSource.LoadParams.Append(key = 1, loadSize = MediaPagingSource.PAGE_SIZE, placeholdersEnabled = true),
        ) as PagingSource.LoadResult.Page

        assertEquals(0, page.prevKey)
        assertEquals(MediaPagingSource.PAGE_SIZE, page.itemsBefore)
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        assertEquals(
            all.drop(MediaPagingSource.PAGE_SIZE).take(MediaPagingSource.PAGE_SIZE).map { it.id },
            page.data.map { it.id },
        )
    }

    @Test
    fun emptyScopeLoadsEmptyPage() = runBlocking {
        val empty = MediaPagingSource(
            dataSource = dataSource,
            sortOrder = GallerySortOrder.DateDesc,
            excludeIds = emptySet(),
            scope = MediaScope.Bucket(999_999_999L),
            includeIds = null,
        )
        val page = empty.load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = MediaPagingSource.PAGE_SIZE, placeholdersEnabled = true),
        ) as PagingSource.LoadResult.Page

        assertTrue(page.data.isEmpty())
        assertNull(page.nextKey)
        assertEquals(0, page.itemsAfter)
    }

    @Test
    fun refreshKeyMapsAnchorToPage() {
        val config = PagingConfig(pageSize = MediaPagingSource.PAGE_SIZE)
        val state = PagingState<Int, id.andreasmbngaol.agallery.domain.model.media.MediaItem>(
            pages = emptyList(),
            anchorPosition = 130,
            config = config,
            leadingPlaceholderCount = 0,
        )
        assertEquals(2, source().getRefreshKey(state))
        assertNotNull(source().getRefreshKey(state))
    }

    @Test
    fun refreshKeyIsNullWithoutAnchor() {
        val config = PagingConfig(pageSize = MediaPagingSource.PAGE_SIZE)
        val state = PagingState<Int, id.andreasmbngaol.agallery.domain.model.media.MediaItem>(
            pages = emptyList(),
            anchorPosition = null,
            config = config,
            leadingPlaceholderCount = 0,
        )
        assertNull(source().getRefreshKey(state))
    }
}
