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
