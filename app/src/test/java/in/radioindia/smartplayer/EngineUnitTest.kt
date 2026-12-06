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

class EngineUnitTest {

    private val allRegionPaths = listOf(
        "/",
        "/radio/kerala",
        "/radio/tamil-nadu",
        "/radio/karnataka",
        "/radio/andhra-pradesh",
        "/radio/telangana",
        "/radio/maharashtra",
        "/radio/goa",
        "/radio/gujarat",
        "/radio/punjab",
        "/radio/national-capital-territory-of-delhi",
        "/radio/rajasthan",
        "/radio/uttar-pradesh",
        "/radio/west-bengal",
        "/radio/assam",
        "/radio/odisha",
        "/radio/bihar",
        "/radio/haryana",
        "/radio/himachal-pradesh",
        "/radio/jharkhand",
        "/radio/madhya-pradesh",
        "/radio/uttarakhand"
    )

    @Test
    fun regionUrlFor_onlineRadioFm_all22Regions() {
        assertEquals(22, allRegionPaths.size)
        val source = SourceRegistry.DEFAULT_SOURCES.first { it.id == "onlineradiofm" }

        val expected = mapOf(
            "/" to "https://onlineradiofm.in/stations",
            "/radio/kerala" to "https://onlineradiofm.in/kerala",
            "/radio/tamil-nadu" to "https://onlineradiofm.in/tamil-nadu",
            "/radio/karnataka" to "https://onlineradiofm.in/karnataka",
            "/radio/andhra-pradesh" to "https://onlineradiofm.in/andhra-pradesh",
            "/radio/telangana" to "https://onlineradiofm.in/telangana",
            "/radio/maharashtra" to "https://onlineradiofm.in/maharashtra",
            "/radio/goa" to "https://onlineradiofm.in/goa",
            "/radio/gujarat" to "https://onlineradiofm.in/gujarat",
            "/radio/punjab" to "https://onlineradiofm.in/punjab",
            "/radio/national-capital-territory-of-delhi" to "https://onlineradiofm.in/delhi",
            "/radio/rajasthan" to "https://onlineradiofm.in/rajasthan",
            "/radio/uttar-pradesh" to "https://onlineradiofm.in/uttar-pradesh",
            "/radio/west-bengal" to "https://onlineradiofm.in/west-bengal",
            "/radio/assam" to "https://onlineradiofm.in/assam",
            "/radio/odisha" to "https://onlineradiofm.in/odisha-orissa",
            "/radio/bihar" to "https://onlineradiofm.in/bihar",
            "/radio/haryana" to "https://onlineradiofm.in/haryana",
            "/radio/himachal-pradesh" to "https://onlineradiofm.in/himachal-pradesh",
            "/radio/jharkhand" to "https://onlineradiofm.in/jharkhand",
            "/radio/madhya-pradesh" to "https://onlineradiofm.in/madhya-pradesh",
            "/radio/uttarakhand" to "https://onlineradiofm.in/uttarakhand"
        )

        allRegionPaths.forEach { path ->
            assertEquals("Mismatch for $path", expected[path], SourceRegistry.regionUrlFor(source, path))
        }
    }

    @Test
    fun regionUrlFor_radiosIndia_and_radioIndia_all22Regions() {
        val radioIndia = SourceRegistry.DEFAULT_SOURCES.first { it.id == "radioindia" }
        val radiosIndia = SourceRegistry.DEFAULT_SOURCES.first { it.id == "radiosindia" }

        allRegionPaths.forEach { path ->
            assertEquals("https://www.radioindia.in$path", SourceRegistry.regionUrlFor(radioIndia, path))
            val resolvedRadiosIndia = SourceRegistry.regionUrlFor(radiosIndia, path)
            assertTrue("Expected https URL for $path, got $resolvedRadiosIndia", resolvedRadiosIndia.startsWith("https://radiosindia.com"))
        }

        assertEquals("https://radiosindia.com/", SourceRegistry.regionUrlFor(radiosIndia, "/"))
        assertEquals("https://radiosindia.com/malayalamradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/kerala"))
        assertEquals("https://radiosindia.com/tamilradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/tamil-nadu"))
        assertEquals("https://radiosindia.com/kannadaradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/karnataka"))
        assertEquals("https://radiosindia.com/teluguradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/andhra-pradesh"))
        assertEquals("https://radiosindia.com/teluguradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/telangana"))
        assertEquals("https://radiosindia.com/punjabiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/punjab"))
        assertEquals("https://radiosindia.com/gujaratiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/gujarat"))
        assertEquals("https://radiosindia.com/marathiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/maharashtra"))
        assertEquals("https://radiosindia.com/banglaradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/west-bengal"))
        assertEquals("https://radiosindia.com/hindiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/national-capital-territory-of-delhi"))
        assertEquals("https://radiosindia.com/hindiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/rajasthan"))
        assertEquals("https://radiosindia.com/hindiradio.html", SourceRegistry.regionUrlFor(radiosIndia, "/radio/uttar-pradesh"))
        assertEquals("https://radiosindia.com", SourceRegistry.regionUrlFor(radiosIndia, "/radio/odisha"))
    }

    @Test
    fun regionUrlFor_customSource_and_displayLabel() {
        val custom = WebSource("custom_example_org", "Example Radio", "https://example.org/dir", listOf("example.org"), custom = true)
        assertEquals("https://example.org/dir", SourceRegistry.regionUrlFor(custom, "/radio/kerala"))
        assertEquals("OnlineRadioFM.in", SourceRegistry.displayLabel("onlineradiofm"))
        assertEquals("RadioIndia.in", SourceRegistry.displayLabel("radioindia"))
        assertEquals("RadiosIndia.com", SourceRegistry.displayLabel("radiosindia"))
        assertEquals("Example Radio", SourceRegistry.displayLabel("custom_example_org", listOf(custom)))
    }

    @Test
    fun addHttpsSource_validatesAndNormalizes() {
        val base = SourceRegistry.DEFAULT_SOURCES
        val added = SourceRegistry.addHttpsSource(base, "  My Directory ", "  https://StreamDir.Example.com/radio/  ")
        assertNotNull(added)
        val created = added!!.last()
        assertEquals("custom_streamdir_example_com", created.id)
        assertEquals("My Directory", created.label)
        assertEquals("https://streamdir.example.com/radio/", created.home)
        assertEquals(listOf("streamdir.example.com"), created.hosts)
        assertTrue(created.custom)

        val blankLabel = SourceRegistry.addHttpsSource(base, "   ", "https://stations.example.net/")
        assertNotNull(blankLabel)
        assertEquals("stations.example.net", blankLabel!!.last().label)
        assertEquals("https://stations.example.net", blankLabel.last().home)

        // Rejects http, duplicates, credentials, invalid syntax
        assertNull(SourceRegistry.addHttpsSource(base, "Insecure", "http://example.com"))
        assertNull(SourceRegistry.addHttpsSource(base, "Dup", "https://ONLINERADIOFM.IN/stations"))
        assertNull(SourceRegistry.addHttpsSource(base, "Auth", "https://user:pass@example.com"))
        assertNull(SourceRegistry.addHttpsSource(base, "Bad", "not a url"))
        assertNull(SourceRegistry.addHttpsSource(base, "Empty", "   "))
    }

    @Test
    fun hasStationMarker_distinguishesListingsFromStations() {
        // Listing URLs
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/kerala"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/delhi"))
        assertFalse(WebCatalog.hasStationMarker("https://onlineradiofm.in/odisha-orissa"))
        assertFalse(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala"))
        assertFalse(WebCatalog.hasStationMarker("https://radiosindia.com/malayalamradio.html"))

        // Station URLs
        assertTrue(WebCatalog.hasStationMarker("https://onlineradiofm.in/stations/mirchi"))
        assertTrue(WebCatalog.hasStationMarker("https://www.radioindia.in/radio/kerala/club-fm"))
        assertTrue(WebCatalog.hasStationMarker("https://radiosindia.com/mirchi-12345"))
    }

    @Test
    fun decryptStream_decryptsAes256CfbWithCyclicalTimestampKey() {
        val timestamp = "1733400000"
        val streamUrl = "https://stream.radioindia.example/live-aac-128.mp3"
        val ivHex = "00112233445566778899aabbccddeeff"

        val keyBytes = ByteArray(32)
        for (i in 0 until 32) {
            keyBytes[i] = timestamp[i % timestamp.length].code.toByte()
        }
        val iv = ByteArray(16) { i -> ivHex.substring(2 * i, 2 * i + 2).toInt(16).toByte() }
        val cipher = Cipher.getInstance("AES/CFB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
        val encrypted = cipher.doFinal(streamUrl.toByteArray(Charsets.UTF_8))

        val standardB64 = Base64.getEncoder().encodeToString(encrypted)
        assertEquals(streamUrl, WebCatalog.decryptStream(standardB64, ivHex, timestamp))

        val urlSafeB64 = standardB64.replace("+", "-").replace("/", "_")
        assertEquals(streamUrl, WebCatalog.decryptStream(urlSafeB64, ivHex, timestamp))

        // Non-http plaintext must return null
        val nonHttpEncrypted = cipher.doFinal("ftp://not-http.example/stream".toByteArray(Charsets.UTF_8))
        assertNull(WebCatalog.decryptStream(Base64.getEncoder().encodeToString(nonHttpEncrypted), ivHex, timestamp))

        // Blank or invalid inputs return null
        assertNull(WebCatalog.decryptStream("", ivHex, timestamp))
        assertNull(WebCatalog.decryptStream(standardB64, "", timestamp))
        assertNull(WebCatalog.decryptStream(standardB64, ivHex, ""))
        assertNull(WebCatalog.decryptStream("!!!not-base64!!!", ivHex, timestamp))
    }

    @Test
    fun parseListing_mergesSiblingHitsAndFiltersPlaceholders() {
        val json = """
            [
              {"t": "", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/radio/100/mirchi.webp"},
              {"t": "Radio Mirchi 98.3 FM", "u": "https://onlineradiofm.in/stations/mirchi", "i": "https://onlineradiofm.in/assets/image/load.gif"},
              {"t": "Club FM 94.3", "u": "https://onlineradiofm.in/stations/club-fm", "i": "data:image/gif;base64,R0lGODlhAQAB"},
              {"t": "Big FM", "u": "https://onlineradiofm.in/stations/big-fm", "i": "https://onlineradiofm.in/assets/placeholder.png"},
              {"t": "", "u": "https://onlineradiofm.in/stations/empty-title", "i": ""},
              {"t": "Missing URL", "u": "", "i": ""}
            ]
        """.trimIndent()

        val stations = WebCatalog.parseListing(json, "onlineradiofm")
        assertEquals(3, stations.size)

        val mirchi = stations[0]
        assertEquals("Radio Mirchi 98.3 FM", mirchi.title)
        assertEquals("https://onlineradiofm.in/stations/mirchi", mirchi.pageUrl)
        assertEquals("https://onlineradiofm.in/assets/image/radio/100/mirchi.webp", mirchi.artworkUrl)
        assertEquals("onlineradiofm", mirchi.sourceId)

        val clubFm = stations[1]
        assertEquals("Club FM 94.3", clubFm.title)
        assertEquals("", clubFm.artworkUrl)

        val bigFm = stations[2]
        assertEquals("Big FM", bigFm.title)
        assertEquals("", bigFm.artworkUrl)

        assertTrue(WebCatalog.parseListing("", "onlineradiofm").isEmpty())
        assertTrue(WebCatalog.parseListing("not-json", "onlineradiofm").isEmpty())
    }

    @Test
    fun nowPlayingUiState_visibilityAndDisplayTitle() {
        val idle = NowPlayingUiState()
        assertFalse(idle.isVisible)
        assertEquals("", idle.displayTitle)

        val resolving = NowPlayingUiState(
            isResolving = true,
            resolvingTitle = "Radio Mango"
        )
        assertTrue(resolving.isVisible)
        assertEquals("Radio Mango", resolving.displayTitle)

        val paused = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM",
            isPlaying = false,
            isBuffering = false
        )
        assertTrue(paused.isVisible)
        assertEquals("Club FM", paused.displayTitle)

        val failed = NowPlayingUiState(
            mode = PlaybackMode.NATIVE_MEDIA3,
            stationTitle = "Club FM",
            streamFailed = true
        )
        assertTrue(failed.isVisible)
        assertEquals("Club FM", failed.displayTitle)

        val onlineRadioPendingTitle = NowPlayingUiState(
            mode = PlaybackMode.ONLINE_RADIO_FM,
            stationTitle = ""
        )
        assertTrue(onlineRadioPendingTitle.isVisible)
        assertEquals("", onlineRadioPendingTitle.displayTitle)

        val strayTrackWithoutStation = NowPlayingUiState(
            mode = PlaybackMode.NONE,
            stationTitle = "",
            liveTrackTitle = "Song A"
        )
        assertFalse(strayTrackWithoutStation.isVisible)
    }
}
