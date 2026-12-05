package id.andreasmbngaol.agallery.presentation.albums

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.domain.model.album.mediaScopeFromKey
import id.andreasmbngaol.agallery.presentation.animation.sharedPhotoElement
import id.andreasmbngaol.agallery.presentation.gallery.GalleryGridScreen
import id.andreasmbngaol.agallery.presentation.gallery.GalleryViewModel
import org.koin.androidx.compose.koinViewModel

/**
 * Single-album content screen -- REUSES [GalleryGridScreen] as-is (grid,
 * long-press preview, favorite/trash/delete, pull-to-refresh), just scoped to
 * [albumKey].
 *
 * The VM uses a FIXED key, so opening a different album reuses the same instance
 * (its scope is switched below). Keying it per album -- as this screen used to --
 * made the Activity-scoped ViewModelStore keep one [GalleryViewModel] per album
 * ever opened, each with its own `cachedIn` paging scope and MediaStore observer,
 * and nothing ever released them.
 *
 * The wrapper Box uses [sharedPhotoElement] with the same key as the cover in
 * AlbumsScreen -> container-transform transition: the album expands from its
 * tile to full screen.
 */
@Composable
fun AlbumDetailScreen(
    albumKey: String,
    albumName: String,
    onBack: () -> Unit,
    onMediaClick: (mediaId: Long, index: Int, sortOrder: GallerySortOrder) -> Unit,
) {
    val scope = remember(albumKey) { mediaScopeFromKey(albumKey) }
    val viewModel: GalleryViewModel = koinViewModel(key = "album_detail")
    LaunchedEffect(albumKey) {
        // The VM is shared between albums now, so drop any preview left over
        // from the previous one before switching the scope.
        viewModel.dismissPreview()
        viewModel.setScope(scope)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .sharedPhotoElement(key = "albumcover-$albumKey"),
    ) {
        GalleryGridScreen(
            onMediaClick = onMediaClick,
            staticTitle = albumName,
            onBack = onBack,
            selectionEnabled = true,
            albumKey = albumKey,
            viewModel = viewModel,
        )
    }
}
