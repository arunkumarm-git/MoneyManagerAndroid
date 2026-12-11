package com.moneymanagement.app.ui.wrapped

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.MonthlyWrappedCalculator
import com.moneymanagement.app.data.MonthlyWrappedSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

data class MonthlyWrappedUiState(
    val isLoading: Boolean = true,
    val summary: MonthlyWrappedSummary? = null,
)

class MonthlyWrappedViewModel(
    repository: MoneyRepository,
    year: Int,
    month: Int,
) : ViewModel() {

    val uiState: StateFlow<MonthlyWrappedUiState> = combine(
        repository.transactions,
        repository.categories,
    ) { transactions, categories ->
        MonthlyWrappedUiState(
            isLoading = false,
            summary = MonthlyWrappedCalculator.buildMonthlyWrapped(
                year = year,
                month = month,
                allTransactions = transactions,
                categories = categories,
            ),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlyWrappedUiState())
}
