package id.andreasmbngaol.agallery.domain.model.media

/**
 * A window of the ordered media list handed to the photo viewer.
 *
 * The viewer used to materialise the ENTIRE library before its first frame.
 * Instead the repository now returns only the slice around the tapped item:
 * [items] starts at absolute position [startOffset] in the full ordering.
 * Swiping to an edge asks for a wider window (see
 * [id.andreasmbngaol.agallery.domain.repository.MediaRepository.observeViewerMedia]).
 *
 * @property items Window contents in display order.
 * @property startOffset Absolute index of `items.first()` in the full ordering.
 * @property isWindowed False when the tapped item was not found in scope and
 *   the full list was returned as a fallback ([startOffset] is then 0).
 */
data class ViewerWindow(
    val items: List<MediaItem>,
    val startOffset: Int,
    val isWindowed: Boolean,
)
