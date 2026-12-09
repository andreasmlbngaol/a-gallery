package id.andreasmbngaol.agallery.presentation.ai

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import com.adamglin.phosphoricons.bold.Image
import com.adamglin.phosphoricons.bold.Sparkle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.andreasmbngaol.agallery.R
import id.andreasmbngaol.agallery.core.ui.ScreenTopBarHeight
import id.andreasmbngaol.agallery.core.ui.SystemBarScrim
import id.andreasmbngaol.agallery.core.ui.captionBarPadding
import id.andreasmbngaol.agallery.core.ui.drawsBackdrop
import id.andreasmbngaol.agallery.core.ui.rememberEffectiveComponentStyle
import id.andreasmbngaol.agallery.core.ui.rememberEffectiveEdgeEffectMode
import id.andreasmbngaol.agallery.domain.model.ai.AiModelId
import id.andreasmbngaol.agallery.domain.model.ai.AiModelSpec
import id.andreasmbngaol.agallery.presentation.viewer.GlassActionButton
import id.andreasmbngaol.agallery.presentation.viewer.GlassIconButton
import org.koin.androidx.compose.koinViewModel
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Photo Enhance screen for a single image. If no enhance model is installed it
 * shows an empty state that sends the user to the AI models screen; otherwise it
 * offers a model chooser (the two SCUNet models are a STYLE choice \u2014 sharper
 * vs cleaner \u2014 not a speed tier), a blend-strength slider, runs on-device
 * whole-image SCUNet restoration into a preview, and saves that preview into the
 * gallery as a NEW PNG (the original is untouched, at the same resolution).
 *
 * Mirrors the Face Restore screen (model dropdown + strength slider + tile
 * progress dialog) but replaces the static result image with a draggable
 * before/after comparison slider so the clean-up is easy to judge.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhotoEnhanceScreen(
    mediaUri: String,
    displayName: String,
    onBack: () -> Unit,
    onOpenAiModels: () -> Unit,
) {
    val viewModel: PhotoEnhanceViewModel = koinViewModel(key = "ai_photo_enhance")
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
    val scrollState = rememberScrollState()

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

    // When the result becomes available, scroll it into view so the user isn't
    // left staring at the source image thinking nothing happened while the
    // result PNG is still being decoded for display.
    LaunchedEffect(state.resultPath, scrollState.maxValue) {
        if (state.resultPath != null && scrollState.maxValue > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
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
                    text = stringResource(R.string.enhance_title),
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
                .verticalScroll(scrollState)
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
                text = stringResource(R.string.enhance_choose_model),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            ModelDropdown(
                models = state.installedModels,
                selectedModelId = state.selectedModelId,
                enabled = !state.processing,
                onSelect = { viewModel.selectModel(it) },
            )

            StrengthSlider(
                strength = state.strength,
                enabled = !state.processing,
                onChange = { viewModel.setStrength(it) },
            )

            if (state.resultPath == null) {
                Text(
                    text = stringResource(R.string.enhance_source),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    AsyncImage(
                        model = state.sourceUri,
                        contentDescription = state.sourceDisplayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.enhance_result),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BeforeAfterSlider(
                    beforeModel = state.sourceUri,
                    afterModel = File(state.resultPath!!),
                    beforeLabel = stringResource(R.string.enhance_before),
                    afterLabel = stringResource(R.string.enhance_after),
                )
                Text(
                    text = stringResource(R.string.enhance_compare_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.enhance_saved_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.processing) {
                ProcessingDialog(
                    elapsedSeconds = state.processingElapsedSeconds,
                    usedMemoryBytes = state.processingUsedMemoryBytes,
                    completedTiles = state.processingCompletedTiles,
                    totalTiles = state.processingTotalTiles,
                    etaSeconds = state.processingEtaSeconds,
                    onCancel = viewModel::cancelEnhance,
                )
            }
        }

        if (state.hasModel) {
            BottomActionBar(
                showSave = state.resultPath != null,
                enhanceEnabled = !state.processing && !state.saving,
                saveEnabled = !state.saving && !state.processing,
                style = componentStyle,
                backdrop = backdrop,
                onEnhance = viewModel::enhance,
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
            label = { Text(stringResource(R.string.enhance_choose_model)) },
            supportingText = if (selected != null) {
                { Text(text = stringResource(enhanceModelStyle(selected.id))) }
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
                                text = stringResource(enhanceModelStyle(model.id)),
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

/**
 * Localized STYLE caption for an enhance model. The two SCUNet models differ in
 * look, not speed, so we describe the result (sharper vs cleaner) instead of a
 * tier/speed label like the other features.
 */
private fun enhanceModelStyle(id: AiModelId): Int = when (id.value) {
    "scunet-gan" -> R.string.enhance_style_sharp
    "scunet-psnr" -> R.string.enhance_style_clean
    else -> R.string.enhance_style_sharp
}

/**
 * Blend-strength slider (0..1). Higher applies the clean-up more strongly
 * (crisper, but can look processed); lower keeps more of the original's natural
 * grain for a subtler result.
 */
@Composable
private fun StrengthSlider(
    strength: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit,
) {
    val recommended = PhotoEnhanceUiState.RECOMMENDED_STRENGTH
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.enhance_strength_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${(strength * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = strength,
            onValueChange = onChange,
            valueRange = 0f..1f,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.enhance_strength_natural),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.enhance_strength_max),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.enhance_strength_recommended,
                    (recommended * 100).roundToInt(),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (abs(strength - recommended) > 0.005f) {
                TextButton(
                    onClick = { onChange(recommended) },
                    enabled = enabled,
                ) {
                    Text(stringResource(R.string.enhance_strength_use_recommended))
                }
            }
        }
        Text(
            text = stringResource(R.string.enhance_strength_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BottomActionBar(
    showSave: Boolean,
    enhanceEnabled: Boolean,
    saveEnabled: Boolean,
    style: id.andreasmbngaol.agallery.domain.model.settings.ComponentStyle,
    backdrop: Backdrop,
    onEnhance: () -> Unit,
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
                text = stringResource(R.string.enhance_save),
                onClick = onSave,
                style = style,
                backdrop = backdrop,
                enabled = saveEnabled,
                leadingIcon = PhosphorIcons.Bold.Image,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        GlassActionButton(
            text = stringResource(R.string.enhance_run),
            onClick = onEnhance,
            style = style,
            backdrop = backdrop,
            enabled = enhanceEnabled,
            leadingIcon = PhosphorIcons.Bold.Sparkle,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProcessingDialog(
    elapsedSeconds: Int,
    usedMemoryBytes: Long,
    completedTiles: Int,
    totalTiles: Int,
    etaSeconds: Int,
    onCancel: () -> Unit,
) {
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
                        text = stringResource(R.string.enhance_processing),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.enhance_processing_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Determinate once the tile count is known and there is more than
                // one tile; otherwise an indeterminate wavy bar covers warm-up
                // (decode/model load) and the final PNG-encode phase.
                val finishing = totalTiles in 1..completedTiles
                if (totalTiles > 1 && !finishing) {
                    val fraction = (completedTiles.toFloat() / totalTiles).coerceIn(0f, 1f)
                    LinearWavyProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            finishing -> stringResource(R.string.enhance_progress_finishing)
                            totalTiles > 1 -> stringResource(
                                R.string.enhance_progress_tiles,
                                completedTiles,
                                totalTiles,
                            )
                            else -> stringResource(R.string.enhance_progress_preparing)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    // Same live countdown the Upscaler shows; reuses the upscale
                    // ETA strings so Enhance doesn't duplicate them.
                    Text(
                        text = when {
                            finishing -> ""
                            etaSeconds >= 0 -> stringResource(
                                R.string.upscale_progress_eta,
                                formatDurationShort(etaSeconds),
                            )
                            else -> stringResource(R.string.upscale_progress_estimating)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = stringResource(
                        R.string.upscale_processing_stats,
                        elapsedSeconds,
                        formatUsedMemory(usedMemoryBytes),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

/** Formats a duration in seconds as "1m 05s" (>= 1 min) or "45s". */
private fun formatDurationShort(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    return if (s >= 60) {
        "%dm %02ds".format(Locale.US, s / 60, s % 60)
    } else {
        "${s}s"
    }
}

private fun formatUsedMemory(bytes: Long): String {
    if (bytes <= 0L) return "\u2014"
    val mb = bytes / (1024L * 1024L)
    return if (mb >= 1024L) {
        "%.1f GB".format(Locale.US, mb / 1024.0)
    } else {
        "$mb MB"
    }
}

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
            text = stringResource(R.string.enhance_no_model_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.enhance_no_model_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onOpenAiModels) {
            Text(stringResource(R.string.enhance_choose_model))
        }
    }
}
