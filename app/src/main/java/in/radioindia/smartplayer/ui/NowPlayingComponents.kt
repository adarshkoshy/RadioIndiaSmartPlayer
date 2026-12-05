package `in`.radioindia.smartplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.radioindia.smartplayer.EqualizerManager
import `in`.radioindia.smartplayer.NowPlayingUiState
import `in`.radioindia.smartplayer.PlaybackMode
import `in`.radioindia.smartplayer.SourceRegistry
import `in`.radioindia.smartplayer.WebSource
import java.util.Locale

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
                    .clickable(onClick = onOpenPlayer)
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StationArtwork(
                    artworkUrl = state.artworkUrl,
                    stationTitle = title,
                    size = 48.dp,
                    iconSize = 24.dp,
                    modifier = Modifier.clip(StudioRadii.thumbnailShape)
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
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
                    enabled = hasFavorites,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous favourite station"
                    )
                }

                Box(
                    modifier = Modifier.size(StudioSpacing.minTouchTarget),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isBuffering && !state.isResolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    PrimaryPlaybackButton(
                        state = state,
                        onPrimaryAction = onPrimaryAction,
                        buttonSize = 44.dp,
                        iconSize = 24.dp
                    )
                }

                Box {
                    IconButton(
                        onClick = { showPlayerActions = true },
                        modifier = Modifier.size(StudioSpacing.minTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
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
                                    Icon(Icons.Rounded.Tune, contentDescription = null)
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
                                    Icon(Icons.Rounded.Bedtime, contentDescription = null)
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
                                Icon(Icons.Rounded.Stop, contentDescription = null)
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

@OptIn(ExperimentalMaterial3Api::class)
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
                        color = MaterialTheme.colorScheme.onSurface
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
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse player"
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            StationArtwork(
                artworkUrl = state.artworkUrl,
                stationTitle = title,
                size = 216.dp,
                iconSize = 80.dp,
                modifier = Modifier
                    .sizeIn(maxWidth = 216.dp, maxHeight = 216.dp)
                    .clip(RoundedCornerShape(StudioRadii.sheet))
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (hasDistinctTrackTitle) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.liveTrackTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(signalColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.playbackMessage.isNotBlank() &&
                !state.playbackMessage.equals(statusText, ignoreCase = true)
            ) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.playbackMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.streamFailed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
                    enabled = hasFavorites,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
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
                    enabled = hasFavorites,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next favourite station",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (state.mode == PlaybackMode.ONLINE_RADIO_FM) {
                FilledTonalButton(
                    onClick = onStopPlayback,
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Stop playback")
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Audio is managed directly by the OnlineRadioFM web player. Native equalizer and sleep timer apply to direct streams.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SheetUtilityButton(
                        icon = Icons.Rounded.Tune,
                        label = "Equalizer",
                        onClick = onOpenEqualizer,
                        modifier = Modifier.weight(1f)
                    )
                    SheetUtilityButton(
                        icon = Icons.Rounded.Bedtime,
                        label = if (state.sleepTimerActive) "Timer on" else "Sleep timer",
                        highlighted = state.sleepTimerActive,
                        onClick = onOpenSleepTimer,
                        modifier = Modifier.weight(1f)
                    )
                    SheetUtilityButton(
                        icon = Icons.Rounded.Stop,
                        label = "Stop",
                        onClick = onStopPlayback,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Equalizer",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = StudioRadii.cardShape,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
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
                        Switch(checked = enabled, onCheckedChange = onToggle)
                    }
                }

                if (!EqualizerManager.attached) {
                    Surface(
                        shape = StudioRadii.cardShape,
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
                    Text(
                        text = "Presets",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = presetIndex == -1,
                            onClick = { },
                            label = { Text("Custom") }
                        )
                        EqualizerManager.presetNames.forEachIndexed { index, name ->
                            FilterChip(
                                selected = presetIndex == index,
                                onClick = { onSelectPreset(index) },
                                label = { Text(name) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Frequency bands",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val minRange = EqualizerManager.levelRange.first.toFloat()
                    val maxRange = EqualizerManager.levelRange.last.toFloat()
                    val validRange = if (maxRange > minRange) minRange..maxRange else -1500f..1500f

                    EqualizerManager.bandFrequencies.forEachIndexed { index, freq ->
                        val level = bandLevels.getOrNull(index) ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatBandFrequency(freq),
                                style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(64.dp)
                            )
                            Slider(
                                value = level.toFloat().coerceIn(validRange.start, validRange.endInclusive),
                                onValueChange = { onBandLevel(index, it.toInt()) },
                                valueRange = validRange,
                                enabled = enabled,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatBandLevel(level),
                                style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(60.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Sound boost",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bass",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(64.dp)
                        )
                        Slider(
                            value = bassBoost.coerceIn(0, 1000) / 1000f,
                            onValueChange = { onBassBoost((it * 1000).toInt()) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${bassBoost.coerceIn(0, 1000) / 10}%",
                            style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(60.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Width",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(64.dp)
                        )
                        Slider(
                            value = stereoWidth.coerceIn(0, 1000) / 1000f,
                            onValueChange = { onStereoWidth((it * 1000).toInt()) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${stereoWidth.coerceIn(0, 1000) / 10}%",
                            style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(60.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gain",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(64.dp)
                        )
                        Slider(
                            value = loudnessBoost.coerceIn(0, 1000) / 1000f,
                            onValueChange = { onLoudnessBoost((it * 1000).toInt()) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatGainMilliBels(loudnessBoost.coerceIn(0, 1000)),
                            style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(60.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Sleep timer",
                style = MaterialTheme.typography.headlineSmall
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
                    }
                ) {
                    Text("Cancel timer", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Directory sources",
                style = MaterialTheme.typography.headlineSmall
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
                        shape = StudioRadii.cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable(enabled = !isLastEnabled) {
                                    val nextEnabled = !source.enabled
                                    if (!nextEnabled && enabledCount <= 1) return@clickable
                                    onSaveSources(
                                        sources.map {
                                            if (it.id == source.id) it.copy(enabled = nextEnabled) else it
                                        }
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = source.enabled,
                                enabled = !isLastEnabled,
                                onCheckedChange = { checked ->
                                    if (!checked && enabledCount <= 1) return@Checkbox
                                    onSaveSources(
                                        sources.map {
                                            if (it.id == source.id) it.copy(enabled = checked) else it
                                        }
                                    )
                                }
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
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
                                        overflow = TextOverflow.Ellipsis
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
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add HTTPS directory",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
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
                    supportingText = if (customError.isNotBlank()) {
                        { Text(customError, color = MaterialTheme.colorScheme.error) }
                    } else null,
                    singleLine = true,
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
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add source")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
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
    val icon: ImageVector = when {
        state.mode == PlaybackMode.ONLINE_RADIO_FM && state.onlineRadioMuted -> Icons.AutoMirrored.Rounded.VolumeOff
        state.mode == PlaybackMode.ONLINE_RADIO_FM -> Icons.AutoMirrored.Rounded.VolumeUp
        state.streamFailed -> Icons.Rounded.Refresh
        state.isPlaying -> Icons.Rounded.Pause
        else -> Icons.Rounded.PlayArrow
    }
    val contentDescription = when {
        state.isResolving -> "Connecting"
        state.mode == PlaybackMode.ONLINE_RADIO_FM && state.onlineRadioMuted -> "Unmute OnlineRadioFM"
        state.mode == PlaybackMode.ONLINE_RADIO_FM -> "Mute OnlineRadioFM"
        state.streamFailed -> "Retry stream"
        state.isPlaying -> "Pause"
        else -> "Play"
    }

    FilledIconButton(
        onClick = onPrimaryAction,
        enabled = !state.isResolving,
        modifier = Modifier.size(buttonSize),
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
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun StationArtwork(
    artworkUrl: String,
    stationTitle: String,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(iconSize)
        )
        if (artworkUrl.isNotBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = if (stationTitle.isNotBlank()) "$stationTitle artwork" else "Station artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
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
    Surface(
        modifier = modifier
            .heightIn(min = StudioSpacing.minTouchTarget)
            .clip(StudioRadii.cardShape)
            .clickable(onClick = onClick),
        shape = StudioRadii.cardShape,
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
                maxLines = 1,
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
    if (state.isResolving) return "Connectingâ¦"
    if (state.mode == PlaybackMode.ONLINE_RADIO_FM) {
        return when {
            state.streamFailed -> "OnlineRadioFM â¢ Player error"
            state.isBuffering -> "OnlineRadioFM â¢ Bufferingâ¦"
            state.onlineRadioMuted -> "OnlineRadioFM â¢ Muted"
            state.isPlaying -> "OnlineRadioFM â¢ Live"
            else -> "OnlineRadioFM â¢ Website player"
        }
    }
    return when {
        state.streamFailed -> "Offline â tap Retry"
        state.isBuffering -> "Bufferingâ¦"
        state.isPlaying -> {
            val track = state.liveTrackTitle.trim()
            val info = state.streamInfo?.trim().orEmpty()
            when {
                track.isNotBlank() && !track.equals(state.stationTitle, ignoreCase = true) -> "Live â¢ $track"
                info.isNotBlank() -> "Live â¢ $info"
                state.sleepTimerActive -> "Sleep timer active"
                else -> "Live"
            }
        }
        state.sleepTimerActive -> "Sleep timer active"
        else -> "Paused"
    }
}

private fun expandedStatusLabel(state: NowPlayingUiState): String {
    if (state.isResolving) return "Connectingâ¦"
    if (state.mode == PlaybackMode.ONLINE_RADIO_FM) {
        return when {
            state.streamFailed -> "OnlineRadioFM â¢ Player error"
            state.isBuffering -> "OnlineRadioFM â¢ Bufferingâ¦"
            state.onlineRadioMuted -> "OnlineRadioFM â¢ Muted"
            state.isPlaying -> "OnlineRadioFM â¢ Live"
            else -> "OnlineRadioFM â¢ Website player"
        }
    }
    return when {
        state.streamFailed -> "Offline â tap Retry"
        state.isBuffering -> "Bufferingâ¦"
        state.isPlaying -> {
            val info = state.streamInfo?.trim().orEmpty()
            when {
                info.isNotBlank() -> "Live â¢ $info"
                state.sleepTimerActive -> "Live â¢ Sleep timer active"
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