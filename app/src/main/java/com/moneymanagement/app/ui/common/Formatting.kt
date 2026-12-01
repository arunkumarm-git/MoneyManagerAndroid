package com.moneymanagement.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.TransferBlue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

import com.moneymanagement.app.settings.AppSettings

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
        "expense" -> "-"
        else -> ""
    }
    val absAmount = kotlin.math.abs(amount)
    return if (sign.isNotEmpty()) "$sign ${AppSettings.currencySymbol.value}${formatMoney(absAmount, decimals)}" else "${AppSettings.currencySymbol.value}${formatMoney(absAmount, decimals)}"
}

private val DISPLAY_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
private val DISPLAY_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())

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

fun relativeDateLabel(isoDate: String): String {
    val date = parseLocalDate(isoDate) ?: return isoDate
    val today = LocalDate.now()
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DISPLAY_DATE_FORMAT)
    }
}

fun formatTransactionItemDate(dateStr: String): String {
    if (dateStr.isBlank()) return ""
    return runCatching {
        if (dateStr.contains('T')) {
            val ldt = LocalDateTime.parse(dateStr)
            "${ldt.toLocalDate().format(DISPLAY_DATE_FORMAT)} · ${ldt.format(DISPLAY_TIME_FORMAT)}"
        } else {
            val ld = LocalDate.parse(dateStr)
            ld.format(DISPLAY_DATE_FORMAT)
        }
    }.getOrElse {
        parseLocalDate(dateStr)?.format(DISPLAY_DATE_FORMAT) ?: dateStr
    }
}
