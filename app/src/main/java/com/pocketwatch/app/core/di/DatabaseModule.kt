package com.pocketwatch.app.core.di

import android.content.Context
import androidx.room.Room
import com.pocketwatch.app.core.database.PocketwatchDatabase
import com.pocketwatch.app.core.database.dao.CollectionDao
import com.pocketwatch.app.core.database.dao.ConsumptionLogDao
import com.pocketwatch.app.core.database.dao.MediaDao
import com.pocketwatch.app.core.database.dao.TagDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providePocketwatchDatabase(
        @ApplicationContext context: Context
    ): PocketwatchDatabase {
        return Room.databaseBuilder(
            context,
            PocketwatchDatabase::class.java,
            "pocketwatch.db"
        ).build()
    }

    @Provides
    fun provideMediaDao(db: PocketwatchDatabase): MediaDao = db.mediaDao()

    @Provides
    fun provideConsumptionLogDao(db: PocketwatchDatabase): ConsumptionLogDao = db.consumptionLogDao()

    @Provides
    fun provideCollectionDao(db: PocketwatchDatabase): CollectionDao = db.collectionDao()

    @Provides
    fun provideTagDao(db: PocketwatchDatabase): TagDao = db.tagDao()
}
