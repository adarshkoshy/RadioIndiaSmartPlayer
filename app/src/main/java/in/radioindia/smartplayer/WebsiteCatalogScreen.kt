package `in`.radioindia.smartplayer

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import `in`.radioindia.smartplayer.ui.LocalReducedMotion
import `in`.radioindia.smartplayer.ui.StudioIcons
import `in`.radioindia.smartplayer.ui.StudioRadii
import `in`.radioindia.smartplayer.ui.StudioSpacing
import `in`.radioindia.smartplayer.ui.pressScale
import `in`.radioindia.smartplayer.ui.studioAnimateContentSize
import `in`.radioindia.smartplayer.ui.studioImageOutlineColor
import `in`.radioindia.smartplayer.ui.withTabularNumerals

/**
 * Native directory grid rendered from headless [WebCatalog] extraction.
 * Displays stations across enabled directories (RadioIndia.in, RadiosIndia.com,
 * OnlineRadioFM.in, and custom HTTPS sources) with live source filter chips
 * and tabular counts.
 */
@Composable
fun WebsiteCatalogScreen(
    modifier: Modifier,
    sourceLabel: String,
    pageTitle: String,
    stations: List<WebStation>,
    loading: Boolean,
    resolvingStation: WebStation?,
    statusMessage: String,
    query: String,
    onQuery: (String) -> Unit,
    onRefresh: () -> Unit,
    onPlay: (WebStation) -> Unit,
    onSaveFavorite: (WebStation) -> Unit = {},
    favoriteUrls: Set<String> = emptySet(),
    onBack: (() -> Unit)? = null,
    sources: List<WebSource> = SourceRegistry.DEFAULT_SOURCES,
    selectedSourceFilter: String = "",
    onSelectSourceFilter: (String) -> Unit = {}
) {
    val sourceCounts = remember(stations) {
        stations.groupingBy { it.sourceId }.eachCount()
    }
    val filterSourceIds = remember(sources, stations) {
        (sources.filter { it.enabled }.map { it.id } + stations.map { it.sourceId }).distinct()
    }
    val visible = remember(stations, query, selectedSourceFilter) {
        val trimmedQuery = query.trim()
        stations.filter { station ->
            (selectedSourceFilter.isBlank() || station.sourceId == selectedSourceFilter) &&
                (trimmedQuery.isBlank() || station.title.contains(trimmedQuery, ignoreCase = true))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = StudioSpacing.screenHorizontal)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = StudioIcons.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sourceLabel.ifBlank { "Radio directories" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pageTitle.ifBlank { "Live stations" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = StudioRadii.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = visible.size.toString(),
                    style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(StudioSpacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = StudioIcons.Refresh,
                    contentDescription = "Reload the station list"
                )
            }
        }

        // Non-jumping progress track reserves 3.dp height whether loading or idle.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .height(3.dp)
        ) {
            if (loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Filter stations") },
            placeholder = { Text("e.g. Mirchi or AIR") },
            leadingIcon = { Icon(StudioIcons.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQuery("") },
                        modifier = Modifier.size(StudioSpacing.minTouchTarget)
                    ) {
                        Icon(StudioIcons.Close, contentDescription = "Clear filter")
                    }
                }
            },
            shape = StudioRadii.cardShape,
            singleLine = true
        )

        if (filterSourceIds.size > 1 || stations.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "filter_all", contentType = "source_filter_chip") {
                    FilterChip(
                        selected = selectedSourceFilter.isBlank(),
                        onClick = { onSelectSourceFilter("") },
                        modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget),
                        label = {
                            Text(
                                text = "All (${stations.size})",
                                style = MaterialTheme.typography.labelLarge.withTabularNumerals()
                            )
                        }
                    )
                }
                items(
                    items = filterSourceIds,
                    key = { "source_$it" },
                    contentType = { "source_filter_chip" }
                ) { sourceId ->
                    val count = sourceCounts[sourceId] ?: 0
                    val label = SourceRegistry.displayLabel(sourceId, sources)
                    FilterChip(
                        selected = selectedSourceFilter == sourceId,
                        onClick = {
                            onSelectSourceFilter(if (selectedSourceFilter == sourceId) "" else sourceId)
                        },
                        modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget),
                        label = {
                            Text(
                                text = "$label ($count)",
                                style = MaterialTheme.typography.labelLarge.withTabularNumerals()
                            )
                        }
                    )
                }
            }
        }

        if (statusMessage.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = StudioRadii.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .studioAnimateContentSize()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when {
            !loading && stations.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp)
                            .widthIn(max = StudioSpacing.maxReadableWidth)
                    ) {
                        Surface(
                            shape = StudioRadii.thumbnailShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = StudioIcons.PublicOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "No stations loaded",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = statusMessage.ifBlank {
                                "Could not read stations from this directory right now. Check your connection and try again."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRefresh,
                            modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                        ) {
                            Icon(
                                imageVector = StudioIcons.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }

            !loading && visible.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp)
                            .widthIn(max = StudioSpacing.maxReadableWidth)
                    ) {
                        Surface(
                            shape = StudioRadii.thumbnailShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = StudioIcons.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "No matching stations",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Try a different station name or clear the active filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        FilledTonalButton(
                            onClick = {
                                onQuery("")
                                onSelectSourceFilter("")
                            },
                            modifier = Modifier.heightIn(min = StudioSpacing.minTouchTarget)
                        ) {
                            Text("Clear filters")
                        }
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = visible,
                        key = { "${it.sourceId}:${it.pageUrl}" },
                        contentType = { "web_station_card" }
                    ) { station ->
                        StationGridCard(
                            station = station,
                            sourceBadgeLabel = SourceRegistry.displayLabel(station.sourceId, sources),
                            resolving = resolvingStation?.pageUrl == station.pageUrl,
                            onPlay = { onPlay(station) },
                            isFavorite = station.pageUrl in favoriteUrls,
                            onSaveFavorite = { onSaveFavorite(station) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StationGridCard(
    station: WebStation,
    sourceBadgeLabel: String,
    resolving: Boolean,
    onPlay: () -> Unit,
    isFavorite: Boolean,
    onSaveFavorite: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val imageOutline = studioImageOutlineColor()

    Surface(
        shape = StudioRadii.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .pressScale(interactionSource, enabled = true)
            .clip(StudioRadii.cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClickLabel = "Play ${station.title}",
                onClick = onPlay
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(StudioRadii.thumbnailShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                val targetPx = with(density) { maxWidth.roundToPx().coerceAtLeast(128) }
                val request = remember(station.artworkUrl, targetPx, reducedMotion, context) {
                    if (station.artworkUrl.isBlank()) null
                    else ImageRequest.Builder(context)
                        .data(station.artworkUrl)
                        .size(targetPx)
                        .crossfade(!reducedMotion)
                        .build()
                }
                var imageLoaded by remember(request) { mutableStateOf(false) }
                if (!imageLoaded) {
                    Icon(
                        imageVector = StudioIcons.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                }
                if (request != null) {
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onState = { state ->
                            imageLoaded = state is AsyncImagePainter.State.Success
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .border(1.dp, imageOutline, StudioRadii.thumbnailShape)
                    )
                }
                if (resolving) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp
                        )
                    }
                }
            }

            Surface(
                shape = StudioRadii.pillShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = sourceBadgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Text(
                text = station.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onSaveFavorite,
                    modifier = Modifier.size(StudioSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = if (isFavorite) StudioIcons.Star else StudioIcons.StarBorder,
                        contentDescription = if (isFavorite) {
                            "Remove ${station.title} from favourites"
                        } else {
                            "Save ${station.title} to favourites"
                        },
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = StudioIcons.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
