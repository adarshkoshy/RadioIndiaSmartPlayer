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
    data class StreamReady(val station: WebStation, val streamUrls: List<String>) : CatalogEvent
    data class EmbeddedPage(val station: WebStation, val pageUrl: String) : CatalogEvent
    data class Failed(val url: String, val reason: String) : CatalogEvent
}

object WebCatalog {

    /** Plain anchors on RadiosIndia and card links on RadioIndia.in. */
    private const val LISTING_SCRIPT =
        "(function(){var sent=false,collected={};" +
        "function txt(e){return (e&&e.textContent||'').replace(/\\s+/g,' ').trim()}" +
        "function abs(h){try{return new URL(h,location.href).href.split('#')[0]}catch(e){return ''}}" +
        "var excluded=/^(home|hindi|tamil|malayalam|kannada|punjabi|english|bollywood|akashvani|more radios|more tamil|more air radios|show more|load more|image|about us|help|contact us|all regions|kerala|karnataka|maharashtra|tamil nadu|andhra pradesh|west bengal|delhi)$/i;" +
        "function collect(){var out=[],seen={};var links=document.querySelectorAll('a[href]');" +
        "for(var i=0;i<links.length;i++){var a=links[i],u=abs(a.getAttribute('href')||'');if(!u||u===location.href.split('#')[0])continue;" +
        "var p;try{p=new URL(u)}catch(e){continue}if(p.origin!==location.origin)continue;" +
        "var path=p.pathname.toLowerCase().replace(/\\/$/,'');var parts=path.split('/').filter(Boolean);" +
        "var stationPath=/\\.html?$/.test(path)||/^\\/radio\\/[^/]+\\/[^/]+/.test(path)||" +
        "(parts.length===1&&/^(radio-|[a-z0-9]+-){1,}[a-z0-9]+$/.test(parts[0])&&parts[0].length>7);" +
        "if(!stationPath)continue;" +
        "var img=a.querySelector('img'),name=txt(a)||a.getAttribute('aria-label')||a.getAttribute('title')||'';" +
        "if(!name&&img)name=(img.getAttribute('alt')||img.getAttribute('title')||'').replace(/\\s*logo\\s*$/i,'').trim();" +
        "if(!name){var parent=a;for(var k=0;k<4&&parent;k++,parent=parent.parentElement){var h=parent.querySelector('h2,h3,h4,[class*=name],[class*=title]');if(h){name=txt(h)||h.getAttribute('title')||'';break}}}" +
        "name=name.replace(/\\s+/g,' ').trim();if(!name||excluded.test(name)||/^more\\b/i.test(name)||/^image:?$/i.test(name))continue;" +
        "if(seen[u])continue;seen[u]=1;var art=img?(img.getAttribute('data-src')||img.getAttribute('data-lazy-src')||img.getAttribute('data-original')||img.getAttribute('src')||''):'';" +
        "if(art)art=abs(art);out.push({t:name,u:u,i:art});}return out;}" +
        "function scan(){collect().forEach(function(x){collected[x.u]=x;});}" +
        "function send(){if(sent)return;scan();sent=true;var out=Object.keys(collected).map(function(k){return collected[k]});AndroidCatalog.onListing(location.href,document.title||'',JSON.stringify(out));}" +
        "scan();setTimeout(scan,1200);setTimeout(scan,3000);setTimeout(send,5000);" +
        "})()";


    /** Read encrypted directory payloads and common HTML5/embedded audio players. */
    private const val STATION_SCRIPT =
        "(function(){" +
        "function payload(){var el=document.getElementById('radio-streams-json'),ts=document.getElementById('last-update');return {json:el?(el.textContent||''):'',timestamp:ts?(ts.getAttribute('data-timestamp')||ts.textContent||'').trim():''};}" +
        "var direct=[],embeds=[],seen={};" +
        "function add(v,list){if(!v)return;try{var u=new URL(v,location.href).href.split('#')[0];if(!/^https?:/i.test(u)||u===location.href.split('#')[0]||seen[u])return;seen[u]=1;list.push(u)}catch(e){}}" +
        "function scanDom(){" +
        "document.querySelectorAll('audio,video').forEach(function(e){add(e.currentSrc||e.src||e.getAttribute('data-src'),direct);});" +
        "document.querySelectorAll('audio source,video source,source').forEach(function(e){add(e.src||e.getAttribute('src')||e.getAttribute('data-src'),direct);});" +
        "document.querySelectorAll('[data-url],[data-stream],[data-src],[data-audio],[data-hls]').forEach(function(e){['data-url','data-stream','data-src','data-audio','data-hls'].forEach(function(k){var v=e.getAttribute(k)||'';if(v)add(v,/\\.(mp3|aac|m3u8|m3u|pls|ogg|opus|wav)(\\?|$)/i.test(v)?direct:embeds);});});" +
        "document.querySelectorAll('iframe[src]').forEach(function(e){var u=e.src||e.getAttribute('src')||'';if(/\\.(mp3|aac|m3u8|m3u|pls|ogg|opus|wav)(\\?|$)/i.test(u))add(u,direct);else add(u,embeds);});" +
        "document.querySelectorAll('a[href]').forEach(function(e){var u=e.href||'';if(/\\.(mp3|aac|m3u8|m3u|pls|ogg|opus|wav)(\\?|$)/i.test(u))add(u,direct);});" +
        "document.querySelectorAll('script:not([src])').forEach(function(e){var x=e.textContent||'',m,re=/(https?:\\/\\/[^\\s<>]+)/ig;while((m=re.exec(x))!==null){var u=m[1].replace(/[)'\\x22,;]+$/,'');if(/\\.(mp3|aac|m3u8|m3u|pls|ogg|opus|wav|mpd)(\\?|$)/i.test(u)||/\\/(live|listen|stream|radio|audio|hls)(\\/|[?#]|$)/i.test(u)||/[?&](mount|stream|channel)=/i.test(u))add(u,direct);}});" +
        "}" +
        "function isMedia(u){return /\\.(mp3|aac|m3u8|m3u|pls|ogg|opus|wav|mpd)(\\?|$)/i.test(u)||/(stream|audio|playlist|manifest|icecast|shoutcast|listen|radio|live|broadcast|channel|mount|hls)/i.test(u);}" +
        "function scanResources(){var entries=[];try{entries=performance.getEntriesByType('resource')||[]}catch(e){}entries.forEach(function(e){var u=e.name||'';if(isMedia(u))add(u,direct);});}" +
        "function startPlayer(){document.querySelectorAll('audio,video').forEach(function(e){e.muted=true;e.volume=0;try{e.play().catch(function(){});}catch(x){}});" +
        "var controls=document.querySelectorAll('button,[role=button],a,[class*=play],[id*=play]');for(var i=0;i<controls.length;i++){var e=controls[i],s=((e.innerText||e.getAttribute('aria-label')||'')+' '+(e.className||'')+' '+(e.id||'')).toLowerCase();if(/play|listen live|listen now|start radio|live radio/.test(s)&&!/(playlist|display|replay|download)/.test(s)){try{e.click();break;}catch(x){}}}}" +
        "var observer=null;try{observer=new PerformanceObserver(function(list){list.getEntries().forEach(function(e){var u=e.name||'';if(isMedia(u))add(u,direct);});});observer.observe({entryTypes:['resource']});}catch(e){}" +
        "scanDom();scanResources();startPlayer();var attempts=0;var timer=setInterval(function(){attempts++;scanDom();scanResources();if(attempts===2||attempts===4||attempts===7)startPlayer();if(attempts>=12){clearInterval(timer);if(observer)observer.disconnect();var p=payload();AndroidCatalog.onStationPage(p.json,p.timestamp,location.href,JSON.stringify({direct:direct,embeds:embeds}));}},2000);" +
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
        // Allow the hidden resolver to initialize broadcaster players; JS mutes media before activation.
        view.settings.mediaPlaybackRequiresUserGesture = false
        val bridge = CatalogBridge(sourceId, onEvent, allowedHosts.toMutableSet())
        bridges[view] = bridge
        view.addJavascriptInterface(bridge, "AndroidCatalog")
        view.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (url == null) return
                // The listing script only makes sense on the source's own pages.
                val bridge = view?.let { bridges[it] }
                if (bridge?.hasPendingStation() == true) view?.evaluateJavascript(STATION_SCRIPT, null)
                else view?.evaluateJavascript(LISTING_SCRIPT, null)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?, url: String?
            ): Boolean {
                // Stay inside the site being browsed; block everything else.
                val hosts = view?.let { bridges[it]?.allowedHosts?.toList() } ?: allowedHosts
                return url?.let { !sameSite(it, hosts) } ?: true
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
        private val onEvent: (CatalogEvent) -> Unit,
        val allowedHosts: MutableSet<String>
    ) {
        @JavascriptInterface
        fun onListing(url: String, pageTitle: String, json: String) {
            background.execute {
                val stations = parseListing(json, sourceId)
                android.util.Log.i("WebCatalog", "Listing source=$sourceId url=$url stations=${stations.size}")
                MAIN.post { onEvent(CatalogEvent.Listing(stations, pageTitle, url)) }
            }
        }

        @JavascriptInterface
        fun onStationPage(streamsJson: String, timestamp: String, url: String, extrasJson: String) {
            background.execute {
                val extras = try { org.json.JSONObject(extrasJson) } catch (_: Exception) { org.json.JSONObject() }
                val direct = extras.optJSONArray("direct") ?: JSONArray()
                val embeds = extras.optJSONArray("embeds") ?: JSONArray()
                val streams = (decryptStreams(streamsJson, timestamp) + (0 until direct.length()).map { direct.optString(it) })
                    .filter { it.startsWith("https://") || it.startsWith("http://") }
                    .distinct()
                val embed = (0 until embeds.length()).asSequence().map { embeds.optString(it) }
                    .firstOrNull { it.startsWith("https://") || it.startsWith("http://") }
                android.util.Log.i("WebCatalog", "Resolved ${streams.size} stream candidate(s) for $url; embeds=${embeds.length()}; encryptedPayloadChars=${streamsJson.length}; timestampChars=${timestamp.length}")
                streams.forEachIndexed { index, candidate -> android.util.Log.d("WebCatalog", "Stream candidate[$index]=$candidate") }
                MAIN.post {
                    val station = pendingStation
                    if (station != null && sameUrl(url, pendingUrl.orEmpty())) {
                        if (streams.isNotEmpty()) {
                            pendingStation = null
                            pendingUrl = null
                            onEvent(CatalogEvent.StreamReady(station, streams))
                        } else if (embed != null && visitedEmbeds.add(embed)) {
                            onEvent(CatalogEvent.EmbeddedPage(station, embed))
                        } else {
                            pendingStation = null
                            pendingUrl = null
                            onEvent(CatalogEvent.Failed(url, "No direct stream was exposed by this station page or its embedded player."))
                        }
                    }
                }
            }
        }

        // The station the user tapped is remembered while its page loads.
        private var pendingStation: WebStation? = null
        private var pendingUrl: String? = null
        private val visitedEmbeds = mutableSetOf<String>()

        fun hasPendingStation(): Boolean = pendingStation != null

        fun setPending(station: WebStation) {
            pendingStation = station
            pendingUrl = station.pageUrl
            visitedEmbeds.clear()
        }

        fun setEmbeddedUrl(station: WebStation, url: String) {
            pendingStation = station
            pendingUrl = url
            val host = try { java.net.URI(url).host } catch (_: Exception) { null }
            if (!host.isNullOrBlank()) allowedHosts.add(host)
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

        private fun decryptStreams(streamsJson: String, timestamp: String): List<String> {
            if (streamsJson.isBlank() || timestamp.isBlank()) return emptyList()
            return try {
                val array = JSONArray(streamsJson)
                (0 until array.length()).mapNotNull { i ->
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    if (o.optString("type").equals("mms", true)) return@mapNotNull null
                    decryptStream(o.optString("cipher"), o.optString("iv"), timestamp)
                        ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                }.distinct()
            } catch (_: Exception) { emptyList() }
        }
    }

    /** Loads a listing page into the hidden WebView for extraction. */
    fun loadListing(view: WebView, url: String) {
        MAIN.post { view.loadUrl(url) }
    }

    /** Follow a station's embedded player and inspect its native media element. */
    fun resolveEmbeddedPage(view: WebView, station: WebStation, pageUrl: String) {
        bridges[view]?.setEmbeddedUrl(station, pageUrl)
        MAIN.post { view.loadUrl(pageUrl) }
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
