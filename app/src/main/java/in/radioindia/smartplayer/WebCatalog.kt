package `in`.radioindia.smartplayer

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * v3.0: the website catalog runs as a hidden, headless extraction engine.
 *
 * The two directories (RadioIndia.in / RadiosIndia.com) are no longer shown
 * in-page. Instead an invisible WebView loads their listing pages in the
 * background, a small script harvests the station cards (name, artwork,
 * station page URL) from the rendered DOM, and this file turns that JSON
 * into [WebStation] rows for the native Compose grid.
 *
 * When the user taps a station, the hidden WebView silently loads that
 * station's page and pulls the embedded stream list
 * (`#radio-streams-json` on mytuner-powered sites). Those entries are
 * AES-256-CFB encrypted exactly like the site's own player does; the key is
 * derived by cyclically repeating the characters of the page's
 * `#last-update` timestamp to 32 bytes (verified against the live site).
 * The first decryptable HTTPS stream is handed to the native ExoPlayer.
 *
 * The WebView is never visible, plays no audio itself and shows no ads:
 * it is a data reader for content the site already publishes, while the
 * playback surface stays the native player.
 */
data class WebStation(
    val title: String,
    val pageUrl: String,
    val artworkUrl: String,
    val sourceId: String
)

/** Extraction result reported to the Activity. */
sealed interface CatalogEvent {
    data class Listing(val stations: List<WebStation>, val pageTitle: String, val url: String) : CatalogEvent
    data class StreamReady(val station: WebStation, val streamUrl: String) : CatalogEvent
    data class Failed(val url: String, val reason: String) : CatalogEvent
}

object WebCatalog {

    /** Script that reads station cards out of a rendered listing page. */
    private const val LISTING_SCRIPT =
        "(function(){" +
            "function txt(e){return (e&&e.textContent||'').replace(/\\s+/g,' ').trim()}" +
            "var out=[],imgs=document.querySelectorAll('article, .radio-card, .station-card, li, div');" +
            "var seen={};" +
            // Primary pattern (mytuner sites): <a class="...card__link" href>
            "var links=document.querySelectorAll('a[href]');" +
            "for(var i=0;i<links.length;i++){" +
            "  var a=links[i], href=a.getAttribute('href')||'';" +
            "  var card=a.querySelector('.radio-card, article, [class*=\"card\"]');" +
            "  if(!card) continue;" +
            "  var img=card.querySelector('img');" +
            "  var nameEl=card.querySelector('[class*=\"name\"], [class*=\"title\"], h2, h3');" +
            "  var name=nameEl?txt(nameEl):(img?(img.getAttribute('alt')||'').replace(/ logo$/,''):'');" +
            "  if(!name) continue;" +
            "  if(!/^https?:\\/\\//.test(href)&&href.charAt(0)==='/') href=location.origin+href;" +
            "  if(!/^https?:\\/\\//.test(href)) continue;" +
            "  if(href.indexOf('#')>-1) href=href.split('#')[0];" +
            "  if(seen[href]) continue; seen[href]=1;" +
            "  out.push({t:name,u:href,i:img?img.getAttribute('src')||'':''});" +
            "}" +
            // Fallback pattern: generic station blocks with an image + heading.
            "if(out.length===0){" +
            "  var nodes=document.querySelectorAll('[class*=\"station\"], [class*=\"radio\"]');" +
            "  for(var j=0;j<nodes.length;j++){" +
            "    var n=nodes[j];" +
            "    var a2=n.querySelector('a[href]'); if(!a2) continue;" +
            "    var img2=n.querySelector('img');" +
            "    var h=n.querySelector('h1,h2,h3,h4,[class*=\"name\"],[class*=\"title\"]');" +
            "    var nm=h?txt(h):(img2?(img2.getAttribute('alt')||'').replace(/ logo$/,''):'');" +
            "    if(!nm) continue;" +
            "    var href2=a2.getAttribute('href')||'';" +
            "    if(href2.charAt(0)==='/') href2=location.origin+href2;" +
            "    if(!/^https?:\\/\\//.test(href2)) continue;" +
            "    if(seen[href2]) continue; seen[href2]=1;" +
            "    out.push({t:nm,u:href2,i:img2?img2.getAttribute('src')||'':''});" +
            "  }" +
            "}" +
            "AndroidCatalog.onListing(location.href, document.title||'', JSON.stringify(out));" +
        "})()"

    /** Script that pulls the encrypted stream list + key timestamp from a station page. */
    private const val STATION_SCRIPT =
        "(function(){" +
            "var el=document.getElementById('radio-streams-json');" +
            "var ts=document.getElementById('last-update');" +
            "var json=el?el.textContent||'':'';" +
            "var t=ts?(ts.getAttribute('data-timestamp')||ts.textContent||'').trim():'';" +
            "AndroidCatalog.onStationPage(json, t, location.href);" +
        "})()"

    private val MAIN = Handler(Looper.getMainLooper())
    private val background = Executors.newSingleThreadExecutor()

    /** The bridge attached to each hidden WebView (keyed by the view itself). */
    private val bridges = HashMap<WebView, CatalogBridge>()

    /**
     * Decrypts one encrypted stream entry exactly as the site's own player
     * does: AES-256-CFB (128-bit segments), key = the page timestamp's
     * characters cyclically repeated to 32 bytes, IV from the entry.
     */
    fun decryptStream(cipherText: String, ivHex: String, timestamp: String): String? {
        if (cipherText.isBlank() || ivHex.isBlank() || timestamp.isBlank()) return null
        return try {
            // Key: repeat timestamp chars cyclically to 32 bytes (site: ve()).
            val keyBytes = ByteArray(32)
            var r = 0
            for (i in 0 until 32) {
                keyBytes[i] = timestamp[r].code.toByte()
                r++
                if (r >= timestamp.length) r = 0
            }
            val iv = hexToBytes(ivHex)
            val cipherB64 = cipherText.replace("-", "+").replace("_", "/")
            val ct = Base64.decode(cipherB64, Base64.DEFAULT)
            // CryptoJS AES-CFB uses full-block (128-bit) segments.
            val cipher = Cipher.getInstance("AES/CFB/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                IvParameterSpec(iv)
            )
            val plain = cipher.doFinal(ct)
            String(plain, Charsets.UTF_8).trim().takeIf { it.startsWith("http") }
        } catch (_: Exception) {
            null
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = if (hex.length % 2 != 0) "0$hex" else hex
        return ByteArray(clean.length / 2) { i ->
            clean.substring(2 * i, 2 * i + 2).toInt(16).toByte()
        }
    }

    /**
     * Builds the hidden extraction WebView. Size 1x1, transparent, no
     * media autoplay. [onEvent] receives listing/station events on the
     * main thread; it owns the WebView and decides what to load next.
     */
    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        sourceId: String,
        onEvent: (CatalogEvent) -> Unit,
        allowedHosts: List<String> = sourceHost(sourceId)
    ): WebView {
        val view = WebView(context)
        view.layoutParams = android.view.ViewGroup.LayoutParams(1, 1)
        view.visibility = android.view.View.INVISIBLE
        view.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.loadsImagesAutomatically = true
        view.settings.mediaPlaybackRequiresUserGesture = true
        val bridge = CatalogBridge(sourceId, onEvent)
        bridges[view] = bridge
        view.addJavascriptInterface(bridge, "AndroidCatalog")
        view.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (url == null) return
                // The listing script only makes sense on the source's own pages.
                val isStationPage = hasStationMarker(url)
                view?.evaluateJavascript(STATION_SCRIPT, null)
                if (!isStationPage) view?.evaluateJavascript(LISTING_SCRIPT, null)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?, url: String?
            ): Boolean {
                // Stay inside the site being browsed; block everything else.
                return url?.let { !sameSite(it, allowedHosts) } ?: true
            }
        }
        return view
    }

    /** Built-in fallback host allow-list; Activity supplies the enabled registry at runtime. */
    fun sourceHost(sourceId: String): List<String> = when (sourceId) {
        "radiosindia" -> listOf("radiosindia.com", "www.radiosindia.com")
        else -> listOf("www.radioindia.in", "radioindia.in")
    }

    /** True when the URL looks like an individual station page. */
    fun hasStationMarker(url: String): Boolean {
        val path = Uri_path(url)
        val segments = path.split('/').filter { it.isNotBlank() }
        // Region indexes such as /radio/kerala are listing pages, not station pages.
        return (segments.size >= 3 && segments.firstOrNull() == "radio") ||
            Regex("/[^/]+-[0-9]{4,}$").containsMatchIn(path)
    }

    private fun Uri_path(url: String): String = try {
        java.net.URI(url).path.orEmpty()
    } catch (_: Exception) { "" }

    private fun sameSite(url: String, hosts: List<String>): Boolean {
        val host = try { java.net.URI(url).host?.lowercase() } catch (_: Exception) { null } ?: return false
        return hosts.any { it.equals(host, true) }
    }

    /** JS bridge: receives the raw harvest from the injected scripts. */
    private class CatalogBridge(
        private val sourceId: String,
        private val onEvent: (CatalogEvent) -> Unit
    ) {
        @JavascriptInterface
        fun onListing(url: String, pageTitle: String, json: String) {
            background.execute {
                val stations = parseListing(json, sourceId)
                MAIN.post { onEvent(CatalogEvent.Listing(stations, pageTitle, url)) }
            }
        }

        @JavascriptInterface
        fun onStationPage(streamsJson: String, timestamp: String, url: String) {
            background.execute {
                val stream = decryptBestStream(streamsJson, timestamp)
                MAIN.post {
                    val station = pendingStation
                    // Report only when the page that finished is the one for
                    // the actually-tapped station; background reads of listing
                    // pages are ignored, so the grid never reloads in a loop.
                    if (station != null && sameUrl(url, pendingUrl.orEmpty())) {
                        pendingStation = null
                        pendingUrl = null
                        if (stream != null) {
                            onEvent(CatalogEvent.StreamReady(station, stream))
                        } else {
                            onEvent(CatalogEvent.Failed(url, "No playable stream found for this station."))
                        }
                    }
                }
            }
        }

        // The station the user tapped is remembered while its page loads.
        private var pendingStation: WebStation? = null
        private var pendingUrl: String? = null

        fun setPending(station: WebStation) {
            pendingStation = station
            pendingUrl = station.pageUrl
        }

        private fun sameUrl(a: String, b: String): Boolean =
            a.trimEnd('/').equals(b.trimEnd('/'), ignoreCase = true)

        private fun parseListing(json: String, sourceId: String): List<WebStation> {
            if (json.isBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                (0 until array.length()).mapNotNull { i ->
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    val title = o.optString("t").trim()
                    val href = o.optString("u").trim()
                    if (title.isEmpty() || href.isEmpty()) null
                    else WebStation(title, href, o.optString("i").trim(), sourceId)
                }.distinctBy { it.pageUrl }
            } catch (_: Exception) { emptyList() }
        }

        private fun decryptBestStream(streamsJson: String, timestamp: String): String? {
            if (streamsJson.isBlank() || timestamp.isBlank()) return null
            return try {
                val array = JSONArray(streamsJson)
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val type = o.optString("type")
                    if (type == "mms") continue
                    val stream = decryptStream(
                        o.optString("cipher"), o.optString("iv"), timestamp
                    )
                    if (stream != null && stream.startsWith("https://")) return stream
                }
                null
            } catch (_: Exception) { null }
        }
    }

    /** Loads a listing page into the hidden WebView for extraction. */
    fun loadListing(view: WebView, url: String) {
        MAIN.post { view.loadUrl(url) }
    }

    /** Drops the bridge registration when the Activity destroys the WebView. */
    fun release(view: WebView) {
        bridges.remove(view)
    }

    /**
     * Starts the silent resolution of a station's stream: loads the station
     * page in the hidden WebView; the attached bridge reports the decrypted
     * stream through the same onEvent channel used for listings.
     */
    fun resolveStation(view: WebView, station: WebStation) {
        bridges[view]?.setPending(station)
        MAIN.post { view.loadUrl(station.pageUrl) }
    }
}
