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
