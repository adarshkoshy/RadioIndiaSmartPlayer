package `in`.radioindia.smartplayer

import android.webkit.WebView
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable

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

@Immutable
data class SavedStation(
    val title: String,
    val url: String
)

@Immutable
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
    val playbackMessage: String = "",
    val stationUrl: String = "",
    val errorDetail: String = "",
    val canSkipFavorites: Boolean = false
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

@Immutable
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

@Stable
class RadioUiActions(
    val onTab: (AppTab) -> Unit,
    val onOpenSource: (WebSource) -> Unit,
    val onAddStream: (
        title: String,
        streamUrl: String,
        artworkUrl: String,
        region: String,
        language: String,
        genre: String,
        favorite: Boolean
    ) -> Unit,
    val onPlayResume: (NativeStreamStation) -> Unit,
    val onPlayNativeFavorite: (NativeStreamStation) -> Unit,
    val onRemoveNativeFavorite: (NativeStreamStation) -> Unit,
    val onDiscoverQuery: (String) -> Unit,
    val onDiscoverRegion: (String) -> Unit,
    val onDiscoverLanguage: (String) -> Unit,
    val onDiscoverGenre: (String) -> Unit,
    val onDiscoverSort: (String) -> Unit,
    val onToggleSelected: (NativeStreamStation) -> Unit,
    val onSelectAll: () -> Unit,
    val onClearSelection: () -> Unit,
    val onExitSelection: () -> Unit,
    val onEditStation: (original: NativeStreamStation, updated: NativeStreamStation) -> Unit,
    val onDeleteStation: (NativeStreamStation) -> Unit,
    val onDeleteSelected: () -> Unit,
    val onToggleStationFavorite: (NativeStreamStation) -> Unit,
    val onImportStations: () -> Unit,
    val onExportStations: () -> Unit,
    val onPlayDiscover: (NativeStreamStation) -> Unit,
    val onRetryStream: () -> Unit,
    val onStartSleepTimer: (Int) -> Unit,
    val onCancelSleepTimer: () -> Unit,
    val onOpenEqualizer: () -> Unit,
    val onToggleEqualizer: (Boolean) -> Unit,
    val onSelectEqualizerPreset: (Int) -> Unit,
    val onEqualizerBandLevel: (Int, Int) -> Unit,
    val onBassBoost: (Int) -> Unit,
    val onStereoWidth: (Int) -> Unit,
    val onLoudnessBoost: (Int) -> Unit,
    val onTogglePlayback: () -> Unit,
    val onToggleOnlineRadioMute: () -> Unit,
    val onStopPlayback: () -> Unit,
    val onPreviousFavorite: () -> Unit,
    val onNextFavorite: () -> Unit,
    val onSaveSources: (List<WebSource>) -> Unit,
    val onOpen: (String) -> Unit,
    val onOpenRegion: (String) -> Unit,
    val onRemoveFavorite: (SavedStation) -> Unit,
    val onWebCatalogQuery: (String) -> Unit,
    val onSelectSourceFilter: (String) -> Unit,
    val onRefreshCatalog: () -> Unit,
    val onPlayWebStation: (WebStation) -> Unit,
    val onSaveWebFavorite: (WebStation) -> Unit,
    val onCloseCatalog: () -> Unit,
    val onOnlineRadioViewCreated: (WebView) -> Unit,
    val onOnlineRadioTitleChanged: (String) -> Unit,
    val onOnlineRadioPlaybackStateChanged: (String) -> Unit,
    val onOnlineRadioUrlChanged: (String) -> Unit = {}
)
