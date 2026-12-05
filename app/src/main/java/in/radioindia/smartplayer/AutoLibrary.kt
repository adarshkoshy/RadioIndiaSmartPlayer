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
import `in`.radioindia.smartplayer.data.StationDao
import `in`.radioindia.smartplayer.data.StationEntity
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

    fun rootItem(): MediaItem = folder(
        id = ROOT_ID,
        title = "Radio India",
        subtitle = "Favourites, recently played and every saved station"
    )

    fun folder(id: String, title: String, subtitle: String): MediaItem =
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
 * Room queries are suspend functions and the browser callbacks are synchronous, so each
 * folder read is bridged with [runBlocking]; the catalogue is small (one row per saved
 * station) and the query is a plain indexed read.
 */
class AutoBrowseCallback(
    private val stationDao: StationDao
) : MediaLibraryService.MediaLibrarySession.Callback {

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
        val children = when (parentId) {
            AutoLibrary.ROOT_ID -> listOf(
                AutoLibrary.folder(
                    AutoLibrary.FAVORITES_ID,
                    "Favourites",
                    "Stations you pinned"
                ),
                AutoLibrary.folder(
                    AutoLibrary.RECENT_ID,
                    "Recently played",
                    "The last 30 stations you listened to"
                ),
                AutoLibrary.folder(
                    AutoLibrary.ALL_ID,
                    "All stations",
                    "Everything in your catalogue"
                )
            )
            AutoLibrary.FAVORITES_ID -> stations { stationDao.getFavorites() }
            AutoLibrary.RECENT_ID -> stations { stationDao.getRecent() }
            AutoLibrary.ALL_ID -> stations { stationDao.getAll() }
            else -> emptyList()
        }
        return Futures.immediateFuture(
            LibraryResult.ofItemList(ImmutableList.copyOf(children), params)
        )
    }

    override fun onGetItem(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String
    ): ListenableFuture<LibraryResult<MediaItem>> {
        val item = when (mediaId) {
            AutoLibrary.ROOT_ID -> AutoLibrary.rootItem()
            AutoLibrary.FAVORITES_ID, AutoLibrary.RECENT_ID, AutoLibrary.ALL_ID ->
                AutoLibrary.folder(mediaId, folderTitle(mediaId), folderSubtitle(mediaId))
            else -> runBlocking { stationDao.findByUrl(mediaId) }?.let(AutoLibrary::stationItem)
        }
        return Futures.immediateFuture(
            if (item != null) {
                LibraryResult.ofItem(item, null)
            } else {
                LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
            }
        )
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>
    ): ListenableFuture<List<MediaItem>> {
        // Station items already carry their stream URI; anything else is re-resolved by id
        // so a stale catalogue reference still plays.
        val resolved = mediaItems.map { item ->
            if (item.localConfiguration != null) {
                item
            } else {
                runBlocking { stationDao.findByUrl(item.mediaId) }
                    ?.let(AutoLibrary::stationItem)
                    ?: item
            }
        }
        return Futures.immediateFuture(resolved)
    }

    private fun stations(query: suspend () -> List<StationEntity>): List<MediaItem> =
        runBlocking { query() }.map(AutoLibrary::stationItem)

    private fun folderTitle(id: String): String = when (id) {
        AutoLibrary.FAVORITES_ID -> "Favourites"
        AutoLibrary.RECENT_ID -> "Recently played"
        else -> "All stations"
    }

    private fun folderSubtitle(id: String): String = when (id) {
        AutoLibrary.FAVORITES_ID -> "Stations you pinned"
        AutoLibrary.RECENT_ID -> "The last 30 stations you listened to"
        else -> "Everything in your catalogue"
    }
}
