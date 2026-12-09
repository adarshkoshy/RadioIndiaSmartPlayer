package `in`.radioindia.smartplayer

import `in`.radioindia.smartplayer.data.StationEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLibraryTest {

    @Test
    fun isDirectoryRow_flagsOnlyPageRows() {
        val page = StationEntity(url = "https://www.radioindia.in/radio/kerala/club-fm", title = "Club FM")
        assertTrue(AutoLibrary.isDirectoryRow(page.copy(genre = "directory-page:radioindia")))
        assertTrue(AutoLibrary.isDirectoryRow(page.copy(genre = "directory:radiosindia")))
        assertFalse(AutoLibrary.isDirectoryRow(page.copy(genre = "directory-stream:radioindia")))
        assertFalse(AutoLibrary.isDirectoryRow(page.copy(genre = "Music")))
        assertFalse(AutoLibrary.isDirectoryRow(page))
    }

    @Test
    fun constants_preserveAutoBrowseContract() {
        assertEquals("auto_root", AutoLibrary.ROOT_ID)
        assertEquals("auto_recent_root", AutoLibrary.RECENT_ROOT_ID)
        assertEquals("auto_favorites", AutoLibrary.FAVORITES_ID)
        assertEquals("auto_recent", AutoLibrary.RECENT_ID)
        assertEquals("auto_all", AutoLibrary.ALL_ID)
        assertEquals(50, AutoLibrary.MAX_AUTO_QUEUE_SIZE)
        assertEquals(5, AutoLibrary.RECENT_ROOT_LIMIT)
        assertTrue(AutoLibrary.FALLBACK_ARTWORK_URI.startsWith("android.resource://in.radioindia.smartplayer/"))
    }

    @Test
    fun artistFor_formatsMetadataAndFiltersInternalDirectoryGenres() {
        val full = StationEntity(
            url = "https://stream.example.com/club.aac",
            title = "Club FM",
            region = "Kerala",
            language = "Malayalam",
            genre = "Music"
        )
        assertEquals("Kerala • Malayalam • Music", AutoLibrary.artistFor(full))

        val directoryPage = full.copy(genre = "directory-page:radioindia")
        assertEquals("Kerala • Malayalam", AutoLibrary.artistFor(directoryPage))

        val directoryStream = full.copy(genre = "directory-stream:radiosindia")
        assertEquals("Kerala • Malayalam", AutoLibrary.artistFor(directoryStream))

        val directoryLegacy = full.copy(genre = "directory:radioindia")
        assertEquals("Kerala • Malayalam", AutoLibrary.artistFor(directoryLegacy))

        val minimal = StationEntity(url = "https://stream.example.com/live.mp3", title = "Live")
        assertEquals("Radio India • Live radio", AutoLibrary.artistFor(minimal))
    }

    @Test
    fun isPlayableHttpUrl_and_effectiveArtworkUri_validateSchemesAndHosts() {
        assertTrue(AutoLibrary.isPlayableHttpUrl("https://stream.example.com/live.aac"))
        assertTrue(AutoLibrary.isPlayableHttpUrl("  HTTP://icecast.example.in:8000/radio  "))
        assertFalse(AutoLibrary.isPlayableHttpUrl(""))
        assertFalse(AutoLibrary.isPlayableHttpUrl(null))
        assertFalse(AutoLibrary.isPlayableHttpUrl("ftp://stream.example.com/live.mp3"))
        assertFalse(AutoLibrary.isPlayableHttpUrl("javascript:alert(1)"))
        assertFalse(AutoLibrary.isPlayableHttpUrl("https:///missing-host"))
        assertFalse(AutoLibrary.isPlayableHttpUrl("not a url"))

        assertEquals(
            "https://cdn.example.com/art.png",
            AutoLibrary.effectiveArtworkUri("  https://cdn.example.com/art.png  ")
        )
        assertEquals(AutoLibrary.FALLBACK_ARTWORK_URI, AutoLibrary.effectiveArtworkUri(""))
        assertEquals(AutoLibrary.FALLBACK_ARTWORK_URI, AutoLibrary.effectiveArtworkUri("data:image/png;base64,AAA"))
        assertEquals(AutoLibrary.FALLBACK_ARTWORK_URI, AutoLibrary.effectiveArtworkUri("file:///sdcard/logo.png"))
    }

    @Test
    fun isOnlineRadioFmUrl_blocksAllOnlineRadioFmSubdomains() {
        assertTrue(AutoLibrary.isOnlineRadioFmUrl("https://onlineradiofm.in/stations/mirchi"))
        assertTrue(AutoLibrary.isOnlineRadioFmUrl("https://www.onlineradiofm.in/kerala"))
        assertTrue(AutoLibrary.isOnlineRadioFmUrl("HTTPS://SUB.ONLINERADIOFM.IN/live"))
        assertFalse(AutoLibrary.isOnlineRadioFmUrl("https://www.radioindia.in/radio/kerala/club-fm"))
        assertFalse(AutoLibrary.isOnlineRadioFmUrl("https://radiosindia.com/malayalamradio.html"))
        assertFalse(AutoLibrary.isOnlineRadioFmUrl("https://notonlineradiofm.in/stream"))
        assertFalse(AutoLibrary.isOnlineRadioFmUrl(""))
    }

    @Test
    fun extractOnlineRadioFmStream_readsPublishedFileVariable() {
        val page = """<script>var FILE = "https://stream.zeno.fm/wgaznsmt92quv";</script>"""
        assertEquals(
            "https://stream.zeno.fm/wgaznsmt92quv",
            AutoLibrary.extractOnlineRadioFmStream(page)
        )
        assertEquals(
            "https://stream.zeno.fm/abc",
            AutoLibrary.extractOnlineRadioFmStream("var file='https://stream.zeno.fm/abc';")
        )
        assertEquals(null, AutoLibrary.extractOnlineRadioFmStream("var FILE = \"\";"))
        assertEquals(null, AutoLibrary.extractOnlineRadioFmStream("var FILE = \"not-a-url\";"))
        assertEquals(null, AutoLibrary.extractOnlineRadioFmStream("<html><body>No player</body></html>"))
        assertEquals(null, AutoLibrary.extractOnlineRadioFmStream(""))
    }

    @Test
    fun hostLabel_extractsHostOrDefaultsToLiveRadio() {
        assertEquals("stream.example.in", AutoLibrary.hostLabel("https://stream.example.in:8443/live"))
        assertEquals("Live Radio", AutoLibrary.hostLabel("invalid uri"))
        assertEquals("Live Radio", AutoLibrary.hostLabel(""))
    }

    @Test
    fun window_and_isEmptyUnboundedPage_enforcePaginationContracts() {
        assertEquals(-1 to 0, AutoLibrary.window(0, Int.MAX_VALUE))
        assertEquals(-1 to 0, AutoLibrary.window(0, 0))
        assertEquals(-1 to 0, AutoLibrary.window(2, -5))

        assertEquals(20 to 0, AutoLibrary.window(-1, 20))
        assertEquals(20 to 40, AutoLibrary.window(2, 20))
        assertEquals(10 to Int.MAX_VALUE, AutoLibrary.window(Int.MAX_VALUE, 10))

        assertFalse(AutoLibrary.isEmptyUnboundedPage(0, Int.MAX_VALUE))
        assertTrue(AutoLibrary.isEmptyUnboundedPage(1, Int.MAX_VALUE))
        assertFalse(AutoLibrary.isEmptyUnboundedPage(0, 0))
        assertTrue(AutoLibrary.isEmptyUnboundedPage(1, -1))
        assertFalse(AutoLibrary.isEmptyUnboundedPage(1, 25))
    }

    @Test
    fun buildExpandedQueueKeys_deduplicatesAndCapsQueue() {
        val selectedUrl = "https://stream.example.com/1.aac"
        val candidates = listOf(
            StationEntity(url = selectedUrl, title = "Selected"),
            StationEntity(
                url = "https://www.radioindia.in/radio/kerala/club-fm",
                title = "Club FM",
                resolvedStreamUrl = "https://stream.example.com/2.aac"
            ),
            StationEntity(
                url = "https://stream.example.com/2.aac",
                title = "Club FM Direct Duplicate"
            ),
            StationEntity(url = "https://stream.example.com/3.aac", title = "Radio Mango"),
            StationEntity(url = "https://stream.example.com/4.aac", title = "AIR Kochi")
        )

        val expanded = AutoLibrary.buildExpandedQueueKeys(
            selectedUrl = selectedUrl,
            candidates = candidates,
            maxSize = 3
        )
        assertEquals(2, expanded.size)
        assertEquals("Club FM", expanded[0].title)
        assertEquals("Radio Mango", expanded[1].title)
    }

    @Test
    fun pureAutoHelpers_scaleAcrossLargeCatalogueWithinBudget() {
        val stations = (1..2000).map { idx ->
            StationEntity(
                url = "https://stream.example.in/$idx.aac",
                title = "Station $idx",
                region = "Kerala",
                language = "Malayalam",
                genre = if (idx % 2 == 0) "Music" else "directory-stream:radioindia"
            )
        }
        val startNs = System.nanoTime()
        val queue = AutoLibrary.buildExpandedQueueKeys(stations.first().url, stations, maxSize = 50)
        val artists = stations.map { AutoLibrary.artistFor(it) }
        val playableFlags = stations.count { AutoLibrary.isPlayableHttpUrl(it.url) && !AutoLibrary.isOnlineRadioFmUrl(it.url) }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0

        assertEquals(49, queue.size)
        assertEquals(2000, artists.size)
        assertEquals(2000, playableFlags)
        assertTrue("Expected pure Auto helpers over 2,000 rows < 500ms, took ${elapsedMs}ms", elapsedMs < 500.0)
    }
}
