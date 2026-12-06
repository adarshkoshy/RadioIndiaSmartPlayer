package `in`.radioindia.smartplayer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.AppTab
import `in`.radioindia.smartplayer.CatalogUiState
import `in`.radioindia.smartplayer.DiscoverScreen
import `in`.radioindia.smartplayer.EditStationDialog
import `in`.radioindia.smartplayer.FmRadioScreen
import `in`.radioindia.smartplayer.NativeStreamStation
import `in`.radioindia.smartplayer.NowPlayingUiState
import `in`.radioindia.smartplayer.OnlineRadioPlayerScreen
import `in`.radioindia.smartplayer.PlaybackMode
import `in`.radioindia.smartplayer.RadioUiActions
import `in`.radioindia.smartplayer.SavedStation
import `in`.radioindia.smartplayer.WebSource
import `in`.radioindia.smartplayer.WebsiteCatalogScreen

private val StudioNavItems: List<Pair<AppTab, ImageVector>> = listOf(
    AppTab.LISTEN to StudioIcons.GraphicEq,
    AppTab.DISCOVER to StudioIcons.Explore,
    AppTab.REGIONS to StudioIcons.Public,
    AppTab.FAVOURITES to StudioIcons.Bookmarks,
    AppTab.FM_RADIO to StudioIcons.SettingsInputAntenna
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveAppShell(
    activeTab: AppTab,
    nowPlaying: NowPlayingUiState,
    hasFavorites: Boolean,
    isOnlineRadioPlaying: Boolean,
    showWebsiteSettings: Boolean,
    onShowWebsiteSettingsChange: (Boolean) -> Unit,
    catalogState: CatalogUiState,
    actions: RadioUiActions,
    favorites: List<SavedStation>,
    sources: List<WebSource>,
    nativeFavorites: List<NativeStreamStation>,
    recentStreams: List<NativeStreamStation>,
    discoverStations: List<NativeStreamStation>,
    discoverQuery: String,
    discoverRegion: String,
    discoverLanguage: String,
    discoverGenre: String,
    discoverSort: String,
    selectionMode: Boolean,
    selectedUrls: Set<String>,
    resumeStation: NativeStreamStation?,
    eqEnabled: Boolean,
    eqPresetIndex: Int,
    eqBandLevels: List<Int>,
    bassBoostLevel: Int,
    stereoWidthLevel: Int,
    loudnessBoostLevel: Int,
    onlineRadioPageUrl: String,
    onlineRadioStationTitle: String,
    onlineRadioMuted: Boolean
) {
    var regionSearch by remember { mutableStateOf("") }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showExpandedPlayer by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<NativeStreamStation?>(null) }
    var deleteTarget by remember { mutableStateOf<NativeStreamStation?>(null) }
    var bulkDeleteTarget by remember { mutableStateOf(false) }

    LaunchedEffect(nowPlaying.isVisible) {
        if (!nowPlaying.isVisible) {
            showExpandedPlayer = false
        }
    }

    if (selectionMode && !catalogState.open && activeTab == AppTab.DISCOVER) {
        BackHandler(onBack = actions.onExitSelection)
    }
    if (catalogState.open) {
        BackHandler(onBack = actions.onCloseCatalog)
    }

    val onPrimaryAction: () -> Unit = remember(
        nowPlaying.isResolving,
        nowPlaying.mode,
        nowPlaying.streamFailed,
        actions
    ) {
        {
            when {
                nowPlaying.isResolving -> Unit
                nowPlaying.mode == PlaybackMode.ONLINE_RADIO_FM -> actions.onToggleOnlineRadioMute()
                nowPlaying.streamFailed -> actions.onRetryStream()
                else -> actions.onTogglePlayback()
            }
        }
    }

    val (topTitle, topSubtitle) = when (activeTab) {
        AppTab.LISTEN -> "Radio India" to "Live broadcast receiver"
        AppTab.DISCOVER -> "Discover" to "Station catalogue"
        AppTab.REGIONS -> "Regions" to "Browse across India"
        AppTab.FAVOURITES -> "Favourites" to "Pinned & recent"
        AppTab.FM_RADIO -> "FM Radio" to "Device tuner status"
    }

    val favoriteCatalogUrls = remember(nativeFavorites) {
        nativeFavorites
            .filter { it.genre.startsWith("directory-page:") }
            .map { it.url }
            .toSet()
    }

    val reducedMotion = LocalReducedMotion.current

    val nowPlayingBarHost: @Composable (Modifier) -> Unit = { insetModifier ->
        AnimatedVisibility(
            visible = nowPlaying.isVisible,
            enter = if (reducedMotion) {
                fadeIn(animationSpec = tween(durationMillis = 120))
            } else {
                slideInVertically(animationSpec = tween(durationMillis = 260)) { it / 2 } +
                    fadeIn(animationSpec = tween(durationMillis = 260))
            },
            exit = if (reducedMotion) {
                fadeOut(animationSpec = tween(durationMillis = 120))
            } else {
                slideOutVertically(animationSpec = tween(durationMillis = 150)) { it / 3 } +
                    fadeOut(animationSpec = tween(durationMillis = 150))
            }
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = insetModifier) {
                    NowPlayingBar(
                        state = nowPlaying,
                        hasFavorites = hasFavorites,
                        onOpenPlayer = { showExpandedPlayer = true },
                        onPreviousFavorite = actions.onPreviousFavorite,
                        onPrimaryAction = onPrimaryAction,
                        onOpenEqualizer = {
                            actions.onOpenEqualizer()
                            showEqualizer = true
                        },
                        onOpenSleepTimer = { showSleepDialog = true },
                        onStopPlayback = actions.onStopPlayback
                    )
                }
            }
        }
    }

    val shellTopBar: @Composable (WindowInsets) -> Unit = { insets ->
        TopAppBar(
            windowInsets = insets,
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
                IconButton(
                    onClick = { onShowWebsiteSettingsChange(true) },
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = StudioIcons.Tune,
                        contentDescription = "Directory sources"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            )
        )
    }

    val paneContent: @Composable (PaddingValues, Boolean) -> Unit = { padding, expanded ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val contentModifier = if (expanded) {
                Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxSize()
            } else {
                Modifier.fillMaxSize()
            }
            Box(modifier = contentModifier) {
                if (catalogState.open) {
                    WebsiteCatalogScreen(
                        modifier = Modifier.fillMaxSize(),
                        sourceLabel = catalogState.sourceLabel,
                        pageTitle = catalogState.pageTitle,
                        stations = catalogState.stations,
                        loading = catalogState.loading,
                        resolvingStation = catalogState.resolvingStation,
                        statusMessage = catalogState.statusMessage,
                        query = catalogState.query,
                        onQuery = actions.onWebCatalogQuery,
                        onRefresh = actions.onRefreshCatalog,
                        onPlay = actions.onPlayWebStation,
                        onSaveFavorite = actions.onSaveWebFavorite,
                        favoriteUrls = favoriteCatalogUrls,
                        onBack = actions.onCloseCatalog,
                        sources = sources,
                        selectedSourceFilter = catalogState.selectedSourceFilter,
                        onSelectSourceFilter = actions.onSelectSourceFilter
                    )
                } else {
                    when (activeTab) {
                        AppTab.DISCOVER -> DiscoverScreen(
                            modifier = Modifier.fillMaxSize(),
                            stations = discoverStations,
                            query = discoverQuery,
                            onQuery = actions.onDiscoverQuery,
                            regionFilter = discoverRegion,
                            onRegionFilter = actions.onDiscoverRegion,
                            languageFilter = discoverLanguage,
                            onLanguageFilter = actions.onDiscoverLanguage,
                            genreFilter = discoverGenre,
                            onGenreFilter = actions.onDiscoverGenre,
                            sortOrder = discoverSort,
                            onSortOrder = actions.onDiscoverSort,
                            selectionMode = selectionMode,
                            selectedUrls = selectedUrls,
                            onToggleSelected = actions.onToggleSelected,
                            onSelectAll = actions.onSelectAll,
                            onClearSelection = actions.onClearSelection,
                            onExitSelection = actions.onExitSelection,
                            onPlay = actions.onPlayDiscover,
                            onToggleFavorite = actions.onToggleStationFavorite,
                            onEdit = { editTarget = it },
                            onDelete = { deleteTarget = it },
                            onDeleteSelected = { bulkDeleteTarget = true },
                            onImport = actions.onImportStations,
                            onExport = actions.onExportStations
                        )
                        AppTab.REGIONS -> RegionsScreen(
                            modifier = Modifier.fillMaxSize(),
                            search = regionSearch,
                            onSearch = { regionSearch = it },
                            onOpen = actions.onOpenRegion
                        )
                        AppTab.FAVOURITES -> FavoritesScreen(
                            modifier = Modifier.fillMaxSize(),
                            favorites = favorites,
                            nativeFavorites = nativeFavorites,
                            recentStreams = recentStreams,
                            onOpen = actions.onOpen,
                            onRemove = actions.onRemoveFavorite,
                            onPlayNative = actions.onPlayNativeFavorite,
                            onRemoveNative = actions.onRemoveNativeFavorite,
                            onEditNative = { editTarget = it }
                        )
                        AppTab.FM_RADIO -> FmRadioScreen(modifier = Modifier.fillMaxSize())
                        AppTab.LISTEN -> ListenScreen(
                            modifier = Modifier.fillMaxSize(),
                            sources = sources,
                            onOpenSource = actions.onOpenSource,
                            resumeStation = resumeStation,
                            onPlayResume = actions.onPlayResume,
                            playbackMessage = nowPlaying.playbackMessage,
                            nativeFavorites = nativeFavorites,
                            onPlayNativeFavorite = actions.onPlayNativeFavorite,
                            onOpenRegions = { actions.onTab(AppTab.REGIONS) },
                            onAddStream = actions.onAddStream
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 600.dp

        if (isExpandedWidth) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Vertical + WindowInsetsSides.Start
                    )
                ) {
                    Spacer(Modifier.height(8.dp))
                    StudioNavItems.forEach { (itemTab, icon) ->
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(itemTab.label) } },
                            state = rememberTooltipState()
                        ) {
                            NavigationRailItem(
                                selected = activeTab == itemTab,
                                onClick = { actions.onTab(itemTab) },
                                icon = { Icon(icon, contentDescription = null) },
                                label = {
                                    Text(
                                        text = itemTab.label,
                                        maxLines = 2,
                                        softWrap = true,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
                VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Vertical + WindowInsetsSides.End
                    ),
                    topBar = {
                        if (!catalogState.open) {
                            shellTopBar(
                                TopAppBarDefaults.windowInsets.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.End
                                )
                            )
                        }
                    },
                    bottomBar = {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            nowPlayingBarHost(
                                Modifier.windowInsetsPadding(
                                    WindowInsets.systemBars
                                        .union(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                                )
                            )
                        }
                    }
                ) { padding ->
                    paneContent(padding, true)
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
                topBar = {
                    if (!catalogState.open) {
                        shellTopBar(TopAppBarDefaults.windowInsets)
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        nowPlayingBarHost(Modifier)
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            StudioNavItems.forEach { (itemTab, icon) ->
                                Box(modifier = Modifier.weight(1f)) {
                                    TooltipBox(
                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                        tooltip = { PlainTooltip { Text(itemTab.label) } },
                                        state = rememberTooltipState(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            NavigationBarItem(
                                                selected = activeTab == itemTab,
                                                onClick = { actions.onTab(itemTab) },
                                                icon = { Icon(icon, contentDescription = null) },
                                                label = {
                                                    Text(
                                                        text = itemTab.label,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { padding ->
                paneContent(padding, false)
            }
        }

        // Lazy attachment: only inflate the OnlineRadioFM WebView while active.
        if (isOnlineRadioPlaying && onlineRadioPageUrl.isNotBlank()) {
            OnlineRadioPlayerScreen(
                modifier = Modifier.size(1.dp),
                stationTitle = onlineRadioStationTitle,
                pageUrl = onlineRadioPageUrl,
                muted = onlineRadioMuted,
                onWebViewCreated = actions.onOnlineRadioViewCreated,
                onTitleChanged = actions.onOnlineRadioTitleChanged,
                onPlaybackStateChanged = actions.onOnlineRadioPlaybackStateChanged,
                onPageUrlChanged = actions.onOnlineRadioUrlChanged
            )
        }
    }

    if (showWebsiteSettings) {
        DirectorySourcesDialog(
            sources = sources,
            onSaveSources = actions.onSaveSources,
            onDismiss = { onShowWebsiteSettingsChange(false) }
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            sleepTimerActive = nowPlaying.sleepTimerActive,
            onStartSleepTimer = actions.onStartSleepTimer,
            onCancelSleepTimer = actions.onCancelSleepTimer,
            onDismiss = { showSleepDialog = false }
        )
    }

    if (showExpandedPlayer && nowPlaying.isVisible) {
        ExpandedPlayerSheet(
            state = nowPlaying,
            hasFavorites = hasFavorites,
            onDismiss = { showExpandedPlayer = false },
            onPreviousFavorite = actions.onPreviousFavorite,
            onPrimaryAction = onPrimaryAction,
            onNextFavorite = actions.onNextFavorite,
            onOpenEqualizer = {
                actions.onOpenEqualizer()
                showEqualizer = true
            },
            onOpenSleepTimer = { showSleepDialog = true },
            onStopPlayback = {
                actions.onStopPlayback()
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
            onToggle = actions.onToggleEqualizer,
            onSelectPreset = actions.onSelectEqualizerPreset,
            onBandLevel = actions.onEqualizerBandLevel,
            onBassBoost = actions.onBassBoost,
            onStereoWidth = actions.onStereoWidth,
            onLoudnessBoost = actions.onLoudnessBoost,
            onDismiss = { showEqualizer = false }
        )
    }

    editTarget?.let { target ->
        EditStationDialog(
            station = target,
            onDismiss = { editTarget = null },
            onSave = { updated -> actions.onEditStation(target, updated) },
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
                        actions.onDeleteStation(target)
                    },
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                ) {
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
                        actions.onDeleteSelected()
                    },
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { bulkDeleteTarget = false },
                    modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
