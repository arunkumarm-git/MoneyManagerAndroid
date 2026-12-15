package com.moneymanagement.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.PaymentReminder
import com.moneymanagement.app.data.parseReminderOffsets
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.formatMoney
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal object PaymentReminderEvaluator {
    fun shouldNotifyToday(reminder: PaymentReminder, today: LocalDate): Long? {
        if (!reminder.isActive) return null
        val todayStr = today.toString()
        if (reminder.lastNotifiedDate == todayStr) return null
        val snoozed = reminder.snoozedUntil?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (snoozed != null && today.isBefore(snoozed)) return null

        val dueDate = runCatching { LocalDate.parse(reminder.nextDueDate) }.getOrNull() ?: return null
        val daysUntil = ChronoUnit.DAYS.between(today, dueDate)
        val offsets = parseReminderOffsets(reminder.remindDaysBefore)

        return when {
            daysUntil < 0L -> daysUntil // overdue
            daysUntil.toInt() in offsets -> daysUntil
            else -> null
        }
    }
}

class PaymentReminderWorker(
    private val context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = context.applicationContext as? MoneyManagerApplication ?: return Result.success()
        EntitlementManager.init(context)
        AppSettings.init(context)
        if (!AppSettings.paymentRemindersEnabled.value || !EntitlementManager.hasProAccess) {
            return Result.success()
        }

        val localizedContext = LocaleHelper.localizedContext(context)
        NotificationHelper.createChannel(localizedContext)
        val repository = app.repository
        val today = LocalDate.now()
        val todayStr = today.toString()
        val currency = AppSettings.currencySymbol.value

        try {
            val activeReminders = repository.getActivePaymentReminders()
            for (reminder in activeReminders) {
                val daysUntil = PaymentReminderEvaluator.shouldNotifyToday(reminder, today) ?: continue
                val amountLabel = reminder.amount?.takeIf { it > 0.0 }?.let {
                    " ($currency${formatMoney(it, 0)})"
                } ?: ""

                val (title, message) = when {
                    daysUntil < 0L -> {
                        val overdueDays = -daysUntil
                        localizedContext.getString(R.string.payment_reminder_notif_overdue_title, reminder.title) to
                            localizedContext.getString(
                                R.string.payment_reminder_notif_overdue_msg,
                                reminder.title,
                                amountLabel,
                                overdueDays.toInt(),
                            )
                    }
                    daysUntil == 0L -> {
                        localizedContext.getString(R.string.payment_reminder_notif_today_title, reminder.title) to
                            localizedContext.getString(
                                R.string.payment_reminder_notif_today_msg,
                                reminder.title,
                                amountLabel,
                            )
                    }
                    daysUntil == 1L -> {
                        localizedContext.getString(R.string.payment_reminder_notif_tomorrow_title, reminder.title) to
                            localizedContext.getString(
                                R.string.payment_reminder_notif_tomorrow_msg,
                                reminder.title,
                                amountLabel,
                            )
                    }
                    else -> {
                        localizedContext.getString(
                            R.string.payment_reminder_notif_upcoming_title,
                            reminder.title,
                            daysUntil.toInt(),
                        ) to localizedContext.getString(
                            R.string.payment_reminder_notif_upcoming_msg,
                            reminder.title,
                            amountLabel,
                            daysUntil.toInt(),
                            reminder.nextDueDate,
                        )
                    }
                }

                NotificationHelper.showPaymentReminderNotification(
                    context = localizedContext,
                    reminderId = reminder.id,
                    title = title,
                    message = message,
                )
                repository.updatePaymentReminderNotifiedDate(reminder.id, todayStr)
            }
        } catch (_: Exception) {
            return Result.retry()
        }

        return Result.success()
    }
}
