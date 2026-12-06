package `in`.radioindia.smartplayer

import androidx.media3.common.Format
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingStateTest {

    @Test
    fun nowPlayingUiState_coversPlayingPausedBufferingResolvingErrorStoppedAndOnlineRadio() {
        val stopped = NowPlayingUiState()
        assertFalse(stopped.isVisible)
        assertEquals("", stopped.displayTitle)
        assertFalse(stopped.canSkipFavorites)

        val resolving = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            isResolving = true,
            resolvingTitle = "Radio Mango"
        )
        assertTrue(resolving.isVisible)
        assertEquals("Radio Mango", resolving.displayTitle)

        val buffering = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM 94.3",
            stationUrl = "https://stream.example.in/club.aac",
            isBuffering = true,
            canSkipFavorites = true
        )
        assertTrue(buffering.isVisible)
        assertEquals("Club FM 94.3", buffering.displayTitle)
        assertTrue(buffering.canSkipFavorites)

        val playingWithIcy = buffering.copy(
            isBuffering = false,
            isPlaying = true,
            liveTrackTitle = "Current Song - Artist",
            streamInfo = "AAC • 44.1 kHz • 128 kbps • stereo"
        )
        assertTrue(playingWithIcy.isVisible)
        assertEquals("Club FM 94.3", playingWithIcy.displayTitle)
        assertEquals("Current Song - Artist", playingWithIcy.liveTrackTitle)

        val paused = playingWithIcy.copy(
            isPlaying = false,
            playbackMessage = "Paused"
        )
        assertTrue(paused.isVisible)
        assertEquals("Club FM 94.3", paused.displayTitle)
        assertEquals("Paused", paused.playbackMessage)

        val error = paused.copy(
            streamFailed = true,
            errorDetail = "Response code: 404"
        )
        assertTrue(error.isVisible)
        assertTrue(error.streamFailed)
        assertEquals("Response code: 404", error.errorDetail)

        val onlineActive = NowPlayingUiState(
            mode = PlaybackMode.ONLINE_RADIO_FM,
            stationTitle = "Radio Mirchi 98.3",
            isPlaying = true,
            onlineRadioMuted = false
        )
        assertTrue(onlineActive.isVisible)
        assertEquals("Radio Mirchi 98.3", onlineActive.displayTitle)

        val onlineMuted = onlineActive.copy(onlineRadioMuted = true)
        assertTrue(onlineMuted.isVisible)
        assertTrue(onlineMuted.onlineRadioMuted)

        val onlinePendingTitle = NowPlayingUiState(
            mode = PlaybackMode.ONLINE_RADIO_FM,
            stationTitle = ""
        )
        assertTrue(onlinePendingTitle.isVisible)
    }

    @Test
    fun playbackStats_formatsCodecsAndDeduplicatesRepeatedUpdates() {
        PlaybackStats.clear()
        assertNull(PlaybackStats.streamInfo)

        val aacFormat = Format.Builder()
            .setCodecs("mp4a.40.2")
            .setSampleRate(44100)
            .setAverageBitrate(128_000)
            .setChannelCount(2)
            .build()
        PlaybackStats.update(aacFormat)
        assertEquals("AAC • 44.1 kHz • 128 kbps • stereo", PlaybackStats.streamInfo)

        val mp3Format = Format.Builder()
            .setCodecs("mp3")
            .setSampleRate(48000)
            .setAverageBitrate(64_000)
            .setChannelCount(1)
            .build()
        PlaybackStats.update(mp3Format)
        assertEquals("MP3 • 48.0 kHz • 64 kbps • mono", PlaybackStats.streamInfo)

        // Benchmark deduplicated updates for identical Format objects.
        val startNs = System.nanoTime()
        repeat(10_000) {
            PlaybackStats.update(mp3Format)
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        assertEquals("MP3 • 48.0 kHz • 64 kbps • mono", PlaybackStats.streamInfo)
        assertTrue("Expected 10,000 deduplicated PlaybackStats updates < 200ms, took ${elapsedMs}ms", elapsedMs < 200.0)

        PlaybackStats.update(null)
        assertNull(PlaybackStats.streamInfo)
    }
}
