package com.moneymanagement.app.ui.sms

import android.content.Context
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
import com.moneymanagement.app.data.SmsInbox
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.notifications.NotificationHelper
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.sms.SmsParser
import com.moneymanagement.app.sms.SmsScanStage
import com.moneymanagement.app.sms.SmsSyncManager
import com.moneymanagement.app.ui.common.UiText
import com.moneymanagement.app.ui.recurring.RecurringScheduleDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SmsInboxUiState(
    val pendingList: List<SmsInbox> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val isScanning: Boolean = false,
    val scanResultCount: Int? = null,
    val selectedScanDays: Int = 30,
)

class SmsInboxViewModel(private val repository: MoneyRepository) : ViewModel() {

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanStage = MutableStateFlow<SmsScanStage?>(null)
    val scanStage: StateFlow<SmsScanStage?> = _scanStage.asStateFlow()

    private val _approvedSessionCount = MutableStateFlow(0)
    val approvedSessionCount: StateFlow<Int> = _approvedSessionCount.asStateFlow()

    private val _selectedScanDays = MutableStateFlow(30)
    val selectedScanDays: StateFlow<Int> = _selectedScanDays.asStateFlow()

    private val _scanMessage = MutableStateFlow<UiText?>(null)
    val scanMessage: StateFlow<UiText?> = _scanMessage.asStateFlow()

    val pendingSms: StateFlow<List<SmsInbox>> = repository.pendingSms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<Account>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditCards: StateFlow<List<CreditCard>> = repository.creditCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringTransactions: StateFlow<List<RecurringTransaction>> = repository.recurringTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val frameworkSnapshot: StateFlow<FrameworkMonthlySnapshot?> = repository.observeCurrentMonthFrameworkSnapshot()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val availableTags: StateFlow<List<String>> = repository.transactions
        .map { Calculations.collectAvailableTags(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_TRANSACTION_TAGS)

    fun setScanDays(days: Int) {
        _selectedScanDays.value = days
    }

    fun approveSms(
        sms: SmsInbox,
        accountId: Long?,
        categoryId: Long?,
        toAccountId: Long? = null,
        note: String? = null,
        creditCardId: Long? = null,
        overrideType: String? = null,
        overrideAmount: Double? = null,
        overrideTxnDate: String? = null,
        tags: String? = null,
        defaultNote: String = "SMS Transaction",
        notifyContext: Context? = null,
    ) {
        viewModelScope.launch {
            val resolvedType = overrideType ?: sms.type
            val resolvedTags = tags ?: SmsParser.mergeCardTag(sms.suggestedTags, resolvedType == "expense" && creditCardId != null)
            repository.approveSms(
                smsId = sms.id,
                accountId = accountId,
                categoryId = categoryId,
                toAccountId = toAccountId,
                type = resolvedType,
                amount = overrideAmount ?: sms.amount,
                txnDate = overrideTxnDate ?: sms.txnDate,
                note = note ?: sms.merchantOrNote ?: defaultNote,
                creditCardId = creditCardId,
                tags = resolvedTags,
            )
            if (notifyContext != null && resolvedType == "expense" && creditCardId != null) {
                NotificationHelper.checkAndNotifyCardUtilization(notifyContext.applicationContext, repository, creditCardId)
            }
            _approvedSessionCount.value += 1
        }
    }

    fun approveAll(
        defaultAccountId: Long,
        defaultNote: String = "SMS Transaction",
        notifyContext: Context? = null,
    ) {
        viewModelScope.launch {
            val list = pendingSms.value
            val cards = creditCards.value
            val fallbackAccId = preferredDefaultAccount(accounts.value)?.id ?: defaultAccountId
            val notifiedCards = mutableSetOf<Long>()

            for (sms in list) {
                val matchedCat = categories.value.find {
                    it.name.equals(sms.suggestedCategory, ignoreCase = true) &&
                    it.type.equals(sms.type, ignoreCase = true)
                } ?: categories.value.find {
                    (it.name.equals("Other", ignoreCase = true) || catFallbackMatch(it.name)) &&
                    it.type.equals(sms.type, ignoreCase = true)
                }
                val matchedCard = SmsParser.findMatchingCreditCard(
                    creditCards = cards,
                    accountReference = sms.accountReference,
                    rawBody = sms.rawBody,
                    type = sms.type,
                    suggestedCreditCardId = sms.suggestedCreditCardId,
                )
                val mergedTags = SmsParser.mergeCardTag(sms.suggestedTags, matchedCard != null)
                repository.approveSms(
                    smsId = sms.id,
                    accountId = if (matchedCard != null) null else (sms.suggestedAccountId ?: fallbackAccId),
                    categoryId = matchedCat?.id,
                    toAccountId = null,
                    type = sms.type,
                    amount = sms.amount,
                    txnDate = sms.txnDate,
                    note = sms.merchantOrNote ?: defaultNote,
                    creditCardId = matchedCard?.id,
                    tags = mergedTags,
                )
                matchedCard?.id?.let { notifiedCards.add(it) }
            }
            if (notifyContext != null) {
                val appContext = notifyContext.applicationContext
                notifiedCards.forEach { cardId ->
                    NotificationHelper.checkAndNotifyCardUtilization(appContext, repository, cardId)
                }
            }
            _approvedSessionCount.value += list.size
        }
    }

    private fun catFallbackMatch(name: String): Boolean =
        name.equals("Other", ignoreCase = true) ||
            name.equals("Others", ignoreCase = true) ||
            name.equals("Other Income", ignoreCase = true)

    fun dismissSms(smsId: Long) {
        viewModelScope.launch {
            repository.dismissSms(smsId)
        }
    }

    fun scanPastSms(context: Context, days: Int = _selectedScanDays.value) {
        viewModelScope.launch {
            _isScanning.value = true
            _scanStage.value = SmsScanStage.READING_INBOX
            _scanMessage.value = null
            try {
                var highestStageOrdinal = 0
                val stats = SmsSyncManager.scanHistoricalSmsDetailed(context, repository, days) { stage ->
                    if (stage.ordinal > highestStageOrdinal) {
                        highestStageOrdinal = stage.ordinal
                    }
                }
                // Labor Illusion: walk through remaining stages briskly so users see verification steps clearly
                for (stage in SmsScanStage.entries) {
                    _scanStage.value = stage
                    delay(260L)
                }
                val totalFound = stats.transactionsFound + stats.billsFound
                _scanMessage.value = if (totalFound > 0) {
                    UiText.Plural(
                        R.plurals.sms_scan_found_items,
                        totalFound,
                        stats.messagesScanned,
                        days,
                        totalFound,
                    )
                } else if (stats.messagesScanned > 0) {
                    UiText.Res(R.string.sms_scan_none_found, stats.messagesScanned, days)
                } else {
                    UiText.Res(R.string.sms_scan_no_sms, days)
                }
            } catch (e: Exception) {
                _scanMessage.value = UiText.Res(R.string.sms_scan_error, e.localizedMessage ?: "")
            } finally {
                _isScanning.value = false
                _scanStage.value = null
            }
        }
    }

    fun clearScanMessage() {
        _scanMessage.value = null
    }

    fun linkLastFourToCard(cardId: Long, lastFour: String) {
        viewModelScope.launch {
            repository.updateCreditCardLastFour(cardId, lastFour)
        }
    }

    fun addRecurringSchedule(
        draft: RecurringScheduleDraft,
        smsId: Long? = null,
        notifyContext: Context? = null,
    ) {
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
            if (smsId != null) {
                repository.dismissSms(smsId)
            }
            if (notifyContext != null && draft.creditCardId != null) {
                NotificationHelper.checkAndNotifyCardUtilization(
                    notifyContext.applicationContext,
                    repository,
                    draft.creditCardId,
                )
            }
        }
    }
}

