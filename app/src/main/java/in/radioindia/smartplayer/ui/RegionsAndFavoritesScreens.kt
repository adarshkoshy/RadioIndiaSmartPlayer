package `in`.radioindia.smartplayer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.radioindia.smartplayer.NativeStreamStation
import `in`.radioindia.smartplayer.SavedStation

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
                color = MaterialTheme.colorScheme.onBackground
            )
            Surface(
                shape = StudioRadii.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "${filtered.size} regions",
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = search,
            onValueChange = onSearch,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search state or language (e.g. Malayalam)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearch("") },
                        modifier = Modifier.size(StudioSpacing.minTouchTarget)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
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
                    modifier = Modifier.padding(24.dp)
                ) {
                    Surface(
                        shape = StudioRadii.thumbnailShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "No regions match \"$search\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Try another state name or spoken language.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(onClick = { onSearch("") }) {
                        Text("Reset search")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                items(filtered, key = { it.path }) { region ->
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
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = StudioRadii.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        imageVector = Icons.Rounded.LocationOn,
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open ${region.name}",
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
            horizontal = StudioSpacing.screenHorizontal,
            vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "library_title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Your library",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Pinned stations, listening history, and saved directories",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "pinned_header") {
            Spacer(Modifier.height(4.dp))
            LibrarySectionHeader(title = "Pinned stations", count = nativeFavorites.size)
        }

        if (nativeFavorites.isEmpty()) {
            item(key = "pinned_empty") {
                EmptyLibrarySectionCard(
                    message = "No pinned stations yet. Star a station from a directory or add a stream on Listen."
                )
            }
        } else {
            items(nativeFavorites, key = { "pinned_${it.url}" }) { station ->
                PinnedLibraryCard(
                    station = station,
                    onPlay = { onPlayNative(station) },
                    onRemove = { onRemoveNative(station) },
                    onEdit = { onEditNative(station) }
                )
            }
        }

        item(key = "recent_header") {
            Spacer(Modifier.height(6.dp))
            LibrarySectionHeader(title = "Recently played", count = recentStreams.size)
        }

        if (recentStreams.isEmpty()) {
            item(key = "recent_empty") {
                EmptyLibrarySectionCard(
                    message = "Stations you listen to will appear here for quick replay."
                )
            }
        } else {
            items(recentStreams, key = { "recent_${it.url}" }) { station ->
                RecentStationCard(
                    station = station,
                    onPlay = { onPlayNative(station) }
                )
            }
        }

        item(key = "saved_dirs_header") {
            Spacer(Modifier.height(6.dp))
            LibrarySectionHeader(title = "Saved directories", count = favorites.size)
        }

        if (favorites.isEmpty()) {
            item(key = "saved_dirs_empty") {
                EmptyLibrarySectionCard(
                    message = "No saved directory pages."
                )
            }
        } else {
            items(favorites, key = { "dir_${it.url}" }) { item ->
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
            color = MaterialTheme.colorScheme.onBackground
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(StudioSpacing.cardPaddingCompact)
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

    Card(
        onClick = onPlay,
        shape = StudioRadii.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (station.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = station.artworkUrl,
                    contentDescription = "${station.title} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(StudioRadii.thumbnailShape)
                )
            } else {
                Surface(
                    shape = StudioRadii.thumbnailShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = station.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(station.region, station.language, station.genre)
                    .filter { it.isNotBlank() && !it.startsWith("directory-") }
                    .joinToString(" â¢ ")
                    .ifBlank { "Tap to play" }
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
                    imageVector = Icons.Rounded.Star,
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
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Manage ${station.title}"
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit details") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove from favourites") },
                        leadingIcon = { Icon(Icons.Rounded.StarBorder, contentDescription = null) },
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
    Card(
        onClick = onPlay,
        shape = StudioRadii.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(StudioSpacing.cardPaddingCompact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (station.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = station.artworkUrl,
                    contentDescription = "${station.title} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(StudioRadii.thumbnailShape)
                )
            } else {
                Surface(
                    shape = StudioRadii.thumbnailShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = station.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(station.region, station.language)
                    .filter { it.isNotBlank() }
                    .joinToString(" â¢ ")
                    .ifBlank { "Recently played" }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play ${station.title}",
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
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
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
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpen)
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.url.removePrefix("https://").removePrefix("http://"),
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
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${item.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}