package com.moneymanagement.app.ui.framework

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.BudgetFramework
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CategoryBucketMapping
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.settings.AppSettings
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FrameworkPlannerUiState(
    val viewYear: Int = LocalDate.now().year,
    val viewMonth: Int = LocalDate.now().monthValue,
    val frameworks: List<BudgetFramework> = emptyList(),
    val allBuckets: List<FrameworkBucket> = emptyList(),
    val allMappings: List<CategoryBucketMapping> = emptyList(),
    val activeFrameworkId: String = FrameworkEngine.FRAMEWORK_VEDIC_ID,
    val activeSnapshot: FrameworkMonthlySnapshot? = null,
    val frameworkPreviews: Map<String, FrameworkMonthlySnapshot> = emptyMap(),
    val missingStarterCategories: List<String> = emptyList(),
    val incomeOverride: Double = 0.0,
    val capByLiquidity: Boolean = true,
    val includeUpcomingBills: Boolean = true,
    val countUnspentAsWealthBucket: Boolean = true,
    val isFrameworkConfigured: Boolean = false,
)

private data class PlannerSettings(
    val activeFrameworkId: String,
    val isConfigured: Boolean,
    val incomeOverride: Double,
    val capByLiquidity: Boolean,
    val includeBills: Boolean,
    val countUnspentAsWealth: Boolean,
)

private data class PlannerCoreData(
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<TransactionRow>,
    val recurring: List<RecurringTransaction>,
    val creditCards: List<CreditCard>,
)

private data class PlannerFrameworkData(
    val frameworks: List<BudgetFramework>,
    val buckets: List<FrameworkBucket>,
    val mappings: List<CategoryBucketMapping>,
)

class FrameworkPlannerViewModel(private val repository: MoneyRepository) : ViewModel() {
    private val today = LocalDate.now()
    private val _viewYear = MutableStateFlow(today.year)
    private val _viewMonth = MutableStateFlow(today.monthValue)

    private val settingsFlow = combine(
        AppSettings.activeFrameworkId,
        AppSettings.isFrameworkConfigured,
        AppSettings.monthlyIncomeOverride,
        AppSettings.safeToSpendCapByLiquidity,
        AppSettings.safeToSpendIncludeBills,
        AppSettings.countUnspentAsWealthBucket,
    ) { args: Array<Any> ->
        PlannerSettings(
            activeFrameworkId = args[0] as String,
            isConfigured = args[1] as Boolean,
            incomeOverride = args[2] as Double,
            capByLiquidity = args[3] as Boolean,
            includeBills = args[4] as Boolean,
            countUnspentAsWealth = args[5] as Boolean,
        )
    }

    private val coreDataFlow = combine(
        repository.accounts,
        repository.categories,
        repository.transactions,
        repository.recurringTransactions,
        repository.creditCards,
    ) { accounts, categories, txns, recurring, cards ->
        PlannerCoreData(
            accounts = accounts,
            categories = categories,
            transactions = txns,
            recurring = recurring,
            creditCards = cards,
        )
    }

    private val frameworkDataFlow = combine(
        repository.budgetFrameworks,
        repository.frameworkBuckets,
        repository.categoryBucketMappings,
    ) { frameworks, buckets, mappings ->
        PlannerFrameworkData(
            frameworks = frameworks,
            buckets = buckets,
            mappings = mappings,
        )
    }

    val uiState: StateFlow<FrameworkPlannerUiState> = combine(
        _viewYear,
        _viewMonth,
        settingsFlow,
        coreDataFlow,
        frameworkDataFlow,
    ) { year, month, settings, core, fwData ->
        val referenceDate = LocalDate.now()
        val previews = fwData.frameworks.mapNotNull { fw ->
            val buckets = fwData.buckets.filter { it.frameworkId == fw.id }
            if (buckets.isEmpty()) return@mapNotNull null
            val snapshot = Calculations.evaluateFrameworkMonth(
                framework = fw,
                buckets = buckets,
                mappings = fwData.mappings,
                categories = core.categories,
                txns = core.transactions,
                recurringTransactions = core.recurring,
                creditCards = core.creditCards,
                accounts = core.accounts,
                year = year,
                month = month,
                referenceDate = referenceDate,
                incomeOverride = settings.incomeOverride,
                includeUpcomingBills = settings.includeBills,
                capByLiquidity = settings.capByLiquidity,
                countUnspentAsWealthBucket = settings.countUnspentAsWealth,
            )
            fw.id to snapshot
        }.toMap()

        val resolvedActiveId = previews[settings.activeFrameworkId]?.framework?.id
            ?: fwData.frameworks.firstOrNull()?.id
            ?: settings.activeFrameworkId

        val existingExpenseNames = core.categories
            .filter { it.type.equals("expense", ignoreCase = true) }
            .map { it.name.trim().lowercase() }
            .toSet()

        val missingStarters = FrameworkEngine.starterCategoriesForFramework(resolvedActiveId)
            .map { it.first }
            .filter { it.trim().lowercase() !in existingExpenseNames }

        FrameworkPlannerUiState(
            viewYear = year,
            viewMonth = month,
            frameworks = fwData.frameworks,
            allBuckets = fwData.buckets,
            allMappings = fwData.mappings,
            activeFrameworkId = resolvedActiveId,
            activeSnapshot = previews[resolvedActiveId],
            frameworkPreviews = previews,
            missingStarterCategories = missingStarters,
            incomeOverride = settings.incomeOverride,
            capByLiquidity = settings.capByLiquidity,
            includeUpcomingBills = settings.includeBills,
            countUnspentAsWealthBucket = settings.countUnspentAsWealth,
            isFrameworkConfigured = settings.isConfigured,
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FrameworkPlannerUiState())

    fun changeMonth(delta: Int) {
        var m = _viewMonth.value + delta
        var y = _viewYear.value
        when {
            m < 1 -> {
                m = 12
                y -= 1
            }
            m > 12 -> {
                m = 1
                y += 1
            }
        }
        _viewYear.value = y
        _viewMonth.value = m
    }

    fun selectFramework(frameworkId: String) {
        AppSettings.setActiveFrameworkId(frameworkId, markConfigured = true)
    }

    fun setMonthlyIncomeOverride(amount: Double) {
        AppSettings.setMonthlyIncomeOverride(amount)
    }

    fun setCapByLiquidity(enabled: Boolean) {
        AppSettings.setSafeToSpendCapByLiquidity(enabled)
    }

    fun setIncludeUpcomingBills(enabled: Boolean) {
        AppSettings.setSafeToSpendIncludeBills(enabled)
    }

    fun setCountUnspentAsWealth(enabled: Boolean) {
        AppSettings.setCountUnspentAsWealthBucket(enabled)
    }

    fun assignCategoryToBucket(categoryId: Long, bucketId: Long) {
        val activeId = uiState.value.activeFrameworkId
        viewModelScope.launch {
            repository.setCategoryBucketMapping(activeId, categoryId, bucketId)
        }
    }

    fun addMissingStarterCategories() {
        val activeId = uiState.value.activeFrameworkId
        viewModelScope.launch {
            repository.seedStarterCategoriesForFramework(activeId)
        }
    }

    fun createCustomFramework(
        name: String,
        description: String,
        buckets: List<FrameworkBucket>,
    ) {
        viewModelScope.launch {
            val newId = repository.createCustomFramework(name, description, buckets)
            AppSettings.setActiveFrameworkId(newId, markConfigured = true)
        }
    }

    fun updateCustomFramework(
        frameworkId: String,
        name: String,
        description: String,
        buckets: List<FrameworkBucket>,
    ) {
        viewModelScope.launch {
            repository.updateCustomFramework(frameworkId, name, description, buckets)
        }
    }

    fun deleteCustomFramework(frameworkId: String) {
        viewModelScope.launch {
            val wasActive = uiState.value.activeFrameworkId == frameworkId
            repository.deleteCustomFramework(frameworkId)
            if (wasActive) {
                AppSettings.setActiveFrameworkId(FrameworkEngine.FRAMEWORK_VEDIC_ID, markConfigured = true)
            }
        }
    }
}
