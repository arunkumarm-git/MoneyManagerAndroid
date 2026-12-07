package com.moneymanagement.app.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.data.BudgetFramework
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.settings.AppSettings
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val incomeCategories: List<Category> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val spendByCategory: Map<Long, Double> = emptyMap(),
    val activeFrameworkId: String = FrameworkEngine.FRAMEWORK_VEDIC_ID,
    val activeFramework: BudgetFramework? = null,
    val activeFrameworkName: String = "",
    val activeFrameworkBuckets: List<FrameworkBucket> = emptyList(),
    val bucketByCategoryId: Map<Long, FrameworkBucket> = emptyMap(),
)

class CategoriesViewModel(private val repository: MoneyRepository) : ViewModel() {
    val uiState: StateFlow<CategoriesUiState> = combine(
        repository.categories,
        repository.transactions,
        repository.budgetFrameworks,
        repository.frameworkBuckets,
        repository.categoryBucketMappings,
        AppSettings.activeFrameworkId,
    ) { args: Array<Any> ->
        @Suppress("UNCHECKED_CAST")
        val categories = args[0] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val txns = args[1] as List<com.moneymanagement.app.data.TransactionRow>
        @Suppress("UNCHECKED_CAST")
        val frameworks = args[2] as List<com.moneymanagement.app.data.BudgetFramework>
        @Suppress("UNCHECKED_CAST")
        val allBuckets = args[3] as List<FrameworkBucket>
        @Suppress("UNCHECKED_CAST")
        val mappings = args[4] as List<com.moneymanagement.app.data.CategoryBucketMapping>
        val activeFwIdPref = args[5] as String

        val today = LocalDate.now()
        val breakdown = Calculations.categoryBreakdown(txns, categories, today.year, today.monthValue, "expense")
            .associate { it.categoryId to it.total }

        val activeFramework = frameworks.find { it.id == activeFwIdPref } ?: frameworks.firstOrNull()
        val activeFwId = activeFramework?.id ?: activeFwIdPref
        val activeBuckets = allBuckets
            .filter { it.frameworkId == activeFwId }
            .sortedWith(compareBy<FrameworkBucket> { it.sortOrder }.thenBy { it.id })
        val bucketById = activeBuckets.associateBy { it.id }
        val bucketByCatId = mappings
            .filter { it.frameworkId == activeFwId }
            .mapNotNull { m -> bucketById[m.bucketId]?.let { b -> m.categoryId to b } }
            .toMap()

        CategoriesUiState(
            incomeCategories = categories.filter { it.type == "income" },
            expenseCategories = categories.filter { it.type == "expense" },
            spendByCategory = breakdown,
            activeFrameworkId = activeFwId,
            activeFramework = activeFramework,
            activeFrameworkName = activeFramework?.name ?: "",
            activeFrameworkBuckets = activeBuckets,
            bucketByCategoryId = bucketByCatId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CategoriesUiState())

    fun addCategory(name: String, type: String, monthlyBudget: Double?, bucketId: Long? = null) {
        viewModelScope.launch {
            val newId = repository.addCategory(name, type, monthlyBudget)
            if (bucketId != null && type.equals("expense", ignoreCase = true)) {
                repository.setCategoryBucketMapping(uiState.value.activeFrameworkId, newId, bucketId)
            }
        }
    }

    fun updateCategory(id: Long, name: String, type: String, monthlyBudget: Double?, bucketId: Long? = null) {
        viewModelScope.launch {
            repository.updateCategory(id, name, type, monthlyBudget)
            if (bucketId != null && type.equals("expense", ignoreCase = true)) {
                repository.setCategoryBucketMapping(uiState.value.activeFrameworkId, id, bucketId)
            }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { repository.deleteCategory(id) }
    }
}
