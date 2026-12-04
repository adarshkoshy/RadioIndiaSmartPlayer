package in.radioindia.smartplayer

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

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
 */
class RadioPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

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
        super.onDestroy()
    }
}
