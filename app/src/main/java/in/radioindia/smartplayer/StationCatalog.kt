package `in`.radioindia.smartplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.data.StationEntity

/**
 * A station in the native catalogue. Station data comes only from user-added
 * authorized streams (or a future authorized catalogue feed); RadioIndia.in
 * itself remains embedded through the WebView and is never scraped.
 */
data class NativeStreamStation(
    val title: String,
    val url: String,
    val artworkUrl: String = "",
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val region: String = "",
    val language: String = "",
    val genre: String = ""
)

/** Maps a database row onto the in-app station model. */
fun StationEntity.toStation(): NativeStreamStation = NativeStreamStation(
    title = title,
    url = url,
    artworkUrl = artworkUrl,
    isFavorite = isFavorite,
    lastPlayedAt = lastPlayedAt,
    region = region,
    language = language,
    genre = genre
)

/** Region options for the station forms and Discover filters. */
val stationRegions = listOf(
    "All India", "Andhra Pradesh", "Assam", "Bihar", "Delhi", "Goa", "Gujarat",
    "Haryana", "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala",
    "Madhya Pradesh", "Maharashtra", "Odisha", "Punjab", "Rajasthan",
    "Tamil Nadu", "Telangana", "Uttar Pradesh", "Uttarakhand", "West Bengal"
)

/** Language options for the station forms and Discover filters. */
val stationLanguages = listOf(
    "Assamese", "Bengali", "Bhojpuri", "English", "Garhwali", "Gujarati",
    "Haryanvi", "Hindi", "Kannada", "Konkani", "Kumaoni", "Maithili",
    "Malayalam", "Marathi", "Odia", "Other", "Pahari", "Punjabi",
    "Rajasthani", "Santali", "Tamil", "Telugu", "Urdu"
)

/** Genre options for the station forms and Discover filters. */
val stationGenres = listOf(
    "Bollywood", "Classical", "Devotional", "Folk", "Music", "News", "Other",
    "Pop", "Rock", "Sports", "Talk", "Youth"
)

/** Read-only dropdown used for region, language and genre selection in forms. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    fieldLabel: String,
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.ifBlank { "Not set" },
            onValueChange = {},
            readOnly = true,
            label = { Text(fieldLabel) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Not set") },
                onClick = {
                    onSelected("")
                    expanded = false
                }
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * The name, stream URL, artwork URL and tag fields shared by the Add Stream
 * and Edit Station dialogs, so both forms stay identical in shape.
 */
@Composable
private fun StationFormFields(
    stationName: String,
    onStationName: (String) -> Unit,
    streamUrl: String,
    onStreamUrl: (String) -> Unit,
    artworkUrl: String,
    onArtworkUrl: (String) -> Unit,
    region: String,
    onRegion: (String) -> Unit,
    language: String,
    onLanguage: (String) -> Unit,
    genre: String,
    onGenre: (String) -> Unit
) {
    OutlinedTextField(
        value = stationName,
        onValueChange = onStationName,
        label = { Text("Station name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = streamUrl,
        onValueChange = onStreamUrl,
        label = { Text("Stream URL (HTTPS)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = artworkUrl,
        onValueChange = onArtworkUrl,
        label = { Text("Artwork URL (optional HTTPS)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    DropdownSelector(
        fieldLabel = "Region",
        options = stationRegions,
        selected = region,
        onSelected = onRegion
    )
    DropdownSelector(
        fieldLabel = "Language",
        options = stationLanguages,
        selected = language,
        onSelected = onLanguage
    )
    DropdownSelector(
        fieldLabel = "Genre",
        options = stationGenres,
        selected = genre,
        onSelected = onGenre
    )
}

/**
 * v2.4 Add Stream form: station name, stream URL, artwork URL, region,
 * language, genre and a favourite option.
 */
@Composable
fun AddStationDialog(
    onDismiss: () -> Unit,
    onAdd: (
        title: String,
        streamUrl: String,
        artworkUrl: String,
        region: String,
        language: String,
        genre: String,
        favorite: Boolean
    ) -> Unit
) {
    var stationName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var artworkUrl by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var saveToFavorites by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add an authorized stream") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Enter a direct stream URL provided by the broadcaster or otherwise " +
                        "explicitly permitted for use. The app does not extract streams " +
                        "from RadioIndia.in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StationFormFields(
                    stationName = stationName, onStationName = { stationName = it },
                    streamUrl = streamUrl, onStreamUrl = { streamUrl = it },
                    artworkUrl = artworkUrl, onArtworkUrl = { artworkUrl = it },
                    region = region, onRegion = { region = it },
                    language = language, onLanguage = { language = it },
                    genre = genre, onGenre = { genre = it }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = saveToFavorites,
                        onCheckedChange = { saveToFavorites = it }
                    )
                    Text(
                        "Save to native favourites",
                        modifier = Modifier
                            .clickable { saveToFavorites = !saveToFavorites }
                            .padding(end = 8.dp)
                    )
                }
                Text(
                    "The station is stored in your local database only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = stationName.isNotBlank() && streamUrl.isNotBlank(),
                onClick = {
                    onAdd(
                        stationName.trim(),
                        streamUrl.trim(),
                        artworkUrl.trim(),
                        region,
                        language,
                        genre,
                        saveToFavorites
                    )
                    onDismiss()
                }
            ) { Text("Add and play") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * v2.5 station management: edit any field of an existing station, or delete
 * it from the database entirely (favourite flag and history included).
 */
@Composable
fun EditStationDialog(
    station: NativeStreamStation,
    onDismiss: () -> Unit,
    onSave: (updated: NativeStreamStation) -> Unit,
    onDelete: () -> Unit
) {
    var stationName by remember(station) { mutableStateOf(station.title) }
    var streamUrl by remember(station) { mutableStateOf(station.url) }
    var artworkUrl by remember(station) { mutableStateOf(station.artworkUrl) }
    var region by remember(station) { mutableStateOf(station.region) }
    var language by remember(station) { mutableStateOf(station.language) }
    var genre by remember(station) { mutableStateOf(station.genre) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit station") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StationFormFields(
                    stationName = stationName, onStationName = { stationName = it },
                    streamUrl = streamUrl, onStreamUrl = { streamUrl = it },
                    artworkUrl = artworkUrl, onArtworkUrl = { artworkUrl = it },
                    region = region, onRegion = { region = it },
                    language = language, onLanguage = { language = it },
                    genre = genre, onGenre = { genre = it }
                )
                Text(
                    "The favourite flag and listening history of this station are kept. " +
                        "Changing the stream URL moves the station; the old entry is removed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Delete this station", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = stationName.isNotBlank() && streamUrl.isNotBlank(),
                onClick = {
                    onSave(
                        station.copy(
                            title = stationName.trim(),
                            url = streamUrl.trim(),
                            artworkUrl = artworkUrl.trim(),
                            region = region,
                            language = language,
                            genre = genre
                        )
                    )
                    onDismiss()
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
