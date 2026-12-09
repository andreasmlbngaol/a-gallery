package id.andreasmbngaol.agallery.presentation.gallery

import androidx.paging.PagingData
import id.andreasmbngaol.agallery.domain.model.media.MediaItem
import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import id.andreasmbngaol.agallery.domain.model.media.MediaType
import id.andreasmbngaol.agallery.domain.model.settings.AppSettings
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.domain.usecase.editing.CopyMediaToAlbumUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.DeleteMediaUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.MoveMediaToAlbumUseCase
import id.andreasmbngaol.agallery.domain.usecase.editing.RequestWriteAccessUseCase
import id.andreasmbngaol.agallery.domain.usecase.favorite.ObserveFavoriteIdsUseCase
import id.andreasmbngaol.agallery.domain.usecase.favorite.ToggleFavoriteUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.GetAlbumsUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.GetMediaPagingUseCase
import id.andreasmbngaol.agallery.domain.usecase.media.RefreshMediaUseCase
import id.andreasmbngaol.agallery.domain.usecase.settings.GetSettingsUseCase
import id.andreasmbngaol.agallery.domain.usecase.settings.SetSortOrderUseCase
import id.andreasmbngaol.agallery.domain.usecase.trash.MoveToTrashUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val getSettings: GetSettingsUseCase = mockk()
    private val getMediaPaging: GetMediaPagingUseCase = mockk()
    private val observeFavoriteIds: ObserveFavoriteIdsUseCase = mockk()
    private val setSortOrderPref: SetSortOrderUseCase = mockk(relaxed = true)
    private val refreshMedia: RefreshMediaUseCase = mockk(relaxed = true)

    private fun createViewModel() = GalleryViewModel(
        getSettings = getSettings,
        getMediaPaging = getMediaPaging,
        observeFavoriteIds = observeFavoriteIds,
        setSortOrderPref = setSortOrderPref,
        toggleFavorite = mockk<ToggleFavoriteUseCase>(relaxed = true),
        moveToTrashUseCase = mockk<MoveToTrashUseCase>(relaxed = true),
        deleteMedia = mockk<DeleteMediaUseCase>(relaxed = true),
        refreshMediaUseCase = refreshMedia,
        getAlbums = mockk<GetAlbumsUseCase>(relaxed = true),
        copyToAlbumUseCase = mockk<CopyMediaToAlbumUseCase>(relaxed = true),
        moveToAlbumUseCase = mockk<MoveMediaToAlbumUseCase>(relaxed = true),
        requestWriteAccess = mockk<RequestWriteAccessUseCase>(relaxed = true),
    )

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

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { getSettings.invoke() } returns
            flowOf(AppSettings(sortOrder = GallerySortOrder.DateDesc))
        every { observeFavoriteIds.invoke() } returns flowOf(emptyList())
        every { getMediaPaging.invoke(any(), any()) } returns flowOf(PagingData.empty())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `toggleSortOrder flips desc to asc`() = runTest(dispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.toggleSortOrder()
        advanceUntilIdle()

        coVerify(exactly = 1) { setSortOrderPref.invoke(GallerySortOrder.DateAsc) }
    }

    @Test
    fun `media access refresh fires only on false-to-true transitions`() = runTest(dispatcher) {
        val vm = createViewModel()

        vm.onMediaAccessChanged(false)
        vm.onMediaAccessChanged(false)
        verify(exactly = 0) { refreshMedia.invoke() }

        vm.onMediaAccessChanged(true)
        vm.onMediaAccessChanged(true)
        verify(exactly = 1) { refreshMedia.invoke() }

        vm.onMediaAccessChanged(false)
        vm.onMediaAccessChanged(true)
        verify(exactly = 2) { refreshMedia.invoke() }
    }

    @Test
    fun `preview item shows and dismisses`() = runTest(dispatcher) {
        val vm = createViewModel()
        assertNull(vm.previewItem.value)

        vm.showPreview(item(5L))
        assertEquals(5L, vm.previewItem.value?.id)

        vm.dismissPreview()
        assertNull(vm.previewItem.value)
    }

    @Test
    fun `setScope re-queries paging with the new scope`() = runTest(dispatcher) {
        val vm = createViewModel()
        val collecting = async { vm.media.first() }
        advanceUntilIdle()
        coVerify(atLeast = 1) {
            getMediaPaging.invoke(GallerySortOrder.DateDesc, MediaScope.Camera)
        }

        vm.setScope(MediaScope.Bucket(42L))
        advanceUntilIdle()
        coVerify(atLeast = 1) {
            getMediaPaging.invoke(GallerySortOrder.DateDesc, MediaScope.Bucket(42L))
        }
        collecting.cancel()
    }
}
