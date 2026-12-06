package `in`.radioindia.smartplayer

import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

@Immutable
data class WebSource(
    val id: String,
    val label: String,
    val home: String,
    val hosts: List<String>,
    val enabled: Boolean = true,
    val custom: Boolean = false
)

object SourceRegistry {
    private const val KEY = "directory_sources_v1"

    val DEFAULT_SOURCES: List<WebSource> = listOf(
        WebSource("radioindia", "RadioIndia.in", "https://www.radioindia.in", listOf("www.radioindia.in", "radioindia.in")),
        WebSource("radiosindia", "RadiosIndia.com", "https://radiosindia.com", listOf("radiosindia.com", "www.radiosindia.com")),
        WebSource("onlineradiofm", "OnlineRadioFM.in", "https://onlineradiofm.in/stations", listOf("onlineradiofm.in", "www.onlineradiofm.in"))
    )

    fun load(prefs: SharedPreferences, builtIns: List<WebSource> = DEFAULT_SOURCES): List<WebSource> {
        val saved = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrNull()
            ?: return builtIns
        if (saved.length() == 0) return builtIns
        val byId = (0 until saved.length()).mapNotNull { i ->
            val item = saved.optJSONObject(i) ?: return@mapNotNull null
            val id = item.optString("id")
            val home = item.optString("home")
            val label = item.optString("label")
            val uri = parseHttpsUri(home) ?: return@mapNotNull null
            val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (id.isBlank() || label.isBlank()) return@mapNotNull null
            val hosts = item.optJSONArray("hosts")?.let { a ->
                (0 until a.length()).map { a.optString(it).lowercase() }.filter { it.isNotBlank() }
            }.orEmpty().ifEmpty { listOf(host) }
            WebSource(id, label, home, hosts, item.optBoolean("enabled", true), item.optBoolean("custom", false))
        }.associateBy { it.id }
        return builtIns.map { source ->
            byId[source.id]?.copy(custom = false, home = source.home, hosts = source.hosts)
                ?: source
        } + byId.values.filter { it.custom && builtIns.none { base -> base.id == it.id } }
    }

    fun save(prefs: SharedPreferences, sources: List<WebSource>) {
        val array = JSONArray()
        sources.forEach { source ->
            array.put(JSONObject()
                .put("id", source.id)
                .put("label", source.label)
                .put("home", source.home)
                .put("enabled", source.enabled)
                .put("custom", source.custom)
                .put("hosts", JSONArray(source.hosts)))
        }
        prefs.edit { putString(KEY, array.toString()) }
    }

    fun addHttpsSource(sources: List<WebSource>, label: String, rawUrl: String): List<WebSource>? {
        val uri = parseHttpsUri(rawUrl.trim()) ?: return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        if (uri.userInfo != null) return null
        val cleanPath = uri.path?.takeIf { it.isNotBlank() && it != "/" }.orEmpty()
        val cleanUrl = "https://$host$cleanPath"
        if (sources.any { source -> source.hosts.any { it.equals(host, true) } }) return null
        val id = "custom_" + host.replace(Regex("[^a-z0-9]+"), "_")
        if (sources.any { it.id == id }) return null
        return sources + WebSource(id, label.trim().ifBlank { host }, cleanUrl, listOf(host), true, true)
    }

    fun regionUrlFor(source: WebSource, regionPath: String): String {
        val normalizedPath = regionPath.trim().trimEnd('/').ifEmpty { "/" }
        val path = if (normalizedPath.startsWith("/")) normalizedPath else "/$normalizedPath"
        return when {
            source.id == "onlineradiofm" -> when (path) {
                "/" -> "https://onlineradiofm.in/stations"
                "/radio/national-capital-territory-of-delhi", "/radio/delhi" -> "https://onlineradiofm.in/delhi"
                "/radio/odisha" -> "https://onlineradiofm.in/odisha-orissa"
                else -> {
                    val slug = path.removePrefix("/radio/").trim('/')
                    if (slug.isBlank()) "https://onlineradiofm.in/stations"
                    else "https://onlineradiofm.in/$slug"
                }
            }
            source.id == "radiosindia" -> {
                if (path == "/") return source.home.trimEnd('/') + "/"
                val page = when (path) {
                    "/radio/kerala" -> "malayalamradio.html"
                    "/radio/tamil-nadu" -> "tamilradio.html"
                    "/radio/karnataka" -> "kannadaradio.html"
                    "/radio/andhra-pradesh", "/radio/telangana" -> "teluguradio.html"
                    "/radio/punjab" -> "punjabiradio.html"
                    "/radio/gujarat" -> "gujaratiradio.html"
                    "/radio/maharashtra" -> "marathiradio.html"
                    "/radio/west-bengal" -> "banglaradio.html"
                    "/radio/delhi", "/radio/national-capital-territory-of-delhi",
                    "/radio/rajasthan", "/radio/uttar-pradesh" -> "hindiradio.html"
                    else -> ""
                }
                if (page.isBlank()) source.home else source.home.trimEnd('/') + "/" + page
            }
            source.custom -> source.home
            else -> source.home.trimEnd('/') + path
        }
    }

    fun displayLabel(sourceId: String, sources: List<WebSource> = DEFAULT_SOURCES): String {
        sources.firstOrNull { it.id == sourceId }?.label?.takeIf { it.isNotBlank() }?.let { return it }
        return when (sourceId) {
            "radioindia" -> "RadioIndia.in"
            "radiosindia" -> "RadiosIndia.com"
            "onlineradiofm" -> "OnlineRadioFM.in"
            else -> sourceId
        }
    }

    private fun parseHttpsUri(raw: String): URI? = try {
        val uri = URI(raw)
        if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) uri else null
    } catch (_: Exception) {
        null
    }
}
