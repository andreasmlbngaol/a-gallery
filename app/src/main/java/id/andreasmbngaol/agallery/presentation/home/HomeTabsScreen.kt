package id.andreasmbngaol.agallery.presentation.home

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import id.andreasmbngaol.agallery.core.permission.MediaPermissions
import id.andreasmbngaol.agallery.core.ui.GalleryTab
import id.andreasmbngaol.agallery.core.ui.GalleryTabScaffold
import id.andreasmbngaol.agallery.core.ui.rememberEffectiveComponentStyle
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.domain.model.settings.NavigationLayout
import id.andreasmbngaol.agallery.presentation.albums.AlbumsScreen
import id.andreasmbngaol.agallery.presentation.gallery.GalleryGridScreen
import id.andreasmbngaol.agallery.presentation.gallery.GalleryViewModel
import id.andreasmbngaol.agallery.presentation.settings.SettingsScreen
import id.andreasmbngaol.agallery.presentation.tools.ToolsScreen
import org.koin.androidx.compose.koinViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PageSettings = 0
private const val PageGallery = 1
private const val PageAlbums = 2
private const val PageTools = 3
private const val HomePageCount = 4

private val NavSwipePxPerPage = 72.dp

/** Material 3's medium-width breakpoint; below it the bottom bar fits better. */
private val NavRailBreakpoint = 600.dp

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomeTabsScreen(
    onMediaClick: (mediaId: Long, index: Int, sortOrder: GallerySortOrder) -> Unit,
    onOpenAlbum: (albumKey: String, name: String) -> Unit = { _, _ -> },
    onOpenTrash: () -> Unit = {},
    onCreateAlbum: () -> Unit = {},
    onOpenQrGenerator: () -> Unit = {},
    onOpenAiModels: () -> Unit = {},
) {
    val galleryViewModel: GalleryViewModel = koinViewModel()
    // Hoisted out of the pager page so its saveable scroll position lives in
    // the Home NavEntry itself; otherwise it is lost when Home is disposed
    // while the Gallery page is not the active pager page (or during a
    // NavDisplay transition recreation).
    val galleryGridState = rememberLazyGridState()

    val mediaPermissions = rememberMultiplePermissionsState(MediaPermissions.required())
    val hasMediaAccess = mediaPermissions.permissions.any { it.status.isGranted }
    LaunchedEffect(hasMediaAccess) {
        galleryViewModel.onMediaAccessChanged(hasMediaAccess)
    }
    val sortOrder by galleryViewModel.sortOrder.collectAsStateWithLifecycle()
    val toggleSort: () -> Unit = { galleryViewModel.toggleSortOrder() }
    val previewItem by galleryViewModel.previewItem.collectAsStateWithLifecycle()
    var albumPreviewActive by remember { mutableStateOf(false) }
    val previewActive = previewItem != null || albumPreviewActive

    val componentStyleChosen by galleryViewModel.componentStyle.collectAsStateWithLifecycle()
    val componentStyle = rememberEffectiveComponentStyle(componentStyleChosen)

    val edgeEffectMode by galleryViewModel.edgeEffectMode.collectAsStateWithLifecycle()
    val navigationLayout by galleryViewModel.navigationLayout.collectAsStateWithLifecycle()

    var contentScrolling by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(initialPage = PageGallery, pageCount = { HomePageCount })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val navPxPerPage = with(density) { NavSwipePxPerPage.toPx() }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    val selectedTab = when (pagerState.currentPage) {
        PageSettings -> GalleryTab.Settings
        PageAlbums -> GalleryTab.Albums
        PageTools -> GalleryTab.Tools
        else -> GalleryTab.Gallery
    }

    val homeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { homeFocus.requestFocus() }
    LaunchedEffect(pagerState.currentPage) {
        // Gallery/Albums request focus themselves; Settings/Tools have no
        // screen-level focus target, so return focus to the tab host here.
        if (pagerState.currentPage == PageSettings || pagerState.currentPage == PageTools) {
            homeFocus.requestFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(homeFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (!event.isCtrlPressed && !event.isMetaPressed) return@onPreviewKeyEvent false
                val target = when (event.key) {
                    Key.One -> PageGallery
                    Key.Two -> PageAlbums
                    Key.Three -> PageTools
                    Key.Four -> PageSettings
                    Key.Tab -> {
                        val direction = if (event.isShiftPressed) -1 else 1
                        (pagerState.currentPage + direction + HomePageCount) % HomePageCount
                    }
                    else -> return@onPreviewKeyEvent false
                }
                scope.launch { pagerState.animateScrollToPage(target) }
                true
            },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = when (navigationLayout) {
                NavigationLayout.NAV_RAIL -> true
                NavigationLayout.BOTTOM_BAR -> false
                NavigationLayout.AUTO -> maxWidth >= NavRailBreakpoint
            }
            GalleryTabScaffold(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    val target = when (tab) {
                        GalleryTab.Settings -> PageSettings
                        GalleryTab.Albums -> PageAlbums
                        GalleryTab.Tools -> PageTools
                        else -> PageGallery
                    }
                    scope.launch { pagerState.animateScrollToPage(target) }
                },
                onCreateAlbum = onCreateAlbum,
                sortOrder = sortOrder,
                onToggleSort = toggleSort,
                barVisible = !previewActive,
                componentStyle = componentStyle,
                contentInteracting = contentScrolling,
                useNavigationRail = useNavigationRail,
                onNavBarDragStart = { settleJob?.cancel() },
                onNavBarDrag = { dragPx ->
                    val pageSize = pagerState.layoutInfo.pageSize
                    if (pageSize > 0 && navPxPerPage > 0f) {
                        pagerState.dispatchRawDelta(dragPx / navPxPerPage * pageSize)
                    }
                },
                onNavBarDragEnd = {
                    settleJob = scope.launch {
                        val target = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                            .roundToInt()
                            .coerceIn(0, HomePageCount - 1)
                        pagerState.animateScrollToPage(target)
                    }
                },
            ) { scaffoldBackdrop ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = !previewActive,
                    beyondViewportPageCount = 1,
                ) { page ->
                    when (page) {
                        PageSettings -> SettingsScreen(onOpenAiModels = onOpenAiModels)
                        PageTools -> ToolsScreen(
                            edgeEffectMode = edgeEffectMode,
                            onOpenQrGenerator = onOpenQrGenerator,
                        )
                        PageAlbums -> AlbumsScreen(
                            edgeEffectMode = edgeEffectMode,
                            componentStyle = componentStyle,
                            sharedBackdrop = scaffoldBackdrop,
                            onAlbumClick = onOpenAlbum,
                            onOpenTrash = onOpenTrash,
                            onPreviewActiveChange = { albumPreviewActive = it },
                            isActive = pagerState.currentPage == PageAlbums,
                        )
                        else -> GalleryGridScreen(
                            sharedBackdrop = scaffoldBackdrop,
                            onMediaClick = onMediaClick,
                            onScrollStateChange = { contentScrolling = it },
                            isActive = pagerState.currentPage == PageGallery,
                            gridState = galleryGridState,
                            viewModel = galleryViewModel,
                        )
                    }
                }
            }
        }
    }
}
