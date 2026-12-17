package com.pocketwatch.app.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketwatch.app.data.repository.InsightsRepository
import com.pocketwatch.app.data.repository.InsightsSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class InsightsUiState(
    val selectedYear: Int = LocalDate.now().year,
    val selectedMonth: Int? = null,
    val summary: InsightsSummary? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val insightsRepository: InsightsRepository
) : ViewModel() {

    private val selectedYear = MutableStateFlow(LocalDate.now().year)
    private val selectedMonth = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<InsightsUiState> = combine(
        selectedYear,
        selectedMonth
    ) { y, m -> y to m }
        .flatMapLatest { (year, month) ->
            insightsRepository.observeInsights(year, month).combine(
                MutableStateFlow(year to month)
            ) { summary, pair ->
                InsightsUiState(
                    selectedYear = pair.first,
                    selectedMonth = pair.second,
                    summary = summary
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = InsightsUiState()
        )

    fun selectYear(year: Int) {
        selectedYear.value = year
    }

    fun selectMonth(month: Int?) {
        selectedMonth.value = month
    }
}
