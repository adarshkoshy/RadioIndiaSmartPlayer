package `in`.radioindia.smartplayer

import android.content.SharedPreferences
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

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

    fun load(prefs: SharedPreferences, builtIns: List<WebSource>): List<WebSource> {
        val saved = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrNull()
            ?: return builtIns
        if (saved.length() == 0) return builtIns
        val byId = (0 until saved.length()).mapNotNull { i ->
            val item = saved.optJSONObject(i) ?: return@mapNotNull null
            val id = item.optString("id")
            val home = item.optString("home")
            val label = item.optString("label")
            val uri = Uri.parse(home)
            if (id.isBlank() || label.isBlank() || uri.scheme != "https" || uri.host.isNullOrBlank()) {
                return@mapNotNull null
            }
            val hosts = item.optJSONArray("hosts")?.let { a ->
                (0 until a.length()).map { a.optString(it).lowercase() }.filter { it.isNotBlank() }
            }.orEmpty().ifEmpty { listOf(uri.host!!.lowercase()) }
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
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    fun addHttpsSource(sources: List<WebSource>, label: String, rawUrl: String): List<WebSource>? {
        val uri = Uri.parse(rawUrl.trim())
        val host = uri.host?.lowercase() ?: return null
        if (uri.scheme != "https" || host.isBlank() || uri.userInfo != null) return null
        val cleanUrl = "https://$host" + (uri.path?.takeIf { it != "/" }.orEmpty())
        if (sources.any { source -> source.hosts.any { it.equals(host, true) } }) return null
        val id = "custom_" + host.replace(Regex("[^a-z0-9]+"), "_")
        if (sources.any { it.id == id }) return null
        return sources + WebSource(id, label.trim().ifBlank { host }, cleanUrl, listOf(host), true, true)
    }
}
