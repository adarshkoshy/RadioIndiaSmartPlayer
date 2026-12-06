package `in`.radioindia.smartplayer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.ui.StudioIcons
import `in`.radioindia.smartplayer.ui.StudioRadii
import `in`.radioindia.smartplayer.ui.StudioSpacing
import `in`.radioindia.smartplayer.ui.StudioStationArtwork
import `in`.radioindia.smartplayer.ui.pressScale
import `in`.radioindia.smartplayer.ui.studioAnimateContentSize
import `in`.radioindia.smartplayer.ui.withTabularNumerals

/** Sort orders offered by the Discover catalogue. */
val discoverSortOrders = listOf(
    "Title A–Z" to "title",
    "Title Z–A" to "title_desc",
    "Recently played" to "recent"
)

/**
 * Searchable native station catalogue with region, language, and genre filters,
 * sort controls, multi-select batch deletion, and JSON import/export actions.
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

    val clearAllFilters: () -> Unit = {
        onQuery("")
        onRegionFilter("")
        onLanguageFilter("")
        onGenreFilter("")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            start = StudioSpacing.screenHorizontal,
            end = StudioSpacing.screenHorizontal,
            top = 12.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "discover_header", contentType = "screen_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Discover stations",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Search and manage your local station catalogue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                    )
                }
                if (!selectionMode) {
                    CatalogueActionsMenu(onImport = onImport, onExport = onExport)
                }
            }
        }

        item(key = "discover_search", contentType = "search_bar") {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search stations") },
                placeholder = { Text("e.g. AIR Rainbow") },
                leadingIcon = { Icon(StudioIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQuery("") },
                            modifier = Modifier.size(StudioSpacing.minTouchTarget)
                        ) {
                            Icon(StudioIcons.Close, contentDescription = "Clear search")
                        }
                    }
                },
                shape = StudioRadii.cardShape,
                singleLine = true
            )
        }

        item(key = "discover_filters", contentType = "filter_controls") {
            Column(
                modifier = Modifier.studioAnimateContentSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChipRow(
                    label = "Region",
                    options = stationRegions,
                    selected = regionFilter,
                    onSelect = onRegionFilter
                )
                FilterChipRow(
                    label = "Language",
                    options = stationLanguages,
                    selected = languageFilter,
                    onSelect = onLanguageFilter
                )
                FilterChipRow(
                    label = "Genre",
                    options = stationGenres,
                    selected = genreFilter,
                    onSelect = onGenreFilter
                )
                if (filtersActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = clearAllFilters,
                            modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                        ) {
                            Icon(
                                imageVector = StudioIcons.FilterAltOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Clear filters")
                        }
                    }
                }
            }
        }

        if (selectionMode) {
            item(key = "selection_toolbar", contentType = "selection_toolbar") {
                SelectionToolbar(
                    selectedCount = selectedUrls.size,
                    onSelectAll = onSelectAll,
                    onClearSelection = onClearSelection,
                    onDeleteSelected = onDeleteSelected,
                    onExitSelection = onExitSelection
                )
            }
        }

        if (stations.isEmpty()) {
            item(key = "discover_empty", contentType = "empty_state") {
                Surface(
                    shape = StudioRadii.cardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Surface(
                            shape = StudioRadii.thumbnailShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = StudioIcons.Explore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = if (filtersActive) {
                                "No stations match your filters"
                            } else {
                                "Your native catalogue is empty"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (filtersActive) {
                                "Try another search term or reset your active filters."
                            } else {
                                "Add a broadcaster stream from Listen or import a saved JSON catalogue."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                        )
                        if (filtersActive) {
                            FilledTonalButton(
                                onClick = clearAllFilters,
                                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                            ) {
                                Text("Clear filters")
                            }
                        } else {
                            Button(
                                onClick = onImport,
                                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                            ) {
                                Icon(
                                    imageVector = StudioIcons.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Import catalogue")
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "discover_count_sort", contentType = "sort_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = StudioRadii.pillShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${stations.size} station${if (stations.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (!selectionMode) {
                        Box(modifier = Modifier.weight(1f)) {
                            SortChipRow(sortOrder = sortOrder, onSortOrder = onSortOrder)
                        }
                    }
                }
            }

            items(
                items = stations,
                key = { it.url },
                contentType = { "discover_station" }
            ) { station ->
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

@Composable
private fun CatalogueActionsMenu(
    onImport: () -> Unit,
    onExport: () -> Unit
) {
    Box {
        var menuOpen by remember { mutableStateOf(false) }
        IconButton(
            onClick = { menuOpen = true },
            modifier = Modifier.size(StudioSpacing.minTouchTarget)
        ) {
            Icon(StudioIcons.MoreVert, contentDescription = "Catalogue actions")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Import stations") },
                leadingIcon = { Icon(StudioIcons.Download, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onImport()
                }
            )
            DropdownMenuItem(
                text = { Text("Export stations") },
                leadingIcon = { Icon(StudioIcons.Upload, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onExport()
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectionToolbar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExitSelection: () -> Unit
) {
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .studioAnimateContentSize()
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleSmall.withTabularNumerals(),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = 8.dp)
            )
            TextButton(
                onClick = onSelectAll,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            ) {
                Text("Select all")
            }
            TextButton(
                onClick = onClearSelection,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            ) {
                Text("Clear")
            }
            IconButton(
                onClick = onDeleteSelected,
                enabled = selectedCount > 0,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = StudioIcons.Delete,
                    contentDescription = if (selectedCount == 1) {
                        "Delete 1 selected station"
                    } else {
                        "Delete $selectedCount selected stations"
                    },
                    tint = if (selectedCount > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f)
                    }
                )
            }
            IconButton(
                onClick = onExitSelection,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = StudioIcons.Close,
                    contentDescription = "Leave selection mode",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun SortChipRow(
    sortOrder: String,
    onSortOrder: (String) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        discoverSortOrders.forEach { (label, value) ->
            FilterChip(
                selected = sortOrder == value,
                onClick = { onSortOrder(value) },
                label = { Text(label) },
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            )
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
    val interactionSource = remember { MutableInteractionSource() }
    val meta = remember(station.region, station.language, station.genre) {
        listOf(station.region, station.language, station.genre)
            .filter { it.isNotBlank() && !it.startsWith("directory-") }
            .joinToString(" • ")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, enabled = true)
            .clip(StudioRadii.cardShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClickLabel = if (selectionMode) {
                    if (selected) "Deselect ${station.title}" else "Select ${station.title}"
                } else {
                    "Play ${station.title}"
                },
                onClick = { if (selectionMode) onToggleSelected() else onPlay() },
                onLongClickLabel = "Toggle selection for ${station.title}",
                onLongClick = onToggleSelected
            ),
        shape = StudioRadii.cardShape,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioStationArtwork(
                artworkUrl = station.artworkUrl,
                contentDescription = null,
                size = 52.dp,
                shape = StudioRadii.thumbnailShape,
                placeholderIcon = StudioIcons.Radio,
                placeholderContainerColor = MaterialTheme.colorScheme.primaryContainer,
                placeholderIconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                iconSize = 26.dp
            )
            Spacer(Modifier.width(12.dp))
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
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (station.isFavorite) {
                    Text(
                        text = "Pinned favourite",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (selectionMode) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onToggleSelected() },
                    modifier = Modifier
                        .size(StudioSpacing.minTouchTarget)
                        .semantics {
                            contentDescription = if (selected) {
                                "Deselect ${station.title}"
                            } else {
                                "Select ${station.title}"
                            }
                        }
                )
            } else {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = if (station.isFavorite) StudioIcons.Star else StudioIcons.StarBorder,
                        contentDescription = if (station.isFavorite) {
                            "Remove ${station.title} from favourites"
                        } else {
                            "Add ${station.title} to favourites"
                        },
                        tint = if (station.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                StationMenu(onPlay = onPlay, onEdit = onEdit, onDelete = onDelete)
            }
        }
    }
}

@Composable
private fun StationMenu(
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Box {
        var menuOpen by remember { mutableStateOf(false) }
        IconButton(
            onClick = { menuOpen = true },
            modifier = Modifier.size(StudioSpacing.minTouchTarget)
        ) {
            Icon(StudioIcons.MoreVert, contentDescription = "Manage station")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Play station") },
                leadingIcon = { Icon(StudioIcons.PlayArrow, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onPlay()
                }
            )
            DropdownMenuItem(
                text = { Text("Edit details") },
                leadingIcon = { Icon(StudioIcons.Edit, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text("Delete station") },
                leadingIcon = { Icon(StudioIcons.Delete, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onDelete()
                }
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
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .widthIn(min = 68.dp)
                .padding(end = 8.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selected.isEmpty(),
                onClick = { onSelect("") },
                label = { Text("All") },
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            )
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(if (selected == option) "" else option) },
                    label = { Text(option) },
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                )
            }
        }
    }
}
