package com.moneymanagement.app.ui.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.BudgetStatusRow
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.DEFAULT_TRANSACTION_TAGS
import com.moneymanagement.app.data.EmergencyFundAnalysis
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.MomentumSummary
import com.moneymanagement.app.data.PaymentReminder
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.StreakCalculator
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.notifications.NotificationHelper
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.recurring.RecurringScheduleDraft
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetWatchItem(
    val key: String,
    val isPillar: Boolean,
    val categoryId: Long? = null,
    val bucket: FrameworkBucket? = null,
    val categoryName: String? = null,
    val spent: Double,
    val limit: Double,
    val colorHex: String? = null,
) {
    val ratio: Double get() = if (limit > 0.0) spent / limit else 0.0
}

/**
 * Combines high-utilization (>=80%) spendable framework pillars and explicit category budgets
 * into a single prioritized list for the Dashboard Budget Watch section.
 */
fun buildBudgetWatchItems(
    budgetStatus: List<BudgetStatusRow>,
    frameworkSnapshot: FrameworkMonthlySnapshot?,
): List<BudgetWatchItem> {
    val pillarItems = frameworkSnapshot?.bucketStatuses.orEmpty()
        .filter { status ->
            !status.role.isProtected &&
                status.targetAmount > 0.0 &&
                (status.actualAmount / status.targetAmount) >= 0.8
        }
        .map { status ->
            BudgetWatchItem(
                key = "pillar-${status.bucket.frameworkId}-${status.bucket.id}",
                isPillar = true,
                bucket = status.bucket,
                spent = status.actualAmount,
                limit = status.targetAmount,
                colorHex = status.bucket.colorHex,
            )
        }

    val categoryItems = budgetStatus
        .filter { it.budget != null && it.budget > 0.0 && it.spent / it.budget >= 0.8 }
        .map { row ->
            BudgetWatchItem(
                key = "cat-${row.id}",
                isPillar = false,
                categoryId = row.id,
                categoryName = row.name,
                spent = row.spent,
                limit = row.budget!!,
            )
        }

    return (pillarItems + categoryItems)
        .sortedWith(compareByDescending<BudgetWatchItem> { it.ratio }.thenByDescending { it.isPillar }.thenBy { it.key })
}

data class DashboardUiState(
    val isLoading: Boolean = true,
    val totalBalance: Double = 0.0,
    val grossBalance: Double = 0.0,
    val creditCardDebt: Double = 0.0,
    val subtractCreditCardBalance: Boolean = false,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val monthNetSavings: Double = 0.0,
    val isMonthDeficit: Boolean = false,
    val budgetWatchItems: List<BudgetWatchItem> = emptyList(),
    val recentTransactions: List<TransactionRow> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val creditCards: List<CreditCard> = emptyList(),
    val emergencyAnalysis: EmergencyFundAnalysis? = null,
    val emergencyFundsCount: Int = 0,
    val frameworkSnapshot: FrameworkMonthlySnapshot? = null,
    val isFrameworkConfigured: Boolean = false,
    val availableTags: List<String> = DEFAULT_TRANSACTION_TAGS,
    val recurringTransactions: List<RecurringTransaction> = emptyList(),
    val upcomingPaymentReminders: List<PaymentReminder> = emptyList(),
    val wrappedPromptYearMonth: Pair<Int, Int>? = null,
    val momentumSummary: MomentumSummary = StreakCalculator.computeMomentum(emptyList(), emptySet()),
    val recentCategoryIds: List<Long> = emptyList(),
)

class DashboardViewModel(private val repository: MoneyRepository) : ViewModel() {
    val uiState: StateFlow<DashboardUiState> = combine(
        repository.accounts,
        repository.categories,
        repository.transactions,
        repository.creditCards,
        repository.emergencyFunds,
        AppSettings.emergencyTargetMonths,
        AppSettings.emergencyCustomTarget,
        AppSettings.emergencyExpenseOverride,
        repository.observeCurrentMonthFrameworkSnapshot(),
        AppSettings.isFrameworkConfigured,
        repository.recurringTransactions,
        repository.paymentReminders,
        AppSettings.lastDismissedWrappedMonth,
        AppSettings.subtractCreditCardOnDashboard,
        AppSettings.noSpendCheckInDates,
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val accounts = args[0] as List<Account>
        @Suppress("UNCHECKED_CAST")
        val categories = args[1] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val txns = args[2] as List<TransactionRow>
        @Suppress("UNCHECKED_CAST")
        val cards = args[3] as List<CreditCard>
        @Suppress("UNCHECKED_CAST")
        val emergencyFunds = args[4] as List<com.moneymanagement.app.data.EmergencyFundAllocation>
        val targetMonths = args[5] as Int
        val customTarget = args[6] as Double
        val expenseOverride = args[7] as Double
        val fwSnapshot = args[8] as FrameworkMonthlySnapshot?
        val isFrameworkConfigured = args[9] as Boolean
        @Suppress("UNCHECKED_CAST")
        val recurringTransactions = args[10] as List<RecurringTransaction>
        @Suppress("UNCHECKED_CAST")
        val allReminders = args[11] as List<PaymentReminder>
        val dismissedWrappedMonth = args[12] as String?
        val subtractCc = args[13] as Boolean
        @Suppress("UNCHECKED_CAST")
        val noSpendCheckIns = args[14] as Set<String>

        val today = LocalDate.now()
        val weekAhead = today.plusDays(7).toString()
        val upcomingPaymentReminders = allReminders.filter { rem ->
            rem.isActive && rem.nextDueDate <= weekAhead
        }

        val prevMonthDate = today.minusMonths(1)
        val prevYmKey = "%04d-%02d".format(prevMonthDate.year, prevMonthDate.monthValue)
        val prevMonthTxnCount = txns.count { row ->
            row.txn.txnDate.startsWith(prevYmKey)
        }
        val wrappedPrompt = if (
            today.dayOfMonth <= 7 &&
            prevMonthTxnCount >= 3 &&
            dismissedWrappedMonth != prevYmKey
        ) {
            prevMonthDate.year to prevMonthDate.monthValue
        } else {
            null
        }
        val gross = Calculations.totalBalance(accounts, txns)
        val ccDebt = cards.sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val total = if (subtractCc) gross - ccDebt else gross
        val (income, expense) = Calculations.monthSummary(txns, today.year, today.monthValue)
        val netSavings = income - expense
        val budgetStatus = Calculations.budgetStatus(categories, txns, today.year, today.monthValue)
        val alerts = buildBudgetWatchItems(budgetStatus, fwSnapshot)

        val efAnalysis = Calculations.calculateEmergencyFundMetrics(
            allocations = emergencyFunds,
            txns = txns,
            targetMonths = targetMonths,
            customTarget = customTarget,
            expenseOverride = expenseOverride,
        )
        val momentum = StreakCalculator.computeMomentum(
            transactions = txns,
            noSpendCheckInDates = noSpendCheckIns,
            today = today,
        )
        val recentCategoryIds = txns
            .asSequence()
            .filter { it.txn.type != "transfer" && it.txn.categoryId != null }
            .mapNotNull { it.txn.categoryId }
            .distinct()
            .take(6)
            .toList()

        DashboardUiState(
            isLoading = false,
            totalBalance = total,
            grossBalance = gross,
            creditCardDebt = ccDebt,
            subtractCreditCardBalance = subtractCc,
            monthIncome = income,
            monthExpense = expense,
            monthNetSavings = netSavings,
            isMonthDeficit = expense > income,
            budgetWatchItems = alerts,
            recentTransactions = txns.filter { it.txn.type != "transfer" }.take(8),
            accounts = accounts,
            categories = categories,
            creditCards = cards,
            emergencyAnalysis = efAnalysis,
            emergencyFundsCount = emergencyFunds.size,
            frameworkSnapshot = fwSnapshot,
            isFrameworkConfigured = isFrameworkConfigured,
            availableTags = Calculations.collectAvailableTags(txns),
            recurringTransactions = recurringTransactions,
            upcomingPaymentReminders = upcomingPaymentReminders,
            wrappedPromptYearMonth = wrappedPrompt,
            momentumSummary = momentum,
            recentCategoryIds = recentCategoryIds,
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    fun addTransaction(
        accountId: Long?,
        type: String,
        amount: Double,
        txnDate: String,
        categoryId: Long?,
        toAccountId: Long?,
        creditCardId: Long? = null,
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
        creditCardId: Long? = null,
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

    fun markPaymentReminderPaid(id: Long, amount: Double?, logTransaction: Boolean) {
        viewModelScope.launch {
            repository.markPaymentReminderPaid(
                id = id,
                paidAmount = amount,
                logTransaction = logTransaction,
            )
        }
    }

    fun snoozePaymentReminder(id: Long, days: Int = 1) {
        viewModelScope.launch {
            repository.snoozePaymentReminder(id = id, days = days)
        }
    }

    fun dismissWrappedPrompt(year: Int, month: Int) {
        AppSettings.dismissWrappedForMonth("%04d-%02d".format(year, month))
    }

    fun checkInNoSpendToday() {
        AppSettings.recordNoSpendCheckIn()
    }

    fun undoNoSpendCheckInToday() {
        AppSettings.removeNoSpendCheckIn()
    }
}
