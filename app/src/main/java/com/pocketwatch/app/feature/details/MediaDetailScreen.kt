package com.pocketwatch.app.feature.details

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketwatch.app.core.designsystem.components.MediaArtwork
import com.pocketwatch.app.core.designsystem.components.RatingBadge
import com.pocketwatch.app.core.designsystem.components.SectionHeader
import com.pocketwatch.app.core.designsystem.components.StatusBadge
import com.pocketwatch.app.domain.model.ConsumptionLog
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.MediaDetailBundle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(
    onNavigateBack: () -> Unit,
    onOpenCollection: (Long) -> Unit,
    viewModel: MediaDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bundle = state.bundle

    var showEditDialog by remember { mutableStateOf(false) }
    var showLogAgainDialog by remember { mutableStateOf(false) }
    var showCollectionsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var descriptionExpanded by remember { mutableStateOf(false) }

    if (bundle != null && showEditDialog) {
        EditPersonalDetailsDialog(
            bundle = bundle,
            onDismiss = { showEditDialog = false },
            onSave = { status, rating, review, notes, pages, tags ->
                viewModel.updatePersonalDetails(status, rating, review, notes, pages, tags)
                showEditDialog = false
            }
        )
    }

    if (bundle != null && showLogAgainDialog) {
        LogExperienceDialog(
            category = bundle.item.category,
            initialStatus = bundle.item.trackingStatus,
            initialRating = bundle.item.personalRating,
            onDismiss = { showLogAgainDialog = false },
            onConfirm = { date, status, rating, notes ->
                viewModel.logNewExperience(date, status, rating, notes)
                showLogAgainDialog = false
            }
        )
    }

    if (bundle != null && showCollectionsDialog) {
        val memberIds = bundle.collections.map { it.id }.toSet()
        var newColName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCollectionsDialog = false },
            title = { Text("Collections") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.allCollections.forEach { col ->
                        val isMember = col.id in memberIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.toggleCollectionMembership(col.id, isMember)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isMember,
                                onCheckedChange = {
                                    viewModel.toggleCollectionMembership(col.id, isMember)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = col.name,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newColName,
                            onValueChange = { newColName = it },
                            placeholder = { Text("New collection name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                if (newColName.isNotBlank()) {
                                    viewModel.createCollectionAndAdd(newColName, null)
                                    newColName = ""
                                }
                            }
                        ) {
                            Text("Create")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCollectionsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete entry?") },
            text = {
                Text("This will permanently remove this item and its consumption history from your local archive.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteEntry(onNavigateBack)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (bundle != null) {
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                imageVector = if (bundle.item.isFavorite) {
                                    Icons.Outlined.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = "Favorite",
                                tint = if (bundle.item.isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                }
                            )
                        }
                        IconButton(onClick = { showCollectionsDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CollectionsBookmark,
                                contentDescription = "Collections"
                            )
                        }
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit"
                            )
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (state.isLoading || bundle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Entry not found.", style = MaterialTheme.typography.bodyLarge)
                }
            }
        } else {
            val item = bundle.item
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Hero Metadata
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        MediaArtwork(
                            posterUrl = item.posterUrl,
                            localPath = item.localArtworkPath,
                            category = item.category,
                            contentDescription = item.title,
                            modifier = Modifier.width(120.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            StatusBadge(
                                text = item.category.statusLabel(item.trackingStatus),
                                isAccent = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            item.subtitleOrCreator?.let { creator ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = creator,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val facts = buildList {
                                item.releaseYear?.let { add(it.toString()) }
                                item.runtimeOrDurationMinutes?.let { add("${it}m") }
                                item.pageCount?.let { add("$it pages") }
                            }
                            if (facts.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = facts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            item.personalRating?.let { rating ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RatingBadge(rating = rating)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Personal Rating",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Genres
                if (item.genres.isNotEmpty()) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.genres.forEach { genre ->
                                StatusBadge(text = genre)
                            }
                        }
                    }
                }

                // Synopsis / Description
                item.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .clickable { descriptionExpanded = !descriptionExpanded }
                        ) {
                            SectionHeader(title = "Synopsis")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (descriptionExpanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Reading progress for books
                if (item.category == MediaCategory.BOOK && item.readingProgressPages != null) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Reading Progress",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                val progressText = item.pageCount?.let {
                                    "${item.readingProgressPages} / $it pages"
                                } ?: "${item.readingProgressPages} pages"
                                Text(
                                    text = progressText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Personal Review
                item.personalReview?.takeIf { it.isNotBlank() }?.let { review ->
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                SectionHeader(title = "Review")
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = review,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Private Notes
                item.privateNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                SectionHeader(title = "Private Notes")
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Tags
                if (bundle.tags.isNotEmpty()) {
                    item {
                        Column {
                            SectionHeader(title = "Tags")
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                bundle.tags.forEach { tag ->
                                    StatusBadge(text = "#${tag.name}")
                                }
                            }
                        }
                    }
                }

                // Collections containing this item
                if (bundle.collections.isNotEmpty()) {
                    item {
                        Column {
                            SectionHeader(title = "In Collections")
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                bundle.collections.forEach { col ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { onOpenCollection(col.id) }
                                    ) {
                                        Text(
                                            text = col.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Tracklist for Music Albums
                if (item.trackList.isNotEmpty()) {
                    item {
                        Column {
                            SectionHeader(title = "Tracklist")
                            Spacer(modifier = Modifier.height(8.dp))
                            item.trackList.forEachIndexed { idx, track ->
                                Text(
                                    text = "${idx + 1}. $track",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Consumption History
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = "Consumption History (${bundle.logs.size})",
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showLogAgainDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log Again", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                items(bundle.logs, key = { it.id }) { log ->
                    ConsumptionLogRow(
                        log = log,
                        category = item.category,
                        onDelete = { viewModel.deleteConsumptionLog(log.id) }
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun ConsumptionLogRow(
    log: ConsumptionLog,
    category: MediaCategory,
    onDelete: () -> Unit
) {
    val formattedDate = remember(log.consumedAt) {
        Instant.ofEpochMilli(log.consumedAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusBadge(text = category.statusLabel(log.statusSnapshot))
                    if (log.isReexperience) {
                        StatusBadge(text = "Re-log", isAccent = true)
                    }
                }
                log.notes?.takeIf { it.isNotBlank() }?.let { note ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                log.ratingAtTime?.let {
                    RatingBadge(rating = it)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete log",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditPersonalDetailsDialog(
    bundle: MediaDetailBundle,
    onDismiss: () -> Unit,
    onSave: (
        com.pocketwatch.app.domain.model.TrackingStatus,
        Float?,
        String?,
        String?,
        Int?,
        String
    ) -> Unit
) {
    val item = bundle.item
    var status by remember { mutableStateOf(item.trackingStatus) }
    var rating by remember { mutableStateOf(item.personalRating) }
    var review by remember { mutableStateOf(item.personalReview.orEmpty()) }
    var notes by remember { mutableStateOf(item.privateNotes.orEmpty()) }
    var pages by remember { mutableStateOf(item.readingProgressPages?.toString().orEmpty()) }
    var tags by remember { mutableStateOf(bundle.tags.joinToString(", ") { it.name }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.category.availableStatuses().forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(item.category.statusLabel(s)) }
                        )
                    }
                }
                Text(
                    text = "Rating: ${rating?.let { String.format(Locale.US, "%.1f", it) } ?: "None"}",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = rating ?: 0f,
                    onValueChange = { rating = (it * 2f).roundToInt() / 2f },
                    valueRange = 0f..10f,
                    steps = 19
                )
                if (item.category == MediaCategory.BOOK) {
                    OutlinedTextField(
                        value = pages,
                        onValueChange = { pages = it },
                        label = { Text("Pages Read") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = review,
                    onValueChange = { review = it },
                    label = { Text("Review") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Private Notes") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma-separated)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(status, rating, review, notes, pages.toIntOrNull(), tags)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LogExperienceDialog(
    category: MediaCategory,
    initialStatus: com.pocketwatch.app.domain.model.TrackingStatus,
    initialRating: Float?,
    onDismiss: () -> Unit,
    onConfirm: (Long, com.pocketwatch.app.domain.model.TrackingStatus, Float?, String?) -> Unit
) {
    var consumedAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var status by remember { mutableStateOf(initialStatus) }
    var rating by remember { mutableStateOf(initialRating) }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val dateLabel = remember(consumedAt) {
        Instant.ofEpochMilli(consumedAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = consumedAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { consumedAt = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log New Experience") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(dateLabel)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    category.availableStatuses().forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(category.statusLabel(s)) }
                        )
                    }
                }
                Text(
                    text = "Rating: ${rating?.let { String.format(Locale.US, "%.1f", it) } ?: "None"}",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = rating ?: 0f,
                    onValueChange = { rating = (it * 2f).roundToInt() / 2f },
                    valueRange = 0f..10f,
                    steps = 19
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Session note (optional)") },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(consumedAt, status, rating, notes) }) {
                Text("Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
