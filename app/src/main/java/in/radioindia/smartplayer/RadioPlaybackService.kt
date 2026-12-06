package `in`.radioindia.smartplayer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import `in`.radioindia.smartplayer.data.StationDatabase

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
 *   and nothing is playing, instead of leaving an idle session around.
 *
 * v2.8:
 * - The player is built around a pre-generated audio session id so audio
 *   effects can attach before playback starts; the equalizer hangs off it.
 * - The player's current audio Format is published to PlaybackStats so the
 *   mini-player can show the live stream's codec, sample rate and bitrate.
 *
 * v2.9:
 * - Bass boost, stereo widening and the loudness boost attach to the same
 *   audio session right behind the equalizer, and re-apply their stored
 *   strengths before playback so the sound matches what the user configured.
 */
@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaLibraryService() {
    private var mediaSession: MediaLibraryService.MediaLibrarySession? = null
    private var browseCallback: AutoBrowseCallback? = null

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
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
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
        val prefs = getSharedPreferences("radioindia_player", MODE_PRIVATE)
        if (effectiveSessionId > 0) {
            EqualizerManager.attach(effectiveSessionId, prefs)
            // v2.9: bass boost / stereo widening / loudness on the same session.
            AudioEffectsManager.attach(effectiveSessionId, prefs)
        }
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    PlaybackStats.clear()
                } else {
                    publishAudioFormat(player)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    PlaybackStats.clear()
                } else {
                    publishAudioFormat(player)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                publishAudioFormat(player)
            }
        })
        // v3.0: a library session so Android Auto can browse the local catalogue and
        // start a station without the phone UI; tapping the car's now-playing row opens
        // the app on its normal screen.
        val stationDao = StationDatabase.get(this).stationDao()
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val callback = AutoBrowseCallback(stationDao)
        browseCallback = callback
        mediaSession = MediaLibraryService.MediaLibrarySession.Builder(this, player, callback)
            .setSessionActivity(openApp)
            .build()
    }

    /** v2.8: pushes the live stream's audio format to the UI readout. */
    private fun publishAudioFormat(player: ExoPlayer) {
        PlaybackStats.update(
            runCatching { player.audioFormat }.getOrNull()
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibraryService.MediaLibrarySession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady) {
            stopSelf()
        }
    }

    override fun onDestroy() {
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
