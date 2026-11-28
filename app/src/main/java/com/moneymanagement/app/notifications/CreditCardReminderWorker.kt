package com.moneymanagement.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.formatMoney
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class CreditCardReminderWorker(
    private val context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = context.applicationContext as? MoneyManagerApplication ?: return Result.success()
        val repository = app.repository
        EntitlementManager.init(context)
        AppSettings.init(context)

        if (!AppSettings.creditCardAlertsEnabled.value || !EntitlementManager.hasProAccess) {
            return Result.success()
        }

        try {
            val allCards = repository.getAllCreditCards()
            val pendingCards = repository.getPendingCreditCardBills()
            val today = LocalDate.now()
            val currency = AppSettings.currencySymbol.value
            val accounts = repository.getAllAccounts()
            val transactions = repository.getAllTransactions()

            // 1. Over-limit & High utilization alerts across all cards
            val utilThreshold = (AppSettings.ccUtilizationThreshold.value / 100.0).coerceIn(0.3, 0.95)
            for (card in allCards) {
                if (card.creditLimit > 0.0) {
                    if (card.currentBalance > card.creditLimit) {
                        val excess = card.currentBalance - card.creditLimit
                        val pct = ((card.currentBalance / card.creditLimit) * 100).toInt()
                        NotificationHelper.showCreditCardNotification(
                            context = context,
                            title = "🚨 Over-Limit Alert: ${card.cardName}",
                            message = "${card.cardName} balance ($currency ${formatMoney(card.currentBalance, 0)}) exceeds limit ($currency ${formatMoney(card.creditLimit, 0)}) by $currency ${formatMoney(excess, 0)} ($pct% used). Pay down immediately.",
                            notificationId = 4100 + (card.id % 500).toInt(),
                        )
                    } else if ((card.currentBalance / card.creditLimit) >= utilThreshold) {
                        val pct = ((card.currentBalance / card.creditLimit) * 100).toInt()
                        NotificationHelper.showCreditCardNotification(
                            context = context,
                            title = "High Credit Card Utilization ($pct%)",
                            message = "${card.cardName} usage is at $pct% of limit ($currency ${formatMoney(card.creditLimit, 0)}). Keeping it under 30% helps your credit score.",
                            notificationId = 4200 + (card.id % 500).toInt(),
                        )
                    }
                }
            }

            // 2. Due date & Bank account deficit alerts across pending bills
            for (card in pendingCards) {
                val dueStr = card.dueDate ?: continue
                val dueDate = runCatching { LocalDate.parse(dueStr) }.getOrNull() ?: continue
                val daysUntil = ChronoUnit.DAYS.between(today, dueDate)

                when {
                    daysUntil == 7L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = context,
                            title = "Upcoming Card Due in 7 Days",
                            message = "${card.cardName}: $currency ${formatMoney(card.totalDue, 0)} due on $dueStr. Plan your payment ahead.",
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil == 3L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = context,
                            title = "Credit Card Due in 3 Days",
                            message = "${card.cardName}: $currency ${formatMoney(card.totalDue, 0)} is due on $dueStr. Pay early to avoid late fees.",
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil == 1L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = context,
                            title = "⚠️ Credit Card Due Tomorrow",
                            message = "Action Required: ${card.cardName} bill of $currency ${formatMoney(card.totalDue, 0)} is due tomorrow ($dueStr)!",
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil == 0L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = context,
                            title = "🚨 Credit Card Bill Due Today!",
                            message = "Urgent: Pay ${card.cardName} bill of $currency ${formatMoney(card.totalDue, 0)} today to avoid interest charges.",
                            notificationId = 4300 + (card.id % 500).toInt(),
                        )
                    }
                    daysUntil < 0L -> {
                        NotificationHelper.showCreditCardNotification(
                            context = context,
                            title = "⛔ Overdue Credit Card Bill",
                            message = "${card.cardName} bill of $currency ${formatMoney(card.totalDue, 0)} is overdue since $dueStr! Please pay immediately.",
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
                            NotificationHelper.showCreditCardNotification(
                                context = context,
                                title = "⚠️ Low Bank Balance for ${card.cardName}",
                                message = "Your ${linkedAccount.name} has only $currency ${formatMoney(bankBal, 0)}, which is short of your upcoming bill ($currency ${formatMoney(card.totalDue, 0)}) by $currency ${formatMoney(deficit, 0)}.",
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
