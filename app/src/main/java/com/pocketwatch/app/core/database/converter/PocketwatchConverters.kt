package com.pocketwatch.app.core.database.converter

import androidx.room.TypeConverter
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PocketwatchConverters {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun toStringList(value: String): List<String> {
        if (value.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(value) }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromMediaCategory(category: MediaCategory): String = category.name

    @TypeConverter
    fun toMediaCategory(value: String): MediaCategory = MediaCategory.valueOf(value)

    @TypeConverter
    fun fromTrackingStatus(status: TrackingStatus): String = status.name

    @TypeConverter
    fun toTrackingStatus(value: String): TrackingStatus = TrackingStatus.valueOf(value)

    @TypeConverter
    fun fromExternalSource(source: ExternalSource): String = source.name

    @TypeConverter
    fun toExternalSource(value: String): ExternalSource = ExternalSource.valueOf(value)
}
