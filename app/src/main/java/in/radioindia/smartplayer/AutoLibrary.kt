package `in`.radioindia.smartplayer

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import `in`.radioindia.smartplayer.data.StationDao
import `in`.radioindia.smartplayer.data.StationEntity
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

/**
 * Browse tree the car head unit reads through the media browser API.
 *
 * Android Auto never renders the app's Compose UI: it asks the session service for
 * a library root, then for the children of each browsable node. The catalogue is the
 * same local Room table the phone UI plays from, so anything saved in the app (or
 * imported through the file picker) is reachable from the car.
 *
 * Station nodes carry their stream URI directly, so a tap in the car can prepare and
 * play without the phone Activity being involved.
 */
object AutoLibrary {
    const val ROOT_ID = "auto_root"
    const val FAVORITES_ID = "auto_favorites"
    const val RECENT_ID = "auto_recent"
    const val ALL_ID = "auto_all"

    /** Shared with the phone UI: the same title/artist convention the mini-player shows. */
    private const val DEFAULT_ARTIST = "Radio India • Live radio"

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

    fun rootFolders(): List<MediaItem> = folders.map { folder(it.id, it.title, it.subtitle) }

    fun folderItem(id: String): MediaItem? =
        folders.firstOrNull { it.id == id }?.let { folder(it.id, it.title, it.subtitle) }

    private fun folder(id: String, title: String, subtitle: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(subtitle)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .build()
            )
            .build()

    /**
     * A playable station: the stream URL is both the media id and the media URI, so the
     * item stays self-describing after it leaves this process.
     */
    fun stationItem(station: StationEntity): MediaItem {
        val artworkUri = station.artworkUrl.trim().takeIf { it.isNotEmpty() }?.let(Uri::parse)
        val metadata = MediaMetadata.Builder()
            .setTitle(station.title)
            .setArtist(artistFor(station))
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .apply { if (artworkUri != null) setArtworkUri(artworkUri) }
            .build()
        return MediaItem.Builder()
            .setMediaId(station.url)
            .setUri(station.url)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun artistFor(station: StationEntity): String {
        val parts = listOf(station.region, station.language, station.genre).filter { it.isNotBlank() }
        return if (parts.isEmpty()) DEFAULT_ARTIST else parts.joinToString(" • ")
    }
}

/**
 * Answers the car's library requests from the local station catalogue.
 *
 * Room reads run on a private single-thread executor and come back as a
 * [ListenableFuture], so a large catalogue never blocks the session's main thread.
 * Page requests are pushed down to SQLite as LIMIT/OFFSET, so the browser gets each
 * station exactly once instead of the whole list per page.
 */
class AutoBrowseCallback(
    private val stationDao: StationDao
) : MediaLibraryService.MediaLibrarySession.Callback {

    private val executor: ListeningExecutorService =
        MoreExecutors.listeningDecorator(
            Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "auto-browse").apply { isDaemon = true }
            }
        )

    /** Stops the browse thread; called when the session service shuts down. */
    fun release() {
        executor.shutdown()
    }

    override fun onGetLibraryRoot(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<MediaItem>> =
        Futures.immediateFuture(LibraryResult.ofItem(AutoLibrary.rootItem(), params))

    override fun onGetChildren(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        if (parentId == AutoLibrary.ROOT_ID) {
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.copyOf(AutoLibrary.rootFolders()), params)
            )
        }
        val query: (suspend (Int, Int) -> List<StationEntity>)? = when (parentId) {
            AutoLibrary.FAVORITES_ID -> { limit, offset ->
                stationDao.getFavoritesPage(limit, offset)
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
        val (limit, offset) = window(page, pageSize)
        return executor.submit(Callable {
            val children = runBlocking { query(limit, offset) }
                .map(AutoLibrary::stationItem)
            LibraryResult.ofItemList(ImmutableList.copyOf(children), params)
        })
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
                ?: LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
        })
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>
    ): ListenableFuture<List<MediaItem>> {
        // Station items already carry their stream URI; anything else is re-resolved by id
        // so a stale catalogue reference still plays.
        if (mediaItems.all { it.localConfiguration != null }) {
            return Futures.immediateFuture(mediaItems)
        }
        return executor.submit(Callable {
            mediaItems.map { item ->
                if (item.localConfiguration != null) {
                    item
                } else {
                    stationById(item.mediaId)?.let(AutoLibrary::stationItem) ?: item
                }
            }
        })
    }

    private fun stationById(url: String): StationEntity? = runBlocking { stationDao.findByUrl(url) }

    /**
     * Translates the browser's page window into SQL LIMIT/OFFSET.
     *
     * A page size of [Int.MAX_VALUE] (or anything not positive) means "the whole list",
     * which SQLite spells as LIMIT -1. A genuinely paged request is passed through so
     * consecutive pages read consecutive rows.
     */
    private fun window(page: Int, pageSize: Int): Pair<Int, Int> {
        if (pageSize <= 0 || pageSize == Int.MAX_VALUE) return -1 to 0
        val safePage = page.coerceAtLeast(0)
        val offset = (safePage.toLong() * pageSize)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        return pageSize to offset
    }
}
