package com.moneymanagement.app.notifications

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.moneymanagement.app.R
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        AppSettings.init(applicationContext)
        val localizedContext = LocaleHelper.localizedContext(applicationContext)
        NotificationHelper.createChannel(localizedContext)
        val message = when (inputData.getString(KEY_REMINDER_TYPE)) {
            TYPE_MORNING -> localizedContext.getString(R.string.notif_daily_morning)
            TYPE_EVENING -> localizedContext.getString(R.string.notif_daily_evening)
            else -> inputData.getString(KEY_MESSAGE)
                ?: localizedContext.getString(R.string.notif_daily_default)
        }
        NotificationHelper.showReminder(localizedContext, message)
        return Result.success()
    }

    companion object {
        const val KEY_MESSAGE = "message"
        const val KEY_REMINDER_TYPE = "reminder_type"
        const val TYPE_MORNING = "morning"
        const val TYPE_EVENING = "evening"
    }
}
