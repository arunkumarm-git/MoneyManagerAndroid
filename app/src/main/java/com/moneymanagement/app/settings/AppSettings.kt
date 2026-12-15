package com.moneymanagement.app.settings

import android.content.Context
import android.content.SharedPreferences
import com.moneymanagement.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ExitBehavior(val storageKey: String) {
    CONFIRM_DIALOG("confirm_dialog"),
    DOUBLE_BACK("double_back"),
    INSTANT_EXIT("instant_exit");

    companion object {
        fun fromKey(key: String?): ExitBehavior =
            entries.firstOrNull { it.storageKey == key } ?: CONFIRM_DIALOG
    }
}

enum class WalkthroughFeature {
    TRANSACTIONS,
    FRAMEWORK,
    GOALS,
    REPORTS,
}

internal object WhatsNewEvaluator {
    fun shouldShowOnStartup(
        hasCompletedOnboarding: Boolean,
        storedVersionCode: Int?,
        currentVersionCode: Int,
    ): Boolean {
        if (!hasCompletedOnboarding) return false
        if (storedVersionCode == null) return true
        return storedVersionCode < currentVersionCode
    }
}

/**
 * Singleton holding all app-wide user preferences: sound toggle, currency symbol,
 * and theme mode. Backed by SharedPreferences.
 */
object AppSettings {
    private const val PREFS_NAME = "app_settings"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_CURRENCY_SYMBOL = "currency_symbol"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_BIOMETRIC_LOCK = "biometric_lock"
    private const val KEY_PRIVACY_MODE = "privacy_mode"
    private const val KEY_SUBTRACT_CC_ON_DASHBOARD = "subtract_cc_on_dashboard"
    private const val KEY_SMS_TRACKING = "sms_tracking"
    private const val KEY_AUTO_APPROVE_SMS = "auto_approve_sms"
    private const val KEY_EMERGENCY_TARGET_MONTHS = "emergency_target_months"
    private const val KEY_EMERGENCY_CUSTOM_TARGET = "emergency_custom_target"
    private const val KEY_EMERGENCY_EXPENSE_OVERRIDE = "emergency_expense_override"
    private const val KEY_CREDIT_CARD_ALERTS_ENABLED = "credit_card_alerts_enabled"
    private const val KEY_CC_DEFICIT_ALERTS_ENABLED = "cc_deficit_alerts_enabled"
    private const val KEY_CC_UTILIZATION_THRESHOLD = "cc_utilization_threshold"
    private const val KEY_PAYMENT_REMINDERS_ENABLED = "payment_reminders_enabled"
    private const val KEY_LAST_DISMISSED_WRAPPED_MONTH = "last_dismissed_wrapped_month"

    // Budgeting Framework & Safe-to-Spend keys
    private const val KEY_ACTIVE_FRAMEWORK_ID = "active_framework_id"
    private const val KEY_FRAMEWORK_CONFIGURED = "framework_configured"
    private const val KEY_MONTHLY_INCOME_OVERRIDE = "monthly_income_override"
    private const val KEY_SAFE_TO_SPEND_CAP_LIQUIDITY = "safe_to_spend_cap_liquidity"
    private const val KEY_SAFE_TO_SPEND_INCLUDE_BILLS = "safe_to_spend_include_bills"
    private const val KEY_COUNT_UNSPENT_AS_WEALTH = "count_unspent_as_wealth"

    // Onboarding & In-App Review keys
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    private const val KEY_FIRST_INSTALL_TIME = "first_install_time"
    private const val KEY_APP_SESSION_COUNT = "app_session_count"
    private const val KEY_TRANSACTION_COUNT_FOR_REVIEW = "transaction_count_for_review"
    private const val KEY_REVIEW_LAST_PROMPT_TIME = "review_last_prompt_time"
    private const val KEY_REVIEW_DISMISS_COUNT = "review_dismiss_count"
    private const val KEY_REVIEW_COMPLETED = "review_completed"
    private const val KEY_DAY13_TRIAL_REMINDER_SENT = "day13_trial_reminder_sent"
    private const val KEY_LAST_TXN_PAY_SOURCE = "last_txn_pay_source"
    private const val KEY_LAST_USED_CREDIT_CARD_ID = "last_used_credit_card_id"
    private const val KEY_EXIT_BEHAVIOR = "exit_behavior"
    private const val KEY_WALKTHROUGH_PENDING = "walkthrough_pending"
    private const val KEY_WALKTHROUGH_SKIPPED_ALL = "walkthrough_skipped_all"
    private const val KEY_SEEN_TIP_TRANSACTIONS = "seen_tip_transactions"
    private const val KEY_SEEN_TIP_FRAMEWORK = "seen_tip_framework"
    private const val KEY_SEEN_TIP_GOALS = "seen_tip_goals"
    private const val KEY_SEEN_TIP_REPORTS = "seen_tip_reports"
    private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
    private const val KEY_NO_SPEND_CHECKIN_DATES = "no_spend_checkin_dates"

    private lateinit var prefs: SharedPreferences

    // Sound
    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled

    // Currency
    private val _currencySymbol = MutableStateFlow("₹")
    val currencySymbol: StateFlow<String> = _currencySymbol

    // Theme: "system", "light", or "dark"
    private val _themeMode = MutableStateFlow("system")
    val themeMode: StateFlow<String> = _themeMode

    // App Language: "en" (default), "ta", or "hi"
    private val _appLanguage = MutableStateFlow(AppLanguage.DEFAULT.tag)
    val appLanguage: StateFlow<String> = _appLanguage

    // Biometric Security Lock
    private val _biometricLockEnabled = MutableStateFlow(false)
    val biometricLockEnabled: StateFlow<Boolean> = _biometricLockEnabled

    // Privacy Mask Mode (masks dashboard balances)
    private val _privacyModeEnabled = MutableStateFlow(false)
    val privacyModeEnabled: StateFlow<Boolean> = _privacyModeEnabled

    // Subtract Credit Card debt from Dashboard Total Balance
    private val _subtractCreditCardOnDashboard = MutableStateFlow(false)
    val subtractCreditCardOnDashboard: StateFlow<Boolean> = _subtractCreditCardOnDashboard

    // SMS Auto-Tracking
    private val _smsTrackingEnabled = MutableStateFlow(false)
    val smsTrackingEnabled: StateFlow<Boolean> = _smsTrackingEnabled

    // Instant auto-approve SMS vs review first
    private val _autoApproveSms = MutableStateFlow(false)
    val autoApproveSms: StateFlow<Boolean> = _autoApproveSms

    // Emergency Fund Target Settings
    private val _emergencyTargetMonths = MutableStateFlow(6)
    val emergencyTargetMonths: StateFlow<Int> = _emergencyTargetMonths

    private val _emergencyCustomTarget = MutableStateFlow(0.0)
    val emergencyCustomTarget: StateFlow<Double> = _emergencyCustomTarget

    private val _emergencyExpenseOverride = MutableStateFlow(0.0)
    val emergencyExpenseOverride: StateFlow<Double> = _emergencyExpenseOverride

    // Credit Card Alerts
    private val _creditCardAlertsEnabled = MutableStateFlow(true)
    val creditCardAlertsEnabled: StateFlow<Boolean> = _creditCardAlertsEnabled

    private val _ccDeficitAlertsEnabled = MutableStateFlow(true)
    val ccDeficitAlertsEnabled: StateFlow<Boolean> = _ccDeficitAlertsEnabled

    private val _ccUtilizationThreshold = MutableStateFlow(70)
    val ccUtilizationThreshold: StateFlow<Int> = _ccUtilizationThreshold

    // Payment Reminders & Monthly Wrapped
    private val _paymentRemindersEnabled = MutableStateFlow(true)
    val paymentRemindersEnabled: StateFlow<Boolean> = _paymentRemindersEnabled

    private val _lastDismissedWrappedMonth = MutableStateFlow<String?>(null)
    val lastDismissedWrappedMonth: StateFlow<String?> = _lastDismissedWrappedMonth

    // Budgeting Framework & Safe-to-Spend
    private val _activeFrameworkId = MutableStateFlow("vedic")
    val activeFrameworkId: StateFlow<String> = _activeFrameworkId

    private val _isFrameworkConfigured = MutableStateFlow(false)
    val isFrameworkConfigured: StateFlow<Boolean> = _isFrameworkConfigured

    private val _monthlyIncomeOverride = MutableStateFlow(0.0)
    val monthlyIncomeOverride: StateFlow<Double> = _monthlyIncomeOverride

    private val _safeToSpendCapByLiquidity = MutableStateFlow(true)
    val safeToSpendCapByLiquidity: StateFlow<Boolean> = _safeToSpendCapByLiquidity

    private val _safeToSpendIncludeBills = MutableStateFlow(true)
    val safeToSpendIncludeBills: StateFlow<Boolean> = _safeToSpendIncludeBills

    private val _countUnspentAsWealthBucket = MutableStateFlow(true)
    val countUnspentAsWealthBucket: StateFlow<Boolean> = _countUnspentAsWealthBucket

    // Onboarding
    private val _hasCompletedOnboarding = MutableStateFlow(true)
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding

    // Review prompt status
    private val _hasCompletedReview = MutableStateFlow(false)
    val hasCompletedReview: StateFlow<Boolean> = _hasCompletedReview

    // Last used payment source ("account" or "card") & card id for faster repeat entries
    private val _lastTransactionPaySource = MutableStateFlow("account")
    val lastTransactionPaySource: StateFlow<String> = _lastTransactionPaySource

    private val _lastUsedCreditCardId = MutableStateFlow<Long?>(null)
    val lastUsedCreditCardId: StateFlow<Long?> = _lastUsedCreditCardId

    // Back button exit preference on Home screen
    private val _exitBehavior = MutableStateFlow(ExitBehavior.CONFIRM_DIALOG)
    val exitBehavior: StateFlow<ExitBehavior> = _exitBehavior

    // Dynamic walkthrough & interactive first-use prompts
    private val _walkthroughPending = MutableStateFlow(false)
    val walkthroughPending: StateFlow<Boolean> = _walkthroughPending

    private val _walkthroughSkippedAll = MutableStateFlow(false)
    val walkthroughSkippedAll: StateFlow<Boolean> = _walkthroughSkippedAll

    private val _seenTransactionsTip = MutableStateFlow(false)
    val seenTransactionsTip: StateFlow<Boolean> = _seenTransactionsTip

    private val _seenFrameworkTip = MutableStateFlow(false)
    val seenFrameworkTip: StateFlow<Boolean> = _seenFrameworkTip

    private val _seenGoalsTip = MutableStateFlow(false)
    val seenGoalsTip: StateFlow<Boolean> = _seenGoalsTip

    private val _seenReportsTip = MutableStateFlow(false)
    val seenReportsTip: StateFlow<Boolean> = _seenReportsTip

    // Routine update changelog ("What's New")
    private val _shouldShowWhatsNew = MutableStateFlow(false)
    val shouldShowWhatsNew: StateFlow<Boolean> = _shouldShowWhatsNew

    // Daily No-Spend Check-In dates (ISO yyyy-MM-dd) for Goal Gradient streaks
    private val _noSpendCheckInDates = MutableStateFlow<Set<String>>(emptySet())
    val noSpendCheckInDates: StateFlow<Set<String>> = _noSpendCheckInDates

    val supportedCurrencies = listOf("₹", "$", "€", "£", "¥")

    fun init(context: Context) {
        FormDraftStore.init(context)
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _soundEnabled.value = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        _currencySymbol.value = prefs.getString(KEY_CURRENCY_SYMBOL, "₹") ?: "₹"
        _themeMode.value = prefs.getString(KEY_THEME_MODE, "system") ?: "system"
        _appLanguage.value = AppLanguage.fromTag(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.DEFAULT.tag)).tag
        _biometricLockEnabled.value = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false)
        _privacyModeEnabled.value = prefs.getBoolean(KEY_PRIVACY_MODE, false)
        _subtractCreditCardOnDashboard.value = prefs.getBoolean(KEY_SUBTRACT_CC_ON_DASHBOARD, false)
        _smsTrackingEnabled.value = prefs.getBoolean(KEY_SMS_TRACKING, false)
        _autoApproveSms.value = prefs.getBoolean(KEY_AUTO_APPROVE_SMS, false)
        _emergencyTargetMonths.value = prefs.getInt(KEY_EMERGENCY_TARGET_MONTHS, 6)
        _emergencyCustomTarget.value = prefs.getFloat(KEY_EMERGENCY_CUSTOM_TARGET, 0.0f).toDouble()
        _emergencyExpenseOverride.value = prefs.getFloat(KEY_EMERGENCY_EXPENSE_OVERRIDE, 0.0f).toDouble()
        _creditCardAlertsEnabled.value = prefs.getBoolean(KEY_CREDIT_CARD_ALERTS_ENABLED, true)
        _ccDeficitAlertsEnabled.value = prefs.getBoolean(KEY_CC_DEFICIT_ALERTS_ENABLED, true)
        _ccUtilizationThreshold.value = prefs.getInt(KEY_CC_UTILIZATION_THRESHOLD, 70)
        _paymentRemindersEnabled.value = prefs.getBoolean(KEY_PAYMENT_REMINDERS_ENABLED, true)
        _lastDismissedWrappedMonth.value = prefs.getString(KEY_LAST_DISMISSED_WRAPPED_MONTH, null)
        _activeFrameworkId.value = prefs.getString(KEY_ACTIVE_FRAMEWORK_ID, "vedic") ?: "vedic"
        _isFrameworkConfigured.value = prefs.getBoolean(KEY_FRAMEWORK_CONFIGURED, false)
        _monthlyIncomeOverride.value = prefs.getString(KEY_MONTHLY_INCOME_OVERRIDE, null)?.toDoubleOrNull() ?: 0.0
        _safeToSpendCapByLiquidity.value = prefs.getBoolean(KEY_SAFE_TO_SPEND_CAP_LIQUIDITY, true)
        _safeToSpendIncludeBills.value = prefs.getBoolean(KEY_SAFE_TO_SPEND_INCLUDE_BILLS, true)
        _countUnspentAsWealthBucket.value = prefs.getBoolean(KEY_COUNT_UNSPENT_AS_WEALTH, true)
        _hasCompletedOnboarding.value = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        _hasCompletedReview.value = prefs.getBoolean(KEY_REVIEW_COMPLETED, false)
        _lastTransactionPaySource.value = prefs.getString(KEY_LAST_TXN_PAY_SOURCE, "account") ?: "account"
        val savedCardId = prefs.getLong(KEY_LAST_USED_CREDIT_CARD_ID, -1L)
        _lastUsedCreditCardId.value = if (savedCardId > 0L) savedCardId else null

        _exitBehavior.value = ExitBehavior.fromKey(prefs.getString(KEY_EXIT_BEHAVIOR, null))
        _walkthroughPending.value = prefs.getBoolean(KEY_WALKTHROUGH_PENDING, false)
        _walkthroughSkippedAll.value = prefs.getBoolean(KEY_WALKTHROUGH_SKIPPED_ALL, false)
        _seenTransactionsTip.value = prefs.getBoolean(KEY_SEEN_TIP_TRANSACTIONS, false)
        _seenFrameworkTip.value = prefs.getBoolean(KEY_SEEN_TIP_FRAMEWORK, false)
        _seenGoalsTip.value = prefs.getBoolean(KEY_SEEN_TIP_GOALS, false)
        _seenReportsTip.value = prefs.getBoolean(KEY_SEEN_TIP_REPORTS, false)

        val storedVersionCode = if (prefs.contains(KEY_LAST_SEEN_VERSION_CODE)) {
            prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
        } else {
            null
        }
        val currentVersionCode = BuildConfig.VERSION_CODE
        val showWhatsNew = WhatsNewEvaluator.shouldShowOnStartup(
            hasCompletedOnboarding = _hasCompletedOnboarding.value,
            storedVersionCode = storedVersionCode,
            currentVersionCode = currentVersionCode,
        )
        _shouldShowWhatsNew.value = showWhatsNew
        if (!_hasCompletedOnboarding.value && storedVersionCode == null) {
            prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode).apply()
        }

        if (!prefs.contains(KEY_FIRST_INSTALL_TIME)) {
            prefs.edit().putLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis()).apply()
        }
        _noSpendCheckInDates.value = prefs.getStringSet(KEY_NO_SPEND_CHECKIN_DATES, emptySet())?.toSet() ?: emptySet()
    }

    fun setSoundEnabled(value: Boolean) {
        _soundEnabled.value = value
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()
    }

    fun setCurrencySymbol(symbol: String) {
        _currencySymbol.value = symbol
        prefs.edit().putString(KEY_CURRENCY_SYMBOL, symbol).apply()
    }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_THEME_MODE, mode).apply()
        }
    }

    fun hasExplicitAppLanguage(): Boolean =
        ::prefs.isInitialized && prefs.contains(KEY_APP_LANGUAGE)

    fun setAppLanguage(languageTag: String) {
        val resolved = AppLanguage.fromTag(languageTag).tag
        _appLanguage.value = resolved
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_APP_LANGUAGE, resolved).apply()
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        _biometricLockEnabled.value = enabled
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
    }

    fun setPrivacyModeEnabled(enabled: Boolean) {
        _privacyModeEnabled.value = enabled
        prefs.edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
    }

    fun setSubtractCreditCardOnDashboard(enabled: Boolean) {
        _subtractCreditCardOnDashboard.value = enabled
        prefs.edit().putBoolean(KEY_SUBTRACT_CC_ON_DASHBOARD, enabled).apply()
    }

    fun setSmsTrackingEnabled(enabled: Boolean) {
        _smsTrackingEnabled.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_SMS_TRACKING, enabled).apply()
        }
    }

    fun setAutoApproveSms(enabled: Boolean) {
        _autoApproveSms.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_AUTO_APPROVE_SMS, enabled).apply()
        }
    }

    fun setEmergencyTargetMonths(months: Int) {
        _emergencyTargetMonths.value = months
        prefs.edit().putInt(KEY_EMERGENCY_TARGET_MONTHS, months).apply()
    }

    fun setEmergencyCustomTarget(target: Double) {
        _emergencyCustomTarget.value = target
        prefs.edit().putFloat(KEY_EMERGENCY_CUSTOM_TARGET, target.toFloat()).apply()
    }

    fun setEmergencyExpenseOverride(expense: Double) {
        _emergencyExpenseOverride.value = expense
        prefs.edit().putFloat(KEY_EMERGENCY_EXPENSE_OVERRIDE, expense.toFloat()).apply()
    }

    fun setCreditCardAlertsEnabled(enabled: Boolean) {
        _creditCardAlertsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_CREDIT_CARD_ALERTS_ENABLED, enabled).apply()
    }

    fun setCcDeficitAlertsEnabled(enabled: Boolean) {
        _ccDeficitAlertsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_CC_DEFICIT_ALERTS_ENABLED, enabled).apply()
    }

    fun setCcUtilizationThreshold(threshold: Int) {
        _ccUtilizationThreshold.value = threshold
        prefs.edit().putInt(KEY_CC_UTILIZATION_THRESHOLD, threshold).apply()
    }

    fun setPaymentRemindersEnabled(enabled: Boolean) {
        _paymentRemindersEnabled.value = enabled
        prefs.edit().putBoolean(KEY_PAYMENT_REMINDERS_ENABLED, enabled).apply()
    }

    fun dismissWrappedForMonth(yearMonth: String) {
        _lastDismissedWrappedMonth.value = yearMonth
        prefs.edit().putString(KEY_LAST_DISMISSED_WRAPPED_MONTH, yearMonth).apply()
    }

    // --- Budgeting Framework & Safe-to-Spend Helpers ---
    fun setActiveFrameworkId(frameworkId: String, markConfigured: Boolean = true) {
        _activeFrameworkId.value = frameworkId
        if (markConfigured) {
            _isFrameworkConfigured.value = true
        }
        if (::prefs.isInitialized) {
            prefs.edit().apply {
                putString(KEY_ACTIVE_FRAMEWORK_ID, frameworkId)
                if (markConfigured) putBoolean(KEY_FRAMEWORK_CONFIGURED, true)
            }.apply()
        }
    }

    fun setFrameworkConfigured(configured: Boolean) {
        _isFrameworkConfigured.value = configured
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_FRAMEWORK_CONFIGURED, configured).apply()
        }
    }

    fun setMonthlyIncomeOverride(income: Double) {
        val sanitized = income.coerceAtLeast(0.0)
        _monthlyIncomeOverride.value = sanitized
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_MONTHLY_INCOME_OVERRIDE, sanitized.toString()).apply()
        }
    }

    fun setSafeToSpendCapByLiquidity(enabled: Boolean) {
        _safeToSpendCapByLiquidity.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_SAFE_TO_SPEND_CAP_LIQUIDITY, enabled).apply()
        }
    }

    fun setSafeToSpendIncludeBills(enabled: Boolean) {
        _safeToSpendIncludeBills.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_SAFE_TO_SPEND_INCLUDE_BILLS, enabled).apply()
        }
    }

    fun setCountUnspentAsWealthBucket(enabled: Boolean) {
        _countUnspentAsWealthBucket.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_COUNT_UNSPENT_AS_WEALTH, enabled).apply()
        }
    }

    // --- Onboarding & Review Helpers ---
    fun setHasCompletedOnboarding(completed: Boolean) {
        _hasCompletedOnboarding.value = completed
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
        }
    }

    // --- Back Button Exit Behavior ---
    fun setExitBehavior(behavior: ExitBehavior) {
        _exitBehavior.value = behavior
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_EXIT_BEHAVIOR, behavior.storageKey).apply()
        }
    }

    // --- Dynamic Walkthrough & Interactive Feature Prompts ---
    fun startInteractiveWalkthrough() {
        _walkthroughPending.value = true
        _walkthroughSkippedAll.value = false
        if (::prefs.isInitialized) {
            prefs.edit()
                .putBoolean(KEY_WALKTHROUGH_PENDING, true)
                .putBoolean(KEY_WALKTHROUGH_SKIPPED_ALL, false)
                .apply()
        }
    }

    fun completeDashboardWalkthrough() {
        _walkthroughPending.value = false
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_WALKTHROUGH_PENDING, false).apply()
        }
    }

    fun skipAllWalkthrough() {
        _walkthroughPending.value = false
        _walkthroughSkippedAll.value = true
        _seenTransactionsTip.value = true
        _seenFrameworkTip.value = true
        _seenGoalsTip.value = true
        _seenReportsTip.value = true
        if (::prefs.isInitialized) {
            prefs.edit()
                .putBoolean(KEY_WALKTHROUGH_PENDING, false)
                .putBoolean(KEY_WALKTHROUGH_SKIPPED_ALL, true)
                .putBoolean(KEY_SEEN_TIP_TRANSACTIONS, true)
                .putBoolean(KEY_SEEN_TIP_FRAMEWORK, true)
                .putBoolean(KEY_SEEN_TIP_GOALS, true)
                .putBoolean(KEY_SEEN_TIP_REPORTS, true)
                .apply()
        }
    }

    fun markFeatureTipSeen(feature: WalkthroughFeature) {
        val key = when (feature) {
            WalkthroughFeature.TRANSACTIONS -> {
                _seenTransactionsTip.value = true
                KEY_SEEN_TIP_TRANSACTIONS
            }
            WalkthroughFeature.FRAMEWORK -> {
                _seenFrameworkTip.value = true
                KEY_SEEN_TIP_FRAMEWORK
            }
            WalkthroughFeature.GOALS -> {
                _seenGoalsTip.value = true
                KEY_SEEN_TIP_GOALS
            }
            WalkthroughFeature.REPORTS -> {
                _seenReportsTip.value = true
                KEY_SEEN_TIP_REPORTS
            }
        }
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(key, true).apply()
        }
    }

    fun resetWalkthroughForReplay() {
        _walkthroughPending.value = true
        _walkthroughSkippedAll.value = false
        _seenTransactionsTip.value = false
        _seenFrameworkTip.value = false
        _seenGoalsTip.value = false
        _seenReportsTip.value = false
        if (::prefs.isInitialized) {
            prefs.edit()
                .putBoolean(KEY_WALKTHROUGH_PENDING, true)
                .putBoolean(KEY_WALKTHROUGH_SKIPPED_ALL, false)
                .putBoolean(KEY_SEEN_TIP_TRANSACTIONS, false)
                .putBoolean(KEY_SEEN_TIP_FRAMEWORK, false)
                .putBoolean(KEY_SEEN_TIP_GOALS, false)
                .putBoolean(KEY_SEEN_TIP_REPORTS, false)
                .apply()
        }
    }

    // --- What's New Helpers ---
    fun markWhatsNewSeen(versionCode: Int = BuildConfig.VERSION_CODE) {
        _shouldShowWhatsNew.value = false
        if (::prefs.isInitialized) {
            prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, versionCode).apply()
        }
    }

    internal fun resetForTest() {
        _themeMode.value = "system"
        _exitBehavior.value = ExitBehavior.CONFIRM_DIALOG
        _walkthroughPending.value = false
        _walkthroughSkippedAll.value = false
        _seenTransactionsTip.value = false
        _seenFrameworkTip.value = false
        _seenGoalsTip.value = false
        _seenReportsTip.value = false
        _shouldShowWhatsNew.value = false
        _noSpendCheckInDates.value = emptySet()
    }

    fun recordNoSpendCheckIn(date: java.time.LocalDate = java.time.LocalDate.now()) {
        val cutoff = date.minusDays(120).toString()
        val updated = (_noSpendCheckInDates.value.filter { it >= cutoff } + date.toString()).toSet()
        _noSpendCheckInDates.value = updated
        if (::prefs.isInitialized) {
            prefs.edit().putStringSet(KEY_NO_SPEND_CHECKIN_DATES, HashSet(updated)).apply()
        }
    }

    fun removeNoSpendCheckIn(date: java.time.LocalDate = java.time.LocalDate.now()) {
        val target = date.toString()
        val updated = (_noSpendCheckInDates.value - target).toSet()
        _noSpendCheckInDates.value = updated
        if (::prefs.isInitialized) {
            prefs.edit().putStringSet(KEY_NO_SPEND_CHECKIN_DATES, HashSet(updated)).apply()
        }
    }

    fun recordSession() {
        val current = prefs.getInt(KEY_APP_SESSION_COUNT, 0)
        prefs.edit().putInt(KEY_APP_SESSION_COUNT, current + 1).apply()
    }

    fun incrementTransactionCountForReview() {
        val current = prefs.getInt(KEY_TRANSACTION_COUNT_FOR_REVIEW, 0)
        prefs.edit().putInt(KEY_TRANSACTION_COUNT_FOR_REVIEW, current + 1).apply()
    }

    fun shouldShowReviewPrompt(): Boolean {
        if (_hasCompletedReview.value) return false
        val dismissCount = prefs.getInt(KEY_REVIEW_DISMISS_COUNT, 0)
        if (dismissCount >= 3) return false

        val firstInstall = prefs.getLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis())
        val now = System.currentTimeMillis()
        val daysSinceInstall = (now - firstInstall) / (1000L * 60 * 60 * 24)
        val sessions = prefs.getInt(KEY_APP_SESSION_COUNT, 0)
        val txnCount = prefs.getInt(KEY_TRANSACTION_COUNT_FOR_REVIEW, 0)

        val lastPromptTime = prefs.getLong(KEY_REVIEW_LAST_PROMPT_TIME, 0L)
        val daysSinceLastPrompt = (now - lastPromptTime) / (1000L * 60 * 60 * 24)

        // Trigger condition: at least 3 days installed, at least 5 sessions, at least 5 transactions logged,
        // and at least 14 days since last dismissal (or never prompted yet)
        return daysSinceInstall >= 3 && sessions >= 5 && txnCount >= 5 && (lastPromptTime == 0L || daysSinceLastPrompt >= 14)
    }

    fun recordReviewPromptShown() {
        prefs.edit().putLong(KEY_REVIEW_LAST_PROMPT_TIME, System.currentTimeMillis()).apply()
    }

    fun recordReviewDismissed() {
        val dismissCount = prefs.getInt(KEY_REVIEW_DISMISS_COUNT, 0)
        prefs.edit()
            .putInt(KEY_REVIEW_DISMISS_COUNT, dismissCount + 1)
            .putLong(KEY_REVIEW_LAST_PROMPT_TIME, System.currentTimeMillis())
            .apply()
    }

    fun markReviewCompleted() {
        _hasCompletedReview.value = true
        prefs.edit().putBoolean(KEY_REVIEW_COMPLETED, true).apply()
    }

    fun hasSentDay13TrialReminder(): Boolean =
        ::prefs.isInitialized && prefs.getBoolean(KEY_DAY13_TRIAL_REMINDER_SENT, false)

    fun markDay13TrialReminderSent() {
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_DAY13_TRIAL_REMINDER_SENT, true).apply()
        }
    }

    fun exportFrameworkBackupSettings(): com.moneymanagement.app.data.backup.BackupFrameworkSettings =
        com.moneymanagement.app.data.backup.BackupFrameworkSettings(
            activeFrameworkId = _activeFrameworkId.value,
            isFrameworkConfigured = _isFrameworkConfigured.value,
            monthlyIncomeOverride = _monthlyIncomeOverride.value,
            safeToSpendCapByLiquidity = _safeToSpendCapByLiquidity.value,
            safeToSpendIncludeBills = _safeToSpendIncludeBills.value,
            countUnspentAsWealthBucket = _countUnspentAsWealthBucket.value,
        )

    fun applyRestoredFrameworkSettings(
        settings: com.moneymanagement.app.data.backup.BackupFrameworkSettings,
        validFrameworkIds: Set<String>,
    ) {
        val targetFrameworkId = when {
            settings.activeFrameworkId in validFrameworkIds -> settings.activeFrameworkId
            "vedic" in validFrameworkIds -> "vedic"
            validFrameworkIds.isNotEmpty() -> validFrameworkIds.first()
            else -> "vedic"
        }
        setActiveFrameworkId(targetFrameworkId, markConfigured = settings.isFrameworkConfigured)
        setFrameworkConfigured(settings.isFrameworkConfigured)
        setMonthlyIncomeOverride(settings.monthlyIncomeOverride)
        setSafeToSpendCapByLiquidity(settings.safeToSpendCapByLiquidity)
        setSafeToSpendIncludeBills(settings.safeToSpendIncludeBills)
        setCountUnspentAsWealthBucket(settings.countUnspentAsWealthBucket)
    }

    fun reconcileLastUsedCreditCard(validCardIds: Set<Long>) {
        val currentCardId = _lastUsedCreditCardId.value
        val cardIsValid = currentCardId != null && currentCardId in validCardIds
        if (!cardIsValid) {
            _lastUsedCreditCardId.value = null
            if (_lastTransactionPaySource.value == "card") {
                _lastTransactionPaySource.value = "account"
            }
            if (::prefs.isInitialized) {
                prefs.edit().apply {
                    remove(KEY_LAST_USED_CREDIT_CARD_ID)
                    if (_lastTransactionPaySource.value != "card") {
                        putString(KEY_LAST_TXN_PAY_SOURCE, "account")
                    }
                }.apply()
            }
        }
    }

    fun recordLastTransactionPaymentMethod(paySource: String, creditCardId: Long?) {
        val normalizedSource = if (paySource == "card" && creditCardId != null) "card" else "account"
        val resolvedCardId = if (normalizedSource == "card") creditCardId else _lastUsedCreditCardId.value
        _lastTransactionPaySource.value = normalizedSource
        _lastUsedCreditCardId.value = resolvedCardId
        if (::prefs.isInitialized) {
            prefs.edit().apply {
                putString(KEY_LAST_TXN_PAY_SOURCE, normalizedSource)
                if (resolvedCardId != null) {
                    putLong(KEY_LAST_USED_CREDIT_CARD_ID, resolvedCardId)
                } else {
                    remove(KEY_LAST_USED_CREDIT_CARD_ID)
                }
            }.apply()
        }
    }
}

