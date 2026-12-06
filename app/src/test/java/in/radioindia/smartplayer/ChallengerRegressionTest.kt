package `in`.radioindia.smartplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class ChallengerRegressionTest {

    private fun encryptStream(plain: String, ivHex: String, timestamp: String): ByteArray {
        val keyBytes = ByteArray(32)
        for (i in 0 until 32) {
            keyBytes[i] = timestamp[i % timestamp.length].code.toByte()
        }
        val cleanHex = if (ivHex.length % 2 != 0) "0$ivHex" else ivHex
        val iv = ByteArray(cleanHex.length / 2) { i ->
            cleanHex.substring(2 * i, 2 * i + 2).toInt(16).toByte()
        }
        val cipher = Cipher.getInstance("AES/CFB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    }

    @Test
    fun decryptStream_handlesUnpaddedWhitespaceOddIvAndShortLongTimestamps() {
        val ivHex = "00112233445566778899aabbccddeeff"
        val url = "https://stream.example.in/radio/mirchi_983.aac?token=abc-123"

        // Short 1-char timestamp and >32-char timestamp
        for (ts in listOf("7", "1733400000", "1234567890123456789012345678901234567890")) {
            val encrypted = encryptStream("  $url \r\n", ivHex, ts)
            val unpaddedStd = Base64.getEncoder().withoutPadding().encodeToString(encrypted)
            val unpaddedUrlSafe = Base64.getUrlEncoder().withoutPadding().encodeToString(encrypted)
            val withWhitespace = unpaddedStd.chunked(12).joinToString("\n ")

            assertEquals(url, WebCatalog.decryptStream(unpaddedStd, ivHex, ts))
            assertEquals(url, WebCatalog.decryptStream(unpaddedUrlSafe, ivHex, ts))
            assertEquals(url, WebCatalog.decryptStream(withWhitespace, ivHex, ts))
        }

        // Odd-length 31-hex-char IV (left-padded with '0')
        val oddIvHex = "112233445566778899aabbccddeeff0"
        val oddEncrypted = encryptStream("http://icecast.example.in:8000/live", oddIvHex, "1733400000")
        val oddB64 = Base64.getEncoder().encodeToString(oddEncrypted)
        assertEquals(
            "http://icecast.example.in:8000/live",
            WebCatalog.decryptStream(oddB64, oddIvHex, "1733400000")
        )
    }

    @Test
    fun decryptStream_rejectsMalformedAndNonHttpInputs() {
        val ivHex = "00112233445566778899aabbccddeeff"
        val ts = "1733400000"

        assertNull(WebCatalog.decryptStream("   ", ivHex, ts))
        assertNull(WebCatalog.decryptStream("====", ivHex, ts))
        assertNull(WebCatalog.decryptStream("YWJj!@#", ivHex, ts))
        assertNull(WebCatalog.decryptStream("SGVsbG8=", "0011", ts)) // wrong IV length
        assertNull(WebCatalog.decryptStream("SGVsbG8=", "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz", ts)) // non-hex IV

        val nonHttp = Base64.getEncoder().encodeToString(encryptStream("rtmp://live.example.com/app", ivHex, ts))
        assertNull(WebCatalog.decryptStream(nonHttp, ivHex, ts))
    }

    @Test
    fun parseListing_handlesPlaceholdersDuplicateMergesAndMalformedArrayEntries() {
        val json = """
            [
              null,
              123,
              "invalid-entry",
              {"t": "Radio Mirchi 98.3 FM", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/load.gif?v=2"},
              {"t": "", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/radio/100/radio-mirchi.webp"},
              {"t": "Vividh Bharati", "u": "https://onlineradiofm.in/stations/vividh-bharati", "i": "https://onlineradiofm.in/assets/image/load.gif#lazy"},
              {"t": "Vividh Bharati Duplicate", "u": "https://onlineradiofm.in/stations/vividh-bharati", "i": "https://onlineradiofm.in/assets/image/radio/100/vividh_bharati.webp"},
              {"t": "Custom Load Icon", "u": "https://onlineradiofm.in/stations/custom", "i": "https://onlineradiofm.in/assets/image/my-load.gif"},
              {"t": "Data URI Art", "u": "https://onlineradiofm.in/stations/data-art", "i": "DATA:IMAGE/PNG;base64,iVBORw0KGgo="},
              {"t": "Placeholder Art", "u": "https://onlineradiofm.in/stations/ph", "i": "https://cdn.example.com/station-PLACEHOLDER.jpg"},
              {"t": "   ", "u": "https://onlineradiofm.in/stations/blank-title", "i": "https://onlineradiofm.in/a.webp"}
            ]
        """.trimIndent()

        val stations = WebCatalog.parseListing(json, "onlineradiofm")
        assertEquals(5, stations.size)

        // First hit had title + load.gif; second had blank title + real art -> merged cleanly
        assertEquals("Radio Mirchi 98.3 FM", stations[0].title)
        assertEquals("https://onlineradiofm.in/assets/image/radio/100/radio-mirchi.webp", stations[0].artworkUrl)
        assertEquals("onlineradiofm", stations[0].sourceId)

        // First non-blank title wins; real artwork from second hit fills empty placeholder
        assertEquals("Vividh Bharati", stations[1].title)
        assertEquals("https://onlineradiofm.in/assets/image/radio/100/vividh_bharati.webp", stations[1].artworkUrl)

        // Non-placeholder filenames containing "load.gif" as substring (my-load.gif) are preserved
        assertEquals("https://onlineradiofm.in/assets/image/my-load.gif", stations[2].artworkUrl)

        // Case-insensitive data:image/ and placeholder filtering
        assertEquals("", stations[3].artworkUrl)
        assertEquals("", stations[4].artworkUrl)

        assertTrue(WebCatalog.parseListing("{}", "radioindia").isEmpty())
    }

    @Test
    fun hasStationMarker_handlesTrailingSlashesQueriesAndMalformedUrls() {
        // Listing pages with trailing slash or query params must stay false
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations?page=2"))
        assertFalse(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala/"))
        assertFalse(WebCatalog.hasStationMarker("https://radiosindia.com/malayalamradio.html"))

        // Station pages with trailing slash, query, or fragment must be true
        assertTrue(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/mirchi/"))
        assertTrue(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/mirchi?play=1#top"))
        assertTrue(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala/club-fm/"))
        assertTrue(WebCatalog.hasStationMarker("https://radiosindia.com/mirchi-98301"))

        // Malformed / empty URLs never throw
        assertFalse(WebCatalog.hasStationMarker(""))
        assertFalse(WebCatalog.hasStationMarker("not a valid uri"))
    }

    @Test
    fun sourceRegistry_regionUrlForAndAddHttpsSourceBoundaries() {
        val onlineRadioFm = SourceRegistry.DEFAULT_SOURCES.first { it.id == "onlineradiofm" }
        assertEquals("https://onlineradiofm.in/stations", SourceRegistry.regionUrlFor(onlineRadioFm, ""))
        assertEquals("https://onlineradiofm.in/stations", SourceRegistry.regionUrlFor(onlineRadioFm, "   "))
        assertEquals("https://onlineradiofm.in/kerala", SourceRegistry.regionUrlFor(onlineRadioFm, "radio/kerala"))
        assertEquals("https://onlineradiofm.in/delhi", SourceRegistry.regionUrlFor(onlineRadioFm, "/radio/delhi"))
        assertEquals("https://onlineradiofm.in/odisha-orissa", SourceRegistry.regionUrlFor(onlineRadioFm, "/radio/odisha"))

        // Uppercase scheme/host and trailing path preservation
        val base = SourceRegistry.DEFAULT_SOURCES
        val upper = SourceRegistry.addHttpsSource(base, "Radio Net", "HTTPS://DIR.EXAMPLE.ORG/stations/")
        assertNotNull(upper)
        assertEquals("https://dir.example.org/stations/", upper!!.last().home)
        assertEquals(listOf("dir.example.org"), upper.last().hosts)

        // Duplicate host checks against all built-in host aliases (case-insensitive)
        assertNull(SourceRegistry.addHttpsSource(base, "Dup 1", "https://RADIOINDIA.IN/"))
        assertNull(SourceRegistry.addHttpsSource(base, "Dup 2", "https://WWW.RADIOSINDIA.COM/"))
        assertNull(SourceRegistry.addHttpsSource(base, "Dup 3", "https://www.onlineradiofm.in/kerala"))

        // Custom source ID collision ("a-b.example.com" vs "a.b.example.com" -> both custom_a_b_example_com)
        val firstCustom = SourceRegistry.addHttpsSource(base, "A-B", "https://a-b.example.com")!!
        assertNull(SourceRegistry.addHttpsSource(firstCustom, "A.B", "https://a.b.example.com"))

        // Rejects empty host and credentials
        assertNull(SourceRegistry.addHttpsSource(base, "No host", "https:///stations"))
        assertNull(SourceRegistry.addHttpsSource(base, "UserInfo", "https://token@example.com/radio"))
    }

    @Test
    fun nowPlayingUiState_coversAllActiveAndTransitionStates() {
        // Buffering native stream before playback starts
        val buffering = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM 94.3",
            isBuffering = true
        )
        assertTrue(buffering.isVisible)
        assertEquals("Club FM 94.3", buffering.displayTitle)

        // Native stream with empty liveTrackTitle remains visible
        val playingNoTrack = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM 94.3",
            liveTrackTitle = "",
            isPlaying = true
        )
        assertTrue(playingNoTrack.isVisible)
        assertEquals("Club FM 94.3", playingNoTrack.displayTitle)

        // Distinct liveTrackTitle does not replace authoritative displayTitle
        val playingWithTrack = playingNoTrack.copy(liveTrackTitle = "Now Song")
        assertTrue(playingWithTrack.isVisible)
        assertEquals("Club FM 94.3", playingWithTrack.displayTitle)

        // Resolving a new station overrides displayTitle while resolvingTitle is non-blank
        val resolvingOverPlaying = playingNoTrack.copy(
            isResolving = true,
            resolvingTitle = "Radio Mango"
        )
        assertTrue(resolvingOverPlaying.isVisible)
        assertEquals("Radio Mango", resolvingOverPlaying.displayTitle)

        // Resolving with blank resolvingTitle falls back to stationTitle
        val resolvingBlank = playingNoTrack.copy(isResolving = true, resolvingTitle = "  ")
        assertTrue(resolvingBlank.isVisible)
        assertEquals("Club FM 94.3", resolvingBlank.displayTitle)

        // OnlineRadioFM playing / muted / failed states remain visible
        val onlineMuted = NowPlayingUiState(
            mode = PlaybackMode.ONLINE_RADIO_FM,
            stationTitle = "Radio Mirchi 98.3 FM",
            isPlaying = true,
            onlineRadioMuted = true
        )
        assertTrue(onlineMuted.isVisible)
        assertEquals("Radio Mirchi 98.3 FM", onlineMuted.displayTitle)
    }

    @Test
    fun isAllowedOnlineRadioNavigation_enforcesStrictHostAllowlist() {
        // Allowed hosts
        assertTrue(isAllowedOnlineRadioNavigation("https://onlineradiofm.in/"))
        assertTrue(isAllowedOnlineRadioNavigation("https://onlineradiofm.in/stations/mirchi"))
        assertTrue(isAllowedOnlineRadioNavigation("https://www.onlineradiofm.in/kerala"))
        assertTrue(isAllowedOnlineRadioNavigation("  HTTPS://WWW.ONLINERADIOFM.IN/stations?p=2  "))
        assertTrue(isAllowedOnlineRadioNavigation("http://onlineradiofm.in/stations"))

        // Blocked external, lookalike, subdomain, and non-HTTP schemes
        assertFalse(isAllowedOnlineRadioNavigation("https://evil.com"))
        assertFalse(isAllowedOnlineRadioNavigation("https://onlineradiofm.in.evil.com/stations"))
        assertFalse(isAllowedOnlineRadioNavigation("https://notonlineradiofm.in/stations"))
        assertFalse(isAllowedOnlineRadioNavigation("https://m.onlineradiofm.in/stations"))
        assertFalse(isAllowedOnlineRadioNavigation("https://user@evil.com#@onlineradiofm.in"))
        assertFalse(isAllowedOnlineRadioNavigation("javascript:alert(1)"))
        assertFalse(isAllowedOnlineRadioNavigation("file:///etc/passwd"))
        assertFalse(isAllowedOnlineRadioNavigation("about:blank"))
        assertFalse(isAllowedOnlineRadioNavigation(""))
        assertFalse(isAllowedOnlineRadioNavigation("   "))
        assertFalse(isAllowedOnlineRadioNavigation(null))
        assertFalse(isAllowedOnlineRadioNavigation("https://[invalid-host]/stations"))
    }
}
