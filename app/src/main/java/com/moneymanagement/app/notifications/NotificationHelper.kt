package com.moneymanagement.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.moneymanagement.app.MainActivity
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.formatMoney

object NotificationHelper {
    const val CHANNEL_ID = "daily_reminders"
    const val SMS_CHANNEL_ID = "sms_transactions"
    const val CREDIT_CARD_CHANNEL_ID = "credit_card_alerts"
    const val TRIAL_CHANNEL_ID = "trial_reminders"
    const val PAYMENT_REMINDER_CHANNEL_ID = "payment_reminders"
    const val EXTRA_OPEN_PAYWALL = "open_paywall"
    private const val NOTIFICATION_ID = 2001
    private const val TRIAL_NOTIFICATION_ID = 2002
    private const val SMS_NOTIFICATION_BASE_ID = 3000
    private const val CC_NOTIFICATION_BASE_ID = 4000
    private const val PAYMENT_REMINDER_NOTIFICATION_BASE_ID = 5000

    private fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val reminderChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_daily_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_daily_desc)
            }

            val smsChannel = NotificationChannel(
                SMS_CHANNEL_ID,
                context.getString(R.string.notif_channel_sms_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_sms_desc)
            }

            val cardChannel = NotificationChannel(
                CREDIT_CARD_CHANNEL_ID,
                context.getString(R.string.notif_channel_cc_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_cc_desc)
            }

            val trialChannel = NotificationChannel(
                TRIAL_CHANNEL_ID,
                context.getString(R.string.notif_channel_trial_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_trial_desc)
            }

            val paymentReminderChannel = NotificationChannel(
                PAYMENT_REMINDER_CHANNEL_ID,
                context.getString(R.string.notif_channel_payment_reminders_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_payment_reminders_desc)
            }

            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(smsChannel)
            manager.createNotificationChannel(cardChannel)
            manager.createNotificationChannel(trialChannel)
            manager.createNotificationChannel(paymentReminderChannel)
        }
    }

    fun showTrialEndingNotification(context: Context, title: String, message: String) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PAYWALL, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            TRIAL_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, TRIAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(TRIAL_NOTIFICATION_ID, notification)
    }

    fun showReminder(context: Context, message: String) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_reminder_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun showSmsNotification(context: Context, title: String, message: String) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "sms_inbox")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, SMS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(
            SMS_NOTIFICATION_BASE_ID + (System.currentTimeMillis() % 1000).toInt(),
            notification,
        )
    }

    fun showCreditCardNotification(context: Context, title: String, message: String, notificationId: Int? = null) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "cards")
        }
        val targetId = notificationId ?: (CC_NOTIFICATION_BASE_ID + (System.currentTimeMillis() % 1000).toInt())
        val pendingIntent = PendingIntent.getActivity(
            context,
            targetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CREDIT_CARD_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(
            targetId,
            notification,
        )
    }

    /**
     * Checks a credit card's utilization against AppSettings.ccUtilizationThreshold (plus critical 90% and over-limit >100%)
     * and dispatches a localized alert notification when enabled.
     */
    fun notifyCardUtilizationIfNeeded(
        context: Context,
        card: CreditCard,
        pendingDelta: Double = 0.0,
        blockedEmiBalance: Double = 0.0,
    ) {
        if (!AppSettings.creditCardAlertsEnabled.value || !hasNotificationPermission(context)) return
        if (card.creditLimit <= 0.0) return

        val effectiveBalance = (card.currentBalance + blockedEmiBalance + pendingDelta).coerceAtLeast(0.0)
        val utilRatio = effectiveBalance / card.creditLimit
        val pct = (utilRatio * 100).toInt()
        val thresholdPct = AppSettings.ccUtilizationThreshold.value.coerceIn(30, 95)
        val thresholdRatio = thresholdPct / 100.0

        val localizedContext = LocaleHelper.localizedContext(context)
        createChannel(localizedContext)
        val currency = AppSettings.currencySymbol.value

        when {
            effectiveBalance > card.creditLimit -> {
                val excess = effectiveBalance - card.creditLimit
                showCreditCardNotification(
                    context = localizedContext,
                    title = localizedContext.getString(R.string.cc_notif_over_limit_title, card.cardName),
                    message = localizedContext.getString(
                        R.string.cc_notif_over_limit_msg,
                        card.cardName,
                        currency,
                        formatMoney(effectiveBalance, 0),
                        formatMoney(card.creditLimit, 0),
                        formatMoney(excess, 0),
                        pct,
                    ),
                    notificationId = 4100 + (card.id % 500).toInt(),
                )
            }
            utilRatio >= 0.90 && utilRatio >= thresholdRatio -> {
                showCreditCardNotification(
                    context = localizedContext,
                    title = localizedContext.getString(R.string.cc_notif_critical_util_title, pct, card.cardName),
                    message = localizedContext.getString(
                        R.string.cc_notif_critical_util_msg,
                        card.cardName,
                        pct,
                        currency,
                        formatMoney(effectiveBalance, 0),
                        formatMoney(card.creditLimit, 0),
                    ),
                    notificationId = 4200 + (card.id % 500).toInt(),
                )
            }
            utilRatio >= thresholdRatio -> {
                showCreditCardNotification(
                    context = localizedContext,
                    title = localizedContext.getString(R.string.cc_notif_high_util_title, pct),
                    message = localizedContext.getString(
                        R.string.cc_notif_high_util_msg,
                        card.cardName,
                        pct,
                        currency,
                        formatMoney(card.creditLimit, 0),
                        formatMoney(effectiveBalance, 0),
                    ),
                    notificationId = 4200 + (card.id % 500).toInt(),
                )
            }
        }
    }

    suspend fun checkAndNotifyCardUtilization(
        context: Context,
        repository: MoneyRepository,
        cardId: Long,
    ) {
        val card = repository.getAllCreditCards().find { it.id == cardId } ?: return
        val blockedEmi = Calculations.calculateBlockedEmiPrincipal(cardId, repository.getAllRecurringTransactions())
        notifyCardUtilizationIfNeeded(context, card, blockedEmiBalance = blockedEmi)
    }

    fun showPaymentReminderNotification(
        context: Context,
        reminderId: Long,
        title: String,
        message: String,
    ) {
        if (!hasNotificationPermission(context)) return

        val notificationId = PAYMENT_REMINDER_NOTIFICATION_BASE_ID + (reminderId % 500).toInt()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val markPaidIntent = Intent(context, PaymentReminderActionReceiver::class.java).apply {
            action = PaymentReminderActionReceiver.ACTION_MARK_PAID
            putExtra(PaymentReminderActionReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(PaymentReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markPaidPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 1,
            markPaidIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(context, PaymentReminderActionReceiver::class.java).apply {
            action = PaymentReminderActionReceiver.ACTION_SNOOZE_ONE_DAY
            putExtra(PaymentReminderActionReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(PaymentReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, PAYMENT_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openPendingIntent)
            .addAction(0, context.getString(R.string.payment_reminder_action_mark_paid), markPaidPendingIntent)
            .addAction(0, context.getString(R.string.payment_reminder_action_snooze_1d), snoozePendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}

