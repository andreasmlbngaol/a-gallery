package id.andreasmbngaol.agallery.presentation.viewer

import android.content.Context
import id.andreasmbngaol.agallery.core.qr.QrDetector
import id.andreasmbngaol.agallery.domain.model.media.MediaItem
import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import id.andreasmbngaol.agallery.domain.model.media.MediaType
import id.andreasmbngaol.agallery.domain.model.media.ViewerWindow
import id.andreasmbngaol.agallery.domain.model.settings.AppSettings
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.domain.usecase.ai.ObserveModelStatusUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.RemoveBackgroundUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.ConvertImageFormatUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.CopyMediaToAlbumUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.DeleteMediaUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.MoveMediaToAlbumUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.RemoveMetadataUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.RenameMediaUseCase
import id.andreasmbngaol.agallery.domain.usecase.favorite.ObserveFavoriteIdsUseCase
import id.andreasmbngaol.agallery.domain.usecase.favorite.ToggleFavoriteUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.GetAlbumsUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.GetMediaDetailsUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.ObserveViewerMediaUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.RefreshMediaUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.SetAlbumCoverUseCase
import id.andreasmbngaol.agallery.domain.usecase.settings.GetSettingsUseCase
import id.andreasmbngaol.agallery.domain.usecase.trash.MoveToTrashUseCase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoViewerViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val observeViewerMedia: ObserveViewerMediaUseCase = mockk()
    private val observeFavoriteIds: ObserveFavoriteIdsUseCase = mockk()
    private val getSettings: GetSettingsUseCase = mockk()

    private fun item(id: Long) = MediaItem(
        id = id,
        uri = "content://media/external/images/media/$id",
        displayName = "photo_$id.jpg",
        mimeType = "image/jpeg",
        type = MediaType.IMAGE,
        dateAddedEpochSeconds = id,
        bucketId = 1L,
        bucketName = "Camera",
    )

    private fun window(ids: List<Long>, startOffset: Int = 0, windowed: Boolean = true) =
        ViewerWindow(items = ids.map { item(it) }, startOffset = startOffset, isWindowed = windowed)

    private fun createViewModel() = PhotoViewerViewModel(
        appContext = mockk<Context>(relaxed = true),
        observeViewerMedia = observeViewerMedia,
        refreshMedia = mockk<RefreshMediaUseCase>(relaxed = true),
        observeFavoriteIds = observeFavoriteIds,
        getSettings = getSettings,
        getAlbums = mockk<GetAlbumsUseCase>(relaxed = true),
        getMediaDetails = mockk<GetMediaDetailsUseCase>(relaxed = true),
        toggleFavorite = mockk<ToggleFavoriteUseCase>(relaxed = true),
        moveToTrashUseCase = mockk<MoveToTrashUseCase>(relaxed = true),
        deleteMedia = mockk<DeleteMediaUseCase>(relaxed = true),
        renameMediaUseCase = mockk<RenameMediaUseCase>(relaxed = true),
        moveToAlbumUseCase = mockk<MoveMediaToAlbumUseCase>(relaxed = true),
        copyToAlbumUseCase = mockk<CopyMediaToAlbumUseCase>(relaxed = true),
        removeMetadataUseCase = mockk<RemoveMetadataUseCase>(relaxed = true),
        convertImageFormatUseCase = mockk<ConvertImageFormatUseCase>(relaxed = true),
        setAlbumCoverUseCase = mockk<SetAlbumCoverUseCase>(relaxed = true),
        qrDetector = mockk<QrDetector>(relaxed = true),
        removeBackgroundUseCase = mockk<RemoveBackgroundUseCase>(relaxed = true),
        observeModelStatus = mockk<ObserveModelStatusUseCase>(relaxed = true),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { observeFavoriteIds.invoke() } returns flowOf(listOf(1L))
        every { getSettings.invoke() } returns flowOf(AppSettings())
        every { observeViewerMedia.invoke(any(), any(), any(), any(), any()) } returns
            flowOf(window(listOf(7L)))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `startSession loads the window for the tapped photo`() = runTest(dispatcher) {
        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        assertEquals(listOf(7L), vm.media.value?.items?.map { it.id })
        verify(exactly = 1) {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 7L, 75, 75,
            )
        }
    }

    @Test
    fun `restarting the same session does not re-query`() = runTest(dispatcher) {
        // The production flow never completes; a completing flowOf would make
        // the job inactive and legitimately bypass the same-session guard.
        every { observeViewerMedia.invoke(any(), any(), any(), any(), any()) } returns
            MutableSharedFlow<ViewerWindow>()

        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        verify(exactly = 1) {
            observeViewerMedia.invoke(any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `extendWindow forward grows the after radius and re-queries`() = runTest(dispatcher) {
        every {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 7L, 75, 150,
            )
        } returns flowOf(window(listOf(7L, 8L, 9L)))

        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        vm.extendWindow(forward = true)
        advanceUntilIdle()

        assertEquals(listOf(7L, 8L, 9L), vm.media.value?.items?.map { it.id })
        verify(exactly = 1) {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 7L, 75, 150,
            )
        }
    }

    @Test
    fun `extendWindow backward is a no-op at the library start`() = runTest(dispatcher) {
        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        vm.extendWindow(forward = false) // startOffset == 0 in the stubbed window
        advanceUntilIdle()

        verify(exactly = 1) {
            observeViewerMedia.invoke(any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `extendWindow backward grows the before radius when offset is positive`() = runTest(dispatcher) {
        every { observeViewerMedia.invoke(any(), any(), any(), any(), any()) } returns
            flowOf(window(listOf(5L, 6L, 7L), startOffset = 700))
        every {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 7L, 150, 75,
            )
        } returns flowOf(window(listOf(3L, 4L, 5L, 6L, 7L), startOffset = 625))

        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        vm.extendWindow(forward = false)
        advanceUntilIdle()

        assertEquals(625, vm.media.value?.startOffset)
        verify(exactly = 1) {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 7L, 150, 75,
            )
        }
    }

    @Test
    fun `extendWindow is a no-op for the full-list fallback`() = runTest(dispatcher) {
        every { observeViewerMedia.invoke(any(), any(), any(), any(), any()) } returns
            flowOf(window(listOf(7L), windowed = false))

        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        vm.extendWindow(forward = true)
        vm.extendWindow(forward = false)
        advanceUntilIdle()

        verify(exactly = 1) {
            observeViewerMedia.invoke(any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `a new tapped photo resets the window radii`() = runTest(dispatcher) {
        every {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 7L, 75, 150,
            )
        } returns flowOf(window(listOf(7L, 8L)))
        every {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 9L, 75, 75,
            )
        } returns flowOf(window(listOf(9L)))

        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()
        vm.extendWindow(forward = true)
        advanceUntilIdle()

        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 9L)
        advanceUntilIdle()

        assertEquals(listOf(9L), vm.media.value?.items?.map { it.id })
        verify(exactly = 1) {
            observeViewerMedia.invoke(
                GallerySortOrder.DateDesc, MediaScope.Camera, 9L, 75, 75,
            )
        }
    }

    @Test
    fun `armed restore target peeks repeatedly until cleared`() = runTest(dispatcher) {
        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        // No arm yet: a fresh entry must open at the tapped photo.
        assertEquals(null, vm.peekRestoreTargetId(7L))

        vm.onPageChanged(9L)
        vm.armPageRestore()

        // Peeking is idempotent (composition restarts must not burn it).
        assertEquals(9L, vm.peekRestoreTargetId(7L))
        assertEquals(9L, vm.peekRestoreTargetId(7L))

        // A different tapped id never sees the lock, and does not consume it.
        assertEquals(null, vm.peekRestoreTargetId(42L))
        assertEquals(9L, vm.peekRestoreTargetId(7L))
    }

    @Test
    fun `page changes never drop the lock and explicit clear does`() = runTest(dispatcher) {
        val vm = createViewModel()
        vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle()

        vm.onPageChanged(9L)
        vm.armPageRestore()
        assertEquals(9L, vm.peekRestoreTargetId(7L))

        // The pager's settle transits through other pages after a restore;
        // none of those events may drop the lock (hence no clear-on-swipe).
        vm.onPageChanged(7L)
        vm.onPageChanged(10L)
        assertEquals(9L, vm.peekRestoreTargetId(7L))

        // Explicit clear (viewer popped off the back stack) disarms.
        vm.clearRestoreLock()
        assertEquals(null, vm.peekRestoreTargetId(7L))
    }

    @Test
    fun `stopSession cancels collection and stale tokens are ignored`() = runTest(dispatcher) {
        val shared = MutableSharedFlow<ViewerWindow>()
        every { observeViewerMedia.invoke(any(), any(), any(), any(), any()) } returns shared

        val vm = createViewModel()
        val token1 = vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 7L)
        advanceUntilIdle() // let the collector subscribe before emitting
        shared.emit(window(listOf(7L)))
        advanceUntilIdle()
        assertEquals(listOf(7L), vm.media.value?.items?.map { it.id })

        // Stale token (superseded by the second start) must not cancel.
        val token2 = vm.startSession(GallerySortOrder.DateDesc, MediaScope.Camera, tappedId = 8L)
        vm.stopSession(token1)
        advanceUntilIdle()
        shared.emit(window(listOf(8L)))
        advanceUntilIdle()
        assertEquals(listOf(8L), vm.media.value?.items?.map { it.id })

        // Current token stops collection: later emissions are dropped.
        vm.stopSession(token2)
        shared.emit(window(listOf(99L)))
        advanceUntilIdle()
        assertEquals(listOf(8L), vm.media.value?.items?.map { it.id })
    }
}
