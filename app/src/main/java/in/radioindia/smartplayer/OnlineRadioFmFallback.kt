package `in`.radioindia.smartplayer

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Bundled list of OnlineRadioFM stream URLs, used only when the live station page
 * cannot be read or no longer publishes a stream.
 *
 * The asset `onlineradiofm_fallback.json` maps a station page URL to the stream URL
 * that page published when the list was built. The live page is always tried first
 * (see [AutoLibrary.resolveDirectoryPageStream]); this list is the second choice.
 */
object OnlineRadioFmFallback {
    private const val ASSET_NAME = "onlineradiofm_fallback.json"
    private const val TAG = "OnlineRadioFmFallback"

    @Volatile
    private var pages: Map<String, String> = emptyMap()

    @Volatile
    private var slugs: Map<String, String> = emptyMap()

    @Volatile
    private var loaded = false

    /** Reads the bundled list once. Safe to call from any thread. */
    fun load(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            loaded = true
            val parsed = runCatching {
                val text = context.assets.open(ASSET_NAME)
                    .bufferedReader()
                    .use { it.readText() }
                parseFallback(text)
            }.onFailure {
                Log.w(TAG, "Bundled OnlineRadioFM list not loaded", it)
            }.getOrNull() ?: return
            pages = parsed
            slugs = slugIndex(parsed)
        }
    }

    /** True when the bundled list is in memory. */
    val isLoaded: Boolean get() = loaded && pages.isNotEmpty()

    /** Stream URL for [pageUrl], or null when the list has no entry for it. */
    fun streamFor(pageUrl: String?): String? {
        val key = normalizePageUrl(pageUrl ?: return null) ?: return null
        return lookup(key, pages, slugs)
    }

    /**
     * Lowercase scheme and host, drop the query and fragment, and drop a trailing
     * slash, so `https://www.OnlineRadioFM.in/stations/mirchi/?x=1` matches
     * `https://onlineradiofm.in/stations/mirchi`.
     */
    internal fun normalizePageUrl(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd <= 0) return null
        val scheme = trimmed.substring(0, schemeEnd).lowercase()
        if (scheme != "http" && scheme != "https") return null
        val rest = trimmed.substring(schemeEnd + 3)
            .substringBefore('#')
            .substringBefore('?')
        val host = rest.substringBefore('/').lowercase().removePrefix("www.")
        if (host.isEmpty()) return null
        val path = rest.substringAfter('/', "").trimEnd('/')
        return if (path.isEmpty()) "$scheme://$host" else "$scheme://$host/$path"
    }

    /** Parses the asset JSON into `normalized page URL -> stream URL`. */
    internal fun parseFallback(json: String): Map<String, String> {
        val root = JSONObject(json)
        val entries = root.optJSONObject("pages") ?: return emptyMap()
        val out = LinkedHashMap<String, String>(entries.length())
        for (key in entries.keys()) {
            val stream = entries.optString(key).trim()
            val page = normalizePageUrl(key) ?: continue
            if (AutoLibrary.isPlayableHttpUrl(stream)) out[page] = stream
        }
        return out
    }

    /**
     * Index of the last path segment, kept only when every page with that slug
     * points at the same stream. This covers rows saved with a different city path
     * without ever guessing between two different stations.
     */
    internal fun slugIndex(pages: Map<String, String>): Map<String, String> {
        val seen = HashMap<String, String?>()
        for ((page, stream) in pages) {
            val slug = page.substringAfterLast('/')
            if (slug.isEmpty()) continue
            val known = seen[slug]
            seen[slug] = when {
                known == null && !seen.containsKey(slug) -> stream
                known == stream -> stream
                else -> null
            }
        }
        return seen.filterValues { it != null }.mapValues { it.value!! }
    }

    internal fun lookup(
        normalizedPageUrl: String,
        pages: Map<String, String>,
        slugs: Map<String, String>
    ): String? {
        pages[normalizedPageUrl]?.let { return it }
        val slug = normalizedPageUrl.substringAfterLast('/')
        return slugs[slug]
    }
}
