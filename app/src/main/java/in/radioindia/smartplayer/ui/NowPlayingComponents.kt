package `in`.radioindia.smartplayer.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import `in`.radioindia.smartplayer.EqualizerManager
import `in`.radioindia.smartplayer.NowPlayingUiState
import `in`.radioindia.smartplayer.PlaybackMode
import `in`.radioindia.smartplayer.SourceRegistry
import `in`.radioindia.smartplayer.WebSource
import java.util.Locale

/**
 * Shared Coil-backed station artwork composable that decodes at the exact target
 * pixel size, respects [LocalReducedMotion] crossfade, and adds a 1dp neutral
 * translucent edge outline around loaded photos/logos.
 */
@Composable
fun StudioStationArtwork(
    artworkUrl: String,
    contentDescription: String?,
    size: Dp,
    shape: Shape = StudioRadii.thumbnailShape,
    placeholderIcon: ImageVector = StudioIcons.Radio,
    placeholderContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    placeholderIconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val px = with(density) { size.roundToPx().coerceAtLeast(1) }
    val imageOutline = studioImageOutlineColor()
    val request = remember(artworkUrl, px, reducedMotion, context) {
        if (artworkUrl.isBlank()) null
        else ImageRequest.Builder(context)
            .data(artworkUrl)
            .size(px)
            .crossfade(!reducedMotion)
            .build()
    }
    var imageLoaded by remember(request) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(placeholderContainerColor),
        contentAlignment = Alignment.Center
    ) {
        if (!imageLoaded) {
            Icon(
                imageVector = placeholderIcon,
                contentDescription = null,
                tint = placeholderIconTint,
                modifier = Modifier.size(iconSize)
            )
        }
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onState = { state ->
                    imageLoaded = state is AsyncImagePainter.State.Success
                },
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, imageOutline, shape)
            )
        }
    }
}

@Composable
fun NowPlayingBar(
    state: NowPlayingUiState,
    hasFavorites: Boolean,
    onOpenPlayer: () -> Unit,
    onPreviousFavorite: () -> Unit,
    onPrimaryAction: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onStopPlayback: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPlayerActions by remember { mutableStateOf(false) }
    val title = resolvedStationTitle(state)
    val signalColor = signalDotColor(state)
    val statusText = compactStatusLabel(state)
    val signalPulseActive = state.isPlaying && !state.streamFailed && !state.isResolving && !state.isBuffering
    val signalAlpha = rememberLiveSignalAlpha(signalPulseActive)
    val rowInteraction = remember { MutableInteractionSource() }
    val canSkip = hasFavorites || state.canSkipFavorites

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .pressScale(rowInteraction, enabled = true)
                    .clickable(
                        interactionSource = rowInteraction,
                        indication = LocalIndication.current,
                        onClickLabel = "Open expanded player",
                        onClick = onOpenPlayer
                    )
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioStationArtwork(
                    artworkUrl = state.artworkUrl,
                    contentDescription = null,
                    size = 48.dp,
                    shape = StudioRadii.thumbnailShape,
                    placeholderIcon = StudioIcons.GraphicEq,
                    iconSize = 24.dp
                )

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer { alpha = signalAlpha }
                                .clip(CircleShape)
                                .background(signalColor)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(4.dp))

                IconButton(
                    onClick = onPreviousFavorite,
                    enabled = canSkip,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = StudioIcons.SkipPrevious,
                        contentDescription = "Previous favourite station"
                    )
                }

                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isBuffering && !state.isResolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(52.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    PrimaryPlaybackButton(
                        state = state,
                        onPrimaryAction = onPrimaryAction,
                        buttonSize = StudioSpacing.minTouchTarget,
                        iconSize = 24.dp
                    )
                }

                Box {
                    IconButton(
                        onClick = { showPlayerActions = true },
                        modifier = Modifier.size(StudioSpacing.minTouchTarget)
                    ) {
                        Icon(
                            imageVector = StudioIcons.MoreVert,
                            contentDescription = "More playback actions"
                        )
                    }
                    DropdownMenu(
                        expanded = showPlayerActions,
                        onDismissRequest = { showPlayerActions = false }
                    ) {
                        if (state.mode != PlaybackMode.ONLINE_RADIO_FM) {
                            DropdownMenuItem(
                                text = { Text("Equalizer") },
                                leadingIcon = {
                                    Icon(StudioIcons.Tune, contentDescription = null)
                                },
                                onClick = {
                                    showPlayerActions = false
                                    onOpenEqualizer()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(if (state.sleepTimerActive) "Sleep timer active" else "Sleep timer")
                                },
                                leadingIcon = {
                                    Icon(StudioIcons.Bedtime, contentDescription = null)
                                },
                                onClick = {
                                    showPlayerActions = false
                                    onOpenSleepTimer()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Stop playback") },
                            leadingIcon = {
                                Icon(StudioIcons.Stop, contentDescription = null)
                            },
                            onClick = {
                                showPlayerActions = false
                                onStopPlayback()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpandedPlayerSheet(
    state: NowPlayingUiState,
    hasFavorites: Boolean,
    onDismiss: () -> Unit,
    onPreviousFavorite: () -> Unit,
    onPrimaryAction: () -> Unit,
    onNextFavorite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onStopPlayback: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val title = resolvedStationTitle(state)
    val signalColor = signalDotColor(state)
    val statusText = expandedStatusLabel(state)
    val signalPulseActive = state.isPlaying && !state.streamFailed && !state.isResolving && !state.isBuffering
    val signalAlpha = rememberLiveSignalAlpha(signalPulseActive)
    val canSkip = hasFavorites || state.canSkipFavorites
    val sourceModeLabel = when {
        state.isResolving -> "Connecting"
        state.mode == PlaybackMode.ONLINE_RADIO_FM -> "OnlineRadioFM"
        else -> "Native stream"
    }
    val hasDistinctTrackTitle = state.liveTrackTitle.isNotBlank() &&
        !state.liveTrackTitle.equals(state.stationTitle, ignoreCase = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = StudioRadii.sheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Now playing",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Surface(
                        shape = StudioRadii.pillShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = sourceModeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = StudioIcons.KeyboardArrowDown,
                        contentDescription = "Collapse player"
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            StudioStationArtwork(
                artworkUrl = state.artworkUrl,
                contentDescription = null,
                size = 216.dp,
                shape = StudioRadii.cardShape,
                placeholderIcon = StudioIcons.GraphicEq,
                iconSize = 80.dp,
                modifier = Modifier.sizeIn(maxWidth = 216.dp, maxHeight = 216.dp)
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
            )

            if (hasDistinctTrackTitle) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.liveTrackTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                )
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer { alpha = signalAlpha }
                            .clip(CircleShape)
                            .background(signalColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val detailMessage = when {
                state.streamFailed && state.errorDetail.isNotBlank() -> state.errorDetail
                state.playbackMessage.isNotBlank() &&
                    !state.playbackMessage.equals(statusText, ignoreCase = true) -> state.playbackMessage
                else -> ""
            }
            if (detailMessage.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = detailMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.streamFailed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                )
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousFavorite,
                    enabled = canSkip,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = StudioIcons.SkipPrevious,
                        contentDescription = "Previous favourite station",
                        modifier = Modifier.size(32.dp)
                    )
                }

                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isBuffering && !state.isResolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(72.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    PrimaryPlaybackButton(
                        state = state,
                        onPrimaryAction = onPrimaryAction,
                        buttonSize = 64.dp,
                        iconSize = 32.dp
                    )
                }

                IconButton(
                    onClick = onNextFavorite,
                    enabled = canSkip,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = StudioIcons.SkipNext,
                        contentDescription = "Next favourite station",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (state.mode == PlaybackMode.ONLINE_RADIO_FM) {
                FilledTonalButton(
                    onClick = onStopPlayback,
                    modifier = Modifier
                        .heightIn(min = StudioSpacing.minTouchTarget)
                        .pressScale(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(StudioIcons.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Stop playback")
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Audio is managed directly by the OnlineRadioFM web player. Native equalizer and sleep timer apply to direct streams.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3
                ) {
                    SheetUtilityButton(
                        icon = StudioIcons.Tune,
                        label = "Equalizer",
                        onClick = onOpenEqualizer,
                        modifier = Modifier.widthIn(min = 96.dp)
                    )
                    SheetUtilityButton(
                        icon = StudioIcons.Bedtime,
                        label = if (state.sleepTimerActive) "Timer on" else "Sleep timer",
                        highlighted = state.sleepTimerActive,
                        onClick = onOpenSleepTimer,
                        modifier = Modifier.widthIn(min = 96.dp)
                    )
                    SheetUtilityButton(
                        icon = StudioIcons.Stop,
                        label = "Stop",
                        onClick = onStopPlayback,
                        modifier = Modifier.widthIn(min = 96.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerDialog(
    enabled: Boolean,
    presetIndex: Int,
    bandLevels: List<Int>,
    bassBoost: Int,
    stereoWidth: Int,
    loudnessBoost: Int,
    onToggle: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBandLevel: (Int, Int) -> Unit,
    onBassBoost: (Int) -> Unit,
    onStereoWidth: (Int) -> Unit,
    onLoudnessBoost: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioRadii.cardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Equalizer",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .studioAnimateContentSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = StudioRadii.innerBlockShape,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = StudioSpacing.minTouchTarget)
                            .toggleable(
                                value = enabled,
                                role = Role.Switch,
                                onValueChange = onToggle
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Shape the sound",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Applies to the native background player.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = enabled, onCheckedChange = null)
                    }
                }

                if (!EqualizerManager.attached) {
                    Surface(
                        shape = StudioRadii.innerBlockShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = "The equalizer attaches as soon as a native stream starts. Your settings are saved and applied automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Presets",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .semantics { heading() }
                        )
                        if (presetIndex == -1) {
                            Surface(
                                shape = StudioRadii.pillShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                            ) {
                                Text(
                                    text = "Custom curve",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EqualizerManager.presetNames.forEachIndexed { index, name ->
                            FilterChip(
                                selected = presetIndex == index,
                                onClick = { onSelectPreset(index) },
                                label = { Text(name) },
                                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Frequency bands",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    val minRange = EqualizerManager.levelRange.first.toFloat()
                    val maxRange = EqualizerManager.levelRange.last.toFloat()
                    val validRange = if (maxRange > minRange) minRange..maxRange else -1500f..1500f

                    EqualizerManager.bandFrequencies.forEachIndexed { index, freq ->
                        val level = bandLevels.getOrNull(index) ?: 0
                        EqualizerSliderRow(
                            label = formatBandFrequency(freq),
                            valueLabel = formatBandLevel(level),
                            value = level.toFloat().coerceIn(validRange.start, validRange.endInclusive),
                            valueRange = validRange,
                            enabled = enabled,
                            onValueChange = { onBandLevel(index, it.toInt()) }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Sound boost",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    EqualizerSliderRow(
                        label = "Bass",
                        valueLabel = "${bassBoost.coerceIn(0, 1000) / 10}%",
                        value = bassBoost.coerceIn(0, 1000) / 1000f,
                        valueRange = 0f..1f,
                        enabled = true,
                        onValueChange = { onBassBoost((it * 1000).toInt()) }
                    )
                    EqualizerSliderRow(
                        label = "Width",
                        valueLabel = "${stereoWidth.coerceIn(0, 1000) / 10}%",
                        value = stereoWidth.coerceIn(0, 1000) / 1000f,
                        valueRange = 0f..1f,
                        enabled = true,
                        onValueChange = { onStereoWidth((it * 1000).toInt()) }
                    )
                    EqualizerSliderRow(
                        label = "Gain",
                        valueLabel = formatGainMilliBels(loudnessBoost.coerceIn(0, 1000)),
                        value = loudnessBoost.coerceIn(0, 1000) / 1000f,
                        valueRange = 0f..1f,
                        enabled = true,
                        onValueChange = { onLoudnessBoost((it * 1000).toInt()) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun EqualizerSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                    stateDescription = valueLabel
                }
        )
    }
}

@Composable
fun SleepTimerDialog(
    sleepTimerActive: Boolean,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioRadii.cardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Sleep timer",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (sleepTimerActive) {
                        "Sleep timer active. Choose a new duration to replace it or cancel below."
                    } else {
                        "Pause radio playback automatically after:"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                listOf(15, 30, 45, 60, 90).forEach { minutes ->
                    FilledTonalButton(
                        onClick = {
                            onStartSleepTimer(minutes)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = StudioSpacing.minTouchTarget)
                    ) {
                        Text(
                            text = "$minutes minutes",
                            style = MaterialTheme.typography.labelLarge.withTabularNumerals()
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (sleepTimerActive) {
                TextButton(
                    onClick = {
                        onCancelSleepTimer()
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Text("Cancel timer", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
fun DirectorySourcesDialog(
    sources: List<WebSource>,
    onSaveSources: (List<WebSource>) -> Unit,
    onDismiss: () -> Unit
) {
    var customLabel by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }
    var customError by remember { mutableStateOf("") }
    val enabledCount = sources.count { it.enabled }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioRadii.cardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Directory sources",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Enabled directories appear in regional browsing and quick browse. At least one source must stay enabled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                sources.forEach { source ->
                    val isLastEnabled = source.enabled && enabledCount <= 1
                    Surface(
                        shape = StudioRadii.innerBlockShape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = StudioSpacing.minTouchTarget)
                                .toggleable(
                                    value = source.enabled,
                                    enabled = !isLastEnabled,
                                    role = Role.Checkbox,
                                    onValueChange = { nextEnabled ->
                                        if (!nextEnabled && enabledCount <= 1) return@toggleable
                                        onSaveSources(
                                            sources.map {
                                                if (it.id == source.id) it.copy(enabled = nextEnabled) else it
                                            }
                                        )
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Checkbox(
                                checked = source.enabled,
                                enabled = !isLastEnabled,
                                onCheckedChange = null
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = source.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isLastEnabled) {
                                        Text(
                                            text = "Required",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = source.home,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = StudioIcons.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add HTTPS directory",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                OutlinedTextField(
                    value = customLabel,
                    onValueChange = {
                        customLabel = it
                        if (customError.isNotEmpty()) customError = ""
                    },
                    label = { Text("Source name") },
                    placeholder = { Text("Optional display label") },
                    singleLine = true,
                    shape = StudioRadii.pillShape,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customUrl,
                    onValueChange = {
                        customUrl = it
                        if (customError.isNotEmpty()) customError = ""
                    },
                    label = { Text("HTTPS website URL") },
                    placeholder = { Text("https://example.com") },
                    isError = customError.isNotBlank(),
                    supportingText = {
                        Text(
                            text = customError.ifBlank { "Use a full https:// directory URL" },
                            color = if (customError.isNotBlank()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    singleLine = true,
                    shape = StudioRadii.pillShape,
                    modifier = Modifier.fillMaxWidth()
                )

                FilledTonalButton(
                    onClick = {
                        val next = SourceRegistry.addHttpsSource(sources, customLabel, customUrl)
                        if (next == null) {
                            customError = "Enter a valid, unique https:// URL."
                        } else {
                            onSaveSources(next)
                            customLabel = ""
                            customUrl = ""
                            customError = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Icon(StudioIcons.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add source")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun PrimaryPlaybackButton(
    state: NowPlayingUiState,
    onPrimaryAction: () -> Unit,
    buttonSize: Dp,
    iconSize: Dp
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val containerColor = when {
        state.streamFailed && state.mode != PlaybackMode.ONLINE_RADIO_FM ->
            MaterialTheme.colorScheme.errorContainer
        state.mode == PlaybackMode.ONLINE_RADIO_FM && state.onlineRadioMuted ->
            MaterialTheme.colorScheme.surfaceContainerHighest
        else -> MaterialTheme.colorScheme.primary
    }
    val contentColor = when {
        state.streamFailed && state.mode != PlaybackMode.ONLINE_RADIO_FM ->
            MaterialTheme.colorScheme.onErrorContainer
        state.mode == PlaybackMode.ONLINE_RADIO_FM && state.onlineRadioMuted ->
            MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onPrimary
    }
    val actionKey = when {
        state.isResolving -> "resolving"
        state.mode == PlaybackMode.ONLINE_RADIO_FM && state.onlineRadioMuted -> "unmute"
        state.mode == PlaybackMode.ONLINE_RADIO_FM -> "mute"
        state.streamFailed -> "retry"
        state.isPlaying -> "pause"
        else -> "play"
    }

    FilledIconButton(
        onClick = onPrimaryAction,
        enabled = !state.isResolving,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(buttonSize)
            .pressScale(interactionSource, enabled = !state.isResolving)
            .semantics {
                if (state.isResolving) contentDescription = "Connecting"
            },
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
            disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        if (state.isResolving) {
            CircularProgressIndicator(
                modifier = Modifier.size(iconSize * 0.85f),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            AnimatedContent(
                targetState = actionKey,
                transitionSpec = { studioIconSwapTransform(reducedMotion) },
                label = "primary_playback_icon"
            ) { targetKey ->
                val targetIcon = when (targetKey) {
                    "unmute" -> StudioIcons.VolumeOff
                    "mute" -> StudioIcons.VolumeUp
                    "retry" -> StudioIcons.Refresh
                    "pause" -> StudioIcons.Pause
                    else -> StudioIcons.PlayArrow
                }
                val targetDescription = when (targetKey) {
                    "unmute" -> "Unmute OnlineRadioFM"
                    "mute" -> "Mute OnlineRadioFM"
                    "retry" -> "Retry stream"
                    "pause" -> "Pause"
                    else -> "Play"
                }
                Icon(
                    imageVector = targetIcon,
                    contentDescription = targetDescription,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
private fun SheetUtilityButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .heightIn(min = StudioSpacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .clip(StudioRadii.innerBlockShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            ),
        shape = StudioRadii.innerBlockShape,
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun signalDotColor(state: NowPlayingUiState): Color = when {
    state.streamFailed -> MaterialTheme.colorScheme.error
    state.isResolving || state.isBuffering -> MaterialTheme.colorScheme.primary
    state.mode == PlaybackMode.ONLINE_RADIO_FM && state.onlineRadioMuted -> MaterialTheme.colorScheme.outline
    state.isPlaying -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.outline
}

private fun resolvedStationTitle(state: NowPlayingUiState): String = when {
    state.displayTitle.isNotBlank() -> state.displayTitle
    state.mode == PlaybackMode.ONLINE_RADIO_FM -> "OnlineRadioFM.in"
    else -> ""
}

private fun compactStatusLabel(state: NowPlayingUiState): String {
    if (state.isResolving) return "Connecting…"
    if (state.mode == PlaybackMode.ONLINE_RADIO_FM) {
        return when {
            state.streamFailed -> "OnlineRadioFM • Player error"
            state.isBuffering -> "OnlineRadioFM • Buffering…"
            state.onlineRadioMuted -> "OnlineRadioFM • Muted"
            state.isPlaying -> "OnlineRadioFM • Live"
            else -> "OnlineRadioFM • Website player"
        }
    }
    return when {
        state.streamFailed -> "Offline — tap Retry"
        state.isBuffering -> "Buffering…"
        state.isPlaying -> {
            val track = state.liveTrackTitle.trim()
            val info = state.streamInfo?.trim().orEmpty()
            when {
                track.isNotBlank() && !track.equals(state.stationTitle, ignoreCase = true) -> "Live • $track"
                info.isNotBlank() -> "Live • $info"
                state.sleepTimerActive -> "Sleep timer active"
                else -> "Live"
            }
        }
        state.sleepTimerActive -> "Sleep timer active"
        else -> "Paused"
    }
}

private fun expandedStatusLabel(state: NowPlayingUiState): String {
    if (state.isResolving) return "Connecting…"
    if (state.mode == PlaybackMode.ONLINE_RADIO_FM) {
        return when {
            state.streamFailed -> "OnlineRadioFM • Player error"
            state.isBuffering -> "OnlineRadioFM • Buffering…"
            state.onlineRadioMuted -> "OnlineRadioFM • Muted"
            state.isPlaying -> "OnlineRadioFM • Live"
            else -> "OnlineRadioFM • Website player"
        }
    }
    return when {
        state.streamFailed -> "Offline — tap Retry"
        state.isBuffering -> "Buffering…"
        state.isPlaying -> {
            val info = state.streamInfo?.trim().orEmpty()
            when {
                info.isNotBlank() -> "Live • $info"
                state.sleepTimerActive -> "Live • Sleep timer active"
                else -> "Live"
            }
        }
        state.sleepTimerActive -> "Sleep timer active"
        else -> "Paused"
    }
}

private fun formatBandFrequency(milliHz: Int): String =
    if (milliHz >= 1_000_000) String.format(Locale.US, "%.1f kHz", milliHz / 1_000_000f)
    else "${milliHz / 1000} Hz"

private fun formatBandLevel(milliBels: Int): String =
    (if (milliBels > 0) "+" else "") + String.format(Locale.US, "%.1f dB", milliBels / 100f)

private fun formatGainMilliBels(milliBels: Int): String =
    "+" + String.format(Locale.US, "%.1f dB", milliBels / 100f)
