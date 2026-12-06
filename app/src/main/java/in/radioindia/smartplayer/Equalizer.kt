package `in`.radioindia.smartplayer

import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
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
    var bandCount by mutableIntStateOf(0)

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
                            .coerceIn(range[0].toInt(), range[1].toInt()).toShort()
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
        prefs?.edit { putBoolean("eq_enabled", enabled) }
        runCatching { equalizer?.enabled = enabled }
    }

    /**
     * Applies a device preset and returns the resulting band levels, or an
     * empty list when no equalizer is attached yet.
     */
    fun setPreset(index: Int): List<Int> {
        prefs?.edit { putInt("eq_preset", index) }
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
        prefs?.edit {
            putInt("eq_band_$band", level)
            putInt("eq_preset", -1)
        }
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
 * v2.9 extra sound effects on the same audio session: bass boost, stereo
 * widening (virtualizer) and a loudness boost for quiet streams. Strengths are
 * persisted in SharedPreferences and re-applied whenever the service
 * attaches to a fresh audio session. An effect is only enabled while its
 * strength is above zero, so nothing is silently active at level 0.
 *
 * Each effect is created independently: if the device's audio engine does not
 * support one of them (or the vendor build blocks it), the others keep
 * working and the missing one simply stays inactive.
 */
object AudioEffectsManager {
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null
    private var prefs: SharedPreferences? = null

    /** True once at least one effect is attached to the player session. */
    var attached by mutableStateOf(false)

    /** Bass boost strength 0..1000, persisted as fx_bass. */
    fun setBassStrength(strength: Int) {
        prefs?.edit { putInt("fx_bass", strength) }
        val bounded = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.setStrength(bounded.toShort())
            bassBoost?.enabled = bounded > 0
        }
    }

    /** Stereo widening strength 0..1000, persisted as fx_widen. */
    fun setStereoWidth(strength: Int) {
        prefs?.edit { putInt("fx_widen", strength) }
        val bounded = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.setStrength(bounded.toShort())
            virtualizer?.enabled = bounded > 0
        }
    }

    /**
     * Loudness boost in milli-bels, 0..1000 (0 to +10 dB), persisted as
     * fx_gain_mb. Useful for streams that broadcast at low volume.
     */
    fun setLoudnessBoost(milliBels: Int) {
        prefs?.edit { putInt("fx_gain_mb", milliBels) }
        val bounded = milliBels.coerceIn(0, 1000)
        runCatching {
            loudness?.setTargetGain(bounded)
            loudness?.enabled = bounded > 0
        }
    }

    /**
     * Attaches all three effects to the given audio session. Called from the
     * playback service right after the equalizer attaches; idempotent for as
     * long as the session lives.
     */
    fun attach(audioSessionId: Int, preferences: SharedPreferences) {
        prefs = preferences
        if (attached) return
        bassBoost = try {
            BassBoost(0, audioSessionId)
        } catch (_: Exception) {
            null
        }
        virtualizer = try {
            Virtualizer(0, audioSessionId)
        } catch (_: Exception) {
            null
        }
        loudness = try {
            LoudnessEnhancer(audioSessionId)
        } catch (_: Exception) {
            null
        }
        // Re-apply the stored strengths before anything plays; each setter
        // only enables its effect above zero, so a stored strength of 0
        // keeps the effect off, exactly as the user left it.
        setBassStrength(preferences.getInt("fx_bass", 0))
        setStereoWidth(preferences.getInt("fx_widen", 0))
        setLoudnessBoost(preferences.getInt("fx_gain_mb", 0))
        attached = bassBoost != null || virtualizer != null || loudness != null
    }

    /** Detaches all effects when the playback service is destroyed. */
    fun release() {
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudness?.release() }
        bassBoost = null
        virtualizer = null
        loudness = null
        attached = false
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

    private var lastCodec: String? = null
    private var lastSampleRate: Int = -1
    private var lastBitrate: Int = -1
    private var lastChannelCount: Int = -1

    @OptIn(UnstableApi::class)
    fun update(format: Format?) {
        if (format == null) {
            lastCodec = null
            lastSampleRate = -1
            lastBitrate = -1
            lastChannelCount = -1
            if (streamInfo != null) {
                streamInfo = null
            }
            return
        }
        val codec = format.codecs
        val sampleRate = format.sampleRate
        val bitrate = format.bitrate
        val channelCount = format.channelCount
        if (codec == lastCodec &&
            sampleRate == lastSampleRate &&
            bitrate == lastBitrate &&
            channelCount == lastChannelCount
        ) {
            return
        }
        lastCodec = codec
        lastSampleRate = sampleRate
        lastBitrate = bitrate
        lastChannelCount = channelCount

        val parts = mutableListOf<String>()
        codec?.let { parts += friendlyCodecName(it) }
        if (sampleRate > 0) {
            parts += String.format(Locale.US, "%.1f kHz", sampleRate / 1000f)
        }
        if (bitrate > 0) {
            parts += "${(bitrate + 500) / 1000} kbps"
        }
        when (channelCount) {
            1 -> parts += "mono"
            2 -> parts += "stereo"
        }
        val nextInfo = parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
        if (streamInfo != nextInfo) {
            streamInfo = nextInfo
        }
    }

    fun clear() {
        lastCodec = null
        lastSampleRate = -1
        lastBitrate = -1
        lastChannelCount = -1
        if (streamInfo != null) {
            streamInfo = null
        }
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
