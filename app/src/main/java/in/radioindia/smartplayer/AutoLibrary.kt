package `in`.radioindia.smartplayer

import android.content.Context
import android.os.Bundle
import android.os.Handler
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import `in`.radioindia.smartplayer.data.StationDao
import `in`.radioindia.smartplayer.data.StationEntity
import `in`.radioindia.smartplayer.data.playableStreamUrl
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import org.json.JSONArray

/**
 * Browse tree the car head unit reads through the media browser API.
 *
 * Android Auto never renders the app's Compose UI: it asks the session service for
 * a library root, then for the children of each browsable node. The catalogue is the
 * same local Room table the phone UI plays from, so anything saved in the app (or
 * imported through the file picker) is reachable from the car.
 *
 * Station nodes carry their playable stream URI directly, so a tap in the car can
 * prepare and play without the phone Activity being involved.
 */
object AutoLibrary {
    const val ROOT_ID = "auto_root"
    const val RECENT_ROOT_ID = "auto_recent_root"
    const val FAVORITES_ID = "auto_favorites"
    const val RECENT_ID = "auto_recent"
    const val ALL_ID = "auto_all"

    const val EXTRA_STATION_TITLE = "in.radioindia.smartplayer.extra.STATION_TITLE"
    const val EXTRA_STATION_URL = "in.radioindia.smartplayer.extra.STATION_URL"
    const val ACTION_TOGGLE_FAVORITE = "in.radioindia.smartplayer.action.TOGGLE_FAVORITE"
    const val ACTION_TOGGLE_MUTE = "in.radioindia.smartplayer.action.TOGGLE_MUTE"

    val FALLBACK_ARTWORK_URI: String =
        "android.resource://in.radioindia.smartplayer/${R.drawable.ic_auto_station_art}"
    const val PREFS_NAME = "radioindia_player"
    const val MAX_AUTO_QUEUE_SIZE = 50
    const val RECENT_ROOT_LIMIT = 5

    /** Shared with the phone UI: the same title/artist convention the mini-player shows. */
    private const val DEFAULT_ARTIST = "Radio India • Live radio"
    private const val SEARCH_SUPPORTED_KEY = "android.media.browse.SEARCH_SUPPORTED"

    /** A browsable folder: its id, the label the car shows and the subtitle under it. */
    private data class Folder(val id: String, val title: String, val subtitle: String)

    /** Single source of truth for the folder tree and for folder lookups by id. */
    private val folders = listOf(
        Folder(FAVORITES_ID, "Favourites", "Stations you pinned"),
        Folder(RECENT_ID, "Recently played", "The last 30 stations you listened to"),
        Folder(ALL_ID, "All stations", "Everything in your catalogue")
    )

    fun rootItem(): MediaItem = folder(
        id = ROOT_ID,
        title = "Radio India",
        subtitle = "Favourites, recently played and every saved station"
    )

    fun recentRootItem(): MediaItem = folder(
        id = RECENT_ROOT_ID,
        title = "Recent stations",
        subtitle = "Recently played Radio India stations"
    )

    fun rootFolders(): List<MediaItem> = folders.map { folder(it.id, it.title, it.subtitle) }

    fun folderItem(id: String): MediaItem? = when (id) {
        RECENT_ROOT_ID -> recentRootItem()
        else -> folders.firstOrNull { it.id == id }?.let { folder(it.id, it.title, it.subtitle) }
    }

    private fun folder(id: String, title: String, subtitle: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setArtist(subtitle)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .build()
            )
            .build()

    /**
     * A playable station: [StationEntity.url] is kept as the mediaId (and in [EXTRA_STATION_URL])
     * so directory rows stay keyed by their primary key, while [StationEntity.playableStreamUrl]
     * supplies the actual audio stream URI.
     */
    fun stationItem(station: StationEntity): MediaItem {
        val playableUrl = station.playableStreamUrl()
        val subtitle = artistFor(station)
        val artworkUri = effectiveArtworkUri(station.artworkUrl).toUri()
        val extras = Bundle().apply {
            putString(EXTRA_STATION_TITLE, station.title)
            putString(EXTRA_STATION_URL, station.url)
        }
        val metadata = MediaMetadata.Builder()
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .setStation(station.title)
            .setTitle(station.title)
            .setSubtitle(subtitle)
            .setArtist(subtitle)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setArtworkUri(artworkUri)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(station.url)
            .setUri(playableUrl)
            .setMediaMetadata(metadata)
            .build()
    }

    fun playableItemFromUrl(
        streamUrl: String,
        title: String = "",
        stationUrl: String = streamUrl,
        artworkUrl: String = "",
        subtitle: String = DEFAULT_ARTIST
    ): MediaItem {
        val cleanTitle = title.trim().ifBlank { hostLabel(streamUrl) }
        val cleanStationUrl = stationUrl.trim().ifBlank { streamUrl }
        val artworkUri = effectiveArtworkUri(artworkUrl).toUri()
        val extras = Bundle().apply {
            putString(EXTRA_STATION_TITLE, cleanTitle)
            putString(EXTRA_STATION_URL, cleanStationUrl)
        }
        val metadata = MediaMetadata.Builder()
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .setStation(cleanTitle)
            .setTitle(cleanTitle)
            .setSubtitle(subtitle)
            .setArtist(subtitle)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setArtworkUri(artworkUri)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(cleanStationUrl)
            .setUri(streamUrl.trim())
            .setMediaMetadata(metadata)
            .build()
    }

    fun resolveStationTitle(item: MediaItem?): String {
        if (item == null) return ""
        val meta = item.mediaMetadata
        return meta.extras?.getString(EXTRA_STATION_TITLE)?.trim()?.ifBlank { null }
            ?: meta.station?.toString()?.trim()?.ifBlank { null }
            ?: meta.title?.toString()?.trim()?.ifBlank { null }
            ?: meta.displayTitle?.toString()?.trim()?.ifBlank { null }
            ?: hostLabel(item.localConfiguration?.uri?.toString() ?: item.mediaId)
    }

    /** Pure-JVM helper: maps internal genre/url to a human-readable source name. */
    internal fun sourceLabelFor(genre: String, url: String): String {
        val g = genre.trim().lowercase()
        return when {
            g.contains("radioindia") -> "RadioIndia.in"
            g.contains("radiosindia") -> "RadiosIndia.com"
            g.contains("onlineradiofm") -> "OnlineRadioFM.in"
            url.contains("radioindia.in", ignoreCase = true) -> "RadioIndia.in"
            url.contains("radiosindia.com", ignoreCase = true) -> "RadiosIndia.com"
            url.contains("onlineradiofm.in", ignoreCase = true) -> "OnlineRadioFM.in"
            else -> ""
        }
    }

    /** Pure-JVM helper: formats the subtitle/artist line from station metadata. */
    internal fun artistFor(station: StationEntity): String {
        val cleanGenre = station.genre.trim().takeUnless {
            it.startsWith("directory-page", ignoreCase = true) ||
                it.startsWith("directory-stream:", ignoreCase = true) ||
                it.startsWith("directory:", ignoreCase = true)
        }.orEmpty()
        val parts = listOf(station.region.trim(), station.language.trim(), cleanGenre)
            .filter { it.isNotBlank() }
        return if (parts.isEmpty()) {
            sourceLabelFor(station.genre, station.url).ifBlank { DEFAULT_ARTIST }
        } else {
            parts.joinToString(" • ")
        }
    }

    /** Pure-JVM helper: returns validated http(s) URL or [FALLBACK_ARTWORK_URI]. */
    internal fun effectiveArtworkUri(rawArtworkUrl: String): String {
        val trimmed = rawArtworkUrl.trim()
        return if (isPlayableHttpUrl(trimmed)) trimmed else FALLBACK_ARTWORK_URI
    }

    /** Pure-JVM helper: checks whether [url] is an http(s) URL with a non-blank host. */
    internal fun isPlayableHttpUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        return try {
            !URI(trimmed).host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * True when [station]'s primary key is a web page that has to be resolved before the
     * car (or ExoPlayer) can play it: `directory-page:*` for saved web stations and
     * `directory:*` for the legacy rows older exports used.
     */
    internal fun isDirectoryRow(station: StationEntity): Boolean =
        station.genre.startsWith("directory-page", ignoreCase = true) ||
            station.genre.startsWith("directory:", ignoreCase = true)

    /** Pure-JVM helper: guards OnlineRadioFM pages from native Media3 / Auto playback. */
    internal fun isOnlineRadioFmUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        return try {
            val host = URI(trimmed).host.orEmpty()
            host.equals("onlineradiofm.in", ignoreCase = true) ||
                host.endsWith(".onlineradiofm.in", ignoreCase = true)
        } catch (_: Exception) {
            trimmed.contains("onlineradiofm.in", ignoreCase = true)
        }
    }

    internal fun hostLabel(url: String): String = try {
        URI(url.trim()).host?.takeIf { it.isNotBlank() } ?: "Live Radio"
    } catch (_: Exception) {
        "Live Radio"
    }

    /**
     * Pure-JVM helper: reads the stream URL OnlineRadioFM publishes in the station page's
     * inline script as `var FILE = "https://stream.zeno.fm/..."`. Returns null when the page
     * has no such line, which keeps a redesign of their player from breaking other sources.
     */
    internal fun extractOnlineRadioFmStream(html: String): String? =
        Regex(
            """var\s+FILE\s*=\s*['"]([^'"]+)['"]""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.takeIf { isPlayableHttpUrl(it) }

    /**
     * Pure-JVM / IO helper: fetches a RadioIndia.in, RadiosIndia.com or OnlineRadioFM.in
     * station page, decrypts `#radio-streams-json` (if present) or extracts
     * `var FILE`, `Playerjs`, JSON-LD `contentUrl` / direct stream candidates, and returns
     * the first reachable audio URL.
     */
    internal fun resolveDirectoryPageStream(pageUrl: String): String? {
        if (!isPlayableHttpUrl(pageUrl)) return null
        // Live page first; the bundled list is the second choice when the page cannot
        // be read or no longer publishes a stream.
        return runCatching { resolveDirectoryPageStreamFromPage(pageUrl) }.getOrNull()
            ?: OnlineRadioFmFallback.streamFor(pageUrl)
    }

    private fun resolveDirectoryPageStreamFromPage(pageUrl: String): String? {
        return try {
            val conn = (URL(pageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
                )
            }
            val html = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val candidates = LinkedHashSet<String>()

            // 0. OnlineRadioFM.in: plain `var FILE = "..."` in an inline script
            extractOnlineRadioFmStream(html)?.let { candidates.add(it) }

            // 1. RadioIndia.in encrypted #radio-streams-json + #last-update
            val jsonPayload = Regex(
                """id\s*=\s*['"]radio-streams-json['"][^>]*>([\s\S]*?)</script>""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val timestamp = Regex(
                """id\s*=\s*['"]last-update['"][^>]*data-timestamp\s*=\s*['"]([^'"]+)['"]""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (jsonPayload.isNotBlank() && timestamp.isNotBlank()) {
                runCatching {
                    val arr = JSONArray(jsonPayload)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        if (obj.optString("type").equals("mms", ignoreCase = true)) continue
                        val dec = WebCatalog.decryptStream(
                            obj.optString("cipher"),
                            obj.optString("iv"),
                            timestamp
                        )
                        if (isPlayableHttpUrl(dec)) {
                            candidates.add(dec!!)
                        }
                    }
                }
            }

            // 2. RadiosIndia.com Playerjs({ file: "..." })
            Regex(
                """Playerjs\s*\(\s*\{[\s\S]*?file\s*:\s*['"]([^'"]+)['"]""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1)
                ?.split(Regex("""\s+or\s+|[,|]""", RegexOption.IGNORE_CASE))
                ?.map { it.trim() }
                ?.filter { isPlayableHttpUrl(it) }
                ?.forEach { candidates.add(it) }

            // 3. JSON-LD contentUrl
            Regex(""""contentUrl"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)
                ?.trim()
                ?.takeIf { isPlayableHttpUrl(it) }
                ?.let { candidates.add(it) }

            // 4. Direct audio/playlist URLs in HTML
            Regex(
                """https?://[^\s"'<>\\]+(?:\.m3u8|\.mp3|\.aac|\.ogg|\.pls|/stream|/listen)[^\s"'<>\\]*""",
                RegexOption.IGNORE_CASE
            ).findAll(html)
                .map { it.value }
                .filter { isPlayableHttpUrl(it) }
                .forEach { candidates.add(it) }

            val ref = pageUrl.lowercase()
            val ordered = candidates
                .filterNot { candidate ->
                    val lower = candidate.lowercase()
                    (lower.contains("clubfm") && !ref.contains("club")) ||
                        (lower.contains("radiomango") && !ref.contains("mango")) ||
                        (lower.contains("mirchi") && !ref.contains("mirchi"))
                }
                .sortedBy { if (it.contains("tamilfmradios.com", ignoreCase = true)) 1 else 0 }
            // Prefer a candidate we can actually reach as audio; if none probe OK (some
            // broadcasters block the probe or redirect), still hand ExoPlayer the first
            // candidate so the station gets a chance to play instead of failing outright.
            ordered.firstOrNull { isReachableAudioStream(it, pageUrl) }
                ?: ordered.firstOrNull()
        } catch (_: Exception) {
            null
        }
    }

    internal fun isReachableAudioStream(streamUrl: String, referer: String? = null): Boolean {
        return try {
            val conn = (URL(streamUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_500
                readTimeout = 4_500
                instanceFollowRedirects = true
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
                )
                if (!referer.isNullOrBlank()) {
                    setRequestProperty("Referer", referer)
                }
            }
            val code = conn.responseCode
            val contentType = conn.contentType.orEmpty().lowercase()
            conn.disconnect()
            code in 200..299 && !contentType.contains("text/html")
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Pure-JVM helper: translates the browser's page window into SQL LIMIT/OFFSET.
     *
     * A page size of [Int.MAX_VALUE] (or anything not positive) means "the whole list",
     * which SQLite spells as LIMIT -1.
     */
    internal fun window(page: Int, pageSize: Int): Pair<Int, Int> {
        if (pageSize <= 0 || pageSize == Int.MAX_VALUE) return -1 to 0
        val safePage = page.coerceAtLeast(0)
        val offset = (safePage.toLong() * pageSize)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        return pageSize to offset
    }

    /**
     * Pure-JVM helper: unbounded page requests (`pageSize <= 0` or `Int.MAX_VALUE`) only
     * return items on `page == 0`; subsequent pages must return empty so browsers terminate.
     */
    internal fun isEmptyUnboundedPage(page: Int, pageSize: Int): Boolean =
        (pageSize <= 0 || pageSize == Int.MAX_VALUE) && page > 0

    /** Pure-JVM helper: builds deduplicated queue `[selected + others]` capped at [maxSize]. */
    internal fun buildExpandedQueueKeys(
        selectedUrl: String,
        candidates: List<StationEntity>,
        maxSize: Int = MAX_AUTO_QUEUE_SIZE
    ): List<StationEntity> {
        val out = ArrayList<StationEntity>(maxSize.coerceAtLeast(1))
        val seen = HashSet<String>()
        if (selectedUrl.isNotBlank()) seen.add(selectedUrl)
        for (station in candidates) {
            if (out.size >= (maxSize - 1).coerceAtLeast(0)) break
            val playable = station.playableStreamUrl()
            if (seen.add(station.url) && (playable == station.url || seen.add(playable))) {
                out.add(station)
            }
        }
        return out
    }

    @OptIn(UnstableApi::class)
    internal fun buildRootLibraryParams(
        base: MediaLibraryService.LibraryParams?
    ): MediaLibraryService.LibraryParams {
        val extras = Bundle(base?.extras ?: Bundle.EMPTY).apply {
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE,
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
            )
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
            )
            putBoolean(SEARCH_SUPPORTED_KEY, true)
        }
        return MediaLibraryService.LibraryParams.Builder()
            .setRecent(base?.isRecent == true)
            .setOffline(base?.isOffline == true)
            .setSuggested(base?.isSuggested == true)
            .setExtras(extras)
            .build()
    }
}

/**
 * Answers the car's library requests from the local station catalogue.
 *
 * Room reads run on a bounded 2-thread executor and come back as a
 * [ListenableFuture], so a large catalogue never blocks the session's main thread.
 * Page requests are pushed down to SQLite as LIMIT/OFFSET, so the browser gets each
 * station exactly once instead of the whole list per page.
 */
@OptIn(UnstableApi::class)
class AutoBrowseCallback(
    private val stationDao: StationDao,
    private val context: Context? = null
) : MediaLibraryService.MediaLibrarySession.Callback {

    private val threadCounter = AtomicInteger(0)
    private val executor: ListeningExecutorService =
        MoreExecutors.listeningDecorator(
            Executors.newFixedThreadPool(2) { runnable ->
                Thread(runnable, "auto-browse-${threadCounter.incrementAndGet()}").apply {
                    isDaemon = true
                }
            }
        )

    /** Stops the browse threads; called when the session service shuts down. */
    fun release() {
        executor.shutdown()
    }

    private fun isExternalController(controller: MediaSession.ControllerInfo): Boolean {
        val localPkg = context?.packageName ?: return false
        return controller.packageName != localPkg
    }

    private fun buildFavoriteButton(isFavorite: Boolean): CommandButton {
        val icon = if (isFavorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
        val label = if (isFavorite) "Remove from favourites" else "Add to favourites"
        return CommandButton.Builder(icon)
            .setSessionCommand(SessionCommand(AutoLibrary.ACTION_TOGGLE_FAVORITE, Bundle.EMPTY))
            .setDisplayName(label)
            .setEnabled(true)
            .build()
    }

    private fun buildMuteButton(isMuted: Boolean): CommandButton {
        val icon = if (isMuted) CommandButton.ICON_VOLUME_OFF else CommandButton.ICON_VOLUME_UP
        val label = if (isMuted) "Unmute" else "Mute"
        return CommandButton.Builder(icon)
            .setSessionCommand(SessionCommand(AutoLibrary.ACTION_TOGGLE_MUTE, Bundle.EMPTY))
            .setDisplayName(label)
            .setEnabled(true)
            .build()
    }

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): MediaSession.ConnectionResult {
        val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
            .buildUpon()
            .add(SessionCommand(AutoLibrary.ACTION_TOGGLE_FAVORITE, Bundle.EMPTY))
            .add(SessionCommand(AutoLibrary.ACTION_TOGGLE_MUTE, Bundle.EMPTY))
            .build()
        val builder = MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
            .setAvailableSessionCommands(commands)
            .setAvailablePlayerCommands(MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
        if (isExternalController(controller)) {
            val isMuted = session.player.volume <= 0.01f
            val buttons = listOf(buildFavoriteButton(isFavorite = false), buildMuteButton(isMuted))
            builder.setCustomLayout(buttons)
            builder.setMediaButtonPreferences(buttons)
        }
        return builder.build()
    }

    override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
        super.onPostConnect(session, controller)
        if (!isExternalController(controller)) return
        val currentUrl = extractStationUrl(session.player.currentMediaItem) ?: return
        refreshFavoriteButton(session, currentUrl)
    }

    override fun onCustomCommand(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        if (customCommand.customAction == AutoLibrary.ACTION_TOGGLE_MUTE) {
            val player = mediaSession.player
            val nextMuted = player.volume > 0.01f
            player.volume = if (nextMuted) 0f else 1f
            val currentUrl = extractStationUrl(player.currentMediaItem).orEmpty()
            if (currentUrl.isNotBlank()) {
                refreshFavoriteButton(mediaSession, currentUrl)
            } else {
                applySessionButtons(mediaSession, isFavorite = false, isMuted = nextMuted)
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
        if (customCommand.customAction != AutoLibrary.ACTION_TOGGLE_FAVORITE) {
            return super.onCustomCommand(mediaSession, controller, customCommand, args)
        }
        val currentItem = mediaSession.player.currentMediaItem
        val stationUrl = extractStationUrl(currentItem)
            ?: return Futures.immediateFuture(
                SessionResult(SessionError(SessionError.ERROR_BAD_VALUE, "No active station"))
            )
        val streamUrl = currentItem?.localConfiguration?.uri?.toString().orEmpty()
        val stationTitle = AutoLibrary.resolveStationTitle(currentItem)
        val artworkUrl = currentItem?.mediaMetadata?.artworkUri?.toString()
            ?.takeIf { AutoLibrary.isPlayableHttpUrl(it) }
            .orEmpty()
        val mainHandler = Handler(mediaSession.player.applicationLooper)
        return executor.submit(Callable {
            val nextFavorite = runBlocking {
                val existing = stationDao.findByUrl(stationUrl)
                    ?: streamUrl.takeIf { it.isNotBlank() }?.let { stationDao.findByUrl(it) }
                if (existing != null) {
                    val toggled = !existing.isFavorite
                    stationDao.upsert(existing.copy(isFavorite = toggled))
                    toggled
                } else if (AutoLibrary.isPlayableHttpUrl(stationUrl) &&
                    !AutoLibrary.isOnlineRadioFmUrl(stationUrl)
                ) {
                    stationDao.upsert(
                        StationEntity(
                            url = stationUrl,
                            title = stationTitle.ifBlank { "Live Radio" },
                            artworkUrl = artworkUrl,
                            isFavorite = true,
                            lastPlayedAt = System.currentTimeMillis()
                        )
                    )
                    true
                } else {
                    false
                }
            }
            mainHandler.post {
                applyFavoriteButton(mediaSession, nextFavorite)
            }
            SessionResult(SessionResult.RESULT_SUCCESS)
        })
    }

    fun refreshFavoriteButton(mediaSession: MediaSession, stationUrl: String) {
        if (stationUrl.isBlank()) return
        val currentItem = mediaSession.player.currentMediaItem
        val streamUrl = currentItem?.localConfiguration?.uri?.toString().orEmpty()
        val mainHandler = Handler(mediaSession.player.applicationLooper)
        executor.execute {
            val isFavorite = runBlocking {
                val existing = stationDao.findByUrl(stationUrl)
                    ?: streamUrl.takeIf { it.isNotBlank() && it != stationUrl }
                        ?.let { stationDao.findByUrl(it) }
                existing?.isFavorite ?: false
            }
            mainHandler.post {
                applyFavoriteButton(mediaSession, isFavorite)
            }
        }
    }

    private fun applyFavoriteButton(mediaSession: MediaSession, isFavorite: Boolean) {
        val isMuted = mediaSession.player.volume <= 0.01f
        applySessionButtons(mediaSession, isFavorite = isFavorite, isMuted = isMuted)
    }

    private fun applySessionButtons(
        mediaSession: MediaSession,
        isFavorite: Boolean,
        isMuted: Boolean
    ) {
        val buttons = listOf(buildFavoriteButton(isFavorite), buildMuteButton(isMuted))
        mediaSession.connectedControllers
            .filter { isExternalController(it) }
            .forEach { controller ->
                mediaSession.setCustomLayout(controller, buttons)
                mediaSession.setMediaButtonPreferences(controller, buttons)
            }
    }

    override fun onGetLibraryRoot(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<MediaItem>> {
        val root = if (params?.isRecent == true) {
            AutoLibrary.recentRootItem()
        } else {
            AutoLibrary.rootItem()
        }
        return Futures.immediateFuture(
            LibraryResult.ofItem(root, AutoLibrary.buildRootLibraryParams(params))
        )
    }

    override fun onGetChildren(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        if (parentId == AutoLibrary.ROOT_ID) {
            val items = if (page == 0) {
                ImmutableList.copyOf(AutoLibrary.rootFolders())
            } else {
                ImmutableList.of()
            }
            return Futures.immediateFuture(LibraryResult.ofItemList(items, params))
        }
        if (parentId == AutoLibrary.RECENT_ROOT_ID) {
            if (page > 0) {
                return Futures.immediateFuture(
                    LibraryResult.ofItemList(ImmutableList.of(), params)
                )
            }
            val limit = if (pageSize <= 0 || pageSize == Int.MAX_VALUE) {
                AutoLibrary.RECENT_ROOT_LIMIT
            } else {
                pageSize.coerceAtMost(AutoLibrary.RECENT_ROOT_LIMIT)
            }
            return executor.submit(Callable {
                val stations = runBlocking {
                    stationDao.getRecentPage(limit, 0).ifEmpty {
                        stationDao.getFavoritesPage(limit, 0).ifEmpty {
                            stationDao.getAllPage(limit, 0)
                        }
                    }
                }
                LibraryResult.ofItemList(
                    ImmutableList.copyOf(stations.map(AutoLibrary::stationItem)),
                    params
                )
            })
        }
        if (AutoLibrary.isEmptyUnboundedPage(page, pageSize)) {
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.of(), params)
            )
        }
        val query: (suspend (Int, Int) -> List<StationEntity>)? = when (parentId) {
            AutoLibrary.FAVORITES_ID -> { limit, offset ->
                stationDao.getAllFavoritesPage(limit, offset)
            }
            AutoLibrary.RECENT_ID -> { limit, offset ->
                stationDao.getRecentPage(limit, offset)
            }
            AutoLibrary.ALL_ID -> { limit, offset ->
                stationDao.getAllPage(limit, offset)
            }
            else -> null
        }
        if (query == null) {
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.of(), params)
            )
        }
        return pageOf(params, page, pageSize, query)
    }

    override fun onGetItem(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String
    ): ListenableFuture<LibraryResult<MediaItem>> {
        if (mediaId == AutoLibrary.ROOT_ID) {
            return Futures.immediateFuture(LibraryResult.ofItem(AutoLibrary.rootItem(), null))
        }
        AutoLibrary.folderItem(mediaId)?.let { folder ->
            return Futures.immediateFuture(LibraryResult.ofItem(folder, null))
        }
        return executor.submit(Callable {
            stationById(mediaId)?.let { LibraryResult.ofItem(AutoLibrary.stationItem(it), null) }
                ?: LibraryResult.ofError(
                    SessionError(SessionError.ERROR_BAD_VALUE, "Station not found")
                )
        })
    }

    /**
     * Confirms that this library can be searched, which the car checks before offering
     * search at all. Media3's default answer is RESULT_ERROR_NOT_SUPPORTED, so without
     * this override the head unit would never show a search affordance. The matching
     * stations are served page by page from [onGetSearchResult].
     */
    override fun onSearch(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<Void>> =
        Futures.immediateFuture(LibraryResult.ofVoid())

    /**
     * One page of stations whose title contains [query], read on the browse executor and
     * paged in SQL exactly like the folder listings, so long result lists stay cheap.
     * Media3 guarantees a non-empty query here, but a blank one is still answered with an
     * empty list rather than "every station", which is what an unescaped LIKE would match.
     */
    override fun onGetSearchResult(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        val term = query.trim()
        if (term.isEmpty() || AutoLibrary.isEmptyUnboundedPage(page, pageSize)) {
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.of(), params)
            )
        }
        return pageOf(params, page, pageSize) { limit, offset ->
            stationDao.searchPage(term, limit, offset)
        }
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>
    ): ListenableFuture<List<MediaItem>> {
        if (mediaItems.size > 1 && mediaItems.all { hasCompleteMetadata(it) }) {
            return Futures.immediateFuture(mediaItems)
        }
        return executor.submit(Callable {
            mediaItems.mapNotNull { item ->
                val resolved = resolveItem(item) ?: return@mapNotNull null
                // A single item is what the car is about to play; a whole queue is not, so
                // only the one-off request pays for the staleness check.
                if (mediaItems.size == 1) refreshStaleDirectoryItem(resolved) ?: resolved else resolved
            }
        })
    }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        return executor.submit(Callable {
            val resolved = mediaItems.mapNotNull { item -> resolveItem(item) }
            if (resolved.isEmpty()) {
                return@Callable MediaSession.MediaItemsWithStartPosition(
                    resolved,
                    0,
                    startPositionMs
                )
            }
            val start = startIndex.coerceIn(0, resolved.lastIndex)
            val prepared = resolved.toMutableList()
            prepared[start] = refreshStaleDirectoryItem(prepared[start]) ?: prepared[start]
            if (isExternalController(controller) && prepared.size == 1) {
                val selected = prepared.first()
                val selectedId = extractStationUrl(selected) ?: selected.mediaId
                val candidates = runBlocking {
                    stationDao.getFavoritesPage(AutoLibrary.MAX_AUTO_QUEUE_SIZE, 0) +
                        stationDao.getAllPage(AutoLibrary.MAX_AUTO_QUEUE_SIZE, 0)
                }
                val others = AutoLibrary.buildExpandedQueueKeys(
                    selectedUrl = selectedId,
                    candidates = candidates,
                    maxSize = AutoLibrary.MAX_AUTO_QUEUE_SIZE
                ).map(AutoLibrary::stationItem)
                val queue = listOf(selected) + others
                MediaSession.MediaItemsWithStartPosition(queue, 0, C.TIME_UNSET)
            } else {
                MediaSession.MediaItemsWithStartPosition(prepared, start, startPositionMs)
            }
        })
    }

    /**
     * The single place a car tap turns a station page into audio. A favourite saved before
     * its stream was known (or a queue entry the car kept from an earlier session) can hold
     * a page URL or a stream the broadcaster has since moved. The database copy wins when it
     * is newer; otherwise the queued URL is checked once and re-resolved when it no longer
     * answers, so a stale cache cannot surface as "this station does not play".
     *
     * Returns null when the item is ready to play as it is.
     */
    private fun refreshStaleDirectoryItem(item: MediaItem): MediaItem? {
        val stationUrl = extractStationUrl(item) ?: return null
        val station = stationById(stationUrl) ?: return null
        if (!AutoLibrary.isDirectoryRow(station)) {
            return null
        }
        val cached = station.resolvedStreamUrl.trim()
        val queued = item.localConfiguration?.uri?.toString().orEmpty().trim()
        if (cached.isNotBlank() && cached != queued) return AutoLibrary.stationItem(station)
        if (AutoLibrary.isReachableAudioStream(queued, station.url)) return null
        val fresh = AutoLibrary.resolveDirectoryPageStream(station.url) ?: return null
        runCatching { runBlocking { stationDao.updateResolvedStreamUrl(station.url, fresh) } }
        return AutoLibrary.stationItem(station.copy(resolvedStreamUrl = fresh))
    }

    internal suspend fun resolvePlaybackResumptionForTest(): MediaSession.MediaItemsWithStartPosition {
        val station = stationDao.getRecentPage(1, 0).firstOrNull()
            ?: stationDao.getFavoritesPage(1, 0).firstOrNull()
            ?: stationDao.getAllPage(1, 0).firstOrNull()
        val item = station?.let(AutoLibrary::stationItem)
            ?: resumeItemFromPrefs()
            ?: throw NoSuchElementException("No playable station available")
        return MediaSession.MediaItemsWithStartPosition(listOf(item), 0, C.TIME_UNSET)
    }

    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        isForPlayback: Boolean
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        return executor.submit(Callable {
            // If something is already playing in this service, hand the car the exact
            // item that is on air instead of re-deriving one from the database. Re-deriving
            // could pick a different (possibly stale) station and surface as "Source error".
            val current = mediaSession.player.currentMediaItem
            if (current != null) {
                val uriStr = current.localConfiguration?.uri?.toString().orEmpty().trim()
                if (AutoLibrary.isPlayableHttpUrl(uriStr) &&
                    !AutoLibrary.isOnlineRadioFmUrl(uriStr)
                ) {
                    return@Callable MediaSession.MediaItemsWithStartPosition(
                        listOf(current), 0, C.TIME_UNSET
                    )
                }
            }
            runBlocking { resolvePlaybackResumptionForTest() }
        })
    }

    private fun hasCompleteMetadata(item: MediaItem): Boolean {
        val local = item.localConfiguration ?: return false
        val uriStr = local.uri.toString()
        if (item.mediaId.isBlank() || uriStr.isBlank()) return false
        if (!AutoLibrary.isPlayableHttpUrl(uriStr) || AutoLibrary.isOnlineRadioFmUrl(uriStr)) {
            return false
        }
        val extras = item.mediaMetadata.extras ?: return false
        return !extras.getString(AutoLibrary.EXTRA_STATION_TITLE).isNullOrBlank() &&
            !extras.getString(AutoLibrary.EXTRA_STATION_URL).isNullOrBlank()
    }

    private fun resolveItem(item: MediaItem): MediaItem? {
        // 1. Preserve explicit localConfiguration URI and ensure mediaId + authoritative extras.
        val localUri = item.localConfiguration?.uri
        if (localUri != null) {
            val uriStr = localUri.toString()
            if (!AutoLibrary.isPlayableHttpUrl(uriStr) || AutoLibrary.isOnlineRadioFmUrl(uriStr)) {
                return null
            }
            if (hasCompleteMetadata(item)) return item
            val mediaId = item.mediaId.ifBlank { uriStr }
            val meta = item.mediaMetadata
            val existingTitle = meta.extras?.getString(AutoLibrary.EXTRA_STATION_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: meta.station?.toString()?.takeIf { it.isNotBlank() }
                ?: meta.title?.toString()?.takeIf { it.isNotBlank() }
                ?: stationById(mediaId)?.title
                ?: AutoLibrary.hostLabel(uriStr)
            val existingUrl = meta.extras?.getString(AutoLibrary.EXTRA_STATION_URL)
                ?.takeIf { it.isNotBlank() }
                ?: mediaId
            val updatedExtras = Bundle(meta.extras ?: Bundle.EMPTY).apply {
                putString(AutoLibrary.EXTRA_STATION_TITLE, existingTitle)
                putString(AutoLibrary.EXTRA_STATION_URL, existingUrl)
            }
            val updatedMeta = meta.buildUpon()
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .setStation(existingTitle)
                .setTitle(meta.title?.takeIf { it.isNotBlank() } ?: existingTitle)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setExtras(updatedExtras)
                .build()
            return item.buildUpon()
                .setMediaId(mediaId)
                .setMediaMetadata(updatedMeta)
                .build()
        }

        // 2. Request metadata mediaUri (e.g. Assistant URI handoff).
        val requestUri = item.requestMetadata.mediaUri?.toString()?.trim().orEmpty()
        if (requestUri.isNotEmpty()) {
            stationById(requestUri)?.let { return AutoLibrary.stationItem(it) }
            if (AutoLibrary.isPlayableHttpUrl(requestUri) &&
                !AutoLibrary.isOnlineRadioFmUrl(requestUri)
            ) {
                return AutoLibrary.playableItemFromUrl(
                    streamUrl = requestUri,
                    title = item.mediaMetadata.title?.toString().orEmpty()
                )
            }
        }

        // 3. Explicit mediaId (Room URL or direct stream URL).
        val mediaId = item.mediaId.trim()
        if (mediaId.isNotEmpty()) {
            stationById(mediaId)?.let { station ->
                val isDir = station.genre.startsWith("directory-page:", ignoreCase = true) ||
                    station.genre.startsWith("directory:", ignoreCase = true)
                val currentPlayable = station.playableStreamUrl()
                if (isDir &&
                    (station.resolvedStreamUrl.isBlank() || !AutoLibrary.isReachableAudioStream(currentPlayable, station.url))
                ) {
                    val fresh = AutoLibrary.resolveDirectoryPageStream(station.url)
                    if (!fresh.isNullOrBlank()) {
                        runBlocking { stationDao.updateResolvedStreamUrl(station.url, fresh) }
                        return AutoLibrary.stationItem(station.copy(resolvedStreamUrl = fresh))
                    }
                }
                return AutoLibrary.stationItem(station)
            }
            if (AutoLibrary.isPlayableHttpUrl(mediaId) &&
                !AutoLibrary.isOnlineRadioFmUrl(mediaId)
            ) {
                return AutoLibrary.playableItemFromUrl(
                    streamUrl = mediaId,
                    title = item.mediaMetadata.title?.toString().orEmpty()
                )
            }
        }

        // 4. Voice search query resolution ("Play <station> on Radio India" or blank query).
        val searchQuery = item.requestMetadata.searchQuery?.trim().orEmpty()
        if (searchQuery.isNotEmpty()) {
            val hit = runBlocking { stationDao.searchPage(searchQuery, 1, 0).firstOrNull() }
            if (hit != null) return AutoLibrary.stationItem(hit)
            return null
        }

        val fallback = runBlocking {
            stationDao.getRecentPage(1, 0).firstOrNull()
                ?: stationDao.getFavoritesPage(1, 0).firstOrNull()
                ?: stationDao.getAllPage(1, 0).firstOrNull()
        }
        return fallback?.let(AutoLibrary::stationItem) ?: resumeItemFromPrefs()
    }

    private fun resumeItemFromPrefs(): MediaItem? {
        val appContext = context ?: return null
        val prefs = appContext.getSharedPreferences(AutoLibrary.PREFS_NAME, Context.MODE_PRIVATE)
        val url = prefs.getString("last_station_url", null)?.trim().orEmpty()
        val genre = prefs.getString("last_station_genre", "").orEmpty()
        if (!AutoLibrary.isPlayableHttpUrl(url) ||
            AutoLibrary.isOnlineRadioFmUrl(url) ||
            genre.startsWith("directory-page", ignoreCase = true)
        ) {
            return null
        }
        val title = prefs.getString("last_station_title", "").orEmpty()
        val artwork = prefs.getString("last_station_artwork", "").orEmpty()
        val region = prefs.getString("last_station_region", "").orEmpty()
        val language = prefs.getString("last_station_language", "").orEmpty()
        val cleanGenre = genre.takeUnless {
            it.startsWith("directory-stream:", ignoreCase = true) ||
                it.startsWith("directory:", ignoreCase = true)
        }.orEmpty()
        val subtitle = listOf(region, language, cleanGenre)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { "Radio India • Live radio" }
        return AutoLibrary.playableItemFromUrl(
            streamUrl = url,
            title = title,
            stationUrl = url,
            artworkUrl = artwork,
            subtitle = subtitle
        )
    }

    private fun extractStationUrl(item: MediaItem?): String? {
        if (item == null) return null
        return item.mediaMetadata.extras?.getString(AutoLibrary.EXTRA_STATION_URL)
            ?.trim()?.ifBlank { null }
            ?: item.mediaId.trim().ifBlank { null }
            ?: item.localConfiguration?.uri?.toString()?.trim()?.ifBlank { null }
    }

    private fun stationById(url: String): StationEntity? = runBlocking { stationDao.findByUrl(url) }

    /**
     * Serves one page of [read] on the browse executor. Shared by the folder listings and
     * search, so both answer with the same executor, LIMIT/OFFSET window and
     * RESULT_SUCCESS contract.
     */
    private fun pageOf(
        params: MediaLibraryService.LibraryParams?,
        page: Int,
        pageSize: Int,
        read: suspend (limit: Int, offset: Int) -> List<StationEntity>
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        val (limit, offset) = AutoLibrary.window(page, pageSize)
        return executor.submit(Callable {
            val items = runBlocking { read(limit, offset) }.map(AutoLibrary::stationItem)
            LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
        })
    }
}
