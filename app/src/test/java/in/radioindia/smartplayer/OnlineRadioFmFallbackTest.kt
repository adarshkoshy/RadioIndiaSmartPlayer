package `in`.radioindia.smartplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnlineRadioFmFallbackTest {

    @Test
    fun normalizePageUrl_ignoresCaseQueryAndTrailingSlash() {
        assertEquals(
            "https://onlineradiofm.in/stations/mirchi",
            OnlineRadioFmFallback.normalizePageUrl("https://www.OnlineRadioFM.in/stations/mirchi/?utm=1#top")
        )
        assertEquals(
            "https://onlineradiofm.in",
            OnlineRadioFmFallback.normalizePageUrl("https://onlineradiofm.in/")
        )
        assertNull(OnlineRadioFmFallback.normalizePageUrl(""))
        assertNull(OnlineRadioFmFallback.normalizePageUrl("ftp://onlineradiofm.in/x"))
    }

    @Test
    fun parseFallback_keepsOnlyPlayableStreams() {
        val json = """
            {"pages":{
              "https://onlineradiofm.in/stations/mirchi":"https://stream.zeno.fm/wgaznsmt92quv",
              "https://onlineradiofm.in/stations/broken":"",
              "https://onlineradiofm.in/stations/odd":"not-a-url"
            }}
        """.trimIndent()
        val pages = OnlineRadioFmFallback.parseFallback(json)
        assertEquals(1, pages.size)
        assertEquals(
            "https://stream.zeno.fm/wgaznsmt92quv",
            pages["https://onlineradiofm.in/stations/mirchi"]
        )
    }

    @Test
    fun lookup_fallsBackToSlugOnlyWhenItIsUnambiguous() {
        val pages = mapOf(
            "https://onlineradiofm.in/kerala/kochi/club-fm" to "https://a.example/club",
            "https://onlineradiofm.in/kerala/trivandrum/vividh-bharati" to "https://a.example/vb1",
            "https://onlineradiofm.in/delhi/vividh-bharati" to "https://a.example/vb2"
        )
        val slugs = OnlineRadioFmFallback.slugIndex(pages)

        assertEquals(
            "https://a.example/club",
            OnlineRadioFmFallback.lookup("https://onlineradiofm.in/kerala/kochi/club-fm", pages, slugs)
        )
        // Same slug, different city path: still resolved through the unique slug.
        assertEquals(
            "https://a.example/club",
            OnlineRadioFmFallback.lookup("https://onlineradiofm.in/stations/club-fm", pages, slugs)
        )
        // Two pages share the slug but not the stream, so no guess is made.
        assertNull(OnlineRadioFmFallback.lookup("https://onlineradiofm.in/stations/vividh-bharati", pages, slugs))
        assertNull(OnlineRadioFmFallback.lookup("https://onlineradiofm.in/stations/unknown", pages, slugs))
    }
}
