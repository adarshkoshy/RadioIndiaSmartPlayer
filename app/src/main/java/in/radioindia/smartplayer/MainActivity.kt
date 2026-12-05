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
                    onlineRadioActive = onlineRadioActive,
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
                        if (state == "playing" || state == "buffering") {
                            onlineRadioNowPlaying = true
                            if (stationTitle.isBlank() || stationTitle == "OnlineRadioFM station") {
                                stationTitle = onlineRadioStationTitle.ifBlank { "OnlineRadioFM.in" }
                            }
                        }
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
                            Player.STATE_BUFFERING -> "Buffering live audio…"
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
        playbackMessage = "Connecting to $cleanTitle…"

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
            .setArtist("Radio India • Live radio")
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
        if (source.id == "onlineradiofm") {
            activeSourceId = source.id
            prefs.edit { putString("active_source", source.id) }
            catalogViewOpen = false
            openDirectoryStation(source.home, source.label, showNowPlaying = false)
            return
        }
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
        if (isOnlineRadioFmUrl(url)) {
            val stationPage = WebCatalog.hasStationMarker(url)
            openDirectoryStation(url, if (stationPage) "OnlineRadioFM station" else "OnlineRadioFM.in", showNowPlaying = stationPage)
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
        val enabled = enabledSources.filter { it.enabled && it.id != "onlineradiofm" }
        if (enabled.isEmpty()) {
            catalogStatus = "No extractable directory sources are enabled. Open OnlineRadioFM from Listen to browse its own site."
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
                        catalogStatus = "Inspecting embedded player for ${event.station.title}…"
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
        catalogStatus = "Resolving ${station.title}…"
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
    onlineRadioActive: Boolean,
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

            // Keep the OnlineRadioFM site alive in an attached WebView; show it while browsing.
            OnlineRadioPlayerScreen(
                modifier = if (onlineRadioActive) Modifier.fillMaxSize().padding(padding) else Modifier.size(1.dp),
                visible = onlineRadioActive,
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