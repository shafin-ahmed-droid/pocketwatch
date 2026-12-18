package com.pocketwatch.app.data.repository

import com.pocketwatch.app.core.database.dao.ConsumptionLogDao
import com.pocketwatch.app.core.database.dao.MediaDao
import com.pocketwatch.app.data.mapper.toDomain
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.MediaItem
import com.pocketwatch.app.domain.model.TrackingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class MonthlyActivityPoint(
    val monthIndex: Int, // 1..12
    val label: String,
    val count: Int
)

data class GenreStat(
    val genre: String,
    val count: Int
)

data class InsightsSummary(
    val selectedYear: Int,
    val availableYears: List<Int>,
    val totalMoviesWatched: Int,
    val totalTvLogged: Int,
    val totalConsumedInPeriod: Int,
    val averageRating: Float?,
    val mostActiveMonthLabel: String?,
    val monthlyActivity: List<MonthlyActivityPoint>,
    val topWatchedGenres: List<GenreStat>,
    val highestRatedMovies: List<MediaItem>,
    val highestRatedTvShows: List<MediaItem>
)

@Singleton
class InsightsRepository @Inject constructor(
    private val mediaDao: MediaDao,
    private val consumptionLogDao: ConsumptionLogDao
) {
    private val monthLabels = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun observeInsights(selectedYear: Int, selectedMonth: Int? = null): Flow<InsightsSummary> {
        return combine(
            mediaDao.observeAllMedia(),
            consumptionLogDao.observeAllActivity()
        ) { mediaEntities, activityRows ->
            val items = mediaEntities.map { it.toDomain() }
            val zone = ZoneId.systemDefault()

            val years = activityRows.map { row ->
                Instant.ofEpochMilli(row.log.consumedAt).atZone(zone).year
            }.distinct().sortedDescending().ifEmpty {
                listOf(selectedYear)
            }

            val logsInYear = activityRows.filter { row ->
                Instant.ofEpochMilli(row.log.consumedAt).atZone(zone).year == selectedYear
            }

            val logsInPeriod = if (selectedMonth != null) {
                logsInYear.filter { row ->
                    Instant.ofEpochMilli(row.log.consumedAt).atZone(zone).monthValue == selectedMonth
                }
            } else {
                logsInYear
            }

            val monthCounts = IntArray(12)
            logsInYear.forEach { row ->
                val month = Instant.ofEpochMilli(row.log.consumedAt).atZone(zone).monthValue
                if (month in 1..12) {
                    monthCounts[month - 1]++
                }
            }

            val monthlyPoints = monthLabels.mapIndexed { idx, label ->
                MonthlyActivityPoint(
                    monthIndex = idx + 1,
                    label = label,
                    count = monthCounts[idx]
                )
            }

            val mostActivePoint = monthlyPoints.maxByOrNull { it.count }?.takeIf { it.count > 0 }

            val ratings = items.mapNotNull { it.personalRating }
            val avgRating = if (ratings.isNotEmpty()) ratings.average().toFloat() else null

            val watchedGenres = items
                .flatMap { it.genres }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(8)
                .map { GenreStat(it.key, it.value) }

            InsightsSummary(
                selectedYear = selectedYear,
                availableYears = years,
                totalMoviesWatched = items.count {
                    it.category == MediaCategory.MOVIE && it.trackingStatus == TrackingStatus.COMPLETED
                },
                totalTvLogged = items.count { it.category == MediaCategory.TV_SHOW },
                totalConsumedInPeriod = logsInPeriod.size,
                averageRating = avgRating,
                mostActiveMonthLabel = mostActivePoint?.label,
                monthlyActivity = monthlyPoints,
                topWatchedGenres = watchedGenres,
                highestRatedMovies = items
                    .filter { it.category == MediaCategory.MOVIE && it.personalRating != null }
                    .sortedByDescending { it.personalRating }
                    .take(6),
                highestRatedTvShows = items
                    .filter { it.category == MediaCategory.TV_SHOW && it.personalRating != null }
                    .sortedByDescending { it.personalRating }
                    .take(6)
            )
        }
    }
}
