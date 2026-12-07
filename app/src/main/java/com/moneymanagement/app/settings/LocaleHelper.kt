package com.moneymanagement.app.settings

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.moneymanagement.app.notifications.NotificationHelper
import java.util.Locale

/**
 * Coordinates per-app locale selection across AppCompat (API 26–32), Android 13+ LocaleManager,
 * and background Contexts (Workers / BroadcastReceivers) while enforcing English as initial default.
 */
object LocaleHelper {

    fun currentLanguage(): AppLanguage =
        AppLanguage.fromTag(AppSettings.appLanguage.value)

    fun currentLocale(): Locale =
        currentLanguage().locale

    /**
     * Ensures initial launches and legacy upgrades start in English unless the user explicitly
     * chose another language, and reconciles Android 13+ system App Languages changes.
     */
    fun applyStartupLocale(context: Context) {
        AppSettings.init(context)

        if (!AppSettings.hasExplicitAppLanguage()) {
            val defaultTag = AppLanguage.DEFAULT.tag
            AppSettings.setAppLanguage(defaultTag)
            applyAppCompatLocaleIfNeeded(defaultTag)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val systemAppLocales = localeManager?.applicationLocales
            if (systemAppLocales != null && !systemAppLocales.isEmpty) {
                val systemTag = systemAppLocales[0]?.toLanguageTag()
                if (AppLanguage.isSupportedTag(systemTag)) {
                    val resolved = AppLanguage.fromTag(systemTag).tag
                    if (resolved != AppSettings.appLanguage.value) {
                        AppSettings.setAppLanguage(resolved)
                    }
                    return
                }
            }
        }

        applyAppCompatLocaleIfNeeded(AppSettings.appLanguage.value)
    }

    /**
     * Syncs changes made while the app was backgrounded (e.g. via Android 13+ System App Languages).
     */
    fun syncFromSystemIfChanged(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
        val appLocales = localeManager.applicationLocales
        if (appLocales.isEmpty) return
        val tag = appLocales[0]?.toLanguageTag() ?: return
        if (!AppLanguage.isSupportedTag(tag)) return
        val resolved = AppLanguage.fromTag(tag).tag
        if (resolved != AppSettings.appLanguage.value) {
            AppSettings.setAppLanguage(resolved)
            NotificationHelper.createChannel(localizedContext(context, resolved))
        }
    }

    /**
     * Persists and applies the user-selected language immediately across the app and notification channels.
     */
    fun selectLanguage(context: Context, languageTag: String) {
        val target = AppLanguage.fromTag(languageTag).tag
        val changed = AppSettings.appLanguage.value != target || !AppSettings.hasExplicitAppLanguage()
        AppSettings.setAppLanguage(target)
        applyAppCompatLocaleIfNeeded(target)
        if (changed) {
            NotificationHelper.createChannel(localizedContext(context, target))
        }
    }

    /**
     * Returns a Context configured with the user's selected app locale.
     * Essential for WorkManager workers and BroadcastReceivers on Android 8–12 (API 26–32).
     */
    fun localizedContext(
        context: Context,
        languageTag: String = AppSettings.appLanguage.value,
    ): Context {
        val locale = AppLanguage.fromTag(languageTag).locale
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    private fun applyAppCompatLocaleIfNeeded(languageTag: String) {
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val currentPrimary = currentTags.split(',').firstOrNull()?.trim().orEmpty()
        if (!currentPrimary.equals(languageTag, ignoreCase = true) ||
            AppCompatDelegate.getApplicationLocales().isEmpty
        ) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
        }
    }
}
