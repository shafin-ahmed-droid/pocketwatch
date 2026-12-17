package com.pocketwatch.app.core.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pocketwatch.app.core.database.dao.MediaDao
import com.pocketwatch.app.data.repository.ArtworkCacheManager
import com.pocketwatch.app.data.repository.ExternalSearchRepository
import com.pocketwatch.app.domain.model.ExternalSource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class MetadataRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val mediaDao: MediaDao,
    private val externalSearchRepository: ExternalSearchRepository,
    private val artworkCacheManager: ArtworkCacheManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val items = mediaDao.getAllMediaOnce()
        val staleThresholdMs = TimeUnit.DAYS.toMillis(14)
        val now = System.currentTimeMillis()

        for (item in items) {
            if (item.externalSource == ExternalSource.MANUAL) continue
            val isStale = (now - item.metadataUpdatedAt) > staleThresholdMs
            val missingArtwork = item.localArtworkPath.isNullOrBlank() && !item.posterUrl.isNullOrBlank()

            if (!isStale && !missingArtwork) continue

            if (isStale) {
                externalSearchRepository.fetchFullDetails(item.category, item.externalId)
                    .onSuccess { fresh ->
                        val cachedPath = item.localArtworkPath ?: artworkCacheManager.cacheArtwork(
                            url = fresh.posterUrl ?: item.posterUrl,
                            cacheKey = "${item.category.name}_${item.externalSource.name}_${item.externalId}"
                        )
                        mediaDao.update(
                            item.copy(
                                description = fresh.description ?: item.description,
                                genres = fresh.genres.ifEmpty { item.genres },
                                runtimeOrDurationMinutes = fresh.runtimeOrDurationMinutes ?: item.runtimeOrDurationMinutes,
                                posterUrl = fresh.posterUrl ?: item.posterUrl,
                                localArtworkPath = cachedPath,
                                metadataUpdatedAt = now
                            )
                        )
                    }
            } else if (missingArtwork) {
                val cachedPath = artworkCacheManager.cacheArtwork(
                    url = item.posterUrl,
                    cacheKey = "${item.category.name}_${item.externalSource.name}_${item.externalId}"
                )
                if (cachedPath != null) {
                    mediaDao.update(item.copy(localArtworkPath = cachedPath))
                }
            }
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "pocketwatch_metadata_refresh"

        fun schedule(context: Context, wifiOnly: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<MetadataRefreshWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
