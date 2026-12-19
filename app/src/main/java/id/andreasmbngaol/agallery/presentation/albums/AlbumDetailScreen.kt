package id.andreasmbngaol.agallery.presentation.albums

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.navigation3.ui.LocalNavAnimatedContentScope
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
    // Hoisted above the `settled` gate so the saveable scroll position is
    // registered even while the grid is deferred during the transition. The
    // gate otherwise caused the restored position to be dropped whenever
    // NavDisplay recreated the destination composition after the transition.
    val gridState = rememberLazyGridState()
    val viewModel: GalleryViewModel = koinViewModel(key = "album_detail")
    LaunchedEffect(albumKey) {
        // The VM is shared between albums now, so drop any preview left over
        // from the previous one before switching the scope.
        viewModel.dismissPreview()
        viewModel.setScope(scope)
    }

    // While the shared-bounds container transform runs, composing the full
    // grid (paging load + first layout + backdrop capture) made album
    // enter/exit visibly lag. Show a plain background placeholder instead;
    // the grid composes once the transition settles (its paging load has
    // been warming in the VM meanwhile). `isRunning` alone is not enough:
    // it can still read false on the very first frame before NavDisplay
    // starts the transition, which let one grid frame sneak in and get
    // scaled as a ghost layer -- so latch through seen-running -> settled.
    val isTransitioning = if (LocalInspectionMode.current) {
        false
    } else {
        LocalNavAnimatedContentScope.current.transition.isRunning
    }
    var seenRunning by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(isTransitioning) {
        if (isTransitioning) {
            seenRunning = true
            settled = false
        } else if (seenRunning) {
            settled = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .sharedPhotoElement(key = "albumcover-$albumKey"),
    ) {
        if (!settled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
        } else {
            GalleryGridScreen(
                onMediaClick = onMediaClick,
                staticTitle = albumName,
                onBack = onBack,
                selectionEnabled = true,
                albumKey = albumKey,
                gridState = gridState,
                viewModel = viewModel,
            )
        }
    }
}
