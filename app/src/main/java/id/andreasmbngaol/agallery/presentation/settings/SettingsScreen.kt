package id.andreasmbngaol.agallery.presentation.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.bold.CaretRight
import id.andreasmbngaol.agallery.R
import id.andreasmbngaol.agallery.core.ui.EdgeEffectTopBarScaffold
import id.andreasmbngaol.agallery.core.ui.HomeBottomBarInset
import id.andreasmbngaol.agallery.core.ui.KeyboardShortcutsDialog
import id.andreasmbngaol.agallery.core.ui.ScreenTopBarHeight
import id.andreasmbngaol.agallery.core.ui.SegmentedGlassItem
import id.andreasmbngaol.agallery.core.ui.SegmentedGlassTrack
import id.andreasmbngaol.agallery.core.ui.isBlurryEdgeSupported
import id.andreasmbngaol.agallery.core.ui.isGlassSupported
import id.andreasmbngaol.agallery.core.ui.resolveComponentStyle
import id.andreasmbngaol.agallery.core.ui.resolveEdgeEffectMode
import id.andreasmbngaol.agallery.domain.model.settings.ComponentStyle
import id.andreasmbngaol.agallery.domain.model.settings.EdgeEffectMode
import id.andreasmbngaol.agallery.domain.model.settings.MAX_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.NavigationLayout
import id.andreasmbngaol.agallery.domain.model.settings.PerformanceMode
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private val SettingsCardRadius = 20.dp
private val SettingsCardPadding = 16.dp
private val SettingsSectionGap = 24.dp
private val SettingsContentMaxWidth = 760.dp

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel(),
    onOpenAiModels: () -> Unit = {},
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsContent(
        chosenMode = settings.edgeEffectMode,
        onSelectMode = viewModel::onSelectEdgeEffect,
        componentStyle = settings.componentStyle,
        onSelectComponentStyle = viewModel::onSelectComponentStyle,
        gridColumns = settings.gridColumns,
        onSelectGridColumns = viewModel::onSelectGridColumns,
        albumGridColumns = settings.albumGridColumns,
        onSelectAlbumGridColumns = viewModel::onSelectAlbumGridColumns,
        navigationLayout = settings.navigationLayout,
        onSelectNavigationLayout = viewModel::onSelectNavigationLayout,
        performanceMode = settings.performanceMode,
        onSelectPerformanceMode = viewModel::onSelectPerformanceMode,
        onOpenAiModels = onOpenAiModels,
    )
}

/**
 * One edge-effect mode option. label = the short text in the segment; the long
 * description lives in [edgeEffectDescription] (helper text below the control).
 */
private data class EdgeEffectChoice(
    val mode: EdgeEffectMode,
    @StringRes val labelRes: Int,
)

private val EdgeEffectChoices = listOf(
    EdgeEffectChoice(EdgeEffectMode.OFF, R.string.edge_off),
    EdgeEffectChoice(EdgeEffectMode.DARKEN, R.string.edge_darken),
    EdgeEffectChoice(EdgeEffectMode.BLURRY, R.string.edge_blurry),
)

@Composable
private fun SettingsContent(
    chosenMode: EdgeEffectMode?,
    onSelectMode: (EdgeEffectMode) -> Unit,
    componentStyle: ComponentStyle?,
    onSelectComponentStyle: (ComponentStyle) -> Unit,
    gridColumns: Int,
    onSelectGridColumns: (Int) -> Unit,
    albumGridColumns: Int,
    onSelectAlbumGridColumns: (Int) -> Unit,
    navigationLayout: NavigationLayout,
    onSelectNavigationLayout: (NavigationLayout) -> Unit,
    performanceMode: PerformanceMode,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onOpenAiModels: () -> Unit,
) {
    val shownSelection = resolveEdgeEffectMode(chosenMode, Build.VERSION.SDK_INT)
    val blurrySupported = isBlurryEdgeSupported()
    val shownComponentStyle = resolveComponentStyle(componentStyle, Build.VERSION.SDK_INT)
    val glassSupported = isGlassSupported()

    val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    var showShortcuts by remember { mutableStateOf(false) }

    EdgeEffectTopBarScaffold(
        title = stringResource(R.string.tab_settings),
        edgeEffectMode = chosenMode,
    ) { contentModifier ->
    Box(
        modifier = contentModifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = SettingsContentMaxWidth)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = safeDrawing.calculateStartPadding(layoutDirection) + 16.dp,
                    end = safeDrawing.calculateEndPadding(layoutDirection) + 16.dp,
                    top = safeDrawing.calculateTopPadding() + ScreenTopBarHeight + 8.dp,
                    bottom = safeDrawing.calculateBottomPadding() + 12.dp + HomeBottomBarInset,
                ),
        ) {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_layout))
            SettingsCard {
                SettingsItem(
                    title = stringResource(R.string.settings_grid_columns_title),
                    description = stringResource(R.string.settings_grid_columns_desc),
                ) {
                    GridColumnsSlider(
                        selected = gridColumns,
                        range = MIN_GRID_COLUMNS..MAX_GRID_COLUMNS,
                        onSelect = onSelectGridColumns,
                    )
                }

                SettingsItemDivider()

                SettingsItem(
                    title = stringResource(R.string.settings_album_grid_columns_title),
                    description = stringResource(R.string.settings_album_grid_columns_desc),
                ) {
                    GridColumnsSlider(
                        selected = albumGridColumns,
                        range = MIN_ALBUM_GRID_COLUMNS..MAX_ALBUM_GRID_COLUMNS,
                        onSelect = onSelectAlbumGridColumns,
                    )
                }

                SettingsItemDivider()

                SettingsItem(
                    title = stringResource(R.string.settings_navigation_layout_title),
                    description = stringResource(R.string.settings_navigation_layout_desc),
                ) {
                    NavigationLayoutSegmentedControl(
                        selected = navigationLayout,
                        onSelect = onSelectNavigationLayout,
                    )
                }
            }

            Spacer(Modifier.height(SettingsSectionGap))

            SettingsSectionHeader(title = stringResource(R.string.settings_section_performance))
            SettingsCard {
                SettingsItem(
                    title = stringResource(R.string.settings_loading_title),
                    description = stringResource(R.string.settings_loading_desc),
                    helperText = performanceModeDescription(performanceMode),
                    selectionKey = performanceMode,
                ) {
                    PerformanceModeSegmentedControl(
                        selected = performanceMode,
                        onSelect = onSelectPerformanceMode,
                    )
                }
            }

            Spacer(Modifier.height(SettingsSectionGap))

            SettingsSectionHeader(title = stringResource(R.string.settings_section_appearance))
            SettingsCard {
                SettingsItem(
                    title = stringResource(R.string.settings_component_style_title),
                    description = stringResource(R.string.settings_component_style_desc),
                    helperText = componentStyleDescription(shownComponentStyle, glassSupported),
                    selectionKey = shownComponentStyle,
                    footnote = if (!glassSupported) {
                        stringResource(R.string.settings_glass_unavailable)
                    } else {
                        null
                    },
                ) {
                    ComponentStyleSegmentedControl(
                        selected = shownComponentStyle,
                        onSelect = onSelectComponentStyle,
                        glassSupported = glassSupported,
                    )
                }

                SettingsItemDivider()

                SettingsItem(
                    title = stringResource(R.string.settings_edge_effect_title),
                    description = stringResource(R.string.settings_edge_effect_desc),
                    helperText = edgeEffectDescription(shownSelection, blurrySupported),
                    selectionKey = shownSelection,
                    footnote = if (!blurrySupported) {
                        stringResource(R.string.settings_blurry_unavailable)
                    } else {
                        null
                    },
                ) {
                    EdgeEffectSegmentedControl(
                        selected = shownSelection,
                        onSelect = onSelectMode,
                        blurrySupported = blurrySupported,
                    )
                }
            }

            Spacer(Modifier.height(SettingsSectionGap))

            SettingsSectionHeader(title = stringResource(R.string.settings_section_ai))
            SettingsCard {
                SettingsNavigationItem(
                    title = stringResource(R.string.settings_ai_models_title),
                    description = stringResource(R.string.settings_ai_models_subtitle),
                    onClick = onOpenAiModels,
                )
            }

            Spacer(Modifier.height(SettingsSectionGap))

            SettingsSectionHeader(title = stringResource(R.string.settings_section_keyboard))
            SettingsCard {
                SettingsNavigationItem(
                    title = stringResource(R.string.settings_keyboard_shortcuts_title),
                    description = stringResource(R.string.settings_keyboard_shortcuts_desc),
                    onClick = { showShortcuts = true },
                )
            }
        }
    }

    if (showShortcuts) {
        KeyboardShortcutsDialog(onDismiss = { showShortcuts = false })
    }
    }
}

/**
 * A tappable settings row that navigates to another screen (title + subtitle on
 * the left, a chevron on the right). Used for the AI models entry point.
 */
@Composable
private fun SettingsNavigationItem(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = PhosphorIcons.Bold.CaretRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * A small category label above each card. Uses the accent color + label typography
 * so it reads as a group separator, similar to headers in system settings.
 */
@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

/**
 * A wrapper card for one section: a solid rounded container (not glass) so the
 * boundaries between setting groups are clear, like cards in system settings.
 */
@Composable
private fun SettingsCard(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SettingsCardRadius))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(SettingsCardPadding),
        content = content,
    )
}

/** How long the helper text (choice explanation) stays visible after the user changes a choice. */
private const val HelperVisibleMillis = 4000L

/**
 * A single setting row inside a card: title, short description, control, then
 * optional helper text ([helperText]) explaining the active CHOICE.
 *
 * The helper text is now TRANSIENT: it only appears for a few seconds when the
 * user CHANGES a choice ([selectionKey] changes), then disappears automatically.
 * It does not show on first open, keeping the settings list compact.
 */
@Composable
private fun SettingsItem(
    title: String,
    description: String,
    helperText: String? = null,
    selectionKey: Any? = null,
    footnote: String? = null,
    control: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(2.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        control()
        if (footnote != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = footnote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
        if (helperText != null) {
            TransientHelperText(text = helperText, selectionKey = selectionKey)
        }
    }
}

/**
 * Helper text that appears briefly (fade + expand) whenever [selectionKey]
 * changes, then disappears on its own after [HelperVisibleMillis]. Intentionally
 * NOT shown on the first composition (only reacts to the user's choice changes).
 */
@Composable
private fun TransientHelperText(text: String, selectionKey: Any?) {
    var visible by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(selectionKey) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        visible = true
        delay(HelperVisibleMillis.milliseconds)
        visible = false
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
    ) {
        Column {
            Spacer(Modifier.height(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A thin divider between settings WITHIN one island (e.g. Component style
 * <-> Screen edge effect in the Appearance category).
 */
@Composable
private fun SettingsItemDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    )
}

/**
 * A frosted-glass styled segmented control (replacing the M3 button group).
 * A thin glass track + a denser selected chip, consistent with the pill
 * tabs & floating buttons in the gallery.
 */
@Composable
private fun EdgeEffectSegmentedControl(
    selected: EdgeEffectMode,
    onSelect: (EdgeEffectMode) -> Unit,
    blurrySupported: Boolean,
) {
    SegmentedGlassTrack {
        EdgeEffectChoices.forEach { choice ->
            val enabled = choice.mode != EdgeEffectMode.BLURRY || blurrySupported
            SegmentedGlassItem(
                label = stringResource(choice.labelRes),
                selected = selected == choice.mode,
                onClick = { onSelect(choice.mode) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * A slider for one grid column count. The persisted value is only written when
 * the user releases the thumb, so dragging does not spam DataStore updates.
 */
@Composable
private fun GridColumnsSlider(
    selected: Int,
    range: IntRange,
    onSelect: (Int) -> Unit,
) {
    var current by remember(selected) { mutableIntStateOf(selected) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = range.first.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = current.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = range.last.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = current.toFloat(),
            onValueChange = { current = it.roundToInt().coerceIn(range) },
            onValueChangeFinished = { onSelect(current) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * One performance-mode option. label = the short text in the segment; the long
 * explanation lives in [performanceModeDescription] (helper text below the control).
 */
private data class PerformanceChoice(
    val mode: PerformanceMode,
    @StringRes val labelRes: Int,
)

private val PerformanceChoices = listOf(
    PerformanceChoice(PerformanceMode.LOW, R.string.perf_low),
    PerformanceChoice(PerformanceMode.BALANCED, R.string.perf_balanced),
    PerformanceChoice(PerformanceMode.HIGH, R.string.perf_high),
)

/** Segmented control for the performance mode (Low/Balanced/High), frosted-glass style. */
@Composable
private fun PerformanceModeSegmentedControl(
    selected: PerformanceMode,
    onSelect: (PerformanceMode) -> Unit,
) {
    SegmentedGlassTrack {
        PerformanceChoices.forEach { choice ->
            SegmentedGlassItem(
                label = stringResource(choice.labelRes),
                selected = selected == choice.mode,
                onClick = { onSelect(choice.mode) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun performanceModeDescription(mode: PerformanceMode): String = when (mode) {
    PerformanceMode.LOW -> stringResource(R.string.perf_desc_low)
    PerformanceMode.BALANCED -> stringResource(R.string.perf_desc_balanced)
    PerformanceMode.HIGH -> stringResource(R.string.perf_desc_high)
}

private data class NavigationLayoutChoice(
    val layout: NavigationLayout,
    @StringRes val labelRes: Int,
)

private val NavigationLayoutChoices = listOf(
    NavigationLayoutChoice(NavigationLayout.AUTO, R.string.settings_navigation_auto),
    NavigationLayoutChoice(NavigationLayout.BOTTOM_BAR, R.string.settings_navigation_bottom),
    NavigationLayoutChoice(NavigationLayout.NAV_RAIL, R.string.settings_navigation_rail),
)

/** Segmented control for the root navigation style (Auto/Bottom bar/Rail). */
@Composable
private fun NavigationLayoutSegmentedControl(
    selected: NavigationLayout,
    onSelect: (NavigationLayout) -> Unit,
) {
    SegmentedGlassTrack {
        NavigationLayoutChoices.forEach { choice ->
            SegmentedGlassItem(
                label = stringResource(choice.labelRes),
                selected = selected == choice.layout,
                onClick = { onSelect(choice.layout) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private data class ComponentStyleChoice(
    val style: ComponentStyle,
    @StringRes val labelRes: Int,
)

private val ComponentStyleChoices = listOf(
    ComponentStyleChoice(ComponentStyle.SOLID, R.string.style_solid),
    ComponentStyleChoice(ComponentStyle.FROSTED, R.string.style_frosted),
    ComponentStyleChoice(ComponentStyle.GLASS, R.string.style_glass),
)

/** Segmented control for the component style (Solid/Frosted/Glass), frosted-glass style. */
@Composable
private fun ComponentStyleSegmentedControl(
    selected: ComponentStyle,
    onSelect: (ComponentStyle) -> Unit,
    glassSupported: Boolean,
) {
    SegmentedGlassTrack {
        ComponentStyleChoices.forEach { choice ->
            val enabled = choice.style != ComponentStyle.GLASS || glassSupported
            SegmentedGlassItem(
                label = stringResource(choice.labelRes),
                selected = selected == choice.style,
                onClick = { onSelect(choice.style) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun componentStyleDescription(
    style: ComponentStyle,
    glassSupported: Boolean,
): String = when (style) {
    ComponentStyle.SOLID -> stringResource(R.string.style_desc_solid)
    ComponentStyle.FROSTED -> stringResource(R.string.style_desc_frosted)
    ComponentStyle.GLASS -> if (glassSupported) {
        stringResource(R.string.style_desc_glass)
    } else {
        stringResource(R.string.style_desc_glass_unsupported)
    }
}

@Composable
private fun edgeEffectDescription(
    mode: EdgeEffectMode,
    blurrySupported: Boolean,
): String = when (mode) {
    EdgeEffectMode.BLURRY -> if (blurrySupported) {
        stringResource(R.string.edge_desc_blurry)
    } else {
        stringResource(R.string.edge_desc_blurry_unsupported)
    }
    EdgeEffectMode.DARKEN -> stringResource(R.string.edge_desc_darken)
    EdgeEffectMode.OFF -> stringResource(R.string.edge_desc_off)
}
