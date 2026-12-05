package `in`.radioindia.smartplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import `in`.radioindia.smartplayer.data.StationDatabase
import `in`.radioindia.smartplayer.data.StationEntity
import coil.compose.AsyncImage
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private const val RADIO_HOME = "https://www.radioindia.in"

/**
 * v2.6: website sources embedded through the WebView. Each source keeps its
 * own host allow-list; navigation outside those hosts is blocked. Stream
 * URLs are never scraped from these sites — they remain playback surfaces.
 */
private val WEB_SOURCES = listOf(
    WebSource("radioindia", "RadioIndia.in", RADIO_HOME, listOf("www.radioindia.in", "radioindia.in")),
    WebSource("radiosindia", "RadiosIndia.com", "https://radiosindia.com", listOf("radiosindia.com", "www.radiosindia.com")),
    WebSource("onlineradiofm", "OnlineRadioFM.in", "https://onlineradiofm.in/stations", listOf("onlineradiofm.in", "www.onlineradiofm.in"))
)

private var allowedWebSources: List<WebSource> = WEB_SOURCES

/** True when the URL belongs to a currently enabled directory source. */
private fun isAllowedWebUrl(url: String, sources: List<WebSource> = allowedWebSources): Boolean {
    val uri = Uri.parse(url)
    if (uri.scheme != "https") return false
    val host = uri.host ?: return false
    return sources.filter { it.enabled }.any { source ->
        source.hosts.any { it.equals(host, ignoreCase = true) }
    }
}

/** Compact, human-readable URL for list rows (strips the scheme). */
private fun prettyUrl(url: String): String =
    url.removePrefix("https://").removePrefix("http://")

private fun isOnlineRadioFmUrl(url: String): Boolean =
    Uri.parse(url).host.orEmpty().endsWith("onlineradiofm.in", ignoreCase = true)

data class SavedStation(val title: String, val url: String)

private val regionLanguages = mapOf(
    "All India" to "Hindi English",
    "Kerala" to "Malayalam",
    "Tamil Nadu" to "Tamil",
    "Karnataka" to "Kannada",
    "Andhra Pradesh" to "Telugu",
    "Telangana" to "Telugu Urdu",
    "Maharashtra" to "Marathi Hindi",
    "Goa" to "Konkani Marathi",
    "Gujarat" to "Gujarati",
    "Punjab" to "Punjabi",
    "Delhi" to "Hindi Punjabi English",
    "Rajasthan" to "Hindi Rajasthani",
    "Uttar Pradesh" to "Hindi Urdu",
    "West Bengal" to "Bengali",
    "Assam" to "Assamese Bengali",
    "Odisha" to "Odia",
    "Bihar" to "Hindi Maithili Bhojpuri",
    "Haryana" to "Hindi Haryanvi",
    "Himachal Pradesh" to "Hindi Pahari",
    "Jharkhand" to "Hindi Santali",
    "Madhya Pradesh" to "Hindi",
    "Uttarakhand" to "Hindi Garhwali Kumaoni"
)

private val regionLinks = listOf(
    "All India" to "/",
    "Kerala" to "/radio/kerala",
    "Tamil Nadu" to "/radio/tamil-nadu",
    "Karnataka" to "/radio/karnataka",
    "Andhra Pradesh" to "/radio/andhra-pradesh",
    "Telangana" to "/radio/telangana",
    "Maharashtra" to "/radio/maharashtra",
    "Goa" to "/radio/goa",
    "Gujarat" to "/radio/gujarat",
    "Punjab" to "/radio/punjab",
    "Delhi" to "/radio/national-capital-territory-of-delhi",
    "Rajasthan" to "/radio/rajasthan",
    "Uttar Pradesh" to "/radio/uttar-pradesh",
    "West Bengal" to "/radio/west-bengal",
    "Assam" to "/radio/assam",
    "Odisha" to "/radio/odisha",
    "Bihar" to "/radio/bihar",
    "Haryana" to "/radio/haryana",
    "Himachal Pradesh" to "/radio/himachal-pradesh",
    "Jharkhand" to "/radio/jharkhand",
    "Madhya Pradesh" to "/radio/madhya-pradesh",
    "Uttarakhand" to "/radio/uttarakhand"
)

class MainActivity : ComponentActivity() {
    // v3.0: the site runs in a hidden WebView; the UI is fully native.
    private var catalogWebView: WebView? = null
    private val regionCatalogViews = mutableMapOf<String, WebView>()
    private val favoritePreloadViews = mutableMapOf<String, WebView>()
    private val regionPendingSources = mutableSetOf<String>()
    private val regionCollectedStations = mutableListOf<WebStation>()
    private var regionSourceFailures = 0
    private var currentRegionPath = "/"
    private var webStations by mutableStateOf<List<WebStation>>(emptyList())
    private var webCatalogTitle by mutableStateOf("")
    private var webCatalogUrl by mutableStateOf("")
    private var webCatalogLoading by mutableStateOf(false)
    private var webCatalogQuery by mutableStateOf("")
    private var resolvingStation by mutableStateOf<WebStation?>(null)
    private var catalogStatus by mutableStateOf("")
    private var catalogViewOpen by mutableStateOf(false)
    private var onlineRadioActive by mutableStateOf(false)
    private var onlineRadioNowPlaying by mutableStateOf(false)
    private var onlineRadioMuted by mutableStateOf(false)
    private var onlineRadioPageUrl by mutableStateOf("")
    private var onlineRadioStationTitle by mutableStateOf("")
    private var onlineRadioWebView: WebView? = null
    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var playingTitle by mutableStateOf("")
    private var playingArtworkUrl by mutableStateOf("")
    private var isPlaying by mutableStateOf(false)
    // v2.7: playback health state for the mini-player indicator and retry.
    private var isBuffering by mutableStateOf(false)
    private var streamFailed by mutableStateOf(false)
    private var lastMediaItem: MediaItem? = null
    private var resolvedStreamCandidates: List<String> = emptyList()
    private var resolvedStreamCandidateIndex: Int = 0
    private val preloadedFavoriteStreams = mutableMapOf<String, List<String>>()
    private val favoritePreloadQueue = ArrayDeque<NativeStreamStation>()
    private var favoritePreloadInFlightUrl: String? = null
    private var favoritePreloadInFlightCurrentUrl: String? = null
    private var activeFavoritePageUrl: String? = null
    private var resumeStation by mutableStateOf<NativeStreamStation?>(null)
    private var playbackMessage by mutableStateOf("Add a broadcaster-authorized stream URL for native background playback.")
    private var enabledSources by mutableStateOf(WEB_SOURCES)
    private var activeSourceId by mutableStateOf(WEB_SOURCES.first().id)
    private val activeSource: WebSource
        get() = enabledSources.firstOrNull { it.id == activeSourceId } ?: enabledSources.firstOrNull { it.enabled } ?: WEB_SOURCES.first()
    private var currentPage by mutableStateOf(WEB_SOURCES.first().home)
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
    private var activeTab by mutableStateOf("Listen")
    // v2.8: equalizer state shared with the audio engine in the service.
    private var eqEnabled by mutableStateOf(false)
    private var eqPresetIndex by mutableIntStateOf(-1)
    private var eqBandLevels by mutableStateOf<List<Int>>(emptyList())
    // v2.9: sound boost state (bass / stereo width / loudness gain).
    private var bassBoostLevel by mutableStateOf(0)
    private var stereoWidthLevel by mutableStateOf(0)
    private var loudnessBoostLevel by mutableStateOf(0)
    private lateinit var prefs: SharedPreferences
    private lateinit var stationDao: `in`.radioindia.smartplayer.data.StationDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("radioindia_player", MODE_PRIVATE)
        enabledSources = SourceRegistry.load(prefs, WEB_SOURCES)
        allowedWebSources = enabledSources
        if (enabledSources.none { it.enabled }) {
            enabledSources = WEB_SOURCES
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
            ?: prefs.getString("active_source", WEB_SOURCES.first().id)
            ?: WEB_SOURCES.first().id
        currentPage = savedInstanceState?.getString("currentUrl") ?: activeSource.home
        if (!isAllowedWebUrl(currentPage)) currentPage = activeSource.home
        createHiddenCatalogWebView(currentPage)
        connectPlaybackController()
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4102)
        }

        setContent {
            RadioIndiaTheme {
                RadioIndiaApp(
                    tab = activeTab,
                    currentTitle = currentTitle,
                    currentPage = currentPage,
                    webStations = webStations,
                    webCatalogTitle = webCatalogTitle,
                    webCatalogLoading = webCatalogLoading,
                    resolvingStation = resolvingStation,
                    catalogStatus = catalogStatus,
                    webCatalogQuery = webCatalogQuery,
                    onWebCatalogQuery = { webCatalogQuery = it },
                    onReloadCatalog = { loadCatalog(webCatalogUrl.ifBlank { activeSource.home }) },
                    onPlayWebStation = { playWebStation(it) },
                    onSaveWebFavorite = { saveWebFavorite(it) },
                    catalogViewOpen = catalogViewOpen,
                    onCloseCatalog = { catalogViewOpen = false },
                    onlineRadioActive = onlineRadioActive,
                    onlineRadioNowPlaying = onlineRadioNowPlaying,
                    onlineRadioMuted = onlineRadioMuted,
                    onlineRadioPageUrl = onlineRadioPageUrl,
                    onlineRadioStationTitle = onlineRadioStationTitle,
                    onOnlineRadioViewCreated = { onlineRadioWebView = it },
                    onToggleOnlineRadioMute = { toggleOnlineRadioMute() },
                    onOnlineRadioTitleChanged = { pageTitle ->
                        val cleaned = pageTitle.substringBefore(" | ").substringBefore(" - OnlineRadioFM").trim()
                        if (cleaned.isNotBlank() && !cleaned.contains("onlineradiofm", true)) {
                            onlineRadioStationTitle = cleaned
                            if (onlineRadioNowPlaying) playingTitle = cleaned
                        }
                    },
                    onOnlineRadioPlaybackStateChanged = { state ->
                        when (state) {
                            "playing" -> { isPlaying = true; isBuffering = false; streamFailed = false; playbackMessage = if (onlineRadioMuted) "OnlineRadioFM is playing muted." else "OnlineRadioFM website player is playing." }
                            "buffering" -> { isPlaying = false; isBuffering = true; streamFailed = false; playbackMessage = "OnlineRadioFM website player is buffering." }
                            "paused" -> { isPlaying = false; isBuffering = false; playbackMessage = "OnlineRadioFM website player is paused." }
                            "muted" -> { onlineRadioMuted = true; playbackMessage = "OnlineRadioFM is playing muted." }
                            "unmuted" -> { onlineRadioMuted = false; playbackMessage = "OnlineRadioFM website audio is unmuted." }
                            "error" -> { isPlaying = false; isBuffering = false; streamFailed = true; playbackMessage = "OnlineRadioFM website player reported a media error." }
                        }
                    },
                    favorites = favorites,
                    playingTitle = playingTitle,
                    playingArtworkUrl = playingArtworkUrl,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    streamFailed = streamFailed,
                    playbackMessage = playbackMessage,
                    sources = enabledSources,
                    onSaveSources = { updated ->
                        val safe = if (updated.none { it.enabled }) updated.map { it.copy(enabled = true) } else updated
                        enabledSources = safe
                        allowedWebSources = safe
                        SourceRegistry.save(prefs, safe)
                        if (safe.none { it.id == activeSourceId && it.enabled }) {
                            activeSourceId = safe.first { it.enabled }.id
                            currentPage = safe.first { it.enabled }.home
                        }
                        createHiddenCatalogWebView(currentPage)
                    },
                    activeSourceId = activeSourceId,
                    onSourceChange = { switchSource(it) },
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
                        selectedUrls = if (station.url in selectedUrls) selectedUrls - station.url
                        else selectedUrls + station.url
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
                        playAuthorizedStream(it.title, it.url, false, it.artworkUrl, it.region, it.language, it.genre)
                    },
                    resumeStation = resumeStation,
                    onPlayResume = {
                        playAuthorizedStream(it.title, it.url, false, it.artworkUrl, it.region, it.language, it.genre,
                            allowHttpStream = it.genre.startsWith("directory-stream:"))
                    },
                    onRetryStream = { retryLastStream() },
                    sleepTimerActive = sleepTimerActive,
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
                    onStopPlayback = { closeNowPlaying() },
                    onPreviousFavorite = { moveFavoriteStation(-1) },
                    onNextFavorite = { moveFavoriteStation(1) },
                    onPageChanged = { openPage(it) },
                    onTitleChanged = { currentTitle = it },
                    onTab = {
                        activeTab = it
                        if (it == "Discover") updateDiscover()
                    },
                    onOpen = { openPage(it) },
                    onOpenRegion = { openRegionAcrossSources(it) },
                    currentRegionPath = currentRegionPath,
                    onFavoriteCurrent = { toggleCurrentFavorite() },
                    onRemoveFavorite = { removeFavorite(it) }
                )
            }
        }
    }

    /**
     * v2.5 station management: import and export the native catalogue through
     * the system file picker (SAF). Export creates a JSON file the user owns;
     * import reads any file the user picks and merges valid HTTPS entries.
     */
    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? -> if (uri != null) exportCatalogue(uri) }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> if (uri != null) importCatalogue(uri) }

    private fun connectPlaybackController() {
        val token = SessionToken(this, android.content.ComponentName(this, RadioPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try {
                mediaController = controllerFuture?.get()
                mediaController?.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        if (!onlineRadioActive) {
                            isPlaying = playing
                            if (playing) streamFailed = false
                        }
                    }
                    override fun onMediaMetadataChanged(metadata: MediaMetadata) {
                        if (!onlineRadioActive) playingTitle = metadata.title?.toString().orEmpty()
                    }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (!onlineRadioActive) playingTitle = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                    }
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        if (onlineRadioActive) return
                        val failedUri = mediaController?.currentMediaItem?.localConfiguration?.uri
                        Log.e("RadioPlayback", "Playback failed: code=${error.errorCode} name=${error.errorCodeName} uri=$failedUri cause=${error.cause}", error)
                        if (tryNextResolvedStreamCandidate()) return
                        val detail = error.cause?.localizedMessage?.take(100)
                        streamFailed = true
                        isBuffering = false
                        isPlaying = false
                        playbackMessage = "Could not play this stream (${error.errorCodeName}). " +
                            (detail ?: "Check the URL, network and broadcaster availability.") +
                            " Tap the retry button to reconnect."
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
                playbackMessage = "Native player ready. Use a stream URL you are permitted to play."
            } catch (_: Exception) {
                playbackMessage = "Could not connect to the background player."
            }
        }, { it.run() })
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
            favoritePreloadQueue.addAll(saved.map { it.toStation() }
                .filter { it.genre.startsWith("directory-page:") && it.url !in preloadedFavoriteStreams &&
                    it.url != favoritePreloadInFlightUrl })
            updateDiscover()
            startNextFavoritePreload()
        }
    }

    /** Runs the Discover name search plus region, language and genre filters. */
    private fun updateDiscover() {
        lifecycleScope.launch {
            val results = withContext(Dispatchers.IO) {
                stationDao.searchStations(discoverQuery.trim(), discoverRegion, discoverLanguage, discoverGenre)
            }
            val sorted = when (discoverSort) {
                "title_desc" -> results.sortedByDescending { it.title.lowercase() }
                "recent" -> results.sortedByDescending { it.lastPlayedAt }
                else -> results.sortedBy { it.title.lowercase() }
            }
            discoverStations = sorted.map { it.toStation() }
        }
    }

    /** v2.5: saves edited station fields, keeping favourite flag and history. */
    private fun saveEditedStation(original: NativeStreamStation, updated: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            if (updated.url != original.url) {
                // Moving to a different stream URL: the URL is the primary key,
                // so merge into the destination row and drop the old one.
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

    /** v2.5: deletes one station including favourite flag and history. */
    private fun deleteStation(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            stationDao.deleteByUrls(listOf(station.url))
            loadNativeStations()
        }
    }

    /** v2.5: deletes every station ticked in the Discover multi-select mode. */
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

    /** v2.5: favourite toggle straight from the Discover list. */
    private fun toggleStationFavorite(station: NativeStreamStation) {
        lifecycleScope.launch(Dispatchers.IO) {
            val existing = stationDao.findByUrl(station.url) ?: return@launch
            stationDao.upsert(existing.copy(isFavorite = !existing.isFavorite))
            loadNativeStations()
        }
    }

    /** v2.5: writes the whole catalogue as JSON to a user-chosen file. */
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

    /** v2.5: merges stations from a user-chosen JSON file into the catalogue. */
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
                            // Import merges: existing favourite flags and history win.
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
                    playbackMessage =
                        "Imported ${result.stations.size} stations$skipped into your catalogue."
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
                stationDao.upsert(StationEntity(it.url, it.title, it.artworkUrl, true, previous?.lastPlayedAt ?: 0L))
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
            prefs.edit().remove("native_favorites").remove("recent_streams").apply()
            loadNativeStations()
        }
    }

    private fun readLegacyNativeStreams(key: String): List<NativeStreamStation> = try {
        val array = JSONArray(prefs.getString(key, "[]"))
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            NativeStreamStation(item.getString("title"), item.getString("url"), item.optString("artworkUrl", ""))
        }
    } catch (_: Exception) { emptyList() }

    /** v2.7: last played station remembered across restarts for the resume chip. */
    private fun readResumeStation(): NativeStreamStation? {
        val url = prefs.getString("last_station_url", null) ?: return null
        val savedGenre = prefs.getString("last_station_genre", "").orEmpty()
        if (!url.startsWith("https://") && !(url.startsWith("http://") && savedGenre.startsWith("directory-stream:"))) return null
        return NativeStreamStation(
            title = prefs.getString("last_station_title", "").orEmpty(),
            url = url,
            artworkUrl = prefs.getString("last_station_artwork", "").orEmpty(),
            region = prefs.getString("last_station_region", "").orEmpty(),
            language = prefs.getString("last_station_language", "").orEmpty(),
            genre = savedGenre
        )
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
        val parsed = Uri.parse(url.trim())
        val allowedScheme = parsed.scheme == "https" || (allowHttpStream && parsed.scheme == "http")
        if (!allowedScheme || parsed.host.isNullOrBlank()) {
            playbackMessage = "Invalid stream address. The directory did not provide a supported audio URL."
            return
        }
        val controller = mediaController
        if (controller == null) {
            playbackMessage = "Player is starting. Please try again shortly."
            return
        }
        val artwork = Uri.parse(artworkUrl.trim()).takeIf {
            artworkUrl.isNotBlank() && it.scheme == "https" && !it.host.isNullOrBlank()
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title.trim())
            .setArtist("Radio India • Live radio")
            .apply { if (artwork != null) setArtworkUri(artwork) }
            .build()
        val item = MediaItem.Builder().setUri(parsed).setMediaMetadata(metadata).build()
        if (!genre.startsWith("directory-stream:")) {
            activeFavoritePageUrl = nativeFavorites.firstOrNull { it.url == parsed.toString() }?.url
            resolvedStreamCandidates = emptyList()
            resolvedStreamCandidateIndex = 0
        }
        Log.i("RadioPlayback", "Starting stream title=$title uri=$parsed")
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
        lastMediaItem = item
        streamFailed = false
        playingTitle = title.trim()
        playingArtworkUrl = artwork?.toString().orEmpty()
        playbackMessage = "Connecting to ${title.trim()}…"
        // v2.7: remember the stream so the Listen tab can offer to resume it.
        val station = NativeStreamStation(
            title = title.trim(),
            url = parsed.toString(),
            artworkUrl = artwork?.toString().orEmpty(),
            region = region.trim(),
            language = language.trim(),
            genre = genre.trim()
        )
        resumeStation = station
        prefs.edit()
            .putString("last_station_title", station.title)
            .putString("last_station_url", station.url)
            .putString("last_station_artwork", station.artworkUrl)
            .putString("last_station_region", station.region)
            .putString("last_station_language", station.language)
            .putString("last_station_genre", station.genre)
            .apply()
        lifecycleScope.launch(Dispatchers.IO) {
            val existing = stationDao.findByUrl(parsed.toString())
            stationDao.upsert(
                StationEntity(
                    url = parsed.toString(),
                    title = title.trim(),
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

    /** v2.8: loads stored band levels the first time the equalizer opens. */
    private fun openEqualizer() {
        if (EqualizerManager.attached && eqBandLevels.size != EqualizerManager.bandCount) {
            eqBandLevels = if (eqPresetIndex >= 0) EqualizerManager.currentLevels()
            else (0 until EqualizerManager.bandCount).map { prefs.getInt("eq_band_$it", 0) }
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

    // v2.9: sound boost levels (bass / stereo width / loudness gain).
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
        mediaController?.run {
            playWhenReady = false
            stop()
            clearMediaItems()
        }
        catalogWebView?.let(WebCatalog::stopMedia)
        onlineRadioWebView?.let(WebCatalog::stopMedia)
        if (onlineRadioActive) activeTab = "Listen"
        onlineRadioActive = false
        onlineRadioNowPlaying = false
        onlineRadioMuted = false
        onlineRadioPageUrl = ""
        onlineRadioStationTitle = ""
        onlineRadioWebView = null
        regionCatalogViews.values.forEach(WebCatalog::stopMedia)
        favoritePreloadViews.values.forEach(WebCatalog::stopMedia)
        lastMediaItem = null
        resolvedStreamCandidates = emptyList()
        resolvedStreamCandidateIndex = 0
        activeFavoritePageUrl = null
        playingTitle = ""
        playingArtworkUrl = ""
        isPlaying = false
        isBuffering = false
        streamFailed = false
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

    /** Resolve saved directory pages in the background without starting audio. */
    private fun startNextFavoritePreload() {
        if (favoritePreloadInFlightUrl != null) return
        while (favoritePreloadQueue.isNotEmpty()) {
            val station = favoritePreloadQueue.removeFirst()
            if (station.url in preloadedFavoriteStreams || !station.genre.startsWith("directory-page:")) continue
            val sourceId = station.genre.removePrefix("directory-page:")
            if (isOnlineRadioFmUrl(station.url)) continue
            val source = enabledSources.firstOrNull { it.id == sourceId && it.enabled } ?: continue
            val hosts = enabledSources.filter { it.enabled }.flatMap { it.hosts }.distinct()
            val view = favoritePreloadViews[sourceId] ?: WebCatalog.create(
                this, sourceId, ::onCatalogEvent, hosts
            ).also { favoritePreloadViews[sourceId] = it }
            favoritePreloadInFlightUrl = station.url
            favoritePreloadInFlightCurrentUrl = station.url
            Log.i("RadioPlayback", "Preloading favourite station page: ${station.title}")
            WebCatalog.resolveStation(view, WebStation(station.title, station.url, station.artworkUrl, sourceId))
            return
        }
    }

    /** Try the next URL exposed by the directory when a candidate is dead or blocked. */
    private fun tryNextResolvedStreamCandidate(): Boolean {
        val controller = mediaController ?: return false
        val nextIndex = resolvedStreamCandidateIndex + 1
        if (nextIndex >= resolvedStreamCandidates.size) return false
        val nextUrl = resolvedStreamCandidates[nextIndex]
        val uri = Uri.parse(nextUrl)
        if ((uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank()) {
            resolvedStreamCandidateIndex = nextIndex
            return tryNextResolvedStreamCandidate()
        }
        resolvedStreamCandidateIndex = nextIndex
        val metadata = lastMediaItem?.mediaMetadata
            ?: MediaMetadata.Builder().setTitle(playingTitle).build()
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

    /** v2.7: one-tap reconnect for the most recent stream after a failure. */
    private fun retryLastStream() {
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
        playbackMessage = "Reconnecting to ${playingTitle.ifBlank { item.mediaMetadata.title?.toString().orEmpty() }}…"
    }

    /** v2.6: switches the embedded website between the supported sources. */
    private fun switchSource(sourceId: String) {
        val source = enabledSources.firstOrNull { it.id == sourceId && it.enabled } ?: return
        if (source.id == activeSourceId) return
        activeSourceId = source.id
        prefs.edit().putString("active_source", source.id).apply()
        currentPage = source.home
        currentTitle = source.label
        catalogViewOpen = false
        webStations = emptyList()
        webCatalogQuery = ""
        loadCatalog(source.home)
    }

    private fun openPage(url: String) {
        if (!isAllowedWebUrl(url)) return
        activeTab = "Listen"
        currentTitle = Uri.parse(url).host ?: activeSource.label
        catalogViewOpen = true
        loadCatalog(url)
    }

    /**
     * v3.0: creates the hidden, invisible WebView that reads the directory
     * pages. It is never shown and plays no audio; the native grid renders
     * its output.
     */
    private fun createHiddenCatalogWebView(url: String) {
        catalogWebView?.let { WebCatalog.release(it); it.destroy() }
        catalogWebView = WebCatalog.create(this, activeSourceId, ::onCatalogEvent, enabledSources.filter { it.enabled }.flatMap { it.hosts }.distinct())
        loadCatalog(url)
    }

    /** Loads a directory page into the hidden WebView for extraction. */
    private fun loadCatalog(url: String) {
        if (!isAllowedWebUrl(url)) return
        if (isOnlineRadioFmUrl(url)) {
            webCatalogUrl = url
            webStations = emptyList()
            webCatalogLoading = false
            val isStationPage = WebCatalog.hasStationMarker(url)
            openDirectoryStation(url, if (isStationPage) "OnlineRadioFM station" else "OnlineRadioFM.in", isStationPage)
            return
        }
        val samePage = url == webCatalogUrl && webStations.isNotEmpty()
        webCatalogLoading = !samePage
        if (!samePage) webStations = emptyList()
        webCatalogUrl = url
        catalogStatus = ""
        catalogWebView?.let { WebCatalog.loadListing(it, url) }
    }

    /** Hidden-WebView events: listings, resolved streams, failures. */
    private fun onCatalogEvent(event: CatalogEvent) {
        when (event) {
            is CatalogEvent.Listing -> {
                webCatalogLoading = false
                webCatalogUrl = event.url
                webCatalogTitle = event.pageTitle
                if (event.stations.isEmpty()) {
                    catalogStatus = "No station cards found on this page. Try the reload button."
                } else {
                    webStations = event.stations
                    catalogStatus = "${event.stations.size} stations read in the background."
                }
                currentTitle = event.pageTitle.ifBlank { activeSource.label }
                currentPage = event.url
            }
            is CatalogEvent.EmbeddedPage -> {
                val view = favoritePreloadViews[event.station.sourceId] ?: regionCatalogViews[event.station.sourceId] ?: catalogWebView
                if (view == null) {
                    resolvingStation = null
                    catalogStatus = "Could not open the station embedded player."
                } else {
                    if (favoritePreloadInFlightUrl == event.station.pageUrl) {
                        favoritePreloadInFlightCurrentUrl = event.pageUrl
                        Log.i("RadioPlayback", "Following embedded player while preloading ${event.station.title}")
                    } else {
                        catalogStatus = "Inspecting embedded player for " + event.station.title + "…"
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
                resolvingStation = null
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
                    catalogStatus = "No usable stream candidates were found."
                }
                // After resolving one station, restore the listing view.
                loadCatalog(webCatalogUrl)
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
                val failedStation = resolvingStation
                resolvingStation = null
                webCatalogLoading = false
                streamFailed = true
                isBuffering = false
                isPlaying = false
                if (failedStation != null) playingTitle = failedStation.title
                playbackMessage = "Could not resolve a playable stream for ${failedStation?.title ?: "this station"}. " +
                    "The broadcaster may be offline or its player may not expose a compatible stream."
                catalogStatus = event.reason
                startNextFavoritePreload()
                loadCatalog(webCatalogUrl)
            }
        }
    }

    /** Load a region concurrently in each enabled source hidden WebView. */
    private fun openRegionAcrossSources(path: String) {
        val allEnabled = enabledSources.filter { it.enabled }
        val enabled = allEnabled.filterNot { isOnlineRadioFmUrl(it.home) }
        if (enabled.isEmpty()) {
            val onlineRadio = allEnabled.firstOrNull { it.id == "onlineradiofm" }
            if (onlineRadio != null) {
                openDirectoryStation(onlineRadio.home, onlineRadio.label, showNowPlaying = false)
            } else {
                catalogStatus = "Enable at least one directory source in Settings."
            }
            return
        }
        activeTab = "Regions"
        currentRegionPath = path
        catalogViewOpen = true
        webCatalogLoading = true
        webStations = emptyList()
        regionCollectedStations.clear()
        regionPendingSources.clear()
        regionSourceFailures = 0
        webCatalogQuery = ""
        webCatalogTitle = regionLinks.firstOrNull { it.second == path }?.first ?: "Regional stations"
        catalogStatus = "Loading stations from ${enabled.size} enabled sources…"
        enabled.forEach { source ->
            regionPendingSources.add(source.id)
            val view = regionCatalogViews[source.id] ?: WebCatalog.create(
                this, source.id,
                { event -> onRegionCatalogEvent(source.id, event) },
                enabled.flatMap { it.hosts }.distinct()
            ).also { regionCatalogViews[source.id] = it }
            WebCatalog.loadListing(view, sourceRegionUrl(source, path))
        }
    }

    private fun sourceRegionUrl(source: WebSource, path: String): String {
        if (source.id == "onlineradiofm") return source.home
        if (source.id != "radiosindia" || path == "/") return source.home.trimEnd('/') + path
        val page = when (path) {
            "/radio/kerala" -> "malayalamradio.html"
            "/radio/tamil-nadu" -> "tamilradio.html"
            "/radio/karnataka" -> "kannadaradio.html"
            "/radio/andhra-pradesh", "/radio/telangana" -> "teluguradio.html"
            "/radio/punjab" -> "punjabiradio.html"
            "/radio/gujarat" -> "gujaratiradio.html"
            "/radio/maharashtra" -> "marathiradio.html"
            "/radio/west-bengal" -> "banglaradio.html"
            "/radio/delhi", "/radio/national-capital-territory-of-delhi", "/radio/rajasthan", "/radio/uttar-pradesh" -> "hindiradio.html"
            else -> ""
        }
        return if (page.isBlank()) source.home else source.home.trimEnd('/') + "/" + page
    }
    private fun onRegionCatalogEvent(sourceId: String, event: CatalogEvent) {
        if (event is CatalogEvent.Failed && resolvingStation != null) {
            onCatalogEvent(event)
            return
        }
        if (event is CatalogEvent.Failed && (event.url == favoritePreloadInFlightUrl || event.url == favoritePreloadInFlightCurrentUrl)) {
            Log.w("RadioPlayback", "Favourite preload failed for ${event.url}: ${event.reason}")
            favoritePreloadInFlightUrl = null
            favoritePreloadInFlightCurrentUrl = null
            startNextFavoritePreload()
            return
        }
        when (event) {
            is CatalogEvent.Listing -> {
                regionCollectedStations.removeAll { it.sourceId == sourceId }
                regionCollectedStations.addAll(event.stations)
                regionPendingSources.remove(sourceId)
                if (regionPendingSources.isEmpty()) {
                    webStations = regionCollectedStations
                        .groupBy { it.title.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "") }
                        .values.map { group -> group.firstOrNull { it.artworkUrl.isNotBlank() } ?: group.first() }
                        .sortedBy { it.title.lowercase(Locale.ROOT) }
                    webCatalogLoading = false
                    catalogStatus = "${webStations.size} stations loaded across enabled sources" +
                        if (regionSourceFailures > 0) " • $regionSourceFailures source(s) unavailable" else ""
                }
            }
            is CatalogEvent.Failed -> {
                regionSourceFailures++
                regionPendingSources.remove(sourceId)
                if (regionPendingSources.isEmpty()) {
                    webStations = regionCollectedStations.distinctBy { it.title.trim().lowercase(Locale.ROOT) }
                    webCatalogLoading = false
                    catalogStatus = if (webStations.isEmpty()) "No stations were available from enabled sources."
                        else "${webStations.size} stations loaded; some sources were unavailable."
                }
            }
            else -> onCatalogEvent(event)
        }
    }
    /** v3.0: user tapped a station card: resolve its stream silently. */
    private fun playFavoriteStation(station: NativeStreamStation) {
        activeFavoritePageUrl = station.url
        if (station.genre.startsWith("directory-page:") || station.genre.startsWith("directory:")) {
            val sourceId = station.genre.removePrefix("directory-page:").removePrefix("directory:")
            if (isOnlineRadioFmUrl(station.url)) { openDirectoryStation(station.url, station.title); return }
            val cached = preloadedFavoriteStreams[station.url].orEmpty()
            if (cached.isNotEmpty()) {
                resolvedStreamCandidates = cached
                resolvedStreamCandidateIndex = 0
                playAuthorizedStream(station.title, cached.first(), false, station.artworkUrl,
                    station.region, station.language, "directory-stream:" + sourceId, allowHttpStream = true)
            } else {
                playWebStation(WebStation(station.title, station.url, station.artworkUrl, sourceId))
            }
        } else {
            playAuthorizedStream(
                station.title, station.url, false, station.artworkUrl, station.region, station.language,
                station.genre, allowHttpStream = station.genre.startsWith("directory-stream:")
            )
        }
    }

    /** Opens OnlineRadioFM's own player inside the app; no stream scraping or external browser handoff. */
    private fun openDirectoryStation(url: String, title: String, showNowPlaying: Boolean = true) {
        if (!isAllowedWebUrl(url)) {
            catalogStatus = "This station page is outside the enabled directory sources."
            return
        }
        onlineRadioActive = true
        onlineRadioNowPlaying = showNowPlaying
        onlineRadioMuted = false
        onlineRadioPageUrl = url
        onlineRadioStationTitle = title
        activeFavoritePageUrl = nativeFavorites.firstOrNull { it.url == url }?.url
        activeTab = "Listen"
        playingTitle = if (showNowPlaying) title else ""
        playingArtworkUrl = ""
        isPlaying = false
        isBuffering = false
        streamFailed = false
        playbackMessage = "OnlineRadioFM station loaded in the background. Website playback controls the audio."
        catalogStatus = ""
    }

    /**
     * The Now Playing transport control mutes/unmutes OnlineRadioFM instead
     * of pausing the website's player, so its stream can keep running.
     * Cross-origin iframe audio cannot be controlled by page JavaScript.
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
              var count = 0;
              function apply(doc) {
                try {
                  doc.querySelectorAll('audio,video').forEach(function(a) {
                    a.muted = window.__radioIndiaMuted;
                    count++;
                  });
                  doc.querySelectorAll('iframe').forEach(function(frame) {
                    try { if (frame.contentDocument) apply(frame.contentDocument); } catch(e) {}
                  });
                } catch(e) {}
              }
              apply(document);
              return count;
            })()
        """.trimIndent()
        view.evaluateJavascript(js) { result ->
            val count = result?.trim('"')?.toIntOrNull() ?: 0
            playbackMessage = when {
                mute && count > 0 -> "OnlineRadioFM is still playing, but its accessible page audio is muted."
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
                stationDao.upsert(StationEntity(
                    url = station.pageUrl,
                    title = station.title,
                    artworkUrl = station.artworkUrl,
                    isFavorite = true,
                lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                region = existing?.region.orEmpty(),
                language = existing?.language.orEmpty(),
                    genre = "directory-page:" + station.sourceId
                ))
            }
            loadNativeStations()
        }
    }
    private fun sourceWebView(sourceId: String): WebView? {
        regionCatalogViews[sourceId]?.let { return it }
        if (sourceId == activeSourceId) return catalogWebView
        val source = enabledSources.firstOrNull { it.id == sourceId && it.enabled } ?: return null
        val hosts = enabledSources.filter { it.enabled }.flatMap { it.hosts }.distinct()
        return WebCatalog.create(this, source.id, ::onCatalogEvent, hosts).also { regionCatalogViews[sourceId] = it }
    }

    private fun playWebStation(station: WebStation) {
        if (isOnlineRadioFmUrl(station.pageUrl)) { openDirectoryStation(station.pageUrl, station.title); return }
        activeFavoritePageUrl = station.pageUrl.takeIf { nativeFavorites.any { saved -> saved.url == it } }
        val cached = preloadedFavoriteStreams[station.pageUrl].orEmpty()
        if (cached.isNotEmpty()) {
            resolvedStreamCandidates = cached
            resolvedStreamCandidateIndex = 0
            playAuthorizedStream(station.title, cached.first(), false, station.artworkUrl,
                genre = "directory-stream:" + station.sourceId, allowHttpStream = true)
            return
        }
        val view = sourceWebView(station.sourceId)
        if (view == null) {
            catalogStatus = "Enable this station source in Settings to resolve it."
            return
        }
        resolvingStation = station
        catalogStatus = "Resolving ${station.title}…"
        if (favoritePreloadInFlightUrl == station.pageUrl) return
        WebCatalog.resolveStation(view, station)
    }

    private fun toggleCurrentFavorite() {
        val url = currentPage
        if (!isAllowedWebUrl(url)) return
        val match = favorites.firstOrNull { it.url == url }
        favorites = if (match != null) favorites.filterNot { it.url == url }
        else listOf(SavedStation(currentTitle.ifBlank { "Radio station" }, url)) + favorites
        writeFavorites()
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
    } catch (_: Exception) { emptyList() }

    private fun writeFavorites() {
        val a = JSONArray()
        favorites.forEach { a.put(JSONObject().put("title", it.title).put("url", it.url)) }
        prefs.edit().putString("favorites", a.toString()).apply()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("activeSource", activeSourceId)
        outState.putString("currentUrl", catalogWebView?.url ?: webCatalogUrl.ifBlank { currentPage })
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        // v3.0: no visible browser history anymore; the native grid is stateless.
        super.onBackPressed()
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        cancelSleepTimer()
        mediaController = null
        catalogWebView?.let { WebCatalog.release(it); it.destroy() }
        catalogWebView = null
        regionCatalogViews.values.forEach { WebCatalog.release(it); it.destroy() }
        regionCatalogViews.clear()
        favoritePreloadViews.values.forEach { WebCatalog.release(it); it.destroy() }
        favoritePreloadViews.clear()
        super.onDestroy()
    }
}

@Composable
private fun RadioIndiaTheme(content: @Composable () -> Unit) {
    // Branded palette is intentionally independent of device wallpaper so
    // station cards, playback surfaces and navigation remain visually coherent.
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFF79E2C0),
            onPrimary = Color(0xFF00382B),
            primaryContainer = Color(0xFF124B3C),
            onPrimaryContainer = Color(0xFFD0F8E9),
            secondary = Color(0xFFFFB68F),
            onSecondary = Color(0xFF51230D),
            secondaryContainer = Color(0xFF65351F),
            onSecondaryContainer = Color(0xFFFFDCC8),
            background = Color(0xFF0B1210),
            onBackground = Color(0xFFE6F1EC),
            surface = Color(0xFF101A17),
            onSurface = Color(0xFFE6F1EC),
            surfaceVariant = Color(0xFF25332E),
            onSurfaceVariant = Color(0xFFB7C9C1),
            surfaceContainer = Color(0xFF17231F),
            surfaceContainerLow = Color(0xFF121D19),
            surfaceContainerHigh = Color(0xFF202D28),
            outline = Color(0xFF53665D)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF087B60),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD1F4E7),
            onPrimaryContainer = Color(0xFF062F25),
            secondary = Color(0xFF99502F),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFE1D1),
            onSecondaryContainer = Color(0xFF3A180B),
            background = Color(0xFFF4F8F5),
            onBackground = Color(0xFF17211D),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF17211D),
            surfaceVariant = Color(0xFFE4ECE7),
            onSurfaceVariant = Color(0xFF4E6258),
            surfaceContainer = Color(0xFFEBF2ED),
            surfaceContainerLow = Color(0xFFF8FBF9),
            surfaceContainerHigh = Color(0xFFE2EBE5),
            outline = Color(0xFF71847A)
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioIndiaApp(
    tab: String,
    currentTitle: String,
    currentPage: String,
    favorites: List<SavedStation>,
    playingTitle: String,
    playingArtworkUrl: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    streamFailed: Boolean,
    playbackMessage: String,
    sources: List<WebSource>,
    onSaveSources: (List<WebSource>) -> Unit = {},
    activeSourceId: String,
    onSourceChange: (String) -> Unit,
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
    sleepTimerActive: Boolean,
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
    onStopPlayback: () -> Unit,
    onPreviousFavorite: () -> Unit,
    onNextFavorite: () -> Unit,
    onPageChanged: (String) -> Unit,
    onTitleChanged: (String) -> Unit,
    onTab: (String) -> Unit,
    onOpen: (String) -> Unit,
    onOpenRegion: (String) -> Unit = onOpen,
    currentRegionPath: String = "/",
    onFavoriteCurrent: () -> Unit,
    onRemoveFavorite: (SavedStation) -> Unit,
    webStations: List<WebStation> = emptyList(),
    webCatalogTitle: String = "",
    webCatalogLoading: Boolean = false,
    resolvingStation: WebStation? = null,
    catalogStatus: String = "",
    webCatalogQuery: String = "",
    onWebCatalogQuery: (String) -> Unit = {},
    onReloadCatalog: () -> Unit = {},
    onPlayWebStation: (WebStation) -> Unit = {},
    onSaveWebFavorite: (WebStation) -> Unit = {},
    catalogViewOpen: Boolean = false,
    onCloseCatalog: () -> Unit = {},
    onlineRadioActive: Boolean = false,
    onlineRadioNowPlaying: Boolean = false,
    onlineRadioMuted: Boolean = false,
    onlineRadioPageUrl: String = "",
    onlineRadioStationTitle: String = "",
    onOnlineRadioViewCreated: (WebView) -> Unit = {},
    onToggleOnlineRadioMute: () -> Unit = {},
    onOnlineRadioTitleChanged: (String) -> Unit = {},
    onOnlineRadioPlaybackStateChanged: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var pageTitle by remember { mutableStateOf(currentTitle) }
    val isSaved = favorites.any { it.url == currentPage }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showExpandedPlayer by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<NativeStreamStation?>(null) }
    var deleteTarget by remember { mutableStateOf<NativeStreamStation?>(null) }
    var bulkDeleteTarget by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPlayerActions by remember { mutableStateOf(false) }
    if (selectionMode) {
        BackHandler(onBack = onExitSelection)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Radio India", fontWeight = FontWeight.Bold)
                        Text("Live radio from across India", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                    IconButton(onClick = onFavoriteCurrent) {
                        Icon(if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Save current page",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Column {
                if (playingTitle.isNotBlank() || (onlineRadioActive && onlineRadioNowPlaying)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().clickable { showExpandedPlayer = true }
                    ) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (playingArtworkUrl.isNotBlank()) {
                                coil.compose.AsyncImage(
                                    model = playingArtworkUrl,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.GraphicEq, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    if (onlineRadioActive) onlineRadioStationTitle.ifBlank { playingTitle.ifBlank { "OnlineRadioFM.in" } } else playingTitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            streamFailed -> MaterialTheme.colorScheme.error
                                            isBuffering -> MaterialTheme.colorScheme.tertiary
                                            isPlaying -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outline
                                        },
                                        modifier = Modifier.size(7.dp)
                                    ) {}
                                    Spacer(Modifier.width(6.dp))
                                    val info = PlaybackStats.streamInfo
                                    Text(
                                        when {
                                            onlineRadioActive && streamFailed -> "ONLINE RADIOFM • PLAYER ERROR"
                                            onlineRadioActive && isBuffering -> "ONLINE RADIOFM • BUFFERING"
                                            onlineRadioActive && onlineRadioMuted && isPlaying -> "ONLINE RADIOFM • PLAYING MUTED"
                                            onlineRadioActive && isPlaying -> "ONLINE RADIOFM • PLAYING"
                                            onlineRadioActive && onlineRadioMuted -> "ONLINE RADIOFM • MUTED"
                                            onlineRadioActive -> "ONLINE RADIOFM • WEBSITE PLAYER"
                                            streamFailed -> "STREAM OFFLINE"
                                            isBuffering -> "CONNECTING"
                                            sleepTimerActive -> "SLEEP TIMER SET"
                                            isPlaying -> if (info.isNullOrBlank()) "LIVE RADIO" else "LIVE RADIO • $info"
                                            else -> "PAUSED"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { onPreviousFavorite() }) {
                                Icon(Icons.Filled.SkipPrevious, "Previous favourite station")
                            }
                            FilledIconButton(
                                onClick = {
                                    if (onlineRadioActive) onToggleOnlineRadioMute()
                                    else if (streamFailed) onRetryStream()
                                    else onTogglePlayback()
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    when {
                                        onlineRadioActive && onlineRadioMuted -> Icons.Filled.VolumeOff
                                        onlineRadioActive -> Icons.Filled.VolumeUp
                                        streamFailed -> Icons.Filled.Refresh
                                        isPlaying -> Icons.Filled.Pause
                                        else -> Icons.Filled.PlayArrow
                                    },
                                    when {
                                        onlineRadioActive && onlineRadioMuted -> "Unmute OnlineRadioFM"
                                        onlineRadioActive -> "Mute OnlineRadioFM"
                                        streamFailed -> "Reconnect stream"
                                        isPlaying -> "Pause"
                                        else -> "Play"
                                    }
                                )
                            }
                            Box {
                                IconButton(onClick = { showPlayerActions = true }) {
                                    Icon(Icons.Filled.MoreVert, "More playback actions")
                                }
                                DropdownMenu(
                                    expanded = showPlayerActions,
                                    onDismissRequest = { showPlayerActions = false }
                                ) {
                                    if (!onlineRadioActive) {
                                        DropdownMenuItem(
                                            text = { Text("Equalizer") },
                                            leadingIcon = { Icon(Icons.Filled.Tune, null) },
                                            onClick = {
                                                showPlayerActions = false
                                                onOpenEqualizer()
                                                showEqualizer = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (sleepTimerActive) "Sleep timer is set" else "Sleep timer") },
                                            leadingIcon = { Icon(Icons.Filled.Bedtime, null) },
                                            onClick = {
                                                showPlayerActions = false
                                                showSleepDialog = true
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Stop playback") },
                                        leadingIcon = { Icon(Icons.Filled.Stop, null) },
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
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                listOf(
                    Triple("Listen", Icons.Filled.Radio, "Listen"),
                    Triple("Discover", Icons.Filled.Explore, "Discover"),
                    Triple("Regions", Icons.Filled.Public, "Regions"),
                    Triple("Favourites", Icons.Filled.Favorite, "Favourites"),
                    Triple("FM Radio", Icons.Filled.Radio, "FM Radio")
                ).forEach { (label, icon, route) ->
                    NavigationBarItem(
                        selected = tab == route,
                        onClick = { onTab(route) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
        when (tab) {
            "Discover" -> DiscoverScreen(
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
            "Regions" -> if (catalogViewOpen) {
                WebsiteCatalogScreen(
                    modifier = Modifier.padding(padding),
                    sourceLabel = "All enabled sources",
                    pageTitle = webCatalogTitle,
                    stations = webStations,
                    loading = webCatalogLoading,
                    resolvingStation = resolvingStation,
                    statusMessage = catalogStatus,
                    query = webCatalogQuery,
                    onQuery = onWebCatalogQuery,
                    onRefresh = { onOpenRegion(currentRegionPath) },
                    onPlay = onPlayWebStation,
                    onSaveFavorite = onSaveWebFavorite,
                    favoriteUrls = nativeFavorites.filter { it.genre.startsWith("directory-page:") }.map { it.url }.toSet(),
                    onBack = onCloseCatalog
                )
            } else RegionsScreen(
                modifier = Modifier.padding(padding),
                search = search,
                onSearch = { search = it },
                onOpen = onOpenRegion
            )
            "Favourites" -> FavoritesScreen(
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
            "FM Radio" -> FmRadioScreen(modifier = Modifier.padding(padding))
            else -> ListenScreen(
                modifier = Modifier.padding(padding),
                currentPage = currentPage,
                currentTitle = currentTitle,
                sources = sources,
                activeSourceId = activeSourceId,
                onSourceChange = onSourceChange,
                resumeStation = resumeStation,
                onPlayResume = onPlayResume,
                onFavorite = onFavoriteCurrent,
                isSaved = isSaved,
                playbackMessage = playbackMessage,
                nativeFavorites = nativeFavorites,
                onPlayNativeFavorite = onPlayNativeFavorite,
                onAddStream = onAddStream,
                onOpenRegions = { onTab("Regions") },
                onTitle = onTitleChanged,
                onPageChanged = onPageChanged
            )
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
        var customLabel by remember { mutableStateOf("") }
        var customUrl by remember { mutableStateOf("") }
        var customError by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Directory sources") },
            text = {
                Column(
                    Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Enabled sources are included in directory browsing. At least one source must remain enabled.",
                        style = MaterialTheme.typography.bodySmall)
                    sources.forEach { source ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = source.enabled,
                                onCheckedChange = { enabled ->
                                    onSaveSources(sources.map { if (it.id == source.id) it.copy(enabled = enabled) else it })
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(source.label, fontWeight = FontWeight.SemiBold)
                                Text(source.home, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("Add HTTPS directory", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = customLabel, onValueChange = { customLabel = it },
                        label = { Text("Source name") }, singleLine = true)
                    OutlinedTextField(value = customUrl, onValueChange = { customUrl = it },
                        label = { Text("HTTPS website URL") }, singleLine = true)
                    if (customError.isNotBlank()) {
                        Text(customError, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        val next = SourceRegistry.addHttpsSource(sources, customLabel, customUrl)
                        if (next == null) customError = "Enter a unique HTTPS host."
                        else {
                            onSaveSources(next)
                            customLabel = ""
                            customUrl = ""
                            customError = ""
                        }
                    }) { Text("Add source") }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Done") } }
        )
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (sleepTimerActive) "A timer is currently active." else "Pause radio playback automatically after:")
                    listOf(15, 30, 45, 60, 90).forEach { minutes ->
                        FilledTonalButton(onClick = {
                            onStartSleepTimer(minutes)
                            showSleepDialog = false
                        }, modifier = Modifier.fillMaxWidth()) { Text("$minutes minutes") }
                    }
                }
            },
            confirmButton = {
                if (sleepTimerActive) TextButton(onClick = {
                    onCancelSleepTimer()
                    showSleepDialog = false
                }) { Text("Cancel timer") }
            },
            dismissButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close") } }
        )
    }

    if (showExpandedPlayer) {
        Dialog(onDismissRequest = { showExpandedPlayer = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("NOW PLAYING", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showExpandedPlayer = false }) {
                            Icon(Icons.Filled.ExpandMore, "Collapse player")
                        }
                    }
                    if (playingArtworkUrl.isNotBlank()) {
                        AsyncImage(model = playingArtworkUrl, contentDescription = "$playingTitle artwork",
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                    } else {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).background(
                            MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.GraphicEq, null, modifier = Modifier.size(88.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    Text(playingTitle, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(when { onlineRadioActive && isBuffering -> "ONLINE RADIOFM • BUFFERING"; onlineRadioActive && isPlaying -> "ONLINE RADIOFM • PLAYING"; onlineRadioActive && streamFailed -> "ONLINE RADIOFM • PLAYER ERROR"; onlineRadioActive -> "ONLINE RADIOFM • WEBSITE PLAYER"; streamFailed -> "STREAM OFFLINE"; isBuffering -> "BUFFERING…"; isPlaying -> "LIVE RADIO"; else -> "PAUSED" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPreviousFavorite) {
                            Icon(Icons.Filled.SkipPrevious, "Previous favourite station", modifier = Modifier.size(34.dp))
                        }
                        FilledIconButton(onClick = if (streamFailed) onRetryStream else onTogglePlayback,
                            modifier = Modifier.size(64.dp)) {
                            Icon(if (streamFailed) Icons.Filled.Refresh else if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                if (streamFailed) "Reconnect" else if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(34.dp))
                        }
                        IconButton(onClick = onNextFavorite) {
                            Icon(Icons.Filled.SkipNext, "Next favourite station", modifier = Modifier.size(34.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        if (!onlineRadioActive) {
                            TextButton(onClick = { onOpenEqualizer(); showEqualizer = true }) {
                                Icon(Icons.Filled.Tune, null); Spacer(Modifier.width(6.dp)); Text("Equalizer")
                            }
                            TextButton(onClick = { showSleepDialog = true }) {
                                Icon(Icons.Filled.Bedtime, null); Spacer(Modifier.width(6.dp)); Text("Sleep timer")
                            }
                        }
                        TextButton(onClick = { onStopPlayback(); showExpandedPlayer = false }) {
                            Icon(Icons.Filled.Close, null); Spacer(Modifier.width(6.dp)); Text("Stop")
                        }
                    }
                }
            }
        }
    }

    // v2.8: equalizer dialog opened from the mini-player. v2.9 adds sound boost.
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

    // v2.5 station management dialogs: edit, single delete, bulk delete.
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
                TextButton(onClick = {
                    deleteTarget = null
                    onDeleteStation(target)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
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
                TextButton(onClick = {
                    bulkDeleteTarget = false
                    onDeleteSelected()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { bulkDeleteTarget = false }) { Text("Cancel") }
            }
        )
    }

}

@Composable
private fun ListenScreen(
    modifier: Modifier,
    currentPage: String,
    currentTitle: String,
    sources: List<WebSource>,
    activeSourceId: String,
    onSourceChange: (String) -> Unit,
    resumeStation: NativeStreamStation?,
    onPlayResume: (NativeStreamStation) -> Unit,
    onFavorite: () -> Unit,
    isSaved: Boolean,
    playbackMessage: String,
    nativeFavorites: List<NativeStreamStation>,
    onPlayNativeFavorite: (NativeStreamStation) -> Unit,
    onOpenRegions: () -> Unit,
    onAddStream: (String, String, String, String, String, String, Boolean) -> Unit,
    onTitle: (String) -> Unit,
    onPageChanged: (String) -> Unit
) {
    var showStreamDialog by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.GraphicEq, null, tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tune in to India", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("All enabled radio directories in one player", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        resumeStation?.let { station ->
            Card(onClick = { onPlayResume(station) }, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PlayCircle, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Continue listening", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(station.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Favourite Streams", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            Text("${nativeFavorites.size}", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
        }
        if (nativeFavorites.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.FavoriteBorder, null, modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text("Your favourite stations will appear here", fontWeight = FontWeight.SemiBold)
                Text("Add a permitted stream or save one from Discover.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(nativeFavorites) { station ->
                    Card(onClick = { onPlayNativeFavorite(station) }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (station.artworkUrl.isNotBlank()) {
                                AsyncImage(model = station.artworkUrl, contentDescription = "${station.title} artwork",
                                    modifier = Modifier.size(48.dp))
                            } else {
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(48.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Radio, null) }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(station.title, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(listOf(station.region, station.language).filter { it.isNotBlank() }.joinToString(" • ")
                                    .ifBlank { "Tap to play" }, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${station.title}")
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenRegions, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Public, null)
                Spacer(Modifier.width(6.dp))
                Text("Regions")
            }
            Button(onClick = { showStreamDialog = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Add stream")
            }
        }
        Text(playbackMessage, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp),
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (showStreamDialog) AddStationDialog(onDismiss = { showStreamDialog = false }, onAdd = onAddStream)
}

/**
 * Native discovery shell. The selected partner directory is represented by a
 * clean native region browser; web pages can be opened only through an explicit
 * action, and the WebView itself is not rendered as the app's main interface.
 */
@Composable
private fun NativeDirectoryPanel(
    source: WebSource,
    currentPage: String,
    onOpenPage: (String) -> Unit,
    onAddStream: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    val directoryRoots = listOf(
        "All India" to "/",
        "Kerala" to "/radio/kerala",
        "Tamil Nadu" to "/radio/tamil-nadu",
        "Karnataka" to "/radio/karnataka",
        "Andhra Pradesh" to "/radio/andhra-pradesh",
        "Telangana" to "/radio/telangana",
        "Maharashtra" to "/radio/maharashtra",
        "Goa" to "/radio/goa",
        "Gujarat" to "/radio/gujarat",
        "Punjab" to "/radio/punjab",
        "Delhi" to "/radio/national-capital-territory-of-delhi",
        "Rajasthan" to "/radio/rajasthan",
        "Uttar Pradesh" to "/radio/uttar-pradesh",
        "West Bengal" to "/radio/west-bengal",
        "Assam" to "/radio/assam",
        "Odisha" to "/radio/odisha",
        "Bihar" to "/radio/bihar",
        "Haryana" to "/radio/haryana",
        "Himachal Pradesh" to "/radio/himachal-pradesh",
        "Jharkhand" to "/radio/jharkhand",
        "Madhya Pradesh" to "/radio/madhya-pradesh",
        "Uttarakhand" to "/radio/uttarakhand"
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Browse ${source.label}", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Directory options")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Open partner website") }, onClick = {
                        menuExpanded = false
                        onOpenPage(source.home)
                    })
                    DropdownMenuItem(text = { Text("Add authorized stream") }, onClick = {
                        menuExpanded = false
                        onAddStream()
                    })
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            placeholder = { Text("Search regions") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Explore India", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Choose a regional directory", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${directoryRoots.size} regions", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        val filtered = directoryRoots.filter { it.first.contains(query, ignoreCase = true) }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(filtered) { (name, path) ->
                Card(
                    onClick = { onOpenPage(source.home.trimEnd('/') + path) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Public, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(source.label, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Text("No regions match this search.", modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RegionsScreen(
    modifier: Modifier,
    search: String,
    onSearch: (String) -> Unit,
    onOpen: (String) -> Unit
) {
    val filtered = regionLinks.filter { (name, _) ->
        name.contains(search, ignoreCase = true) ||
            regionLanguages[name].orEmpty().contains(search, ignoreCase = true)
    }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Explore by region", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Search by state, region or commonly spoken language. Selecting a region loads and merges stations from all enabled directories.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search state or language (e.g. Malayalam)") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { onSearch("") }) { Icon(Icons.Filled.Close, null) } },
            shape = RoundedCornerShape(24.dp), singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(filtered) { (name, path) ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpen(path) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.LocationOn, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            Text(regionLanguages[name].orEmpty(), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesScreen(
    modifier: Modifier,
    favorites: List<SavedStation>,
    nativeFavorites: List<NativeStreamStation>,
    recentStreams: List<NativeStreamStation>,
    onOpen: (String) -> Unit,
    onRemove: (SavedStation) -> Unit,
    onPlayNative: (NativeStreamStation) -> Unit,
    onRemoveNative: (NativeStreamStation) -> Unit,
    onEditNative: (NativeStreamStation) -> Unit
) {
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Your library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Saved website pages and native streams", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text("NATIVE STREAM FAVOURITES", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
        if (nativeFavorites.isEmpty()) {
            Text("No native streams saved yet. Add a permitted stream from Listen.",
                modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(nativeFavorites) { station ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            if (station.artworkUrl.isNotBlank()) {
                                AsyncImage(model = station.artworkUrl, contentDescription = "${station.title} artwork",
                                    modifier = Modifier.size(46.dp))
                            } else {
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(46.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Radio, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                }
                            }
                            Column(Modifier.weight(1f).clickable { onPlayNative(station) }.padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)) {
                                Text(station.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = listOf(station.region, station.language, station.genre)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                if (meta.isNotBlank()) Text(
                                    meta, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Text("Tap to play", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onRemoveNative(station) }) {
                                Icon(Icons.Filled.Star, contentDescription = "Remove ${station.title} from favourites",
                                    tint = MaterialTheme.colorScheme.tertiary)
                            }
                            Box {
                                var menuOpen by remember { mutableStateOf(false) }
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Manage ${station.title}")
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Edit details") },
                                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                        onClick = { menuOpen = false; onEditNative(station) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Remove from favourites") },
                                        leadingIcon = { Icon(Icons.Filled.StarBorder, null) },
                                        onClick = { menuOpen = false; onRemoveNative(station) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("RECENTLY PLAYED", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
        if (recentStreams.isEmpty()) {
            Text("Your recently played native streams will appear here.",
                modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(recentStreams) { station ->
                    ListItem(
                        headlineContent = { Text(station.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text("Recently played") },
                        leadingContent = {
                            if (station.artworkUrl.isNotBlank()) AsyncImage(
                                model = station.artworkUrl, contentDescription = "${station.title} artwork",
                                modifier = Modifier.size(42.dp)
                            ) else Icon(Icons.Filled.History, null)
                        },
                        modifier = Modifier.clickable { onPlayNative(station) }
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("SAVED WEBSITE PAGES", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
        if (favorites.isEmpty()) {
            Text("No website pages saved yet.", modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(favorites) { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Language, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f).clickable { onOpen(item.url) }.padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)) {
                                Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(prettyUrl(item.url), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            IconButton(onClick = { onRemove(item) }) { Icon(Icons.Filled.DeleteOutline, "Remove page") }
                        }
                    }
                }
            }
        }
    }
}

/**
 * v2.8: equalizer controls for the native background player. Device presets
 * plus per-band custom levels; everything persists in SharedPreferences and
 * is re-applied by the playback service whenever it starts.
 * v2.9 adds the sound boost section: bass boost, stereo widening and a
 * loudness boost, on the same audio session.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EqualizerDialog(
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
        title = { Text("Equalizer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Shape the sound", fontWeight = FontWeight.SemiBold)
                        Text("Applies to the native background player.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = enabled, onCheckedChange = onToggle)
                }
                if (!EqualizerManager.attached) {
                    Text(
                        "The equalizer attaches to the audio session as soon as the background player starts. Your settings are saved and applied automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text("Preset", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                    EqualizerManager.bandFrequencies.forEachIndexed { index, freq ->
                        val level = bandLevels.getOrNull(index) ?: 0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                formatBandFrequency(freq),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(64.dp)
                            )
                            Slider(
                                value = level.toFloat(),
                                onValueChange = { onBandLevel(index, it.toInt()) },
                                valueRange = (EqualizerManager.levelRange.first.toFloat()..
                                    EqualizerManager.levelRange.last.toFloat()),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                formatBandLevel(level),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(52.dp)
                            )
                        }
                    }
                    // v2.9: sound boost — bass, stereo width and loudness.
                    HorizontalDivider()
                    Text("Sound boost", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Bass", style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(64.dp))
                        Slider(
                            value = bassBoost / 1000f,
                            onValueChange = { onBassBoost((it * 1000).toInt()) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${bassBoost / 10}%", style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(52.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Width", style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(64.dp))
                        Slider(
                            value = stereoWidth / 1000f,
                            onValueChange = { onStereoWidth((it * 1000).toInt()) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${stereoWidth / 10}%", style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(52.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Gain", style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(64.dp))
                        Slider(
                            value = loudnessBoost / 1000f,
                            onValueChange = { onLoudnessBoost((it * 1000).toInt()) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(formatGainMilliBels(loudnessBoost), style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(52.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

/** Band center frequency in a readable form (the API returns milli-hertz). */
private fun formatBandFrequency(milliHz: Int): String =
    if (milliHz >= 1_000_000) String.format(Locale.US, "%.1f kHz", milliHz / 1_000_000f)
    else "${milliHz / 1000} Hz"

/** Band level in a readable form (the API returns milli-bels). */
private fun formatBandLevel(milliBels: Int): String =
    (if (milliBels > 0) "+" else "") + String.format(Locale.US, "%.1f dB", milliBels / 100f)

/** Loudness boost gain in a readable form (stored in milli-bels, 0..1000). */
private fun formatGainMilliBels(milliBels: Int): String =
    "+" + String.format(Locale.US, "%.1f dB", milliBels / 100f)
