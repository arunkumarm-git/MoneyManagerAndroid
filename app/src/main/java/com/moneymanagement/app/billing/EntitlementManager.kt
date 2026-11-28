package com.moneymanagement.app.billing

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import com.moneymanagement.app.BuildConfig
import com.moneymanagement.app.data.MoneyRepository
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
    private var proPurchased = false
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

    val formattedProPrice: StateFlow<String>
        get() = billingManager.formattedPrice

    val isPurchasePending: StateFlow<Boolean>
        get() = billingManager.isPurchasePending

    val billingNotice: StateFlow<String?>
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

        billingManager = BillingManager(appContext) { owned ->
            synchronized(lock) {
                billingVerified = true
                proPurchased = owned
                evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
            }
        }
        billingManager.connectAndQuery()
        initialized = true
    }

    fun refreshWithDatabaseAsync(repository: MoneyRepository) {
        if (!initialized) return
        scope.launch {
            val earliestIso = runCatching { repository.getEarliestTransactionOrAccountCreatedAt() }.getOrNull()
            val latestCreatedIso = runCatching { repository.getLatestTransactionCreatedAt() }.getOrNull()
            synchronized(lock) {
                earliestDbMsCache = parseIsoOrDateMillis(earliestIso)
                latestDbMsCache = parseIsoOrDateMillis(latestCreatedIso)
                evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
            }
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

    fun launchPurchase(activity: Activity) {
        if (!initialized) return
        billingManager.launchPurchaseFlow(activity)
    }

    fun restorePurchases() {
        if (!initialized) return
        billingManager.restorePurchases()
    }

    fun clearBillingNotice() {
        if (!initialized) return
        billingManager.clearNotice()
    }

    // --- Debug-Only Testing Helpers ---

    fun debugSimulateTrialDay(dayNumber: Int) {
        if (!BuildConfig.DEBUG || !initialized) return
        synchronized(lock) {
            val rec = currentRecord ?: return
            val offsetDays = (dayNumber - 1).coerceAtLeast(0)
            currentRecord = rec.copy(
                debugDayOffset = offsetDays,
                trialConsumed = offsetDays >= TRIAL_DURATION_DAYS,
                expirySheetShown = false,
                cachedProOwned = false,
            )
            billingVerified = false
            proPurchased = false
            evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
        }
    }

    fun debugSimulateProUnlocked(owned: Boolean) {
        if (!BuildConfig.DEBUG || !initialized) return
        synchronized(lock) {
            billingVerified = true
            proPurchased = owned
            val rec = currentRecord ?: return
            currentRecord = rec.copy(cachedProOwned = owned)
            evaluateLocked(System.currentTimeMillis(), SystemClock.elapsedRealtime())
        }
    }

    fun debugResetTrial() {
        if (!BuildConfig.DEBUG || !initialized) return
        synchronized(lock) {
            val nowMs = System.currentTimeMillis()
            val elapsedMs = SystemClock.elapsedRealtime()
            billingVerified = false
            proPurchased = false
            earliestDbMsCache = null
            latestDbMsCache = null
            currentRecord = TrialRecord(
                trialStartMs = nowMs,
                maxSeenTimeMs = nowMs,
                lastElapsedRealtimeMs = elapsedMs,
                legacyMigrated = true, // Prevent existing test DB data from auto-expiring debug reset
            )
            evaluateLocked(nowMs, elapsedMs)
        }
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
            isProPurchased = proPurchased,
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
