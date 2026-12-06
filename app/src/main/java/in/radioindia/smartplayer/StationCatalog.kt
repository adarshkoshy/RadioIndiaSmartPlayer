package `in`.radioindia.smartplayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.data.StationEntity
import `in`.radioindia.smartplayer.ui.StudioRadii
import `in`.radioindia.smartplayer.ui.StudioSpacing
import java.net.URI

/**
 * A station in the native catalogue. Station data comes from user-added
 * authorized streams or resolved directory streams.
 */
@Immutable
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

private fun isValidHttpsUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    return try {
        val uri = URI(trimmed)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
        false
    }
}

private fun isValidStreamUrl(raw: String, allowHttp: Boolean): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    return try {
        val uri = URI(trimmed)
        val schemeOk = uri.scheme.equals("https", ignoreCase = true) ||
            (allowHttp && uri.scheme.equals("http", ignoreCase = true))
        schemeOk && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
        false
    }
}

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
            shape = StudioRadii.pillShape,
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

@Composable
private fun StationFormFields(
    stationName: String,
    onStationName: (String) -> Unit,
    nameError: String?,
    streamUrl: String,
    onStreamUrl: (String) -> Unit,
    streamUrlError: String?,
    streamUrlWarning: String? = null,
    artworkUrl: String,
    onArtworkUrl: (String) -> Unit,
    artworkUrlError: String?,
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
        placeholder = { Text("e.g. AIR Rainbow Delhi") },
        isError = nameError != null,
        supportingText = nameError?.let { msg ->
            { Text(text = msg, style = MaterialTheme.typography.bodySmall) }
        },
        singleLine = true,
        shape = StudioRadii.pillShape,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = streamUrl,
        onValueChange = onStreamUrl,
        label = { Text("Stream URL (HTTPS)") },
        placeholder = { Text("https://stream.example.com/live.aac") },
        isError = streamUrlError != null,
        supportingText = {
            Text(
                text = streamUrlError ?: streamUrlWarning
                    ?: "Direct HTTPS audio stream URL (.mp3, .aac, .m3u8)",
                style = MaterialTheme.typography.bodySmall,
                color = if (streamUrlError != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        },
        singleLine = true,
        shape = StudioRadii.pillShape,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = artworkUrl,
        onValueChange = onArtworkUrl,
        label = { Text("Artwork URL (optional HTTPS)") },
        placeholder = { Text("https://example.com/logo.png") },
        isError = artworkUrlError != null,
        supportingText = artworkUrlError?.let { msg ->
            { Text(text = msg, style = MaterialTheme.typography.bodySmall) }
        },
        singleLine = true,
        shape = StudioRadii.pillShape,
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
 * Add Stream form: station name, HTTPS stream URL, optional HTTPS artwork URL,
 * region, language, genre, and a favourite toggle.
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

    val nameValid = stationName.isNotBlank()
    val streamValid = isValidHttpsUrl(streamUrl)
    val nameError = if (!nameValid && streamUrl.isNotBlank()) {
        "Enter a station name."
    } else {
        null
    }
    val streamError = if (streamUrl.isNotBlank() && !streamValid) {
        "Enter a valid https:// stream URL."
    } else {
        null
    }
    val artworkValid = artworkUrl.isBlank() || isValidHttpsUrl(artworkUrl)
    val artworkError = if (artworkUrl.isNotBlank() && !artworkValid) {
        "Artwork URL must use https://."
    } else {
        null
    }
    val formReady = nameValid && streamValid && artworkValid
    val missingHint = when {
        !nameValid && !streamValid -> "Enter a station name and valid HTTPS stream URL to continue."
        !nameValid -> "Enter a station name to continue."
        !streamValid -> "Enter a valid https:// stream URL to continue."
        !artworkValid -> "Fix the artwork URL (must use https://) to continue."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioRadii.cardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Add an authorized stream",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Enter a direct HTTPS stream URL provided by the broadcaster. Saved stations stay in your local database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StationFormFields(
                    stationName = stationName,
                    onStationName = { stationName = it },
                    nameError = nameError,
                    streamUrl = streamUrl,
                    onStreamUrl = { streamUrl = it },
                    streamUrlError = streamError,
                    artworkUrl = artworkUrl,
                    onArtworkUrl = { artworkUrl = it },
                    artworkUrlError = artworkError,
                    region = region,
                    onRegion = { region = it },
                    language = language,
                    onLanguage = { language = it },
                    genre = genre,
                    onGenre = { genre = it }
                )
                Surface(
                    shape = StudioRadii.innerBlockShape,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = StudioSpacing.minTouchTarget)
                            .clip(StudioRadii.innerBlockShape)
                            .toggleable(
                                value = saveToFavorites,
                                role = Role.Checkbox,
                                onValueChange = { saveToFavorites = it }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Checkbox(
                            checked = saveToFavorites,
                            onCheckedChange = null
                        )
                        Text(
                            text = "Pin to favourites",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (missingHint != null) {
                    Text(
                        text = missingHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = formReady,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget),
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
            ) {
                Text("Add and play")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            ) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Station management dialog: edit any field of an existing station, or delete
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

    val allowExistingHttp = station.url.startsWith("http://", ignoreCase = true)
    val nameValid = stationName.isNotBlank()
    val nameError = if (!nameValid) "Station name cannot be blank." else null
    val streamValid = isValidStreamUrl(streamUrl, allowHttp = allowExistingHttp)
    val streamError = when {
        streamUrl.isBlank() -> "Enter a valid stream URL."
        !streamValid -> "Enter a valid https:// stream URL."
        else -> null
    }
    val streamWarning = if (streamValid && !isValidHttpsUrl(streamUrl)) {
        "HTTPS is recommended for reliable playback."
    } else {
        null
    }
    val artworkValid = artworkUrl.isBlank() || isValidHttpsUrl(artworkUrl)
    val artworkError = if (artworkUrl.isNotBlank() && !artworkValid) {
        "Artwork URL must use https://."
    } else {
        null
    }
    val formReady = nameValid && streamValid && artworkValid
    val missingHint = when {
        !nameValid -> "Enter a station name to save changes."
        !streamValid -> "Enter a valid stream URL to save changes."
        !artworkValid -> "Fix the artwork URL (must use https://) to save changes."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = StudioRadii.cardShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Edit station",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StationFormFields(
                    stationName = stationName,
                    onStationName = { stationName = it },
                    nameError = nameError,
                    streamUrl = streamUrl,
                    onStreamUrl = { streamUrl = it },
                    streamUrlError = streamError,
                    streamUrlWarning = streamWarning,
                    artworkUrl = artworkUrl,
                    onArtworkUrl = { artworkUrl = it },
                    artworkUrlError = artworkError,
                    region = region,
                    onRegion = { region = it },
                    language = language,
                    onLanguage = { language = it },
                    genre = genre,
                    onGenre = { genre = it }
                )
                Text(
                    text = "Favourite status and listening history stay attached. Changing the stream URL moves the station to the new address.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (missingHint != null) {
                    Text(
                        text = missingHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = StudioSpacing.minTouchTarget)
                ) {
                    Text(
                        text = "Delete this station",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = formReady,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget),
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
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
            ) {
                Text("Cancel")
            }
        }
    )
}
