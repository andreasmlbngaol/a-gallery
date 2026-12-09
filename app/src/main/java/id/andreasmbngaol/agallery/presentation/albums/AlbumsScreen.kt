package id.andreasmbngaol.agallery.presentation.albums

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.bold.CaretRight
import com.adamglin.phosphoricons.bold.PushPin
import com.adamglin.phosphoricons.bold.PushPinSlash
import com.adamglin.phosphoricons.bold.Trash
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.Capsule
import id.andreasmbngaol.agallery.R
import id.andreasmbngaol.agallery.core.image.MediaStoreThumbnail
import id.andreasmbngaol.agallery.core.ui.EdgeEffectTopBarScaffold
import id.andreasmbngaol.agallery.core.ui.HomeBottomBarInset
import id.andreasmbngaol.agallery.core.ui.ScreenTopBarHeight
import id.andreasmbngaol.agallery.core.ui.drawsBackdrop
import id.andreasmbngaol.agallery.core.ui.rememberScaledGridColumns
import id.andreasmbngaol.agallery.core.ui.usesBlur
import id.andreasmbngaol.agallery.core.ui.usesLens
import id.andreasmbngaol.agallery.domain.model.album.Album
import id.andreasmbngaol.agallery.domain.model.settings.ComponentStyle
import id.andreasmbngaol.agallery.domain.model.settings.EdgeEffectMode
import id.andreasmbngaol.agallery.domain.model.album.LOCKED_PIN_ALBUM_KEYS
import id.andreasmbngaol.agallery.presentation.animation.sharedPhotoElement
import org.koin.androidx.compose.koinViewModel

/**
 * Albums tab. A 3-column grid with two sections: "Pinned" (smart albums + folders
 * the user pinned) and "More" (the remaining folders, sorted by name).
 *
 * ## Hold interactions (mirroring the long-press in GalleryGridScreen)
 *
 * - Tap a tile -> open the detail screen (scoped grid).
 * - Long-press a tile (without dragging) -> enter PREVIEW mode: the card "steps
 *   forward" (scale-up spring) in the center of the screen, the grid background
 *   is blurred, and a SINGLE Pin/Unpin button appears. The bottom nav bar closes
 *   automatically via the [onPreviewActiveChange] callback (just like photo-hold
 *   in the gallery).
 * - Long-press a pinned tile + DRAG -> enter in-place REORDER mode: the held
 *   card follows the finger while the other cards in the Pinned section reflow.
 *   Release the finger -> commit the new order to the VM. No separate screen.
 */
@Composable
fun AlbumsScreen(
    edgeEffectMode: EdgeEffectMode?,
    componentStyle: ComponentStyle,
    onAlbumClick: (albumKey: String, name: String) -> Unit,
    onOpenTrash: () -> Unit = {},
    onPreviewActiveChange: (Boolean) -> Unit = {},
    isActive: Boolean = true,
    sharedBackdrop: LayerBackdrop? = null,
) {
    val viewModel: AlbumsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gridColumns by viewModel.gridColumns.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    var lastContent by remember { mutableStateOf<AlbumsUiState.Content?>(null) }
    LaunchedEffect(state) { (state as? AlbumsUiState.Content)?.let { lastContent = it } }
    val effectiveState: AlbumsUiState =
        if (state is AlbumsUiState.Loading) lastContent ?: state else state

    var holdingAlbum by remember { mutableStateOf<Pair<Album, Boolean>?>(null) }
    var draggingKey by remember { mutableStateOf<String?>(null) }

    val previewOverlayActive = holdingAlbum != null && draggingKey == null

    val onPreviewActive = rememberUpdatedState(onPreviewActiveChange)
    val setHolding: (Pair<Album, Boolean>?) -> Unit = { value ->
        holdingAlbum = value
        onPreviewActive.value(value != null && draggingKey == null)
    }
    val setDragging: (String?) -> Unit = { value ->
        draggingKey = value
        onPreviewActive.value(holdingAlbum != null && value == null)
    }
    DisposableEffect(Unit) {
        onDispose { onPreviewActive.value(false) }
    }

    val pinnedRaw = (effectiveState as? AlbumsUiState.Content)?.pinned.orEmpty()
    val pinnedList: SnapshotStateList<Album> = remember { pinnedRaw.toMutableStateList() }
    LaunchedEffect(pinnedRaw, draggingKey) {
        if (draggingKey == null) {
            pinnedList.clear()
            pinnedList.addAll(pinnedRaw)
        }
    }

    val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val gridState = rememberLazyGridState()

    val screenFocus = remember { FocusRequester() }
    LaunchedEffect(isActive) {
        if (isActive) screenFocus.requestFocus()
    }

    // As a home tab the scaffold already captures this content into its
    // shared backdrop; only capture our own when standalone.
    val ownOverlayBackdrop = rememberLayerBackdrop()
    val overlayBackdrop = sharedBackdrop ?: ownOverlayBackdrop

    EdgeEffectTopBarScaffold(
        title = stringResource(R.string.tab_albums),
        edgeEffectMode = edgeEffectMode,
        backdropCaptured = componentStyle.drawsBackdrop(),
    ) { contentModifier ->
        Box(
            modifier = contentModifier
                .fillMaxSize()
                .focusRequester(screenFocus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (event.key == Key.Escape && holdingAlbum != null) {
                        setHolding(null)
                        true
                    } else {
                        false
                    }
                },
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(rememberScaledGridColumns(gridColumns)),
                contentPadding = PaddingValues(
                    start = safeDrawing.calculateStartPadding(layoutDirection) + 12.dp,
                    end = safeDrawing.calculateEndPadding(layoutDirection) + 12.dp,
                    top = safeDrawing.calculateTopPadding() + ScreenTopBarHeight + 8.dp,
                    bottom = safeDrawing.calculateBottomPadding() + 12.dp + HomeBottomBarInset,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (sharedBackdrop == null) Modifier.layerBackdrop(overlayBackdrop) else Modifier)
                    .then(if (previewOverlayActive) Modifier.blur(20.dp) else Modifier)
                    .graphicsLayer { alpha = if (previewOverlayActive) 0.9f else 1f },
            ) {
                when (effectiveState) {
                    is AlbumsUiState.Content -> {
                        if (pinnedList.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SectionHeader(stringResource(R.string.albums_pinned))
                            }
                            items(
                                items = pinnedList,
                                key = { "pin:${it.key}" },
                            ) { album ->
                                val isDragging = album.key == draggingKey
                                PinnedAlbumCard(
                                    album = album,
                                    isDragging = isDragging,
                                    gridState = gridState,
                                    pinnedList = pinnedList,
                                    onClick = { onAlbumClick(album.key, album.name) },
                                    onLongPressStart = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        setHolding(album to true)
                                    },
                                    onDragEnter = {
                                        setHolding(null)
                                        setDragging(album.key)
                                    },
                                    onDragCommit = {
                                        val order = pinnedList.map { it.key }
                                        setDragging(null)
                                        viewModel.setOrder(order)
                                    },
                                )
                            }
                        }
                        if (effectiveState.more.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SectionHeader(stringResource(R.string.action_more))
                            }
                            items(
                                items = effectiveState.more,
                                key = { "more:${it.key}" },
                            ) { album ->
                                MoreAlbumCard(
                                    album = album,
                                    onClick = { onAlbumClick(album.key, album.name) },
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        setHolding(album to false)
                                    },
                                )
                            }
                        }
                        effectiveState.trash?.let { trashAlbum ->
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "trash-row",
                            ) {
                                TrashRow(
                                    countText = if (trashAlbum.photoCount == 0) stringResource(R.string.albums_trash_empty)
                                        else pluralStringResource(R.plurals.item_count, trashAlbum.photoCount, trashAlbum.photoCount),
                                    onClick = onOpenTrash,
                                )
                            }
                        }
                    }
                    is AlbumsUiState.Empty -> {
                        item(span = { GridItemSpan(maxLineSpan) }) { EmptyState() }
                    }
                    is AlbumsUiState.Loading -> Unit
                }
            }

            holdingAlbum?.takeIf { draggingKey == null }?.let { (album, isPinned) ->
                HoldPreviewOverlay(
                    album = album,
                    isPinned = isPinned,
                    isLocked = album.key in LOCKED_PIN_ALBUM_KEYS,
                    style = componentStyle,
                    backdrop = overlayBackdrop,
                    onDismiss = { setHolding(null) },
                    onPin = {
                        viewModel.pin(album.key)
                        setHolding(null)
                    },
                    onUnpin = {
                        viewModel.unpin(album.key)
                        setHolding(null)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MoreAlbumCard(
    album: Album,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    !event.isAltPressed &&
                    !event.isCtrlPressed &&
                    !event.isMetaPressed &&
                    event.key == Key.P
                ) {
                    onLongPress()
                    true
                } else {
                    false
                }
            }
            .then(
                if (isFocused) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
            ),
    ) {
        AlbumCardBody(album = album)
    }
}

/**
 * A card in the "Pinned" section. Besides the usual tap & long-press, this card
 * also listens for a DRAG-after-long-press gesture
 * (detectDragGesturesAfterLongPress) -- if the user holds and then DRAGS, this
 * card moves in place directly in the grid without a separate reorder overlay.
 */
@Composable
private fun PinnedAlbumCard(
    album: Album,
    isDragging: Boolean,
    gridState: LazyGridState,
    pinnedList: SnapshotStateList<Album>,
    onClick: () -> Unit,
    onLongPressStart: () -> Unit,
    onDragEnter: () -> Unit,
    onDragCommit: () -> Unit,
) {
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var isFocused by remember { mutableStateOf(false) }

    val onClickLatest by rememberUpdatedState(onClick)
    val onLongPressStartLatest by rememberUpdatedState(onLongPressStart)
    val onDragEnterLatest by rememberUpdatedState(onDragEnter)
    val onDragCommitLatest by rememberUpdatedState(onDragCommit)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 2f else 0f)
            .graphicsLayer {
                if (isDragging) {
                    translationX = dragOffset.x
                    translationY = dragOffset.y
                    scaleX = 1.04f
                    scaleY = 1.04f
                    clip = false
                    shadowElevation = 16f
                }
            }
            .onFocusChanged { isFocused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (event.isAltPressed || event.isCtrlPressed || event.isMetaPressed) return@onKeyEvent false
                when (event.key) {
                    Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                        onClickLatest()
                        true
                    }
                    Key.P -> {
                        onLongPressStartLatest()
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .then(
                if (isFocused) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                } else {
                    Modifier
                },
            )
            .pointerInput(album.key, pinnedList.size) {
                val slop = viewConfiguration.touchSlop
                val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val outcome = awaitLongPressOrTap(down.id, longPressTimeoutMs, slop)
                    when (outcome) {
                        LongPressOutcome.Tap -> {
                            onClickLatest()
                            return@awaitEachGesture
                        }
                        LongPressOutcome.Cancel -> return@awaitEachGesture
                        LongPressOutcome.LongPress -> Unit
                    }
                    onLongPressStartLatest()
                    var totalMove = Offset.Zero
                    var dragActive = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.positionChange()
                        if (!dragActive) {
                            totalMove += delta
                            if (totalMove.getDistance() > slop) {
                                dragActive = true
                                dragOffset = Offset.Zero
                                onDragEnterLatest()
                            }
                        }
                        if (dragActive) {
                            change.consume()
                            dragOffset += delta
                            val myIndex = pinnedList.indexOfFirst { it.key == album.key }
                            if (myIndex < 0) continue
                            val myItemInfo = gridState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.key == "pin:${album.key}" } ?: continue
                            val centerX = myItemInfo.offset.x + myItemInfo.size.width / 2 + dragOffset.x.toInt()
                            val centerY = myItemInfo.offset.y + myItemInfo.size.height / 2 + dragOffset.y.toInt()
                            val targetItem = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                val key = info.key as? String ?: return@firstOrNull false
                                if (!key.startsWith("pin:") || key == "pin:${album.key}") return@firstOrNull false
                                val ox = info.offset.x
                                val oy = info.offset.y
                                centerX in ox..(ox + info.size.width) &&
                                    centerY in oy..(oy + info.size.height)
                            }
                            val targetKey = (targetItem?.key as? String)?.removePrefix("pin:")
                            val targetIndex = pinnedList.indexOfFirst { it.key == targetKey }
                            if (targetItem != null && targetIndex >= 0 && targetIndex != myIndex) {
                                val newHome = targetItem.offset
                                val oldHome = myItemInfo.offset
                                dragOffset = Offset(
                                    x = (oldHome.x - newHome.x) + dragOffset.x,
                                    y = (oldHome.y - newHome.y) + dragOffset.y,
                                )
                                val moved = pinnedList.removeAt(myIndex)
                                pinnedList.add(targetIndex, moved)
                            }
                        }
                    }
                    if (dragActive) {
                        dragOffset = Offset.Zero
                        onDragCommitLatest()
                    }
                }
            },
    ) {
        AlbumCardBody(album = album)
    }
}

/** Result of long-press vs tap vs cancel detection in [awaitLongPressOrTap]. */
private enum class LongPressOutcome { LongPress, Tap, Cancel }

/**
 * Waits until one of the following happens:
 *  - Pointer stays still >= [timeoutMs] -> [LongPressOutcome.LongPress].
 *  - Pointer up within the slop bounds -> [LongPressOutcome.Tap].
 *  - Pointer moves > slop before the timeout -> [LongPressOutcome.Cancel].
 */
private suspend fun AwaitPointerEventScope.awaitLongPressOrTap(
    pointerId: androidx.compose.ui.input.pointer.PointerId,
    timeoutMs: Long,
    slop: Float,
): LongPressOutcome {
    var totalMove = Offset.Zero
    val start = System.currentTimeMillis()
    while (true) {
        val remaining = timeoutMs - (System.currentTimeMillis() - start)
        if (remaining <= 0) return LongPressOutcome.LongPress
        val event = try {
            withTimeoutOrNull(remaining) { awaitPointerEvent() }
        } catch (_: Throwable) {
            null
        } ?: return LongPressOutcome.LongPress
        val change = event.changes.firstOrNull { it.id == pointerId } ?: return LongPressOutcome.Cancel
        if (!change.pressed) return LongPressOutcome.Tap
        totalMove += change.positionChange()
        if (totalMove.getDistance() > slop) return LongPressOutcome.Cancel
    }
}

@Composable
private fun AlbumCardBody(album: Album) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .sharedPhotoElement(key = "albumcover-${album.key}")
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (album.coverUri != null) {
            AsyncImage(
                // loadThumbnail instead of the default fetcher: a plain uri
                // would decode the full-resolution photo for a ~110dp cover.
                model = MediaStoreThumbnail(
                    uri = album.coverUri,
                    isVideo = album.photoCount == 0,
                ),
                contentDescription = album.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = album.name,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        // Keep the name on ONE line and truncate mid-word with an ellipsis
        // ("AGallery Enh\u2026") instead of wrapping/dropping the last word.
        // softWrap = false stops the line from breaking at the space so the
        // ellipsis lands on the character that overflows, not the word boundary.
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
    Text(
        text = albumSubtitle(album),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

/**
 * Album subtitle: photo & video counts.
 *
 * The 3-column grid makes cards narrow, so the old single-line format
 * ("5 photos, 2 videos") often gets truncated. Solution: when both types exist,
 * show TWO LINES. Paired with `maxLines = 2` on the consuming Text so all the
 * info fits without an ellipsis.
 */
@Composable
private fun albumSubtitle(album: Album): String {
    val p = album.photoCount
    val v = album.videoCount
    return when {
        p > 0 && v > 0 -> stringResource(R.string.album_photos_videos, p, v)
        p > 0 -> stringResource(R.string.album_photos_only, p)
        v > 0 -> stringResource(R.string.album_videos_only, v)
        else -> stringResource(R.string.album_no_photos)
    }
}

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.albums_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Overlay shown while an album is held (without dragging). Mirrors the
 * long-press pattern in
 * [id.andreasmbngaol.agallery.presentation.gallery.GalleryGridScreen]:
 *  - 45% dark background + tap-outside to dismiss.
 *  - The card "steps forward" (spring from scale 0.85 -> 1.0) in the center.
 *  - A single Pin/Unpin pill button below the card.
 */
@Composable
private fun HoldPreviewOverlay(
    album: Album,
    isPinned: Boolean,
    isLocked: Boolean,
    style: ComponentStyle,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    onPin: () -> Unit,
    onUnpin: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(10f)
            .background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onDismiss() })
            },
        contentAlignment = Alignment.Center,
    ) {
        val enterScale = remember { Animatable(0.85f) }
        LaunchedEffect(Unit) {
            enterScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .graphicsLayer {
                    scaleX = enterScale.value
                    scaleY = enterScale.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* no-op */ },
        ) {
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (album.coverUri != null) {
                    AsyncImage(
                        model = MediaStoreThumbnail(
                            uri = album.coverUri,
                            isVideo = album.photoCount == 0,
                        ),
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
                Text(
                    text = albumSubtitle(album),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
            val pillShape = RoundedCornerShape(percent = 50)
            val pillModifier = if (style.drawsBackdrop()) {
                Modifier
                    .clip(pillShape)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            if (style.usesBlur()) {
                                blur(4.dp.toPx())
                            }
                            if (style.usesLens()) {
                                lens(12.dp.toPx(), 16.dp.toPx())
                            }
                        },
                        onDrawSurface = {
                            drawRect(
                                Color.White.copy(
                                    alpha = if (style == ComponentStyle.FROSTED) 0.3f else 0.18f,
                                ),
                            )
                        },
                    )
            } else {
                Modifier
                    .clip(pillShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            }

            if (!(isPinned && isLocked)) {
                Row(
                    modifier = pillModifier
                        .clickable { if (isPinned) onUnpin() else onPin() }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = if (isPinned) PhosphorIcons.Bold.PushPinSlash else PhosphorIcons.Bold.PushPin,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isPinned) stringResource(R.string.action_unpin) else stringResource(R.string.action_pin_to_top),
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/**
 * The Trash row at the very bottom of the Albums tab. DELIBERATELY not shaped as
 * a grid card so it stands apart from regular albums -- this is not an album, it
 * is a special bucket that also cannot be pinned / reordered.
 *
 * Visual: a thin divider on top + a full-width row with a circular icon, title,
 * item count, and a right chevron. Click -> [onClick] (open the Trash screen).
 */
@Composable
private fun TrashRow(
    countText: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        androidx.compose.material3.HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = PhosphorIcons.Bold.Trash,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = stringResource(R.string.trash_title),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f, fill = true),
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            androidx.compose.material3.Icon(
                imageVector = PhosphorIcons.Bold.CaretRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

