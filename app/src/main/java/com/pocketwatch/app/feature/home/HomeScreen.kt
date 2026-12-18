package com.pocketwatch.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketwatch.app.core.designsystem.components.EmptyStateView
import com.pocketwatch.app.core.designsystem.components.FavoriteIndicator
import com.pocketwatch.app.core.designsystem.components.MediaArtwork
import com.pocketwatch.app.core.designsystem.components.RatingBadge
import com.pocketwatch.app.core.designsystem.components.SectionHeader
import com.pocketwatch.app.core.designsystem.components.StatusBadge
import com.pocketwatch.app.core.designsystem.components.icon
import com.pocketwatch.app.domain.model.ActivityLogEntry
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.MediaCollection
import com.pocketwatch.app.domain.model.MediaItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenMediaDetail: (Long) -> Unit,
    onOpenCollectionDetail: (Long) -> Unit,
    onQuickLogCategory: (MediaCategory) -> Unit,
    onOpenLibrary: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val todayFormatted = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Editorial Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = todayFormatted.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pocketwatch",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Your life, in media.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = onOpenSearch) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Global search",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onOpenProfile) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = "Profile",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 0.5.dp)
        }

        // Quick Actions
        item {
            Column(modifier = Modifier.padding(top = 20.dp)) {
                SectionHeader(
                    title = "Quick Log",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MediaCategory.entries) { category ->
                        QuickLogChip(
                            category = category,
                            onClick = { onQuickLogCategory(category) }
                        )
                    }
                }
            }
        }

        if (state.totalCount == 0) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                EmptyStateView(
                    icon = Icons.Outlined.WatchLater,
                    title = "Your archive awaits",
                    subtitle = "Log your first film or TV show to begin building your personal cinema diary.",
                    actionLabel = "Log a Movie",
                    onActionClick = { onQuickLogCategory(MediaCategory.MOVIE) }
                )
            }
        } else {
            // Currently Consuming
            if (state.currentlyConsuming.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(top = 28.dp)) {
                        SectionHeader(
                            title = "Currently Consuming",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.currentlyConsuming, key = { it.id }) { item ->
                                CurrentlyConsumingCard(
                                    item = item,
                                    onClick = { onOpenMediaDetail(item.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Recently Logged
            if (state.recentlyLogged.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(top = 28.dp)) {
                        SectionHeader(
                            title = "Recently Logged",
                            actionLabel = "Library",
                            onActionClick = onOpenLibrary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.recentlyLogged, key = { it.id }) { item ->
                                RecentMediaPosterCard(
                                    item = item,
                                    onClick = { onOpenMediaDetail(item.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Collections
            if (state.collections.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(top = 28.dp)) {
                        SectionHeader(
                            title = "Collections",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.collections, key = { it.id }) { collection ->
                                HomeCollectionCard(
                                    collection = collection,
                                    onClick = { onOpenCollectionDetail(collection.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Recent Activity Timeline
            if (state.recentActivity.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(top = 28.dp, start = 20.dp, end = 20.dp)) {
                        SectionHeader(title = "Recent Activity")
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                items(state.recentActivity, key = { it.log.id }) { entry ->
                    ActivityTimelineRow(
                        entry = entry,
                        onClick = { onOpenMediaDetail(entry.mediaItem.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLogChip(
    category: MediaCategory,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = category.singularName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CurrentlyConsumingCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(240.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaArtwork(
                posterUrl = item.posterUrl,
                localPath = item.localArtworkPath,
                category = item.category,
                contentDescription = item.title,
                modifier = Modifier.width(62.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                StatusBadge(
                    text = item.category.statusLabel(item.trackingStatus),
                    isAccent = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                item.subtitleOrCreator?.let { creator ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = creator,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentMediaPosterCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(114.dp)
            .clickable(onClick = onClick)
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
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.padding(top = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item.personalRating?.let { rating ->
                RatingBadge(rating = rating)
            }
            FavoriteIndicator(isFavorite = item.isFavorite)
            if (item.personalRating == null && !item.isFavorite) {
                Text(
                    text = item.category.singularName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HomeCollectionCard(
    collection: MediaCollection,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(180.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CollectionsBookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${collection.itemCount} items",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = collection.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            collection.description?.let { desc ->
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActivityTimelineRow(
    entry: ActivityLogEntry,
    onClick: () -> Unit
) {
    val dateLabel = remember(entry.log.consumedAt) {
        Instant.ofEpochMilli(entry.log.consumedAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    }
    val verb = remember(entry) {
        when (entry.log.statusSnapshot) {
            com.pocketwatch.app.domain.model.TrackingStatus.COMPLETED ->
                entry.mediaItem.category.actionVerbPast()
            com.pocketwatch.app.domain.model.TrackingStatus.IN_PROGRESS ->
                "Started ${entry.mediaItem.category.statusLabel(entry.log.statusSnapshot).lowercase()}"
            com.pocketwatch.app.domain.model.TrackingStatus.PLANNED ->
                "Added to ${entry.mediaItem.category.statusLabel(entry.log.statusSnapshot).lowercase()}"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = entry.mediaItem.category.icon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$verb ${entry.mediaItem.title}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitleParts = buildList {
                if (entry.log.isReexperience) add("Re-experience")
                entry.mediaItem.subtitleOrCreator?.let { add(it) }
            }
            if (subtitleParts.isNotEmpty()) {
                Text(
                    text = subtitleParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        entry.log.ratingAtTime?.let { rating ->
            RatingBadge(rating = rating)
        }
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
