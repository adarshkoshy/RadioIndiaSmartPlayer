package `in`.radioindia.smartplayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import `in`.radioindia.smartplayer.data.StationDao
import `in`.radioindia.smartplayer.data.StationDatabase
import `in`.radioindia.smartplayer.data.playableStreamUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns the audio engine and media session outside the Activity.
 * Media3 manages the ongoing playback notification and system transport controls.
 *
 * v2.7 playback hardening:
 * - Media audio attributes with automatic audio-focus handling (ducking/pause
 *   against other apps' media, e.g. calls and navigation prompts).
 * - setHandleAudioBecomingNoisy: pause when headphones disconnect or the
 *   audio route changes to an output the user did not choose.
 * - Network wake mode: the player holds a partial wake lock while buffering
 *   so live streams keep filling the buffer with the screen off.
 * - onTaskRemoved: the service stops itself when the app task is swiped away
 *   and nothing is playing and no external (Auto) controller is connected.
 *
 * v2.8 / v2.9 / v3.0:
 * - Radio-tuned DefaultLoadControl for faster stream start and steady buffering.
 * - Reactive Room fingerprint observation for Android Auto browse tree refresh.
 * - Persists lastPlayedAt & last_station_* on every stream transition.
 */
@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaLibraryService() {
    private var mediaSession: MediaLibraryService.MediaLibrarySession? = null
    private var browseCallback: AutoBrowseCallback? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var consecutiveAutoErrors = 0

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        // v2.8: a stable audio session id the equalizer can attach to.
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val audioSessionId = audioManager?.generateAudioSessionId() ?: AudioManager.ERROR
        // Some broadcaster endpoints reject ExoPlayer's default user agent or
        // redirect HTTPS pages to HTTP audio endpoints. Use a browser-like UA,
        // follow cross-protocol redirects, and keep sensible connection timeouts.
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
        val mediaSourceFactory = DefaultMediaSourceFactory(
            DefaultDataSource.Factory(this, httpFactory)
        )
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 12_000,
                /* maxBufferMs = */ 30_000,
                /* bufferForPlaybackMs = */ 1_250,
                /* bufferForPlaybackAfterRebufferMs = */ 2_500
            )
            .build()
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        val effectiveSessionId = if (audioSessionId != AudioManager.ERROR && audioSessionId > 0) {
            player.setAudioSessionId(audioSessionId)
            audioSessionId
        } else {
            player.audioSessionId
        }
        val prefs = getSharedPreferences(AutoLibrary.PREFS_NAME, MODE_PRIVATE)
        if (effectiveSessionId > 0) {
            EqualizerManager.attach(effectiveSessionId, prefs)
            // v2.9: bass boost / stereo widening / loudness on the same session.
            AudioEffectsManager.attach(effectiveSessionId, prefs)
        }
        val stationDao = StationDatabase.get(this).stationDao()
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    PlaybackStats.clear()
                } else {
                    publishAudioFormat(player)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    consecutiveAutoErrors = 0
                    NotificationManagerCompat.from(this@RadioPlaybackService)
                        .cancel(WEB_NOTIFICATION_ID)
                }
                if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    PlaybackStats.clear()
                } else {
                    publishAudioFormat(player)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val session = mediaSession ?: return
                val hasExternalController = session.connectedControllers.any { it.packageName != packageName }
                if (hasExternalController && player.hasNextMediaItem() && consecutiveAutoErrors < 3) {
                    consecutiveAutoErrors++
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                publishAudioFormat(player)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (mediaItem == null) return
                val stationUrl = mediaItem.mediaMetadata.extras
                    ?.getString(AutoLibrary.EXTRA_STATION_URL)
                    ?.trim()
                    ?.ifBlank { null }
                    ?: mediaItem.mediaId.trim().ifBlank { null }
                    ?: mediaItem.localConfiguration?.uri?.toString().orEmpty()
                val streamUrl = mediaItem.localConfiguration?.uri?.toString().orEmpty()
                val lookupUrl = stationUrl.ifBlank { streamUrl }
                if (!AutoLibrary.isPlayableHttpUrl(lookupUrl) ||
                    AutoLibrary.isOnlineRadioFmUrl(lookupUrl)
                ) {
                    return
                }
                val title = AutoLibrary.resolveStationTitle(mediaItem)
                val artwork = mediaItem.mediaMetadata.artworkUri?.toString()
                    ?.takeIf { AutoLibrary.isPlayableHttpUrl(it) }
                    .orEmpty()
                val now = System.currentTimeMillis()
                serviceScope.launch {
                    stationDao.touchLastPlayed(lookupUrl, now)
                    if (streamUrl.isNotBlank() && streamUrl != lookupUrl) {
                        stationDao.touchLastPlayed(streamUrl, now)
                    }
                    val existing = stationDao.findByUrl(lookupUrl)
                        ?: streamUrl.takeIf { it.isNotBlank() }?.let { stationDao.findByUrl(it) }
                    val effectiveTitle = existing?.title?.ifBlank { null } ?: title
                    val effectiveArtwork = existing?.artworkUrl?.ifBlank { null } ?: artwork
                    val playableUrl = existing?.playableStreamUrl()
                        ?.takeIf { AutoLibrary.isPlayableHttpUrl(it) }
                        ?: streamUrl.takeIf { AutoLibrary.isPlayableHttpUrl(it) }
                        ?: lookupUrl
                    val rawGenre = existing?.genre.orEmpty()
                    val effectiveGenre = if (rawGenre.startsWith("directory-page:", ignoreCase = true)) {
                        "directory-stream:${rawGenre.substringAfter(':')}"
                    } else {
                        rawGenre
                    }
                    prefs.edit {
                        putString("last_station_title", effectiveTitle)
                        putString("last_station_url", playableUrl)
                        putString("last_station_artwork", effectiveArtwork)
                        if (existing != null) {
                            putString("last_station_region", existing.region)
                            putString("last_station_language", existing.language)
                            putString("last_station_genre", effectiveGenre)
                        } else {
                            val prevUrl = prefs.getString("last_station_url", null)?.trim().orEmpty()
                            if (prevUrl != playableUrl) {
                                putString("last_station_region", "")
                                putString("last_station_language", "")
                                putString("last_station_genre", "")
                            }
                        }
                    }
                }
                mediaSession?.let { session ->
                    browseCallback?.refreshFavoriteButton(session, lookupUrl)
                }
            }
        })

        // v3.0: a library session so Android Auto can browse the local catalogue and
        // start a station without the phone UI; tapping the car's now-playing row opens
        // the app on its normal screen.
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val callback = AutoBrowseCallback(stationDao, this)
        browseCallback = callback
        mediaSession = MediaLibraryService.MediaLibrarySession.Builder(this, player, callback)
            .setSessionActivity(openApp)
            .build()

        serviceScope.launch {
            stationDao.observeCarPlayableFingerprint()
                .distinctUntilChanged()
                .collect {
                    withContext(Dispatchers.Main) {
                        val session = mediaSession ?: return@withContext
                        session.notifyChildrenChanged(AutoLibrary.ROOT_ID, 3, null)
                        session.notifyChildrenChanged(
                            AutoLibrary.RECENT_ROOT_ID,
                            AutoLibrary.RECENT_ROOT_LIMIT,
                            null
                        )
                        session.notifyChildrenChanged(AutoLibrary.FAVORITES_ID, Int.MAX_VALUE, null)
                        session.notifyChildrenChanged(AutoLibrary.RECENT_ID, 30, null)
                        session.notifyChildrenChanged(AutoLibrary.ALL_ID, Int.MAX_VALUE, null)
                        val currentUrl = player.currentMediaItem
                            ?.let { item ->
                                item.mediaId.ifBlank {
                                    item.localConfiguration?.uri?.toString().orEmpty()
                                }
                            }
                            .orEmpty()
                        if (currentUrl.isNotBlank()) {
                            browseCallback?.refreshFavoriteButton(session, currentUrl)
                        }
                    }
                }
        }

        serviceScope.launch {
            resolveUnresolvedFavorites(stationDao)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW_WEB_NOTIFICATION -> {
                val title = intent.getStringExtra(EXTRA_WEB_TITLE).orEmpty().ifBlank { "Live Radio" }
                val source = intent.getStringExtra(EXTRA_WEB_SOURCE).orEmpty().ifBlank { "OnlineRadioFM.in" }
                val isPlaying = intent.getBooleanExtra(EXTRA_WEB_PLAYING, true)
                val isMuted = intent.getBooleanExtra(EXTRA_WEB_MUTED, false)
                showWebPlaybackNotification(title, source, isPlaying, isMuted)
            }
            ACTION_HIDE_WEB_NOTIFICATION -> {
                NotificationManagerCompat.from(this).cancel(WEB_NOTIFICATION_ID)
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun showWebPlaybackNotification(
        stationTitle: String,
        sourceLabel: String,
        isPlaying: Boolean,
        isMuted: Boolean
    ) {
        ensureWebNotificationChannel()
        val openApp = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val mutePending = PendingIntent.getBroadcast(
            this,
            2,
            Intent(ACTION_WEB_TOGGLE_MUTE).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getBroadcast(
            this,
            3,
            Intent(ACTION_WEB_STOP).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val statusLabel = when {
            isMuted -> "Muted"
            isPlaying -> "Playing"
            else -> "Paused"
        }
        val muteActionTitle = if (isMuted) "Unmute" else "Mute"
        val notification = NotificationCompat.Builder(this, WEB_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_auto_station_art)
            .setContentTitle(stationTitle)
            .setContentText("$sourceLabel • $statusLabel")
            .setSubText(sourceLabel)
            .setContentIntent(openApp)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, muteActionTitle, mutePending)
            .addAction(0, "Stop", stopPending)
            .build()
        try {
            NotificationManagerCompat.from(this).notify(WEB_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet on Android 13+.
        }
    }

    private fun ensureWebNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(WEB_NOTIFICATION_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            WEB_NOTIFICATION_CHANNEL_ID,
            "Directory Radio Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows active directory station name, source, and mute/stop controls"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Warms the cached stream for favourites saved before their page was ever resolved, so
     * the car's browse list carries audio URLs instead of station pages. A cached URL that
     * has gone dead is deliberately left to the play-time check in AutoBrowseCallback, which
     * only pays for a probe when a station is actually about to play.
     */
    private suspend fun resolveUnresolvedFavorites(stationDao: StationDao) {
        val favorites = runCatching { stationDao.getFavorites() }.getOrElse { return }
        favorites.filter { entity ->
            AutoLibrary.isDirectoryRow(entity) &&
                entity.resolvedStreamUrl.isBlank() &&
                !AutoLibrary.isOnlineRadioFmUrl(entity.url) &&
                AutoLibrary.isPlayableHttpUrl(entity.url)
        }.forEach { entity ->
            val stream = AutoLibrary.resolveDirectoryPageStream(entity.url).orEmpty()
            if (stream.isNotBlank()) {
                runCatching { stationDao.updateResolvedStreamUrl(entity.url, stream) }
            }
        }
    }

    companion object {
        const val ACTION_SHOW_WEB_NOTIFICATION = "in.radioindia.smartplayer.ACTION_SHOW_WEB_NOTIFICATION"
        const val ACTION_HIDE_WEB_NOTIFICATION = "in.radioindia.smartplayer.ACTION_HIDE_WEB_NOTIFICATION"
        const val ACTION_WEB_TOGGLE_MUTE = "in.radioindia.smartplayer.ACTION_WEB_TOGGLE_MUTE"
        const val ACTION_WEB_STOP = "in.radioindia.smartplayer.ACTION_WEB_STOP"
        const val EXTRA_WEB_TITLE = "extra_web_title"
        const val EXTRA_WEB_SOURCE = "extra_web_source"
        const val EXTRA_WEB_PLAYING = "extra_web_playing"
        const val EXTRA_WEB_MUTED = "extra_web_muted"
        private const val WEB_NOTIFICATION_CHANNEL_ID = "radioindia_web_playback"
        private const val WEB_NOTIFICATION_ID = 4202
    }

    /** v2.8: pushes the live stream's audio format to the UI readout. */
    private fun publishAudioFormat(player: ExoPlayer) {
        PlaybackStats.update(
            runCatching { player.audioFormat }.getOrNull()
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibraryService.MediaLibrarySession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val session = mediaSession
        val player = session?.player
        val hasExternalController = session?.connectedControllers.orEmpty()
            .any { it.packageName != packageName }
        if (player == null || (!player.playWhenReady && !hasExternalController)) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        browseCallback?.release()
        browseCallback = null
        EqualizerManager.release()
        AudioEffectsManager.release()
        PlaybackStats.clear()
        super.onDestroy()
    }
}
