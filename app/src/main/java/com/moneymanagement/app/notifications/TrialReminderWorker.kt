package com.moneymanagement.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.settings.AppSettings

class TrialReminderWorker(
    private val context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = context.applicationContext as? MoneyManagerApplication ?: return Result.success()
        EntitlementManager.init(context)
        AppSettings.init(context)

        if (!AppSettings.hasCompletedOnboarding.value || AppSettings.hasSentDay13TrialReminder()) {
            return Result.success()
        }

        EntitlementManager.refreshWithDatabase(app.repository)

        val trial = EntitlementManager.status.value as? EntitlementStatus.TrialActive ?: return Result.success()
        if (trial.daysLeft > 2) {
            ReminderScheduler.scheduleTrialEndingReminder(context, trial.trialEndMs)
            return Result.success()
        }

        val summary = runCatching { app.repository.getProUsageSummary() }.getOrDefault(ProUsageSummary())
        val (title, message) = buildTrialEndingNotificationCopy(trial.daysLeft, summary)
        NotificationHelper.showTrialEndingNotification(context, title, message)
        AppSettings.markDay13TrialReminderSent()
        return Result.success()
    }

    companion object {
        internal fun buildTrialEndingNotificationCopy(
            daysLeft: Int,
            summary: ProUsageSummary,
        ): Pair<String, String> {
            val title = if (daysLeft <= 1) {
                "Last day of your Aura Pro trial"
            } else {
                "$daysLeft days left in your Aura Pro trial"
            }

            val highlights = mutableListOf<String>()
            if (summary.detectedSmsCount > 0) {
                highlights += "${summary.detectedSmsCount} auto-detected bank/UPI alerts"
            }
            if (summary.creditCardsCount > 0) {
                highlights += "${summary.creditCardsCount} tracked card${if (summary.creditCardsCount == 1) "" else "s"}"
            }
            if (summary.activeRecurringCount > 0) {
                highlights += "${summary.activeRecurringCount} scheduled bill${if (summary.activeRecurringCount == 1) "" else "s"}"
            }

            val message = if (highlights.isNotEmpty()) {
                "Keep ${highlights.joinToString(" & ")} with Annual or Lifetime Pro — your existing data stays safe."
            } else {
                "Keep automatic bank/UPI SMS tracking, wealth planners & card alerts with Annual or Lifetime Pro — your existing data stays safe."
            }
            return title to message
        }
    }
}
