package com.moneymanagement.app.settings

/**
 * Centralized external links and contact addresses for Aura Money.
 * Note: All external links launch user-initiated system intents (browser / email / Play Store)
 * so the app remains 100% offline with zero background network calls.
 */
object AppLinks {
    const val SUPPORT_EMAIL = "marunkumar.datascientist@gmail.com"
    const val COMMUNITY_REDDIT_URL = "https://www.reddit.com/r/Aura_Money/"

    fun playStoreUrl(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"
}
