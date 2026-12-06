package `in`.radioindia.smartplayer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.radioindia.smartplayer.ui.AdaptiveAppShell
import `in`.radioindia.smartplayer.ui.EqualizerDialog
import `in`.radioindia.smartplayer.ui.ExpandedPlayerSheet
import `in`.radioindia.smartplayer.ui.FavoritesScreen
import `in`.radioindia.smartplayer.ui.ListenScreen
import `in`.radioindia.smartplayer.ui.NowPlayingBar
import `in`.radioindia.smartplayer.ui.RadioIndiaStudioTheme
import `in`.radioindia.smartplayer.ui.RegionsScreen
import `in`.radioindia.smartplayer.ui.SleepTimerDialog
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

    @Test
    fun nowPlayingBar_pausedBufferingAndResolving_renderExpectedStates() {
        var state by mutableStateOf(
            NowPlayingUiState(
                mode = PlaybackMode.NATIVE_MEDIA3,
                stationTitle = "Club FM 94.3",
                isPlaying = false,
                isBuffering = false
            )
        )
        composeRule.setContent {
            RadioIndiaStudioTheme {
                NowPlayingBar(
                    state = state,
                    hasFavorites = true,
                    onOpenPlayer = {},
                    onPreviousFavorite = {},
                    onPrimaryAction = {},
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onStopPlayback = {}
                )
            }
        }

        composeRule.onNodeWithText("Club FM 94.3").assertIsDisplayed()
        composeRule.onNodeWithText("Paused").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = state.copy(isBuffering = true)
        }
        composeRule.onNodeWithText("Buffering…").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = NowPlayingUiState(
                mode = PlaybackMode.NATIVE_MEDIA3,
                isResolving = true,
                resolvingTitle = "AIR Rainbow"
            )
        }
        composeRule.onNodeWithText("AIR Rainbow").assertIsDisplayed()
        composeRule.onNodeWithText("Connecting…").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Connecting")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun nowPlayingBar_touchTargetsAndLiveRegionSemantics_meetAccessibilityRequirements() {
        composeRule.setContent {
            RadioIndiaStudioTheme {
                NowPlayingBar(
                    state = NowPlayingUiState(
                        mode = PlaybackMode.NATIVE_MEDIA3,
                        stationTitle = "Radio Mango",
                        isPlaying = true
                    ),
                    hasFavorites = true,
                    onOpenPlayer = {},
                    onPreviousFavorite = {},
                    onPrimaryAction = {},
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onStopPlayback = {}
                )
            }
        }

        composeRule.onNodeWithContentDescription("Previous favourite station")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Pause")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("More playback actions")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)
        ).assertExists()
    }

    @Test
    fun expandedPlayerSheet_controlsTrackTitleAndCollapseCallback() {
        var collapsed = 0
        var nextClicks = 0
        composeRule.setContent {
            RadioIndiaStudioTheme {
                ExpandedPlayerSheet(
                    state = NowPlayingUiState(
                        mode = PlaybackMode.NATIVE_MEDIA3,
                        stationTitle = "Club FM 94.3",
                        liveTrackTitle = "Malayalam Hits",
                        streamInfo = "AAC • 128 kbps",
                        isPlaying = true,
                        sleepTimerActive = true
                    ),
                    hasFavorites = true,
                    onDismiss = { collapsed++ },
                    onPreviousFavorite = {},
                    onPrimaryAction = {},
                    onNextFavorite = { nextClicks++ },
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onStopPlayback = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Now playing")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithText("Malayalam Hits").assertIsDisplayed()
        composeRule.onNodeWithText("Live • AAC • 128 kbps").assertIsDisplayed()
        composeRule.onNodeWithText("Timer on").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Next favourite station").performClick()
        assertEquals(1, nextClicks)
        composeRule.onNodeWithContentDescription("Collapse player").performClick()
        assertEquals(1, collapsed)
    }

    @Test
    fun adaptiveAppShell_tabletWidth_rendersNavigationRailAndNowPlayingBar() {
        var selectedTab by mutableStateOf(AppTab.LISTEN)
        val actions = noopActions(onTab = { selectedTab = it })

        composeRule.setContent {
            RadioIndiaStudioTheme {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = baseDensity.density * 0.5f,
                        fontScale = baseDensity.fontScale
                    )
                ) {
                    Box(modifier = Modifier.size(width = 720.dp, height = 800.dp)) {
                        AdaptiveAppShell(
                            activeTab = selectedTab,
                            nowPlaying = NowPlayingUiState(
                                mode = PlaybackMode.NATIVE_MEDIA3,
                                stationTitle = "Club FM 94.3",
                                isPlaying = true
                            ),
                            hasFavorites = true,
                            isOnlineRadioPlaying = false,
                            showWebsiteSettings = false,
                            onShowWebsiteSettingsChange = {},
                            catalogState = CatalogUiState(),
                            actions = actions,
                            favorites = emptyList(),
                            sources = SourceRegistry.DEFAULT_SOURCES,
                            nativeFavorites = emptyList(),
                            recentStreams = emptyList(),
                            discoverStations = emptyList(),
                            discoverQuery = "",
                            discoverRegion = "",
                            discoverLanguage = "",
                            discoverGenre = "",
                            discoverSort = "title",
                            selectionMode = false,
                            selectedUrls = emptySet(),
                            resumeStation = null,
                            eqEnabled = false,
                            eqPresetIndex = -1,
                            eqBandLevels = emptyList(),
                            bassBoostLevel = 0,
                            stereoWidthLevel = 0,
                            loudnessBoostLevel = 0,
                            onlineRadioPageUrl = "",
                            onlineRadioStationTitle = "",
                            onlineRadioMuted = false
                        )
                    }
                }
            }
        }

        val listenNavBounds = composeRule.onNodeWithText("Listen").getUnclippedBoundsInRoot()
        val nowPlayingTitleBounds = composeRule.onNodeWithText("Club FM 94.3").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected NowPlayingBar (${nowPlayingTitleBounds.left}) to sit right of NavigationRail (${listenNavBounds.right})",
            nowPlayingTitleBounds.left >= listenNavBounds.right
        )
        assertTrue(
            "Expected NowPlayingBar right (${nowPlayingTitleBounds.right}) <= 720.dp",
            nowPlayingTitleBounds.right <= 720.dp
        )
        assertTrue(
            "Expected NowPlayingBar bottom (${nowPlayingTitleBounds.bottom}) <= 800.dp",
            nowPlayingTitleBounds.bottom <= 800.dp
        )

        composeRule.onNodeWithContentDescription("Previous favourite station")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        val pauseNode = composeRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        val pauseBounds = pauseNode.getUnclippedBoundsInRoot()
        assertTrue("Expected Pause button right (${pauseBounds.right}) <= 720.dp", pauseBounds.right <= 720.dp)
        assertTrue("Expected Pause button bottom (${pauseBounds.bottom}) <= 800.dp", pauseBounds.bottom <= 800.dp)
        composeRule.onNodeWithContentDescription("More playback actions")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Directory sources")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithText("Discover").assertIsDisplayed().performClick()
        assertEquals(AppTab.DISCOVER, selectedTab)
        composeRule.onNodeWithText("Club FM 94.3").assertIsDisplayed()
        composeRule.onNodeWithText("Discover stations").assertIsDisplayed()
    }

    @Test
    fun adaptiveAppShell_320dpAnd200PercentFontScale_navigationBarAndRailRenderCleanly() {
        var useTabletWidth by mutableStateOf(false)
        val actions = noopActions()

        composeRule.setContent {
            RadioIndiaStudioTheme {
                val baseDensity = LocalDensity.current
                val effectiveDensity = if (useTabletWidth) baseDensity.density * 0.5f else baseDensity.density
                CompositionLocalProvider(
                    LocalDensity provides Density(density = effectiveDensity, fontScale = 2.0f)
                ) {
                    Box(
                        modifier = if (useTabletWidth) {
                            Modifier.size(width = 720.dp, height = 800.dp)
                        } else {
                            Modifier.size(width = 320.dp, height = 640.dp)
                        }
                    ) {
                        AdaptiveAppShell(
                            activeTab = AppTab.LISTEN,
                            nowPlaying = NowPlayingUiState(
                                mode = PlaybackMode.NATIVE_MEDIA3,
                                stationTitle = "Club FM 94.3",
                                isPlaying = true
                            ),
                            hasFavorites = true,
                            isOnlineRadioPlaying = false,
                            showWebsiteSettings = false,
                            onShowWebsiteSettingsChange = {},
                            catalogState = CatalogUiState(),
                            actions = actions,
                            favorites = emptyList(),
                            sources = SourceRegistry.DEFAULT_SOURCES,
                            nativeFavorites = emptyList(),
                            recentStreams = emptyList(),
                            discoverStations = emptyList(),
                            discoverQuery = "",
                            discoverRegion = "",
                            discoverLanguage = "",
                            discoverGenre = "",
                            discoverSort = "title",
                            selectionMode = false,
                            selectedUrls = emptySet(),
                            resumeStation = null,
                            eqEnabled = false,
                            eqPresetIndex = -1,
                            eqBandLevels = emptyList(),
                            bassBoostLevel = 0,
                            stereoWidthLevel = 0,
                            loudnessBoostLevel = 0,
                            onlineRadioPageUrl = "",
                            onlineRadioStationTitle = "",
                            onlineRadioMuted = false
                        )
                    }
                }
            }
        }

        // Compact phone (320dp @ 200% font scale): NavigationBar + NowPlayingBar render within bounds.
        val navLabels = listOf("Listen", "Discover", "Regions", "Favourites", "FM Radio")
        var minNavTop = 640.dp
        for (label in navLabels) {
            val navNode = composeRule.onNode(hasText(label) and hasClickAction())
            val bounds = navNode.getUnclippedBoundsInRoot()
            navNode.assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            assertTrue("Expected $label left >= 0.dp, got ${bounds.left}", bounds.left >= 0.dp)
            assertTrue("Expected $label right <= 320.dp, got ${bounds.right}", bounds.right <= 320.dp)
            assertTrue("Expected $label bottom <= 640.dp, got ${bounds.bottom}", bounds.bottom <= 640.dp)
            if (bounds.top < minNavTop) minNavTop = bounds.top
        }
        val compactPauseBounds = composeRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Expected NowPlayingBar Pause (${compactPauseBounds.bottom}) above NavigationBar ($minNavTop)",
            compactPauseBounds.bottom <= minNavTop
        )

        // Expanded tablet (720dp @ 200% font scale): NavigationRail + NowPlayingBar render cleanly.
        composeRule.runOnUiThread { useTabletWidth = true }
        composeRule.waitForIdle()
        var maxRailRight = 0.dp
        for (label in navLabels) {
            val railNode = composeRule.onNode(hasText(label) and hasClickAction())
            railNode.assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            val bounds = railNode.getUnclippedBoundsInRoot()
            assertTrue("Expected rail $label right <= 720.dp, got ${bounds.right}", bounds.right <= 720.dp)
            assertTrue("Expected rail $label bottom <= 800.dp, got ${bounds.bottom}", bounds.bottom <= 800.dp)
            if (bounds.right > maxRailRight) maxRailRight = bounds.right
        }
        val railBarTitleBounds = composeRule.onNodeWithText("Club FM 94.3")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Expected NowPlayingBar (${railBarTitleBounds.left}) right of NavigationRail ($maxRailRight)",
            railBarTitleBounds.left >= maxRailRight
        )
    }

    @Test
    fun listenScreen_200PercentFontScaleAndNarrow320dpWidth_rendersWithoutClipping() {
        composeRule.setContent {
            RadioIndiaStudioTheme {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
                ) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        ListenScreen(
                            modifier = Modifier.fillMaxSize(),
                            sources = SourceRegistry.DEFAULT_SOURCES,
                            onOpenSource = {},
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
            }
        }

        val heroNode = composeRule.onNodeWithText("Live Indian Radio")
        heroNode.assertIsDisplayed()
        heroNode.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        val heroBounds = heroNode.getUnclippedBoundsInRoot()
        assertTrue("Expected hero title right <= 320.dp, got ${heroBounds.right}", heroBounds.right <= 320.dp)

        val addButton = composeRule.onNodeWithText("Add stream").performScrollTo()
        addButton.assertIsDisplayed()
        assertTrue(addButton.getUnclippedBoundsInRoot().right <= 320.dp)

        val browseButton = composeRule.onNodeWithText("Browse regions").performScrollTo()
        browseButton.assertIsDisplayed()
        assertTrue(browseButton.getUnclippedBoundsInRoot().right <= 320.dp)
    }

    @Test
    fun addStationDialog_inlineValidationAndPinToFavoritesToggle() {
        var addedTitle = ""
        var addedUrl = ""
        var addedFavorite = true
        var dismissed = false

        composeRule.setContent {
            RadioIndiaStudioTheme {
                AddStationDialog(
                    onDismiss = { dismissed = true },
                    onAdd = { title, url, _, _, _, _, favorite ->
                        addedTitle = title
                        addedUrl = url
                        addedFavorite = favorite
                    }
                )
            }
        }

        composeRule.onNodeWithText("Add an authorized stream")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithText("Enter a station name and valid HTTPS stream URL to continue.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Add and play").assertIsNotEnabled()

        composeRule.onNodeWithText("Pin to favourites").performScrollTo().performClick()
        composeRule.onNodeWithText("Station name").performScrollTo().performTextInput("AIR FM Gold")
        composeRule.onNodeWithText("Stream URL (HTTPS)").performScrollTo().performTextInput("https://air.example.in/gold.aac")

        composeRule.onNodeWithText("Add and play").assertIsEnabled().performClick()
        assertEquals("AIR FM Gold", addedTitle)
        assertEquals("https://air.example.in/gold.aac", addedUrl)
        assertEquals(false, addedFavorite)
        assertTrue(dismissed)
    }

    @Test
    fun equalizerAndSleepTimerDialogs_renderHeadingsAndActions() {
        var showEq by mutableStateOf(true)
        var showSleep by mutableStateOf(false)
        var eqEnabled by mutableStateOf(false)
        var chosenMinutes = 0
        var cancelledTimer = false

        composeRule.setContent {
            RadioIndiaStudioTheme {
                if (showEq) {
                    EqualizerDialog(
                        enabled = eqEnabled,
                        presetIndex = -1,
                        bandLevels = emptyList(),
                        bassBoost = 0,
                        stereoWidth = 0,
                        loudnessBoost = 0,
                        onToggle = { eqEnabled = it },
                        onSelectPreset = {},
                        onBandLevel = { _, _ -> },
                        onBassBoost = {},
                        onStereoWidth = {},
                        onLoudnessBoost = {},
                        onDismiss = { showEq = false; showSleep = true }
                    )
                }
                if (showSleep) {
                    SleepTimerDialog(
                        sleepTimerActive = true,
                        onStartSleepTimer = { chosenMinutes = it },
                        onCancelSleepTimer = { cancelledTimer = true },
                        onDismiss = { showSleep = false }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Equalizer")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithText("Shape the sound").performClick()
        assertTrue(eqEnabled)
        composeRule.onNodeWithText("Done").performClick()

        composeRule.onNodeWithText("Sleep timer")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithText("30 minutes").performClick()
        assertEquals(30, chosenMinutes)

        composeRule.runOnUiThread { showSleep = true }
        composeRule.onNodeWithText("Cancel timer").performClick()
        assertTrue(cancelledTimer)
    }

    private fun noopActions(onTab: (AppTab) -> Unit = {}): RadioUiActions = RadioUiActions(
        onTab = onTab,
        onOpenSource = {},
        onAddStream = { _, _, _, _, _, _, _ -> },
        onPlayResume = {},
        onPlayNativeFavorite = {},
        onRemoveNativeFavorite = {},
        onDiscoverQuery = {},
        onDiscoverRegion = {},
        onDiscoverLanguage = {},
        onDiscoverGenre = {},
        onDiscoverSort = {},
        onToggleSelected = {},
        onSelectAll = {},
        onClearSelection = {},
        onExitSelection = {},
        onEditStation = { _, _ -> },
        onDeleteStation = {},
        onDeleteSelected = {},
        onToggleStationFavorite = {},
        onImportStations = {},
        onExportStations = {},
        onPlayDiscover = {},
        onRetryStream = {},
        onStartSleepTimer = {},
        onCancelSleepTimer = {},
        onOpenEqualizer = {},
        onToggleEqualizer = {},
        onSelectEqualizerPreset = {},
        onEqualizerBandLevel = { _, _ -> },
        onBassBoost = {},
        onStereoWidth = {},
        onLoudnessBoost = {},
        onTogglePlayback = {},
        onToggleOnlineRadioMute = {},
        onStopPlayback = {},
        onPreviousFavorite = {},
        onNextFavorite = {},
        onSaveSources = {},
        onOpen = {},
        onOpenRegion = {},
        onRemoveFavorite = {},
        onWebCatalogQuery = {},
        onSelectSourceFilter = {},
        onRefreshCatalog = {},
        onPlayWebStation = {},
        onSaveWebFavorite = {},
        onCloseCatalog = {},
        onOnlineRadioViewCreated = {},
        onOnlineRadioTitleChanged = {},
        onOnlineRadioPlaybackStateChanged = {}
    )
}
