package `in`.radioindia.smartplayer

import androidx.core.net.toUri
import `in`.radioindia.smartplayer.data.StationEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * v2.5 station management: JSON import/export for the native station catalogue.
 *
 * The payload contains only station metadata (title, stream URL, artwork URL,
 * favourite flag, region, language, genre). Listening history (lastPlayedAt)
 * is device-local and never leaves the database, so an import never distorts
 * the receiving device's Discover ordering.
 */
object StationTransfer {

    private const val FORMAT = "radioindia-stations"
    private const val FORMAT_VERSION = 2

    /** A station parsed from an import payload. */
    data class ImportedStation(
        val title: String,
        val url: String,
        val artworkUrl: String,
        val isFavorite: Boolean,
        val region: String,
        val language: String,
        val genre: String
    )

    /** Outcome of parsing an import file: valid stations plus what was skipped. */
    data class ImportResult(
        val stations: List<ImportedStation>,
        val skipped: Int,
        val error: String?
    )

    /** Serializes the whole catalogue for export. */
    fun buildExportPayload(entities: List<StationEntity>): String {
        val stations = JSONArray()
        entities.forEach { entity ->
            stations.put(
                JSONObject()
                    .put("title", entity.title)
                    .put("url", entity.url)
                    .put("artworkUrl", entity.artworkUrl)
                    .put("isFavorite", entity.isFavorite)
                    .put("region", entity.region)
                    .put("language", entity.language)
                    .put("genre", entity.genre)
            )
        }
        return JSONObject()
            .put("app", "in.radioindia.smartplayer")
            .put("format", FORMAT)
            .put("version", FORMAT_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("stationCount", entities.size)
            .put("stations", stations)
            .toString(2)
    }

    /**
     * Parses an imported payload. Non-HTTPS or malformed entries are counted
     * in [skipped] rather than failing the whole import, so one bad row does
     * not block the rest of the file.
     */
    fun parseImportPayload(text: String): ImportResult {
        return try {
            val root = JSONObject(text.trim())
            if (root.optString("format") != FORMAT) {
                return ImportResult(emptyList(), 0, "Not a Radio India station export file.")
            }
            val array = root.optJSONArray("stations") ?: JSONArray()
            val valid = mutableListOf<ImportedStation>()
            var skipped = 0
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: run { skipped++; continue }
                val title = item.optString("title", "").trim()
                val url = item.optString("url", "").trim()
                if (title.isEmpty() || !isHttpsUrl(url)) {
                    skipped++
                    continue
                }
                valid.add(
                    ImportedStation(
                        title = title,
                        url = url,
                        artworkUrl = item.optString("artworkUrl", "").trim().takeIf { isHttpsUrl(it) }.orEmpty(),
                        isFavorite = item.optBoolean("isFavorite", false),
                        region = item.optString("region", "").trim(),
                        language = item.optString("language", "").trim(),
                        genre = item.optString("genre", "").trim()
                    )
                )
            }
            ImportResult(valid, skipped, null)
        } catch (_: org.json.JSONException) {
            ImportResult(emptyList(), 0, "The file is not valid station JSON.")
        } catch (_: Exception) {
            ImportResult(emptyList(), 0, "The file could not be read.")
        }
    }

    private fun isHttpsUrl(value: String): Boolean {
        val uri = value.toUri()
        return uri.scheme == "https" && !uri.host.isNullOrBlank()
    }
}
