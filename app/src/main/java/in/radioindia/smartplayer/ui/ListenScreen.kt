package `in`.radioindia.smartplayer.ui

import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.AddStationDialog
import `in`.radioindia.smartplayer.NativeStreamStation
import `in`.radioindia.smartplayer.WebSource
import java.net.URI

/**
 * Primary receiver home tab built as a single smooth-scrolling [LazyColumn]:
 * optional contextual status banner, Studio Receiver hero banner with quick
 * actions, Continue Listening card, Browse Directories horizontal strip, and
 * Pinned Favourites list (or inviting empty state).
 */
@Composable
fun ListenScreen(
    modifier: Modifier = Modifier,
    sources: List<WebSource>,
    onOpenSource: (WebSource) -> Unit,
    resumeStation: NativeStreamStation?,
    onPlayResume: (NativeStreamStation) -> Unit,
    playbackMessage: String,
    nativeFavorites: List<NativeStreamStation>,
    onPlayNativeFavorite: (NativeStreamStation) -> Unit,
    onOpenRegions: () -> Unit,
    onAddStream: (
        title: String,
        streamUrl: String,
        artworkUrl: String,
        region: String,
        language: String,
        genre: String,
        favorite: Boolean
    ) -> Unit
) {
    var showStreamDialog by remember { mutableStateOf(false) }
    var bannerDismissed by remember(playbackMessage) { mutableStateOf(false) }
    val enabledSources = remember(sources) {
        sources.filter { it.enabled }.ifEmpty { sources }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = StudioSpacing.screenHorizontal,
            end = StudioSpacing.screenHorizontal,
            top = 12.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(StudioSpacing.sectionGap)
    ) {
        if (playbackMessage.isNotBlank() && !bannerDismissed) {
            item(key = "status_banner", contentType = "status_banner") {
                PlaybackStatusBanner(
                    message = playbackMessage,
                    onDismiss = { bannerDismissed = true }
                )
            }
        }

        item(key = "hero_banner", contentType = "hero_banner") {
            StudioReceiverHeroCard(
                onOpenRegions = onOpenRegions,
                onOpenAddStream = { showStreamDialog = true }
            )
        }

        if (resumeStation != null) {
            item(key = "continue_listening", contentType = "continue_listening") {
                ContinueListeningCard(
                    station = resumeStation,
                    onPlay = { onPlayResume(resumeStation) }
                )
            }
        }

        if (enabledSources.isNotEmpty()) {
            item(key = "browse_directories", contentType = "browse_directories") {
                BrowseDirectoriesSection(
                    sources = enabledSources,
                    onOpenSource = onOpenSource
                )
            }
        }

        item(key = "favourites_header", contentType = "section_header") {
            SectionHeaderWithCount(
                title = "Pinned favourites",
                count = nativeFavorites.size
            )
        }

        if (nativeFavorites.isEmpty()) {
            item(key = "favourites_empty", contentType = "empty_state") {
                EmptyFavouritesCard(
                    onOpenRegions = onOpenRegions,
                    onOpenAddStream = { showStreamDialog = true }
                )
            }
        } else {
            items(
                items = nativeFavorites,
                key = { "fav_${it.url}" },
                contentType = { "pinned_favorite" }
            ) { station ->
                PinnedFavoriteStationCard(
                    station = station,
                    onPlay = { onPlayNativeFavorite(station) }
                )
            }
        }
    }

    if (showStreamDialog) {
        AddStationDialog(
            onDismiss = { showStreamDialog = false },
            onAdd = onAddStream
        )
    }
}

@Composable
private fun PlaybackStatusBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .studioAnimateContentSize()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = StudioIcons.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = StudioIcons.Close,
                    contentDescription = "Dismiss status message",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioReceiverHeroCard(
    onOpenRegions: () -> Unit,
    onOpenAddStream: () -> Unit
) {
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(StudioSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = StudioRadii.thumbnailShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = StudioIcons.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Live Indian Radio",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Broadcast directories and direct streams in one receiver.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenRegions,
                    modifier = Modifier
                        .heightIn(min = StudioSpacing.minTouchTarget)
                        .pressScale()
                ) {
                    Icon(
                        imageVector = StudioIcons.Public,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Browse regions")
                }
                Button(
                    onClick = onOpenAddStream,
                    modifier = Modifier
                        .heightIn(min = StudioSpacing.minTouchTarget)
                        .pressScale()
                ) {
                    Icon(
                        imageVector = StudioIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Add stream")
                }
            }
        }
    }
}

@Composable
private fun ContinueListeningCard(
    station: NativeStreamStation,
    onPlay: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val meta = remember(station.region, station.language) {
        listOf(station.region, station.language)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
    }

    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, enabled = true)
            .clip(StudioRadii.cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClickLabel = "Resume ${station.title}",
                onClick = onPlay
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(StudioSpacing.cardPaddingCompact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioStationArtwork(
                artworkUrl = station.artworkUrl,
                contentDescription = null,
                size = 48.dp,
                shape = StudioRadii.thumbnailShape,
                placeholderIcon = StudioIcons.Radio,
                placeholderContainerColor = MaterialTheme.colorScheme.surface,
                placeholderIconTint = MaterialTheme.colorScheme.secondary
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Continue listening",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = station.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = StudioIcons.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowseDirectoriesSection(
    sources: List<WebSource>,
    onOpenSource: (WebSource) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderWithCount(
            title = "Browse directories",
            count = sources.size
        )
        LazyRow(
            modifier = Modifier.testTag("browse_directories_row"),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = sources,
                key = { it.id },
                contentType = { "directory_source" }
            ) { source ->
                DirectorySourceCard(
                    source = source,
                    onClick = { onOpenSource(source) }
                )
            }
        }
    }
}

@Composable
private fun DirectorySourceCard(
    source: WebSource,
    onClick: () -> Unit
) {
    val isOnlineRadioFm = source.id == "onlineradiofm"
    val hostText = remember(source.home) { extractHostLabel(source.home) }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .widthIn(min = 160.dp, max = 216.dp)
            .pressScale(interactionSource, enabled = true)
            .clip(StudioRadii.cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClickLabel = "Browse ${source.label}",
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier.padding(StudioSpacing.cardPaddingCompact),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = StudioRadii.thumbnailShape,
                    color = if (isOnlineRadioFm) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isOnlineRadioFm) {
                                StudioIcons.Podcasts
                            } else {
                                StudioIcons.Language
                            },
                            contentDescription = null,
                            tint = if (isOnlineRadioFm) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = StudioRadii.pillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = if (source.custom) "Custom" else "Directory",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = source.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = hostText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PinnedFavoriteStationCard(
    station: NativeStreamStation,
    onPlay: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val meta = remember(station.region, station.language) {
        listOf(station.region, station.language)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { "Tap to play" }
    }

    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, enabled = true)
            .clip(StudioRadii.cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClickLabel = "Play ${station.title}",
                onClick = onPlay
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(StudioSpacing.cardPaddingCompact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudioStationArtwork(
                artworkUrl = station.artworkUrl,
                contentDescription = null,
                size = 48.dp,
                shape = StudioRadii.thumbnailShape,
                placeholderIcon = StudioIcons.Radio,
                placeholderContainerColor = MaterialTheme.colorScheme.primaryContainer,
                placeholderIconTint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = station.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = StudioIcons.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyFavouritesCard(
    onOpenRegions: () -> Unit,
    onOpenAddStream: () -> Unit
) {
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = StudioRadii.thumbnailShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = StudioIcons.Bookmarks,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = "No pinned stations yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Star stations in a regional directory or add a direct broadcaster stream.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenRegions,
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Text("Explore regions")
                }
                TextButton(
                    onClick = onOpenAddStream,
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Text("Add stream")
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderWithCount(
    title: String,
    count: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .semantics { heading() }
        )
        Surface(
            shape = StudioRadii.pillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

private fun extractHostLabel(rawUrl: String): String = try {
    URI(rawUrl).host?.removePrefix("www.").orEmpty().ifBlank { rawUrl }
} catch (_: Exception) {
    rawUrl.removePrefix("https://").removePrefix("http://").substringBefore("/")
}
