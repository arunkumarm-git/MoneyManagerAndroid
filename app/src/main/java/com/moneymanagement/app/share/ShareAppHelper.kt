package com.moneymanagement.app.share

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.StringRes
import com.moneymanagement.app.R
import com.moneymanagement.app.settings.AppLinks

enum class ShareMessagePreset(@param:StringRes val labelRes: Int) {
    ALL_IN_ONE(R.string.share_preset_all_in_one),
    PRIVACY_FIRST(R.string.share_preset_privacy),
    WEALTH_SAFETY_NET(R.string.share_preset_wealth),
}

object ShareAppHelper {

    fun buildPlayStoreUrl(packageName: String): String =
        AppLinks.playStoreUrl(packageName)

    fun formatShareMessage(preset: ShareMessagePreset, storeUrl: String): String = when (preset) {
        ShareMessagePreset.ALL_IN_ONE ->
            "Check out Aura Money — a calm, offline-first budget & expense tracker with daily Safe-to-Spend limits, smart category budgets, savings goals, and zero ads.\n\nDownload on Google Play: $storeUrl"
        ShareMessagePreset.PRIVACY_FIRST ->
            "Looking for a truly private expense tracker? Aura Money stores 100% of your finances locally on your phone (no cloud servers, no ads, optional biometric lock & local bank SMS parsing).\n\nGet it on Google Play: $storeUrl"
        ShareMessagePreset.WEALTH_SAFETY_NET ->
            "I use Aura Money to plan my daily Safe-to-Spend, track my 3-bucket Emergency Safety Net runway, and simulate Snowball/Avalanche debt payoff — completely offline.\n\nTry it on Google Play: $storeUrl"
    }

    fun getLocalizedMessage(context: Context, preset: ShareMessagePreset): String {
        val storeUrl = buildPlayStoreUrl(context.packageName)
        val resId = when (preset) {
            ShareMessagePreset.ALL_IN_ONE -> R.string.share_msg_all_in_one
            ShareMessagePreset.PRIVACY_FIRST -> R.string.share_msg_privacy
            ShareMessagePreset.WEALTH_SAFETY_NET -> R.string.share_msg_wealth
        }
        return context.getString(resId, storeUrl)
    }

    fun shareText(context: Context, message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_intent_subject))
                putExtra(Intent.EXTRA_TEXT, trimmed)
            }
            val chooser = Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title)).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.share_no_app_error), Toast.LENGTH_SHORT).show()
        }
    }

    fun copyStoreLink(context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val url = buildPlayStoreUrl(context.packageName)
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), url))
        Toast.makeText(context, context.getString(R.string.share_link_copied), Toast.LENGTH_SHORT).show()
    }
}
