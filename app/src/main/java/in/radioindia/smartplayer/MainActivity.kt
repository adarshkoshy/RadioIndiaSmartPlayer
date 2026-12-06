package `in`.radioindia.smartplayer

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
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
import `in`.radioindia.smartplayer.ui.AdaptiveAppShell
import `in`.radioindia.smartplayer.ui.RadioIndiaStudioTheme
import `in`.radioindia.smartplayer.ui.defaultRadioRegions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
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

private data class PendingPlayRequest(
    val title: String,
    val url: String,
    val saveFavorite: Boolean,
    val artworkUrl: String,
    val region: String,
    val language: String,
    val genre: String,
    val allowHttpStream: Boolean,
    val directoryPageUrl: String? = null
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
    private var pendingPlayRequest by mutableStateOf<PendingPlayRequest?>(null)

    // Authoritative user-selected station title (never blanked by empty/ICY MediaMetadata)
    // separated from optional ICY/ID3 live track metadata.
    private var stationTitle by mutableStateOf("")
    private var liveTrackTitle by mutableStateOf("")
    private var playingArtworkUrl by mutableStateOf("")
    private var currentStationUrl by mutableStateOf("")
    private var currentErrorDetail by mutableStateOf("")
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
    private var showWebsiteSettings by mutableStateOf(false)

    private var allStationsCache: List<NativeStreamStation> = emptyList()
    private var allStationsByUrl: Map<String, NativeStreamStation> = emptyMap()
    private var resolvedUrlToTitle: Map<String, String> = emptyMap()
    private var resolvedStreamsByPageUrl: Map<String, String> = emptyMap()
    private var discoverJob: Job? = null

    // Mutation guards prevent delayed startup I/O from clobbering early user actions.
    @Volatile private var sourcesEditedByUser = false
    @Volatile private var sourceNavigatedByUser = false
    @Volatile private var favoritesEditedByUser = false
    @Volatile private var playbackStartedByUser = false
    @Volatile private var eqEditedByUser = false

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

    private val webNotificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                RadioPlaybackService.ACTION_WEB_TOGGLE_MUTE -> {
                    if (onlineRadioActive) toggleOnlineRadioMute()
                }
                RadioPlaybackService.ACTION_WEB_STOP -> {
                    if (onlineRadioActive) {
                        stopOnlineRadioSession()
                        clearNativeNowPlayingState(message = "Playback stopped.")
                    }
                }
            }
        }
    }

    private val playbackListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            val controller = mediaController
            if (playing && onlineRadioActive) {
                stopOnlineRadioSession()
            }
            if (onlineRadioActive) return
            isPlaying = playing
            if (playing) {
                streamFailed = false
                isBuffering = false
                currentErrorDetail = ""
                playbackMessage = "Playing live radio."
            } else if (controller?.playbackState == Player.STATE_READY) {
                isBuffering = false
                playbackMessage = "Paused"
            }
        }

        override fun onMediaMetadataChanged(metadata: MediaMetadata) {
            if (onlineRadioActive) return
            val candidate = extractLiveTrackTitle(metadata, stationTitle)
            if (candidate.isNotBlank()) {
                liveTrackTitle = candidate
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem != null && onlineRadioActive) {
                stopOnlineRadioSession()
            }
            if (onlineRadioActive) return
            if (mediaItem == null) {
                val controller = mediaController
                if (controller != null &&
                    controller.playbackState == Player.STATE_IDLE &&
                    controller.playerError == null &&
                    pendingPlayRequest == null &&
                    resolvingStation == null
                ) {
                    clearNativeNowPlayingState(message = "")
                }
                return
            }
            lastMediaItem = mediaItem
            val mediaId = mediaItem.mediaId.takeIf { it.isNotBlank() }
                ?: mediaItem.localConfiguration?.uri?.toString().orEmpty()
            if (mediaId.isNotBlank()) {
                currentStationUrl = mediaId
            }
            liveTrackTitle = ""
            val resolved = resolveAuthoritativeTitle(mediaItem, "")
            if (resolved.isNotBlank()) {
                stationTitle = resolved
            }
            val incomingArt = mediaItem.mediaMetadata.artworkUri?.toString()?.trim().orEmpty()
            if (incomingArt.isNotBlank()) {
                playingArtworkUrl = incomingArt
            }
            if (mediaId.isNotBlank()) {
                refreshTitleFromDbIfNeeded(mediaItem, mediaId)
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
            val detail = error.cause?.localizedMessage?.take(100).orEmpty()
            currentErrorDetail = detail
            streamFailed = true
            isBuffering = false
            isPlaying = false
            playbackMessage = "Could not play this stream (${error.errorCodeName}). " +
                detail.ifBlank { "Check the URL, network and broadcaster availability." } +
                " Tap retry to reconnect."
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (onlineRadioActive) return
            val controller = mediaController
            isBuffering = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_IDLE &&
                controller?.currentMediaItem == null &&
                controller?.playerError == null &&
                resolvingStation == null &&
                pendingPlayRequest == null
            ) {
                clearNativeNowPlayingState(message = "")
                return
            }
            playbackMessage = when (playbackState) {
                Player.STATE_IDLE -> if (controller?.currentMediaItem != null &&
                    controller.playerError == null &&
                    resolvingStation == null &&
                    pendingPlayRequest == null
                ) {
                    "Paused"
                } else {
                    playbackMessage
                }
                Player.STATE_BUFFERING -> "Buffering live audio…"
                Player.STATE_READY -> {
                    streamFailed = false
                    currentErrorDetail = ""
                    if (controller?.isPlaying == true) "Playing live radio." else "Paused"
                }
                Player.STATE_ENDED -> {
                    isPlaying = false
                    "This stream has ended."
                }
                else -> playbackMessage
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("radioindia_player", MODE_PRIVATE)
        stationDao = StationDatabase.get(this).stationDao()

        activeSourceId = savedInstanceState?.getString("activeSource")
            ?: SourceRegistry.DEFAULT_SOURCES.first().id
        currentPage = savedInstanceState?.getString("currentUrl") ?: activeSource.home
        if (!isAllowedWebUrl(currentPage)) currentPage = activeSource.home

        startObservingStationDatabase()
        loadInitialStateAsync(savedInstanceState)
        connectPlaybackController()

        val webFilter = IntentFilter().apply {
            addAction(RadioPlaybackService.ACTION_WEB_TOGGLE_MUTE)
            addAction(RadioPlaybackService.ACTION_WEB_STOP)
        }
        ContextCompat.registerReceiver(
            this,
            webNotificationReceiver,
            webFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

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

            // Guarantee OnlineRadioFM never stays stuck in buffering if cross-origin iframe swallows media events.
            LaunchedEffect(onlineRadioActive, isBuffering, onlineRadioPageUrl) {
                if (onlineRadioActive && isBuffering) {
                    delay(6_000L)
                    if (onlineRadioActive && isBuffering) {
                        isBuffering = false
                        playbackMessage = "Website player active — use page controls if muted/paused"
                    }
                }
            }

            val nowPlayingState = NowPlayingUiState(
                mode = when {
                    onlineRadioActive && onlineRadioNowPlaying -> PlaybackMode.ONLINE_RADIO_FM
                    stationTitle.isNotBlank() || pendingPlayRequest != null || resolvingStation != null ->
                        PlaybackMode.NATIVE_MEDIA3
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
                playbackMessage = playbackMessage,
                stationUrl = if (onlineRadioActive) onlineRadioPageUrl else currentStationUrl,
                errorDetail = currentErrorDetail,
                canSkipFavorites = nativeFavorites.isNotEmpty()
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

            val uiActions = remember {
                RadioUiActions(
                    onTab = { nextTab ->
                        catalogViewOpen = false
                        activeTab = nextTab
                        if (nextTab == AppTab.DISCOVER) updateDiscover()
                    },
                    onOpenSource = { source -> openSourceCatalog(source) },
                    onAddStream = { title, url, artwork, region, language, genre, save ->
                        playAuthorizedStream(title, url, save, artwork, region, language, genre)
                    },
                    onPlayResume = { station -> playFavoriteStation(station) },
                    onPlayNativeFavorite = { station -> playFavoriteStation(station) },
                    onRemoveNativeFavorite = { station -> removeNativeFavorite(station) },
                    onDiscoverQuery = { q ->
                        discoverQuery = q
                        updateDiscover()
                    },
                    onDiscoverRegion = { region ->
                        discoverRegion = region
                        updateDiscover()
                    },
                    onDiscoverLanguage = { language ->
                        discoverLanguage = language
                        updateDiscover()
                    },
                    onDiscoverGenre = { genre ->
                        discoverGenre = genre
                        updateDiscover()
                    },
                    onDiscoverSort = { sort ->
                        discoverSort = sort
                        updateDiscover()
                    },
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
                    onDeleteStation = { station -> deleteStation(station) },
                    onDeleteSelected = { deleteSelectedStations() },
                    onToggleStationFavorite = { station -> toggleStationFavorite(station) },
                    onImportStations = { importLauncher.launch(arrayOf("application/json")) },
                    onExportStations = { exportLauncher.launch("radio-india-stations.json") },
                    onPlayDiscover = { station -> playFavoriteStation(station) },
                    onRetryStream = { retryLastStream() },
                    onStartSleepTimer = { minutes -> startSleepTimer(minutes) },
                    onCancelSleepTimer = { cancelSleepTimer() },
                    onOpenEqualizer = { openEqualizer() },
                    onToggleEqualizer = { enabled -> toggleEqualizer(enabled) },
                    onSelectEqualizerPreset = { index -> selectEqualizerPreset(index) },
                    onEqualizerBandLevel = { band, level -> setEqualizerBand(band, level) },
                    onBassBoost = { strength -> setBassBoost(strength) },
                    onStereoWidth = { strength -> setStereoWidth(strength) },
                    onLoudnessBoost = { milliBels -> setLoudnessBoost(milliBels) },
                    onTogglePlayback = { togglePlayback() },
                    onToggleOnlineRadioMute = { toggleOnlineRadioMute() },
                    onStopPlayback = { closeNowPlaying() },
                    onPreviousFavorite = { moveFavoriteStation(-1) },
                    onNextFavorite = { moveFavoriteStation(1) },
                    onSaveSources = { updated ->
                        sourcesEditedByUser = true
                        val safe = if (updated.none { it.enabled }) {
                            updated.map { it.copy(enabled = true) }
                        } else {
                            updated
                        }
                        enabledSources = safe
                        allowedWebSources = safe
                        lifecycleScope.launch(Dispatchers.IO) {
                            SourceRegistry.save(prefs, safe)
                        }
                        if (safe.none { it.id == activeSourceId && it.enabled }) {
                            activeSourceId = safe.first { it.enabled }.id
                            currentPage = safe.first { it.enabled }.home
                        }
                        rebuildSourceCatalogViews()
                    },
                    onOpen = { url -> openPage(url) },
                    onOpenRegion = { path -> openRegionAcrossSources(path) },
                    onRemoveFavorite = { item -> removeFavorite(item) },
                    onWebCatalogQuery = { q -> webCatalogQuery = q },
                    onSelectSourceFilter = { filter -> selectedSourceFilter = filter },
                    onRefreshCatalog = { refreshActiveCatalog() },
                    onPlayWebStation = { station -> playWebStation(station) },
                    onSaveWebFavorite = { station -> saveWebFavorite(station) },
                    onCloseCatalog = { closeCatalog() },
                    onOnlineRadioViewCreated = { view -> onlineRadioWebView = view },
                    onOnlineRadioTitleChanged = { pageTitle ->
                        if (!onlineRadioActive) return@RadioUiActions
                        val cleaned = pageTitle
                            .substringBefore(" | ")
                            .substringBefore(" - OnlineRadioFM")
                            .trim()
                        if (cleaned.isNotBlank() && !cleaned.contains("onlineradiofm", true)) {
                            onlineRadioStationTitle = cleaned
                            if (onlineRadioNowPlaying) {
                                stationTitle = cleaned
                            }
                            publishOnlineRadioNotification()
                        }
                    },
                    onOnlineRadioUrlChanged = { newUrl ->
                        if (!onlineRadioActive || !isOnlineRadioFmUrl(newUrl)) return@RadioUiActions
                        if (newUrl != onlineRadioPageUrl) {
                            onlineRadioPageUrl = newUrl
                            currentStationUrl = newUrl
                            activeFavoritePageUrl = nativeFavorites.firstOrNull { it.url == newUrl }?.url
                            publishOnlineRadioNotification()
                        }
                    },
                    onOnlineRadioPlaybackStateChanged = { state ->
                        if (!onlineRadioActive) return@RadioUiActions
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
                                publishOnlineRadioNotification()
                            }
                            "buffering" -> {
                                isPlaying = false
                                isBuffering = true
                                streamFailed = false
                                playbackMessage = "OnlineRadioFM website player is buffering."
                                publishOnlineRadioNotification()
                            }
                            "paused" -> {
                                isPlaying = false
                                isBuffering = false
                                playbackMessage = "OnlineRadioFM website player is paused."
                                publishOnlineRadioNotification()
                            }
                            "muted" -> {
                                onlineRadioMuted = true
                                playbackMessage = "OnlineRadioFM is playing muted."
                                publishOnlineRadioNotification()
                            }
                            "unmuted" -> {
                                onlineRadioMuted = false
                                playbackMessage = "OnlineRadioFM website audio is unmuted."
                                publishOnlineRadioNotification()
                            }
                            "error" -> {
                                isPlaying = false
                                isBuffering = false
                                streamFailed = true
                                playbackMessage = "OnlineRadioFM website player reported a media error."
                                publishOnlineRadioNotification()
                            }
                        }
                    }
                )
            }

            RadioIndiaStudioTheme(darkTheme = darkTheme) {
                AdaptiveAppShell(
                    activeTab = activeTab,
                    nowPlaying = nowPlayingState,
                    hasFavorites = nativeFavorites.isNotEmpty(),
                    isOnlineRadioPlaying = onlineRadioActive,
                    showWebsiteSettings = showWebsiteSettings,
                    onShowWebsiteSettingsChange = { showWebsiteSettings = it },
                    catalogState = catalogState,
                    actions = uiActions,
                    favorites = favorites,
                    sources = enabledSources,
                    nativeFavorites = nativeFavorites,
                    recentStreams = recentStreams,
                    discoverStations = discoverStations,
                    discoverQuery = discoverQuery,
                    discoverRegion = discoverRegion,
                    discoverLanguage = discoverLanguage,
                    discoverGenre = discoverGenre,
                    discoverSort = discoverSort,
                    selectionMode = selectionMode,
                    selectedUrls = selectedUrls,
                    resumeStation = resumeStation,
                    eqEnabled = eqEnabled,
                    eqPresetIndex = eqPresetIndex,
                    eqBandLevels = eqBandLevels,
                    bassBoostLevel = bassBoostLevel,
                    stereoWidthLevel = stereoWidthLevel,
                    loudnessBoostLevel = loudnessBoostLevel,
                    onlineRadioPageUrl = onlineRadioPageUrl,
                    onlineRadioStationTitle = onlineRadioStationTitle,
                    onlineRadioMuted = onlineRadioMuted
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        sourceCatalogViews.values.forEach { it.onResume() }
        favoritePreloadViews.values.forEach { it.onResume() }
        onlineRadioWebView?.onResume()

        val controller = mediaController
        if (controller == null || !controller.isConnected) {
            connectPlaybackController()
        } else {
            syncFromController(controller)
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val savedFavs = readFavorites()
            val refreshedResume = readResumeStation()
                ?: stationDao.getRecent().firstOrNull()?.toStation()
            withContext(Dispatchers.Main) {
                if (!favoritesEditedByUser) {
                    favorites = savedFavs
                }
                if (refreshedResume != null) {
                    resumeStation = refreshedResume
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        sourceCatalogViews.values.forEach { it.onPause() }
        favoritePreloadViews.values.forEach { it.onPause() }
        if (!onlineRadioActive) {
            onlineRadioWebView?.onPause()
        }
    }

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? -> if (uri != null) exportCatalogue(uri) }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> if (uri != null) importCatalogue(uri) }

    private fun connectPlaybackController() {
        if (controllerFuture != null) return
        val token = SessionToken(this, ComponentName(this, RadioPlaybackService::class.java))
        val future = MediaController.Builder(this, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (mediaController === controller) {
                        controller.removeListener(playbackListener)
                        mediaController = null
                    }
                    controllerFuture = null
                    isPlaying = false
                    isBuffering = false
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        connectPlaybackController()
                    }
                }
            })
            .buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                controller.removeListener(playbackListener)
                controller.addListener(playbackListener)

                val pending = pendingPlayRequest
                if (pending != null) {
                    pendingPlayRequest = null
                    playAuthorizedStream(
                        title = pending.title,
                        url = pending.url,
                        saveFavorite = pending.saveFavorite,
                        artworkUrl = pending.artworkUrl,
                        region = pending.region,
                        language = pending.language,
                        genre = pending.genre,
                        allowHttpStream = pending.allowHttpStream,
                        directoryPageUrl = pending.directoryPageUrl
                    )
                } else {
                    syncFromController(controller)
                }
            } catch (_: Exception) {
                controllerFuture = null
                playbackMessage = "Could not connect to the background player."
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun syncFromController(controller: MediaController) {
        val currentItem = controller.currentMediaItem
        val error = controller.playerError
        val state = controller.playbackState
        val playing = controller.isPlaying

        val media3Active = playing ||
            state == Player.STATE_BUFFERING ||
            currentItem != null ||
            error != null

        if (media3Active) {
            if (onlineRadioActive) {
                stopOnlineRadioSession()
            }
            if (currentItem != null) {
                lastMediaItem = currentItem
            }
            val mediaId = currentItem?.mediaId?.takeIf { it.isNotBlank() }
                ?: currentItem?.localConfiguration?.uri?.toString().orEmpty()
            if (mediaId.isNotBlank()) {
                currentStationUrl = mediaId
            }

            val mergedTitle = controller.mediaMetadata.title?.toString()?.trim().orEmpty()
            val itemMetaTitle = currentItem?.mediaMetadata?.title?.toString()?.trim().orEmpty()
            val icyLiveCandidate = if (mergedTitle.isNotBlank() && !mergedTitle.equals(itemMetaTitle, ignoreCase = true)) {
                mergedTitle
            } else {
                ""
            }
            if (currentItem != null) {
                val authoritativeTitle = resolveAuthoritativeTitle(currentItem, icyLiveCandidate)
                if (authoritativeTitle.isNotBlank()) {
                    stationTitle = authoritativeTitle
                }
            }
            val existingArt = currentItem?.mediaMetadata?.artworkUri?.toString()?.trim().orEmpty()
            if (existingArt.isNotBlank()) {
                playingArtworkUrl = existingArt
            }
            liveTrackTitle = extractLiveTrackTitle(controller.mediaMetadata, stationTitle)
            isPlaying = playing
            isBuffering = state == Player.STATE_BUFFERING
            streamFailed = error != null
            if (error != null) {
                val detail = error.cause?.localizedMessage?.take(100).orEmpty()
                currentErrorDetail = detail
                playbackMessage = "Could not play this stream (${error.errorCodeName}). " +
                    detail.ifBlank { "Check the URL, network and broadcaster availability." } +
                    " Tap retry to reconnect."
            } else {
                currentErrorDetail = ""
                playbackMessage = when (state) {
                    Player.STATE_IDLE -> if (currentItem != null &&
                        resolvingStation == null &&
                        pendingPlayRequest == null
                    ) {
                        "Paused"
                    } else {
                        playbackMessage
                    }
                    Player.STATE_BUFFERING -> "Buffering live audio…"
                    Player.STATE_READY -> if (playing) "Playing live radio." else "Paused"
                    Player.STATE_ENDED -> "This stream has ended."
                    else -> playbackMessage
                }
            }
            if (currentItem != null && mediaId.isNotBlank()) {
                refreshTitleFromDbIfNeeded(currentItem, mediaId)
            }
        } else if (!onlineRadioActive && pendingPlayRequest == null && resolvingStation == null) {
            clearNativeNowPlayingState(message = "")
        }
    }

    private fun extractLiveTrackTitle(metadata: MediaMetadata, authoritativeStationTitle: String): String {
        val metaTitle = metadata.title?.toString()?.trim().orEmpty()
        val metaArtist = metadata.artist?.toString()?.trim().orEmpty()
        return when {
            metaTitle.isNotBlank() && !metaTitle.equals(authoritativeStationTitle, ignoreCase = true) -> metaTitle
            metaArtist.isNotBlank() &&
                !metaArtist.equals(authoritativeStationTitle, ignoreCase = true) &&
                !metaArtist.equals("Radio India • Live radio", ignoreCase = true) -> metaArtist
            else -> ""
        }
    }

    private fun resolveAuthoritativeTitle(mediaItem: MediaItem?, liveTrackCandidate: String): String {
        if (mediaItem == null) return ""
        val meta = mediaItem.mediaMetadata
        meta.extras?.getString(AutoLibrary.EXTRA_STATION_TITLE)?.trim()
            ?.takeIf { it.isNotBlank() }?.let { return it }
        meta.station?.toString()?.trim()
            ?.takeIf { it.isNotBlank() }?.let { return it }
        val mediaId = mediaItem.mediaId.takeIf { it.isNotBlank() }
            ?: mediaItem.localConfiguration?.uri?.toString().orEmpty()
        if (mediaId.isNotBlank()) {
            allStationsByUrl[mediaId]?.title?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
            resolvedUrlToTitle[mediaId]?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        meta.displayTitle?.toString()?.trim()
            ?.takeIf { it.isNotBlank() }?.let { return it }
        meta.title?.toString()?.trim()
            ?.takeIf {
                it.isNotBlank() &&
                    (liveTrackCandidate.isBlank() || !it.equals(liveTrackCandidate, ignoreCase = true))
            }
            ?.let { return it }
        mediaItem.localConfiguration?.uri?.host?.takeIf { it.isNotBlank() }?.let { return it }
        return "Live Radio"
    }

    private fun refreshTitleFromDbIfNeeded(mediaItem: MediaItem, mediaId: String) {
        val meta = mediaItem.mediaMetadata
        val hasExplicitTitle = !meta.extras?.getString(AutoLibrary.EXTRA_STATION_TITLE).isNullOrBlank() ||
            !meta.station.isNullOrBlank()
        if (hasExplicitTitle) return
        lifecycleScope.launch(Dispatchers.IO) {
            val dbTitle = stationDao.findByUrl(mediaId)?.title?.trim().orEmpty()
            if (dbTitle.isNotBlank()) {
                withContext(Dispatchers.Main) {
                    val activeId = mediaController?.currentMediaItem?.mediaId?.takeIf { it.isNotBlank() }
                        ?: mediaController?.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
                    if (!onlineRadioActive && activeId == mediaId) {
                        stationTitle = dbTitle
                    }
                }
            }
        }
    }

    private fun clearNativeNowPlayingState(message: String) {
        lastMediaItem = null
        currentStationUrl = ""
        currentErrorDetail = ""
        stationTitle = ""
        liveTrackTitle = ""
        playingArtworkUrl = ""
        isPlaying = false
        isBuffering = false
        streamFailed = false
        PlaybackStats.clear()
        playbackMessage = message
    }

    private fun startObservingStationDatabase() {
        lifecycleScope.launch {
            stationDao.observeFavorites()
                .distinctUntilChanged()
                .collect { saved ->
                    val mapped = saved.map { it.toStation() }
                    nativeFavorites = mapped
                    saved.forEach { entity ->
                        val resolved = entity.resolvedStreamUrl.trim()
                        if (resolved.isNotBlank() && entity.url !in preloadedFavoriteStreams) {
                            preloadedFavoriteStreams[entity.url] = listOf(resolved)
                        }
                    }
                    val favoriteUrls = saved.map { it.url }.toSet()
                    preloadedFavoriteStreams.keys.retainAll(favoriteUrls)
                    favoritePreloadQueue.clear()
                    favoritePreloadQueue.addAll(
                        mapped.filter {
                            it.genre.startsWith("directory-page:") &&
                                !isOnlineRadioFmUrl(it.url) &&
                                it.url !in preloadedFavoriteStreams &&
                                !sameUrlPath(it.url, favoritePreloadInFlightUrl)
                        }
                    )
                    startNextFavoritePreload()
                }
        }

        lifecycleScope.launch {
            stationDao.observeRecent()
                .distinctUntilChanged()
                .collect { recent ->
                    recentStreams = recent.map { it.toStation() }
                }
        }

        lifecycleScope.launch {
            stationDao.observeAll()
                .distinctUntilChanged()
                .collect { all ->
                    val mapped = all.map { it.toStation() }
                    allStationsCache = mapped
                    allStationsByUrl = mapped.associateBy { it.url }
                    // A relay can carry several brands, so one resolved stream URL may
                    // belong to more than one station page. Only keep streams owned by
                    // exactly one station and not used as a station key, so a bare stream
                    // lookup cannot title the bar with a different station.
                    val stationUrls = all.map { it.url }.toSet()
                    resolvedUrlToTitle = all
                        .filter { it.resolvedStreamUrl.isNotBlank() && it.title.isNotBlank() }
                        .groupBy { it.resolvedStreamUrl.trim() }
                        .filter { (resolved, rows) -> resolved !in stationUrls && rows.size == 1 }
                        .mapValues { (_, rows) -> rows.first().title.trim() }
                    resolvedStreamsByPageUrl = all
                        .filter { it.resolvedStreamUrl.isNotBlank() }
                        .associate { it.url to it.resolvedStreamUrl.trim() }
                    updateDiscover()
                }
        }
    }

    private fun loadInitialStateAsync(savedInstanceState: Bundle?) {
        val hasSavedActiveSource = savedInstanceState?.getString("activeSource") != null
        val hasSavedUrl = savedInstanceState?.getString("currentUrl") != null

        lifecycleScope.launch(Dispatchers.IO) {
            var loadedSources = SourceRegistry.load(prefs, SourceRegistry.DEFAULT_SOURCES)
            if (loadedSources.none { it.enabled }) {
                loadedSources = SourceRegistry.DEFAULT_SOURCES
                SourceRegistry.save(prefs, loadedSources)
            }
            val savedActiveSource = prefs.getString("active_source", SourceRegistry.DEFAULT_SOURCES.first().id)
                ?: SourceRegistry.DEFAULT_SOURCES.first().id
            val loadedFavorites = readFavorites()
            val loadedEqEnabled = prefs.getBoolean("eq_enabled", false)
            val loadedEqPreset = prefs.getInt("eq_preset", -1)
            val loadedBass = prefs.getInt("fx_bass", 0)
            val loadedStereo = prefs.getInt("fx_widen", 0)
            val loadedLoudness = prefs.getInt("fx_gain_mb", 0)

            migrateLegacyNativeStationsIfPresent()

            val loadedResume = readResumeStation()
                ?: stationDao.getRecent().firstOrNull()?.toStation()

            withContext(Dispatchers.Main) {
                if (!sourcesEditedByUser) {
                    enabledSources = loadedSources
                    allowedWebSources = loadedSources
                    if (!hasSavedActiveSource && !sourceNavigatedByUser) {
                        activeSourceId = loadedSources.firstOrNull { it.id == savedActiveSource && it.enabled }?.id
                            ?: loadedSources.firstOrNull { it.enabled }?.id
                            ?: SourceRegistry.DEFAULT_SOURCES.first().id
                        if (!hasSavedUrl) {
                            val home = activeSource.home
                            currentPage = if (isAllowedWebUrl(home, loadedSources)) home else SourceRegistry.DEFAULT_SOURCES.first().home
                        }
                    }
                }
                if (!favoritesEditedByUser) {
                    favorites = loadedFavorites
                }
                if (!playbackStartedByUser) {
                    resumeStation = loadedResume
                }
                if (!eqEditedByUser) {
                    eqEnabled = loadedEqEnabled
                    eqPresetIndex = loadedEqPreset
                    bassBoostLevel = loadedBass
                    stereoWidthLevel = loadedStereo
                    loudnessBoostLevel = loadedLoudness
                }
            }
        }
    }

    private suspend fun migrateLegacyNativeStationsIfPresent() {
        if (!prefs.contains("native_favorites") && !prefs.contains("recent_streams")) return
        val oldFavorites = readLegacyNativeStreams("native_favorites")
        val oldRecent = readLegacyNativeStreams("recent_streams")
        oldFavorites.forEach {
            val previous = stationDao.findByUrl(it.url)
            stationDao.upsert(
                StationEntity(
                    url = it.url,
                    title = it.title,
                    artworkUrl = it.artworkUrl,
                    isFavorite = true,
                    lastPlayedAt = previous?.lastPlayedAt ?: 0L,
                    region = previous?.region.orEmpty(),
                    language = previous?.language.orEmpty(),
                    genre = previous?.genre.orEmpty(),
                    resolvedStreamUrl = previous?.resolvedStreamUrl.orEmpty()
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
                        ?: (System.currentTimeMillis() - index),
                    region = existing?.region.orEmpty(),
                    language = existing?.language.orEmpty(),
                    genre = existing?.genre.orEmpty(),
                    resolvedStreamUrl = existing?.resolvedStreamUrl.orEmpty()
                )
            )
        }
        prefs.edit { remove("native_favorites").remove("recent_streams") }
    }

    private fun updateDiscover() {
        val snapshot = allStationsCache
        val q = discoverQuery.trim()
        val region = discoverRegion
        val language = discoverLanguage
        val genre = discoverGenre
        val sort = discoverSort
        discoverJob?.cancel()
        discoverJob = lifecycleScope.launch {
            val sorted = withContext(Dispatchers.Default) {
                val filtered = snapshot.filter { station ->
                    (q.isEmpty() || station.title.contains(q, ignoreCase = true)) &&
                        (region.isEmpty() || station.region == region) &&
                        (language.isEmpty() || station.language == language) &&
                        (genre.isEmpty() || station.genre == genre)
                }
                when (sort) {
                    "title_desc" -> filtered.sortedByDescending { it.title.lowercase(Locale.ROOT) }
                    "recent" -> filtered.sortedByDescending { it.lastPlayedAt }
                    else -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
                }
            }
            discoverStations = sorted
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
                        genre = updated.genre,
                        resolvedStreamUrl = destination?.resolvedStreamUrl.orEmpty()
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
                        genre = updated.genre,
                        resolvedStreamUrl = existing?.resolvedStreamUrl.orEmpty()
                    )
                )
            }
        }
    }

    private fun deleteStation(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            stationDao.deleteByUrls(listOf(station.url))
        }
    }

    private fun deleteSelectedStations() {
        val urls = selectedUrls.toList()
        if (urls.isEmpty()) return
        selectionMode = false
        selectedUrls = emptySet()
        lifecycleScope.launch(Dispatchers.IO) {
            stationDao.deleteByUrls(urls)
        }
    }

    private fun toggleStationFavorite(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            val existing = stationDao.findByUrl(station.url) ?: return@launch
            stationDao.upsert(existing.copy(isFavorite = !existing.isFavorite))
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
                            genre = imported.genre,
                            resolvedStreamUrl = existing?.resolvedStreamUrl.orEmpty()
                        )
                    )
                }
                withContext(Dispatchers.Main) {
                    val skipped = if (result.skipped > 0) " (${result.skipped} entries skipped)" else ""
                    playbackMessage = "Imported ${result.stations.size} stations$skipped into your catalogue."
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    playbackMessage = "Import failed. Check the file and try again."
                }
            }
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

    private fun publishOnlineRadioNotification() {
        if (!onlineRadioActive) return
        val title = stationTitle.ifBlank { onlineRadioStationTitle }.ifBlank { "OnlineRadioFM" }
        val intent = Intent(this, RadioPlaybackService::class.java).apply {
            action = RadioPlaybackService.ACTION_SHOW_WEB_NOTIFICATION
            putExtra(RadioPlaybackService.EXTRA_WEB_TITLE, title)
            putExtra(RadioPlaybackService.EXTRA_WEB_SOURCE, "OnlineRadioFM.in")
            putExtra(RadioPlaybackService.EXTRA_WEB_PLAYING, isPlaying || isBuffering)
            putExtra(RadioPlaybackService.EXTRA_WEB_MUTED, onlineRadioMuted)
        }
        runCatching { startService(intent) }
    }

    private fun hideOnlineRadioNotification() {
        val intent = Intent(this, RadioPlaybackService::class.java).apply {
            action = RadioPlaybackService.ACTION_HIDE_WEB_NOTIFICATION
        }
        runCatching { startService(intent) }
    }

    private fun stopOnlineRadioSession() {
        onlineRadioActive = false
        onlineRadioNowPlaying = false
        onlineRadioMuted = false
        onlineRadioPageUrl = ""
        onlineRadioStationTitle = ""
        isBuffering = false
        onlineRadioWebView = null
        hideOnlineRadioNotification()
    }

    private fun playAuthorizedStream(
        title: String,
        url: String,
        saveFavorite: Boolean = false,
        artworkUrl: String = "",
        region: String = "",
        language: String = "",
        genre: String = "",
        allowHttpStream: Boolean = false,
        directoryPageUrl: String? = null
    ) {
        val parsed = url.trim().toUri()
        val allowedScheme = parsed.scheme.equals("https", ignoreCase = true) ||
            (allowHttpStream && parsed.scheme.equals("http", ignoreCase = true))
        if (!allowedScheme || parsed.host.isNullOrBlank()) {
            playbackMessage = "Invalid stream address. The directory did not provide a supported audio URL."
            return
        }

        playbackStartedByUser = true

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
        currentStationUrl = parsed.toString()
        currentErrorDetail = ""
        streamFailed = false
        isBuffering = true
        playbackMessage = "Connecting to $cleanTitle…"

        if (!genre.startsWith("directory-stream:")) {
            activeFavoritePageUrl = nativeFavorites.firstOrNull { it.url == parsed.toString() }?.url
            resolvedStreamCandidates = emptyList()
            resolvedStreamCandidateIndex = 0
        }

        val controller = mediaController
        if (controller == null || !controller.isConnected) {
            pendingPlayRequest = PendingPlayRequest(
                title = cleanTitle,
                url = parsed.toString(),
                saveFavorite = saveFavorite,
                artworkUrl = artwork?.toString().orEmpty(),
                region = region,
                language = language,
                genre = genre,
                allowHttpStream = allowHttpStream,
                directoryPageUrl = directoryPageUrl
            )
            connectPlaybackController()
            return
        }

        pendingPlayRequest = null
        val extras = Bundle().apply {
            putString(AutoLibrary.EXTRA_STATION_TITLE, cleanTitle)
            putString(AutoLibrary.EXTRA_STATION_URL, parsed.toString())
        }
        val sourceLabel = AutoLibrary.sourceLabelFor(genre, directoryPageUrl ?: parsed.toString())
            .ifBlank { "Direct stream" }
        val artistSubtitle = listOf(region.trim(), language.trim(), sourceLabel)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" • ")
            .ifBlank { "Radio India • Live radio" }
        val metadata = MediaMetadata.Builder()
            .setStation(cleanTitle)
            .setTitle(cleanTitle)
            .setSubtitle(artistSubtitle)
            .setArtist(artistSubtitle)
            .setExtras(extras)
            .apply { if (artwork != null) setArtworkUri(artwork) }
            .build()
        val item = MediaItem.Builder()
            .setMediaId(parsed.toString())
            .setUri(parsed)
            .setMediaMetadata(metadata)
            .build()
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

        lifecycleScope.launch(Dispatchers.IO) {
            prefs.edit {
                putString("last_station_title", station.title)
                putString("last_station_url", station.url)
                putString("last_station_artwork", station.artworkUrl)
                putString("last_station_region", station.region)
                putString("last_station_language", station.language)
                putString("last_station_genre", station.genre)
            }

            val pageUrl = directoryPageUrl?.takeIf { it.isNotBlank() && !isOnlineRadioFmUrl(it) }
            val pageRow = pageUrl?.let { stationDao.findByUrl(it) }
            if (pageRow != null) {
                stationDao.upsert(
                    pageRow.copy(
                        title = cleanTitle.ifBlank { pageRow.title },
                        artworkUrl = artwork?.toString()?.takeIf { it.isNotBlank() } ?: pageRow.artworkUrl,
                        isFavorite = saveFavorite || pageRow.isFavorite,
                        lastPlayedAt = System.currentTimeMillis(),
                        resolvedStreamUrl = parsed.toString()
                    )
                )
            } else {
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
                        genre = genre.trim().ifBlank { existing?.genre.orEmpty() },
                        resolvedStreamUrl = existing?.resolvedStreamUrl.orEmpty()
                    )
                )
            }
        }
    }

    private fun removeNativeFavorite(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            stationDao.removeFavorite(station.url)
            stationDao.deleteIfUnused(station.url)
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
        eqEditedByUser = true
        eqEnabled = enabled
        EqualizerManager.setEnabled(enabled)
    }

    private fun selectEqualizerPreset(index: Int) {
        eqEditedByUser = true
        eqPresetIndex = index
        eqBandLevels = EqualizerManager.setPreset(index).ifEmpty { eqBandLevels }
    }

    private fun setEqualizerBand(band: Int, level: Int) {
        eqEditedByUser = true
        eqPresetIndex = -1
        val levels = eqBandLevels.toMutableList()
        while (levels.size <= band) levels.add(0)
        levels[band] = level
        eqBandLevels = levels
        EqualizerManager.setBandLevel(band, level)
    }

    private fun setBassBoost(strength: Int) {
        eqEditedByUser = true
        bassBoostLevel = strength
        AudioEffectsManager.setBassStrength(strength)
    }

    private fun setStereoWidth(strength: Int) {
        eqEditedByUser = true
        stereoWidthLevel = strength
        AudioEffectsManager.setStereoWidth(strength)
    }

    private fun setLoudnessBoost(milliBels: Int) {
        eqEditedByUser = true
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
        resolvedStreamCandidates = emptyList()
        resolvedStreamCandidateIndex = 0
        activeFavoritePageUrl = null
        clearNativeNowPlayingState(message = "")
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
        if (favoritePreloadQueue.isEmpty() && favoritePreloadInFlightUrl == null && favoritePreloadViews.isNotEmpty()) {
            favoritePreloadViews.values.forEach {
                WebCatalog.release(it)
                it.stopLoading()
                it.destroy()
            }
            favoritePreloadViews.clear()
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
        val fallbackTitle = stationTitle.ifBlank { "Live Radio" }
        val metadata = lastMediaItem?.mediaMetadata
            ?: MediaMetadata.Builder()
                .setStation(fallbackTitle)
                .setTitle(fallbackTitle)
                .setExtras(
                    Bundle().apply {
                        putString(AutoLibrary.EXTRA_STATION_TITLE, fallbackTitle)
                        putString(AutoLibrary.EXTRA_STATION_URL, uri.toString())
                    }
                )
                .build()
        val item = MediaItem.Builder()
            .setMediaId(uri.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
        Log.w("RadioPlayback", "Trying candidate ${nextIndex + 1}/${resolvedStreamCandidates.size}: $uri")
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
        lastMediaItem = item
        currentStationUrl = uri.toString()
        currentErrorDetail = ""
        streamFailed = false
        isBuffering = true
        playbackMessage = "Trying alternate stream ${nextIndex + 1}…"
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
        if (controller == null || !controller.isConnected) {
            playbackMessage = "Player is starting. Please try again shortly."
            connectPlaybackController()
            return
        }
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
        currentErrorDetail = ""
        streamFailed = false
        isBuffering = true
        val label = stationTitle.ifBlank { item.mediaMetadata.title?.toString().orEmpty() }
        playbackMessage = "Reconnecting to $label…"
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
            it.stopLoading()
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
        sourceNavigatedByUser = true
        activeSourceId = source.id
        lifecycleScope.launch(Dispatchers.IO) {
            prefs.edit { putString("active_source", source.id) }
        }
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
        sourceNavigatedByUser = true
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
        catalogStatus = "Loading stations from $catalogSourceLabel…"
        WebCatalog.loadListing(view, url)
    }

    /** Load a region concurrently across all enabled directory sources (including OnlineRadioFM.in). */
    private fun openRegionAcrossSources(path: String) {
        val enabled = enabledSources.filter { it.enabled }
        if (enabled.isEmpty()) {
            catalogStatus = "Enable at least one directory source in Settings."
            return
        }
        sourceNavigatedByUser = true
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
        catalogStatus = "Loading stations from ${enabled.size} enabled sources…"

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
                if (sameUrlPath(event.url, favoritePreloadInFlightUrl) ||
                    sameUrlPath(event.url, favoritePreloadInFlightCurrentUrl)
                ) {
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
                "${webStations.size} stations loaded (${regionPendingSources.size} source(s) still loading)…"
            } else if (webStations.isEmpty()) {
                "No stations were found for this region. Try another region or tap Retry."
            } else {
                "${webStations.size} stations loaded across enabled sources" +
                    if (regionSourceFailures > 0) " • $regionSourceFailures source(s) unavailable" else ""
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
                val isPreloading = sameUrlPath(event.station.pageUrl, favoritePreloadInFlightUrl)
                val isActiveUserStation = sameUrlPath(event.station.pageUrl, resolvingStation?.pageUrl)
                if (!isPreloading && !isActiveUserStation) return

                val view = if (isPreloading) {
                    favoritePreloadViews[event.station.sourceId]
                } else {
                    sourceCatalogViews[event.station.sourceId]
                }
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
                        catalogStatus = "Inspecting embedded player for ${event.station.title}…"
                    }
                    WebCatalog.resolveEmbeddedPage(view, event.station, event.pageUrl)
                }
            }
            is CatalogEvent.StreamReady -> {
                val station = event.station
                val distinctStreams = event.streamUrls.distinct()
                val firstResolved = distinctStreams.firstOrNull()
                if (firstResolved != null && !isOnlineRadioFmUrl(station.pageUrl)) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        stationDao.updateResolvedStreamUrl(station.pageUrl, firstResolved)
                    }
                }
                if (sameUrlPath(favoritePreloadInFlightUrl, station.pageUrl)) {
                    preloadedFavoriteStreams[station.pageUrl] = distinctStreams
                    Log.i("RadioPlayback", "Preloaded ${distinctStreams.size} candidate(s) for ${station.title}")
                    favoritePreloadInFlightUrl = null
                    favoritePreloadInFlightCurrentUrl = null
                    if (!sameUrlPath(resolvingStation?.pageUrl, station.pageUrl)) {
                        startNextFavoritePreload()
                        return
                    }
                }
                if (!sameUrlPath(resolvingStation?.pageUrl, station.pageUrl)) return
                resolvingStation = null
                resolvingCurrentUrl = null
                catalogStatus = ""
                activeFavoritePageUrl = station.pageUrl
                resolvedStreamCandidates = distinctStreams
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
                        allowHttpStream = true,
                        directoryPageUrl = station.pageUrl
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
                if (sameUrlPath(favoritePreloadInFlightUrl, event.url) ||
                    sameUrlPath(favoritePreloadInFlightCurrentUrl, event.url)
                ) {
                    val requestedByUser = sameUrlPath(resolvingStation?.pageUrl, favoritePreloadInFlightUrl)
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
        activeFavoritePageUrl = station.url.takeIf { url -> nativeFavorites.any { it.url == url } }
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
            val cached = preloadedFavoriteStreams[station.url]
                ?: resolvedStreamsByPageUrl[station.url]?.let { listOf(it) }
                ?: emptyList()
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
                    allowHttpStream = true,
                    directoryPageUrl = station.url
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
        playbackStartedByUser = true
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
        currentStationUrl = url
        currentErrorDetail = ""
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
        if (showNowPlaying) publishOnlineRadioNotification()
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
        publishOnlineRadioNotification()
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
                val cachedResolved = if (!isOnlineRadioFmUrl(station.pageUrl)) {
                    preloadedFavoriteStreams[station.pageUrl]?.firstOrNull()
                        ?: resolvedStreamsByPageUrl[station.pageUrl]
                        ?: existing?.resolvedStreamUrl.orEmpty()
                } else {
                    ""
                }
                stationDao.upsert(
                    StationEntity(
                        url = station.pageUrl,
                        title = station.title,
                        artworkUrl = station.artworkUrl,
                        isFavorite = true,
                        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                        region = existing?.region.orEmpty(),
                        language = existing?.language.orEmpty(),
                        genre = "directory-page:${station.sourceId}",
                        resolvedStreamUrl = cachedResolved
                    )
                )
            }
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
        val cached = preloadedFavoriteStreams[station.pageUrl]
            ?: resolvedStreamsByPageUrl[station.pageUrl]?.let { listOf(it) }
            ?: emptyList()
        if (cached.isNotEmpty()) {
            resolvedStreamCandidates = cached
            resolvedStreamCandidateIndex = 0
            playAuthorizedStream(
                title = station.title,
                url = cached.first(),
                saveFavorite = false,
                artworkUrl = station.artworkUrl,
                genre = "directory-stream:${station.sourceId}",
                allowHttpStream = true,
                directoryPageUrl = station.pageUrl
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
        catalogStatus = "Resolving ${station.title}…"
        if (sameUrlPath(favoritePreloadInFlightUrl, station.pageUrl)) return
        WebCatalog.resolveStation(view, station)
    }

    private fun removeFavorite(item: SavedStation) {
        favoritesEditedByUser = true
        val updated = favorites.filterNot { it.url == item.url }
        favorites = updated
        lifecycleScope.launch(Dispatchers.IO) {
            writeFavorites(updated)
        }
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

    private fun writeFavorites(list: List<SavedStation>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("title", it.title).put("url", it.url)) }
        prefs.edit { putString("favorites", a.toString()) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("activeSource", activeSourceId)
        outState.putString("currentUrl", webCatalogUrl.ifBlank { currentPage })
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(webNotificationReceiver) }
        mediaController?.removeListener(playbackListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        cancelSleepTimer()
        mediaController = null
        stopOnlineRadioSession()
        rebuildSourceCatalogViews()
        favoritePreloadViews.values.forEach {
            WebCatalog.release(it)
            it.stopLoading()
            it.destroy()
        }
        favoritePreloadViews.clear()
        super.onDestroy()
    }
}
