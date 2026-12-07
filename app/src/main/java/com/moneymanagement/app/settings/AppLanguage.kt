package com.moneymanagement.app.settings

import java.util.Locale

/**
 * Supported in-app display languages.
 * English is always the default fallback on initial launch.
 */
enum class AppLanguage(
    val tag: String,
    val nativeLabel: String,
    val englishLabel: String,
) {
    ENGLISH(
        tag = "en",
        nativeLabel = "English",
        englishLabel = "English",
    ),
    TAMIL(
        tag = "ta",
        nativeLabel = "தமிழ்",
        englishLabel = "Tamil",
    ),
    HINDI(
        tag = "hi",
        nativeLabel = "हिन्दी",
        englishLabel = "Hindi",
    );

    val locale: Locale
        get() = Locale.forLanguageTag(tag)

    companion object {
        val DEFAULT: AppLanguage = ENGLISH

        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return DEFAULT
            val normalized = tag.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
            return entries.firstOrNull { it.tag == normalized } ?: DEFAULT
        }

        fun isSupportedTag(tag: String?): Boolean {
            if (tag.isNullOrBlank()) return false
            val normalized = tag.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
            return entries.any { it.tag == normalized }
        }
    }
}
