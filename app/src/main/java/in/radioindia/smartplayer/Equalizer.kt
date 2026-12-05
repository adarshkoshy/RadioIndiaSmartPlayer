package in.radioindia.smartplayer

import android.content.SharedPreferences
import android.media.audiofx.Equalizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.Format
import java.util.Locale

/**
 * v2.8 audio-effect state shared by the Compose UI and the playback service.
 * The Activity and RadioPlaybackService run in the same process, so this
 * singleton is the bridge between them.
 *
 * The equalizer settings (enabled flag, per-band levels and the selected
 * preset) are persisted in SharedPreferences, so whatever the user configures
 * survives service restarts and app restarts; whenever the service attaches a
 * fresh Equalizer instance to a new audio session it re-applies the stored
 * configuration before the effect is enabled.
 */
object EqualizerManager {
    private var equalizer: Equalizer? = null
    private var prefs: SharedPreferences? = null

    /** True once an Equalizer instance is attached to the player session. */
    var attached by mutableStateOf(false)

    /** Number of equalizer bands exposed by the device (commonly 5). */
    var bandCount by mutableStateOf(0)

    /** Adjustable band level range in milli-bels (commonly -1500..1500). */
    var levelRange by mutableStateOf(0..0)

    /** Center frequency of each band in milli-hertz. */
    var bandFrequencies by mutableStateOf<List<Int>>(emptyList())

    /** Device preset names (Normal, Classical, ...). */
    var presetNames by mutableStateOf<List<String>>(emptyList())

    /**
     * Attaches the equalizer to the given audio session. Called from the
     * playback service as soon as the player owns its session id; idempotent
     * for as long as the session lives.
     */
    fun attach(audioSessionId: Int, preferences: SharedPreferences) {
        prefs = preferences
        if (equalizer != null) return
        try {
            val eq = Equalizer(0, audioSessionId)
            val range = eq.bandLevelRange
            val frequencies = (0 until eq.numberOfBands)
                .map { eq.getCenterFreq(it.toShort()) }
            val presets = (0 until eq.numberOfPresets)
                .map { eq.getPresetName(it.toShort()) }
            val storedPreset = preferences.getInt("eq_preset", -1)
            val storedEnabled = preferences.getBoolean("eq_enabled", false)
            // Configure before enabling so playback never passes through an
            // unshaped curve while the stored state says "enabled".
            if (storedPreset in presets.indices) {
                eq.usePreset(storedPreset.toShort())
            } else {
                frequencies.indices.forEach { band ->
                    eq.setBandLevel(
                        band.toShort(),
                        preferences.getInt("eq_band_$band", 0)
                            .coerceIn(range[0], range[1]).toShort()
                    )
                }
            }
            eq.enabled = storedEnabled
            equalizer = eq
            levelRange = range[0]..range[1]
            bandCount = frequencies.size
            bandFrequencies = frequencies
            presetNames = presets
            attached = true
        } catch (_: Exception) {
            // Unsupported session or a device without an equalizer: settings
            // are still persisted and simply stay inactive.
            runCatching { equalizer?.release() }
            equalizer = null
            attached = false
        }
    }

    /** Detaches when the playback service is destroyed. */
    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attached = false
        bandCount = 0
        levelRange = 0..0
        bandFrequencies = emptyList()
        presetNames = emptyList()
    }

    /** Toggles the effect; the choice is remembered for the next session. */
    fun setEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean("eq_enabled", enabled)?.apply()
        runCatching { equalizer?.enabled = enabled }
    }

    /**
     * Applies a device preset and returns the resulting band levels, or an
     * empty list when no equalizer is attached yet.
     */
    fun setPreset(index: Int): List<Int> {
        prefs?.edit()?.putInt("eq_preset", index)?.apply()
        val eq = equalizer ?: return emptyList()
        return try {
            eq.usePreset(index.toShort())
            currentLevels()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Sets one band to a custom level (and leaves preset mode). */
    fun setBandLevel(band: Int, level: Int) {
        prefs?.edit()
            ?.putInt("eq_band_$band", level)
            ?.putInt("eq_preset", -1)
            ?.apply()
        val eq = equalizer ?: return
        runCatching {
            eq.setBandLevel(band.toShort(), level.coerceIn(levelRange).toShort())
        }
    }

    /** Current band levels straight from the effect, for preset previews. */
    fun currentLevels(): List<Int> {
        val eq = equalizer ?: return emptyList()
        return runCatching {
            (0 until bandCount).map { eq.getBandLevel(it.toShort()).toInt() }
        }.getOrDefault(emptyList())
    }
}

/**
 * v2.8 live stream quality readout. The service pushes the player's current
 * audio Format here; the mini-player reads it to display codec, sample rate,
 * bitrate and channel layout alongside the playback health label.
 */
object PlaybackStats {
    /** e.g. "AAC • 44.1 kHz • 128 kbps • stereo", or null while unknown. */
    var streamInfo by mutableStateOf<String?>(null)

    fun update(format: Format?) {
        if (format == null) {
            streamInfo = null
            return
        }
        val parts = mutableListOf<String>()
        format.codecs?.let { parts += friendlyCodecName(it) }
        if (format.sampleRate > 0) {
            parts += String.format(Locale.US, "%.1f kHz", format.sampleRate / 1000f)
        }
        if (format.bitrate > 0) {
            parts += "${(format.bitrate + 500) / 1000} kbps"
        }
        when (format.channelCount) {
            1 -> parts += "mono"
            2 -> parts += "stereo"
        }
        streamInfo = parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
    }

    fun clear() {
        streamInfo = null
    }

    /** Maps container codec identifiers onto friendly names. */
    private fun friendlyCodecName(codecs: String): String {
        val lower = codecs.lowercase(Locale.US)
        return when {
            lower.startsWith("mp4a") -> "AAC"
            lower.startsWith("mpeg") || lower.startsWith("mp3") -> "MP3"
            lower.startsWith("opus") -> "Opus"
            lower.startsWith("vorbis") || lower.startsWith("ogg") -> "Vorbis"
            lower.startsWith("flac") -> "FLAC"
            lower.startsWith("ac-3") || lower.startsWith("ec-3") -> "Dolby Digital"
            else -> codecs.take(8).uppercase(Locale.US)
        }
    }
}
