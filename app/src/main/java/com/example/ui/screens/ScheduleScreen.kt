package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.data.model.UiState
import com.example.data.remote.AiringEntry
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.theme.AnifamCyan
import com.example.ui.viewmodel.ScheduleViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** Weekday labels indexed by the panel airDay convention: 0 = Sunday .. 6 = Saturday. */
private val SCHEDULE_DAY_SHORT: List<String> =
    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val SCHEDULE_DAY_FULL: List<String> = listOf(
    "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
)

/** Today's index in the 0 = Sunday .. 6 = Saturday convention. */
private fun todayScheduleIndex(): Int =
    Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1

/**
 * Schedule screen with two tabs:
 * - **Live** (default): the real-world airing schedule for today and the
 *   next 6 days, fetched live from AniList — no manual data entry.
 * - **Catalog**: the weekly simulcast schedule of this app's own catalog,
 *   driven by the airDay/airTime set in the admin panel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    onAnimeClick: (String) -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Live, 1 = Catalog

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, tint = AnifamCyan)
                        Text("Schedule")
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Live") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AnifamCyan,
                        selectedLabelColor = Color(0xFF04131B)
                    )
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Catalog") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AnifamCyan,
                        selectedLabelColor = Color(0xFF04131B)
                    )
                )
            }

            if (tab == 0) {
                LiveScheduleContent(viewModel = viewModel)
            } else {
                CatalogScheduleContent(viewModel = viewModel, onAnimeClick = onAnimeClick)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Live tab (AniList)
// ---------------------------------------------------------------------------

/** Label for the live day strip: "Today" for offset 0, else e.g. "Fri 5". */
private fun liveDayLabel(dayOffset: Int): String {
    if (dayOffset == 0) return "Today"
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, dayOffset)
    val weekday = SCHEDULE_DAY_SHORT[cal.get(Calendar.DAY_OF_WEEK) - 1]
    return "$weekday ${cal.get(Calendar.DAY_OF_MONTH)}"
}

private fun countdownLabel(airingAtSec: Long, nowSec: Long): String {
    val diffSec = airingAtSec - nowSec
    if (diffSec <= 0) return "Aired"
    val totalMinutes = diffSec / 60
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val minutes = totalMinutes % 60
    return when {
        days > 0 -> "in ${days}d ${hours}h"
        hours > 0 -> "in ${hours}h ${minutes}m"
        minutes > 0 -> "in ${minutes}m"
        else -> "in <1m"
    }
}

@Composable
private fun LiveScheduleContent(viewModel: ScheduleViewModel) {
    val state by viewModel.liveState.collectAsStateWithLifecycle()
    var selectedOffset by remember { mutableIntStateOf(viewModel.liveDayOffset) }

    // Tick every 30 s so countdowns and the Aired state stay honest.
    var nowSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowSec = System.currentTimeMillis() / 1000L
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items((0..6).toList()) { offset ->
                FilterChip(
                    selected = selectedOffset == offset,
                    onClick = {
                        selectedOffset = offset
                        viewModel.selectLiveDay(offset)
                    },
                    label = { Text(liveDayLabel(offset)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AnifamCyan,
                        selectedLabelColor = Color(0xFF04131B)
                    )
                )
            }
        }

        when (val current = state) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AnifamCyan)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamEmptyState(
                        title = "Could not load the live schedule",
                        subtitle = current.message,
                        actionLabel = "Retry",
                        onActionClick = { viewModel.retryLive() }
                    )
                }
            }

            is UiState.Success -> {
                if (current.data.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnifamEmptyState(
                            title = "No anime airing on this day",
                            subtitle = "AniList has no scheduled episodes for the selected day."
                        )
                    }
                } else {
                    val timeFormat = remember {
                        SimpleDateFormat("h:mm a", Locale.getDefault())
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            current.data,
                            key = { "${it.mediaId}_${it.episode}_${it.airingAt}" }
                        ) { entry ->
                            LiveAiringRow(
                                entry = entry,
                                airTimeText = timeFormat.format(Date(entry.airingAt * 1000L)),
                                stateText = countdownLabel(entry.airingAt, nowSec)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveAiringRow(
    entry: AiringEntry,
    airTimeText: String,
    stateText: String
) {
    val aired = stateText == "Aired"
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            AnifamAsyncImage(
                url = entry.coverUrl.orEmpty(),
                contentDescription = "${entry.title} poster",
                modifier = Modifier
                    .size(width = 46.dp, height = 62.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val meta = buildList {
                    add("EP ${entry.episode}")
                    add(airTimeText)
                    entry.format?.takeIf { it.isNotBlank() }?.let { add(it) }
                }.joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stateText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = if (aired) MaterialTheme.colorScheme.onSurfaceVariant else AnifamCyan,
                maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Catalog tab (existing panel-driven weekly schedule, unchanged behaviour)
// ---------------------------------------------------------------------------

@Composable
private fun CatalogScheduleContent(
    viewModel: ScheduleViewModel,
    onAnimeClick: (String) -> Unit
) {
    val state by viewModel.scheduleState.collectAsStateWithLifecycle()
    var selectedDay by remember { mutableIntStateOf(todayScheduleIndex()) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SCHEDULE_DAY_SHORT.indices.toList()) { day ->
                FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = { Text(SCHEDULE_DAY_SHORT[day]) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AnifamCyan,
                        selectedLabelColor = Color(0xFF04131B)
                    )
                )
            }
        }

        when (val current = state) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AnifamCyan)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamEmptyState(
                        title = "Could not load the schedule",
                        subtitle = current.message
                    )
                }
            }

            is UiState.Success -> {
                val dayAnime = current.data
                    .filter { it.airDay == selectedDay }
                    .sortedWith(
                        compareBy<Anime> { it.airTime }.thenBy { it.title.lowercase() }
                    )
                if (dayAnime.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnifamEmptyState(
                            title = "Nothing airing on ${SCHEDULE_DAY_FULL[selectedDay]}",
                            subtitle = "Ongoing anime with this air day will appear here."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(dayAnime, key = { it.id }) { anime ->
                            ScheduleAnimeRow(
                                anime = anime,
                                onClick = { onAnimeClick(anime.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleAnimeRow(
    anime: Anime,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            AnifamAsyncImage(
                url = anime.posterUrl,
                contentDescription = "${anime.title} poster",
                modifier = Modifier
                    .size(width = 46.dp, height = 62.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val meta = buildList {
                    if (anime.airTime.isNotBlank()) add(anime.airTime)
                    add(
                        if (anime.episodeCount == 1L) "1 episode"
                        else "${anime.episodeCount} episodes"
                    )
                }.joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
