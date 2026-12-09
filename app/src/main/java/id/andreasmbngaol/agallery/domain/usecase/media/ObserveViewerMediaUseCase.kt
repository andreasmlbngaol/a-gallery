package id.andreasmbngaol.agallery.domain.usecase.media

import id.andreasmbngaol.agallery.domain.model.media.MediaScope
import id.andreasmbngaol.agallery.domain.model.media.ViewerWindow
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow

/**
 * Reactive viewer window around the tapped item. Only the slice
 * `[tappedIndex - radiusBefore, tappedIndex + radiusAfter]` is materialised;
 * widening the radii grows the window as the user swipes towards an edge.
 */
class ObserveViewerMediaUseCase(
    private val repository: MediaRepository,
) {
    operator fun invoke(
        sortOrder: GallerySortOrder,
        scope: MediaScope,
        tappedId: Long,
        radiusBefore: Int,
        radiusAfter: Int,
    ): Flow<ViewerWindow> = repository.observeViewerMedia(
        sortOrder = sortOrder,
        scope = scope,
        tappedId = tappedId,
        radiusBefore = radiusBefore,
        radiusAfter = radiusAfter,
    )
}
