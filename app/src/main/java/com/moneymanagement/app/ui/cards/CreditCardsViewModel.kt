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
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.notifications.NotificationHelper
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
    ) {
        viewModelScope.launch {
            repository.markCreditCardBillPaid(cardId, isPaid, payFromAccountId, amount)
        }
    }

    fun deleteCard(cardId: Long) {
        viewModelScope.launch {
            repository.deleteCreditCard(cardId)
        }
    }
}
