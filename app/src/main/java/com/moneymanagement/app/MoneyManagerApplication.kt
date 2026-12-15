package com.moneymanagement.app

import android.app.Application
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.AppDatabase
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.notifications.NotificationHelper
import com.moneymanagement.app.notifications.ReminderScheduler
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.ClickSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MoneyManagerApplication : Application() {
    lateinit var repository: MoneyRepository
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Initialize EntitlementManager before AppSettings.init() so legacy-user detection runs accurately
        EntitlementManager.init(this)
        AppSettings.init(this)
        LocaleHelper.applyStartupLocale(this)

        val db = AppDatabase.getInstance(this)
        repository = MoneyRepository(db)
        applicationScope.launch {
            try {
                repository.seedDefaultsIfNeeded()
                EntitlementManager.refreshWithDatabase(repository)
                repository.processDueRecurringTransactions()
            } catch (e: Exception) {
                android.util.Log.e("MoneyManagerApp", "Startup initialization error", e)
            }
        }

        NotificationHelper.createChannel(LocaleHelper.localizedContext(this))
        ReminderScheduler.scheduleDailyReminders(this)
        EntitlementManager.syncTrialReminderSchedule()

        ClickSound.init(this)

        runCatching {
            app.rive.runtime.kotlin.core.Rive.init(this)
        }.onFailure { e ->
            android.util.Log.w("MoneyManagerApp", "Rive runtime initialization unavailable", e)
        }
    }
}
