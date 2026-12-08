package com.moneymanagement.app.review

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import com.google.android.play.core.review.ReviewManagerFactory
import com.moneymanagement.app.BuildConfig
import com.moneymanagement.app.R
import com.moneymanagement.app.settings.AppLinks
import com.moneymanagement.app.settings.AppSettings

object InAppReviewManager {
    private const val TAG = "InAppReviewManager"

    /**
     * Attempts to launch the official Google Play In-App Review flow.
     * If the In-App Review flow fails or is unavailable, falls back to opening the Play Store page.
     */
    fun launchReviewFlow(activity: Activity, onComplete: () -> Unit = {}) {
        try {
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val reviewInfo = task.result
                    val flow = manager.launchReviewFlow(activity, reviewInfo)
                    flow.addOnCompleteListener { _ ->
                        Log.d(TAG, "In-app review flow finished.")
                        AppSettings.markReviewCompleted()
                        onComplete()
                    }
                } else {
                    Log.w(TAG, "Request review flow failed, redirecting to Play Store", task.exception)
                    openPlayStore(activity)
                    AppSettings.markReviewCompleted()
                    onComplete()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during review flow request", e)
            openPlayStore(activity)
            AppSettings.markReviewCompleted()
            onComplete()
        }
    }

    /**
     * Directly opens the app's Google Play Store listing via Play Store app, market://, or web fallback.
     */
    fun openPlayStore(context: Context) {
        val packageName = context.packageName
        val marketUri = Uri.parse("market://details?id=$packageName")
        val webUri = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")

        fun buildIntent(uri: Uri, targetPackage: String? = null, isMarket: Boolean = false): Intent =
            Intent(Intent.ACTION_VIEW, uri).apply {
                if (targetPackage != null) setPackage(targetPackage)
                if (isMarket) {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NO_HISTORY or
                            Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                            Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                    )
                }
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

        val candidates = listOf(
            buildIntent(marketUri, targetPackage = "com.android.vending", isMarket = true),
            buildIntent(marketUri, isMarket = true),
            buildIntent(webUri),
        )

        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Try the next Play Store / browser target
            }
        }

        Log.w(TAG, "Unable to open Google Play Store or browser for $packageName")
        Toast.makeText(context, context.getString(R.string.review_play_store_error), Toast.LENGTH_SHORT).show()
    }

    /**
     * Opens user's default email client pre-populated with device details for developer support & feedback.
     */
    fun openFeedbackEmail(
        context: Context,
        subject: String = "Aura Money Feedback (v${BuildConfig.VERSION_NAME} - Android ${Build.VERSION.RELEASE})",
        bodyPrefix: String = "",
        includeDeviceInfo: Boolean = true,
    ) {
        try {
            val deviceInfo = if (includeDeviceInfo) {
                "\n\n--- Device Info ---\nApp Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\nAndroid OS: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n"
            } else {
                ""
            }
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(AppLinks.SUPPORT_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, "$bodyPrefix$deviceInfo")
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "No email client found", e)
            Toast.makeText(context, context.getString(R.string.review_no_email_app), Toast.LENGTH_SHORT).show()
        }
    }

    fun openExternalUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open URL: $url", e)
            Toast.makeText(context, context.getString(R.string.common_no_browser_app), Toast.LENGTH_SHORT).show()
        }
    }
}
