package id.andreasmbngaol.agallery.integration

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.data.local.mediastore.ImageFormatConverter
import id.andreasmbngaol.agallery.data.local.mediastore.MediaDetailsReader
import id.andreasmbngaol.agallery.data.local.mediastore.MediaStoreDataSource
import id.andreasmbngaol.agallery.data.local.mediastore.MediaStoreEditor
import id.andreasmbngaol.agallery.data.local.mediastore.MetadataRemover
import id.andreasmbngaol.agallery.data.local.room.AGalleryDatabase
import id.andreasmbngaol.agallery.data.local.room.entity.FavoriteEntity
import id.andreasmbngaol.agallery.data.repository.MediaRepositoryImpl
import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.e2e.TestSetup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Batch 5 end-to-end at the repository layer with the real MediaStore +
 * in-memory Room: the viewer window is the slice around the tapped item,
 * a missing tapped id falls back to the full list, and the Favorites scope
 * windows over favorite ids only.
 */
@RunWith(AndroidJUnit4::class)
class MediaRepositoryViewerWindowTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AGalleryDatabase
    private lateinit var repository: MediaRepositoryImpl
    private lateinit var dataSource: MediaStoreDataSource

    @Before
    fun setUp() {
        TestSetup.grantAllPermissions(context)
        TestSetup.ensureSeeded(context)
        db = Room.inMemoryDatabaseBuilder(context, AGalleryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dataSource = MediaStoreDataSource(context)
        repository = MediaRepositoryImpl(
            mediaStore = dataSource,
            editor = MediaStoreEditor(context),
            detailsReader = MediaDetailsReader(context),
            metadataRemover = MetadataRemover(context),
            formatConverter = ImageFormatConverter(context),
            mediaDao = db.mediaDao(),
        )
    }

    @org.junit.After
    fun tearDown() {
        db.close()
    }

    @Test
    fun windowIsSliceAroundTappedItem() = runBlocking {
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val tappedIndex = all.size / 2
        val tapped = all[tappedIndex]

        val window = withTimeout(15_000) {
            repository.observeViewerMedia(
                sortOrder = GallerySortOrder.DateDesc,
                scope = MediaScope.Camera,
                tappedId = tapped.id,
                radiusBefore = 2,
                radiusAfter = 2,
            ).first()
        }

        assertTrue(window.isWindowed)
        assertEquals(maxOf(0, tappedIndex - 2), window.startOffset)
        assertEquals(
            all.drop(window.startOffset).take(5).map { it.id },
            window.items.map { it.id },
        )
        assertTrue(window.items.any { it.id == tapped.id })
    }

    @Test
    fun missingTappedIdFallsBackToFullList() = runBlocking {
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)

        val window = withTimeout(15_000) {
            repository.observeViewerMedia(
                sortOrder = GallerySortOrder.DateDesc,
                scope = MediaScope.Camera,
                tappedId = Long.MAX_VALUE,
                radiusBefore = 2,
                radiusAfter = 2,
            ).first()
        }

        assertFalse(window.isWindowed)
        assertEquals(0, window.startOffset)
        assertEquals(all.map { it.id }, window.items.map { it.id })
    }

    @Test
    fun favoritesScopeWindowsOverFavoritesOnly() = runBlocking {
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val favIds = all.take(3).map { it.id }
        favIds.forEach { db.mediaDao().addFavorite(FavoriteEntity(mediaId = it, createdAt = it)) }

        val window = withTimeout(15_000) {
            repository.observeViewerMedia(
                sortOrder = GallerySortOrder.DateDesc,
                scope = MediaScope.Favorites,
                tappedId = favIds[1],
                radiusBefore = 1,
                radiusAfter = 1,
            ).first()
        }

        assertTrue(window.isWindowed)
        assertEquals(favIds, window.items.map { it.id })
    }

    @Test
    fun trashedItemsAreExcludedFromWindow() = runBlocking {
        val all = dataSource.queryAllMedia(GallerySortOrder.DateDesc, emptySet(), MediaScope.Camera, null)
        val tapped = all[all.size / 2]
        // Marker-only trash (no file move) so other tests' seed stays intact;
        // the repository's exclusion path only reads the DAO ids.
        db.mediaDao().addTrashed(
            id.andreasmbngaol.agallery.data.local.room.entity.TrashedEntity(
                mediaId = all[0].id,
                uri = all[0].uri,
                trashedAt = System.currentTimeMillis(),
            ),
        )
        val window = withTimeout(15_000) {
            repository.observeViewerMedia(
                sortOrder = GallerySortOrder.DateDesc,
                scope = MediaScope.Camera,
                tappedId = tapped.id,
                radiusBefore = 100,
                radiusAfter = 100,
            ).first()
        }
        assertTrue(window.items.none { it.id == all[0].id })
    }
}
