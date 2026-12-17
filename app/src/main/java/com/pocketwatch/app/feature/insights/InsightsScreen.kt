package com.pocketwatch.app.feature.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketwatch.app.core.designsystem.components.EmptyStateView
import com.pocketwatch.app.core.designsystem.components.MediaArtwork
import com.pocketwatch.app.core.designsystem.components.RatingBadge
import com.pocketwatch.app.core.designsystem.components.SectionHeader
import com.pocketwatch.app.data.repository.GenreStat
import com.pocketwatch.app.data.repository.MonthlyActivityPoint
import com.pocketwatch.app.domain.model.MediaItem
import java.util.Locale

@Composable
fun InsightsScreen(
    onOpenMediaDetail: (Long) -> Unit,
    viewModel: InsightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Computed from your local archive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (summary == null || (
                summary.totalMoviesWatched == 0 &&
                    summary.totalTvLogged == 0 &&
                    summary.totalAlbumsLogged == 0 &&
                    summary.totalBooksCompleted == 0 &&
                    summary.totalGamesCompleted == 0 &&
                    summary.totalConsumedInPeriod == 0
                )
        ) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Insights,
                    title = "No statistics yet",
                    subtitle = "Log movies, shows, albums, books, or games to see your yearly and monthly patterns."
                )
            }
        } else {
            // Year & Month Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(summary.availableYears) { year ->
                            FilterChip(
                                selected = state.selectedYear == year,
                                onClick = { viewModel.selectYear(year) },
                                label = { Text(year.toString()) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedMonth == null,
                                onClick = { viewModel.selectMonth(null) },
                                label = { Text("Full Year") }
                            )
                        }
                        items(summary.monthlyActivity) { point ->
                            FilterChip(
                                selected = state.selectedMonth == point.monthIndex,
                                onClick = {
                                    viewModel.selectMonth(
                                        if (state.selectedMonth == point.monthIndex) null else point.monthIndex
                                    )
                                },
                                label = { Text(point.label) }
                            )
                        }
                    }
                }
            }

            // Key Metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        label = if (state.selectedMonth == null) "Logged (${state.selectedYear})" else "Logged (Month)",
                        value = summary.totalConsumedInPeriod.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = "Avg Rating",
                        value = summary.averageRating?.let {
                            String.format(Locale.US, "%.1f", it)
                        } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = "Peak Month",
                        value = summary.mostActiveMonthLabel ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Category Totals
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = "Archive Totals")
                        CategoryCountRow("Movies Watched", summary.totalMoviesWatched)
                        CategoryCountRow("TV Shows Logged", summary.totalTvLogged)
                        CategoryCountRow("Albums Logged", summary.totalAlbumsLogged)
                        CategoryCountRow("Books Completed", summary.totalBooksCompleted)
                        CategoryCountRow("Games Completed", summary.totalGamesCompleted)
                    }
                }
            }

            // Monthly Activity Bar Chart
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        SectionHeader(title = "Activity by Month (${state.selectedYear})")
                        Spacer(modifier = Modifier.height(14.dp))
                        MonthlyActivityChart(
                            points = summary.monthlyActivity,
                            highlightedMonth = state.selectedMonth
                        )
                    }
                }
            }

            // Genre Statistics
            if (summary.topWatchedGenres.isNotEmpty() || summary.topMusicGenres.isNotEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (summary.topWatchedGenres.isNotEmpty()) {
                                SectionHeader(title = "Top Film & TV Genres")
                                GenreBars(summary.topWatchedGenres)
                            }
                            if (summary.topMusicGenres.isNotEmpty()) {
                                if (summary.topWatchedGenres.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 0.5.dp)
                                }
                                SectionHeader(title = "Top Music Genres")
                                GenreBars(summary.topMusicGenres)
                            }
                        }
                    }
                }
            }

            // Personal Highlights
            if (summary.highestRatedMovies.isNotEmpty()) {
                item {
                    HighlightsRow(
                        title = "Highest-Rated Movies",
                        items = summary.highestRatedMovies,
                        onOpenMediaDetail = onOpenMediaDetail
                    )
                }
            }
            if (summary.highestRatedAlbums.isNotEmpty()) {
                item {
                    HighlightsRow(
                        title = "Highest-Rated Albums",
                        items = summary.highestRatedAlbums,
                        onOpenMediaDetail = onOpenMediaDetail
                    )
                }
            }
            if (summary.favoriteBooks.isNotEmpty()) {
                item {
                    HighlightsRow(
                        title = "Favorite Books",
                        items = summary.favoriteBooks,
                        onOpenMediaDetail = onOpenMediaDetail
                    )
                }
            }
            if (summary.favoriteGames.isNotEmpty()) {
                item {
                    HighlightsRow(
                        title = "Favorite Games",
                        items = summary.favoriteGames,
                        onOpenMediaDetail = onOpenMediaDetail
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryCountRow(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MonthlyActivityChart(
    points: List<MonthlyActivityPoint>,
    highlightedMonth: Int?
) {
    val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val accent = MaterialTheme.colorScheme.primary
    val mutedBar = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val barCount = points.size.coerceAtLeast(1)
            val totalSpacing = size.width * 0.28f
            val barWidth = (size.width - totalSpacing) / barCount
            val gap = totalSpacing / (barCount - 1).coerceAtLeast(1)

            points.forEachIndexed { idx, point ->
                val ratio = point.count.toFloat() / maxCount.toFloat()
                val barHeight = (size.height * ratio).coerceAtLeast(if (point.count > 0) 6f else 2f)
                val x = idx * (barWidth + gap)
                val y = size.height - barHeight
                val isHighlighted = highlightedMonth == null || highlightedMonth == point.monthIndex
                val color = if (point.count == 0) {
                    mutedBar
                } else if (isHighlighted) {
                    accent
                } else {
                    accent.copy(alpha = 0.35f)
                }

                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { point ->
                Text(
                    text = point.label.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@Composable
private fun GenreBars(genres: List<GenreStat>) {
    val max = (genres.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        genres.forEach { stat ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stat.genre,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(108.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val fraction = stat.count.toFloat() / max.toFloat()
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Row {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                Text(
                    text = stat.count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HighlightsRow(
    title: String,
    items: List<MediaItem>,
    onOpenMediaDetail: (Long) -> Unit
) {
    Column {
        SectionHeader(title = title)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.id }) { item ->
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .clickable { onOpenMediaDetail(item.id) }
                ) {
                    MediaArtwork(
                        posterUrl = item.posterUrl,
                        localPath = item.localArtworkPath,
                        category = item.category,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.personalRating?.let {
                        Spacer(modifier = Modifier.height(3.dp))
                        RatingBadge(rating = it)
                    }
                }
            }
        }
    }
}
