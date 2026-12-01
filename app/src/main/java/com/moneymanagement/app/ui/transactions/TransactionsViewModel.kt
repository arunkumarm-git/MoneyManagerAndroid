package com.moneymanagement.app.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.TimeRangePreset
import com.moneymanagement.app.data.TransactionRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Transfer removed from user-facing filter list
val TRANSACTION_FILTERS = listOf("All", "Income", "Expense")

enum class TransactionSortOption(val key: String, val label: String) {
    DATE_DESC("DATE_DESC", "Newest First"),
    DATE_ASC("DATE_ASC", "Oldest First"),
    AMOUNT_DESC("AMOUNT_DESC", "Highest Amount"),
    AMOUNT_ASC("AMOUNT_ASC", "Lowest Amount"),
}

data class TransactionFilterOptions(
    val typeFilter: String = "All",
    val timeRangePreset: TimeRangePreset = TimeRangePreset.ALL_TIME,
    val customStartDate: String? = null,
    val customEndDate: String? = null,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val creditCardId: Long? = null,
    val searchQuery: String = "",
    val sortOption: TransactionSortOption = TransactionSortOption.DATE_DESC,
) {
    val activeOptionCount: Int
        get() = listOf(
            timeRangePreset != TimeRangePreset.ALL_TIME,
            categoryId != null,
            accountId != null || creditCardId != null,
            sortOption != TransactionSortOption.DATE_DESC,
            searchQuery.isNotBlank(),
        ).count { it }

    val sheetFilterCount: Int
        get() = listOf(
            timeRangePreset != TimeRangePreset.ALL_TIME,
            categoryId != null,
            accountId != null || creditCardId != null,
            sortOption != TransactionSortOption.DATE_DESC,
        ).count { it }

    val hasAnyActiveFilter: Boolean
        get() = typeFilter != "All" || activeOptionCount > 0

    val isAmountSorted: Boolean
        get() = sortOption == TransactionSortOption.AMOUNT_DESC || sortOption == TransactionSortOption.AMOUNT_ASC
}

internal fun applyTransactionFilters(
    txns: List<TransactionRow>,
    options: TransactionFilterOptions,
): List<TransactionRow> {
    // Hide legacy transfer transactions from the main list
    val nonTransfer = txns.filter { it.txn.type != "transfer" }
    val (startDate, endDate) = if (options.timeRangePreset == TimeRangePreset.ALL_TIME) {
        null to null
    } else {
        Calculations.getDateRangeForPreset(
            preset = options.timeRangePreset,
            customStart = options.customStartDate,
            customEnd = options.customEndDate,
        )
    }
    val typeParam = if (options.typeFilter == "All") null else options.typeFilter.lowercase()
    return Calculations.filterTransactions(
        txns = nonTransfer,
        startDate = startDate,
        endDate = endDate,
        type = typeParam,
        accountId = options.accountId,
        categoryId = options.categoryId,
        searchQuery = options.searchQuery,
        sortBy = options.sortOption.key,
        creditCardId = options.creditCardId,
    )
}

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val filter: String = "All",
    val filterOptions: TransactionFilterOptions = TransactionFilterOptions(),
    val transactions: List<TransactionRow> = emptyList(),
    val totalCount: Int = 0,
    val filteredIncome: Double = 0.0,
    val filteredExpense: Double = 0.0,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val creditCards: List<CreditCard> = emptyList(),
    val frameworkSnapshot: FrameworkMonthlySnapshot? = null,
)

class TransactionsViewModel(private val repository: MoneyRepository) : ViewModel() {
    private val filterOptions = MutableStateFlow(TransactionFilterOptions())

    val uiState: StateFlow<TransactionsUiState> = combine(
        filterOptions,
        repository.transactions,
        repository.accounts,
        repository.categories,
        repository.creditCards,
        repository.observeCurrentMonthFrameworkSnapshot(),
    ) { args: Array<Any?> ->
        val options = args[0] as TransactionFilterOptions
        @Suppress("UNCHECKED_CAST")
        val txns = args[1] as List<TransactionRow>
        @Suppress("UNCHECKED_CAST")
        val accounts = args[2] as List<Account>
        @Suppress("UNCHECKED_CAST")
        val categories = args[3] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val cards = args[4] as List<CreditCard>
        val fwSnapshot = args[5] as FrameworkMonthlySnapshot?

        val totalNonTransfer = txns.count { it.txn.type != "transfer" }
        val filtered = applyTransactionFilters(txns, options)
        val filteredIncome = filtered.filter { it.txn.type == "income" }.sumOf { it.txn.amount }
        val filteredExpense = filtered.filter { it.txn.type == "expense" }.sumOf { it.txn.amount }

        TransactionsUiState(
            isLoading = false,
            filter = options.typeFilter,
            filterOptions = options,
            transactions = filtered,
            totalCount = totalNonTransfer,
            filteredIncome = filteredIncome,
            filteredExpense = filteredExpense,
            accounts = accounts,
            categories = categories,
            creditCards = cards,
            frameworkSnapshot = fwSnapshot,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionsUiState())

    fun setFilter(name: String) {
        val currentCategories = uiState.value.categories
        filterOptions.update { current ->
            val selectedCategory = currentCategories.find { it.id == current.categoryId }
            val clearedCategoryId = if (
                name != "All" &&
                selectedCategory != null &&
                !selectedCategory.type.equals(name, ignoreCase = true)
            ) {
                null
            } else {
                current.categoryId
            }
            current.copy(typeFilter = name, categoryId = clearedCategoryId)
        }
    }

    fun setTimeRangePreset(preset: TimeRangePreset) {
        filterOptions.update { it.copy(timeRangePreset = preset) }
    }

    fun setCustomDateRange(startDate: String, endDate: String) {
        val ordered = if (startDate <= endDate) startDate to endDate else endDate to startDate
        filterOptions.update {
            it.copy(
                timeRangePreset = TimeRangePreset.CUSTOM,
                customStartDate = ordered.first,
                customEndDate = ordered.second,
            )
        }
    }

    fun setCategoryFilter(categoryId: Long?) {
        filterOptions.update { it.copy(categoryId = categoryId) }
    }

    fun setAccountFilter(accountId: Long?) {
        filterOptions.update {
            it.copy(
                accountId = accountId,
                creditCardId = if (accountId != null) null else it.creditCardId,
            )
        }
    }

    fun setCreditCardFilter(creditCardId: Long?) {
        filterOptions.update {
            it.copy(
                creditCardId = creditCardId,
                accountId = if (creditCardId != null) null else it.accountId,
            )
        }
    }

    fun setSearchQuery(query: String) {
        filterOptions.update { it.copy(searchQuery = query) }
    }

    fun setSortOption(sortOption: TransactionSortOption) {
        filterOptions.update { it.copy(sortOption = sortOption) }
    }

    fun applyFilterOptions(options: TransactionFilterOptions) {
        filterOptions.value = options
    }

    fun resetFilters() {
        filterOptions.value = TransactionFilterOptions()
    }

    fun addTransaction(
        accountId: Long?,
        type: String,
        amount: Double,
        txnDate: String,
        categoryId: Long?,
        toAccountId: Long?,
        creditCardId: Long?,
        note: String,
    ) {
        viewModelScope.launch {
            repository.addTransaction(accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note)
        }
    }

    fun updateTransaction(
        id: Long,
        accountId: Long?,
        type: String,
        amount: Double,
        txnDate: String,
        categoryId: Long?,
        toAccountId: Long?,
        creditCardId: Long?,
        note: String,
    ) {
        viewModelScope.launch {
            repository.updateTransaction(id, accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }
}
