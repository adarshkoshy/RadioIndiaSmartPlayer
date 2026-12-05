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




app/src/main/java/in/radioindia/smartplayer/ui/Theme.kt
package `in`.radioindia.smartplayer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Broadcast Studio Receiver design tokens, color schemes, typography and geometry.
 */
object StudioColors {
    // Dark palette
    val StudioCanvas = Color(0xFF0E1116)
    val StudioSurface = Color(0xFF151A22)
    val StudioSurfaceLow = Color(0xFF12171E)
    val StudioSurfaceContainer = Color(0xFF1A212B)
    val StudioSurfaceHigh = Color(0xFF222B38)
    val BroadcastAmber = Color(0xFFF59E0B)
    val SignalTeal = Color(0xFF2DD4BF)
    val StudioCoral = Color(0xFFFB923C)
    val ErrorSignal = Color(0xFFFB7185)

    // Light palette
    val StudioPaper = Color(0xFFF6F7F9)
    val BroadcastCopper = Color(0xFFB45309)
    val SignalTealDeep = Color(0xFF0F766E)
    val StudioCoralDeep = Color(0xFFC2410C)
    val ErrorSignalDeep = Color(0xFFBE123C)
}

val StudioDarkScheme: ColorScheme = darkColorScheme(
    primary = StudioColors.BroadcastAmber,
    onPrimary = Color(0xFF1C1200),
    primaryContainer = Color(0xFF3B2806),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = StudioColors.SignalTeal,
    onSecondary = Color(0xFF002823),
    secondaryContainer = Color(0xFF0F3834),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = StudioColors.StudioCoral,
    onTertiary = Color(0xFF2C1200),
    tertiaryContainer = Color(0xFF4A2105),
    onTertiaryContainer = Color(0xFFFFEDD5),
    error = StudioColors.ErrorSignal,
    onError = Color(0xFF2D0610),
    errorContainer = Color(0xFF4C0D1B),
    onErrorContainer = Color(0xFFFFE4E6),
    background = StudioColors.StudioCanvas,
    onBackground = Color(0xFFF1F5F9),
    surface = StudioColors.StudioSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2633),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0A0D12),
    surfaceContainerLow = StudioColors.StudioSurfaceLow,
    surfaceContainer = StudioColors.StudioSurfaceContainer,
    surfaceContainerHigh = StudioColors.StudioSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2A3544),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF232D3B)
)

val StudioLightScheme: ColorScheme = lightColorScheme(
    primary = StudioColors.BroadcastCopper,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = StudioColors.SignalTealDeep,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = StudioColors.StudioCoralDeep,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFEDD5),
    onTertiaryContainer = Color(0xFF431407),
    error = StudioColors.ErrorSignalDeep,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519),
    background = StudioColors.StudioPaper,
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4F8),
    surfaceContainer = Color(0xFFE9EEF4),
    surfaceContainerHigh = Color(0xFFE1E7EF),
    surfaceContainerHighest = Color(0xFFD8E0EA),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1)
)

val StudioTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )
)

fun TextStyle.withTabularNumerals(): TextStyle = copy(fontFeatureSettings = "tnum")

object StudioSpacing {
    val screenHorizontal: Dp = 16.dp
    val sectionGap: Dp = 20.dp
    val cardPadding: Dp = 16.dp
    val cardPaddingCompact: Dp = 14.dp
    val itemGap: Dp = 12.dp
    val tightGap: Dp = 8.dp
    val minTouchTarget: Dp = 48.dp
}

object StudioRadii {
    val sheet: Dp = 24.dp
    val card: Dp = 16.dp
    val thumbnail: Dp = 12.dp
    val pill: Dp = 10.dp

    val sheetShape = RoundedCornerShape(topStart = sheet, topEnd = sheet)
    val cardShape = RoundedCornerShape(card)
    val thumbnailShape = RoundedCornerShape(thumbnail)
    val pillShape = RoundedCornerShape(pill)
}

@Composable
fun RadioIndiaStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) StudioDarkScheme else StudioLightScheme,
        typography = StudioTypography,
        content = content
    )
}




app/src/main/res/values/styles.xml
 
     
         sans
         #B45309
         @android:color/transparent
         @android:color/transparent
         true
    




app/src/test/java/in/radioindia/smartplayer/ChallengerRegressionTest.kt
package `in`.radioindia.smartplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class ChallengerRegressionTest {

    private fun encryptStream(plain: String, ivHex: String, timestamp: String): ByteArray {
        val keyBytes = ByteArray(32)
        for (i in 0 until 32) {
            keyBytes[i] = timestamp[i % timestamp.length].code.toByte()
        }
        val cleanHex = if (ivHex.length % 2 != 0) "0$ivHex" else ivHex
        val iv = ByteArray(cleanHex.length / 2) { i ->
            cleanHex.substring(2 * i, 2 * i + 2).toInt(16).toByte()
        }
        val cipher = Cipher.getInstance("AES/CFB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    }

    @Test
    fun decryptStream_handlesUnpaddedWhitespaceOddIvAndShortLongTimestamps() {
        val ivHex = "00112233445566778899aabbccddeeff"
        val url = "https://stream.example.in/radio/mirchi_983.aac?token=abc-123"

        // Short 1-char timestamp and >32-char timestamp
        for (ts in listOf("7", "1733400000", "1234567890123456789012345678901234567890")) {
            val encrypted = encryptStream("  $url \r\n", ivHex, ts)
            val unpaddedStd = Base64.getEncoder().withoutPadding().encodeToString(encrypted)
            val unpaddedUrlSafe = Base64.getUrlEncoder().withoutPadding().encodeToString(encrypted)
            val withWhitespace = unpaddedStd.chunked(12).joinToString("\n ")

            assertEquals(url, WebCatalog.decryptStream(unpaddedStd, ivHex, ts))
            assertEquals(url, WebCatalog.decryptStream(unpaddedUrlSafe, ivHex, ts))
            assertEquals(url, WebCatalog.decryptStream(withWhitespace, ivHex, ts))
        }

        // Odd-length 31-hex-char IV (left-padded with '0')
        val oddIvHex = "112233445566778899aabbccddeeff0"
        val oddEncrypted = encryptStream("http://icecast.example.in:8000/live", oddIvHex, "1733400000")
        val oddB64 = Base64.getEncoder().encodeToString(oddEncrypted)
        assertEquals(
            "http://icecast.example.in:8000/live",
            WebCatalog.decryptStream(oddB64, oddIvHex, "1733400000")
        )
    }

    @Test
    fun decryptStream_rejectsMalformedAndNonHttpInputs() {
        val ivHex = "00112233445566778899aabbccddeeff"
        val ts = "1733400000"

        assertNull(WebCatalog.decryptStream("   ", ivHex, ts))
        assertNull(WebCatalog.decryptStream("====", ivHex, ts))
        assertNull(WebCatalog.decryptStream("YWJj!@#", ivHex, ts))
        assertNull(WebCatalog.decryptStream("SGVsbG8=", "0011", ts)) // wrong IV length
        assertNull(WebCatalog.decryptStream("SGVsbG8=", "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz", ts)) // non-hex IV

        val nonHttp = Base64.getEncoder().encodeToString(encryptStream("rtmp://live.example.com/app", ivHex, ts))
        assertNull(WebCatalog.decryptStream(nonHttp, ivHex, ts))
    }

    @Test
    fun parseListing_handlesPlaceholdersDuplicateMergesAndMalformedArrayEntries() {
        val json = """
            [
              null,
              123,
              "invalid-entry",
              {"t": "Radio Mirchi 98.3 FM", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/load.gif?v=2"},
              {"t": "", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/radio/100/radio-mirchi.webp"},
              {"t": "Vividh Bharati", "u": "https://onlineradiofm.in/stations/vividh-bharati", "i": "https://onlineradiofm.in/assets/image/load.gif#lazy"},
              {"t": "Vividh Bharati Duplicate", "u": "https://onlineradiofm.in/stations/vividh-bharati", "i": "https://onlineradiofm.in/assets/image/radio/100/vividh_bharati.webp"},
              {"t": "Custom Load Icon", "u": "https://onlineradiofm.in/stations/custom", "i": "https://onlineradiofm.in/assets/image/my-load.gif"},
              {"t": "Data URI Art", "u": "https://onlineradiofm.in/stations/data-art", "i": "DATA:IMAGE/PNG;base64,iVBORw0KGgo="},
              {"t": "Placeholder Art", "u": "https://onlineradiofm.in/stations/ph", "i": "https://cdn.example.com/station-PLACEHOLDER.jpg"},
              {"t": "   ", "u": "https://onlineradiofm.in/stations/blank-title", "i": "https://onlineradiofm.in/a.webp"}
            ]
        """.trimIndent()

        val stations = WebCatalog.parseListing(json, "onlineradiofm")
        assertEquals(5, stations.size)

        // First hit had title + load.gif; second had blank title + real art -> merged cleanly
        assertEquals("Radio Mirchi 98.3 FM", stations[0].title)
        assertEquals("https://onlineradiofm.in/assets/image/radio/100/radio-mirchi.webp", stations[0].artworkUrl)
        assertEquals("onlineradiofm", stations[0].sourceId)

        // First non-blank title wins; real artwork from second hit fills empty placeholder
        assertEquals("Vividh Bharati", stations[1].title)
        assertEquals("https://onlineradiofm.in/assets/image/radio/100/vividh_bharati.webp", stations[1].artworkUrl)

        // Non-placeholder filenames containing "load.gif" as substring (my-load.gif) are preserved
        assertEquals("https://onlineradiofm.in/assets/image/my-load.gif", stations[2].artworkUrl)

        // Case-insensitive data:image/ and placeholder filtering
        assertEquals("", stations[3].artworkUrl)
        assertEquals("", stations[4].artworkUrl)

        assertTrue(WebCatalog.parseListing("{}", "radioindia").isEmpty())
    }

    @Test
    fun hasStationMarker_handlesTrailingSlashesQueriesAndMalformedUrls() {
        // Listing pages with trailing slash or query params must stay false
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations?page=2"))
        assertFalse(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala/"))
        assertFalse(WebCatalog.hasStationMarker("https://radiosindia.com/malayalamradio.html"))

        // Station pages with trailing slash, query, or fragment must be true
        assertTrue(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/mirchi/"))
        assertTrue(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/mirchi?play=1#top"))
        assertTrue(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala/club-fm/"))
        assertTrue(WebCatalog.hasStationMarker("https://radiosindia.com/mirchi-98301"))

        // Malformed / empty URLs never throw
        assertFalse(WebCatalog.hasStationMarker(""))
        assertFalse(WebCatalog.hasStationMarker("not a valid uri"))
    }

    @Test
    fun sourceRegistry_regionUrlForAndAddHttpsSourceBoundaries() {
        val onlineRadioFm = SourceRegistry.DEFAULT_SOURCES.first { it.id == "onlineradiofm" }
        assertEquals("https://onlineradiofm.in/stations", SourceRegistry.regionUrlFor(onlineRadioFm, ""))
        assertEquals("https://onlineradiofm.in/stations", SourceRegistry.regionUrlFor(onlineRadioFm, "   "))
        assertEquals("https://onlineradiofm.in/kerala", SourceRegistry.regionUrlFor(onlineRadioFm, "radio/kerala"))
        assertEquals("https://onlineradiofm.in/delhi", SourceRegistry.regionUrlFor(onlineRadioFm, "/radio/delhi"))
        assertEquals("https://onlineradiofm.in/odisha-orissa", SourceRegistry.regionUrlFor(onlineRadioFm, "/radio/odisha"))

        // Uppercase scheme/host and trailing path preservation
        val base = SourceRegistry.DEFAULT_SOURCES
        val upper = SourceRegistry.addHttpsSource(base, "Radio Net", "HTTPS://DIR.EXAMPLE.ORG/stations/")
        assertNotNull(upper)
        assertEquals("https://dir.example.org/stations/", upper!!.last().home)
        assertEquals(listOf("dir.example.org"), upper.last().hosts)

        // Duplicate host checks against all built-in host aliases (case-insensitive)
        assertNull(SourceRegistry.addHttpsSource(base, "Dup 1", "https://RADIOINDIA.IN/"))
        assertNull(SourceRegistry.addHttpsSource(base, "Dup 2", "https://WWW.RADIOSINDIA.COM/"))
        assertNull(SourceRegistry.addHttpsSource(base, "Dup 3", "https://www.onlineradiofm.in/kerala"))

        // Custom source ID collision ("a-b.example.com" vs "a.b.example.com" -> both custom_a_b_example_com)
        val firstCustom = SourceRegistry.addHttpsSource(base, "A-B", "https://a-b.example.com")!!
        assertNull(SourceRegistry.addHttpsSource(firstCustom, "A.B", "https://a.b.example.com"))

        // Rejects empty host and credentials
        assertNull(SourceRegistry.addHttpsSource(base, "No host", "https:///stations"))
        assertNull(SourceRegistry.addHttpsSource(base, "UserInfo", "https://token@example.com/radio"))
    }

    @Test
    fun nowPlayingUiState_coversAllActiveAndTransitionStates() {
        // Buffering native stream before playback starts
        val buffering = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM 94.3",
            isBuffering = true
        )
        assertTrue(buffering.isVisible)
        assertEquals("Club FM 94.3", buffering.displayTitle)

        // Native stream with empty liveTrackTitle remains visible
        val playingNoTrack = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM 94.3",
            liveTrackTitle = "",
            isPlaying = true
        )
        assertTrue(playingNoTrack.isVisible)
        assertEquals("Club FM 94.3", playingNoTrack.displayTitle)

        // Distinct liveTrackTitle does not replace authoritative displayTitle
        val playingWithTrack = playingNoTrack.copy(liveTrackTitle = "Now Song")
        assertTrue(playingWithTrack.isVisible)
        assertEquals("Club FM 94.3", playingWithTrack.displayTitle)

        // Resolving a new station overrides displayTitle while resolvingTitle is non-blank
        val resolvingOverPlaying = playingNoTrack.copy(
            isResolving = true,
            resolvingTitle = "Radio Mango"
        )
        assertTrue(resolvingOverPlaying.isVisible)
        assertEquals("Radio Mango", resolvingOverPlaying.displayTitle)

        // Resolving with blank resolvingTitle falls back to stationTitle
        val resolvingBlank = playingNoTrack.copy(isResolving = true, resolvingTitle = "  ")
        assertTrue(resolvingBlank.isVisible)
        assertEquals("Club FM 94.3", resolvingBlank.displayTitle)

        // OnlineRadioFM playing / muted / failed states remain visible
        val onlineMuted = NowPlayingUiState(
            mode = PlaybackMode.ONLINE_RADIO_FM,
            stationTitle = "Radio Mirchi 98.3 FM",
            isPlaying = true,
            onlineRadioMuted = true
        )
        assertTrue(onlineMuted.isVisible)
        assertEquals("Radio Mirchi 98.3 FM", onlineMuted.displayTitle)
    }
}




app/src/test/java/in/radioindia/smartplayer/EngineUnitTest.kt
package `in`.radioindia.smartplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class EngineUnitTest {

    private val allRegionPaths = listOf(
        "/",
        "/radio/kerala",
        "/radio/tamil-nadu",
        "/radio/karnataka",
        "/radio/andhra-pradesh",
        "/radio/telangana",
        "/radio/maharashtra",
        "/radio/goa",
        "/radio/gujarat",
        "/radio/punjab",
        "/radio/national-capital-territory-of-delhi",
        "/radio/rajasthan",
        "/radio/uttar-pradesh",
        "/radio/west-bengal",
        "/radio/assam",
        "/radio/odisha",
        "/radio/bihar",
        "/radio/haryana",
        "/radio/himachal-pradesh",
        "/radio/jharkhand",
        "/radio/madhya-pradesh",
        "/radio/uttarakhand"
    )

    @Test
    fun regionUrlFor_onlineRadioFm_all22Regions() {
        assertEquals(22, allRegionPaths.size)
        val source = SourceRegistry.DEFAULT_SOURCES.first { it.id == "onlineradiofm" }

        val expected = mapOf(
            "/" to "https://onlineradiofm.in/stations",
            "/radio/kerala" to "https://onlineradiofm.in/kerala",
            "/radio/tamil-nadu" to "https://onlineradiofm.in/tamil-nadu",
            "/radio/karnataka" to "https://onlineradiofm.in/karnataka",
            "/radio/andhra-pradesh" to "https://onlineradiofm.in/andhra-pradesh",
            "/radio/telangana" to "https://onlineradiofm.in/telangana",
            "/radio/maharashtra" to "https://onlineradiofm.in/maharashtra",
            "/radio/goa" to "https://onlineradiofm.in/goa",
            "/radio/gujarat" to "https://onlineradiofm.in/gujarat",
            "/radio/punjab" to "https://onlineradiofm.in/punjab",
            "/radio/national-capital-territory-of-delhi" to "https://onlineradiofm.in/delhi",
            "/radio/rajasthan" to "https://onlineradiofm.in/rajasthan",
            "/radio/uttar-pradesh" to "https://onlineradiofm.in/uttar-pradesh",
            "/radio/west-bengal" to "https://onlineradiofm.in/west-bengal",
            "/radio/assam" to "https://onlineradiofm.in/assam",
            "/radio/odisha" to "https://onlineradiofm.in/odisha-orissa",
            "/radio/bihar" to "https://onlineradiofm.in/bihar",
            "/radio/haryana" to "https://onlineradiofm.in/haryana",
            "/radio/himachal-pradesh" to "https://onlineradiofm.in/himachal-pradesh",
            "/radio/jharkhand" to "https://onlineradiofm.in/jharkhand",
            "/radio/madhya-pradesh" to "https://onlineradiofm.in/madhya-pradesh",
            "/radio/uttarakhand" to "https://onlineradiofm.in/uttarakhand"
        )

        allRegionPaths.forEach { path ->
            assertEquals("Mismatch for $path", expected[path], SourceRegistry.regionUrlFor(source, path))
        }
    }

    @Test
    fun regionUrlFor_radiosIndia_and_radioIndia_all22Regions() {
        val radioIndia = SourceRegistry.DEFAULT_SOURCES.first { it.id == "radioindia" }
        val radiosIndia = SourceRegistry.DEFAULT_SOURCES.first { it.id == "radiosindia" }

        allRegionPaths.forEach { path ->
            assertEquals("https://www.radioindia.in$path", SourceRegistry.regionUrlFor(radioIndia, path))
            val resolvedRadiosIndia = SourceRegistry.regionUrlFor(radiosIndia, path)
            assertTrue("Expected https URL for $path, got $resolvedRadiosIndia", resolvedRadiosIndia.startsWith("https://radiosindia.com"))
        }

        assertEquals("https://radiosindia.com/", SourceRegistry.regionUrlFor(radiosIndia, "/"))
        assertEquals("https://radiosindia.com/malayalamradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/kerala"))
        assertEquals("https://radiosindia.com/tamilradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/tamil-nadu"))
        assertEquals("https://radiosindia.com/kannadaradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/karnataka"))
        assertEquals("https://radiosindia.com/teluguradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/andhra-pradesh"))
        assertEquals("https://radiosindia.com/teluguradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/telangana"))
        assertEquals("https://radiosindia.com/punjabiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/punjab"))
        assertEquals("https://radiosindia.com/gujaratiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/gujarat"))
        assertEquals("https://radiosindia.com/marathiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/maharashtra"))
        assertEquals("https://radiosindia.com/banglaradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/west-bengal"))
        assertEquals("https://radiosindia.com/hindiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/national-capital-territory-of-delhi"))
        assertEquals("https://radiosindia.com/hindiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/rajasthan"))
        assertEquals("https://radiosindia.com/hindiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/uttar-pradesh"))
        assertEquals("https://radiosindia.com", SourceRegistry.regionUrlFor(radiosIndia, "/radio/odisha"))
    }

    @Test
    fun regionUrlFor_customSource_and_displayLabel() {
        val custom = WebSource("custom_example_org", "Example Radio", "https://example.org/dir", listOf("example.org"), custom = true)
        assertEquals("https://example.org/dir", SourceRegistry.regionUrlFor(custom, "/radio/kerala"))
        assertEquals("OnlineRadioFM.in", SourceRegistry.displayLabel("onlineradiofm"))
        assertEquals("RadioIndia.in", SourceRegistry.displayLabel("radioindia"))
        assertEquals("RadiosIndia.com", SourceRegistry.displayLabel("radiosindia"))
        assertEquals("Example Radio", SourceRegistry.displayLabel("custom_example_org", listOf(custom)))
    }

    @Test
    fun addHttpsSource_validatesAndNormalizes() {
        val base = SourceRegistry.DEFAULT_SOURCES
        val added = SourceRegistry.addHttpsSource(base, "  My Directory ", "  https://StreamDir.Example.com/radio/  ")
        assertNotNull(added)
        val created = added!!.last()
        assertEquals("custom_streamdir_example_com", created.id)
        assertEquals("My Directory", created.label)
        assertEquals("https://streamdir.example.com/radio/", created.home)
        assertEquals(listOf("streamdir.example.com"), created.hosts)
        assertTrue(created.custom)

        val blankLabel = SourceRegistry.addHttpsSource(base, "   ", "https://stations.example.net/")
        assertNotNull(blankLabel)
        assertEquals("stations.example.net", blankLabel!!.last().label)
        assertEquals("https://stations.example.net", blankLabel.last().home)

        // Rejects http, duplicates, credentials, invalid syntax
        assertNull(SourceRegistry.addHttpsSource(base, "Insecure", "http://example.com"))
        assertNull(SourceRegistry.addHttpsSource(base, "Dup", "https://ONLINERADIOFM.IN/stations"))
        assertNull(SourceRegistry.addHttpsSource(base, "Auth", "https://user:pass@example.com"))
        assertNull(SourceRegistry.addHttpsSource(base, "Bad", "not a url"))
        assertNull(SourceRegistry.addHttpsSource(base, "Empty", "   "))
    }

    @Test
    fun hasStationMarker_distinguishesListingsFromStations() {
        // Listing URLs
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/kerala"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/delhi"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/odisha-orissa"))
        assertFalse(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala"))
        assertFalse(WebCatalog.hasStationMarker("https://radiosindia.com/malayalamradio.html"))

        // Station URLs
        assertTrue(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/mirchi"))
        assertTrue(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala/club-fm"))
        assertTrue(WebCatalog.hasStationMarker("https://radiosindia.com/mirchi-12345"))
    }

    @Test
    fun decryptStream_decryptsAes256CfbWithCyclicalTimestampKey() {
        val timestamp = "1733400000"
        val streamUrl = "https://stream.radioindia.example/live-aac-128.mp3"
        val ivHex = "00112233445566778899aabbccddeeff"

        val keyBytes = ByteArray(32)
        for (i in 0 until 32) {
            keyBytes[i] = timestamp[i % timestamp.length].code.toByte()
        }
        val iv = ByteArray(16) { i -> ivHex.substring(2 * i, 2 * i + 2).toInt(16).toByte() }
        val cipher = Cipher.getInstance("AES/CFB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
        val encrypted = cipher.doFinal(streamUrl.toByteArray(Charsets.UTF_8))

        val standardB64 = Base64.getEncoder().encodeToString(encrypted)
        assertEquals(streamUrl, WebCatalog.decryptStream(standardB64, ivHex, timestamp))

        val urlSafeB64 = standardB64.replace("+", "-").replace("/", "_")
        assertEquals(streamUrl, WebCatalog.decryptStream(urlSafeB64, ivHex, timestamp))

        // Non-http plaintext must return null
        val nonHttpEncrypted = cipher.doFinal("ftp://not-http.example/stream".toByteArray(Charsets.UTF_8))
        assertNull(WebCatalog.decryptStream(Base64.getEncoder().encodeToString(nonHttpEncrypted), ivHex, timestamp))

        // Blank or invalid inputs return null
        assertNull(WebCatalog.decryptStream("", ivHex, timestamp))
        assertNull(WebCatalog.decryptStream(standardB64, "", timestamp))
        assertNull(WebCatalog.decryptStream(standardB64, ivHex, ""))
        assertNull(WebCatalog.decryptStream("!!!not-base64!!!", ivHex, timestamp))
    }

    @Test
    fun parseListing_mergesSiblingHitsAndFiltersPlaceholders() {
        val json = """
            [
              {"t": "", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/radio/100/mirchi.webp"},
              {"t": "Radio Mirchi 98.3 FM", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/load.gif"},
              {"t": "Club FM 94.3", "u": "https://onlineradiofm.in/stations/club-fm", "i": "data:image/gif;base64,R0lGODlhAQAB"},
              {"t": "Big FM", "u": "https://onlineradiofm.in/stations/big-fm", "i": "https://onlineradiofm.in/assets/placeholder.png"},
              {"t": "", "u": "https://onlineradiofm.in/stations/empty-title", "i": ""},
              {"t": "Missing URL", "u": "", "i": ""}
            ]
        """.trimIndent()

        val stations = WebCatalog.parseListing(json, "onlineradiofm")
        assertEquals(3, stations.size)

        val mirchi = stations[0]
        assertEquals("Radio Mirchi 98.3 FM", mirchi.title)
        assertEquals("https://onlineradiofm.in/stations/mirchi", mirchi.pageUrl)
        assertEquals("https://onlineradiofm.in/assets/image/radio/100/mirchi.webp", mirchi.artworkUrl)
        assertEquals("onlineradiofm", mirchi.sourceId)

        val clubFm = stations[1]
        assertEquals("Club FM 94.3", clubFm.title)
        assertEquals("", clubFm.artworkUrl)

        val bigFm = stations[2]
        assertEquals("Big FM", bigFm.title)
        assertEquals("", bigFm.artworkUrl)

        assertTrue(WebCatalog.parseListing("", "onlineradiofm").isEmpty())
        assertTrue(WebCatalog.parseListing("not-json", "onlineradiofm").isEmpty())
    }

    @Test
    fun nowPlayingUiState_visibilityAndDisplayTitle() {
        val idle = NowPlayingUiState()
        assertFalse(idle.isVisible)
        assertEquals("", idle.displayTitle)

        val resolving = NowPlayingUiState(
            isResolving = true,
            resolvingTitle = "Radio Mango"
        )
        assertTrue(resolving.isVisible)
        assertEquals("Radio Mango", resolving.displayTitle)

        val paused = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM",
            isPlaying = false,
            isBuffering = false
        )
        assertTrue(paused.isVisible)
        assertEquals("Club FM", paused.displayTitle)

        val failed = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM",
            streamFailed = true
        )
        assertTrue(failed.isVisible)
        assertEquals("Club FM", failed.displayTitle)

        val onlineRadioPendingTitle = NowPlayingUiState(
            mode = PlaybackMode.ONLINE_RADIO_FM,
            stationTitle = ""
        )
        assertTrue(onlineRadioPendingTitle.isVisible)
        assertEquals("", onlineRadioPendingTitle.displayTitle)

        val strayTrackWithoutStation = NowPlayingUiState(
            mode = PlaybackMode.NONE,
            stationTitle = "",
            liveTrackTitle = "Song A"
        )
        assertFalse(strayTrackWithoutStation.isVisible)
    }
}




docs/ARCHITECTURE.md
# Architecture

## Application structure

Radio India Smart Player is a native Kotlin Android application using Jetpack Compose and Material 3.

| Area | Responsibility |
|---|---|
| MainActivity.kt | Compose host, navigation, station selection, player-controller connection and app state |
| RadioPlaybackService.kt | Media3 ExoPlayer and MediaSessionService for direct authorized internet-radio streams |
| WebCatalog.kt | Hidden WebView catalogue reader for supported sources that the app currently integrates with programmatically |
| OnlineRadioPlayerScreen.kt | Invisible, attached WebView host for OnlineRadioFM's own station page/player |
| StationCatalog.kt and data/ | Room station persistence, favourites and listening history |
| Equalizer.kt | Audio effects attached to the Media3 audio session |
| FmRadioCapability.kt | FM feature/installed-system-app capability hints; not a tuner driver |

## Playback paths

### Native Media3 path

User-provided or supported-directory stream URLs are validated and passed to the app's Media3 service. The service owns the ExoPlayer and MediaSession. This path supports background playback, notification/lock-screen controls, audio focus, retry, equalizer and stream metadata when available.

### OnlineRadioFM.in path

OnlineRadioFM station pages are loaded in an invisible, attached in-app WebView while the native Compose screens remain visible. The website's own player is used. Top-level navigation to hosts outside OnlineRadioFM is blocked, so links do not launch an external browser. The app does not programmatically extract stream URLs or rehost audio from this source.

This separation is intentional: OnlineRadioFM's [Terms of Service](https://onlineradiofm.in/terms-of-service) describe its directory role and prohibit data-mining/scraping or similar extraction methods. The website player is therefore not represented as a native Media3 stream. The app shows the selected OnlineRadioFM station in the mini-player/Now Playing UI. Its transport button mutes/unmutes accessible HTML audio/video elements instead of pausing the website player. The app listens for HTML audio/video play, pause, buffering and error events exposed by the top-level page and reflects those states in its mini-player and expanded Now Playing UI. This is best-effort only: cross-origin embedded player frames are isolated by browser security and may not expose their media state or accept host-app commands. Website audio may continue while the app is backgrounded, subject to Android/WebView lifecycle and process limits, but it is not hosted by the native Media3 foreground service and is not guaranteed to survive process termination. The website's own controls remain authoritative.

### FM hardware path

The FM screen currently reports Android feature/system-app hints. Android does not expose a universal public FM tuner control API. A production hardware tuner implementation requires an adapter for the actual device firmware (vendor service or JNI library), appropriate permissions/signing where required, and audio routing support. Detection alone is not proof that tuning works.

## State and persistence

- Room stores user-added/native stream catalogue entries, metadata, favourites and last-played timestamps.
- SharedPreferences stores player/equalizer settings, source preferences and the continue-listening station.
- Catalogue import/export is user-initiated through Android's Storage Access Framework.
- Website playback remains owned by the website page; it is not written as a verified native stream URL. Page-level HTML media events can update the in-app status UI, but do not create a Media3 session.

## Source boundaries

- Directory pages are not audio broadcasters. Stream availability, geo-restrictions and uptime are controlled by the broadcaster/stream host.
- Do not add scraping, token extraction, DRM bypass or stream proxying to OnlineRadioFM. Prefer its own in-app website player or a stream URL independently supplied/authorized by the broadcaster.
- Do not claim FM support based only on SoC family or a feature flag. Verify the actual device's vendor implementation.




docs/DEVELOPMENT.md
# Development, build and release

## Toolchain

The repository is a native Android Gradle project.

- Android Gradle Plugin: 8.9.2
- Kotlin: 2.2.0
- KSP: 2.2.0-2.0.2
- Compile SDK: 36
- Minimum SDK: 23
- Target SDK: 35
- Java: 17
- CI Gradle: 8.11.1

## Build

From the repository root, with Android SDK 36 installed:

~~~bash
gradle --no-daemon :app:assembleDebug
~~~

Output:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

The APK is a debug build distributed through GitHub pre-releases; it is not a Play Store production-signed release.

## GitHub Actions

### Android APK pre-release

Workflow: [android-prerelease.yml](../.github/workflows/android-prerelease.yml)

- Runs on pushes to main and manual dispatch.
- Uses JDK 17 and Gradle 8.11.1.
- Builds :app:assembleDebug.
- Publishes the APK as a GitHub pre-release.

### Emulator smoke workflow

The emulator workflow was removed at the user's request. Do not reintroduce an emulator job or emulator runner unless explicitly requested. Build/release CI remains active.

## Verification expectations

A successful Gradle build verifies compilation and packaging only. It does not verify live station availability, device audio routing, FM tuner support, OnlineRadioFM page playback or lock-screen behavior on physical hardware.

For physical-device checks, verify:
1. App cold start and navigation.
2. Native stream playback, background playback, notification controls and reconnect.
3. OnlineRadioFM station opens inside the app and its own player can be operated.
4. Stop action stops the relevant player path.
5. FM capability status is consistent with the actual handset and firmware.

## Repository documentation

- [Architecture](ARCHITECTURE.md)
- [Known limitations and roadmap](KNOWN_LIMITATIONS.md)




docs/KNOWN_LIMITATIONS.md
# Known limitations and roadmap

## OnlineRadioFM.in

**Current behavior:** selecting an OnlineRadioFM station loads its original station page in an invisible, attached in-app WebView. The app's native screens remain visible; top-level navigation to external hosts is blocked rather than handed to a browser.

**Why it is not a native Media3 stream:** the directory's [Terms of Service](https://onlineradiofm.in/terms-of-service) prohibit data mining/scraping and similar extraction methods. The app therefore does not harvest direct stream URLs from OnlineRadioFM pages. The website controls playback. The hidden WebView allows page audio to run without displaying a separate web-player screen, subject to Android/WebView lifecycle limits.

**Consequences:**
- The Now Playing transport button mutes/unmutes accessible page audio instead of pausing the website player. Cross-origin embedded players may not be script-accessible, so the mute action may not affect every player; the site's own controls remain authoritative.
- The app shows the selected station in the mini-player and expanded Now Playing view, with a distinct muted status when muted. It synchronizes play/pause/buffering/error states when the top-level page exposes HTML media events; cross-origin embedded players may not expose those events, so state can remain unknown or stale.
- Media3 notification/lock-screen controls, stream quality, equalizer and native foreground-service persistence are not available for this WebView audio. Android may suspend or terminate WebView playback when the app/process is backgrounded; continuous playback is not guaranteed.
- A broadcaster-authorized direct stream URL can still be added separately through the native Add Stream workflow.

## FM hardware radio

Current implementation is a capability-detection/UI foundation and system FM app handoff. It is not an integrated FM tuner.

Required work for a true native tuner:
1. Identify supported device families and firmware interfaces.
2. Implement a vendor adapter (for example, the matching Qualcomm/MediaTek JNI or system service) behind a stable app-level tuner interface.
3. Add tuner lifecycle, frequency validation, seek/scan and station presets.
4. Add RDS decoding only when exposed by the vendor stack.
5. Integrate antenna/headset requirements and audio routing.
6. Add recording only where the tuner/audio stack exposes a supported capture path.
7. Validate on physical devices and ROMs; an emulator cannot validate RF reception.

A chipset family or Android feature flag alone does not prove that the device exposes a working FM receiver. Privileged system-app APIs, platform signing and vendor libraries may be required.

## General validation

- Live radio streams may be offline, geo-restricted, changed or removed by their broadcasters.
- Website DOM changes can break catalogue extraction for sources that permit the app's current integration.
- A green APK build is not a substitute for physical-device audio testing.
- The emulator smoke workflow is intentionally disabled/removed at the user's request.

## Next engineering priorities

1. Add automated unit tests for stream URL validation, station import/export and source routing.
2. Add UI tests that do not depend on booting a full emulator if the CI environment supports them.
3. Add physical-device diagnostics for Media3 and WebView playback without collecting personal data.
4. Implement FM vendor adapters only for confirmed device/firmware targets.
5. Keep WebView player state reporting best-effort and limited to page-exposed media events; do not attempt to bypass cross-origin isolation.



