package com.moneymanagement.app.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Singleton holding all app-wide user preferences: sound toggle, currency symbol,
 * and theme mode. Backed by SharedPreferences.
 */
object AppSettings {
    private const val PREFS_NAME = "app_settings"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_CURRENCY_SYMBOL = "currency_symbol"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_BIOMETRIC_LOCK = "biometric_lock"
    private const val KEY_PRIVACY_MODE = "privacy_mode"
    private const val KEY_SMS_TRACKING = "sms_tracking"
    private const val KEY_AUTO_APPROVE_SMS = "auto_approve_sms"
    private const val KEY_EMERGENCY_TARGET_MONTHS = "emergency_target_months"
    private const val KEY_EMERGENCY_CUSTOM_TARGET = "emergency_custom_target"
    private const val KEY_EMERGENCY_EXPENSE_OVERRIDE = "emergency_expense_override"
    private const val KEY_CREDIT_CARD_ALERTS_ENABLED = "credit_card_alerts_enabled"
    private const val KEY_CC_DEFICIT_ALERTS_ENABLED = "cc_deficit_alerts_enabled"
    private const val KEY_CC_UTILIZATION_THRESHOLD = "cc_utilization_threshold"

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

    // Biometric Security Lock
    private val _biometricLockEnabled = MutableStateFlow(false)
    val biometricLockEnabled: StateFlow<Boolean> = _biometricLockEnabled

    // Privacy Mask Mode (masks dashboard balances)
    private val _privacyModeEnabled = MutableStateFlow(false)
    val privacyModeEnabled: StateFlow<Boolean> = _privacyModeEnabled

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

    val supportedCurrencies = listOf("₹", "$", "€", "£", "¥")

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _soundEnabled.value = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        _currencySymbol.value = prefs.getString(KEY_CURRENCY_SYMBOL, "₹") ?: "₹"
        _themeMode.value = prefs.getString(KEY_THEME_MODE, "system") ?: "system"
        _biometricLockEnabled.value = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false)
        _privacyModeEnabled.value = prefs.getBoolean(KEY_PRIVACY_MODE, false)
        _smsTrackingEnabled.value = prefs.getBoolean(KEY_SMS_TRACKING, false)
        _autoApproveSms.value = prefs.getBoolean(KEY_AUTO_APPROVE_SMS, false)
        _emergencyTargetMonths.value = prefs.getInt(KEY_EMERGENCY_TARGET_MONTHS, 6)
        _emergencyCustomTarget.value = prefs.getFloat(KEY_EMERGENCY_CUSTOM_TARGET, 0.0f).toDouble()
        _emergencyExpenseOverride.value = prefs.getFloat(KEY_EMERGENCY_EXPENSE_OVERRIDE, 0.0f).toDouble()
        _creditCardAlertsEnabled.value = prefs.getBoolean(KEY_CREDIT_CARD_ALERTS_ENABLED, true)
        _ccDeficitAlertsEnabled.value = prefs.getBoolean(KEY_CC_DEFICIT_ALERTS_ENABLED, true)
        _ccUtilizationThreshold.value = prefs.getInt(KEY_CC_UTILIZATION_THRESHOLD, 70)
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
        prefs.edit().putString(KEY_THEME_MODE, mode).apply()
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        _biometricLockEnabled.value = enabled
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
    }

    fun setPrivacyModeEnabled(enabled: Boolean) {
        _privacyModeEnabled.value = enabled
        prefs.edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
    }

    fun setSmsTrackingEnabled(enabled: Boolean) {
        _smsTrackingEnabled.value = enabled
        prefs.edit().putBoolean(KEY_SMS_TRACKING, enabled).apply()
    }

    fun setAutoApproveSms(enabled: Boolean) {
        _autoApproveSms.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_APPROVE_SMS, enabled).apply()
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
}

