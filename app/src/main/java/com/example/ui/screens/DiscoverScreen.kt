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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.data.model.UiState
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.KaiRoxPosterCard
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.DiscoverSort
import com.example.ui.viewmodel.SearchData
import com.example.ui.viewmodel.SearchViewModel
import java.util.Locale

/**
 * Discover (1.7.0 rebuild, spec §3): title search with live suggestions,
 * trending searches, persisted search history (clearable), an A–Z
 * directory row, and filters that run on the real catalog — genre,
 * status (ongoing/completed), format type, minimum rating, release
 * year — plus result sorting.
 */
@Composable
fun DiscoverScreen(
    viewModel: SearchViewModel,
    onAnimeClick: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var filtersOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            Text(
                text = "Discover",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.updateQuery(it) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search anime…") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search")
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KairoxAccent,
                    cursorColor = KairoxAccent
                )
            )
            IconButton(onClick = { filtersOpen = !filtersOpen }) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Filters",
                    tint = if (filtersOpen) KairoxAccent else MaterialTheme.colorScheme.onBackground
                )
            }
        }

        when (val current = state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }

            is UiState.Error -> {
                // The catalog flow is a live listener and recovers on its
                // own when the connection returns, so this state carries
                // no retry button (a no-op button would be a dead control).
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AnifamEmptyState(
                        title = "Couldn't load the catalog",
                        subtitle = current.message
                    )
                }
            }

            is UiState.Success -> {
                DiscoverContent(
                    data = current.data,
                    query = query,
                    filtersOpen = filtersOpen,
                    viewModel = viewModel,
                    onAnimeClick = onAnimeClick
                )
            }
        }
    }
}

@Composable
private fun DiscoverContent(
    data: SearchData,
    query: String,
    filtersOpen: Boolean,
    viewModel: SearchViewModel,
    onAnimeClick: (String) -> Unit
) {
    val hasActiveFilters = data.selectedGenreName != null || data.selectedStatus != null ||
        data.selectedType != null || data.minRating > 0.0 || data.selectedYear != null ||
        data.selectedLetter != null
    val browsing = query.isBlank() && !hasActiveFilters && !filtersOpen

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (filtersOpen) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                FilterPanel(data = data, viewModel = viewModel)
            }
        }

        // A–Z directory row (always available).
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    text = "A–Z Directory",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(('A'..'Z').toList(), key = { it }) { letter ->
                        FilterChip(
                            selected = data.selectedLetter == letter,
                            onClick = { viewModel.selectLetter(letter) },
                            label = { Text(letter.toString()) },
                            colors = chipColors()
                        )
                    }
                }
            }
        }

        if (query.isNotBlank() && data.suggestions.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    data.suggestions.forEach { anime ->
                        SuggestionRow(
                            anime = anime,
                            onClick = {
                                viewModel.submitQuery(anime.title)
                                onAnimeClick(anime.id)
                            }
                        )
                    }
                }
            }
        }

        if (browsing) {
            if (data.recentSearches.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Recent Searches",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            TextButton(onClick = { viewModel.clearRecentSearches() }) {
                                Text("Clear", color = KairoxAccent)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(data.recentSearches, key = { it }) { term ->
                                Surface(
                                    onClick = { viewModel.submitQuery(term) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = term,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (data.trendingTitles.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.TrendingUp,
                                contentDescription = null,
                                tint = KairoxAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Trending Searches",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(data.trendingTitles, key = { it.id }) { anime ->
                                Surface(
                                    onClick = { viewModel.submitQuery(anime.title) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = anime.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Browse the catalog — ${data.totalCatalogSize} titles",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${data.results.size} result${if (data.results.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (hasActiveFilters) {
                        TextButton(onClick = { viewModel.clearFilters() }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = KairoxAccent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear filters", color = KairoxAccent)
                        }
                    }
                }
            }
        }

        if (data.results.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AnifamEmptyState(
                    title = "No results found",
                    subtitle = if (query.isNotBlank()) {
                        "Nothing matches \"$query\" with the current filters. Try a different title or clear the filters."
                    } else {
                        "Nothing matches the current filters. Try clearing them to browse the whole catalog."
                    },
                    actionLabel = if (hasActiveFilters) "Clear filters" else null,
                    onActionClick = if (hasActiveFilters) {
                        { viewModel.clearFilters() }
                    } else {
                        null
                    }
                )
            }
        } else {
            items(data.results, key = { it.id }) { anime ->
                KaiRoxPosterCard(
                    anime = anime,
                    onClick = { onAnimeClick(anime.id) },
                    width = Dp.Unspecified
                )
            }
        }
    }
}

@Composable
private fun FilterPanel(data: SearchData, viewModel: SearchViewModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilterRow(label = "Genre") {
            items(data.genres, key = { it.id }) { genre ->
                FilterChip(
                    selected = data.selectedGenreName == genre.name,
                    onClick = { viewModel.selectGenreFilter(genre.name) },
                    label = { Text(genre.name) },
                    colors = chipColors()
                )
            }
        }
        FilterRow(label = "Status") {
            items(listOf("ongoing" to "Ongoing", "completed" to "Completed")) { (value, label) ->
                FilterChip(
                    selected = data.selectedStatus == value,
                    onClick = { viewModel.selectStatusFilter(value) },
                    label = { Text(label) },
                    colors = chipColors()
                )
            }
        }
        if (data.availableTypes.isNotEmpty()) {
            FilterRow(label = "Format") {
                items(data.availableTypes, key = { it }) { type ->
                    FilterChip(
                        selected = data.selectedType == type,
                        onClick = { viewModel.selectTypeFilter(type) },
                        label = { Text(type.uppercase(Locale.US)) },
                        colors = chipColors()
                    )
                }
            }
        }
        FilterRow(label = "Rating") {
            items(listOf(7.0 to "7.0+", 8.0 to "8.0+", 9.0 to "9.0+")) { (value, label) ->
                FilterChip(
                    selected = data.minRating == value,
                    onClick = { viewModel.selectMinRating(value) },
                    label = { Text(label) },
                    colors = chipColors()
                )
            }
        }
        if (data.availableYears.isNotEmpty()) {
            FilterRow(label = "Year") {
                items(data.availableYears.take(20), key = { it }) { year ->
                    FilterChip(
                        selected = data.selectedYear == year,
                        onClick = { viewModel.selectYearFilter(year) },
                        label = { Text(year.toString()) },
                        colors = chipColors()
                    )
                }
            }
        }
        FilterRow(label = "Sort by") {
            items(DiscoverSort.entries, key = { it.name }) { sort ->
                FilterChip(
                    selected = data.sort == sort,
                    onClick = { viewModel.selectSort(sort) },
                    label = { Text(sort.label) },
                    colors = chipColors()
                )
            }
        }
    }
}

@Composable
private fun FilterRow(
    label: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun SuggestionRow(anime: Anime, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 56.dp)
        ) {
            AnifamAsyncImage(
                url = anime.posterUrl,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = anime.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildString {
                if (anime.releaseYear > 0L) append(anime.releaseYear)
                if (anime.type.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(anime.type.uppercase(Locale.US))
                }
                if (anime.episodeCount > 0L) {
                    if (isNotEmpty()) append(" • ")
                    append("${anime.episodeCount} EP")
                }
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (anime.rating > 0.0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = com.example.ui.theme.AnifamAmber,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = String.format(Locale.US, "%.1f", anime.rating),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = KairoxAccent,
    selectedLabelColor = Color.White
)
