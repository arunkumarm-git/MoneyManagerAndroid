package com.moneymanagement.app.review

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import com.google.android.play.core.review.ReviewManagerFactory
import com.moneymanagement.app.BuildConfig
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
     * Directly opens the app's Google Play Store listing via market:// link or web fallback.
     */
    fun openPlayStore(context: Context) {
        val packageName = context.packageName
        try {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(marketIntent)
        } catch (e: ActivityNotFoundException) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(webIntent)
        }
    }

    /**
     * Opens user's default email client pre-populated with device details for developer support & feedback.
     */
    fun openFeedbackEmail(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@moneymanagement.app"))
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Money Management Feedback (v${BuildConfig.VERSION_NAME} - Android ${Build.VERSION.RELEASE})"
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    "\n\n--- Device Info ---\nApp Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\nAndroid OS: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n"
                )
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "No email client found", e)
            Toast.makeText(context, "No email app found to send feedback.", Toast.LENGTH_SHORT).show()
        }
    }
}
