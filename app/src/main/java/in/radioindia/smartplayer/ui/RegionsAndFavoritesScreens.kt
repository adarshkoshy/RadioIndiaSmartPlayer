package `in`.radioindia.smartplayer.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.NativeStreamStation
import `in`.radioindia.smartplayer.SavedStation

@Immutable
data class RadioRegion(
    val name: String,
    val path: String,
    val languages: String
)

val defaultRadioRegions: List<RadioRegion> = listOf(
    RadioRegion("All India", "/", "Hindi English"),
    RadioRegion("Kerala", "/radio/kerala", "Malayalam"),
    RadioRegion("Tamil Nadu", "/radio/tamil-nadu", "Tamil"),
    RadioRegion("Karnataka", "/radio/karnataka", "Kannada"),
    RadioRegion("Andhra Pradesh", "/radio/andhra-pradesh", "Telugu"),
    RadioRegion("Telangana", "/radio/telangana", "Telugu Urdu"),
    RadioRegion("Maharashtra", "/radio/maharashtra", "Marathi Hindi"),
    RadioRegion("Goa", "/radio/goa", "Konkani Marathi"),
    RadioRegion("Gujarat", "/radio/gujarat", "Gujarati"),
    RadioRegion("Punjab", "/radio/punjab", "Punjabi"),
    RadioRegion("Delhi", "/radio/national-capital-territory-of-delhi", "Hindi Punjabi English"),
    RadioRegion("Rajasthan", "/radio/rajasthan", "Hindi Rajasthani"),
    RadioRegion("Uttar Pradesh", "/radio/uttar-pradesh", "Hindi Urdu"),
    RadioRegion("West Bengal", "/radio/west-bengal", "Bengali"),
    RadioRegion("Assam", "/radio/assam", "Assamese Bengali"),
    RadioRegion("Odisha", "/radio/odisha", "Odia"),
    RadioRegion("Bihar", "/radio/bihar", "Hindi Maithili Bhojpuri"),
    RadioRegion("Haryana", "/radio/haryana", "Hindi Haryanvi"),
    RadioRegion("Himachal Pradesh", "/radio/himachal-pradesh", "Hindi Pahari"),
    RadioRegion("Jharkhand", "/radio/jharkhand", "Hindi Santali"),
    RadioRegion("Madhya Pradesh", "/radio/madhya-pradesh", "Hindi"),
    RadioRegion("Uttarakhand", "/radio/uttarakhand", "Hindi Garhwali Kumaoni")
)

/**
 * Searchable regional browser covering 22 Indian states and territories with
 * spoken-language tags and an actionable empty search state.
 */
@Composable
fun RegionsScreen(
    modifier: Modifier = Modifier,
    search: String,
    onSearch: (String) -> Unit,
    onOpen: (String) -> Unit,
    regions: List<RadioRegion> = defaultRadioRegions
) {
    val filtered = remember(search, regions) {
        val trimmed = search.trim()
        if (trimmed.isEmpty()) regions
        else regions.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.languages.contains(trimmed, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = StudioSpacing.screenHorizontal)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Explore by region",
                style = MaterialTheme.typography.headlineSmall,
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
                    text = if (filtered.size == 1) "1 region" else "${filtered.size} regions",
                    style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Select a state or region to browse stations across all enabled directories.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = search,
            onValueChange = onSearch,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Search regions") },
            placeholder = { Text("e.g. Kerala or Malayalam") },
            leadingIcon = { Icon(StudioIcons.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearch("") },
                        modifier = Modifier.size(StudioSpacing.minTouchTarget)
                    ) {
                        Icon(StudioIcons.Close, contentDescription = "Clear search")
                    }
                }
            },
            shape = StudioRadii.cardShape,
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                        .widthIn(max = StudioSpacing.maxReadableWidth)
                ) {
                    Surface(
                        shape = StudioRadii.thumbnailShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = StudioIcons.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "No regions match \"$search\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Try another state name or spoken language.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    FilledTonalButton(
                        onClick = { onSearch("") },
                        modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                    ) {
                        Text("Reset search")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(
                    items = filtered,
                    key = { it.path },
                    contentType = { "region" }
                ) { region ->
                    RegionCard(
                        region = region,
                        onClick = { onOpen(region.path) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionCard(
    region: RadioRegion,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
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
                onClickLabel = "Open ${region.name}",
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = StudioRadii.thumbnailShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = StudioIcons.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = region.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = region.languages,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = StudioIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Library screen rendered as a single smooth [LazyColumn] combining pinned
 * stations, recently played streams, and saved directory pages without any
 * nested height-capped scrolling containers.
 */
@Composable
fun FavoritesScreen(
    modifier: Modifier = Modifier,
    favorites: List<SavedStation>,
    nativeFavorites: List<NativeStreamStation>,
    recentStreams: List<NativeStreamStation>,
    onOpen: (String) -> Unit,
    onRemove: (SavedStation) -> Unit,
    onPlayNative: (NativeStreamStation) -> Unit,
    onRemoveNative: (NativeStreamStation) -> Unit,
    onEditNative: (NativeStreamStation) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = StudioSpacing.screenHorizontal,
            end = StudioSpacing.screenHorizontal,
            top = 12.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "library_title", contentType = "screen_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Your library",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Pinned stations, listening history, and saved directories",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                )
            }
        }

        item(key = "pinned_header", contentType = "section_header") {
            Spacer(Modifier.height(4.dp))
            LibrarySectionHeader(title = "Pinned stations", count = nativeFavorites.size)
        }

        if (nativeFavorites.isEmpty()) {
            item(key = "pinned_empty", contentType = "empty_state") {
                EmptyLibrarySectionCard(
                    message = "No pinned stations yet. Star a station from a directory or add a stream on Listen."
                )
            }
        } else {
            items(
                items = nativeFavorites,
                key = { "pinned_${it.url}" },
                contentType = { "pinned_station" }
            ) { station ->
                PinnedLibraryCard(
                    station = station,
                    onPlay = { onPlayNative(station) },
                    onRemove = { onRemoveNative(station) },
                    onEdit = { onEditNative(station) }
                )
            }
        }

        item(key = "recent_header", contentType = "section_header") {
            Spacer(Modifier.height(6.dp))
            LibrarySectionHeader(title = "Recently played", count = recentStreams.size)
        }

        if (recentStreams.isEmpty()) {
            item(key = "recent_empty", contentType = "empty_state") {
                EmptyLibrarySectionCard(
                    message = "Stations you listen to will appear here for quick replay."
                )
            }
        } else {
            items(
                items = recentStreams,
                key = { "recent_${it.url}" },
                contentType = { "recent_station" }
            ) { station ->
                RecentStationCard(
                    station = station,
                    onPlay = { onPlayNative(station) }
                )
            }
        }

        item(key = "saved_dirs_header", contentType = "section_header") {
            Spacer(Modifier.height(6.dp))
            LibrarySectionHeader(title = "Saved directories", count = favorites.size)
        }

        if (favorites.isEmpty()) {
            item(key = "saved_dirs_empty", contentType = "empty_state") {
                EmptyLibrarySectionCard(
                    message = "No saved directory pages."
                )
            }
        } else {
            items(
                items = favorites,
                key = { "dir_${it.url}" },
                contentType = { "saved_directory" }
            ) { item ->
                SavedDirectoryCard(
                    item = item,
                    onOpen = { onOpen(item.url) },
                    onRemove = { onRemove(item) }
                )
            }
        }
    }
}

@Composable
private fun LibrarySectionHeader(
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
            style = MaterialTheme.typography.titleMedium,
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

@Composable
private fun EmptyLibrarySectionCard(message: String) {
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(StudioSpacing.cardPaddingCompact)
                .widthIn(max = StudioSpacing.maxReadableWidth)
        )
    }
}

@Composable
private fun PinnedLibraryCard(
    station: NativeStreamStation,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onEdit: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val meta = remember(station.region, station.language, station.genre) {
        listOf(station.region, station.language, station.genre)
            .filter { it.isNotBlank() && !it.startsWith("directory-") }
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
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = StudioIcons.Star,
                    contentDescription = "Remove ${station.title} from favourites",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = StudioIcons.MoreVert,
                        contentDescription = "Manage ${station.title}"
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit details") },
                        leadingIcon = { Icon(StudioIcons.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove from favourites") },
                        leadingIcon = { Icon(StudioIcons.StarBorder, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentStationCard(
    station: NativeStreamStation,
    onPlay: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val meta = remember(station.region, station.language) {
        listOf(station.region, station.language)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { "Recently played" }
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
                size = 44.dp,
                shape = StudioRadii.thumbnailShape,
                placeholderIcon = StudioIcons.History,
                placeholderContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                placeholderIconTint = MaterialTheme.colorScheme.onSurfaceVariant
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
            Icon(
                imageVector = StudioIcons.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SavedDirectoryCard(
    item: SavedStation,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val displayHost = remember(item.url) {
        item.url.removePrefix("https://").removePrefix("http://")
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
                onClickLabel = "Open ${item.title}",
                onClick = onOpen
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = StudioRadii.thumbnailShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = StudioIcons.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displayHost,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = StudioIcons.DeleteOutline,
                    contentDescription = "Remove ${item.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
