package id.andreasmbngaol.agallery.integration

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.data.local.room.AGalleryDatabase
import id.andreasmbngaol.agallery.data.local.room.entity.AlbumCoverEntity
import id.andreasmbngaol.agallery.data.local.room.entity.FavoriteEntity
import id.andreasmbngaol.agallery.data.local.room.entity.TrashedEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Room DAO round-trips on an in-memory database: favorites, trash purge window, covers. */
@RunWith(AndroidJUnit4::class)
class MediaDaoRoomTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AGalleryDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AGalleryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun favoritesAddObserveRemove() = runBlocking {
        val dao = db.mediaDao()
        assertTrue(dao.observeFavoriteIds().first().isEmpty())

        dao.addFavorite(FavoriteEntity(mediaId = 11L, createdAt = 100L))
        dao.addFavorite(FavoriteEntity(mediaId = 22L, createdAt = 200L))
        assertEquals(listOf(11L, 22L), dao.observeFavoriteIds().first())

        // Upsert: re-adding a favorite keeps a single row.
        dao.addFavorite(FavoriteEntity(mediaId = 11L, createdAt = 300L))
        assertEquals(listOf(11L, 22L), dao.observeFavoriteIds().first())

        dao.removeFavorite(11L)
        assertEquals(listOf(22L), dao.observeFavoriteIds().first())
    }

    @Test
    fun trashOrderingAndPurgeWindow() = runBlocking {
        val dao = db.mediaDao()
        dao.addTrashed(TrashedEntity(mediaId = 1L, uri = "content://1", trashedAt = 1_000L))
        dao.addTrashed(TrashedEntity(mediaId = 2L, uri = "content://2", trashedAt = 3_000L, isVideo = true, durationMs = 42L))
        dao.addTrashed(TrashedEntity(mediaId = 3L, uri = "content://3", trashedAt = 2_000L))

        // Newest first.
        assertEquals(listOf(2L, 3L, 1L), dao.observeTrashed().first().map { it.mediaId })

        val older = dao.getTrashedOlderThan(threshold = 2_500L)
        assertEquals(setOf(1L, 3L), older.map { it.mediaId }.toSet())
        assertTrue(dao.observeTrashed().first().first { it.mediaId == 2L }.isVideo)

        dao.purgeTrashedOlderThan(threshold = 2_500L)
        assertEquals(listOf(2L), dao.observeTrashed().first().map { it.mediaId })

        dao.removeTrashed(2L)
        assertTrue(dao.observeTrashed().first().isEmpty())
    }

    @Test
    fun albumCoverUpsertObserveRemove() = runBlocking {
        val dao = db.mediaDao()
        dao.setAlbumCover(AlbumCoverEntity(albumKey = "bucket:7", mediaId = 99L))
        dao.setAlbumCover(AlbumCoverEntity(albumKey = "bucket:8", mediaId = 100L))
        assertEquals(
            mapOf("bucket:7" to 99L, "bucket:8" to 100L),
            dao.observeAlbumCovers().first().associate { it.albumKey to it.mediaId },
        )

        dao.setAlbumCover(AlbumCoverEntity(albumKey = "bucket:7", mediaId = 55L))
        assertEquals(
            55L,
            dao.observeAlbumCovers().first().first { it.albumKey == "bucket:7" }.mediaId,
        )

        dao.removeAlbumCover("bucket:7")
        assertEquals(listOf("bucket:8"), dao.observeAlbumCovers().first().map { it.albumKey })
    }
}
