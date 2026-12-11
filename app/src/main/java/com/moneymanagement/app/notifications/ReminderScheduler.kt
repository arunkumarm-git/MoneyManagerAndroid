package com.moneymanagement.app.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.moneymanagement.app.billing.TrialEvaluator
import com.moneymanagement.app.settings.AppSettings
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val WORK_TRIAL_DAY13 = "trial_day13_reminder"

    fun scheduleDailyReminders(context: Context) {
        schedule(
            context = context,
            uniqueName = "reminder_morning",
            hour = 9,
            minute = 0,
            reminderType = ReminderWorker.TYPE_MORNING,
        )
        schedule(
            context = context,
            uniqueName = "reminder_evening",
            hour = 20,
            minute = 0,
            reminderType = ReminderWorker.TYPE_EVENING,
        )
        scheduleCreditCardReminders(context)
        schedulePaymentReminders(context)
    }

    fun schedulePaymentReminders(context: Context) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelayMillis = target.timeInMillis - now.timeInMillis

        val request = PeriodicWorkRequestBuilder<PaymentReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "payment_bill_reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun scheduleCreditCardReminders(context: Context) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelayMillis = target.timeInMillis - now.timeInMillis

        val request = PeriodicWorkRequestBuilder<CreditCardReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "credit_card_bill_reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }


    private fun schedule(context: Context, uniqueName: String, hour: Int, minute: Int, reminderType: String) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelayMillis = target.timeInMillis - now.timeInMillis

        val inputData = Data.Builder().putString(ReminderWorker.KEY_REMINDER_TYPE, reminderType).build()
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            uniqueName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun scheduleTrialEndingReminder(context: Context, trialEndMs: Long) {
        if (AppSettings.hasSentDay13TrialReminder()) {
            cancelTrialEndingReminder(context)
            return
        }
        val delayMs = TrialEvaluator.computeTrialReminderDelayMs(
            trialEndMs = trialEndMs,
            nowMs = System.currentTimeMillis(),
        ) ?: return

        val request = OneTimeWorkRequestBuilder<TrialReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_TRIAL_DAY13,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelTrialEndingReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_TRIAL_DAY13)
    }
}
