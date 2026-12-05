package `in`.radioindia.smartplayer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** Sort orders offered by the Discover catalogue. */
val discoverSortOrders = listOf(
    "Title A–Z" to "title",
    "Title Z–A" to "title_desc",
    "Recently played" to "recent"
)

/**
 * v2.4/v2.5 Discover: name search, region / language / genre filter chips,
 * a sort control, and the station management layer — long-press multi-select
 * with bulk delete, per-station edit and favourite toggle, and catalogue
 * import / export actions.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiscoverScreen(
    modifier: Modifier,
    stations: List<NativeStreamStation>,
    query: String,
    onQuery: (String) -> Unit,
    regionFilter: String,
    onRegionFilter: (String) -> Unit,
    languageFilter: String,
    onLanguageFilter: (String) -> Unit,
    genreFilter: String,
    onGenreFilter: (String) -> Unit,
    sortOrder: String,
    onSortOrder: (String) -> Unit,
    selectionMode: Boolean,
    selectedUrls: Set<String>,
    onToggleSelected: (NativeStreamStation) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onExitSelection: () -> Unit,
    onPlay: (NativeStreamStation) -> Unit,
    onToggleFavorite: (NativeStreamStation) -> Unit,
    onEdit: (NativeStreamStation) -> Unit,
    onDelete: (NativeStreamStation) -> Unit,
    onDeleteSelected: () -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit
) {
    val filtersActive = query.isNotBlank() || regionFilter.isNotBlank() ||
        languageFilter.isNotBlank() || genreFilter.isNotBlank()

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Discover stations",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Search your native catalogue by name, or filter by region, language and genre.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!selectionMode) {
                CatalogueActionsMenu(onImport = onImport, onExport = onExport)
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search by station name") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Filled.Close, null)
                }
            },
            shape = RoundedCornerShape(24.dp),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        FilterChipRow(label = "Region", options = stationRegions, selected = regionFilter, onSelect = onRegionFilter)
        Spacer(Modifier.height(6.dp))
        FilterChipRow(label = "Language", options = stationLanguages, selected = languageFilter, onSelect = onLanguageFilter)
        Spacer(Modifier.height(6.dp))
        FilterChipRow(label = "Genre", options = stationGenres, selected = genreFilter, onSelect = onGenreFilter)
        Spacer(Modifier.height(8.dp))

        if (selectionMode) {
            SelectionToolbar(
                selectedCount = selectedUrls.size,
                onSelectAll = onSelectAll,
                onClearSelection = onClearSelection,
                onDeleteSelected = onDeleteSelected,
                onExitSelection = onExitSelection
            )
            Spacer(Modifier.height(6.dp))
        }

        if (stations.isEmpty()) {
            Spacer(Modifier.height(28.dp))
            Icon(
                Icons.Filled.Explore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (filtersActive) "No stations match your search or filters."
                else "Your native catalogue is empty.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (filtersActive) "Try a different station name or clear a filter."
                else "Add an authorized stream from the Listen tab, or import a catalogue, and it will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${stations.size} station${if (stations.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!selectionMode) {
                    SortChipRow(sortOrder = sortOrder, onSortOrder = onSortOrder)
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(stations, key = { it.url }) { station ->
                    DiscoverStationCard(
                        station = station,
                        selectionMode = selectionMode,
                        selected = station.url in selectedUrls,
                        onToggleSelected = { onToggleSelected(station) },
                        onPlay = { onPlay(station) },
                        onToggleFavorite = { onToggleFavorite(station) },
                        onEdit = { onEdit(station) },
                        onDelete = { onDelete(station) }
                    )
                }
            }
        }
    }
}

/** Overflow menu holding the v2.5 catalogue import / export actions. */
@Composable
private fun CatalogueActionsMenu(
    onImport: () -> Unit,
    onExport: () -> Unit
) {
    Box {
        var menuOpen by remember { mutableStateOf(false) }
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Catalogue actions")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Import stations") },
                leadingIcon = { Icon(Icons.Filled.Download, null) },
                onClick = { menuOpen = false; onImport() }
            )
            DropdownMenuItem(
                text = { Text("Export stations") },
                leadingIcon = { Icon(Icons.Filled.Upload, null) },
                onClick = { menuOpen = false; onExport() }
            )
        }
    }
}

/** Toolbar shown while the Discover list is in multi-select mode. */
@Composable
private fun SelectionToolbar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExitSelection: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$selectedCount selected",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSelectAll) { Text("Select all") }
            TextButton(onClick = onClearSelection) { Text("Clear") }
            IconButton(
                onClick = onDeleteSelected,
                enabled = selectedCount > 0
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete $selectedCount selected stations",
                    tint = MaterialTheme.colorScheme.error
                )
            }
            IconButton(onClick = onExitSelection) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Leave selection mode",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

/** Sort chips: Title A–Z, Title Z–A and Recently played. */
@Composable
private fun SortChipRow(
    sortOrder: String,
    onSortOrder: (String) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        discoverSortOrders.forEach { (label, value) ->
            FilterChip(
                selected = sortOrder == value,
                onClick = { onSortOrder(value) },
                label = { Text(label) }
            )
            Spacer(Modifier.width(6.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiscoverStationCard(
    station: NativeStreamStation,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelected: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelected() else onPlay() },
                onLongClick = onToggleSelected
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (station.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = station.artworkUrl,
                    contentDescription = "${station.title} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Radio,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    station.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(station.region, station.language, station.genre)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (station.isFavorite) {
                    Text(
                        "Favourite",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onToggleSelected() })
            } else {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (station.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (station.isFavorite) "Remove ${station.title} from favourites"
                        else "Add ${station.title} to favourites",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                StationMenu(onPlay = onPlay, onEdit = onEdit, onDelete = onDelete)
            }
        }
    }
}

/** Per-station overflow menu: play, edit details, delete. */
@Composable
private fun StationMenu(
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Box {
        var menuOpen by remember { mutableStateOf(false) }
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Manage station")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Play station") },
                leadingIcon = { Icon(Icons.Filled.PlayArrow, null) },
                onClick = { menuOpen = false; onPlay() }
            )
            DropdownMenuItem(
                text = { Text("Edit details") },
                leadingIcon = { Icon(Icons.Filled.Edit, null) },
                onClick = { menuOpen = false; onEdit() }
            )
            DropdownMenuItem(
                text = { Text("Delete station") },
                leadingIcon = { Icon(Icons.Filled.Delete, null) },
                onClick = { menuOpen = false; onDelete() }
            )
        }
    }
}

@Composable
private fun FilterChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selected.isEmpty(),
                onClick = { onSelect("") },
                label = { Text("All") }
            )
            Spacer(Modifier.width(6.dp))
            options.forEach { option ->
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(if (selected == option) "" else option) },
                    label = { Text(option) }
                )
            }
        }
    }
}
