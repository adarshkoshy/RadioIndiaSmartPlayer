package `in`.radioindia.smartplayer

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.radioindia.smartplayer.ui.ExpandedPlayerSheet
import `in`.radioindia.smartplayer.ui.FavoritesScreen
import `in`.radioindia.smartplayer.ui.ListenScreen
import `in`.radioindia.smartplayer.ui.NowPlayingBar
import `in`.radioindia.smartplayer.ui.RadioIndiaStudioTheme
import `in`.radioindia.smartplayer.ui.RegionsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nowPlayingBar_nativePlaybackWithoutIcyMetadata_remainsVisibleWithPauseControl() {
        var primaryClicks = 0
        composeRule.setContent {
            RadioIndiaStudioTheme {
                NowPlayingBar(
                    state = NowPlayingUiState(
                        mode = PlaybackMode.NATIVE_MEDIA3,
                        stationTitle = "Club FM 94.3",
                        liveTrackTitle = "",
                        isPlaying = true
                    ),
                    hasFavorites = true,
                    onOpenPlayer = {},
                    onPreviousFavorite = {},
                    onPrimaryAction = { primaryClicks++ },
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onStopPlayback = {}
                )
            }
        }

        composeRule.onNodeWithText("Club FM 94.3").assertIsDisplayed()
        composeRule.onNodeWithText("Live").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pause").assertIsDisplayed().performClick()
        assertEquals(1, primaryClicks)
    }

    @Test
    fun nowPlayingBar_nativeStreamFailed_showsRetryState() {
        var retryClicks = 0
        composeRule.setContent {
            RadioIndiaStudioTheme {
                NowPlayingBar(
                    state = NowPlayingUiState(
                        mode = PlaybackMode.NATIVE_MEDIA3,
                        stationTitle = "Radio Mango",
                        streamFailed = true
                    ),
                    hasFavorites = false,
                    onOpenPlayer = {},
                    onPreviousFavorite = {},
                    onPrimaryAction = { retryClicks++ },
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onStopPlayback = {}
                )
            }
        }

        composeRule.onNodeWithText("Radio Mango").assertIsDisplayed()
        composeRule.onNodeWithText("Offline — tap Retry").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Retry stream").assertIsDisplayed().performClick()
        assertEquals(1, retryClicks)
    }

    @Test
    fun nowPlayingBar_onlineRadioFm_showsMuteAndUnmuteControls() {
        var mutedState by mutableStateOf(false)
        composeRule.setContent {
            RadioIndiaStudioTheme {
                NowPlayingBar(
                    state = NowPlayingUiState(
                        mode = PlaybackMode.ONLINE_RADIO_FM,
                        stationTitle = "Radio Mirchi 98.3 FM",
                        isPlaying = true,
                        onlineRadioMuted = mutedState
                    ),
                    hasFavorites = false,
                    onOpenPlayer = {},
                    onPreviousFavorite = {},
                    onPrimaryAction = { mutedState = !mutedState },
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onStopPlayback = {}
                )
            }
        }

        composeRule.onNodeWithText("Radio Mirchi 98.3 FM").assertIsDisplayed()
        composeRule.onNodeWithText("OnlineRadioFM • Live").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mute OnlineRadioFM").assertIsDisplayed().performClick()

        composeRule.onNodeWithText("OnlineRadioFM • Muted").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Unmute OnlineRadioFM").assertIsDisplayed()
    }

    @Test
    fun websiteCatalogScreen_rendersOnlineRadioFmStations_andFiltersBySourceAndQuery() {
        val sampleStations = listOf(
            WebStation(
                title = "Radio Mirchi 98.3 FM",
                pageUrl = "https://onlineradiofm.in/stations/mirchi",
                artworkUrl = "",
                sourceId = "onlineradiofm"
            ),
            WebStation(
                title = "Red FM 93.5",
                pageUrl = "https://onlineradiofm.in/stations/red-fm",
                artworkUrl = "",
                sourceId = "onlineradiofm"
            ),
            WebStation(
                title = "AIR Kochi",
                pageUrl = "https://www.radioindia.in/radio/kerala/air-kochi",
                artworkUrl = "",
                sourceId = "radioindia"
            )
        )
        var query by mutableStateOf("")
        var selectedFilter by mutableStateOf("")

        composeRule.setContent {
            RadioIndiaStudioTheme {
                WebsiteCatalogScreen(
                    modifier = Modifier.fillMaxSize(),
                    sourceLabel = "All enabled sources",
                    pageTitle = "All India",
                    stations = sampleStations,
                    loading = false,
                    resolvingStation = null,
                    statusMessage = "3 stations loaded",
                    query = query,
                    onQuery = { query = it },
                    onRefresh = {},
                    onPlay = {},
                    sources = SourceRegistry.DEFAULT_SOURCES,
                    selectedSourceFilter = selectedFilter,
                    onSelectSourceFilter = { selectedFilter = it }
                )
            }
        }

        composeRule.onNodeWithText("Radio Mirchi 98.3 FM").assertIsDisplayed()
        composeRule.onNodeWithText("AIR Kochi").assertIsDisplayed()
        composeRule.onNodeWithText("OnlineRadioFM.in (2)").assertIsDisplayed().performClick()

        assertEquals("onlineradiofm", selectedFilter)
        composeRule.onNodeWithText("Radio Mirchi 98.3 FM").assertIsDisplayed()
        composeRule.onNodeWithText("Red FM 93.5").assertIsDisplayed()
        composeRule.onNodeWithText("AIR Kochi").assertDoesNotExist()

        composeRule.onNodeWithText("Filter stations").performTextInput("Mirchi")
        composeRule.onNodeWithText("Radio Mirchi 98.3 FM").assertIsDisplayed()
        composeRule.onNodeWithText("Red FM 93.5").assertDoesNotExist()
    }

    @Test
    fun listenScreen_rendersStudioHeroAndOnlineRadioFmQuickBrowse() {
        var openedSource: WebSource? = null
        composeRule.setContent {
            RadioIndiaStudioTheme {
                ListenScreen(
                    modifier = Modifier.fillMaxSize(),
                    sources = SourceRegistry.DEFAULT_SOURCES,
                    onOpenSource = { openedSource = it },
                    resumeStation = null,
                    onPlayResume = {},
                    playbackMessage = "",
                    nativeFavorites = emptyList(),
                    onPlayNativeFavorite = {},
                    onOpenRegions = {},
                    onAddStream = { _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Live Indian Radio").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollToNodeAction())[0]
            .performScrollToNode(hasText("Browse directories"))
        composeRule.onNode(hasScrollToNodeAction() and hasAnyAncestor(hasScrollToNodeAction()))
            .performScrollToNode(hasText("OnlineRadioFM.in"))
        composeRule.onNodeWithText("OnlineRadioFM.in").assertIsDisplayed().performClick()
        assertTrue(openedSource?.id == "onlineradiofm")
    }

    @Test
    fun expandedPlayerSheet_showsHeaderAndTitleWithoutOverlap() {
        composeRule.setContent {
            RadioIndiaStudioTheme {
                ExpandedPlayerSheet(
                    state = NowPlayingUiState(
                        mode = PlaybackMode.NATIVE_MEDIA3,
                        stationTitle = "Club FM 94.3",
                        liveTrackTitle = "",
                        isPlaying = true
                    ),
                    hasFavorites = true,
                    onDismiss = {},
                    onPreviousFavorite = {},
                    onPrimaryAction = {},
                    onNextFavorite = {},
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onStopPlayback = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Now playing").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Collapse player").assertIsDisplayed()
        composeRule.onNodeWithText("Club FM 94.3").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pause").assertIsDisplayed()

        val headerBounds = composeRule.onNodeWithText("Now playing").getUnclippedBoundsInRoot()
        val titleBounds = composeRule.onNodeWithText("Club FM 94.3").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected 'Now playing' bottom (${headerBounds.bottom}) <= station title top (${titleBounds.top})",
            headerBounds.bottom <= titleBounds.top
        )
    }

    @Test
    fun regionsScreen_composesCleanly() {
        composeRule.setContent {
            RadioIndiaStudioTheme {
                RegionsScreen(
                    modifier = Modifier.fillMaxSize(),
                    search = "",
                    onSearch = {},
                    onOpen = {}
                )
            }
        }
        composeRule.onNodeWithText("Explore by region").assertIsDisplayed()
        composeRule.onNodeWithText("Kerala").assertIsDisplayed()
    }

    @Test
    fun favoritesScreen_composesCleanly() {
        composeRule.setContent {
            RadioIndiaStudioTheme {
                FavoritesScreen(
                    modifier = Modifier.fillMaxSize(),
                    favorites = listOf(SavedStation("OnlineRadioFM Stations", "https://onlineradiofm.in/stations")),
                    nativeFavorites = listOf(
                        NativeStreamStation("Club FM", "https://stream.example.com/club.aac", region = "Kerala", isFavorite = true)
                    ),
                    recentStreams = emptyList(),
                    onOpen = {},
                    onRemove = {},
                    onPlayNative = {},
                    onRemoveNative = {},
                    onEditNative = {}
                )
            }
        }
        composeRule.onNodeWithText("Your library").assertIsDisplayed()
        composeRule.onNodeWithText("Pinned stations").assertIsDisplayed()
        composeRule.onNodeWithText("Saved directories").assertIsDisplayed()
    }

    @Test
    fun discoverScreen_composesCleanly() {
        composeRule.setContent {
            RadioIndiaStudioTheme {
                DiscoverScreen(
                    modifier = Modifier.fillMaxSize(),
                    stations = listOf(
                        NativeStreamStation("AIR Rainbow", "https://stream.example.com/rainbow.mp3", region = "Delhi", language = "Hindi")
                    ),
                    query = "",
                    onQuery = {},
                    regionFilter = "",
                    onRegionFilter = {},
                    languageFilter = "",
                    onLanguageFilter = {},
                    genreFilter = "",
                    onGenreFilter = {},
                    sortOrder = "title",
                    onSortOrder = {},
                    selectionMode = false,
                    selectedUrls = emptySet(),
                    onToggleSelected = {},
                    onSelectAll = {},
                    onClearSelection = {},
                    onExitSelection = {},
                    onPlay = {},
                    onToggleFavorite = {},
                    onEdit = {},
                    onDelete = {},
                    onDeleteSelected = {},
                    onImport = {},
                    onExport = {}
                )
            }
        }
        composeRule.onNodeWithText("Discover stations").assertIsDisplayed()
        composeRule.onNodeWithText("AIR Rainbow").assertIsDisplayed()
    }

    @Test
    fun fmRadioScreen_composesCleanly() {
        composeRule.setContent {
            RadioIndiaStudioTheme {
                FmRadioScreen(modifier = Modifier.fillMaxSize())
            }
        }
        composeRule.onNodeWithText("FM Radio").assertIsDisplayed()
        composeRule.onNodeWithText("Device hardware capability").assertIsDisplayed()
    }
}




app/src/main/AndroidManifest.xml
 
     
     
     
     
     
     
         
    
     
         
             
                 
                 
            
        
         
             
                 
                 
            
        
    




app/src/main/java/in/radioindia/smartplayer/DiscoverScreen.kt
package `in`.radioindia.smartplayer

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.radioindia.smartplayer.ui.StudioRadii
import `in`.radioindia.smartplayer.ui.StudioSpacing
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
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = StudioSpacing.screenHorizontal,
            vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "discover_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Discover stations",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Search and manage your local station catalogue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!selectionMode) {
                    CatalogueActionsMenu(onImport = onImport, onExport = onExport)
                }
            }
        }

        item(key = "discover_search") {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search by station name") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQuery("") },
                            modifier = Modifier.size(StudioSpacing.minTouchTarget)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                shape = StudioRadii.cardShape,
                singleLine = true
            )
        }

        item(key = "discover_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        TextButton(onClick = clearAllFilters) {
                            Icon(
                                imageVector = Icons.Rounded.FilterAltOff,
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
            item(key = "selection_toolbar") {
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
            item(key = "discover_empty") {
                Surface(
                    shape = StudioRadii.cardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                    imageVector = Icons.Rounded.Explore,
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
                            textAlign = TextAlign.Center
                        )
                        if (filtersActive) {
                            FilledTonalButton(onClick = clearAllFilters) {
                                Text("Clear filters")
                            }
                        } else {
                            Button(onClick = onImport) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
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
            item(key = "discover_count_sort") {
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
            Icon(Icons.Rounded.MoreVert, contentDescription = "Catalogue actions")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Import stations") },
                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onImport()
                }
            )
            DropdownMenuItem(
                text = { Text("Export stations") },
                leadingIcon = { Icon(Icons.Rounded.Upload, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onExport()
                }
            )
        }
    }
}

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
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleSmall.withTabularNumerals(),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSelectAll) { Text("Select all") }
            TextButton(onClick = onClearSelection) { Text("Clear") }
            IconButton(
                onClick = onDeleteSelected,
                enabled = selectedCount > 0,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete $selectedCount selected stations",
                    tint = MaterialTheme.colorScheme.error
                )
            }
            IconButton(
                onClick = onExitSelection,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        discoverSortOrders.forEach { (label, value) ->
            FilterChip(
                selected = sortOrder == value,
                onClick = { onSortOrder(value) },
                label = { Text(label) }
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelected() else onPlay() },
                onLongClick = onToggleSelected
            ),
        shape = StudioRadii.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (station.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = station.artworkUrl,
                    contentDescription = "${station.title} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(StudioRadii.thumbnailShape)
                )
            } else {
                Surface(
                    shape = StudioRadii.thumbnailShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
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
                    .joinToString(" • ")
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
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                )
            } else {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = if (station.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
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
            Icon(Icons.Rounded.MoreVert, contentDescription = "Manage station")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Play station") },
                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onPlay()
                }
            )
            DropdownMenuItem(
                text = { Text("Edit details") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text("Delete station") },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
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
            modifier = Modifier.width(68.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selected.isEmpty(),
                onClick = { onSelect("") },
                label = { Text("All") }
            )
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(if (selected == option) "" else option) },
                    label = { Text(option) }
                )
            }
        }
    }
}




app/src/main/java/in/radioindia/smartplayer/Equalizer.kt
package `in`.radioindia.smartplayer

import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import java.util.Locale

/**
 * v2.8 audio-effect state shared by the Compose UI and the playback service.
 * The Activity and RadioPlaybackService run in the same process, so this
 * singleton is the bridge between them.
 *
 * The equalizer settings (enabled flag, per-band levels and the selected
 * preset) are persisted in SharedPreferences, so whatever the user configures
 * survives service restarts and app restarts; whenever the service attaches a
 * fresh Equalizer instance to a new audio session it re-applies the stored
 * configuration before the effect is enabled.
 */
object EqualizerManager {
    private var equalizer: Equalizer? = null
    private var prefs: SharedPreferences? = null

    /** True once an Equalizer instance is attached to the player session. */
    var attached by mutableStateOf(false)

    /** Number of equalizer bands exposed by the device (commonly 5). */
    var bandCount by mutableStateOf(0)

    /** Adjustable band level range in milli-bels (commonly -1500..1500). */
    var levelRange by mutableStateOf(0..0)

    /** Center frequency of each band in milli-hertz. */
    var bandFrequencies by mutableStateOf<List<Int>>(emptyList())

    /** Device preset names (Normal, Classical, ...). */
    var presetNames by mutableStateOf<List<String>>(emptyList())

    /**
     * Attaches the equalizer to the given audio session. Called from the
     * playback service as soon as the player owns its session id; idempotent
     * for as long as the session lives.
     */
    fun attach(audioSessionId: Int, preferences: SharedPreferences) {
        prefs = preferences
        if (equalizer != null) return
        try {
            val eq = Equalizer(0, audioSessionId)
            val range = eq.bandLevelRange
            val frequencies = (0 until eq.numberOfBands)
                .map { eq.getCenterFreq(it.toShort()) }
            val presets = (0 until eq.numberOfPresets)
                .map { eq.getPresetName(it.toShort()) }
            val storedPreset = preferences.getInt("eq_preset", -1)
            val storedEnabled = preferences.getBoolean("eq_enabled", false)
            // Configure before enabling so playback never passes through an
            // unshaped curve while the stored state says "enabled".
            if (storedPreset in presets.indices) {
                eq.usePreset(storedPreset.toShort())
            } else {
                frequencies.indices.forEach { band ->
                    eq.setBandLevel(
                        band.toShort(),
                        preferences.getInt("eq_band_$band", 0)
                            .coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                    )
                }
            }
            eq.enabled = storedEnabled
            equalizer = eq
            levelRange = range[0]..range[1]
            bandCount = frequencies.size
            bandFrequencies = frequencies
            presetNames = presets
            attached = true
        } catch (_: Exception) {
            // Unsupported session or a device without an equalizer: settings
            // are still persisted and simply stay inactive.
            runCatching { equalizer?.release() }
            equalizer = null
            attached = false
        }
    }

    /** Detaches when the playback service is destroyed. */
    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attached = false
        bandCount = 0
        levelRange = 0..0
        bandFrequencies = emptyList()
        presetNames = emptyList()
    }

    /** Toggles the effect; the choice is remembered for the next session. */
    fun setEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean("eq_enabled", enabled)?.apply()
        runCatching { equalizer?.enabled = enabled }
    }

    /**
     * Applies a device preset and returns the resulting band levels, or an
     * empty list when no equalizer is attached yet.
     */
    fun setPreset(index: Int): List<Int> {
        prefs?.edit()?.putInt("eq_preset", index)?.apply()
        val eq = equalizer ?: return emptyList()
        return try {
            eq.usePreset(index.toShort())
            currentLevels()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Sets one band to a custom level (and leaves preset mode). */
    fun setBandLevel(band: Int, level: Int) {
        prefs?.edit()
            ?.putInt("eq_band_$band", level)
            ?.putInt("eq_preset", -1)
            ?.apply()
        val eq = equalizer ?: return
        runCatching {
            eq.setBandLevel(band.toShort(), level.coerceIn(levelRange).toShort())
        }
    }

    /** Current band levels straight from the effect, for preset previews. */
    fun currentLevels(): List<Int> {
        val eq = equalizer ?: return emptyList()
        return runCatching {
            (0 until bandCount).map { eq.getBandLevel(it.toShort()).toInt() }
        }.getOrDefault(emptyList())
    }
}

/**
 * v2.9 extra sound effects on the same audio session: bass boost, stereo
 * widening (virtualizer) and a loudness boost for quiet streams. Strengths are
 * persisted in SharedPreferences and re-applied whenever the service
 * attaches to a fresh audio session. An effect is only enabled while its
 * strength is above zero, so nothing is silently active at level 0.
 *
 * Each effect is created independently: if the device's audio engine does not
 * support one of them (or the vendor build blocks it), the others keep
 * working and the missing one simply stays inactive.
 */
object AudioEffectsManager {
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null
    private var prefs: SharedPreferences? = null

    /** True once at least one effect is attached to the player session. */
    var attached by mutableStateOf(false)

    /** Bass boost strength 0..1000, persisted as fx_bass. */
    fun setBassStrength(strength: Int) {
        prefs?.edit()?.putInt("fx_bass", strength)?.apply()
        val bounded = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.setStrength(bounded.toShort())
            bassBoost?.enabled = bounded > 0
        }
    }

    /** Stereo widening strength 0..1000, persisted as fx_widen. */
    fun setStereoWidth(strength: Int) {
        prefs?.edit()?.putInt("fx_widen", strength)?.apply()
        val bounded = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.setStrength(bounded.toShort())
            virtualizer?.enabled = bounded > 0
        }
    }

    /**
     * Loudness boost in milli-bels, 0..1000 (0 to +10 dB), persisted as
     * fx_gain_mb. Useful for streams that broadcast at low volume.
     */
    fun setLoudnessBoost(milliBels: Int) {
        prefs?.edit()?.putInt("fx_gain_mb", milliBels)?.apply()
        val bounded = milliBels.coerceIn(0, 1000)
        runCatching {
            loudness?.setTargetGain(bounded)
            loudness?.enabled = bounded > 0
        }
    }

    /**
     * Attaches all three effects to the given audio session. Called from the
     * playback service right after the equalizer attaches; idempotent for as
     * long as the session lives.
     */
    fun attach(audioSessionId: Int, preferences: SharedPreferences) {
        prefs = preferences
        if (attached) return
        bassBoost = try {
            BassBoost(0, audioSessionId)
        } catch (_: Exception) {
            null
        }
        virtualizer = try {
            Virtualizer(0, audioSessionId)
        } catch (_: Exception) {
            null
        }
        loudness = try {
            LoudnessEnhancer(audioSessionId)
        } catch (_: Exception) {
            null
        }
        // Re-apply the stored strengths before anything plays; each setter
        // only enables its effect above zero, so a stored strength of 0
        // keeps the effect off, exactly as the user left it.
        setBassStrength(preferences.getInt("fx_bass", 0))
        setStereoWidth(preferences.getInt("fx_widen", 0))
        setLoudnessBoost(preferences.getInt("fx_gain_mb", 0))
        attached = bassBoost != null || virtualizer != null || loudness != null
    }

    /** Detaches all effects when the playback service is destroyed. */
    fun release() {
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudness?.release() }
        bassBoost = null
        virtualizer = null
        loudness = null
        attached = false
    }
}

/**
 * v2.8 live stream quality readout. The service pushes the player's current
 * audio Format here; the mini-player reads it to display codec, sample rate,
 * bitrate and channel layout alongside the playback health label.
 */
object PlaybackStats {
    /** e.g. "AAC • 44.1 kHz • 128 kbps • stereo", or null while unknown. */
    var streamInfo by mutableStateOf<String?>(null)

    @OptIn(UnstableApi::class)
    fun update(format: Format?) {
        if (format == null) {
            streamInfo = null
            return
        }
        val parts = mutableListOf<String>()
        format.codecs?.let { parts += friendlyCodecName(it) }
        if (format.sampleRate > 0) {
            parts += String.format(Locale.US, "%.1f kHz", format.sampleRate / 1000f)
        }
        if (format.bitrate > 0) {
            parts += "${(format.bitrate + 500) / 1000} kbps"
        }
        when (format.channelCount) {
            1 -> parts += "mono"
            2 -> parts += "stereo"
        }
        streamInfo = parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
    }

    fun clear() {
        streamInfo = null
    }

    /** Maps container codec identifiers onto friendly names. */
    private fun friendlyCodecName(codecs: String): String {
        val lower = codecs.lowercase(Locale.US)
        return when {
            lower.startsWith("mp4a") -> "AAC"
            lower.startsWith("mpeg") || lower.startsWith("mp3") -> "MP3"
            lower.startsWith("opus") -> "Opus"
            lower.startsWith("vorbis") || lower.startsWith("ogg") -> "Vorbis"
            lower.startsWith("flac") -> "FLAC"
            lower.startsWith("ac-3") || lower.startsWith("ec-3") -> "Dolby Digital"
            else -> codecs.take(8).uppercase(Locale.US)
        }
    }
}




app/src/main/java/in/radioindia/smartplayer/FmRadioCapability.kt
package `in`.radioindia.smartplayer

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.ui.StudioRadii
import `in`.radioindia.smartplayer.ui.StudioSpacing

/**
 * Android has no universal public API for controlling FM tuner hardware.
 * These feature flags are hints only; they do not prove that a vendor driver,
 * antenna path, or audio route is available to third-party applications.
 */
internal data class FmRadioCapability(
    val advertisedFeatures: List<String>,
    val systemFmAppInstalled: Boolean
) {
    val hardwareHintPresent: Boolean
        get() = advertisedFeatures.isNotEmpty()
}

internal object FmRadioCapabilityDetector {
    private val candidateFeatures = listOf(
        "android.hardware.radio.fm",
        "android.hardware.fm"
    )

    fun detect(context: Context): FmRadioCapability {
        val packageManager = context.packageManager
        val fmAppInstalled = try {
            val appInfo = packageManager.getApplicationInfo("com.android.fmradio", 0)
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        return FmRadioCapability(
            advertisedFeatures = candidateFeatures.filter { feature ->
                packageManager.hasSystemFeature(feature)
            },
            systemFmAppInstalled = fmAppInstalled
        )
    }
}

@Composable
internal fun FmRadioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val capability = remember(context) { FmRadioCapabilityDetector.detect(context) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = StudioSpacing.screenHorizontal, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "FM Radio",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Device hardware capability",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = StudioRadii.cardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(StudioSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = StudioRadii.thumbnailShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = if (capability.hardwareHintPresent) {
                            "FM hardware feature advertised"
                        } else {
                            "No standard FM feature advertised"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = if (capability.hardwareHintPresent) {
                        "Android reports: ${capability.advertisedFeatures.joinToString()}"
                    } else {
                        "This device does not advertise a recognized Android FM feature. Some manufacturers omit this flag, so this check alone cannot rule out an FM tuner."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = StudioRadii.thumbnailShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(StudioSpacing.cardPaddingCompact),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsInputAntenna,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "FM tuner driver not connected",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "FM tuning, scanning, RDS, recording, and antenna audio routing require a compatible device-specific vendor interface. Android does not expose one universal public FM control API.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        if (capability.systemFmAppInstalled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val launchIntent =
                            context.packageManager.getLaunchIntentForPackage("com.android.fmradio")
                        if (launchIntent != null) {
                            runCatching { context.startActivity(launchIntent) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Launch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Open device FM Radio")
                }
                Text(
                    text = "A system FM radio app is installed. Hardware FM controls are handled by the device firmware app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = StudioRadii.cardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(StudioSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "How device support works",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "The app keeps internet radio independent. A compatible FM backend can be added for supported vendor implementations without changing the internet-radio player. Devices without an accessible tuner continue to use internet radio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}




app/src/main/java/in/radioindia/smartplayer/MainActivity.kt
package `in`.radioindia.smartplayer

import android.Manifest
import android.content.ComponentName
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import `in`.radioindia.smartplayer.data.StationDao
import `in`.radioindia.smartplayer.data.StationDatabase
import `in`.radioindia.smartplayer.data.StationEntity
import `in`.radioindia.smartplayer.ui.DirectorySourcesDialog
import `in`.radioindia.smartplayer.ui.EqualizerDialog
import `in`.radioindia.smartplayer.ui.ExpandedPlayerSheet
import `in`.radioindia.smartplayer.ui.FavoritesScreen
import `in`.radioindia.smartplayer.ui.ListenScreen
import `in`.radioindia.smartplayer.ui.NowPlayingBar
import `in`.radioindia.smartplayer.ui.RadioIndiaStudioTheme
import `in`.radioindia.smartplayer.ui.RegionsScreen
import `in`.radioindia.smartplayer.ui.SleepTimerDialog
import `in`.radioindia.smartplayer.ui.defaultRadioRegions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private var allowedWebSources: List<WebSource> = SourceRegistry.DEFAULT_SOURCES

/** True when the URL belongs to a currently enabled directory source. */
private fun isAllowedWebUrl(url: String, sources: List<WebSource> = allowedWebSources): Boolean {
    val uri = url.toUri()
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val host = uri.host ?: return false
    return sources.filter { it.enabled }.any { source ->
        source.hosts.any { it.equals(host, ignoreCase = true) }
    }
}

private fun isOnlineRadioFmUrl(url: String): Boolean =
    url.toUri().host.orEmpty().endsWith("onlineradiofm.in", ignoreCase = true)

data class SavedStation(val title: String, val url: String)

private data class PendingPlayRequest(
    val title: String,
    val url: String,
    val saveFavorite: Boolean,
    val artworkUrl: String,
    val region: String,
    val language: String,
    val genre: String,
    val allowHttpStream: Boolean
)

class MainActivity : ComponentActivity() {
    // Hidden WebViews keyed by source ID for directory listing and station resolution.
    private val sourceCatalogViews = mutableMapOf<String, WebView>()
    private val favoritePreloadViews = mutableMapOf<String, WebView>()
    private val regionPendingSources = mutableSetOf<String>()
    private val regionCollectedStations = mutableListOf<WebStation>()
    private val activeSourceUrls = mutableMapOf<String, String>()
    private var activeSingleSourceId: String? = null
    private var regionSourceFailures = 0

    private var catalogViewOpen by mutableStateOf(false)
    private var catalogBrowseMode by mutableStateOf(CatalogBrowseMode.REGION)
    private var catalogSourceLabel by mutableStateOf("")
    private var webCatalogTitle by mutableStateOf("")
    private var webCatalogUrl by mutableStateOf("")
    private var currentRegionPath by mutableStateOf("/")
    private var webStations by mutableStateOf<List<WebStation>>(emptyList())
    private var webCatalogLoading by mutableStateOf(false)
    private var webCatalogQuery by mutableStateOf("")
    private var selectedSourceFilter by mutableStateOf("")
    private var resolvingStation by mutableStateOf<WebStation?>(null)
    private var resolvingCurrentUrl: String? = null
    private var catalogStatus by mutableStateOf("")

    private var onlineRadioActive by mutableStateOf(false)
    private var onlineRadioNowPlaying by mutableStateOf(false)
    private var onlineRadioMuted by mutableStateOf(false)
    private var onlineRadioPageUrl by mutableStateOf("")
    private var onlineRadioStationTitle by mutableStateOf("")
    private var onlineRadioWebView: WebView? = null

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingPlayRequest: PendingPlayRequest? = null

    // Authoritative user-selected station title (never blanked by empty MediaMetadata)
    // separated from optional ICY/ID3 live track metadata.
    private var stationTitle by mutableStateOf("")
    private var liveTrackTitle by mutableStateOf("")
    private var playingArtworkUrl by mutableStateOf("")
    private var isPlaying by mutableStateOf(false)
    private var isBuffering by mutableStateOf(false)
    private var streamFailed by mutableStateOf(false)
    private var lastMediaItem: MediaItem? = null
    private var lastFailedWebStation: WebStation? = null

    private var resolvedStreamCandidates: List<String> = emptyList()
    private var resolvedStreamCandidateIndex: Int = 0
    private val preloadedFavoriteStreams = mutableMapOf<String, List<String>>()
    private val favoritePreloadQueue = ArrayDeque<NativeStreamStation>()
    private var favoritePreloadInFlightUrl: String? = null
    private var favoritePreloadInFlightCurrentUrl: String? = null
    private var activeFavoritePageUrl: String? = null

    private var resumeStation by mutableStateOf<NativeStreamStation?>(null)
    private var playbackMessage by mutableStateOf("")
    private var enabledSources by mutableStateOf(SourceRegistry.DEFAULT_SOURCES)
    private var activeSourceId by mutableStateOf(SourceRegistry.DEFAULT_SOURCES.first().id)
    private val activeSource: WebSource
        get() = enabledSources.firstOrNull { it.id == activeSourceId && it.enabled }
            ?: enabledSources.firstOrNull { it.enabled }
            ?: SourceRegistry.DEFAULT_SOURCES.first()
    private var currentPage by mutableStateOf(SourceRegistry.DEFAULT_SOURCES.first().home)
    private var currentTitle by mutableStateOf("Radio India")

    private var favorites by mutableStateOf<List<SavedStation>>(emptyList())
    private var nativeFavorites by mutableStateOf<List<NativeStreamStation>>(emptyList())
    private var recentStreams by mutableStateOf<List<NativeStreamStation>>(emptyList())
    private var discoverStations by mutableStateOf<List<NativeStreamStation>>(emptyList())
    private var discoverQuery by mutableStateOf("")
    private var discoverRegion by mutableStateOf("")
    private var discoverLanguage by mutableStateOf("")
    private var discoverGenre by mutableStateOf("")
    private var discoverSort by mutableStateOf("title")
    private var selectionMode by mutableStateOf(false)
    private var selectedUrls by mutableStateOf(setOf<String>())

    private var sleepTimerActive by mutableStateOf(false)
    private val timerHandler = Handler(Looper.getMainLooper())
    private var sleepTimerRunnable: Runnable? = null
    private var activeTab by mutableStateOf(AppTab.LISTEN)

    private var eqEnabled by mutableStateOf(false)
    private var eqPresetIndex by mutableIntStateOf(-1)
    private var eqBandLevels by mutableStateOf<List<Int>>(emptyList())
    private var bassBoostLevel by mutableIntStateOf(0)
    private var stereoWidthLevel by mutableIntStateOf(0)
    private var loudnessBoostLevel by mutableIntStateOf(0)

    private lateinit var prefs: SharedPreferences
    private lateinit var stationDao: StationDao

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("radioindia_player", MODE_PRIVATE)
        enabledSources = SourceRegistry.load(prefs, SourceRegistry.DEFAULT_SOURCES)
        allowedWebSources = enabledSources
        if (enabledSources.none { it.enabled }) {
            enabledSources = SourceRegistry.DEFAULT_SOURCES
            SourceRegistry.save(prefs, enabledSources)
            allowedWebSources = enabledSources
        }
        stationDao = StationDatabase.get(this).stationDao()
        favorites = readFavorites()
        resumeStation = readResumeStation()
        eqEnabled = prefs.getBoolean("eq_enabled", false)
        eqPresetIndex = prefs.getInt("eq_preset", -1)
        bassBoostLevel = prefs.getInt("fx_bass", 0)
        stereoWidthLevel = prefs.getInt("fx_widen", 0)
        loudnessBoostLevel = prefs.getInt("fx_gain_mb", 0)
        migrateLegacyNativeStations()
        loadNativeStations()

        activeSourceId = savedInstanceState?.getString("activeSource")
            ?: prefs.getString("active_source", SourceRegistry.DEFAULT_SOURCES.first().id)
            ?: SourceRegistry.DEFAULT_SOURCES.first().id
        currentPage = savedInstanceState?.getString("currentUrl") ?: activeSource.home
        if (!isAllowedWebUrl(currentPage)) currentPage = activeSource.home

        connectPlaybackController()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4102)
        }

        setContent {
            val darkTheme = isSystemInDarkTheme()
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        AndroidColor.argb(0xE6, 0xFF, 0xFF, 0xFF),
                        AndroidColor.argb(0x80, 0x1B, 0x1B, 0x1B)
                    ) { darkTheme }
                )
                onDispose {}
            }

            val nowPlayingState = NowPlayingUiState(
                mode = when {
                    onlineRadioActive && onlineRadioNowPlaying -> PlaybackMode.ONLINE_RADIO_FM
                    stationTitle.isNotBlank() || pendingPlayRequest != null -> PlaybackMode.NATIVE_MEDIA3
                    else -> PlaybackMode.NONE
                },
                stationTitle = if (onlineRadioActive) {
                    stationTitle.ifBlank { onlineRadioStationTitle }
                } else {
                    stationTitle
                },
                liveTrackTitle = if (onlineRadioActive) "" else liveTrackTitle,
                artworkUrl = playingArtworkUrl,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                isResolving = resolvingStation != null,
                resolvingTitle = resolvingStation?.title.orEmpty(),
                streamFailed = streamFailed,
                onlineRadioMuted = onlineRadioMuted,
                streamInfo = PlaybackStats.streamInfo,
                sleepTimerActive = sleepTimerActive,
                playbackMessage = playbackMessage
            )

            val catalogState = CatalogUiState(
                open = catalogViewOpen,
                browseMode = catalogBrowseMode,
                sourceLabel = catalogSourceLabel,
                pageTitle = webCatalogTitle,
                currentUrl = webCatalogUrl,
                currentRegionPath = currentRegionPath,
                stations = webStations,
                loading = webCatalogLoading,
                query = webCatalogQuery,
                selectedSourceFilter = selectedSourceFilter,
                resolvingStation = resolvingStation,
                statusMessage = catalogStatus
            )

            RadioIndiaStudioTheme(darkTheme = darkTheme) {
                RadioIndiaApp(
                    tab = activeTab,
                    nowPlaying = nowPlayingState,
                    catalogState = catalogState,
                    favorites = favorites,
                    sources = enabledSources,
                    onSaveSources = { updated ->
                        val safe = if (updated.none { it.enabled }) {
                            updated.map { it.copy(enabled = true) }
                        } else {
                            updated
                        }
                        enabledSources = safe
                        allowedWebSources = safe
                        SourceRegistry.save(prefs, safe)
                        if (safe.none { it.id == activeSourceId && it.enabled }) {
                            activeSourceId = safe.first { it.enabled }.id
                            currentPage = safe.first { it.enabled }.home
                        }
                        rebuildSourceCatalogViews()
                    },
                    onOpenSource = { source -> openSourceCatalog(source) },
                    onAddStream = { title, url, artwork, region, language, genre, save ->
                        playAuthorizedStream(title, url, save, artwork, region, language, genre)
                    },
                    nativeFavorites = nativeFavorites,
                    recentStreams = recentStreams,
                    onRemoveNativeFavorite = { removeNativeFavorite(it) },
                    onPlayNativeFavorite = { playFavoriteStation(it) },
                    discoverStations = discoverStations,
                    discoverQuery = discoverQuery,
                    onDiscoverQuery = {
                        discoverQuery = it
                        updateDiscover()
                    },
                    discoverRegion = discoverRegion,
                    onDiscoverRegion = {
                        discoverRegion = it
                        updateDiscover()
                    },
                    discoverLanguage = discoverLanguage,
                    onDiscoverLanguage = {
                        discoverLanguage = it
                        updateDiscover()
                    },
                    discoverGenre = discoverGenre,
                    onDiscoverGenre = {
                        discoverGenre = it
                        updateDiscover()
                    },
                    discoverSort = discoverSort,
                    onDiscoverSort = {
                        discoverSort = it
                        updateDiscover()
                    },
                    selectionMode = selectionMode,
                    selectedUrls = selectedUrls,
                    onToggleSelected = { station ->
                        selectionMode = true
                        selectedUrls = if (station.url in selectedUrls) {
                            selectedUrls - station.url
                        } else {
                            selectedUrls + station.url
                        }
                    },
                    onSelectAll = { selectedUrls = discoverStations.map { it.url }.toSet() },
                    onClearSelection = { selectedUrls = emptySet() },
                    onExitSelection = {
                        selectionMode = false
                        selectedUrls = emptySet()
                    },
                    onEditStation = { original, updated -> saveEditedStation(original, updated) },
                    onDeleteStation = { deleteStation(it) },
                    onDeleteSelected = { deleteSelectedStations() },
                    onToggleStationFavorite = { toggleStationFavorite(it) },
                    onImportStations = { importLauncher.launch(arrayOf("application/json")) },
                    onExportStations = { exportLauncher.launch("radio-india-stations.json") },
                    onPlayDiscover = {
                        playAuthorizedStream(
                            it.title, it.url, false, it.artworkUrl, it.region, it.language, it.genre
                        )
                    },
                    resumeStation = resumeStation,
                    onPlayResume = {
                        playAuthorizedStream(
                            it.title,
                            it.url,
                            false,
                            it.artworkUrl,
                            it.region,
                            it.language,
                            it.genre,
                            allowHttpStream = it.genre.startsWith("directory-stream:")
                        )
                    },
                    onRetryStream = { retryLastStream() },
                    onStartSleepTimer = { startSleepTimer(it) },
                    onCancelSleepTimer = { cancelSleepTimer() },
                    eqEnabled = eqEnabled,
                    eqPresetIndex = eqPresetIndex,
                    eqBandLevels = eqBandLevels,
                    onOpenEqualizer = { openEqualizer() },
                    onToggleEqualizer = { toggleEqualizer(it) },
                    onSelectEqualizerPreset = { selectEqualizerPreset(it) },
                    onEqualizerBandLevel = { band, level -> setEqualizerBand(band, level) },
                    bassBoostLevel = bassBoostLevel,
                    stereoWidthLevel = stereoWidthLevel,
                    loudnessBoostLevel = loudnessBoostLevel,
                    onBassBoost = { setBassBoost(it) },
                    onStereoWidth = { setStereoWidth(it) },
                    onLoudnessBoost = { setLoudnessBoost(it) },
                    onTogglePlayback = { togglePlayback() },
                    onToggleOnlineRadioMute = { toggleOnlineRadioMute() },
                    onStopPlayback = { closeNowPlaying() },
                    onPreviousFavorite = { moveFavoriteStation(-1) },
                    onNextFavorite = { moveFavoriteStation(1) },
                    onTab = { nextTab ->
                        catalogViewOpen = false
                        activeTab = nextTab
                        if (nextTab == AppTab.DISCOVER) updateDiscover()
                    },
                    onOpen = { openPage(it) },
                    onOpenRegion = { openRegionAcrossSources(it) },
                    onRemoveFavorite = { removeFavorite(it) },
                    onWebCatalogQuery = { webCatalogQuery = it },
                    onSelectSourceFilter = { selectedSourceFilter = it },
                    onRefreshCatalog = { refreshActiveCatalog() },
                    onPlayWebStation = { playWebStation(it) },
                    onSaveWebFavorite = { saveWebFavorite(it) },
                    onCloseCatalog = { closeCatalog() },
                    onlineRadioPageUrl = onlineRadioPageUrl,
                    onlineRadioStationTitle = onlineRadioStationTitle,
                    onlineRadioMuted = onlineRadioMuted,
                    onOnlineRadioViewCreated = { onlineRadioWebView = it },
                    onOnlineRadioTitleChanged = { pageTitle ->
                        if (!onlineRadioActive) return@RadioIndiaApp
                        val cleaned = pageTitle
                            .substringBefore(" | ")
                            .substringBefore(" - OnlineRadioFM")
                            .trim()
                        if (cleaned.isNotBlank() && !cleaned.contains("onlineradiofm", true)) {
                            onlineRadioStationTitle = cleaned
                            if (onlineRadioNowPlaying &&
                                (stationTitle.isBlank() || stationTitle == "OnlineRadioFM station")
                            ) {
                                stationTitle = cleaned
                            }
                        }
                    },
                    onOnlineRadioPlaybackStateChanged = { state ->
                        if (!onlineRadioActive) return@RadioIndiaApp
                        when (state) {
                            "playing" -> {
                                isPlaying = true
                                isBuffering = false
                                streamFailed = false
                                playbackMessage = if (onlineRadioMuted) {
                                    "OnlineRadioFM is playing muted."
                                } else {
                                    "OnlineRadioFM website player is playing."
                                }
                            }
                            "buffering" -> {
                                isPlaying = false
                                isBuffering = true
                                streamFailed = false
                                playbackMessage = "OnlineRadioFM website player is buffering."
                            }
                            "paused" -> {
                                isPlaying = false
                                isBuffering = false
                                playbackMessage = "OnlineRadioFM website player is paused."
                            }
                            "muted" -> {
                                onlineRadioMuted = true
                                playbackMessage = "OnlineRadioFM is playing muted."
                            }
                            "unmuted" -> {
                                onlineRadioMuted = false
                                playbackMessage = "OnlineRadioFM website audio is unmuted."
                            }
                            "error" -> {
                                isPlaying = false
                                isBuffering = false
                                streamFailed = true
                                playbackMessage = "OnlineRadioFM website player reported a media error."
                            }
                        }
                    }
                )
            }
        }
    }

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? -> if (uri != null) exportCatalogue(uri) }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> if (uri != null) importCatalogue(uri) }

    private fun connectPlaybackController() {
        val token = SessionToken(this, ComponentName(this, RadioPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try {
                val controller = controllerFuture?.get()
                mediaController = controller
                controller?.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        if (onlineRadioActive) return
                        isPlaying = playing
                        if (playing) {
                            streamFailed = false
                            isBuffering = false
                        }
                    }

                    override fun onMediaMetadataChanged(metadata: MediaMetadata) {
                        if (onlineRadioActive) return
                        val metaTitle = metadata.title?.toString()?.trim().orEmpty()
                        val metaArtist = metadata.artist?.toString()?.trim().orEmpty()
                        val candidate = when {
                            metaTitle.isNotBlank() && !metaTitle.equals(stationTitle, ignoreCase = true) -> metaTitle
                            metaArtist.isNotBlank() && !metaArtist.equals(stationTitle, ignoreCase = true) -> metaArtist
                            else -> ""
                        }
                        if (candidate.isNotBlank()) {
                            liveTrackTitle = candidate
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (onlineRadioActive) return
                        val incomingTitle = mediaItem?.mediaMetadata?.title?.toString()?.trim().orEmpty()
                        if (incomingTitle.isNotBlank()) {
                            stationTitle = incomingTitle
                            liveTrackTitle = ""
                        }
                        val incomingArt = mediaItem?.mediaMetadata?.artworkUri?.toString()?.trim().orEmpty()
                        if (incomingArt.isNotBlank()) {
                            playingArtworkUrl = incomingArt
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        if (onlineRadioActive) return
                        val failedUri = mediaController?.currentMediaItem?.localConfiguration?.uri
                        Log.e(
                            "RadioPlayback",
                            "Playback failed: code=${error.errorCode} name=${error.errorCodeName} uri=$failedUri cause=${error.cause}",
                            error
                        )
                        if (tryNextResolvedStreamCandidate()) return
                        val detail = error.cause?.localizedMessage?.take(100)
                        streamFailed = true
                        isBuffering = false
                        isPlaying = false
                        playbackMessage = "Could not play this stream (${error.errorCodeName}). " +
                            (detail ?: "Check the URL, network and broadcaster availability.") +
                            " Tap retry to reconnect."
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (onlineRadioActive) return
                        isBuffering = playbackState == Player.STATE_BUFFERING
                        playbackMessage = when (playbackState) {
                            Player.STATE_BUFFERING -> "Buffering live audioâ¦"
                            Player.STATE_READY -> {
                                streamFailed = false
                                if (mediaController?.isPlaying == true) "Playing live radio." else "Stream ready."
                            }
                            Player.STATE_ENDED -> "This stream has ended."
                            else -> playbackMessage
                        }
                    }
                })

                val pending = pendingPlayRequest
                if (pending != null && controller != null) {
                    pendingPlayRequest = null
                    playAuthorizedStream(
                        title = pending.title,
                        url = pending.url,
                        saveFavorite = pending.saveFavorite,
                        artworkUrl = pending.artworkUrl,
                        region = pending.region,
                        language = pending.language,
                        genre = pending.genre,
                        allowHttpStream = pending.allowHttpStream
                    )
                } else if (controller != null && !onlineRadioActive) {
                    val currentItem = controller.currentMediaItem
                    if (currentItem != null) {
                        lastMediaItem = currentItem
                        isPlaying = controller.isPlaying
                        isBuffering = controller.playbackState == Player.STATE_BUFFERING
                        val existingTitle = currentItem.mediaMetadata.title?.toString()?.trim().orEmpty()
                        if (existingTitle.isNotBlank()) {
                            stationTitle = existingTitle
                        }
                        val existingArt = currentItem.mediaMetadata.artworkUri?.toString()?.trim().orEmpty()
                        if (existingArt.isNotBlank()) {
                            playingArtworkUrl = existingArt
                        }
                    }
                }
            } catch (_: Exception) {
                playbackMessage = "Could not connect to the background player."
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun loadNativeStations() {
        lifecycleScope.launch {
            val (saved, recent) = withContext(Dispatchers.IO) {
                stationDao.getFavorites() to stationDao.getRecent()
            }
            nativeFavorites = saved.map { it.toStation() }
            recentStreams = recent.map { it.toStation() }
            val favoriteUrls = saved.map { it.url }.toSet()
            preloadedFavoriteStreams.keys.retainAll(favoriteUrls)
            favoritePreloadQueue.clear()
            favoritePreloadQueue.addAll(
                saved.map { it.toStation() }
                    .filter {
                        it.genre.startsWith("directory-page:") &&
                            it.url !in preloadedFavoriteStreams &&
                            it.url != favoritePreloadInFlightUrl
                    }
            )
            updateDiscover()
            startNextFavoritePreload()
        }
    }

    private fun updateDiscover() {
        lifecycleScope.launch {
            val results = withContext(Dispatchers.IO) {
                stationDao.searchStations(
                    discoverQuery.trim(),
                    discoverRegion,
                    discoverLanguage,
                    discoverGenre
                )
            }
            val sorted = when (discoverSort) {
                "title_desc" -> results.sortedByDescending { it.title.lowercase(Locale.ROOT) }
                "recent" -> results.sortedByDescending { it.lastPlayedAt }
                else -> results.sortedBy { it.title.lowercase(Locale.ROOT) }
            }
            discoverStations = sorted.map { it.toStation() }
        }
    }

    private fun saveEditedStation(original: NativeStreamStation, updated: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            if (updated.url != original.url) {
                val destination = stationDao.findByUrl(updated.url)
                stationDao.upsert(
                    StationEntity(
                        url = updated.url,
                        title = updated.title,
                        artworkUrl = updated.artworkUrl,
                        isFavorite = destination?.isFavorite ?: original.isFavorite,
                        lastPlayedAt = destination?.lastPlayedAt?.takeIf { it > 0L }
                            ?: original.lastPlayedAt,
                        region = updated.region,
                        language = updated.language,
                        genre = updated.genre
                    )
                )
                stationDao.deleteByUrls(listOf(original.url))
            } else {
                val existing = stationDao.findByUrl(original.url)
                stationDao.upsert(
                    StationEntity(
                        url = updated.url,
                        title = updated.title,
                        artworkUrl = updated.artworkUrl,
                        isFavorite = existing?.isFavorite ?: false,
                        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                        region = updated.region,
                        language = updated.language,
                        genre = updated.genre
                    )
                )
            }
            loadNativeStations()
        }
    }

    private fun deleteStation(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            stationDao.deleteByUrls(listOf(station.url))
            loadNativeStations()
        }
    }

    private fun deleteSelectedStations() {
        val urls = selectedUrls.toList()
        if (urls.isEmpty()) return
        lifecycleScope.launch(Dispatchers.IO) {
            stationDao.deleteByUrls(urls)
            selectionMode = false
            selectedUrls = emptySet()
            loadNativeStations()
        }
    }

    private fun toggleStationFavorite(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            val existing = stationDao.findByUrl(station.url) ?: return@launch
            stationDao.upsert(existing.copy(isFavorite = !existing.isFavorite))
            loadNativeStations()
        }
    }

    private fun exportCatalogue(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val entities = stationDao.getAll()
                val payload = StationTransfer.buildExportPayload(entities)
                contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("Stream unavailable")
                withContext(Dispatchers.Main) {
                    playbackMessage = "Exported ${entities.size} stations to the chosen file."
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    playbackMessage = "Export failed. Check the chosen location and try again."
                }
            }
        }
    }

    private fun importCatalogue(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val text = contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().toString(Charsets.UTF_8)
                } ?: throw IllegalStateException("Stream unavailable")
                val result = StationTransfer.parseImportPayload(text)
                if (result.error != null) {
                    withContext(Dispatchers.Main) { playbackMessage = result.error }
                    return@launch
                }
                result.stations.forEach { imported ->
                    val existing = stationDao.findByUrl(imported.url)
                    stationDao.upsert(
                        StationEntity(
                            url = imported.url,
                            title = imported.title,
                            artworkUrl = imported.artworkUrl,
                            isFavorite = existing?.isFavorite ?: imported.isFavorite,
                            lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                            region = imported.region,
                            language = imported.language,
                            genre = imported.genre
                        )
                    )
                }
                withContext(Dispatchers.Main) {
                    val skipped = if (result.skipped > 0) " (${result.skipped} entries skipped)" else ""
                    playbackMessage = "Imported ${result.stations.size} stations$skipped into your catalogue."
                }
                loadNativeStations()
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    playbackMessage = "Import failed. Check the file and try again."
                }
            }
        }
    }

    private fun migrateLegacyNativeStations() {
        val oldFavorites = readLegacyNativeStreams("native_favorites")
        val oldRecent = readLegacyNativeStreams("recent_streams")
        lifecycleScope.launch(Dispatchers.IO) {
            oldFavorites.forEach {
                val previous = stationDao.findByUrl(it.url)
                stationDao.upsert(
                    StationEntity(
                        it.url,
                        it.title,
                        it.artworkUrl,
                        true,
                        previous?.lastPlayedAt ?: 0L
                    )
                )
            }
            oldRecent.forEachIndexed { index, station ->
                val existing = stationDao.findByUrl(station.url)
                stationDao.upsert(
                    StationEntity(
                        url = station.url,
                        title = station.title,
                        artworkUrl = station.artworkUrl,
                        isFavorite = existing?.isFavorite ?: false,
                        lastPlayedAt = existing?.lastPlayedAt?.takeIf { it > 0L }
                            ?: (System.currentTimeMillis() - index)
                    )
                )
            }
            prefs.edit { remove("native_favorites").remove("recent_streams") }
            loadNativeStations()
        }
    }

    private fun readLegacyNativeStreams(key: String): List<NativeStreamStation> = try {
        val array = JSONArray(prefs.getString(key, "[]"))
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            NativeStreamStation(
                item.getString("title"),
                item.getString("url"),
                item.optString("artworkUrl", "")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun readResumeStation(): NativeStreamStation? {
        val url = prefs.getString("last_station_url", null) ?: return null
        val savedGenre = prefs.getString("last_station_genre", "").orEmpty()
        if (!url.startsWith("https://") &&
            !(url.startsWith("http://") && savedGenre.startsWith("directory-stream:"))
        ) {
            return null
        }
        return NativeStreamStation(
            title = prefs.getString("last_station_title", "").orEmpty(),
            url = url,
            artworkUrl = prefs.getString("last_station_artwork", "").orEmpty(),
            region = prefs.getString("last_station_region", "").orEmpty(),
            language = prefs.getString("last_station_language", "").orEmpty(),
            genre = savedGenre
        )
    }

    private fun stopOnlineRadioSession() {
        onlineRadioActive = false
        onlineRadioNowPlaying = false
        onlineRadioMuted = false
        onlineRadioPageUrl = ""
        onlineRadioStationTitle = ""
        onlineRadioWebView?.let(WebCatalog::stopMedia)
    }

    private fun playAuthorizedStream(
        title: String,
        url: String,
        saveFavorite: Boolean = false,
        artworkUrl: String = "",
        region: String = "",
        language: String = "",
        genre: String = "",
        allowHttpStream: Boolean = false
    ) {
        val parsed = url.trim().toUri()
        val allowedScheme = parsed.scheme.equals("https", ignoreCase = true) ||
            (allowHttpStream && parsed.scheme.equals("http", ignoreCase = true))
        if (!allowedScheme || parsed.host.isNullOrBlank()) {
            playbackMessage = "Invalid stream address. The directory did not provide a supported audio URL."
            return
        }

        // Enforce mutual audio exclusion against OnlineRadioFM WebView.
        stopOnlineRadioSession()
        resolvingStation = null
        resolvingCurrentUrl = null
        lastFailedWebStation = null

        val cleanTitle = title.trim().ifBlank { parsed.host ?: "Live Radio" }
        val artwork = artworkUrl.trim().toUri().takeIf {
            artworkUrl.isNotBlank() && it.scheme.equals("https", ignoreCase = true) && !it.host.isNullOrBlank()
        }

        stationTitle = cleanTitle
        liveTrackTitle = ""
        playingArtworkUrl = artwork?.toString().orEmpty()
        streamFailed = false
        isBuffering = true
        playbackMessage = "Connecting to $cleanTitleâ¦"

        if (!genre.startsWith("directory-stream:")) {
            activeFavoritePageUrl = nativeFavorites.firstOrNull { it.url == parsed.toString() }?.url
            resolvedStreamCandidates = emptyList()
            resolvedStreamCandidateIndex = 0
        }

        val controller = mediaController
        if (controller == null) {
            pendingPlayRequest = PendingPlayRequest(
                title = cleanTitle,
                url = parsed.toString(),
                saveFavorite = saveFavorite,
                artworkUrl = artwork?.toString().orEmpty(),
                region = region,
                language = language,
                genre = genre,
                allowHttpStream = allowHttpStream
            )
            return
        }

        pendingPlayRequest = null
        val metadata = MediaMetadata.Builder()
            .setTitle(cleanTitle)
            .setArtist("Radio India â¢ Live radio")
            .apply { if (artwork != null) setArtworkUri(artwork) }
            .build()
        val item = MediaItem.Builder().setUri(parsed).setMediaMetadata(metadata).build()
        Log.i("RadioPlayback", "Starting stream title=$cleanTitle uri=$parsed")
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
        lastMediaItem = item

        val station = NativeStreamStation(
            title = cleanTitle,
            url = parsed.toString(),
            artworkUrl = artwork?.toString().orEmpty(),
            region = region.trim(),
            language = language.trim(),
            genre = genre.trim()
        )
        resumeStation = station
        prefs.edit {
            putString("last_station_title", station.title)
            putString("last_station_url", station.url)
            putString("last_station_artwork", station.artworkUrl)
            putString("last_station_region", station.region)
            putString("last_station_language", station.language)
            putString("last_station_genre", station.genre)
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val existing = stationDao.findByUrl(parsed.toString())
            stationDao.upsert(
                StationEntity(
                    url = parsed.toString(),
                    title = cleanTitle,
                    artworkUrl = artwork?.toString() ?: existing?.artworkUrl.orEmpty(),
                    isFavorite = saveFavorite || (existing?.isFavorite ?: false),
                    lastPlayedAt = System.currentTimeMillis(),
                    region = region.trim().ifBlank { existing?.region.orEmpty() },
                    language = language.trim().ifBlank { existing?.language.orEmpty() },
                    genre = genre.trim().ifBlank { existing?.genre.orEmpty() }
                )
            )
            loadNativeStations()
        }
    }

    private fun removeNativeFavorite(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            stationDao.removeFavorite(station.url)
            stationDao.deleteIfUnused(station.url)
            loadNativeStations()
        }
    }

    private fun startSleepTimer(minutes: Int) {
        cancelSleepTimer()
        sleepTimerActive = true
        val task = Runnable {
            mediaController?.pause()
            sleepTimerActive = false
            playbackMessage = "Sleep timer finished. Playback paused."
        }
        sleepTimerRunnable = task
        timerHandler.postDelayed(task, minutes * 60_000L)
    }

    private fun cancelSleepTimer() {
        sleepTimerRunnable?.let(timerHandler::removeCallbacks)
        sleepTimerRunnable = null
        sleepTimerActive = false
    }

    private fun openEqualizer() {
        if (EqualizerManager.attached && eqBandLevels.size != EqualizerManager.bandCount) {
            eqBandLevels = if (eqPresetIndex >= 0) {
                EqualizerManager.currentLevels()
            } else {
                (0 until EqualizerManager.bandCount).map { prefs.getInt("eq_band_$it", 0) }
            }
        }
    }

    private fun toggleEqualizer(enabled: Boolean) {
        eqEnabled = enabled
        EqualizerManager.setEnabled(enabled)
    }

    private fun selectEqualizerPreset(index: Int) {
        eqPresetIndex = index
        eqBandLevels = EqualizerManager.setPreset(index).ifEmpty { eqBandLevels }
    }

    private fun setEqualizerBand(band: Int, level: Int) {
        eqPresetIndex = -1
        val levels = eqBandLevels.toMutableList()
        while (levels.size <= band) levels.add(0)
        levels[band] = level
        eqBandLevels = levels
        EqualizerManager.setBandLevel(band, level)
    }

    private fun setBassBoost(strength: Int) {
        bassBoostLevel = strength
        AudioEffectsManager.setBassStrength(strength)
    }

    private fun setStereoWidth(strength: Int) {
        stereoWidthLevel = strength
        AudioEffectsManager.setStereoWidth(strength)
    }

    private fun setLoudnessBoost(milliBels: Int) {
        loudnessBoostLevel = milliBels
        AudioEffectsManager.setLoudnessBoost(milliBels)
    }

    private fun togglePlayback() {
        mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    private fun closeNowPlaying() {
        pendingPlayRequest = null
        lastFailedWebStation = null
        resolvingStation = null
        resolvingCurrentUrl = null
        mediaController?.run {
            playWhenReady = false
            stop()
            clearMediaItems()
        }
        stopOnlineRadioSession()
        sourceCatalogViews.values.forEach(WebCatalog::stopMedia)
        favoritePreloadViews.values.forEach(WebCatalog::stopMedia)
        lastMediaItem = null
        resolvedStreamCandidates = emptyList()
        resolvedStreamCandidateIndex = 0
        activeFavoritePageUrl = null
        stationTitle = ""
        liveTrackTitle = ""
        playingArtworkUrl = ""
        isPlaying = false
        isBuffering = false
        streamFailed = false
        PlaybackStats.clear()
        playbackMessage = "Playback stopped."
    }

    private fun moveFavoriteStation(direction: Int) {
        val stations = nativeFavorites
        if (stations.isEmpty()) {
            playbackMessage = "Add stations to Favourites to use station navigation."
            return
        }
        val current = stations.indexOfFirst { it.url == activeFavoritePageUrl }
        val next = when {
            current < 0 && direction > 0 -> 0
            current < 0 -> stations.lastIndex
            else -> (current + direction + stations.size) % stations.size
        }
        playFavoriteStation(stations[next])
    }

    private fun startNextFavoritePreload() {
        if (favoritePreloadInFlightUrl != null) return
        while (favoritePreloadQueue.isNotEmpty()) {
            val station = favoritePreloadQueue.removeFirst()
            if (station.url in preloadedFavoriteStreams || !station.genre.startsWith("directory-page:")) continue
            val sourceId = station.genre.removePrefix("directory-page:")
            if (isOnlineRadioFmUrl(station.url)) continue
            enabledSources.firstOrNull { it.id == sourceId && it.enabled } ?: continue
            val hosts = enabledSources.filter { it.enabled }.flatMap { it.hosts }.distinct()
            val view = favoritePreloadViews[sourceId] ?: WebCatalog.create(
                this,
                sourceId,
                { event -> dispatchCatalogEvent(sourceId, event) },
                hosts
            ).also { favoritePreloadViews[sourceId] = it }
            favoritePreloadInFlightUrl = station.url
            favoritePreloadInFlightCurrentUrl = station.url
            Log.i("RadioPlayback", "Preloading favourite station page: ${station.title}")
            WebCatalog.resolveStation(view, WebStation(station.title, station.url, station.artworkUrl, sourceId))
            return
        }
    }

    private fun tryNextResolvedStreamCandidate(): Boolean {
        val controller = mediaController ?: return false
        val nextIndex = resolvedStreamCandidateIndex + 1
        if (nextIndex >= resolvedStreamCandidates.size) return false
        val nextUrl = resolvedStreamCandidates[nextIndex]
        val uri = nextUrl.toUri()
        if ((!uri.scheme.equals("https", true) && !uri.scheme.equals("http", true)) || uri.host.isNullOrBlank()) {
            resolvedStreamCandidateIndex = nextIndex
            return tryNextResolvedStreamCandidate()
        }
        resolvedStreamCandidateIndex = nextIndex
        val metadata = lastMediaItem?.mediaMetadata
            ?: MediaMetadata.Builder().setTitle(stationTitle).build()
        val item = MediaItem.Builder().setUri(uri).setMediaMetadata(metadata).build()
        Log.w("RadioPlayback", "Trying candidate ${nextIndex + 1}/${resolvedStreamCandidates.size}: $uri")
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
        lastMediaItem = item
        streamFailed = false
        isBuffering = true
        playbackMessage = "Trying alternate stream ${nextIndex + 1}â¦"
        return true
    }

    private fun retryLastStream() {
        val failedWebStation = lastFailedWebStation
        if (failedWebStation != null) {
            lastFailedWebStation = null
            playWebStation(failedWebStation)
            return
        }
        val item = lastMediaItem
        val controller = mediaController
        if (item == null) {
            playbackMessage = "No stream to retry yet. Add a stream or pick a station first."
            return
        }
        if (controller == null) {
            playbackMessage = "Player is starting. Please try again shortly."
            return
        }
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
        streamFailed = false
        isBuffering = true
        val label = stationTitle.ifBlank { item.mediaMetadata.title?.toString().orEmpty() }
        playbackMessage = "Reconnecting to $labelâ¦"
    }

    private fun sourceForUrl(url: String): WebSource? {
        val host = url.toUri().host.orEmpty()
        if (host.isBlank()) return null
        return enabledSources.firstOrNull { source ->
            source.hosts.any { it.equals(host, ignoreCase = true) }
        }
    }

    private fun rebuildSourceCatalogViews() {
        sourceCatalogViews.values.forEach {
            WebCatalog.release(it)
            it.destroy()
        }
        sourceCatalogViews.clear()
    }

    private fun sourceWebView(sourceId: String): WebView? {
        sourceCatalogViews[sourceId]?.let { return it }
        val source = enabledSources.firstOrNull { it.id == sourceId && it.enabled } ?: return null
        val hosts = enabledSources.filter { it.enabled }.flatMap { it.hosts }.distinct()
        return WebCatalog.create(
            this,
            source.id,
            { event -> dispatchCatalogEvent(source.id, event) },
            hosts
        ).also { sourceCatalogViews[source.id] = it }
    }

    private fun openSourceCatalog(source: WebSource) {
        activeSourceId = source.id
        prefs.edit { putString("active_source", source.id) }
        currentPage = source.home
        currentTitle = source.label
        webCatalogTitle = source.label
        webCatalogQuery = ""
        selectedSourceFilter = ""
        catalogViewOpen = true
        loadCatalog(source.home, sourceIdHint = source.id)
    }

    private fun openPage(url: String) {
        if (!isAllowedWebUrl(url)) return
        if (isOnlineRadioFmUrl(url) && WebCatalog.hasStationMarker(url)) {
            val savedTitle = favorites.firstOrNull { it.url == url }?.title ?: "OnlineRadioFM station"
            openDirectoryStation(url, savedTitle, showNowPlaying = true)
            return
        }
        val matchedSource = sourceForUrl(url)
        val label = matchedSource?.label ?: url.toUri().host ?: activeSource.label
        currentTitle = favorites.firstOrNull { it.url == url }?.title ?: label
        webCatalogTitle = currentTitle
        webCatalogQuery = ""
        selectedSourceFilter = ""
        catalogViewOpen = true
        loadCatalog(url, sourceIdHint = matchedSource?.id)
    }

    private fun closeCatalog() {
        catalogViewOpen = false
        webCatalogLoading = false
        regionPendingSources.clear()
        activeSourceUrls.clear()
        if (resolvingStation == null) {
            sourceCatalogViews.values.forEach(WebCatalog::stopMedia)
        }
    }

    private fun refreshActiveCatalog() {
        if (catalogBrowseMode == CatalogBrowseMode.REGION) {
            openRegionAcrossSources(currentRegionPath)
        } else {
            loadCatalog(
                url = webCatalogUrl.ifBlank { activeSource.home },
                sourceIdHint = activeSingleSourceId
            )
        }
    }

    /** Loads a directory listing page (including onlineradiofm.in listings) into the hidden WebView. */
    private fun loadCatalog(url: String, sourceIdHint: String? = null) {
        if (!isAllowedWebUrl(url)) {
            catalogStatus = "Enable this directory source in Settings to browse it."
            webCatalogLoading = false
            return
        }
        if (isOnlineRadioFmUrl(url) && WebCatalog.hasStationMarker(url)) {
            openDirectoryStation(url, "OnlineRadioFM station", showNowPlaying = true)
            return
        }
        val targetSourceId = sourceIdHint ?: sourceForUrl(url)?.id ?: activeSourceId
        val view = sourceWebView(targetSourceId)
        if (view == null) {
            catalogStatus = "Enable this directory source in Settings to browse it."
            webCatalogLoading = false
            return
        }
        catalogBrowseMode = CatalogBrowseMode.SINGLE_SOURCE
        activeSingleSourceId = targetSourceId
        catalogSourceLabel = SourceRegistry.displayLabel(targetSourceId, enabledSources)
        regionPendingSources.clear()
        activeSourceUrls.clear()
        activeSourceUrls[targetSourceId] = url

        val samePage = url == webCatalogUrl && webStations.isNotEmpty()
        webCatalogLoading = true
        if (!samePage) webStations = emptyList()
        webCatalogUrl = url
        catalogStatus = "Loading stations from $catalogSourceLabelâ¦"
        WebCatalog.loadListing(view, url)
    }

    /** Load a region concurrently across all enabled directory sources (including OnlineRadioFM.in). */
    private fun openRegionAcrossSources(path: String) {
        val enabled = enabledSources.filter { it.enabled }
        if (enabled.isEmpty()) {
            catalogStatus = "Enable at least one directory source in Settings."
            return
        }
        activeTab = AppTab.REGIONS
        catalogBrowseMode = CatalogBrowseMode.REGION
        activeSingleSourceId = null
        currentRegionPath = path
        catalogViewOpen = true
        catalogSourceLabel = "All enabled sources"
        webCatalogUrl = ""
        webCatalogLoading = true
        webStations = emptyList()
        regionCollectedStations.clear()
        regionPendingSources.clear()
        activeSourceUrls.clear()
        regionSourceFailures = 0
        webCatalogQuery = ""
        selectedSourceFilter = ""
        webCatalogTitle = defaultRadioRegions.firstOrNull { it.path == path }?.name ?: "Regional stations"
        catalogStatus = "Loading stations from ${enabled.size} enabled sourcesâ¦"

        enabled.forEach { source ->
            val view = sourceWebView(source.id) ?: return@forEach
            val targetUrl = SourceRegistry.regionUrlFor(source, path)
            regionPendingSources.add(source.id)
            activeSourceUrls[source.id] = targetUrl
            WebCatalog.loadListing(view, targetUrl)
        }
    }

    private fun dispatchCatalogEvent(sourceId: String, event: CatalogEvent) {
        when (event) {
            is CatalogEvent.EmbeddedPage, is CatalogEvent.StreamReady -> {
                handleCatalogEvent(event)
            }
            is CatalogEvent.Failed -> {
                if (event.url == favoritePreloadInFlightUrl || event.url == favoritePreloadInFlightCurrentUrl) {
                    handleCatalogEvent(event)
                    return
                }
                if (resolvingStation != null &&
                    (resolvingStation?.sourceId == sourceId ||
                        sameUrlPath(event.url, resolvingStation?.pageUrl) ||
                        sameUrlPath(event.url, resolvingCurrentUrl))
                ) {
                    handleCatalogEvent(event)
                    return
                }
                handleListingFailure(sourceId, event)
            }
            is CatalogEvent.Listing -> {
                handleListingSuccess(sourceId, event)
            }
        }
    }

    private fun handleListingSuccess(sourceId: String, event: CatalogEvent.Listing) {
        if (!catalogViewOpen) return
        val expectedUrl = activeSourceUrls[sourceId] ?: return
        val source = enabledSources.firstOrNull { it.id == sourceId }
        if (source?.custom != true && !sameUrlPath(event.url, expectedUrl)) {
            Log.d("WebCatalog", "Ignoring stale listing for $sourceId: got=${event.url} expected=$expectedUrl")
            return
        }

        if (catalogBrowseMode == CatalogBrowseMode.REGION) {
            if (sourceId !in regionPendingSources) return
            regionCollectedStations.removeAll { it.sourceId == sourceId }
            regionCollectedStations.addAll(event.stations)
            regionPendingSources.remove(sourceId)
            webStations = mergeStationsPreservingSource(regionCollectedStations)
            val stillLoading = regionPendingSources.isNotEmpty()
            webCatalogLoading = stillLoading
            catalogStatus = if (stillLoading) {
                "${webStations.size} stations loaded (${regionPendingSources.size} source(s) still loading)â¦"
            } else if (webStations.isEmpty()) {
                "No stations were found for this region. Try another region or tap Retry."
            } else {
                "${webStations.size} stations loaded across enabled sources" +
                    if (regionSourceFailures > 0) " â¢ $regionSourceFailures source(s) unavailable" else ""
            }
        } else {
            if (sourceId != activeSingleSourceId) return
            webCatalogLoading = false
            webCatalogUrl = event.url
            if (event.pageTitle.isNotBlank()) {
                webCatalogTitle = event.pageTitle
                    .substringBefore(" | ")
                    .substringBefore(" - OnlineRadioFM")
                    .trim()
                    .ifBlank { catalogSourceLabel }
            }
            webStations = mergeStationsPreservingSource(event.stations)
            catalogStatus = if (webStations.isEmpty()) {
                "No station cards found on this page. Tap Retry to reload."
            } else {
                "${webStations.size} stations loaded from $catalogSourceLabel."
            }
            currentTitle = webCatalogTitle.ifBlank { activeSource.label }
            currentPage = event.url
        }
    }

    private fun handleListingFailure(sourceId: String, event: CatalogEvent.Failed) {
        if (!catalogViewOpen) return
        val expectedUrl = activeSourceUrls[sourceId] ?: return
        val source = enabledSources.firstOrNull { it.id == sourceId }
        if (source?.custom != true && !sameUrlPath(event.url, expectedUrl)) return

        if (catalogBrowseMode == CatalogBrowseMode.REGION) {
            if (sourceId !in regionPendingSources) return
            regionSourceFailures++
            regionPendingSources.remove(sourceId)
            webStations = mergeStationsPreservingSource(regionCollectedStations)
            val stillLoading = regionPendingSources.isNotEmpty()
            webCatalogLoading = stillLoading
            if (!stillLoading) {
                catalogStatus = if (webStations.isEmpty()) {
                    "No stations were available from enabled sources."
                } else {
                    "${webStations.size} stations loaded; some sources were unavailable."
                }
            }
        } else {
            if (sourceId != activeSingleSourceId) return
            webCatalogLoading = false
            catalogStatus = event.reason
        }
    }

    private fun mergeStationsPreservingSource(stations: List<WebStation>): List<WebStation> {
        return stations
            .groupBy { station ->
                val normTitle = station.title.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "")
                "${station.sourceId}:$normTitle"
            }
            .values
            .map { group -> group.firstOrNull { it.artworkUrl.isNotBlank() } ?: group.first() }
            .sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    private fun sameUrlPath(a: String?, b: String?): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        return try {
            val ua = java.net.URI(a)
            val ub = java.net.URI(b)
            val pa = (ua.path ?: "/").trimEnd('/').ifEmpty { "/" }
            val pb = (ub.path ?: "/").trimEnd('/').ifEmpty { "/" }
            pa.equals(pb, ignoreCase = true)
        } catch (_: Exception) {
            a.trimEnd('/').equals(b.trimEnd('/'), ignoreCase = true)
        }
    }

    private fun handleCatalogEvent(event: CatalogEvent) {
        when (event) {
            is CatalogEvent.Listing -> Unit
            is CatalogEvent.EmbeddedPage -> {
                val isPreloading = favoritePreloadInFlightUrl == event.station.pageUrl
                val isActiveUserStation = resolvingStation?.pageUrl == event.station.pageUrl
                if (!isPreloading && !isActiveUserStation) return

                val view = favoritePreloadViews[event.station.sourceId]
                    ?: sourceCatalogViews[event.station.sourceId]
                if (view == null) {
                    if (isActiveUserStation) {
                        resolvingStation = null
                        resolvingCurrentUrl = null
                    }
                    catalogStatus = "Could not open the station embedded player."
                } else {
                    if (isPreloading) {
                        favoritePreloadInFlightCurrentUrl = event.pageUrl
                        Log.i("RadioPlayback", "Following embedded player while preloading ${event.station.title}")
                    }
                    if (isActiveUserStation) {
                        resolvingCurrentUrl = event.pageUrl
                        catalogStatus = "Inspecting embedded player for ${event.station.title}â¦"
                    }
                    WebCatalog.resolveEmbeddedPage(view, event.station, event.pageUrl)
                }
            }
            is CatalogEvent.StreamReady -> {
                val station = event.station
                if (favoritePreloadInFlightUrl == station.pageUrl) {
                    preloadedFavoriteStreams[station.pageUrl] = event.streamUrls.distinct()
                    Log.i("RadioPlayback", "Preloaded ${event.streamUrls.size} candidate(s) for ${station.title}")
                    favoritePreloadInFlightUrl = null
                    favoritePreloadInFlightCurrentUrl = null
                    if (resolvingStation?.pageUrl != station.pageUrl) {
                        startNextFavoritePreload()
                        return
                    }
                }
                if (resolvingStation?.pageUrl != station.pageUrl) return
                resolvingStation = null
                resolvingCurrentUrl = null
                catalogStatus = ""
                activeFavoritePageUrl = station.pageUrl
                resolvedStreamCandidates = event.streamUrls.distinct()
                resolvedStreamCandidateIndex = 0
                Log.i("RadioPlayback", "Station ${station.title}: ${resolvedStreamCandidates.size} candidate stream URL(s)")
                val firstCandidate = resolvedStreamCandidates.firstOrNull()
                if (firstCandidate != null) {
                    playAuthorizedStream(
                        title = station.title,
                        url = firstCandidate,
                        saveFavorite = false,
                        artworkUrl = station.artworkUrl,
                        region = "",
                        language = "",
                        genre = "directory-stream:${station.sourceId}",
                        allowHttpStream = true
                    )
                } else {
                    lastFailedWebStation = station
                    stationTitle = station.title
                    playingArtworkUrl = station.artworkUrl
                    liveTrackTitle = ""
                    streamFailed = true
                    isBuffering = false
                    isPlaying = false
                    catalogStatus = "No usable stream candidates were found."
                }
                sourceCatalogViews[station.sourceId]?.let(WebCatalog::stopMedia)
            }
            is CatalogEvent.Failed -> {
                if (favoritePreloadInFlightUrl == event.url || favoritePreloadInFlightCurrentUrl == event.url) {
                    val requestedByUser = resolvingStation?.pageUrl == favoritePreloadInFlightUrl
                    Log.w("RadioPlayback", "Favourite preload failed for ${event.url}: ${event.reason}")
                    favoritePreloadInFlightUrl = null
                    favoritePreloadInFlightCurrentUrl = null
                    if (!requestedByUser) {
                        startNextFavoritePreload()
                        return
                    }
                }
                val failedStation = resolvingStation ?: return
                if (event.url.isNotBlank() &&
                    !sameUrlPath(event.url, failedStation.pageUrl) &&
                    !sameUrlPath(event.url, resolvingCurrentUrl)
                ) {
                    return
                }
                resolvingStation = null
                resolvingCurrentUrl = null
                stopOnlineRadioSession()
                lastFailedWebStation = failedStation
                stationTitle = failedStation.title
                playingArtworkUrl = failedStation.artworkUrl
                liveTrackTitle = ""
                streamFailed = true
                isBuffering = false
                isPlaying = false
                playbackMessage = "Could not resolve a playable stream for ${failedStation.title}. " +
                    "The broadcaster may be offline or its player may not expose a compatible stream."
                catalogStatus = event.reason
                startNextFavoritePreload()
                sourceCatalogViews[failedStation.sourceId]?.let(WebCatalog::stopMedia)
            }
        }
    }

    private fun playFavoriteStation(station: NativeStreamStation) {
        activeFavoritePageUrl = station.url
        if (station.genre.startsWith("directory-page:") || station.genre.startsWith("directory:")) {
            val sourceId = station.genre.removePrefix("directory-page:").removePrefix("directory:")
            if (isOnlineRadioFmUrl(station.url)) {
                openDirectoryStation(
                    url = station.url,
                    title = station.title,
                    showNowPlaying = true,
                    artworkUrl = station.artworkUrl
                )
                return
            }
            val cached = preloadedFavoriteStreams[station.url].orEmpty()
            if (cached.isNotEmpty()) {
                resolvedStreamCandidates = cached
                resolvedStreamCandidateIndex = 0
                playAuthorizedStream(
                    title = station.title,
                    url = cached.first(),
                    saveFavorite = false,
                    artworkUrl = station.artworkUrl,
                    region = station.region,
                    language = station.language,
                    genre = "directory-stream:$sourceId",
                    allowHttpStream = true
                )
            } else {
                playWebStation(WebStation(station.title, station.url, station.artworkUrl, sourceId))
            }
        } else {
            playAuthorizedStream(
                title = station.title,
                url = station.url,
                saveFavorite = false,
                artworkUrl = station.artworkUrl,
                region = station.region,
                language = station.language,
                genre = station.genre,
                allowHttpStream = station.genre.startsWith("directory-stream:")
            )
        }
    }

    /** Opens OnlineRadioFM's own player inside the app; no stream scraping or external browser handoff. */
    private fun openDirectoryStation(
        url: String,
        title: String,
        showNowPlaying: Boolean = true,
        artworkUrl: String = ""
    ) {
        if (!isAllowedWebUrl(url)) {
            catalogStatus = "This station page is outside the enabled directory sources."
            return
        }
        // Enforce mutual audio exclusion against native Media3 playback.
        pendingPlayRequest = null
        mediaController?.run {
            playWhenReady = false
            stop()
            clearMediaItems()
        }
        lastMediaItem = null
        lastFailedWebStation = null
        resolvingStation = null
        resolvingCurrentUrl = null
        resolvedStreamCandidates = emptyList()
        resolvedStreamCandidateIndex = 0
        PlaybackStats.clear()

        onlineRadioActive = true
        onlineRadioNowPlaying = showNowPlaying
        onlineRadioMuted = false
        onlineRadioPageUrl = url
        onlineRadioStationTitle = title
        activeFavoritePageUrl = nativeFavorites.firstOrNull { it.url == url }?.url
        stationTitle = if (showNowPlaying) title else ""
        liveTrackTitle = ""
        playingArtworkUrl = artworkUrl
        isPlaying = false
        isBuffering = showNowPlaying
        streamFailed = false
        playbackMessage = "OnlineRadioFM station loaded. Website playback controls the audio."
        catalogStatus = ""
    }

    /**
     * Mutes/unmutes OnlineRadioFM page media, including detached `new Audio(FILE)` / `window.aud`
     * instances tracked in `window.__radioIndiaAudioInstances`.
     */
    private fun toggleOnlineRadioMute() {
        val view = onlineRadioWebView
        if (view == null) {
            playbackMessage = "The OnlineRadioFM page is still loading."
            return
        }
        val mute = !onlineRadioMuted
        onlineRadioMuted = mute
        val js = """
            (function(){
              window.__radioIndiaMuted = $mute;
              var seen = new Set();
              function muteEl(a) {
                if (!a || typeof a !== 'object' || !('muted' in a) || seen.has(a)) return;
                seen.add(a);
                try { a.muted = window.__radioIndiaMuted; } catch(e) {}
              }
              if (Array.isArray(window.__radioIndiaAudioInstances)) {
                window.__radioIndiaAudioInstances.forEach(muteEl);
              }
              if (window.aud) {
                muteEl(window.aud);
              }
              function apply(doc) {
                try {
                  doc.querySelectorAll('audio,video').forEach(muteEl);
                  doc.querySelectorAll('iframe').forEach(function(frame) {
                    try { if (frame.contentDocument) apply(frame.contentDocument); } catch(e) {}
                  });
                } catch(e) {}
              }
              apply(document);
              return seen.size;
            })()
        """.trimIndent()
        view.evaluateJavascript(js) { result ->
            val count = result?.trim('"')?.toIntOrNull() ?: 0
            playbackMessage = when {
                mute && count > 0 -> "OnlineRadioFM is playing muted."
                !mute && count > 0 -> "OnlineRadioFM website audio is unmuted."
                mute -> "Mute requested. The site's cross-origin embedded player may not expose audio controls."
                else -> "Unmute requested. Use the website player if its embedded audio remains muted."
            }
        }
    }

    private fun saveWebFavorite(station: WebStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            val existing = stationDao.findByUrl(station.pageUrl)
            if (existing?.isFavorite == true) {
                stationDao.upsert(existing.copy(isFavorite = false))
                stationDao.deleteIfUnused(station.pageUrl)
            } else {
                stationDao.upsert(
                    StationEntity(
                        url = station.pageUrl,
                        title = station.title,
                        artworkUrl = station.artworkUrl,
                        isFavorite = true,
                        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                        region = existing?.region.orEmpty(),
                        language = existing?.language.orEmpty(),
                        genre = "directory-page:${station.sourceId}"
                    )
                )
            }
            loadNativeStations()
        }
    }

    private fun playWebStation(station: WebStation) {
        lastFailedWebStation = null
        if (isOnlineRadioFmUrl(station.pageUrl)) {
            openDirectoryStation(
                url = station.pageUrl,
                title = station.title,
                showNowPlaying = true,
                artworkUrl = station.artworkUrl
            )
            return
        }
        activeFavoritePageUrl = station.pageUrl.takeIf { nativeFavorites.any { saved -> saved.url == it } }
        val cached = preloadedFavoriteStreams[station.pageUrl].orEmpty()
        if (cached.isNotEmpty()) {
            resolvedStreamCandidates = cached
            resolvedStreamCandidateIndex = 0
            playAuthorizedStream(
                title = station.title,
                url = cached.first(),
                saveFavorite = false,
                artworkUrl = station.artworkUrl,
                genre = "directory-stream:${station.sourceId}",
                allowHttpStream = true
            )
            return
        }
        val view = sourceWebView(station.sourceId)
        if (view == null) {
            catalogStatus = "Enable this station source in Settings to resolve it."
            return
        }
        resolvingStation = station
        resolvingCurrentUrl = station.pageUrl
        catalogStatus = "Resolving ${station.title}â¦"
        if (favoritePreloadInFlightUrl == station.pageUrl) return
        WebCatalog.resolveStation(view, station)
    }

    private fun removeFavorite(item: SavedStation) {
        favorites = favorites.filterNot { it.url == item.url }
        writeFavorites()
    }

    private fun readFavorites(): List<SavedStation> = try {
        val a = JSONArray(prefs.getString("favorites", "[]"))
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            SavedStation(o.getString("title"), o.getString("url"))
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun writeFavorites() {
        val a = JSONArray()
        favorites.forEach { a.put(JSONObject().put("title", it.title).put("url", it.url)) }
        prefs.edit { putString("favorites", a.toString()) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("activeSource", activeSourceId)
        outState.putString("currentUrl", webCatalogUrl.ifBlank { currentPage })
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        cancelSleepTimer()
        mediaController = null
        onlineRadioWebView?.let {
            WebCatalog.stopMedia(it)
            it.destroy()
        }
        onlineRadioWebView = null
        rebuildSourceCatalogViews()
        favoritePreloadViews.values.forEach {
            WebCatalog.release(it)
            it.destroy()
        }
        favoritePreloadViews.clear()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioIndiaApp(
    tab: AppTab,
    nowPlaying: NowPlayingUiState,
    catalogState: CatalogUiState,
    favorites: List<SavedStation>,
    sources: List<WebSource>,
    onSaveSources: (List<WebSource>) -> Unit,
    onOpenSource: (WebSource) -> Unit,
    onAddStream: (String, String, String, String, String, String, Boolean) -> Unit,
    nativeFavorites: List<NativeStreamStation>,
    recentStreams: List<NativeStreamStation>,
    onRemoveNativeFavorite: (NativeStreamStation) -> Unit,
    onPlayNativeFavorite: (NativeStreamStation) -> Unit,
    discoverStations: List<NativeStreamStation>,
    discoverQuery: String,
    onDiscoverQuery: (String) -> Unit,
    discoverRegion: String,
    onDiscoverRegion: (String) -> Unit,
    discoverLanguage: String,
    onDiscoverLanguage: (String) -> Unit,
    discoverGenre: String,
    onDiscoverGenre: (String) -> Unit,
    discoverSort: String,
    onDiscoverSort: (String) -> Unit,
    selectionMode: Boolean,
    selectedUrls: Set<String>,
    onToggleSelected: (NativeStreamStation) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onExitSelection: () -> Unit,
    onEditStation: (original: NativeStreamStation, updated: NativeStreamStation) -> Unit,
    onDeleteStation: (NativeStreamStation) -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleStationFavorite: (NativeStreamStation) -> Unit,
    onImportStations: () -> Unit,
    onExportStations: () -> Unit,
    onPlayDiscover: (NativeStreamStation) -> Unit,
    resumeStation: NativeStreamStation?,
    onPlayResume: (NativeStreamStation) -> Unit,
    onRetryStream: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    eqEnabled: Boolean,
    eqPresetIndex: Int,
    eqBandLevels: List<Int>,
    onOpenEqualizer: () -> Unit,
    onToggleEqualizer: (Boolean) -> Unit,
    onSelectEqualizerPreset: (Int) -> Unit,
    onEqualizerBandLevel: (Int, Int) -> Unit,
    bassBoostLevel: Int,
    stereoWidthLevel: Int,
    loudnessBoostLevel: Int,
    onBassBoost: (Int) -> Unit,
    onStereoWidth: (Int) -> Unit,
    onLoudnessBoost: (Int) -> Unit,
    onTogglePlayback: () -> Unit,
    onToggleOnlineRadioMute: () -> Unit,
    onStopPlayback: () -> Unit,
    onPreviousFavorite: () -> Unit,
    onNextFavorite: () -> Unit,
    onTab: (AppTab) -> Unit,
    onOpen: (String) -> Unit,
    onOpenRegion: (String) -> Unit,
    onRemoveFavorite: (SavedStation) -> Unit,
    onWebCatalogQuery: (String) -> Unit,
    onSelectSourceFilter: (String) -> Unit,
    onRefreshCatalog: () -> Unit,
    onPlayWebStation: (WebStation) -> Unit,
    onSaveWebFavorite: (WebStation) -> Unit,
    onCloseCatalog: () -> Unit,
    onlineRadioPageUrl: String,
    onlineRadioStationTitle: String,
    onlineRadioMuted: Boolean,
    onOnlineRadioViewCreated: (WebView) -> Unit,
    onOnlineRadioTitleChanged: (String) -> Unit,
    onOnlineRadioPlaybackStateChanged: (String) -> Unit
) {
    var regionSearch by remember { mutableStateOf("") }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showExpandedPlayer by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<NativeStreamStation?>(null) }
    var deleteTarget by remember { mutableStateOf<NativeStreamStation?>(null) }
    var bulkDeleteTarget by remember { mutableStateOf(false) }

    if (selectionMode && !catalogState.open && tab == AppTab.DISCOVER) {
        BackHandler(onBack = onExitSelection)
    }
    if (catalogState.open) {
        BackHandler(onBack = onCloseCatalog)
    }

    val onPrimaryAction: () -> Unit = {
        when {
            nowPlaying.isResolving -> Unit
            nowPlaying.mode == PlaybackMode.ONLINE_RADIO_FM -> onToggleOnlineRadioMute()
            nowPlaying.streamFailed -> onRetryStream()
            else -> onTogglePlayback()
        }
    }

    val (topTitle, topSubtitle) = if (catalogState.open) {
        catalogState.pageTitle.ifBlank { "Live stations" } to
            catalogState.sourceLabel.ifBlank { "Radio directories" }
    } else {
        when (tab) {
            AppTab.LISTEN -> "Radio India" to "Live broadcast receiver"
            AppTab.DISCOVER -> "Discover" to "Station catalogue"
            AppTab.REGIONS -> "Regions" to "Browse across India"
            AppTab.FAVOURITES -> "Favourites" to "Pinned & recent"
            AppTab.FM_RADIO -> "FM Radio" to "Device tuner status"
        }
    }

    val navItems = listOf(
        AppTab.LISTEN to Icons.Rounded.GraphicEq,
        AppTab.DISCOVER to Icons.Rounded.Explore,
        AppTab.REGIONS to Icons.Rounded.Public,
        AppTab.FAVOURITES to Icons.Rounded.Bookmarks,
        AppTab.FM_RADIO to Icons.Rounded.SettingsInputAntenna
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = topTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = topSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Directory sources"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (nowPlaying.isVisible) {
                    NowPlayingBar(
                        state = nowPlaying,
                        hasFavorites = nativeFavorites.isNotEmpty(),
                        onOpenPlayer = { showExpandedPlayer = true },
                        onPreviousFavorite = onPreviousFavorite,
                        onPrimaryAction = onPrimaryAction,
                        onOpenEqualizer = {
                            onOpenEqualizer()
                            showEqualizer = true
                        },
                        onOpenSleepTimer = { showSleepDialog = true },
                        onStopPlayback = onStopPlayback
                    )
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    navItems.forEach { (itemTab, icon) ->
                        NavigationBarItem(
                            selected = tab == itemTab,
                            onClick = { onTab(itemTab) },
                            icon = { Icon(icon, contentDescription = itemTab.label) },
                            label = {
                                Text(
                                    text = itemTab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (catalogState.open) {
                WebsiteCatalogScreen(
                    modifier = Modifier.padding(padding),
                    sourceLabel = catalogState.sourceLabel,
                    pageTitle = catalogState.pageTitle,
                    stations = catalogState.stations,
                    loading = catalogState.loading,
                    resolvingStation = catalogState.resolvingStation,
                    statusMessage = catalogState.statusMessage,
                    query = catalogState.query,
                    onQuery = onWebCatalogQuery,
                    onRefresh = onRefreshCatalog,
                    onPlay = onPlayWebStation,
                    onSaveFavorite = onSaveWebFavorite,
                    favoriteUrls = nativeFavorites
                        .filter { it.genre.startsWith("directory-page:") }
                        .map { it.url }
                        .toSet(),
                    onBack = onCloseCatalog,
                    sources = sources,
                    selectedSourceFilter = catalogState.selectedSourceFilter,
                    onSelectSourceFilter = onSelectSourceFilter
                )
            } else {
                when (tab) {
                    AppTab.DISCOVER -> DiscoverScreen(
                        modifier = Modifier.padding(padding),
                        stations = discoverStations,
                        query = discoverQuery,
                        onQuery = onDiscoverQuery,
                        regionFilter = discoverRegion,
                        onRegionFilter = onDiscoverRegion,
                        languageFilter = discoverLanguage,
                        onLanguageFilter = onDiscoverLanguage,
                        genreFilter = discoverGenre,
                        onGenreFilter = onDiscoverGenre,
                        sortOrder = discoverSort,
                        onSortOrder = onDiscoverSort,
                        selectionMode = selectionMode,
                        selectedUrls = selectedUrls,
                        onToggleSelected = onToggleSelected,
                        onSelectAll = onSelectAll,
                        onClearSelection = onClearSelection,
                        onExitSelection = onExitSelection,
                        onPlay = onPlayDiscover,
                        onToggleFavorite = onToggleStationFavorite,
                        onEdit = { editTarget = it },
                        onDelete = { deleteTarget = it },
                        onDeleteSelected = { bulkDeleteTarget = true },
                        onImport = onImportStations,
                        onExport = onExportStations
                    )
                    AppTab.REGIONS -> RegionsScreen(
                        modifier = Modifier.padding(padding),
                        search = regionSearch,
                        onSearch = { regionSearch = it },
                        onOpen = onOpenRegion
                    )
                    AppTab.FAVOURITES -> FavoritesScreen(
                        modifier = Modifier.padding(padding),
                        favorites = favorites,
                        nativeFavorites = nativeFavorites,
                        recentStreams = recentStreams,
                        onOpen = onOpen,
                        onRemove = onRemoveFavorite,
                        onPlayNative = onPlayNativeFavorite,
                        onRemoveNative = onRemoveNativeFavorite,
                        onEditNative = { editTarget = it }
                    )
                    AppTab.FM_RADIO -> FmRadioScreen(modifier = Modifier.padding(padding))
                    AppTab.LISTEN -> ListenScreen(
                        modifier = Modifier.padding(padding),
                        sources = sources,
                        onOpenSource = onOpenSource,
                        resumeStation = resumeStation,
                        onPlayResume = onPlayResume,
                        playbackMessage = nowPlaying.playbackMessage,
                        nativeFavorites = nativeFavorites,
                        onPlayNativeFavorite = onPlayNativeFavorite,
                        onOpenRegions = { onTab(AppTab.REGIONS) },
                        onAddStream = onAddStream
                    )
                }
            }

            // Keep the OnlineRadioFM site alive in an attached, invisible WebView.
            OnlineRadioPlayerScreen(
                modifier = Modifier.size(1.dp),
                stationTitle = onlineRadioStationTitle,
                pageUrl = onlineRadioPageUrl,
                muted = onlineRadioMuted,
                onWebViewCreated = onOnlineRadioViewCreated,
                onTitleChanged = onOnlineRadioTitleChanged,
                onPlaybackStateChanged = onOnlineRadioPlaybackStateChanged
            )
        }
    }

    if (showSettings) {
        DirectorySourcesDialog(
            sources = sources,
            onSaveSources = onSaveSources,
            onDismiss = { showSettings = false }
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            sleepTimerActive = nowPlaying.sleepTimerActive,
            onStartSleepTimer = onStartSleepTimer,
            onCancelSleepTimer = onCancelSleepTimer,
            onDismiss = { showSleepDialog = false }
        )
    }

    if (showExpandedPlayer && nowPlaying.isVisible) {
        ExpandedPlayerSheet(
            state = nowPlaying,
            hasFavorites = nativeFavorites.isNotEmpty(),
            onDismiss = { showExpandedPlayer = false },
            onPreviousFavorite = onPreviousFavorite,
            onPrimaryAction = onPrimaryAction,
            onNextFavorite = onNextFavorite,
            onOpenEqualizer = {
                onOpenEqualizer()
                showEqualizer = true
            },
            onOpenSleepTimer = { showSleepDialog = true },
            onStopPlayback = {
                onStopPlayback()
                showExpandedPlayer = false
            }
        )
    }

    if (showEqualizer) {
        EqualizerDialog(
            enabled = eqEnabled,
            presetIndex = eqPresetIndex,
            bandLevels = eqBandLevels,
            bassBoost = bassBoostLevel,
            stereoWidth = stereoWidthLevel,
            loudnessBoost = loudnessBoostLevel,
            onToggle = onToggleEqualizer,
            onSelectPreset = onSelectEqualizerPreset,
            onBandLevel = onEqualizerBandLevel,
            onBassBoost = onBassBoost,
            onStereoWidth = onStereoWidth,
            onLoudnessBoost = onLoudnessBoost,
            onDismiss = { showEqualizer = false }
        )
    }

    editTarget?.let { target ->
        EditStationDialog(
            station = target,
            onDismiss = { editTarget = null },
            onSave = { updated -> onEditStation(target, updated) },
            onDelete = { deleteTarget = target }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete station") },
            text = {
                Text("Remove \"${target.title}\" from your catalogue? This also clears its favourite flag and listening history.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        onDeleteStation(target)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (bulkDeleteTarget) {
        AlertDialog(
            onDismissRequest = { bulkDeleteTarget = false },
            title = { Text("Delete selected stations") },
            text = {
                Text("Remove the ${selectedUrls.size} selected stations from your catalogue? This also clears their favourite flags and listening history.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        bulkDeleteTarget = false
                        onDeleteSelected()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { bulkDeleteTarget = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}




app/src/main/java/in/radioindia/smartplayer/OnlineRadioPlayerScreen.kt
package `in`.radioindia.smartplayer

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Keeps OnlineRadioFM loaded in an invisible in-app WebView.
 *
 * The page owns its playback; no stream URLs are extracted. Top-level
 * navigation is restricted to OnlineRadioFM so links cannot launch an
 * external browser. The attached WebView remains composed while native
 * app screens are displayed.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OnlineRadioPlayerScreen(
    modifier: Modifier = Modifier,
    stationTitle: String,
    pageUrl: String,
    muted: Boolean,
    onWebViewCreated: (WebView) -> Unit,
    onTitleChanged: (String) -> Unit,
    onPlaybackStateChanged: (String) -> Unit
) {
    val currentMuted by rememberUpdatedState(muted)

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                visibility = android.view.View.INVISIBLE
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        if (newProgress >= 10 && isHttpUrl(view?.url)) {
                            view?.evaluateJavascript(buildMediaObserverScript(currentMuted), null)
                        }
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        if (!title.isNullOrBlank()) onTitleChanged(title)
                    }

                    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                        val prefix = "__RADIO_INDIA_MEDIA__:"
                        val text = message.message()
                        if (text.startsWith(prefix)) {
                            onPlaybackStateChanged(text.removePrefix(prefix))
                            return true
                        }
                        return super.onConsoleMessage(message)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (isHttpUrl(url)) {
                            view?.evaluateJavascript(buildMediaObserverScript(currentMuted), null)
                        }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        if (request == null) return true
                        if (!request.isForMainFrame) return false
                        val host = request.url.host.orEmpty()
                        // Returning true blocks external top-level navigation;
                        // same-site station navigation stays inside this WebView.
                        return !host.equals("onlineradiofm.in", true) &&
                            !host.equals("www.onlineradiofm.in", true)
                    }
                }
                tag = ""
                onWebViewCreated(this)
                if (pageUrl.isNotBlank()) {
                    tag = pageUrl
                    loadUrl(pageUrl)
                }
            }
        },
        update = { view ->
            view.visibility = android.view.View.INVISIBLE
            if (pageUrl.isBlank()) {
                view.tag = ""
            } else {
                if (view.tag != pageUrl) {
                    view.tag = pageUrl
                    view.loadUrl(pageUrl)
                }
                if (isHttpUrl(view.url)) {
                    view.evaluateJavascript("window.__radioIndiaMuted = $muted;", null)
                }
            }
            onWebViewCreated(view)
        }
    )
}

private fun isHttpUrl(url: String?): Boolean =
    !url.isNullOrBlank() &&
        !url.equals("about:blank", ignoreCase = true) &&
        (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true))

private fun buildMediaObserverScript(muted: Boolean): String =
    "(function(){" +
        "window.__radioIndiaMuted=$muted;" +
        "window.__radioIndiaAudioInstances=window.__radioIndiaAudioInstances||[];" +
        "function report(s){console.log('__RADIO_INDIA_MEDIA__:'+s);}" +
        "function emitState(a){if(!a)return;if(a.error){report('error');return;}if(a.paused){report('paused');return;}report(a.readyState<3?'buffering':'playing');}" +
        "function attach(a){" +
        "if(!a||typeof a.addEventListener!=='function')return;" +
        "if(window.__radioIndiaAudioInstances.indexOf(a)===-1)window.__radioIndiaAudioInstances.push(a);" +
        "a.muted=window.__radioIndiaMuted===true;" +
        "if(a.__radioIndiaObserved)return;" +
        "a.__radioIndiaObserved=true;" +
        "a.addEventListener('play',function(){report('playing');});" +
        "a.addEventListener('playing',function(){report('playing');});" +
        "a.addEventListener('pause',function(){report('paused');});" +
        "a.addEventListener('volumechange',function(){report(a.muted?'muted':'unmuted');});" +
        "a.addEventListener('waiting',function(){report('buffering');});" +
        "a.addEventListener('stalled',function(){report('buffering');});" +
        "a.addEventListener('ended',function(){report('paused');});" +
        "a.addEventListener('error',function(){report('error');});" +
        "emitState(a);" +
        "}" +
        "if(!window.__radioIndiaAudioHooked){" +
        "window.__radioIndiaAudioHooked=true;" +
        "var OrigAudio=window.Audio;" +
        "if(typeof OrigAudio==='function'){" +
        "window.Audio=function(src){var el=arguments.length?new OrigAudio(src):new OrigAudio();attach(el);return el;};" +
        "window.Audio.prototype=OrigAudio.prototype;" +
        "}" +
        "if(typeof HTMLMediaElement!=='undefined'&&HTMLMediaElement.prototype&&HTMLMediaElement.prototype.play){" +
        "var origPlay=HTMLMediaElement.prototype.play;" +
        "HTMLMediaElement.prototype.play=function(){attach(this);return origPlay.apply(this,arguments);};" +
        "}" +
        "}" +
        "if(window.aud&&typeof window.aud.addEventListener==='function')attach(window.aud);" +
        "document.querySelectorAll('audio,video').forEach(attach);" +
        "if(!window.__radioIndiaDomObserved&&document.documentElement){" +
        "window.__radioIndiaDomObserved=true;" +
        "new MutationObserver(function(rs){rs.forEach(function(r){r.addedNodes.forEach(function(n){" +
        "if(n.nodeType!==1)return;" +
        "if(n.matches&&n.matches('audio,video'))attach(n);" +
        "if(n.querySelectorAll)n.querySelectorAll('audio,video').forEach(attach);" +
        "});});}).observe(document.documentElement,{childList:true,subtree:true});" +
        "}" +
        "})()"




app/src/main/java/in/radioindia/smartplayer/PlayerContracts.kt
package `in`.radioindia.smartplayer

enum class AppTab(val route: String, val label: String) {
    LISTEN("Listen", "Listen"),
    DISCOVER("Discover", "Discover"),
    REGIONS("Regions", "Regions"),
    FAVOURITES("Favourites", "Favourites"),
    FM_RADIO("FM Radio", "FM Radio")
}

enum class PlaybackMode {
    NONE,
    NATIVE_MEDIA3,
    ONLINE_RADIO_FM
}

data class NowPlayingUiState(
    val mode: PlaybackMode = PlaybackMode.NONE,
    val stationTitle: String = "",
    val liveTrackTitle: String = "",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isResolving: Boolean = false,
    val resolvingTitle: String = "",
    val streamFailed: Boolean = false,
    val onlineRadioMuted: Boolean = false,
    val streamInfo: String? = null,
    val sleepTimerActive: Boolean = false,
    val playbackMessage: String = ""
) {
    val displayTitle: String
        get() = when {
            isResolving && resolvingTitle.isNotBlank() -> resolvingTitle
            stationTitle.isNotBlank() -> stationTitle
            else -> ""
        }

    val isVisible: Boolean
        get() = displayTitle.isNotBlank() || mode == PlaybackMode.ONLINE_RADIO_FM
}

enum class CatalogBrowseMode {
    REGION,
    SINGLE_SOURCE
}

data class CatalogUiState(
    val open: Boolean = false,
    val browseMode: CatalogBrowseMode = CatalogBrowseMode.REGION,
    val sourceLabel: String = "",
    val pageTitle: String = "",
    val currentUrl: String = "",
    val currentRegionPath: String = "/",
    val stations: List<WebStation> = emptyList(),
    val loading: Boolean = false,
    val query: String = "",
    val selectedSourceFilter: String = "",
    val resolvingStation: WebStation? = null,
    val statusMessage: String = ""
)




app/src/main/java/in/radioindia/smartplayer/RadioPlaybackService.kt
package `in`.radioindia.smartplayer

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Owns the audio engine and media session outside the Activity.
 * Media3 manages the ongoing playback notification and system transport controls.
 *
 * v2.7 playback hardening:
 * - Media audio attributes with automatic audio-focus handling (ducking/pause
 *   against other apps' media, e.g. calls and navigation prompts).
 * - setHandleAudioBecomingNoisy: pause when headphones disconnect or the
 *   audio route changes to an output the user did not choose.
 * - Network wake mode: the player holds a partial wake lock while buffering
 *   so live streams keep filling the buffer with the screen off.
 * - onTaskRemoved: the service stops itself when the app task is swiped away
 *   and nothing is playing, instead of leaving an idle session around.
 *
 * v2.8:
 * - The player is built around a pre-generated audio session id so audio
 *   effects can attach before playback starts; the equalizer hangs off it.
 * - The player's current audio Format is published to PlaybackStats so the
 *   mini-player can show the live stream's codec, sample rate and bitrate.
 *
 * v2.9:
 * - Bass boost, stereo widening and the loudness boost attach to the same
 *   audio session right behind the equalizer, and re-apply their stored
 *   strengths before playback so the sound matches what the user configured.
 */
@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        // v2.8: a stable audio session id the equalizer can attach to.
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val audioSessionId = audioManager?.generateAudioSessionId() ?: AudioManager.ERROR
        // Some broadcaster endpoints reject ExoPlayer's default user agent or
        // redirect HTTPS pages to HTTP audio endpoints. Use a browser-like UA,
        // follow cross-protocol redirects, and keep sensible connection timeouts.
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
        val mediaSourceFactory = DefaultMediaSourceFactory(
            DefaultDataSource.Factory(this, httpFactory)
        )
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        val effectiveSessionId = if (audioSessionId != AudioManager.ERROR && audioSessionId > 0) {
            player.setAudioSessionId(audioSessionId)
            audioSessionId
        } else {
            player.audioSessionId
        }
        val prefs = getSharedPreferences("radioindia_player", MODE_PRIVATE)
        if (effectiveSessionId > 0) {
            EqualizerManager.attach(effectiveSessionId, prefs)
            // v2.9: bass boost / stereo widening / loudness on the same session.
            AudioEffectsManager.attach(effectiveSessionId, prefs)
        }
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    PlaybackStats.clear()
                } else {
                    publishAudioFormat(player)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    PlaybackStats.clear()
                } else {
                    publishAudioFormat(player)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                publishAudioFormat(player)
            }
        })
        mediaSession = MediaSession.Builder(this, player).build()
    }

    /** v2.8: pushes the live stream's audio format to the UI readout. */
    private fun publishAudioFormat(player: ExoPlayer) {
        PlaybackStats.update(
            runCatching { player.audioFormat }.getOrNull()
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        EqualizerManager.release()
        AudioEffectsManager.release()
        PlaybackStats.clear()
        super.onDestroy()
    }
}




app/src/main/java/in/radioindia/smartplayer/SourceRegistry.kt
package `in`.radioindia.smartplayer

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

data class WebSource(
    val id: String,
    val label: String,
    val home: String,
    val hosts: List<String>,
    val enabled: Boolean = true,
    val custom: Boolean = false
)

object SourceRegistry {
    private const val KEY = "directory_sources_v1"

    val DEFAULT_SOURCES: List<WebSource> = listOf(
        WebSource("radioindia", "RadioIndia.in", "https://www.radioindia.in", listOf("www.radioindia.in", "radioindia.in")),
        WebSource("radiosindia", "RadiosIndia.com", "https://radiosindia.com", listOf("radiosindia.com", "www.radiosindia.com")),
        WebSource("onlineradiofm", "OnlineRadioFM.in", "https://onlineradiofm.in/stations", listOf("onlineradiofm.in", "www.onlineradiofm.in"))
    )

    fun load(prefs: SharedPreferences, builtIns: List<WebSource> = DEFAULT_SOURCES): List<WebSource> {
        val saved = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrNull()
            ?: return builtIns
        if (saved.length() == 0) return builtIns
        val byId = (0 until saved.length()).mapNotNull { i ->
            val item = saved.optJSONObject(i) ?: return@mapNotNull null
            val id = item.optString("id")
            val home = item.optString("home")
            val label = item.optString("label")
            val uri = parseHttpsUri(home) ?: return@mapNotNull null
            val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (id.isBlank() || label.isBlank()) return@mapNotNull null
            val hosts = item.optJSONArray("hosts")?.let { a ->
                (0 until a.length()).map { a.optString(it).lowercase() }.filter { it.isNotBlank() }
            }.orEmpty().ifEmpty { listOf(host) }
            WebSource(id, label, home, hosts, item.optBoolean("enabled", true), item.optBoolean("custom", false))
        }.associateBy { it.id }
        return builtIns.map { source ->
            byId[source.id]?.copy(custom = false, home = source.home, hosts = source.hosts)
                ?: source
        } + byId.values.filter { it.custom && builtIns.none { base -> base.id == it.id } }
    }

    fun save(prefs: SharedPreferences, sources: List<WebSource>) {
        val array = JSONArray()
        sources.forEach { source ->
            array.put(JSONObject()
                .put("id", source.id)
                .put("label", source.label)
                .put("home", source.home)
                .put("enabled", source.enabled)
                .put("custom", source.custom)
                .put("hosts", JSONArray(source.hosts)))
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    fun addHttpsSource(sources: List<WebSource>, label: String, rawUrl: String): List<WebSource>? {
        val uri = parseHttpsUri(rawUrl.trim()) ?: return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        if (uri.userInfo != null) return null
        val cleanPath = uri.path?.takeIf { it.isNotBlank() && it != "/" }.orEmpty()
        val cleanUrl = "https://$host$cleanPath"
        if (sources.any { source -> source.hosts.any { it.equals(host, true) } }) return null
        val id = "custom_" + host.replace(Regex("[^a-z0-9]+"), "_")
        if (sources.any { it.id == id }) return null
        return sources + WebSource(id, label.trim().ifBlank { host }, cleanUrl, listOf(host), true, true)
    }

    fun regionUrlFor(source: WebSource, regionPath: String): String {
        val normalizedPath = regionPath.trim().trimEnd('/').ifEmpty { "/" }
        val path = if (normalizedPath.startsWith("/")) normalizedPath else "/$normalizedPath"
        return when {
            source.id == "onlineradiofm" -> when (path) {
                "/" -> "https://onlineradiofm.in/stations"
                "/radio/national-capital-territory-of-delhi", "/radio/delhi" -> "https://onlineradiofm.in/delhi"
                "/radio/odisha" -> "https://onlineradiofm.in/odisha-orissa"
                else -> {
                    val slug = path.removePrefix("/radio/").trim('/')
                    if (slug.isBlank()) "https://onlineradiofm.in/stations"
                    else "https://onlineradiofm.in/$slug"
                }
            }
            source.id == "radiosindia" -> {
                if (path == "/") return source.home.trimEnd('/') + "/"
                val page = when (path) {
                    "/radio/kerala" -> "malayalamradio.html"
                    "/radio/tamil-nadu" -> "tamilradio.html"
                    "/radio/karnataka" -> "kannadaradio.html"
                    "/radio/andhra-pradesh", "/radio/telangana" -> "teluguradio.html"
                    "/radio/punjab" -> "punjabiradio.html"
                    "/radio/gujarat" -> "gujaratiradio.html"
                    "/radio/maharashtra" -> "marathiradio.html"
                    "/radio/west-bengal" -> "banglaradio.html"
                    "/radio/delhi", "/radio/national-capital-territory-of-delhi",
                    "/radio/rajasthan", "/radio/uttar-pradesh" -> "hindiradio.html"
                    else -> ""
                }
                if (page.isBlank()) source.home else source.home.trimEnd('/') + "/" + page
            }
            source.custom -> source.home
            else -> source.home.trimEnd('/') + path
        }
    }

    fun displayLabel(sourceId: String, sources: List<WebSource> = DEFAULT_SOURCES): String {
        sources.firstOrNull { it.id == sourceId }?.label?.takeIf { it.isNotBlank() }?.let { return it }
        return when (sourceId) {
            "radioindia" -> "RadioIndia.in"
            "radiosindia" -> "RadiosIndia.com"
            "onlineradiofm" -> "OnlineRadioFM.in"
            else -> sourceId
        }
    }

    private fun parseHttpsUri(raw: String): URI? = try {
        val uri = URI(raw)
        if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) uri else null
    } catch (_: Exception) {
        null
    }
}




app/src/main/java/in/radioindia/smartplayer/StationCatalog.kt
package `in`.radioindia.smartplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.data.StationEntity
import `in`.radioindia.smartplayer.ui.StudioRadii
import java.net.URI

/**
 * A station in the native catalogue. Station data comes from user-added
 * authorized streams or resolved directory streams.
 */
data class NativeStreamStation(
    val title: String,
    val url: String,
    val artworkUrl: String = "",
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val region: String = "",
    val language: String = "",
    val genre: String = ""
)

/** Maps a database row onto the in-app station model. */
fun StationEntity.toStation(): NativeStreamStation = NativeStreamStation(
    title = title,
    url = url,
    artworkUrl = artworkUrl,
    isFavorite = isFavorite,
    lastPlayedAt = lastPlayedAt,
    region = region,
    language = language,
    genre = genre
)

/** Region options for the station forms and Discover filters. */
val stationRegions = listOf(
    "All India", "Andhra Pradesh", "Assam", "Bihar", "Delhi", "Goa", "Gujarat",
    "Haryana", "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala",
    "Madhya Pradesh", "Maharashtra", "Odisha", "Punjab", "Rajasthan",
    "Tamil Nadu", "Telangana", "Uttar Pradesh", "Uttarakhand", "West Bengal"
)

/** Language options for the station forms and Discover filters. */
val stationLanguages = listOf(
    "Assamese", "Bengali", "Bhojpuri", "English", "Garhwali", "Gujarati",
    "Haryanvi", "Hindi", "Kannada", "Konkani", "Kumaoni", "Maithili",
    "Malayalam", "Marathi", "Odia", "Other", "Pahari", "Punjabi",
    "Rajasthani", "Santali", "Tamil", "Telugu", "Urdu"
)

/** Genre options for the station forms and Discover filters. */
val stationGenres = listOf(
    "Bollywood", "Classical", "Devotional", "Folk", "Music", "News", "Other",
    "Pop", "Rock", "Sports", "Talk", "Youth"
)

private fun isValidHttpsUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    return try {
        val uri = URI(trimmed)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
        false
    }
}

private fun isValidStreamUrl(raw: String, allowHttp: Boolean): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    return try {
        val uri = URI(trimmed)
        val schemeOk = uri.scheme.equals("https", ignoreCase = true) ||
            (allowHttp && uri.scheme.equals("http", ignoreCase = true))
        schemeOk && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
        false
    }
}

/** Read-only dropdown used for region, language and genre selection in forms. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    fieldLabel: String,
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.ifBlank { "Not set" },
            onValueChange = {},
            readOnly = true,
            label = { Text(fieldLabel) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = StudioRadii.pillShape,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Not set") },
                onClick = {
                    onSelected("")
                    expanded = false
                }
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun StationFormFields(
    stationName: String,
    onStationName: (String) -> Unit,
    streamUrl: String,
    onStreamUrl: (String) -> Unit,
    streamUrlError: String?,
    artworkUrl: String,
    onArtworkUrl: (String) -> Unit,
    artworkUrlError: String?,
    region: String,
    onRegion: (String) -> Unit,
    language: String,
    onLanguage: (String) -> Unit,
    genre: String,
    onGenre: (String) -> Unit
) {
    OutlinedTextField(
        value = stationName,
        onValueChange = onStationName,
        label = { Text("Station name") },
        singleLine = true,
        shape = StudioRadii.pillShape,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = streamUrl,
        onValueChange = onStreamUrl,
        label = { Text("Stream URL (HTTPS)") },
        placeholder = { Text("https://stream.example.com/live.aac") },
        isError = streamUrlError != null,
        supportingText = {
            Text(
                text = streamUrlError ?: "Direct HTTPS audio stream URL (.mp3, .aac, .m3u8)",
                style = MaterialTheme.typography.bodySmall
            )
        },
        singleLine = true,
        shape = StudioRadii.pillShape,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = artworkUrl,
        onValueChange = onArtworkUrl,
        label = { Text("Artwork URL (optional HTTPS)") },
        isError = artworkUrlError != null,
        supportingText = artworkUrlError?.let { msg ->
            { Text(text = msg, style = MaterialTheme.typography.bodySmall) }
        },
        singleLine = true,
        shape = StudioRadii.pillShape,
        modifier = Modifier.fillMaxWidth()
    )
    DropdownSelector(
        fieldLabel = "Region",
        options = stationRegions,
        selected = region,
        onSelected = onRegion
    )
    DropdownSelector(
        fieldLabel = "Language",
        options = stationLanguages,
        selected = language,
        onSelected = onLanguage
    )
    DropdownSelector(
        fieldLabel = "Genre",
        options = stationGenres,
        selected = genre,
        onSelected = onGenre
    )
}

/**
 * Add Stream form: station name, HTTPS stream URL, optional HTTPS artwork URL,
 * region, language, genre, and a favourite toggle.
 */
@Composable
fun AddStationDialog(
    onDismiss: () -> Unit,
    onAdd: (
        title: String,
        streamUrl: String,
        artworkUrl: String,
        region: String,
        language: String,
        genre: String,
        favorite: Boolean
    ) -> Unit
) {
    var stationName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var artworkUrl by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var saveToFavorites by remember { mutableStateOf(true) }

    val streamValid = isValidHttpsUrl(streamUrl)
    val streamError = if (streamUrl.isNotBlank() && !streamValid) {
        "Enter a valid https:// stream URL."
    } else {
        null
    }
    val artworkValid = artworkUrl.isBlank() || isValidHttpsUrl(artworkUrl)
    val artworkError = if (artworkUrl.isNotBlank() && !artworkValid) {
        "Artwork URL must use https://."
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioRadii.cardShape,
        title = {
            Text(
                text = "Add an authorized stream",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Enter a direct HTTPS stream URL provided by the broadcaster. Saved stations stay in your local database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StationFormFields(
                    stationName = stationName,
                    onStationName = { stationName = it },
                    streamUrl = streamUrl,
                    onStreamUrl = { streamUrl = it },
                    streamUrlError = streamError,
                    artworkUrl = artworkUrl,
                    onArtworkUrl = { artworkUrl = it },
                    artworkUrlError = artworkError,
                    region = region,
                    onRegion = { region = it },
                    language = language,
                    onLanguage = { language = it },
                    genre = genre,
                    onGenre = { genre = it }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { saveToFavorites = !saveToFavorites }
                ) {
                    Checkbox(
                        checked = saveToFavorites,
                        onCheckedChange = { saveToFavorites = it }
                    )
                    Text(
                        text = "Pin to favourites",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = stationName.isNotBlank() && streamValid && artworkValid,
                onClick = {
                    onAdd(
                        stationName.trim(),
                        streamUrl.trim(),
                        artworkUrl.trim(),
                        region,
                        language,
                        genre,
                        saveToFavorites
                    )
                    onDismiss()
                }
            ) {
                Text("Add and play")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Station management dialog: edit any field of an existing station, or delete
 * it from the database entirely (favourite flag and history included).
 */
@Composable
fun EditStationDialog(
    station: NativeStreamStation,
    onDismiss: () -> Unit,
    onSave: (updated: NativeStreamStation) -> Unit,
    onDelete: () -> Unit
) {
    var stationName by remember(station) { mutableStateOf(station.title) }
    var streamUrl by remember(station) { mutableStateOf(station.url) }
    var artworkUrl by remember(station) { mutableStateOf(station.artworkUrl) }
    var region by remember(station) { mutableStateOf(station.region) }
    var language by remember(station) { mutableStateOf(station.language) }
    var genre by remember(station) { mutableStateOf(station.genre) }

    val allowExistingHttp = station.url.startsWith("http://", ignoreCase = true)
    val streamValid = isValidStreamUrl(streamUrl, allowHttp = allowExistingHttp)
    val streamError = if (streamUrl.isNotBlank() && !streamValid) {
        "Enter a valid https:// stream URL."
    } else if (streamUrl.isNotBlank() && !isValidHttpsUrl(streamUrl)) {
        "HTTPS is recommended for reliable playback."
    } else {
        null
    }
    val artworkValid = artworkUrl.isBlank() || isValidHttpsUrl(artworkUrl)
    val artworkError = if (artworkUrl.isNotBlank() && !artworkValid) {
        "Artwork URL must use https://."
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioRadii.cardShape,
        title = {
            Text(
                text = "Edit station",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StationFormFields(
                    stationName = stationName,
                    onStationName = { stationName = it },
                    streamUrl = streamUrl,
                    onStreamUrl = { streamUrl = it },
                    streamUrlError = streamError,
                    artworkUrl = artworkUrl,
                    onArtworkUrl = { artworkUrl = it },
                    artworkUrlError = artworkError,
                    region = region,
                    onRegion = { region = it },
                    language = language,
                    onLanguage = { language = it },
                    genre = genre,
                    onGenre = { genre = it }
                )
                Text(
                    text = "Favourite status and listening history stay attached. Changing the stream URL moves the station to the new address.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Delete this station",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = stationName.isNotBlank() && streamValid && artworkValid,
                onClick = {
                    onSave(
                        station.copy(
                            title = stationName.trim(),
                            url = streamUrl.trim(),
                            artworkUrl = artworkUrl.trim(),
                            region = region,
                            language = language,
                            genre = genre
                        )
                    )
                    onDismiss()
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}




app/src/main/java/in/radioindia/smartplayer/StationTransfer.kt
package `in`.radioindia.smartplayer

import `in`.radioindia.smartplayer.data.StationEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * v2.5 station management: JSON import/export for the native station catalogue.
 *
 * The payload contains only station metadata (title, stream URL, artwork URL,
 * favourite flag, region, language, genre). Listening history (lastPlayedAt)
 * is device-local and never leaves the database, so an import never distorts
 * the receiving device's Discover ordering.
 */
object StationTransfer {

    private const val FORMAT = "radioindia-stations"
    private const val FORMAT_VERSION = 2

    /** A station parsed from an import payload. */
    data class ImportedStation(
        val title: String,
        val url: String,
        val artworkUrl: String,
        val isFavorite: Boolean,
        val region: String,
        val language: String,
        val genre: String
    )

    /** Outcome of parsing an import file: valid stations plus what was skipped. */
    data class ImportResult(
        val stations: List<ImportedStation>,
        val skipped: Int,
        val error: String?
    )

    /** Serializes the whole catalogue for export. */
    fun buildExportPayload(entities: List<StationEntity>): String {
        val stations = JSONArray()
        entities.forEach { entity ->
            stations.put(
                JSONObject()
                    .put("title", entity.title)
                    .put("url", entity.url)
                    .put("artworkUrl", entity.artworkUrl)
                    .put("isFavorite", entity.isFavorite)
                    .put("region", entity.region)
                    .put("language", entity.language)
                    .put("genre", entity.genre)
            )
        }
        return JSONObject()
            .put("app", "in.radioindia.smartplayer")
            .put("format", FORMAT)
            .put("version", FORMAT_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("stationCount", entities.size)
            .put("stations", stations)
            .toString(2)
    }

    /**
     * Parses an imported payload. Non-HTTPS or malformed entries are counted
     * in [skipped] rather than failing the whole import, so one bad row does
     * not block the rest of the file.
     */
    fun parseImportPayload(text: String): ImportResult {
        return try {
            val root = JSONObject(text.trim())
            if (root.optString("format") != FORMAT) {
                return ImportResult(emptyList(), 0, "Not a Radio India station export file.")
            }
            val array = root.optJSONArray("stations") ?: JSONArray()
            val valid = mutableListOf<ImportedStation>()
            var skipped = 0
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: run { skipped++; continue }
                val title = item.optString("title", "").trim()
                val url = item.optString("url", "").trim()
                if (title.isEmpty() || !isHttpsUrl(url)) {
                    skipped++
                    continue
                }
                valid.add(
                    ImportedStation(
                        title = title,
                        url = url,
                        artworkUrl = item.optString("artworkUrl", "").trim().takeIf { isHttpsUrl(it) }.orEmpty(),
                        isFavorite = item.optBoolean("isFavorite", false),
                        region = item.optString("region", "").trim(),
                        language = item.optString("language", "").trim(),
                        genre = item.optString("genre", "").trim()
                    )
                )
            }
            ImportResult(valid, skipped, null)
        } catch (_: org.json.JSONException) {
            ImportResult(emptyList(), 0, "The file is not valid station JSON.")
        } catch (_: Exception) {
            ImportResult(emptyList(), 0, "The file could not be read.")
        }
    }

    private fun isHttpsUrl(value: String): Boolean {
        val uri = android.net.Uri.parse(value)
        return uri.scheme == "https" && !uri.host.isNullOrBlank()
    }
}




app/src/main/java/in/radioindia/smartplayer/WebCatalog.kt
package `in`.radioindia.smartplayer

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * v3.0: the website catalog runs as a hidden, headless extraction engine.
 *
 * The directories (RadioIndia.in / RadiosIndia.com / OnlineRadioFM.in) load
 * in a hidden WebView in the background, a small script harvests station cards
 * (name, artwork, station page URL) from the rendered DOM, and [parseListing]
 * turns that JSON into [WebStation] rows for the native Compose grid.
 */
data class WebStation(
    val title: String,
    val pageUrl: String,
    val artworkUrl: String,
    val sourceId: String
)

/** Extraction result reported to the Activity. */
sealed interface CatalogEvent {
    data class Listing(val stations: List<WebStation>, val pageTitle: String, val url: String) : CatalogEvent
    data class StreamReady(val station: WebStation, val streamUrls: List<String>) : CatalogEvent
    data class EmbeddedPage(val station: WebStation, val pageUrl: String) : CatalogEvent
    data class Failed(val url: String, val reason: String) : CatalogEvent
}

object WebCatalog {

    private const val LISTING_TIMEOUT_MS = 12_000L

    private fun buildListingScript(requestId: Long): String =
        "(function(){var reqId=$requestId,sent=false,collected={};" +
        "var baseUrl=document.baseURI||location.href;" +
        "var pageUrl=location.href.split('#')[0];" +
        "function txt(e){return (e&&e.textContent||'').replace(/\\s+/g,' ').trim()}" +
        "function abs(h){try{return new URL(h,baseUrl).href.split('#')[0]}catch(e){return ''}}" +
        "function isPlaceholder(u){if(!u)return true;if(/^data:image\\//i.test(u))return true;return /\\/load\\.gif(\\?|#|$)/i.test(u)||/placeholder/i.test(u);}" +
        "function pickArt(img){if(!img)return '';var attrs=['data-src','data-lazy-src','data-original','src'];for(var k=0;k<attrs.length;k++){var raw=img.getAttribute(attrs[k])||'';if(!raw)continue;var u=abs(raw);if(u&&!isPlaceholder(u))return u;}return '';}" +
        "var excluded=/^(home|hindi|tamil|malayalam|kannada|punjabi|english|bollywood|akashvani|more radios|more tamil|more air radios|show more|load more|image|about us|help|contact us|all regions|kerala|karnataka|maharashtra|tamil nadu|andhra pradesh|west bengal|delhi)$/i;" +
        "function collect(){var byUrl={},host=(location.hostname||'').toLowerCase();" +
        "var isOnlineRadioFm=/(^|\\.)onlineradiofm\\.in$/.test(host);" +
        "var links=isOnlineRadioFm?document.querySelectorAll('ul.stations a[href], .stations a[href]'):document.querySelectorAll('a[href]');" +
        "if(isOnlineRadioFm&&(!links||links.length===0))links=document.querySelectorAll('a[href]');" +
        "for(var i=0;i<links.length;i++){var a=links[i],u=abs(a.getAttribute('href')||'');if(!u||u===pageUrl)continue;" +
        "var p;try{p=new URL(u)}catch(e){continue}if(p.origin!==location.origin)continue;" +
        "var path=p.pathname.toLowerCase().replace(/\\/$/,'');" +
        "var stationPath;" +
        "if(isOnlineRadioFm){stationPath=/^\\/stations\\/[^/]+$/.test(path);}" +
        "else{var parts=path.split('/').filter(Boolean);stationPath=/\\.html?$/.test(path)||/^\\/radio\\/[^/]+\\/[^/]+/.test(path)||/^\\/stations\\/[^/]+/.test(path)||(parts.length===1&&/^(radio-|[a-z0-9]+-){1,}[a-z0-9]+$/.test(parts[0])&&parts[0].length>7);}" +
        "if(!stationPath)continue;" +
        "var card=a.closest('li,article,[class*=card],[class*=item],[class*=station-item],[class*=radio-item]');" +
        "var img=a.querySelector('img')||(card?card.querySelector('img'):null);" +
        "var art=pickArt(img);" +
        "var name=txt(a)||a.getAttribute('aria-label')||a.getAttribute('title')||'';" +
        "if(!name&&img)name=(img.getAttribute('alt')||img.getAttribute('title')||'').replace(/\\s*logo\\s*$/i,'').trim();" +
        "if(!name&&card){var ch=card.querySelector('h2,h3,h4,[class*=name],[class*=title]');if(ch)name=txt(ch)||ch.getAttribute('title')||'';}" +
        "if(!name){var parent=a;for(var k=0;k<4&&parent;k++,parent=parent.parentElement){var h=parent.querySelector('h2,h3,h4,[class*=name],[class*=title]');if(h){name=txt(h)||h.getAttribute('title')||'';break}}}" +
        "name=name.replace(/\\s+/g,' ').trim();" +
        "if(excluded.test(name)||/^more\\b/i.test(name)||/^image:?$/i.test(name))name='';" +
        "var prev=byUrl[u]||{t:'',u:u,i:''};" +
        "if(name&&!prev.t)prev.t=name;" +
        "if(art&&!prev.i)prev.i=art;" +
        "byUrl[u]=prev;}return Object.keys(byUrl).map(function(k){return byUrl[k]}).filter(function(x){return !!x.t});}" +
        "function scan(){collect().forEach(function(x){var prev=collected[x.u];if(!prev){collected[x.u]=x;}else{if(!prev.t&&x.t)prev.t=x.t;if(!prev.i&&x.i)prev.i=x.i;}});}" +
        "function send(){if(sent)return;scan();sent=true;var out=Object.keys(collected).map(function(k){return collected[k]}).filter(function(x){return !!x.t});AndroidCatalog.onListing(location.href,document.title||'',JSON.stringify(out),reqId);}" +
        "scan();setTimeout(scan,1200);setTimeout(scan,3000);setTimeout(send,5000);" +
        "})()"

    private fun buildStationScript(requestId: Long): String =
        "(function(){var reqId=$requestId;" +
        "function payload(){var el=document.getElementById('radio-streams-json'),ts=document.getElementById('last-update');return {json:el?(el.textContent||''):'',timestamp:ts?(ts.getAttribute('data-timestamp')||ts.textContent||'').trim()};}" +
        "var direct=[],embeds=[],seen={};" +
        "function add(v,list){if(!v)return;try{var u=new URL(v,document.baseURI||location.href).href.split('#')[0];if(!/^https?:/i.test(u)||u===location.href.split('#')[0]||seen[u])return;seen[u]=1;list.push(u)}catch(e){}}" +
        "function isMedia(u){try{var p=new URL(u,document.baseURI||location.href),path=p.pathname.toLowerCase(),q=p.search.toLowerCase();return /\\.(mp3|aac|m3u8|m3u|pls|ogg|opus|wav|mpd)(\\?|$)/i.test(path+q)||/\\/(stream|audio|listen|live|broadcast|hls|playlist|manifest)(\\/|\\.|$)/i.test(path)||/(icecast|shoutcast)/i.test(p.host+path)||/[?&](mount|stream|channel|radio)=/i.test(q);}catch(e){return false;}}" +
        "function scanDom(){document.querySelectorAll('audio,video').forEach(function(e){add(e.currentSrc||e.src||e.getAttribute('data-src'),direct);});" +
        "document.querySelectorAll('audio source,video source,source').forEach(function(e){add(e.src||e.getAttribute('src')||e.getAttribute('data-src'),direct);});" +
        "document.querySelectorAll('iframe[src]').forEach(function(e){var u=e.src||e.getAttribute('src')||'';if(isMedia(u))add(u,direct);else add(u,embeds);});}" +
        "scanDom();var attempts=0;var timer=setInterval(function(){attempts++;scanDom();var p=payload();if((p.json&&p.json.trim().length>2&&p.timestamp)||attempts>=12){clearInterval(timer);AndroidCatalog.onStationPage(p.json,p.timestamp,location.href,JSON.stringify({direct:direct,embeds:embeds}),reqId);}},2000);" +
        "})()"

    private val MAIN: Handler by lazy { Handler(Looper.getMainLooper()) }
    private val background by lazy { Executors.newSingleThreadExecutor() }

    /** The bridge attached to each hidden WebView (keyed by the view itself). */
    private val bridges = HashMap<WebView, CatalogBridge>()

    /**
     * Decrypts one encrypted stream entry exactly as the site's own player
     * does: AES-256-CFB (128-bit segments), key = the page timestamp's
     * characters cyclically repeated to 32 bytes, IV from the entry.
     */
    fun decryptStream(cipherText: String, ivHex: String, timestamp: String): String? {
        if (cipherText.isBlank() || ivHex.isBlank() || timestamp.isBlank()) return null
        return try {
            val keyBytes = ByteArray(32)
            var r = 0
            for (i in 0 until 32) {
                keyBytes[i] = timestamp[r].code.toByte()
                r++
                if (r >= timestamp.length) r = 0
            }
            val iv = hexToBytes(ivHex)
            val ct = decodeBase64(cipherText)
            val cipher = Cipher.getInstance("AES/CFB/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                IvParameterSpec(iv)
            )
            val plain = cipher.doFinal(ct)
            String(plain, Charsets.UTF_8)
                .trim { it.isWhitespace() || it == '\u0000' }
                .takeIf { it.startsWith("http://") || it.startsWith("https://") }
        } catch (_: Exception) {
            null
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = if (hex.length % 2 != 0) "0$hex" else hex
        return ByteArray(clean.length / 2) { i ->
            clean.substring(2 * i, 2 * i + 2).toInt(16).toByte()
        }
    }

    private fun decodeBase64(input: String): ByteArray {
        val clean = input.replace("-", "+").replace("_", "/").filter { !it.isWhitespace() }
        if (clean.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var buffer = 0
        var bitsCollected = 0
        for (ch in clean) {
            if (ch == '=') break
            val value = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '+' -> 62
                '/' -> 63
                else -> throw IllegalArgumentException("Invalid Base64 character: $ch")
            }
            buffer = (buffer shl 6) or value
            bitsCollected += 6
            if (bitsCollected >= 8) {
                bitsCollected -= 8
                out.add(((buffer shr bitsCollected) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    private fun isPlaceholderArtwork(url: String): Boolean {
        if (url.isBlank()) return true
        if (url.startsWith("data:image/", ignoreCase = true)) return true
        return Regex("/load\\.gif(\\?|#|$)", RegexOption.IGNORE_CASE).containsMatchIn(url) ||
            url.contains("placeholder", ignoreCase = true)
    }

    /** Parses harvested DOM JSON into deduplicated [WebStation] rows, merging sibling hits. */
    fun parseListing(json: String, sourceId: String): List<WebStation> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            val merged = LinkedHashMap<String, WebStation>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val title = o.optString("t").trim()
                val href = o.optString("u").trim()
                if (href.isEmpty()) continue
                val rawArt = o.optString("i").trim()
                val art = if (isPlaceholderArtwork(rawArt)) "" else rawArt
                val existing = merged[href]
                if (existing == null) {
                    merged[href] = WebStation(title, href, art, sourceId)
                } else {
                    merged[href] = existing.copy(
                        title = existing.title.ifBlank { title },
                        artworkUrl = existing.artworkUrl.ifBlank { art }
                    )
                }
            }
            merged.values.filter { it.title.isNotBlank() && it.pageUrl.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isHttpUrl(url: String?): Boolean =
        !url.isNullOrBlank() &&
            !url.equals("about:blank", ignoreCase = true) &&
            (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true))

    /**
     * Builds the hidden extraction WebView. Size 1x1, transparent, no
     * media autoplay. [onEvent] receives listing/station events on the
     * main thread; it owns the WebView and decides what to load next.
     */
    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        sourceId: String,
        onEvent: (CatalogEvent) -> Unit,
        allowedHosts: List<String> = sourceHost(sourceId)
    ): WebView {
        val view = WebView(context)
        view.layoutParams = android.view.ViewGroup.LayoutParams(1, 1)
        view.visibility = android.view.View.INVISIBLE
        view.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.loadsImagesAutomatically = true
        // Allow the hidden resolver to initialize broadcaster players; JS mutes media before activation.
        view.settings.mediaPlaybackRequiresUserGesture = false
        val bridge = CatalogBridge(sourceId, onEvent, allowedHosts.toMutableSet())
        bridges[view] = bridge
        view.addJavascriptInterface(bridge, "AndroidCatalog")
        view.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                if (!isHttpUrl(url)) return
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!isHttpUrl(url)) return
                val b = view?.let { bridges[it] } ?: return
                if (b.isStopped()) return
                if (b.hasPendingStation()) {
                    view.evaluateJavascript(buildStationScript(b.currentStationRequestId()), null)
                } else {
                    val reqId = b.ensureListingRequestId(url!!)
                    view.evaluateJavascript(buildListingScript(reqId), null)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame != true) return
                val failedUrl = request.url?.toString()
                if (!isHttpUrl(failedUrl)) return
                val desc = error?.description?.toString().orEmpty()
                if (desc.contains("ERR_ABORTED", ignoreCase = true)) return
                val b = view?.let { bridges[it] } ?: return
                b.failActiveRequest(
                    failedUrl!!,
                    "Could not load page (${desc.ifBlank { "network error" }})."
                )
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame != true) return
                val failedUrl = request.url?.toString()
                if (!isHttpUrl(failedUrl)) return
                val code = errorResponse?.statusCode ?: 0
                if (code < 400) return
                val b = view?.let { bridges[it] } ?: return
                b.failActiveRequest(failedUrl!!, "Directory page returned HTTP $code.")
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?, url: String?
            ): Boolean {
                val hosts = view?.let { bridges[it]?.allowedHosts?.toList() } ?: allowedHosts
                return url?.let { !sameSite(it, hosts) } ?: true
            }
        }
        return view
    }

    /** Built-in fallback host allow-list; Activity supplies the enabled registry at runtime. */
    fun sourceHost(sourceId: String): List<String> = when (sourceId) {
        "radiosindia" -> listOf("radiosindia.com", "www.radiosindia.com")
        "onlineradiofm" -> listOf("onlineradiofm.in", "www.onlineradiofm.in")
        else -> listOf("www.radioindia.in", "radioindia.in")
    }

    /** True when the URL looks like an individual station page. */
    fun hasStationMarker(url: String): Boolean {
        val path = uriPath(url)
        val segments = path.split('/').filter { it.isNotBlank() }
        // Region indexes such as /radio/kerala or /stations are listing pages, not station pages.
        return (segments.size >= 3 && segments.firstOrNull() == "radio") ||
            (segments.size >= 2 && segments.firstOrNull() == "stations") ||
            Regex("/[^/]+-[0-9]{4,}$").containsMatchIn(path)
    }

    private fun uriPath(url: String): String = try {
        java.net.URI(url).path.orEmpty()
    } catch (_: Exception) { "" }

    private fun sameSite(url: String, hosts: List<String>): Boolean {
        val host = try { java.net.URI(url).host?.lowercase() } catch (_: Exception) { null } ?: return false
        return hosts.any { it.equals(host, true) }
    }

    /** JS bridge: receives the raw harvest from the injected scripts. */
    private class CatalogBridge(
        private val sourceId: String,
        private val onEvent: (CatalogEvent) -> Unit,
        val allowedHosts: MutableSet<String>
    ) {
        private var listingRequestId: Long = 0L
        private var stationRequestId: Long = 0L
        private var activeListingUrl: String? = null
        private var listingTimeoutRunnable: Runnable? = null
        private var stopped: Boolean = false

        private var pendingStation: WebStation? = null
        private var pendingUrl: String? = null
        private val visitedEmbeds = mutableSetOf<String>()

        @JavascriptInterface
        fun onListing(url: String, pageTitle: String, json: String, requestId: Long) {
            background.execute {
                val stations = parseListing(json, sourceId)
                android.util.Log.i("WebCatalog", "Listing source=$sourceId req=$requestId url=$url stations=${stations.size}")
                MAIN.post {
                    if (stopped || requestId != listingRequestId) return@post
                    cancelListingTimeout()
                    activeListingUrl = null
                    onEvent(CatalogEvent.Listing(stations, pageTitle, url))
                }
            }
        }

        @JavascriptInterface
        fun onStationPage(streamsJson: String, timestamp: String, url: String, extrasJson: String, requestId: Long) {
            background.execute {
                val extras = try { org.json.JSONObject(extrasJson) } catch (_: Exception) { org.json.JSONObject() }
                val direct = extras.optJSONArray("direct") ?: JSONArray()
                val embeds = extras.optJSONArray("embeds") ?: JSONArray()
                val streams = (decryptStreams(streamsJson, timestamp) + (0 until direct.length()).map { direct.optString(it) })
                    .filter { it.startsWith("https://") || it.startsWith("http://") }
                    .distinct()
                val embed = (0 until embeds.length()).asSequence().map { embeds.optString(it) }
                    .firstOrNull { it.startsWith("https://") || it.startsWith("http://") }
                android.util.Log.i("WebCatalog", "Resolved ${streams.size} stream candidate(s) for $url (req=$requestId); embeds=${embeds.length()}")
                MAIN.post {
                    if (stopped || requestId != stationRequestId) return@post
                    val station = pendingStation
                    if (station != null && sameUrl(url, pendingUrl.orEmpty())) {
                        if (streams.isNotEmpty()) {
                            pendingStation = null
                            pendingUrl = null
                            onEvent(CatalogEvent.StreamReady(station, streams))
                        } else if (embed != null && visitedEmbeds.add(embed)) {
                            onEvent(CatalogEvent.EmbeddedPage(station, embed))
                        } else {
                            pendingStation = null
                            pendingUrl = null
                            onEvent(CatalogEvent.Failed(url, "No direct stream was exposed by this station page or its embedded player."))
                        }
                    }
                }
            }
        }

        fun isStopped(): Boolean = stopped

        fun hasPendingStation(): Boolean = pendingStation != null

        fun currentStationRequestId(): Long = stationRequestId

        fun startListing(url: String): Long {
            stopped = false
            pendingStation = null
            pendingUrl = null
            visitedEmbeds.clear()
            stationRequestId += 1
            cancelListingTimeout()
            listingRequestId += 1
            val reqId = listingRequestId
            activeListingUrl = url
            val timeout = Runnable {
                if (!stopped && listingRequestId == reqId && activeListingUrl != null) {
                    val timedOutUrl = activeListingUrl ?: url
                    activeListingUrl = null
                    listingRequestId += 1
                    listingTimeoutRunnable = null
                    onEvent(CatalogEvent.Failed(timedOutUrl, "Timed out while loading directory page."))
                }
            }
            listingTimeoutRunnable = timeout
            MAIN.postDelayed(timeout, LISTING_TIMEOUT_MS)
            return reqId
        }

        fun ensureListingRequestId(url: String): Long {
            return if (activeListingUrl != null) listingRequestId else startListing(url)
        }

        fun setPending(station: WebStation) {
            stopped = false
            cancelListingTimeout()
            activeListingUrl = null
            listingRequestId += 1
            stationRequestId += 1
            pendingStation = station
            pendingUrl = station.pageUrl
            visitedEmbeds.clear()
        }

        fun setEmbeddedUrl(station: WebStation, url: String) {
            stopped = false
            cancelListingTimeout()
            activeListingUrl = null
            stationRequestId += 1
            pendingStation = station
            pendingUrl = url
            val host = try { java.net.URI(url).host } catch (_: Exception) { null }
            if (!host.isNullOrBlank()) allowedHosts.add(host)
        }

        fun failActiveRequest(url: String, reason: String) {
            MAIN.post {
                if (stopped) return@post
                if (pendingStation != null) {
                    val pending = pendingUrl.orEmpty()
                    if (pending.isNotBlank() && !sameUrl(url, pending)) return@post
                    pendingStation = null
                    pendingUrl = null
                    stationRequestId += 1
                    onEvent(CatalogEvent.Failed(url, reason))
                } else if (activeListingUrl != null) {
                    if (!sameUrl(url, activeListingUrl!!)) return@post
                    cancelListingTimeout()
                    activeListingUrl = null
                    listingRequestId += 1
                    onEvent(CatalogEvent.Failed(url, reason))
                }
            }
        }

        fun cancelPending() {
            stopped = true
            cancelListingTimeout()
            activeListingUrl = null
            pendingStation = null
            pendingUrl = null
            visitedEmbeds.clear()
            listingRequestId += 1
            stationRequestId += 1
        }

        private fun cancelListingTimeout() {
            listingTimeoutRunnable?.let { MAIN.removeCallbacks(it) }
            listingTimeoutRunnable = null
        }

        private fun sameUrl(a: String, b: String): Boolean =
            a.trimEnd('/').equals(b.trimEnd('/'), ignoreCase = true)

        private fun decryptStreams(streamsJson: String, timestamp: String): List<String> {
            if (streamsJson.isBlank() || timestamp.isBlank()) return emptyList()
            return try {
                val array = JSONArray(streamsJson)
                (0 until array.length()).mapNotNull { i ->
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    if (o.optString("type").equals("mms", true)) return@mapNotNull null
                    decryptStream(o.optString("cipher"), o.optString("iv"), timestamp)
                        ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                }.distinct()
            } catch (_: Exception) { emptyList() }
        }
    }

    /** Loads a listing page into the hidden WebView for extraction. */
    fun loadListing(view: WebView, url: String) {
        MAIN.post {
            bridges[view]?.startListing(url)
            view.loadUrl(url)
        }
    }

    /** Follow a station's embedded player and inspect its native media element. */
    fun resolveEmbeddedPage(view: WebView, station: WebStation, pageUrl: String) {
        MAIN.post {
            bridges[view]?.setEmbeddedUrl(station, pageUrl)
            view.loadUrl(pageUrl)
        }
    }

    /** Stop any page-owned media when the native player is closed. */
    fun stopMedia(view: WebView) {
        MAIN.post {
            bridges[view]?.cancelPending()
            view.evaluateJavascript(
                "(function(){try{if(Array.isArray(window.__radioIndiaAudioInstances)){window.__radioIndiaAudioInstances.forEach(function(a){try{a.pause();a.muted=true;a.src='';}catch(x){}});window.__radioIndiaAudioInstances=[];}" +
                    "if(window.aud&&typeof window.aud.pause==='function'){try{window.aud.pause();window.aud.muted=true;window.aud.src='';}catch(x){}}" +
                    "document.querySelectorAll('audio,video').forEach(function(e){try{e.pause();e.muted=true;e.removeAttribute('src');e.querySelectorAll('source').forEach(function(s){s.removeAttribute('src')});e.load();}catch(x){}});" +
                    "document.querySelectorAll('iframe').forEach(function(f){try{f.src='about:blank'}catch(x){}});}catch(x){}})()",
                null
            )
            view.stopLoading()
            view.loadUrl("about:blank")
        }
    }

    /** Drops the bridge registration when the Activity destroys the WebView. */
    fun release(view: WebView) {
        bridges.remove(view)?.cancelPending()
    }

    /**
     * Starts the silent resolution of a station's stream: loads the station
     * page in the hidden WebView; the attached bridge reports the decrypted
     * stream through the same onEvent channel used for listings.
     */
    fun resolveStation(view: WebView, station: WebStation) {
        MAIN.post {
            bridges[view]?.setPending(station)
            view.loadUrl(station.pageUrl)
        }
    }
}




app/src/main/java/in/radioindia/smartplayer/WebsiteCatalogScreen.kt
package `in`.radioindia.smartplayer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PublicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.radioindia.smartplayer.ui.StudioRadii
import `in`.radioindia.smartplayer.ui.StudioSpacing
import `in`.radioindia.smartplayer.ui.withTabularNumerals

/**
 * Native directory grid rendered from headless [WebCatalog] extraction.
 * Displays stations across enabled directories (RadioIndia.in, RadiosIndia.com,
 * OnlineRadioFM.in, and custom HTTPS sources) with live source filter chips
 * and tabular counts.
 */
@Composable
fun WebsiteCatalogScreen(
    modifier: Modifier,
    sourceLabel: String,
    pageTitle: String,
    stations: List<WebStation>,
    loading: Boolean,
    resolvingStation: WebStation?,
    statusMessage: String,
    query: String,
    onQuery: (String) -> Unit,
    onRefresh: () -> Unit,
    onPlay: (WebStation) -> Unit,
    onSaveFavorite: (WebStation) -> Unit = {},
    favoriteUrls: Set<String> = emptySet(),
    onBack: (() -> Unit)? = null,
    sources: List<WebSource> = SourceRegistry.DEFAULT_SOURCES,
    selectedSourceFilter: String = "",
    onSelectSourceFilter: (String) -> Unit = {}
) {
    val sourceCounts = remember(stations) {
        stations.groupingBy { it.sourceId }.eachCount()
    }
    val filterSourceIds = remember(sources, stations) {
        (sources.filter { it.enabled }.map { it.id } + stations.map { it.sourceId }).distinct()
    }
    val visible = remember(stations, query, selectedSourceFilter) {
        val trimmedQuery = query.trim()
        stations.filter { station ->
            (selectedSourceFilter.isBlank() || station.sourceId == selectedSourceFilter) &&
                (trimmedQuery.isBlank() || station.title.contains(trimmedQuery, ignoreCase = true))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = StudioSpacing.screenHorizontal)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sourceLabel.ifBlank { "Radio directories" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pageTitle.ifBlank { "Live stations" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = StudioRadii.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = visible.size.toString(),
                    style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reload the station list"
                )
            }
        }

        // Non-jumping progress track reserves 3.dp height whether loading or idle.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .height(3.dp)
        ) {
            if (loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Filter stations") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQuery("") },
                        modifier = Modifier.size(StudioSpacing.minTouchTarget)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear filter")
                    }
                }
            },
            shape = StudioRadii.cardShape,
            singleLine = true
        )

        if (filterSourceIds.size > 1 || stations.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "filter_all") {
                    FilterChip(
                        selected = selectedSourceFilter.isBlank(),
                        onClick = { onSelectSourceFilter("") },
                        label = {
                            Text(
                                text = "All (${stations.size})",
                                style = MaterialTheme.typography.labelLarge.withTabularNumerals()
                            )
                        }
                    )
                }
                items(filterSourceIds, key = { "source_$it" }) { sourceId ->
                    val count = sourceCounts[sourceId] ?: 0
                    val label = SourceRegistry.displayLabel(sourceId, sources)
                    FilterChip(
                        selected = selectedSourceFilter == sourceId,
                        onClick = {
                            onSelectSourceFilter(if (selectedSourceFilter == sourceId) "" else sourceId)
                        },
                        label = {
                            Text(
                                text = "$label ($count)",
                                style = MaterialTheme.typography.labelLarge.withTabularNumerals()
                            )
                        }
                    )
                }
            }
        }

        if (statusMessage.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = StudioRadii.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when {
            !loading && stations.isEmpty() -> {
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
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PublicOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "No stations loaded",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = statusMessage.ifBlank {
                                "Could not read stations from this directory right now. Check your connection and try again."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }

            !loading && visible.isEmpty() -> {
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
                            text = "No matching stations",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Try a different station name or clear the active filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        FilledTonalButton(
                            onClick = {
                                onQuery("")
                                onSelectSourceFilter("")
                            }
                        ) {
                            Text("Clear filters")
                        }
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { "${it.sourceId}:${it.pageUrl}" }) { station ->
                        StationGridCard(
                            station = station,
                            sourceBadgeLabel = SourceRegistry.displayLabel(station.sourceId, sources),
                            resolving = resolvingStation?.pageUrl == station.pageUrl,
                            onPlay = { onPlay(station) },
                            isFavorite = station.pageUrl in favoriteUrls,
                            onSaveFavorite = { onSaveFavorite(station) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StationGridCard(
    station: WebStation,
    sourceBadgeLabel: String,
    resolving: Boolean,
    onPlay: () -> Unit,
    isFavorite: Boolean,
    onSaveFavorite: () -> Unit
) {
    Card(
        onClick = onPlay,
        shape = StudioRadii.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(StudioRadii.thumbnailShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (station.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = station.artworkUrl,
                        contentDescription = "${station.title} artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                }
                if (resolving) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp
                        )
                    }
                }
            }

            Surface(
                shape = StudioRadii.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = sourceBadgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Text(
                text = station.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onSaveFavorite,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) {
                            "Remove ${station.title} from favourites"
                        } else {
                            "Save ${station.title} to favourites"
                        },
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${station.title}",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}




app/src/main/java/in/radioindia/smartplayer/data/StationDatabase.kt
package `in`.radioindia.smartplayer.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "native_stations")
data class StationEntity(
    @PrimaryKey val url: String,
    val title: String,
    val artworkUrl: String = "",
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val region: String = "",
    val language: String = "",
    val genre: String = ""
)

@Dao
interface StationDao {
    @Query("SELECT * FROM native_stations WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE")
    suspend fun getFavorites(): List<StationEntity>

    @Query("SELECT * FROM native_stations WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 30")
    suspend fun getRecent(): List<StationEntity>

    @Query("SELECT * FROM native_stations WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): StationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(station: StationEntity)

    @Query("UPDATE native_stations SET isFavorite = 0 WHERE url = :url")
    suspend fun removeFavorite(url: String)

    @Query("DELETE FROM native_stations WHERE url = :url AND isFavorite = 0 AND lastPlayedAt = 0")
    suspend fun deleteIfUnused(url: String)

    /** Full catalogue, used by the v2.5 export writer. */
    @Query("SELECT * FROM native_stations ORDER BY title COLLATE NOCASE")
    suspend fun getAll(): List<StationEntity>

    /** Bulk delete for the Discover multi-select mode. */
    @Query("DELETE FROM native_stations WHERE url IN (:urls)")
    suspend fun deleteByUrls(urls: List<String>)

    /**
     * Discover catalogue query: name search plus region, language and genre filters.
     * Empty filter values mean "no filter". Sorting is applied in Kotlin so the
     * v2.5 sort control can choose title, reverse title or recently played.
     */
    @Query(
        "SELECT * FROM native_stations " +
            "WHERE (:nameQuery = '' OR title LIKE '%' || :nameQuery || '%') " +
            "AND (:region = '' OR region = :region) " +
            "AND (:language = '' OR language = :language) " +
            "AND (:genre = '' OR genre = :genre)"
    )
    suspend fun searchStations(
        nameQuery: String,
        region: String,
        language: String,
        genre: String
    ): List<StationEntity>
}

/**
 * App v2.3 shipped database schema version 1 (url, title, artwork, favourite flag,
 * last-played timestamp). App v2.4 adds region, language and genre columns.
 *
 * ALTER TABLE keeps every existing row, so all v2.3 favourites and listening history
 * survive the in-place upgrade; no data is exported, cleared or re-created.
 */
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE native_stations ADD COLUMN region TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE native_stations ADD COLUMN language TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE native_stations ADD COLUMN genre TEXT NOT NULL DEFAULT ''")
    }
}

@Database(entities = [StationEntity::class], version = 2, exportSchema = false)
abstract class StationDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao

    companion object {
        @Volatile private var INSTANCE: StationDatabase? = null
        fun get(context: Context): StationDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StationDatabase::class.java,
                    "radio_india_stations.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
    }
}




app/src/main/java/in/radioindia/smartplayer/ui/ListenScreen.kt
package `in`.radioindia.smartplayer.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
            horizontal = StudioSpacing.screenHorizontal,
            vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(StudioSpacing.sectionGap)
    ) {
        if (playbackMessage.isNotBlank() && !bannerDismissed) {
            item(key = "status_banner") {
                PlaybackStatusBanner(
                    message = playbackMessage,
                    onDismiss = { bannerDismissed = true }
                )
            }
        }

        item(key = "hero_banner") {
            StudioReceiverHeroCard(
                onOpenRegions = onOpenRegions,
                onOpenAddStream = { showStreamDialog = true }
            )
        }

        if (resumeStation != null) {
            item(key = "continue_listening") {
                ContinueListeningCard(
                    station = resumeStation,
                    onPlay = { onPlayResume(resumeStation) }
                )
            }
        }

        if (enabledSources.isNotEmpty()) {
            item(key = "browse_directories") {
                BrowseDirectoriesSection(
                    sources = enabledSources,
                    onOpenSource = onOpenSource
                )
            }
        }

        item(key = "favourites_header") {
            SectionHeaderWithCount(
                title = "Pinned favourites",
                count = nativeFavorites.size
            )
        }

        if (nativeFavorites.isEmpty()) {
            item(key = "favourites_empty") {
                EmptyFavouritesCard(
                    onOpenRegions = onOpenRegions,
                    onOpenAddStream = { showStreamDialog = true }
                )
            }
        } else {
            items(nativeFavorites, key = { "fav_${it.url}" }) { station ->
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss status message",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioReceiverHeroCard(
    onOpenRegions: () -> Unit,
    onOpenAddStream: () -> Unit
) {
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Live Indian Radio",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Broadcast directories and direct streams in one receiver.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenRegions,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Browse regions", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onOpenAddStream,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Add stream", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    Card(
        onClick = onPlay,
        shape = StudioRadii.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(StudioSpacing.cardPaddingCompact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StationThumbnail(
                artworkUrl = station.artworkUrl,
                contentDescription = "${station.title} artwork",
                containerColor = MaterialTheme.colorScheme.surface,
                iconTint = MaterialTheme.colorScheme.secondary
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(station.region, station.language)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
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
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume ${station.title}",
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
            items(sources, key = { it.id }) { source ->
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

    Card(
        onClick = onClick,
        shape = StudioRadii.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.widthIn(min = 160.dp, max = 196.dp)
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
                    shape = StudioRadii.pillShape,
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
                                Icons.Rounded.Podcasts
                            } else {
                                Icons.Rounded.Language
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
                    maxLines = 1,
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
            StationThumbnail(
                artworkUrl = station.artworkUrl,
                contentDescription = "${station.title} artwork",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer
            )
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
                    .joinToString(" • ")
                    .ifBlank { "Tap to play" }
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
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play ${station.title}",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFavouritesCard(
    onOpenRegions: () -> Unit,
    onOpenAddStream: () -> Unit
) {
    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = StudioRadii.thumbnailShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmarks,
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
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onOpenRegions) {
                    Text("Explore regions")
                }
                TextButton(onClick = onOpenAddStream) {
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
private fun StationThumbnail(
    artworkUrl: String,
    contentDescription: String,
    containerColor: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color
) {
    if (artworkUrl.isNotBlank()) {
        AsyncImage(
            model = artworkUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(StudioRadii.thumbnailShape)
        )
    } else {
        Surface(
            shape = StudioRadii.thumbnailShape,
            color = containerColor,
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

private fun extractHostLabel(rawUrl: String): String = try {
    URI(rawUrl).host?.removePrefix("www.").orEmpty().ifBlank { rawUrl }
} catch (_: Exception) {
    rawUrl.removePrefix("https://").removePrefix("http://").substringBefore("/")
}




app/src/main/java/in/radioindia/smartplayer/ui/NowPlayingComponents.kt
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




app/src/main/java/in/radioindia/smartplayer/ui/RegionsAndFavoritesScreens.kt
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



