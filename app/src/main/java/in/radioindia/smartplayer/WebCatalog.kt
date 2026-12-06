package `in`.radioindia.smartplayer

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * v3.0: the website catalog runs as a hidden, headless extraction engine.
 *
 * The directories (RadioIndia.in / RadiosIndia.com / OnlineRadioFM.in) load
 * in a hidden WebView in the background, a small script harvests station cards
 * (name, artwork, station page URL) from the rendered DOM, and [parseListing]
 * turns that JSON into [WebStation] rows for the native Compose grid.
 */
@Immutable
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

    private const val LISTING_TIMEOUT_MS = 12_000L

    private fun buildListingScript(requestId: Long): String =
        "(function(){var reqId=$requestId,sent=false,collected={};" +
        "var baseUrl=document.baseURI||location.href;" +
        "var pageUrl=location.href.split('#')[0];" +
        "function txt(e){return (e&&e.textContent||'').replace(/\\s+/g,' ').trim()}" +
        "function abs(h){try{return new URL(h,baseUrl).href.split('#')[0]}catch(e){return ''}}" +
        "function isPlaceholder(u){if(!u)return true;if(/^data:image\\//i.test(u))return true;return /\\/load\\.gif(\\?|#|$)/i.test(u)||/placeholder/i.test(u);}" +
        "function pickArt(img){if(!img)return '';var attrs=['data-src','data-lazy-src','data-original','src'];for(var k=0;k<attrs.length;k++){var raw=img.getAttribute(attrs[k])||'';if(!raw)continue;var u=abs(raw);if(u&&!isPlaceholder(u))return u;}return '';}" +
        "var excluded=/^(home|hindi|tamil|malayalam|kannada|punjabi|english|bollywood|akashvani|more radios|more tamil|more air radios|show more|load more|image|about us|help|contact us|all regions|kerala|karnataka|maharashtra|tamil nadu|andhra pradesh|west bengal|delhi)$/i;" +
        "function collect(){var byUrl={},host=(location.hostname||'').toLowerCase();" +
        "var isOnlineRadioFm=/(^|\\.)onlineradiofm\\.in$/.test(host);" +
        "var links=isOnlineRadioFm?document.querySelectorAll('ul.stations a[href], .stations a[href]'):document.querySelectorAll('a[href]');" +
        "if(isOnlineRadioFm&&(!links||links.length===0))links=document.querySelectorAll('a[href]');" +
        "for(var i=0;i<links.length;i++){var a=links[i],u=abs(a.getAttribute('href')||'');if(!u||u===pageUrl)continue;" +
        "var p;try{p=new URL(u)}catch(e){continue}if(p.origin!==location.origin)continue;" +
        "var path=p.pathname.toLowerCase().replace(/\\/$/,'');" +
        "var stationPath;" +
        "if(isOnlineRadioFm){stationPath=/^\\/stations\\/[^/]+$/.test(path);}" +
        "else{var parts=path.split('/').filter(Boolean);stationPath=/\\.html?$/.test(path)||/^\\/radio\\/[^/]+\\/[^/]+/.test(path)||/^\\/stations\\/[^/]+/.test(path)||(parts.length===1&&/^(radio-|[a-z0-9]+-){1,}[a-z0-9]+$/.test(parts[0])&&parts[0].length>7);}" +
        "if(!stationPath)continue;" +
        "var card=a.closest('li,article,[class*=card],[class*=item],[class*=station-item],[class*=radio-item]');" +
        "var img=a.querySelector('img')||(card?card.querySelector('img'):null);" +
        "var art=pickArt(img);" +
        "var name=txt(a)||a.getAttribute('aria-label')||a.getAttribute('title')||'';" +
        "if(!name&&img)name=(img.getAttribute('alt')||img.getAttribute('title')||'').replace(/\\s*logo\\s*$/i,'').trim();" +
        "if(!name&&card){var ch=card.querySelector('h2,h3,h4,[class*=name],[class*=title]');if(ch)name=txt(ch)||ch.getAttribute('title')||'';}" +
        "if(!name){var parent=a;for(var k=0;k<4&&parent;k++,parent=parent.parentElement){var h=parent.querySelector('h2,h3,h4,[class*=name],[class*=title]');if(h){name=txt(h)||h.getAttribute('title')||'';break}}}" +
        "name=name.replace(/\\s+/g,' ').trim();" +
        "if(excluded.test(name)||/^more\\b/i.test(name)||/^image:?$/i.test(name))name='';" +
        "var prev=byUrl[u]||{t:'',u:u,i:''};" +
        "if(name&&!prev.t)prev.t=name;" +
        "if(art&&!prev.i)prev.i=art;" +
        "byUrl[u]=prev;}return Object.keys(byUrl).map(function(k){return byUrl[k]}).filter(function(x){return !!x.t});}" +
        "function scan(){collect().forEach(function(x){var prev=collected[x.u];if(!prev){collected[x.u]=x;}else{if(!prev.t&&x.t)prev.t=x.t;if(!prev.i&&x.i)prev.i=x.i;}});}" +
        "function countStations(){var n=0;var keys=Object.keys(collected);for(var j=0;j<keys.length;j++){if(collected[keys[j]].t)n++;}return n;}" +
        "var poll=null;" +
        "function send(){if(sent)return;if(poll){clearInterval(poll);poll=null;}scan();sent=true;var out=Object.keys(collected).map(function(k){return collected[k]}).filter(function(x){return !!x.t});AndroidCatalog.onListing(location.href,document.title||'',JSON.stringify(out),reqId);}" +
        "scan();var lastCount=countStations(),stableMs=0,elapsedMs=0;" +
        "poll=setInterval(function(){if(sent){clearInterval(poll);poll=null;return;}elapsedMs+=400;scan();var count=countStations();if(count>0&&count===lastCount){stableMs+=400;if(stableMs>=1200){send();return;}}else{lastCount=count;stableMs=0;}if(elapsedMs>=5000){send();}},400);" +
        "})()"

    private fun buildStationScript(requestId: Long): String =
        "(function(){var reqId=$requestId;" +
        "function payload(){var el=document.getElementById('radio-streams-json'),ts=document.getElementById('last-update');return {json:el?(el.textContent||''):'',timestamp:ts?(ts.getAttribute('data-timestamp')||ts.textContent||'').trim()};}" +
        "var direct=[],embeds=[],seen={};" +
        "function add(v,list){if(!v)return;try{var u=new URL(v,document.baseURI||location.href).href.split('#')[0];if(!/^https?:/i.test(u)||u===location.href.split('#')[0]||seen[u])return;seen[u]=1;list.push(u)}catch(e){}}" +
        "function isMedia(u){try{var p=new URL(u,document.baseURI||location.href),path=p.pathname.toLowerCase(),q=p.search.toLowerCase();return /\\.(mp3|aac|m3u8|m3u|pls|ogg|opus|wav|mpd)(\\?|$)/i.test(path+q)||/\\/(stream|audio|listen|live|broadcast|hls|playlist|manifest)(\\/|\\.|$)/i.test(path)||/(icecast|shoutcast)/i.test(p.host+path)||/[?&](mount|stream|channel|radio)=/i.test(q);}catch(e){return false;}}" +
        "function scanPlayerJs(){document.querySelectorAll('script').forEach(function(s){var t=s.textContent||'';if(!t)return;" +
        "var ld=t.match(/\"contentUrl\"\\s*:\\s*\"([^\"]+)\"/i);if(ld&&ld[1])add(ld[1],direct);" +
        "var m=t.match(/Playerjs\\s*\\(\\s*\\{[\\s\\S]*?file\\s*:\\s*(['\"])([\\s\\S]*?)\\1/i);if(m&&m[2]){m[2].split(/\\s+or\\s+|[,|]/i).forEach(function(part){add(part.trim(),direct);});}});}" +
        "function scanDom(){scanPlayerJs();document.querySelectorAll('audio,video').forEach(function(e){add(e.currentSrc||e.src||e.getAttribute('data-src'),direct);});" +
        "document.querySelectorAll('audio source,video source,source').forEach(function(e){add(e.src||e.getAttribute('src')||e.getAttribute('data-src'),direct);});" +
        "document.querySelectorAll('iframe[src]').forEach(function(e){var u=e.src||e.getAttribute('src')||'';if(isMedia(u))add(u,direct);else add(u,embeds);});}" +
        "scanDom();var hasEncEl=!!document.getElementById('radio-streams-json');" +
        "var attempts=0;var timer=setInterval(function(){attempts++;scanDom();var p=payload();" +
        "var encReady=p.json&&p.json.trim().length>2&&p.timestamp;" +
        "var directReady=!hasEncEl&&direct.length>0&&attempts>=1;" +
        "if(encReady||directReady||attempts>=12){clearInterval(timer);AndroidCatalog.onStationPage(p.json,p.timestamp,location.href,JSON.stringify({direct:direct,embeds:embeds}),reqId);}},1200);" +
        "})()"

    private val MAIN: Handler by lazy { Handler(Looper.getMainLooper()) }
    private val background by lazy {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "web-catalog-worker").apply { isDaemon = true }
        }
    }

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
            val keyBytes = ByteArray(32)
            var r = 0
            for (i in 0 until 32) {
                keyBytes[i] = timestamp[r].code.toByte()
                r++
                if (r >= timestamp.length) r = 0
            }
            val iv = hexToBytes(ivHex)
            val ct = decodeBase64(cipherText)
            val cipher = Cipher.getInstance("AES/CFB/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                IvParameterSpec(iv)
            )
            val plain = cipher.doFinal(ct)
            String(plain, Charsets.UTF_8)
                .trim { it.isWhitespace() || it == '\u0000' }
                .takeIf { it.startsWith("http://") || it.startsWith("https://") }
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

    private fun decodeBase64(input: String): ByteArray {
        val clean = input.replace("-", "+").replace("_", "/").filter { !it.isWhitespace() }
        if (clean.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var buffer = 0
        var bitsCollected = 0
        for (ch in clean) {
            if (ch == '=') break
            val value = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '+' -> 62
                '/' -> 63
                else -> throw IllegalArgumentException("Invalid Base64 character: $ch")
            }
            buffer = (buffer shl 6) or value
            bitsCollected += 6
            if (bitsCollected >= 8) {
                bitsCollected -= 8
                out.add(((buffer shr bitsCollected) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    private fun isPlaceholderArtwork(url: String): Boolean {
        if (url.isBlank()) return true
        if (url.startsWith("data:image/", ignoreCase = true)) return true
        return Regex("/load\\.gif(\\?|#|$)", RegexOption.IGNORE_CASE).containsMatchIn(url) ||
            url.contains("placeholder", ignoreCase = true)
    }

    /** Parses harvested DOM JSON into deduplicated [WebStation] rows, merging sibling hits. */
    fun parseListing(json: String, sourceId: String): List<WebStation> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            val merged = LinkedHashMap<String, WebStation>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val title = o.optString("t").trim()
                val href = o.optString("u").trim()
                if (href.isEmpty()) continue
                val rawArt = o.optString("i").trim()
                val art = if (isPlaceholderArtwork(rawArt)) "" else rawArt
                val existing = merged[href]
                if (existing == null) {
                    merged[href] = WebStation(title, href, art, sourceId)
                } else {
                    merged[href] = existing.copy(
                        title = existing.title.ifBlank { title },
                        artworkUrl = existing.artworkUrl.ifBlank { art }
                    )
                }
            }
            merged.values.filter { it.title.isNotBlank() && it.pageUrl.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isHttpUrl(url: String?): Boolean =
        !url.isNullOrBlank() &&
            !url.equals("about:blank", ignoreCase = true) &&
            (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true))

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
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                if (!isHttpUrl(url)) return
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!isHttpUrl(url)) return
                val b = view?.let { bridges[it] } ?: return
                if (b.isStopped()) return
                if (b.hasPendingStation()) {
                    view.evaluateJavascript(buildStationScript(b.currentStationRequestId()), null)
                } else {
                    val reqId = b.ensureListingRequestId(url!!)
                    view.evaluateJavascript(buildListingScript(reqId), null)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame != true) return
                val failedUrl = request.url?.toString()
                if (!isHttpUrl(failedUrl)) return
                val desc = error?.description?.toString().orEmpty()
                if (desc.contains("ERR_ABORTED", ignoreCase = true)) return
                val b = view?.let { bridges[it] } ?: return
                b.failActiveRequest(
                    failedUrl!!,
                    "Could not load page (${desc.ifBlank { "network error" }})."
                )
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame != true) return
                val failedUrl = request.url?.toString()
                if (!isHttpUrl(failedUrl)) return
                val code = errorResponse?.statusCode ?: 0
                if (code < 400) return
                val b = view?.let { bridges[it] } ?: return
                b.failActiveRequest(failedUrl!!, "Directory page returned HTTP $code.")
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?, url: String?
            ): Boolean {
                val hosts = view?.let { bridges[it]?.allowedHosts?.toList() } ?: allowedHosts
                return url?.let { !sameSite(it, hosts) } ?: true
            }
        }
        return view
    }

    /** Built-in fallback host allow-list; Activity supplies the enabled registry at runtime. */
    fun sourceHost(sourceId: String): List<String> = when (sourceId) {
        "radiosindia" -> listOf("radiosindia.com", "www.radiosindia.com")
        "onlineradiofm" -> listOf("onlineradiofm.in", "www.onlineradiofm.in")
        else -> listOf("www.radioindia.in", "radioindia.in")
    }

    /** True when the URL looks like an individual station page. */
    fun hasStationMarker(url: String): Boolean {
        val path = uriPath(url)
        val segments = path.split('/').filter { it.isNotBlank() }
        // Region indexes such as /radio/kerala or /stations are listing pages, not station pages.
        return (segments.size >= 3 && segments.firstOrNull() == "radio") ||
            (segments.size >= 2 && segments.firstOrNull() == "stations") ||
            Regex("/[^/]+-[0-9]{4,}$").containsMatchIn(path)
    }

    private fun uriPath(url: String): String = try {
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
        private var listingRequestId: Long = 0L
        private var stationRequestId: Long = 0L
        private var activeListingUrl: String? = null
        private var listingTimeoutRunnable: Runnable? = null
        private var stopped: Boolean = false

        private var pendingStation: WebStation? = null
        private var pendingUrl: String? = null
        private val visitedEmbeds = mutableSetOf<String>()

        @JavascriptInterface
        fun onListing(url: String, pageTitle: String, json: String, requestId: Long) {
            background.execute {
                val stations = parseListing(json, sourceId)
                android.util.Log.i("WebCatalog", "Listing source=$sourceId req=$requestId url=$url stations=${stations.size}")
                MAIN.post {
                    if (stopped || requestId != listingRequestId) return@post
                    cancelListingTimeout()
                    activeListingUrl = null
                    onEvent(CatalogEvent.Listing(stations, pageTitle, url))
                }
            }
        }

        @JavascriptInterface
        fun onStationPage(streamsJson: String, timestamp: String, url: String, extrasJson: String, requestId: Long) {
            background.execute {
                val extras = try { org.json.JSONObject(extrasJson) } catch (_: Exception) { org.json.JSONObject() }
                val direct = extras.optJSONArray("direct") ?: JSONArray()
                val embeds = extras.optJSONArray("embeds") ?: JSONArray()
                val streams = (decryptStreams(streamsJson, timestamp) + (0 until direct.length()).map { direct.optString(it) })
                    .filter { it.startsWith("https://") || it.startsWith("http://") }
                    .distinct()
                    .sortedBy { if (it.contains("tamilfmradios.com", ignoreCase = true)) 1 else 0 }
                val embed = (0 until embeds.length()).asSequence().map { embeds.optString(it) }
                    .firstOrNull { it.startsWith("https://") || it.startsWith("http://") }
                val station = pendingStation
                val slugMismatchBlocked = station?.let { st ->
                    val ref = (st.title + " " + st.pageUrl).lowercase()
                    streams.filterNot { candidate ->
                        val lower = candidate.lowercase()
                        (lower.contains("clubfm") && !ref.contains("club")) ||
                            (lower.contains("radiomango") && !ref.contains("mango")) ||
                            (lower.contains("mirchi") && !ref.contains("mirchi"))
                    }
                } ?: streams
                val effectiveStreams = if (slugMismatchBlocked.isNotEmpty() || streams.all {
                        val ref = (station?.title.orEmpty() + " " + station?.pageUrl.orEmpty()).lowercase()
                        val lower = it.lowercase()
                        (lower.contains("clubfm") && !ref.contains("club")) ||
                            (lower.contains("radiomango") && !ref.contains("mango")) ||
                            (lower.contains("mirchi") && !ref.contains("mirchi"))
                    }
                ) {
                    slugMismatchBlocked
                } else {
                    streams
                }
                android.util.Log.i("WebCatalog", "Resolved ${effectiveStreams.size} stream candidate(s) for $url (req=$requestId); embeds=${embeds.length()}")
                MAIN.post {
                    if (stopped || requestId != stationRequestId) return@post
                    cancelListingTimeout()
                    val activeStation = pendingStation
                    if (activeStation != null && sameUrl(url, pendingUrl.orEmpty())) {
                        if (effectiveStreams.isNotEmpty()) {
                            pendingStation = null
                            pendingUrl = null
                            onEvent(CatalogEvent.StreamReady(activeStation, effectiveStreams))
                        } else if (embed != null && visitedEmbeds.add(embed)) {
                            onEvent(CatalogEvent.EmbeddedPage(activeStation, embed))
                        } else {
                            pendingStation = null
                            pendingUrl = null
                            onEvent(CatalogEvent.Failed(url, "No direct stream was exposed by this station page or its embedded player."))
                        }
                    }
                }
            }
        }

        fun isStopped(): Boolean = stopped

        fun hasPendingStation(): Boolean = pendingStation != null

        fun currentStationRequestId(): Long = stationRequestId

        fun startListing(url: String): Long {
            stopped = false
            pendingStation = null
            pendingUrl = null
            visitedEmbeds.clear()
            stationRequestId += 1
            cancelListingTimeout()
            listingRequestId += 1
            val reqId = listingRequestId
            activeListingUrl = url
            val timeout = Runnable {
                if (!stopped && listingRequestId == reqId && activeListingUrl != null) {
                    val timedOutUrl = activeListingUrl ?: url
                    activeListingUrl = null
                    listingRequestId += 1
                    listingTimeoutRunnable = null
                    onEvent(CatalogEvent.Failed(timedOutUrl, "Timed out while loading directory page."))
                }
            }
            listingTimeoutRunnable = timeout
            MAIN.postDelayed(timeout, LISTING_TIMEOUT_MS)
            return reqId
        }

        fun ensureListingRequestId(url: String): Long {
            return if (activeListingUrl != null) listingRequestId else startListing(url)
        }

        fun setPending(station: WebStation) {
            stopped = false
            cancelListingTimeout()
            activeListingUrl = null
            listingRequestId += 1
            stationRequestId += 1
            pendingStation = station
            pendingUrl = station.pageUrl
            visitedEmbeds.clear()
        }

        fun setEmbeddedUrl(station: WebStation, url: String) {
            stopped = false
            cancelListingTimeout()
            activeListingUrl = null
            stationRequestId += 1
            pendingStation = station
            pendingUrl = url
            val host = try { java.net.URI(url).host } catch (_: Exception) { null }
            if (!host.isNullOrBlank()) allowedHosts.add(host)
        }

        fun failActiveRequest(url: String, reason: String) {
            MAIN.post {
                if (stopped) return@post
                if (pendingStation != null) {
                    val pending = pendingUrl.orEmpty()
                    if (pending.isNotBlank() && !sameUrl(url, pending)) return@post
                    pendingStation = null
                    pendingUrl = null
                    stationRequestId += 1
                    onEvent(CatalogEvent.Failed(url, reason))
                } else if (activeListingUrl != null) {
                    if (!sameUrl(url, activeListingUrl!!)) return@post
                    cancelListingTimeout()
                    activeListingUrl = null
                    listingRequestId += 1
                    onEvent(CatalogEvent.Failed(url, reason))
                }
            }
        }

        fun cancelPending() {
            stopped = true
            cancelListingTimeout()
            activeListingUrl = null
            pendingStation = null
            pendingUrl = null
            visitedEmbeds.clear()
            listingRequestId += 1
            stationRequestId += 1
        }

        private fun cancelListingTimeout() {
            listingTimeoutRunnable?.let { MAIN.removeCallbacks(it) }
            listingTimeoutRunnable = null
        }

        private fun sameUrl(a: String, b: String): Boolean =
            a.trimEnd('/').equals(b.trimEnd('/'), ignoreCase = true)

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
        MAIN.post {
            bridges[view]?.startListing(url)
            view.loadUrl(url)
        }
    }

    /** Follow a station's embedded player and inspect its native media element. */
    fun resolveEmbeddedPage(view: WebView, station: WebStation, pageUrl: String) {
        MAIN.post {
            bridges[view]?.setEmbeddedUrl(station, pageUrl)
            view.loadUrl(pageUrl)
        }
    }

    /** Stop any page-owned media when the native player is closed. */
    fun stopMedia(view: WebView) {
        MAIN.post {
            bridges[view]?.cancelPending()
            view.evaluateJavascript(
                "(function(){try{if(Array.isArray(window.__radioIndiaAudioInstances)){window.__radioIndiaAudioInstances.forEach(function(a){try{a.pause();a.muted=true;a.src='';}catch(x){}});window.__radioIndiaAudioInstances=[];}" +
                    "if(window.aud&&typeof window.aud.pause==='function'){try{window.aud.pause();window.aud.muted=true;window.aud.src='';}catch(x){}}" +
                    "document.querySelectorAll('audio,video').forEach(function(e){try{e.pause();e.muted=true;e.removeAttribute('src');e.querySelectorAll('source').forEach(function(s){s.removeAttribute('src')});e.load();}catch(x){}});" +
                    "document.querySelectorAll('iframe').forEach(function(f){try{f.src='about:blank'}catch(x){}});}catch(x){}})()",
                null
            )
            view.stopLoading()
            view.loadUrl("about:blank")
        }
    }

    /** Drops the bridge registration and halts pending work when the Activity destroys the WebView. */
    fun release(view: WebView) {
        bridges.remove(view)?.cancelPending()
        runCatching { view.removeJavascriptInterface("AndroidCatalog") }
        runCatching { view.stopLoading() }
    }

    /**
     * Starts the silent resolution of a station's stream: loads the station
     * page in the hidden WebView; the attached bridge reports the decrypted
     * stream through the same onEvent channel used for listings.
     */
    fun resolveStation(view: WebView, station: WebStation) {
        MAIN.post {
            bridges[view]?.setPending(station)
            view.loadUrl(station.pageUrl)
        }
    }
}
