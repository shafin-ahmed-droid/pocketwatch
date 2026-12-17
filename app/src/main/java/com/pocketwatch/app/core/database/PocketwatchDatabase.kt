package com.pocketwatch.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.pocketwatch.app.core.database.converter.PocketwatchConverters
import com.pocketwatch.app.core.database.dao.CollectionDao
import com.pocketwatch.app.core.database.dao.ConsumptionLogDao
import com.pocketwatch.app.core.database.dao.MediaDao
import com.pocketwatch.app.core.database.dao.TagDao
import com.pocketwatch.app.core.database.entity.CollectionEntity
import com.pocketwatch.app.core.database.entity.CollectionMediaCrossRef
import com.pocketwatch.app.core.database.entity.ConsumptionLogEntity
import com.pocketwatch.app.core.database.entity.MediaItemEntity
import com.pocketwatch.app.core.database.entity.MediaTagCrossRef
import com.pocketwatch.app.core.database.entity.TagEntity

@Database(
    entities = [
        MediaItemEntity::class,
        ConsumptionLogEntity::class,
        CollectionEntity::class,
        CollectionMediaCrossRef::class,
        TagEntity::class,
        MediaTagCrossRef::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(PocketwatchConverters::class)
abstract class PocketwatchDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun consumptionLogDao(): ConsumptionLogDao
    abstract fun collectionDao(): CollectionDao
    abstract fun tagDao(): TagDao
}
