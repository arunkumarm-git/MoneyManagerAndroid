package com.moneymanagement.app.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.notifications.ReminderScheduler
import com.moneymanagement.app.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Coordinates the 14-day reverse trial (hardened client-side) and Google Play Billing Pro unlock.
 * Safe to call from both UI and background workers/receivers.
 */
object EntitlementManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var initialized = false
    private lateinit var appContext: Context
    private lateinit var trialStore: TrialStore
    private lateinit var billingManager: BillingManager

    private val lock = Any()
    private var currentRecord: TrialRecord? = null
    private var billingVerified = false
    private var purchaseState = VerifiedPurchaseState()
    private var earliestDbMsCache: Long? = null
    private var latestDbMsCache: Long? = null

    private val _status = MutableStateFlow<EntitlementStatus>(
        EntitlementStatus.TrialActive(
            daysLeft = TRIAL_DURATION_DAYS,
            trialEndMs = System.currentTimeMillis() + TRIAL_DURATION_MS,
            isEndingSoon = false,
        )
    )
    val status: StateFlow<EntitlementStatus> = _status.asStateFlow()

    val hasProAccess: Boolean
        get() = _status.value.hasProAccess

    val trialStartedAtMs: Long
        get() = synchronized(lock) { currentRecord?.trialStartMs ?: System.currentTimeMillis() }

    val lifetimeOffer: StateFlow<PlanOfferUi?>
        get() = billingManager.lifetimeOffer

    val annualOffer: StateFlow<PlanOfferUi?>
        get() = billingManager.annualOffer

    val lifetimeOfferState: StateFlow<OfferLoadState>
        get() = billingManager.lifetimeOfferState

    val annualOfferState: StateFlow<OfferLoadState>
        get() = billingManager.annualOfferState

    val isPurchasePending: StateFlow<Boolean>
        get() = billingManager.isPurchasePending

    val billingNotice: StateFlow<BillingNotice?>
        get() = billingManager.billingNotice

    /**
     * MUST be called in Application.onCreate() BEFORE AppSettings.init() so legacy-user detection
     * accurately checks pre-existing SharedPreferences before first_install_time is written.
     */
    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        trialStore = TrialStore(appContext)

        val legacyPrefs = appContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val isLegacyUpgrade = legacyPrefs.contains("first_install_time") ||
            legacyPrefs.contains("onboarding_completed")

        val nowMs = System.currentTimeMillis()
        val elapsedMs = SystemClock.elapsedRealtime()
        val firstInstallMs = readPackageFirstInstallTime(appContext)

        val initialRecord = TrialEvaluator.initializeRecord(
            existing = trialStore.read(),
            nowMs = nowMs,
            elapsedRealtimeMs = elapsedMs,
            packageFirstInstallMs = firstInstallMs,
            earliestDbRecordMs = null,
            isLegacyUpgrade = isLegacyUpgrade,
        )
        trialStore.write(initialRecord)
        currentRecord = initialRecord
        evaluateLocked(nowMs, elapsedMs)

        billingManager = BillingManager(appContext) { state ->
            synchronized(lock) {
                billingVerified = true
                purchaseState = state
                evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
            }
            if (initialized) {
                syncTrialReminderSchedule()
            }
        }
        billingManager.connectAndQuery()
        initialized = true
    }

    suspend fun refreshWithDatabase(repository: MoneyRepository) {
        if (!initialized) return
        val earliestIso = runCatching { repository.getEarliestTransactionOrAccountCreatedAt() }.getOrNull()
        val latestCreatedIso = runCatching { repository.getLatestTransactionCreatedAt() }.getOrNull()
        synchronized(lock) {
            earliestDbMsCache = parseIsoOrDateMillis(earliestIso)
            latestDbMsCache = parseIsoOrDateMillis(latestCreatedIso)
            evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
        }
        syncTrialReminderSchedule()
    }

    fun refreshWithDatabaseAsync(repository: MoneyRepository) {
        if (!initialized) return
        scope.launch {
            refreshWithDatabase(repository)
        }
    }

    fun syncTrialReminderSchedule() {
        if (!initialized) return
        when (val current = _status.value) {
            is EntitlementStatus.TrialActive -> {
                if (AppSettings.hasCompletedOnboarding.value && !AppSettings.hasSentDay13TrialReminder()) {
                    ReminderScheduler.scheduleTrialEndingReminder(appContext, current.trialEndMs)
                } else {
                    ReminderScheduler.cancelTrialEndingReminder(appContext)
                }
            }
            is EntitlementStatus.ProUnlocked,
            is EntitlementStatus.FreeTier -> ReminderScheduler.cancelTrialEndingReminder(appContext)
        }
    }

    fun onAppForegrounded(repository: MoneyRepository) {
        if (!initialized) return
        billingManager.connectAndQuery()
        refreshWithDatabaseAsync(repository)
    }

    fun markExpirySheetShown() {
        if (!initialized) return
        synchronized(lock) {
            val rec = currentRecord ?: return
            if (!rec.expirySheetShown) {
                currentRecord = rec.copy(expirySheetShown = true)
                evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
            }
        }
    }

    fun onBackupRestored(earliestRecordMs: Long?, backupTrialStartMs: Long?) {
        if (!initialized) return
        synchronized(lock) {
            val rec = currentRecord ?: return
            currentRecord = TrialEvaluator.applyBackupRestore(
                record = rec,
                nowMs = System.currentTimeMillis(),
                earliestBackupMs = earliestRecordMs,
                backupTrialStartMs = backupTrialStartMs,
            )
            evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
        }
    }

    fun refreshProductDetailsIfNeeded() {
        if (!initialized) return
        billingManager.refreshProductDetailsIfNeeded()
    }

    fun retryProductDetails() {
        if (!initialized) return
        billingManager.retryProductDetails()
    }

    fun launchPurchase(activity: Activity, plan: ProPlanOption = ProPlanOption.LIFETIME) {
        if (!initialized) return
        billingManager.launchPurchaseFlow(activity, plan)
    }

    fun restorePurchases() {
        if (!initialized) return
        billingManager.restorePurchases()
    }

    fun openPlaySubscriptionsManagement(context: Context) {
        val specificUri = Uri.parse(
            "https://play.google.com/store/account/subscriptions?sku=${BillingManager.ANNUAL_PRODUCT_ID}&package=${context.packageName}"
        )
        val fallbackUri = Uri.parse("https://play.google.com/store/account/subscriptions")
        val launchFlags = if (context !is Activity) Intent.FLAG_ACTIVITY_NEW_TASK else 0
        val launched = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, specificUri).addFlags(launchFlags))
        }.isSuccess
        if (!launched) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri).addFlags(launchFlags))
            }
        }
    }

    fun clearBillingNotice() {
        if (!initialized) return
        billingManager.clearNotice()
    }

    private fun evaluateLocked(nowMs: Long, elapsedMs: Long) {
        val rec = currentRecord ?: return
        val firstInstallMs = readPackageFirstInstallTime(appContext)
        val (updated, evaluatedStatus) = TrialEvaluator.refreshAndEvaluate(
            record = rec,
            nowMs = nowMs,
            elapsedRealtimeMs = elapsedMs,
            latestDbCreatedAtMs = latestDbMsCache,
            earliestDbRecordMs = earliestDbMsCache,
            packageFirstInstallMs = firstInstallMs,
            billingVerified = billingVerified,
            isProPurchased = purchaseState.hasAnyPro,
            verifiedPurchaseState = purchaseState,
        )
        currentRecord = updated
        trialStore.write(updated)
        _status.value = evaluatedStatus
    }

    private fun readPackageFirstInstallTime(context: Context): Long = try {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.firstInstallTime
    } catch (_: Exception) {
        0L
    }

    internal fun parseIsoOrDateMillis(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val zone = ZoneId.systemDefault()
        return runCatching {
            LocalDateTime.parse(value.take(19)).atZone(zone).toInstant().toEpochMilli()
        }.getOrNull() ?: runCatching {
            LocalDate.parse(value.take(10)).atStartOfDay(zone).toInstant().toEpochMilli()
        }.getOrNull()
    }
}
