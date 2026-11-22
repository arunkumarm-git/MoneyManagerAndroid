package com.moneymanagement.app.ui.debts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Debt
import com.moneymanagement.app.data.DebtPayoffStrategy
import com.moneymanagement.app.data.DebtSimulationInput
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.StrategyComparison
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DebtPayoffViewModel(private val repository: MoneyRepository) : ViewModel() {

    val debts: StateFlow<List<Debt>> = repository.debts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedStrategy = MutableStateFlow(DebtPayoffStrategy.AVALANCHE)
    val selectedStrategy: StateFlow<DebtPayoffStrategy> = _selectedStrategy

    private val _customMonthlyBudget = MutableStateFlow<Double?>(null)
    val customMonthlyBudget: StateFlow<Double?> = _customMonthlyBudget

    val comparison: StateFlow<StrategyComparison?> = combine(
        debts,
        _customMonthlyBudget,
    ) { debtList, customBudget ->
        if (debtList.isEmpty()) return@combine null

        val inputs = debtList.map {
            DebtSimulationInput(
                id = it.id,
                name = it.name,
                debtType = it.debtType,
                balance = it.balance,
                interestRateApr = it.interestRateApr,
                minPayment = if (it.minPayment > 0.0) it.minPayment else (it.balance * 0.03).coerceAtLeast(500.0),
                colorHex = it.colorHex,
            )
        }

        val totalMin = inputs.sumOf { it.minPayment }
        val budget = (customBudget ?: (totalMin + (totalMin * 0.30).coerceAtLeast(2000.0))).coerceAtLeast(totalMin)

        Calculations.compareDebtPayoffStrategies(inputs, budget)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setStrategy(strategy: DebtPayoffStrategy) {
        _selectedStrategy.value = strategy
    }

    fun setMonthlyBudget(budget: Double?) {
        _customMonthlyBudget.value = budget
    }

    fun addDebt(
        name: String,
        debtType: String,
        balance: Double,
        apr: Double,
        minPayment: Double,
        colorHex: String,
    ) {
        viewModelScope.launch {
            repository.addDebt(
                name = name,
                debtType = debtType,
                balance = balance,
                interestRateApr = apr,
                minPayment = minPayment,
                colorHex = colorHex,
            )
        }
    }

    fun updateDebt(
        id: Long,
        name: String,
        debtType: String,
        balance: Double,
        apr: Double,
        minPayment: Double,
        colorHex: String,
    ) {
        viewModelScope.launch {
            repository.updateDebt(
                id = id,
                name = name,
                debtType = debtType,
                balance = balance,
                interestRateApr = apr,
                minPayment = minPayment,
                colorHex = colorHex,
            )
        }
    }

    fun deleteDebt(id: Long) {
        viewModelScope.launch {
            repository.deleteDebt(id)
        }
    }

    fun syncFromCreditCards(onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.syncDebtsFromCreditCards()
            onComplete(count)
        }
    }
}
