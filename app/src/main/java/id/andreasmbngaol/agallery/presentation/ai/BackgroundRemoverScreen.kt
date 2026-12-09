package id.andreasmbngaol.agallery.presentation.ai

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.bold.ArrowLeft
import com.adamglin.phosphoricons.bold.Info
import com.adamglin.phosphoricons.bold.Image
import com.adamglin.phosphoricons.bold.Sparkle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.andreasmbngaol.agallery.R
import id.andreasmbngaol.agallery.core.ui.captionBarPadding
import id.andreasmbngaol.agallery.domain.model.ai.AiModelId
import id.andreasmbngaol.agallery.domain.model.ai.AiModelSpec
import id.andreasmbngaol.agallery.domain.model.ai.ModelTier
import id.andreasmbngaol.agallery.domain.model.ai.RemovalQuality
import id.andreasmbngaol.agallery.domain.model.settings.ComponentStyle
import id.andreasmbngaol.agallery.core.ui.ScreenTopBarHeight
import id.andreasmbngaol.agallery.core.ui.SystemBarScrim
import id.andreasmbngaol.agallery.core.ui.drawsBackdrop
import id.andreasmbngaol.agallery.core.ui.SegmentedGlassItem
import id.andreasmbngaol.agallery.core.ui.SegmentedGlassTrack
import id.andreasmbngaol.agallery.core.ui.rememberEffectiveComponentStyle
import id.andreasmbngaol.agallery.core.ui.rememberEffectiveEdgeEffectMode
import id.andreasmbngaol.agallery.presentation.viewer.GlassActionButton
import id.andreasmbngaol.agallery.presentation.viewer.GlassIconButton
import java.io.File
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

/**
 * Background Remover screen for a single image. If no model is installed it
 * shows an empty state that sends the user to the AI models screen; otherwise it
 * offers a model chooser, runs on-device removal into a transparent preview, and
 * saves that preview into the gallery as a NEW PNG (the original is untouched).
 *
 * [mediaUri] and [displayName] come from the navigation route and are passed to
 * the view model as Koin parameters.
 */
@Composable
fun BackgroundRemoverScreen(
    mediaUri: String,
    displayName: String,
    onBack: () -> Unit,
    onOpenAiModels: () -> Unit,
) {
    val viewModel: BackgroundRemoverViewModel = koinViewModel(key = "ai_background_remover")
    LaunchedEffect(mediaUri, displayName) {
        viewModel.startSession(mediaUri, displayName)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val componentStyle = rememberEffectiveComponentStyle(state.componentStyleChosen)
    val effectiveMode = rememberEffectiveEdgeEffectMode(state.edgeEffectMode)
    val backdrop = rememberLayerBackdrop()
    val context = LocalContext.current
    val resources = LocalResources.current
    val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val arg = message.formatArg
            val text = if (arg != null) {
                resources.getString(message.textRes, arg)
            } else {
                resources.getString(message.textRes)
            }
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    SystemBarScrim(
        mode = effectiveMode,
        backdropCaptured = componentStyle.drawsBackdrop(),
        topExtraHeight = ScreenTopBarHeight,
        topOverlay = {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .captionBarPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.action_back),
                    style = componentStyle,
                    backdrop = backdrop,
                ) {
                    Icon(
                        imageVector = PhosphorIcons.Bold.ArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Text(
                    text = stringResource(R.string.bg_remover_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    ) { sourceModifier ->
        Box(modifier = Modifier.fillMaxSize()) {
        val backdropModifier = if (componentStyle.drawsBackdrop()) {
            Modifier.fillMaxSize().layerBackdrop(backdrop)
        } else {
            Modifier.fillMaxSize()
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
                .then(backdropModifier)
                .then(sourceModifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(
                    top = safeDrawing.calculateTopPadding() + ScreenTopBarHeight + 8.dp,
                    bottom = if (state.hasModel) 172.dp else 32.dp,
                )
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.checkingModels) {
                CheckingModelsState()
                return@Column
            }
            if (!state.hasModel) {
                NoModelState(onOpenAiModels = onOpenAiModels)
                return@Column
            }

            Text(
                text = stringResource(R.string.bg_remover_choose_model),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            ModelDropdown(
                models = state.installedModels,
                selectedModelId = state.selectedModelId,
                enabled = !state.processing,
                onSelect = { viewModel.selectModel(it) },
            )

            if (state.qualitySelectable) {
                Text(
                    text = stringResource(R.string.bg_remover_quality),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                QualitySelector(
                    selected = state.selectedQuality,
                    enabled = !state.processing,
                    onSelect = { viewModel.selectQuality(it) },
                    componentStyle = componentStyle,
                )
            }

            // Hide the standalone "original" preview once a result exists; the
            // hold-to-peek result below already exposes the original, so keeping
            // it here would be a redundant duplicate (matches Enhance).
            if (state.resultPath == null) {
                Text(
                    text = stringResource(R.string.bg_remover_source),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AsyncImage(
                    model = state.sourceUri,
                    contentDescription = state.sourceDisplayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
            }

            if (state.resultPath != null) {
                Text(
                    text = stringResource(R.string.bg_remover_result),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Press-and-hold the result to peek at the original ("before").
                // A wipe slider doesn't read well over a transparency
                // checkerboard, so removal uses a hold-to-reveal gesture instead.
                var showBefore by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .checkerboard()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    showBefore = true
                                    tryAwaitRelease()
                                    showBefore = false
                                },
                            )
                        },
                ) {
                    AsyncImage(
                        model = File(state.resultPath!!),
                        contentDescription = stringResource(R.string.bg_remover_result),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (showBefore) {
                        // Original drawn opaquely on top while held, hiding both
                        // the cut-out result and the transparency checkerboard.
                        AsyncImage(
                            model = state.sourceUri,
                            contentDescription = stringResource(R.string.bg_remover_source),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        )
                    }
                    // Prominent overlay badge so the press-and-hold affordance is
                    // actually discoverable (users were missing the plain caption).
                    // It sits on the result and fades out while the user is holding.
                    if (!showBefore) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(12.dp),
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.6f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = PhosphorIcons.Bold.Info,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.bg_remover_hold_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.bg_remover_hold_hint),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.bg_remover_saved_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.processing) {
                ProcessingDialog(
                    elapsedSeconds = state.processingElapsedSeconds,
                    usedMemoryBytes = state.processingUsedMemoryBytes,
                    onCancel = viewModel::cancelRemoval,
                )
            }
        }

        if (state.hasModel) {
            BottomActionBar(
                showSave = state.resultPath != null,
                removeEnabled = !state.processing && !state.saving,
                saveEnabled = !state.saving && !state.processing,
                style = componentStyle,
                backdrop = backdrop,
                onRemove = viewModel::removeBackground,
                onSave = viewModel::save,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelDropdown(
    models: List<AiModelSpec>,
    selectedModelId: AiModelId?,
    enabled: Boolean,
    onSelect: (AiModelId) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = models.firstOrNull { it.id == selectedModelId }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
    ) {
        OutlinedTextField(
            value = selected?.displayName ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(stringResource(R.string.bg_remover_choose_model)) },
            supportingText = if (selected != null) {
                { Text(text = modelTierAndSpeed(selected.tier)) }
            } else null,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            models.forEach { model ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = model.displayName,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = modelTierAndSpeed(model.tier),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    onClick = {
                        onSelect(model.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Localized "Tier \u00b7 speed" hint for a model (e.g. "Light \u00b7 fast"). */
@Composable
private fun modelTierAndSpeed(tier: ModelTier): String =
    stringResource(AiModelStrings.tierLabel(tier)) +
        " \u00b7 " + stringResource(modelSpeedLabel(tier))

private fun modelSpeedLabel(tier: ModelTier): Int = when (tier) {
    ModelTier.LIGHT -> R.string.upscale_model_speed_light
    ModelTier.BALANCED -> R.string.upscale_model_speed_balanced
    ModelTier.HIGH_QUALITY -> R.string.upscale_model_speed_high
}

@Composable
private fun QualitySelector(
    selected: RemovalQuality,
    enabled: Boolean,
    onSelect: (RemovalQuality) -> Unit,
    componentStyle: ComponentStyle,
) {
    val options = listOf(
        RemovalQuality.ECO to R.string.bg_remover_quality_eco,
        RemovalQuality.BALANCED to R.string.bg_remover_quality_balanced,
        RemovalQuality.HIGH to R.string.bg_remover_quality_high,
    )
    SegmentedGlassTrack(componentStyle = componentStyle) {
        options.forEach { (quality, labelRes) ->
            SegmentedGlassItem(
                label = stringResource(labelRes),
                selected = selected == quality,
                onClick = { onSelect(quality) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomActionBar(
    showSave: Boolean,
    removeEnabled: Boolean,
    saveEnabled: Boolean,
    style: ComponentStyle,
    backdrop: Backdrop,
    onRemove: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showSave) {
            GlassActionButton(
                text = stringResource(R.string.bg_remover_save),
                onClick = onSave,
                style = style,
                backdrop = backdrop,
                enabled = saveEnabled,
                leadingIcon = PhosphorIcons.Bold.Image,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        GlassActionButton(
            text = stringResource(R.string.bg_remover_remove),
            onClick = onRemove,
            style = style,
            backdrop = backdrop,
            enabled = removeEnabled,
            leadingIcon = PhosphorIcons.Bold.Sparkle,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Blocking loading dialog shown while on-device inference runs, so the action
 * button no longer needs an inline spinner.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProcessingDialog(elapsedSeconds: Int, usedMemoryBytes: Long, onCancel: () -> Unit) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.bg_remover_processing),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.bg_remover_processing_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Background removal is a single-shot inference with no meaningful
                // progress fraction, so the bar runs as an indeterminate linear
                // wavy. Using the SAME linear wavy shape as Upscale and Restore
                // keeps every AI processing dialog visually consistent (see the
                // matching ProcessingDialog in FaceRestoreScreen/ImageUpscaleScreen).
                LinearWavyProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = stringResource(
                        R.string.bg_remover_processing_stats,
                        elapsedSeconds,
                        formatUsedMemory(usedMemoryBytes),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    }
}

/** Formats process memory usage for the live inference meter (MB, or a dash). */
private fun formatUsedMemory(bytes: Long): String {
    if (bytes <= 0L) return "\u2014"
    val mb = bytes / (1024L * 1024L)
    return if (mb >= 1024L) {
        "%.1f GB".format(Locale.US, mb / 1024.0)
    } else {
        "$mb MB"
    }
}

/**
 * Brief loading state shown while the installed-model check runs, so opening the
 * screen for an already-installed model no longer flashes the empty state.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CheckingModelsState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularWavyProgressIndicator(modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun NoModelState(onOpenAiModels: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = PhosphorIcons.Bold.Sparkle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = stringResource(R.string.bg_remover_no_model_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.bg_remover_no_model_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onOpenAiModels) {
            Text(stringResource(R.string.bg_remover_choose_model))
        }
    }
}

/**
 * Draws a light/grey checkerboard behind transparent content so the removed
 * background reads as "transparent" rather than white.
 */
private fun Modifier.checkerboard(cell: Float = 24f): Modifier = drawBehind {
    val light = Color(0xFFFFFFFF)
    val dark = Color(0xFFE0E0E0)
    drawRect(light)
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = 0f
        var col = 0
        while (x < size.width) {
            if ((row + col) % 2 == 0) {
                drawRect(
                    color = dark,
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                )
            }
            x += cell
            col++
        }
        y += cell
        row++
    }
}
