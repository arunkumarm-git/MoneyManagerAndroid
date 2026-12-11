package com.moneymanagement.app.ui.cards

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.DEFAULT_TRANSACTION_TAGS
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.notifications.NotificationHelper
import com.moneymanagement.app.ui.recurring.RecurringScheduleDraft
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CreditCardsViewModel(private val repository: MoneyRepository) : ViewModel() {

    val cards: StateFlow<List<CreditCard>> = repository.creditCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<Account>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingBills: StateFlow<List<CreditCard>> = repository.upcomingCreditCardBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionRow>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringTransactions: StateFlow<List<RecurringTransaction>> = repository.recurringTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val frameworkSnapshot: StateFlow<FrameworkMonthlySnapshot?> = repository.observeCurrentMonthFrameworkSnapshot()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val availableTags: StateFlow<List<String>> = repository.transactions
        .map { Calculations.collectAvailableTags(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_TRANSACTION_TAGS)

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
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun linkLastFourToCard(cardId: Long, lastFour: String?) {
        viewModelScope.launch {
            repository.updateCreditCardLastFour(cardId, lastFour)
        }
    }

    fun addCreditCard(
        cardName: String,
        bankName: String,
        lastFourDigits: String?,
        creditLimit: Double,
        currentBalance: Double,
        totalDue: Double,
        minDue: Double,
        dueDate: String?,
        billingCycleDay: Int?,
        colorHex: String,
        linkedAccountId: Long?,
    ) {
        viewModelScope.launch {
            repository.addCreditCard(
                cardName = cardName,
                bankName = bankName,
                lastFourDigits = lastFourDigits,
                creditLimit = creditLimit,
                currentBalance = currentBalance,
                totalDue = totalDue,
                minDue = minDue,
                dueDate = dueDate,
                billingCycleDay = billingCycleDay,
                colorHex = colorHex,
                linkedAccountId = linkedAccountId,
            )
        }
    }

    fun updateCreditCard(
        id: Long,
        cardName: String,
        bankName: String,
        lastFourDigits: String?,
        creditLimit: Double,
        currentBalance: Double,
        totalDue: Double,
        minDue: Double,
        dueDate: String?,
        isPaid: Boolean,
        billingCycleDay: Int?,
        colorHex: String,
        linkedAccountId: Long?,
        notifyContext: Context? = null,
    ) {
        viewModelScope.launch {
            repository.updateCreditCard(
                id = id,
                cardName = cardName,
                bankName = bankName,
                lastFourDigits = lastFourDigits,
                creditLimit = creditLimit,
                currentBalance = currentBalance,
                totalDue = totalDue,
                minDue = minDue,
                dueDate = dueDate,
                isPaid = isPaid,
                billingCycleDay = billingCycleDay,
                colorHex = colorHex,
                linkedAccountId = linkedAccountId,
            )
            if (notifyContext != null) {
                NotificationHelper.checkAndNotifyCardUtilization(notifyContext.applicationContext, repository, id)
            }
        }
    }

    fun markBillPaid(
        cardId: Long,
        isPaid: Boolean,
        payFromAccountId: Long? = null,
        amount: Double? = null,
        settledEmiIds: List<Long> = emptyList(),
    ) {
        viewModelScope.launch {
            repository.markCreditCardBillPaid(cardId, isPaid, payFromAccountId, amount, settledEmiIds)
        }
    }

    fun deleteCard(cardId: Long) {
        viewModelScope.launch {
            repository.deleteCreditCard(cardId)
        }
    }

    fun addCardRecurringSchedule(draft: RecurringScheduleDraft) {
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
        }
    }

    fun updateCardRecurringSchedule(id: Long, draft: RecurringScheduleDraft) {
        viewModelScope.launch {
            repository.updateRecurringTransaction(
                id = id,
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

    fun toggleRecurringActive(id: Long, active: Boolean) {
        viewModelScope.launch {
            repository.toggleRecurringActive(id, active)
        }
    }

    fun deleteRecurringSchedule(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurringTransaction(id)
        }
    }

    fun recordRecurringInstallmentNow(
        item: RecurringTransaction,
        notifyContext: Context? = null,
    ) {
        viewModelScope.launch {
            val posted = repository.recordRecurringInstallmentNow(item.id)
            if (posted && notifyContext != null && item.creditCardId != null) {
                NotificationHelper.checkAndNotifyCardUtilization(
                    notifyContext.applicationContext,
                    repository,
                    item.creditCardId,
                )
            }
        }
    }
}
