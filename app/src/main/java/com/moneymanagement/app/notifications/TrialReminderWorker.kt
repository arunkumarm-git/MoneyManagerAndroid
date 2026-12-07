package com.moneymanagement.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.UiText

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
        val localizedContext = LocaleHelper.localizedContext(context)
        NotificationHelper.createChannel(localizedContext)
        val (titleUi, messageUi) = buildTrialEndingNotificationCopy(trial.daysLeft, summary)
        NotificationHelper.showTrialEndingNotification(
            context = localizedContext,
            title = titleUi.resolve(localizedContext),
            message = messageUi.resolve(localizedContext),
        )
        AppSettings.markDay13TrialReminderSent()
        return Result.success()
    }

    companion object {
        internal fun buildTrialEndingNotificationCopy(
            daysLeft: Int,
            summary: ProUsageSummary,
        ): Pair<UiText, UiText> {
            val title = if (daysLeft <= 1) {
                UiText.Res(R.string.notif_trial_last_day)
            } else {
                UiText.Plural(R.plurals.notif_trial_days_left, daysLeft, daysLeft)
            }

            val highlights = mutableListOf<UiText>()
            if (summary.detectedSmsCount > 0) {
                highlights += UiText.Plural(R.plurals.notif_trial_hl_sms, summary.detectedSmsCount, summary.detectedSmsCount)
            }
            if (summary.creditCardsCount > 0) {
                highlights += UiText.Plural(R.plurals.notif_trial_hl_cards, summary.creditCardsCount, summary.creditCardsCount)
            }
            if (summary.activeRecurringCount > 0) {
                highlights += UiText.Plural(R.plurals.notif_trial_hl_recurring, summary.activeRecurringCount, summary.activeRecurringCount)
            }

            val message = if (highlights.isNotEmpty()) {
                UiText.Res(R.string.notif_trial_body_highlights, UiText.Joined(" & ", highlights))
            } else {
                UiText.Res(R.string.notif_trial_body_default)
            }
            return title to message
        }
    }
}
