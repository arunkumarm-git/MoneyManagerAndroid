package com.moneymanagement.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.formatMoney
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class CreditCardReminderWorker(
    private val context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = context.applicationContext as? MoneyManagerApplication ?: return Result.success()
        EntitlementManager.init(context)
        AppSettings.init(context)

        if (!AppSettings.creditCardAlertsEnabled.value || !EntitlementManager.hasProAccess) {
            return Result.success()
        }

        val localizedContext = LocaleHelper.localizedContext(context)
        NotificationHelper.createChannel(localizedContext)
        val repository = app.repository

        try {
            val allCards = repository.getAllCreditCards()
            val pendingCards = repository.getPendingCreditCardBills()
            val today = LocalDate.now()
            val currency = AppSettings.currencySymbol.value
            val accounts = repository.getAllAccounts()
            val transactions = repository.getAllTransactions()

            // 1. Over-limit, Critical & High utilization alerts across all cards
            for (card in allCards) {
                NotificationHelper.notifyCardUtilizationIfNeeded(localizedContext, card)
            }

            // 2. Due date & Bank account deficit alerts across pending bills
            for (card in pendingCards) {
                val dueStr = card.dueDate ?: continue
                val dueDate = runCatching { LocalDate.parse(dueStr) }.getOrNull() ?: continue
                val daysUntil = ChronoUnit.DAYS.between(today, dueDate)

                when {
                    daysUntil == 7L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = localizedContext,
                            title = localizedContext.getString(R.string.cc_notif_due_7d_title),
                            message = localizedContext.getString(
                                R.string.cc_notif_due_7d_msg,
                                card.cardName,
                                currency,
                                formatMoney(card.totalDue, 0),
                                dueStr,
                            ),
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil == 3L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = localizedContext,
                            title = localizedContext.getString(R.string.cc_notif_due_3d_title),
                            message = localizedContext.getString(
                                R.string.cc_notif_due_3d_msg,
                                card.cardName,
                                currency,
                                formatMoney(card.totalDue, 0),
                                dueStr,
                            ),
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil == 1L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = localizedContext,
                            title = localizedContext.getString(R.string.cc_notif_due_tomorrow_title),
                            message = localizedContext.getString(
                                R.string.cc_notif_due_tomorrow_msg,
                                card.cardName,
                                currency,
                                formatMoney(card.totalDue, 0),
                                dueStr,
                            ),
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil == 0L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = localizedContext,
                            title = localizedContext.getString(R.string.cc_notif_due_today_title),
                            message = localizedContext.getString(
                                R.string.cc_notif_due_today_msg,
                                card.cardName,
                                currency,
                                formatMoney(card.totalDue, 0),
                            ),
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil < 0L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = localizedContext,
                            title = localizedContext.getString(R.string.cc_notif_overdue_title),
                            message = localizedContext.getString(
                                R.string.cc_notif_overdue_msg,
                                card.cardName,
                                currency,
                                formatMoney(card.totalDue, 0),
                                dueStr,
                            ),
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                }

                // Check Linked Bank Account Deficit for upcoming bills
                if (AppSettings.ccDeficitAlertsEnabled.value && card.linkedAccountId != null && daysUntil in 0L..3L && card.totalDue > 0.0) {
                    val linkedAccount = accounts.find { it.id == card.linkedAccountId }
                    if (linkedAccount != null) {
                        val bankBal = Calculations.calculateAccountBalance(linkedAccount, transactions)
                        if (bankBal < card.totalDue) {
                            val deficit = card.totalDue - bankBal
                            val accDisplayName = DisplayNameMapper.accountName(localizedContext, linkedAccount.name)
                            NotificationHelper.showCreditCardNotification(
                                context = localizedContext,
                                title = localizedContext.getString(R.string.cc_notif_low_bal_title, card.cardName),
                                message = localizedContext.getString(
                                    R.string.cc_notif_low_bal_msg,
                                    accDisplayName,
                                    currency,
                                    formatMoney(bankBal, 0),
                                    formatMoney(card.totalDue, 0),
                                    formatMoney(deficit, 0),
                                ),
                                notificationId = 4400 + (card.id % 500).toInt(),
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fail safely
        }

        return Result.success()
    }
}
