package com.pocketwatch.app.core.backup

import androidx.room.withTransaction
import com.pocketwatch.app.core.database.PocketwatchDatabase
import com.pocketwatch.app.core.database.entity.CollectionEntity
import com.pocketwatch.app.core.database.entity.CollectionMediaCrossRef
import com.pocketwatch.app.core.database.entity.ConsumptionLogEntity
import com.pocketwatch.app.core.database.entity.MediaItemEntity
import com.pocketwatch.app.core.database.entity.MediaTagCrossRef
import com.pocketwatch.app.core.database.entity.TagEntity
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class PocketwatchBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val mediaItems: List<BackupMediaItem> = emptyList(),
    val consumptionLogs: List<BackupConsumptionLog> = emptyList(),
    val collections: List<BackupCollection> = emptyList(),
    val collectionMediaRefs: List<BackupCollectionMediaRef> = emptyList(),
    val tags: List<BackupTag> = emptyList(),
    val mediaTagRefs: List<BackupMediaTagRef> = emptyList()
)

@Serializable
data class BackupMediaItem(
    val id: Long,
    val category: String,
    val externalSource: String,
    val externalId: String,
    val title: String,
    val subtitleOrCreator: String? = null,
    val releaseYear: Int? = null,
    val releaseDate: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val runtimeOrDurationMinutes: Int? = null,
    val pageCount: Int? = null,
    val isbn: String? = null,
    val platforms: List<String> = emptyList(),
    val trackList: List<String> = emptyList(),
    val castOrCrew: List<String> = emptyList(),
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val metadataUpdatedAt: Long,
    val trackingStatus: String,
    val personalRating: Float? = null,
    val personalReview: String? = null,
    val privateNotes: String? = null,
    val isFavorite: Boolean = false,
    val readingProgressPages: Int? = null,
    val addedAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupConsumptionLog(
    val id: Long,
    val mediaItemId: Long,
    val consumedAt: Long,
    val ratingAtTime: Float? = null,
    val notes: String? = null,
    val statusSnapshot: String,
    val isReexperience: Boolean = false,
    val createdAt: Long
)

@Serializable
data class BackupCollection(
    val id: Long,
    val name: String,
    val description: String? = null,
    val coverArtworkUrl: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupCollectionMediaRef(
    val collectionId: Long,
    val mediaItemId: Long,
    val sortOrder: Int = 0,
    val addedAt: Long
)

@Serializable
data class BackupTag(
    val id: Long,
    val name: String
)

@Serializable
data class BackupMediaTagRef(
    val mediaItemId: Long,
    val tagId: Long
)

@Singleton
class BackupManager @Inject constructor(
    private val database: PocketwatchDatabase,
    private val json: Json
) {
    private val prettyJson = Json(json) {
        prettyPrint = true
    }

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val media = database.mediaDao().getAllMediaOnce().map {
            BackupMediaItem(
                id = it.id,
                category = it.category.name,
                externalSource = it.externalSource.name,
                externalId = it.externalId,
                title = it.title,
                subtitleOrCreator = it.subtitleOrCreator,
                releaseYear = it.releaseYear,
                releaseDate = it.releaseDate,
                description = it.description,
                genres = it.genres,
                runtimeOrDurationMinutes = it.runtimeOrDurationMinutes,
                pageCount = it.pageCount,
                isbn = it.isbn,
                platforms = it.platforms,
                trackList = it.trackList,
                castOrCrew = it.castOrCrew,
                posterUrl = it.posterUrl,
                backdropUrl = it.backdropUrl,
                metadataUpdatedAt = it.metadataUpdatedAt,
                trackingStatus = it.trackingStatus.name,
                personalRating = it.personalRating,
                personalReview = it.personalReview,
                privateNotes = it.privateNotes,
                isFavorite = it.isFavorite,
                readingProgressPages = it.readingProgressPages,
                addedAt = it.addedAt,
                updatedAt = it.updatedAt
            )
        }
        val logs = database.consumptionLogDao().getAllLogsOnce().map {
            BackupConsumptionLog(
                id = it.id,
                mediaItemId = it.mediaItemId,
                consumedAt = it.consumedAt,
                ratingAtTime = it.ratingAtTime,
                notes = it.notes,
                statusSnapshot = it.statusSnapshot.name,
                isReexperience = it.isReexperience,
                createdAt = it.createdAt
            )
        }
        val collections = database.collectionDao().getAllCollectionsOnce().map {
            BackupCollection(
                id = it.id,
                name = it.name,
                description = it.description,
                coverArtworkUrl = it.coverArtworkUrl,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        val collectionRefs = database.collectionDao().getAllCrossRefsOnce().map {
            BackupCollectionMediaRef(
                collectionId = it.collectionId,
                mediaItemId = it.mediaItemId,
                sortOrder = it.sortOrder,
                addedAt = it.addedAt
            )
        }
        val tags = database.tagDao().getAllTagsOnce().map {
            BackupTag(id = it.id, name = it.name)
        }
        val tagRefs = database.tagDao().getAllTagCrossRefsOnce().map {
            BackupMediaTagRef(mediaItemId = it.mediaItemId, tagId = it.tagId)
        }

        val payload = PocketwatchBackupPayload(
            mediaItems = media,
            consumptionLogs = logs,
            collections = collections,
            collectionMediaRefs = collectionRefs,
            tags = tags,
            mediaTagRefs = tagRefs
        )
        prettyJson.encodeToString(payload)
    }

    /**
     * Exports watched/logged entries in Letterboxd's official CSV import format:
     * Title,Year,Directors,WatchedDate,Rating10,Rewatch,Tags,Review
     */
    suspend fun exportToLetterboxdCsv(): String = withContext(Dispatchers.IO) {
        val media = database.mediaDao().getAllMediaOnce()
        val logsByMedia = database.consumptionLogDao().getAllLogsOnce().groupBy { it.mediaItemId }
        val tagsById = database.tagDao().getAllTagsOnce().associateBy { it.id }
        val tagRefsByMedia = database.tagDao().getAllTagCrossRefsOnce().groupBy { it.mediaItemId }
        val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneId.systemDefault())

        val sb = StringBuilder()
        sb.appendLine("Title,Year,Directors,WatchedDate,Rating10,Rewatch,Tags,Review")

        for (item in media) {
            val itemLogs = logsByMedia[item.id].orEmpty().sortedByDescending { it.consumedAt }
            val latestLog = itemLogs.firstOrNull()
            val watchedDate = latestLog?.consumedAt?.let {
                dateFormatter.format(Instant.ofEpochMilli(it))
            } ?: dateFormatter.format(Instant.ofEpochMilli(item.addedAt))
            val rating10 = item.personalRating?.let {
                if (it % 1f == 0f) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
            }.orEmpty()
            val rewatch = if (itemLogs.size > 1 || latestLog?.isReexperience == true) "true" else "false"
            val tags = tagRefsByMedia[item.id].orEmpty()
                .mapNotNull { ref -> tagsById[ref.tagId]?.name }
                .joinToString(", ")

            sb.appendLine(
                listOf(
                    csvEscape(item.title),
                    item.releaseYear?.toString().orEmpty(),
                    csvEscape(item.subtitleOrCreator.orEmpty()),
                    watchedDate,
                    rating10,
                    rewatch,
                    csvEscape(tags),
                    csvEscape(item.personalReview.orEmpty())
                ).joinToString(",")
            )
        }
        sb.toString()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    suspend fun importFromJson(rawJson: String, replaceExisting: Boolean = true): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = json.decodeFromString<PocketwatchBackupPayload>(rawJson)
                database.withTransaction {
                    if (replaceExisting) {
                        database.tagDao().deleteAllTagRefs()
                        database.tagDao().deleteAllTags()
                        database.collectionDao().deleteAllCrossRefs()
                        database.collectionDao().deleteAllCollections()
                        database.consumptionLogDao().deleteAll()
                        database.mediaDao().deleteAll()
                    }

                    database.mediaDao().insertOrReplaceAll(
                        payload.mediaItems.map { m ->
                            MediaItemEntity(
                                id = m.id,
                                category = MediaCategory.valueOf(m.category),
                                externalSource = ExternalSource.valueOf(m.externalSource),
                                externalId = m.externalId,
                                title = m.title,
                                subtitleOrCreator = m.subtitleOrCreator,
                                releaseYear = m.releaseYear,
                                releaseDate = m.releaseDate,
                                description = m.description,
                                genres = m.genres,
                                runtimeOrDurationMinutes = m.runtimeOrDurationMinutes,
                                pageCount = m.pageCount,
                                isbn = m.isbn,
                                platforms = m.platforms,
                                trackList = m.trackList,
                                castOrCrew = m.castOrCrew,
                                posterUrl = m.posterUrl,
                                backdropUrl = m.backdropUrl,
                                metadataUpdatedAt = m.metadataUpdatedAt,
                                trackingStatus = TrackingStatus.valueOf(m.trackingStatus),
                                personalRating = m.personalRating,
                                personalReview = m.personalReview,
                                privateNotes = m.privateNotes,
                                isFavorite = m.isFavorite,
                                readingProgressPages = m.readingProgressPages,
                                addedAt = m.addedAt,
                                updatedAt = m.updatedAt
                            )
                        }
                    )

                    database.consumptionLogDao().insertAll(
                        payload.consumptionLogs.map { l ->
                            ConsumptionLogEntity(
                                id = l.id,
                                mediaItemId = l.mediaItemId,
                                consumedAt = l.consumedAt,
                                ratingAtTime = l.ratingAtTime,
                                notes = l.notes,
                                statusSnapshot = TrackingStatus.valueOf(l.statusSnapshot),
                                isReexperience = l.isReexperience,
                                createdAt = l.createdAt
                            )
                        }
                    )

                    database.collectionDao().insertAllCollections(
                        payload.collections.map { c ->
                            CollectionEntity(
                                id = c.id,
                                name = c.name,
                                description = c.description,
                                coverArtworkUrl = c.coverArtworkUrl,
                                createdAt = c.createdAt,
                                updatedAt = c.updatedAt
                            )
                        }
                    )

                    database.collectionDao().insertAllCrossRefs(
                        payload.collectionMediaRefs.map { r ->
                            CollectionMediaCrossRef(
                                collectionId = r.collectionId,
                                mediaItemId = r.mediaItemId,
                                sortOrder = r.sortOrder,
                                addedAt = r.addedAt
                            )
                        }
                    )

                    database.tagDao().insertAllTags(
                        payload.tags.map { t -> TagEntity(id = t.id, name = t.name) }
                    )

                    database.tagDao().insertAllTagRefs(
                        payload.mediaTagRefs.map { r ->
                            MediaTagCrossRef(mediaItemId = r.mediaItemId, tagId = r.tagId)
                        }
                    )
                }
                payload.mediaItems.size
            }
        }
}
