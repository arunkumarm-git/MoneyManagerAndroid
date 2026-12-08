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
            // Auto-post any due EMIs or recurring card charges first so utilization alerts stay current
            repository.processDueRecurringTransactions()

            val allCards = repository.getAllCreditCards()
            val pendingCards = repository.getPendingCreditCardBills()
            val allRecurring = repository.getAllRecurringTransactions()
            val today = LocalDate.now()
            val currency = AppSettings.currencySymbol.value
            val accounts = repository.getAllAccounts()
            val transactions = repository.getAllTransactions()

            // 1. Over-limit, Critical & High utilization alerts across all cards
            for (card in allCards) {
                val blockedEmi = Calculations.calculateBlockedEmiPrincipal(card.id, allRecurring)
                NotificationHelper.notifyCardUtilizationIfNeeded(localizedContext, card, blockedEmiBalance = blockedEmi)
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

            // 3. Reminder notifications for manual (reminder-only) credit card EMIs and recurring payments
            val cardById = allCards.associateBy { it.id }
            for (rec in allRecurring) {
                val cardId = rec.creditCardId ?: continue
                if (!rec.isActive || rec.autoApply) continue
                val card = cardById[cardId] ?: continue
                val dueDate = runCatching { LocalDate.parse(rec.nextDueDate.take(10)) }.getOrNull() ?: continue
                val daysUntil = ChronoUnit.DAYS.between(today, dueDate)
                if (daysUntil !in 0L..1L) continue
                val label = rec.note?.takeIf { it.isNotBlank() }
                    ?: localizedContext.getString(if (rec.isEmi) R.string.cc_emi_badge else R.string.cc_recurring_badge)
                val title = localizedContext.getString(
                    if (rec.isEmi) R.string.cc_notif_emi_due_title else R.string.cc_notif_recurring_due_title,
                    card.cardName,
                )
                val msg = localizedContext.getString(
                    if (daysUntil == 0L) R.string.cc_notif_schedule_due_today_msg else R.string.cc_notif_schedule_due_tomorrow_msg,
                    label,
                    currency,
                    formatMoney(rec.amount, 0),
                )
                NotificationHelper.showCreditCardNotification(
                    context = localizedContext,
                    title = title,
                    message = msg,
                    notificationId = 4500 + (rec.id % 400).toInt(),
                )
            }
        } catch (_: Exception) {
            // Fail safely
        }

        return Result.success()
    }
}
