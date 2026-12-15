package com.moneymanagement.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.billing.EntitlementManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PaymentReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notificationId > 0) {
            NotificationHelper.cancelNotification(context, notificationId)
        }

        val app = context.applicationContext as? MoneyManagerApplication ?: return
        EntitlementManager.init(context)
        if (!EntitlementManager.hasProAccess) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_PAID -> app.repository.markPaymentReminderPaid(id = reminderId)
                    ACTION_SNOOZE_ONE_DAY -> app.repository.snoozePaymentReminder(id = reminderId, days = 1)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_PAID = "com.moneymanagement.app.ACTION_PAYMENT_REMINDER_MARK_PAID"
        const val ACTION_SNOOZE_ONE_DAY = "com.moneymanagement.app.ACTION_PAYMENT_REMINDER_SNOOZE_1D"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
