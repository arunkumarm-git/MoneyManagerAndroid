package com.moneymanagement.app.ui.common

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.hasTransactionTag
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.TransferBlue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatMoney(value: Double, decimals: Int = 2): String =
    String.format(Locale.US, "%,.${decimals}f", value)

fun formatMoneyWithSymbol(value: Double, decimals: Int = 2, masked: Boolean = false): String {
    if (masked) return "${AppSettings.currencySymbol.value} ••••••"
    val symbol = AppSettings.currencySymbol.value
    val absValue = kotlin.math.abs(value)
    return if (value < 0.0) "-$symbol ${formatMoney(absValue, decimals)}" else "$symbol ${formatMoney(value, decimals)}"
}

fun formatSignedMoneyWithSymbol(value: Double, decimals: Int = 2, masked: Boolean = false): String {
    if (masked) return "••••••"
    val symbol = AppSettings.currencySymbol.value
    val absValue = kotlin.math.abs(value)
    val sign = if (value > 0.0) "+" else if (value < 0.0) "-" else ""
    return if (sign.isNotEmpty()) "$sign$symbol ${formatMoney(absValue, decimals)}" else "$symbol ${formatMoney(0.0, decimals)}"
}

fun parseHexColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrElse { fallback }

fun amountColor(type: String): Color = when (type) {
    "income" -> IncomeGreen
    "expense" -> ExpenseRed
    else -> TransferBlue
}

fun signedAmountText(type: String, amount: Double, decimals: Int = 2, masked: Boolean = false): String {
    if (masked) return "••••••"
    val sign = when (type) {
        "income" -> "+"
        "expense", Transaction.TYPE_CARD_PAYMENT -> "-"
        else -> ""
    }
    val absAmount = kotlin.math.abs(amount)
    return if (sign.isNotEmpty()) "$sign ${AppSettings.currencySymbol.value}${formatMoney(absAmount, decimals)}" else "${AppSettings.currencySymbol.value}${formatMoney(absAmount, decimals)}"
}

private fun displayDateFormatter(locale: Locale = LocaleHelper.currentLocale()): DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", locale)

private fun displayTimeFormatter(locale: Locale = LocaleHelper.currentLocale()): DateTimeFormatter =
    DateTimeFormatter.ofPattern("hh:mm a", locale)

fun parseLocalDate(dateStr: String): LocalDate? {
    if (dateStr.isBlank()) return null
    return runCatching {
        if (dateStr.contains('T')) {
            LocalDateTime.parse(dateStr).toLocalDate()
        } else {
            LocalDate.parse(dateStr)
        }
    }.getOrElse {
        runCatching {
            if (dateStr.length >= 10) LocalDate.parse(dateStr.substring(0, 10)) else null
        }.getOrNull()
    }
}

fun relativeDateLabel(isoDate: String, context: Context? = null): String {
    val date = parseLocalDate(isoDate) ?: return isoDate
    val today = LocalDate.now()
    return when (date) {
        today -> context?.getString(R.string.date_today) ?: "Today"
        today.minusDays(1) -> context?.getString(R.string.date_yesterday) ?: "Yesterday"
        else -> date.format(displayDateFormatter())
    }
}

@Composable
fun localizedRelativeDateLabel(isoDate: String): String {
    LocalConfiguration.current
    return relativeDateLabel(isoDate, LocalContext.current)
}

fun formatTransactionItemDate(dateStr: String): String {
    if (dateStr.isBlank()) return ""
    val dateFormatter = displayDateFormatter()
    val timeFormatter = displayTimeFormatter()
    return runCatching {
        if (dateStr.contains('T')) {
            val ldt = LocalDateTime.parse(dateStr)
            "${ldt.toLocalDate().format(dateFormatter)} · ${ldt.format(timeFormatter)}"
        } else {
            val ld = LocalDate.parse(dateStr)
            ld.format(dateFormatter)
        }
    }.getOrElse {
        parseLocalDate(dateStr)?.format(dateFormatter) ?: dateStr
    }
}

@Composable
fun localizedTransactionItemDate(dateStr: String): String {
    LocalConfiguration.current
    return formatTransactionItemDate(dateStr)
}

/**
 * Resolves a human-readable payment source label for [row], preferring credit card name,
 * localized account name, card-payment summary, or an orphaned card fallback.
 */
fun resolveTransactionSourceLabel(
    row: TransactionRow,
    localizedAccountName: (String) -> String,
    cardPaymentSubtitleFormatter: (accountLabel: String, cardLabel: String) -> String,
    fallbackAccountLabel: String,
    fallbackCardLabel: String,
): String? {
    val txn = row.txn
    val accLabel = row.accountName?.trim()?.takeIf { it.isNotEmpty() }
        ?.let(localizedAccountName)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
    val cardLabel = row.creditCardName?.trim()?.takeIf { it.isNotEmpty() }
    val isOrphanCard = hasTransactionTag(txn.tags, "Credit Card") || txn.creditCardId != null

    return when {
        txn.type.equals(Transaction.TYPE_CARD_PAYMENT, ignoreCase = true) -> {
            cardPaymentSubtitleFormatter(accLabel ?: fallbackAccountLabel, cardLabel ?: fallbackCardLabel)
        }
        cardLabel != null -> cardLabel
        accLabel != null -> accLabel
        isOrphanCard -> fallbackCardLabel
        else -> null
    }
}

/**
 * Joins non-blank display fragments with [separator] so missing segments never leave a dangling dot.
 */
fun joinDisplayParts(vararg parts: String?, separator: String = " · "): String =
    parts.mapNotNull { it?.trim()?.takeIf { part -> part.isNotEmpty() } }
        .joinToString(separator)

@Composable
fun localizedTransactionSourceLabel(row: TransactionRow): String? {
    LocalConfiguration.current
    val context = LocalContext.current
    return resolveTransactionSourceLabel(
        row = row,
        localizedAccountName = { DisplayNameMapper.accountName(context, it) },
        cardPaymentSubtitleFormatter = { acc, card -> context.getString(R.string.txn_card_payment_subtitle, acc, card) },
        fallbackAccountLabel = context.getString(R.string.common_account),
        fallbackCardLabel = context.getString(R.string.common_credit_card),
    )
}
