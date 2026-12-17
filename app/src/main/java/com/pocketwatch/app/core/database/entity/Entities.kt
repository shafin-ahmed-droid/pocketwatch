package com.pocketwatch.app.core.database.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus

@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["category", "externalSource", "externalId"], unique = true),
        Index(value = ["category"]),
        Index(value = ["trackingStatus"]),
        Index(value = ["isFavorite"]),
        Index(value = ["addedAt"]),
        Index(value = ["title"])
    ]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: MediaCategory,
    val externalSource: ExternalSource,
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
    val localArtworkPath: String? = null,
    val metadataUpdatedAt: Long = System.currentTimeMillis(),
    val trackingStatus: TrackingStatus = TrackingStatus.COMPLETED,
    val personalRating: Float? = null,
    val personalReview: String? = null,
    val privateNotes: String? = null,
    val isFavorite: Boolean = false,
    val readingProgressPages: Int? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "consumption_logs",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["mediaItemId"]),
        Index(value = ["consumedAt"])
    ]
)
data class ConsumptionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mediaItemId: Long,
    val consumedAt: Long,
    val ratingAtTime: Float? = null,
    val notes: String? = null,
    val statusSnapshot: TrackingStatus,
    val isReexperience: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String? = null,
    val coverArtworkUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "collection_media_cross_ref",
    primaryKeys = ["collectionId", "mediaItemId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["collectionId"]),
        Index(value = ["mediaItemId"])
    ]
)
data class CollectionMediaCrossRef(
    val collectionId: Long,
    val mediaItemId: Long,
    val sortOrder: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String
)

@Entity(
    tableName = "media_tag_cross_ref",
    primaryKeys = ["mediaItemId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["mediaItemId"]),
        Index(value = ["tagId"])
    ]
)
data class MediaTagCrossRef(
    val mediaItemId: Long,
    val tagId: Long
)

data class ActivityLogRow(
    @Embedded val log: ConsumptionLogEntity,
    @Relation(
        parentColumn = "mediaItemId",
        entityColumn = "id"
    )
    val mediaItem: MediaItemEntity
)

data class CollectionWithItems(
    @Embedded val collection: CollectionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = CollectionMediaCrossRef::class,
            parentColumn = "collectionId",
            entityColumn = "mediaItemId"
        )
    )
    val items: List<MediaItemEntity>
)
