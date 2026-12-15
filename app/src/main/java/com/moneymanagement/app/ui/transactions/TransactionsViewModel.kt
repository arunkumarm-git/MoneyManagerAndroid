package com.moneymanagement.app.ui.transactions

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.DEFAULT_TRANSACTION_TAGS
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.TimeRangePreset
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.notifications.NotificationHelper
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.recurring.RecurringScheduleDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Transfer removed from user-facing filter list
val TRANSACTION_FILTERS = listOf("All", "Income", "Expense")

enum class TransactionSortOption(
    val key: String,
    val label: String,
    @StringRes val labelRes: Int,
) {
    DATE_DESC("DATE_DESC", "Newest First", R.string.sort_newest_first),
    DATE_ASC("DATE_ASC", "Oldest First", R.string.sort_oldest_first),
    AMOUNT_DESC("AMOUNT_DESC", "Highest Amount", R.string.sort_highest_amount),
    AMOUNT_ASC("AMOUNT_ASC", "Lowest Amount", R.string.sort_lowest_amount),
}

data class TransactionFilterOptions(
    val typeFilter: String = "All",
    val timeRangePreset: TimeRangePreset = TimeRangePreset.ALL_TIME,
    val customStartDate: String? = null,
    val customEndDate: String? = null,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val creditCardId: Long? = null,
    val tagFilter: String? = null,
    val searchQuery: String = "",
    val sortOption: TransactionSortOption = TransactionSortOption.DATE_DESC,
) {
    val activeOptionCount: Int
        get() = listOf(
            timeRangePreset != TimeRangePreset.ALL_TIME,
            categoryId != null,
            accountId != null || creditCardId != null,
            tagFilter != null,
            sortOption != TransactionSortOption.DATE_DESC,
            searchQuery.isNotBlank(),
        ).count { it }

    val sheetFilterCount: Int
        get() = listOf(
            timeRangePreset != TimeRangePreset.ALL_TIME,
            categoryId != null,
            accountId != null || creditCardId != null,
            tagFilter != null,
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
    localizedCategoryName: ((String) -> String)? = null,
    localizedAccountName: ((String) -> String)? = null,
    localizedTagName: ((String) -> String)? = null,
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
        tag = options.tagFilter,
        localizedCategoryName = localizedCategoryName,
        localizedAccountName = localizedAccountName,
        localizedTagName = localizedTagName,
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
    val availableTags: List<String> = DEFAULT_TRANSACTION_TAGS,
    val recurringTransactions: List<RecurringTransaction> = emptyList(),
    val recentCategoryIds: List<Long> = emptyList(),
)

class TransactionsViewModel(private val repository: MoneyRepository) : ViewModel() {
    private val filterOptions = MutableStateFlow(TransactionFilterOptions())
    private val _searchQueryInput = MutableStateFlow("")
    val searchQueryInput: StateFlow<String> = _searchQueryInput.asStateFlow()
    private var appContext: Context? = null

    fun attachLocalizedContext(context: Context) {
        appContext = context.applicationContext
    }

    @OptIn(FlowPreview::class)
    private val debouncedSearchQuery = _searchQueryInput
        .debounce { query -> if (query.isEmpty()) 0L else 180L }
        .distinctUntilChanged()

    private val effectiveFilterOptions = combine(
        filterOptions,
        debouncedSearchQuery,
    ) { options, query ->
        if (options.searchQuery == query) options else options.copy(searchQuery = query)
    }.distinctUntilChanged()

    val uiState: StateFlow<TransactionsUiState> = combine(
        effectiveFilterOptions,
        repository.transactions,
        repository.accounts,
        repository.categories,
        repository.creditCards,
        repository.observeCurrentMonthFrameworkSnapshot(),
        repository.recurringTransactions,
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
        @Suppress("UNCHECKED_CAST")
        val recurringTransactions = args[6] as List<RecurringTransaction>

        val totalNonTransfer = txns.count { it.txn.type != "transfer" }
        val ctx = appContext
        val filtered = applyTransactionFilters(
            txns = txns,
            options = options,
            localizedCategoryName = ctx?.let { c -> { name -> DisplayNameMapper.categoryName(c, name) } },
            localizedAccountName = ctx?.let { c -> { name -> DisplayNameMapper.accountName(c, name) } },
            localizedTagName = ctx?.let { c -> { tag -> DisplayNameMapper.tagName(c, tag) } },
        )
        val filteredIncome = filtered.filter { it.txn.type == "income" }.sumOf { it.txn.amount }
        val filteredExpense = filtered.filter { it.txn.type == "expense" }.sumOf { it.txn.amount }
        val recentCategoryIds = txns
            .asSequence()
            .filter { it.txn.type != "transfer" && it.txn.categoryId != null }
            .mapNotNull { it.txn.categoryId }
            .distinct()
            .take(6)
            .toList()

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
            availableTags = Calculations.collectAvailableTags(txns),
            recurringTransactions = recurringTransactions,
            recentCategoryIds = recentCategoryIds,
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionsUiState())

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

    fun setTagFilter(tag: String?) {
        filterOptions.update { it.copy(tagFilter = tag?.trim()?.takeIf { t -> t.isNotEmpty() }) }
    }

    fun setSearchQuery(query: String) {
        _searchQueryInput.value = query
    }

    fun setSortOption(sortOption: TransactionSortOption) {
        filterOptions.update { it.copy(sortOption = sortOption) }
    }

    fun applyFilterOptions(options: TransactionFilterOptions) {
        _searchQueryInput.value = options.searchQuery
        filterOptions.value = options
    }

    fun resetFilters() {
        _searchQueryInput.value = ""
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
        tags: String = "",
        notifyContext: Context? = null,
    ) {
        viewModelScope.launch {
            repository.addTransaction(accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags)
            if (notifyContext != null && type == "expense" && creditCardId != null) {
                NotificationHelper.checkAndNotifyCardUtilization(notifyContext.applicationContext, repository, creditCardId)
            }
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
        tags: String = "",
        notifyContext: Context? = null,
    ) {
        viewModelScope.launch {
            repository.updateTransaction(id, accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags)
            if (notifyContext != null && type == "expense" && creditCardId != null) {
                NotificationHelper.checkAndNotifyCardUtilization(notifyContext.applicationContext, repository, creditCardId)
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }

    fun addRecurringSchedule(draft: RecurringScheduleDraft, notifyContext: Context? = null) {
        viewModelScope.launch {
            repository.addRecurringTransaction(
                accountId = draft.accountId,
                toAccountId = null,
                creditCardId = draft.creditCardId,
                categoryId = draft.categoryId,
                type = draft.type,
                amount = draft.amount,
                frequency = draft.frequency,
                scheduleKind = draft.scheduleKind,
                totalInstallments = draft.totalInstallments,
                completedInstallments = draft.completedInstallments,
                principalAmount = draft.principalAmount,
                interestRateApr = draft.interestRateApr,
                startDate = draft.startDate,
                nextDueDate = draft.nextDueDate,
                note = draft.note,
                autoApply = draft.autoApply,
                isActive = draft.isActive,
                blocksCardLimit = draft.blocksCardLimit,
            )
            if (notifyContext != null && draft.creditCardId != null) {
                NotificationHelper.checkAndNotifyCardUtilization(
                    notifyContext.applicationContext,
                    repository,
                    draft.creditCardId,
                )
            }
        }
    }

    fun convertTransactionToEmi(
        transactionId: Long,
        creditCardId: Long,
        categoryId: Long?,
        monthlyAmount: Double,
        totalInstallments: Int,
        principalAmount: Double?,
        interestRateApr: Double?,
        firstDueDate: String,
        note: String?,
        autoApply: Boolean,
        blocksCardLimit: Boolean,
        notifyContext: Context? = null,
    ) {
        viewModelScope.launch {
            repository.convertCardTransactionToEmi(
                transactionId = transactionId,
                creditCardId = creditCardId,
                categoryId = categoryId,
                monthlyAmount = monthlyAmount,
                totalInstallments = totalInstallments,
                principalAmount = principalAmount,
                interestRateApr = interestRateApr,
                firstDueDate = firstDueDate,
                note = note,
                autoApply = autoApply,
                blocksCardLimit = blocksCardLimit,
            )
            if (notifyContext != null) {
                NotificationHelper.checkAndNotifyCardUtilization(
                    notifyContext.applicationContext,
                    repository,
                    creditCardId,
                )
            }
        }
    }
}
