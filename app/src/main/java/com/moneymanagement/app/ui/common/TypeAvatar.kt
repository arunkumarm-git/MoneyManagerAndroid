package com.moneymanagement.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.theme.AccountBankEnd
import com.moneymanagement.app.ui.theme.AccountBankStart
import com.moneymanagement.app.ui.theme.AccountCashEnd
import com.moneymanagement.app.ui.theme.AccountCashStart
import com.moneymanagement.app.ui.theme.AccountCreditEnd
import com.moneymanagement.app.ui.theme.AccountCreditStart
import com.moneymanagement.app.ui.theme.AccountWalletEnd
import com.moneymanagement.app.ui.theme.AccountWalletStart
import com.moneymanagement.app.ui.theme.CHART_PALETTE
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.TransferBlue
import java.text.BreakIterator
import java.util.Locale

data class CategoryVisualSpec(
    val iconKey: String?,
    val accentColor: Color,
)

enum class CategoryIconKey(val key: String) {
    FOOD("food"),
    GROCERIES("groceries"),
    TRANSPORT("transport"),
    HOUSING("housing"),
    BILLS("bills"),
    SHOPPING("shopping"),
    HEALTH("health"),
    ENTERTAINMENT("entertainment"),
    EDUCATION("education"),
    TRAVEL("travel"),
    SALARY("salary"),
    INVESTMENT("investment"),
    CHARITY("charity"),
    GIFT("gift"),
    DEBT("debt"),
    SUBSCRIPTION("subscription"),
}

/**
 * Resolves canonical or keyword-matched categories to distinct icons & accent colors
 * (Von Restorff Effect) so ledgers and reports are scannable at a glance.
 * Unknown custom categories gracefully return `iconKey = null` and render their initial grapheme.
 */
fun resolveCategoryVisualSpec(name: String, id: Long): CategoryVisualSpec {
    val lower = name.trim().lowercase(Locale.ROOT)
    val paletteFallback = CHART_PALETTE[(id % CHART_PALETTE.size).toInt().let { if (it < 0) it + CHART_PALETTE.size else it }]

    return when {
        "grocer" in lower || "supermarket" in lower || "veggie" in lower || "mart" in lower ->
            CategoryVisualSpec(CategoryIconKey.GROCERIES.key, Color(0xFF10B981))
        "food" in lower || "dining" in lower || "restaurant" in lower || "coffee" in lower || "cafe" in lower || "lunch" in lower || "dinner" in lower ->
            CategoryVisualSpec(CategoryIconKey.FOOD.key, Color(0xFFF97316))
        "transport" in lower || "fuel" in lower || "petrol" in lower || "diesel" in lower || "uber" in lower || "cab" in lower || "metro" in lower || "auto" in lower || "commute" in lower ->
            CategoryVisualSpec(CategoryIconKey.TRANSPORT.key, Color(0xFF3B82F6))
        "rent" in lower || "house" in lower || "home" in lower || "housing" in lower || "mortgage" in lower ->
            CategoryVisualSpec(CategoryIconKey.HOUSING.key, Color(0xFF6366F1))
        "bill" in lower || "utilit" in lower || "electric" in lower || "water" in lower || "internet" in lower || "wifi" in lower || "recharge" in lower || "mobile" in lower ->
            CategoryVisualSpec(CategoryIconKey.BILLS.key, Color(0xFF06B6D4))
        "subscrip" in lower || "netflix" in lower || "spotify" in lower || "prime" in lower ->
            CategoryVisualSpec(CategoryIconKey.SUBSCRIPTION.key, Color(0xFF8B5CF6))
        "shop" in lower || "cloth" in lower || "apparel" in lower || "amazon" in lower || "flipkart" in lower ->
            CategoryVisualSpec(CategoryIconKey.SHOPPING.key, Color(0xFFEC4899))
        "health" in lower || "medic" in lower || "doctor" in lower || "pharma" in lower || "hospital" in lower || "fitness" in lower || "gym" in lower ->
            CategoryVisualSpec(CategoryIconKey.HEALTH.key, Color(0xFFF43F5E))
        "entertain" in lower || "movie" in lower || "cinema" in lower || "game" in lower || "fun" in lower ->
            CategoryVisualSpec(CategoryIconKey.ENTERTAINMENT.key, Color(0xFFA855F7))
        "travel" in lower || "flight" in lower || "hotel" in lower || "vacation" in lower || "trip" in lower ->
            CategoryVisualSpec(CategoryIconKey.TRAVEL.key, Color(0xFF0EA5E9))
        "gift" in lower && "learn" !in lower ->
            CategoryVisualSpec(CategoryIconKey.GIFT.key, Color(0xFFE11D48))
        "learn" in lower || "educat" in lower || "course" in lower || "book" in lower || "school" in lower || "college" in lower || "tuition" in lower ->
            CategoryVisualSpec(CategoryIconKey.EDUCATION.key, Color(0xFF8B5CF6))
        "salary" in lower || "wage" in lower || "paycheck" in lower || "freelance" in lower || "bonus" in lower || "income" in lower ->
            CategoryVisualSpec(CategoryIconKey.SALARY.key, Color(0xFF10B981))
        "invest" in lower || "sip" in lower || "mutual" in lower || "stock" in lower || "dividend" in lower ->
            CategoryVisualSpec(CategoryIconKey.INVESTMENT.key, Color(0xFF14B8A6))
        "charity" in lower || "donat" in lower || "dāna" in lower || "dana" in lower ->
            CategoryVisualSpec(CategoryIconKey.CHARITY.key, Color(0xFFF59E0B))
        "debt" in lower || "emi" in lower || "loan" in lower ->
            CategoryVisualSpec(CategoryIconKey.DEBT.key, Color(0xFFEF4444))
        else -> CategoryVisualSpec(null, paletteFallback)
    }
}

private fun categoryIconForKey(key: String): ImageVector? = when (key) {
    CategoryIconKey.FOOD.key -> Icons.Filled.Restaurant
    CategoryIconKey.GROCERIES.key -> Icons.Filled.ShoppingCart
    CategoryIconKey.TRANSPORT.key -> Icons.Filled.DirectionsCar
    CategoryIconKey.HOUSING.key -> Icons.Filled.Home
    CategoryIconKey.BILLS.key -> Icons.AutoMirrored.Filled.ReceiptLong
    CategoryIconKey.SHOPPING.key -> Icons.Filled.ShoppingBag
    CategoryIconKey.HEALTH.key -> Icons.Filled.MedicalServices
    CategoryIconKey.ENTERTAINMENT.key -> Icons.Filled.Movie
    CategoryIconKey.EDUCATION.key -> Icons.Filled.School
    CategoryIconKey.TRAVEL.key -> Icons.Filled.Flight
    CategoryIconKey.SALARY.key -> Icons.Filled.Payments
    CategoryIconKey.INVESTMENT.key -> Icons.AutoMirrored.Filled.TrendingUp
    CategoryIconKey.CHARITY.key -> Icons.Filled.VolunteerActivism
    CategoryIconKey.GIFT.key -> Icons.Filled.CardGiftcard
    CategoryIconKey.DEBT.key -> Icons.Filled.CreditCard
    CategoryIconKey.SUBSCRIPTION.key -> Icons.Filled.Subscriptions
    else -> null
}

/**
 * Base avatar shell with a gradient background for a premium visual feel.
 * Von Restorff Effect — color-coded avatars make each transaction type immediately distinct.
 */
@Composable
private fun GradientAvatarShell(
    gradientStart: Color,
    gradientEnd: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(gradientStart, gradientEnd)),
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun TransactionTypeAvatar(type: String, modifier: Modifier = Modifier) {
    val (start, end, icon) = when (type) {
        "income" -> Triple(IncomeGreen.copy(alpha = 0.7f), IncomeGreen, Icons.Filled.ArrowDownward)
        "expense" -> Triple(ExpenseRed.copy(alpha = 0.7f), ExpenseRed, Icons.Filled.ArrowUpward)
        Transaction.TYPE_CARD_PAYMENT -> Triple(TransferBlue.copy(alpha = 0.7f), TransferBlue, Icons.Filled.CreditCard)
        else -> Triple(TransferBlue.copy(alpha = 0.7f), TransferBlue, Icons.Filled.SwapHoriz)
    }
    GradientAvatarShell(start, end, modifier) {
        Icon(icon, contentDescription = localizedTransactionType(type), tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

private fun accountTypeIcon(type: String): ImageVector = when (type) {
    "bank" -> Icons.Filled.AccountBalance
    "card" -> Icons.Filled.CreditCard
    "wallet" -> Icons.Filled.AccountBalanceWallet
    "cash" -> Icons.Filled.Payments
    else -> Icons.Filled.Savings
}

private fun accountTypeGradient(type: String): Pair<Color, Color> = when (type) {
    "bank" -> AccountBankStart to AccountBankEnd
    "cash" -> AccountCashStart to AccountCashEnd
    "wallet" -> AccountWalletStart to AccountWalletEnd
    "card" -> AccountCreditStart to AccountCreditEnd
    else -> AccountBankStart to AccountBankEnd
}

@Composable
fun AccountTypeAvatar(type: String, modifier: Modifier = Modifier) {
    val (start, end) = accountTypeGradient(type)
    GradientAvatarShell(start, end, modifier) {
        Icon(accountTypeIcon(type), contentDescription = localizedAccountType(type), tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun CategoryAvatar(
    id: Long,
    name: String,
    modifier: Modifier = Modifier,
    canonicalName: String = name,
    size: Dp = 44.dp,
) {
    val spec = resolveCategoryVisualSpec(canonicalName.ifBlank { name }, id)
    val icon = spec.iconKey?.let { categoryIconForKey(it) }
    val color = spec.accentColor
    val initial = firstGrapheme(name)
    GradientAvatarShell(
        gradientStart = color.copy(alpha = 0.72f),
        gradientEnd = color,
        modifier = modifier,
        size = size,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((size * 0.48f).coerceAtLeast(16.dp)),
            )
        } else {
            Text(
                initial,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

private fun firstGrapheme(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return "?"
    val iterator = BreakIterator.getCharacterInstance(LocaleHelper.currentLocale())
    iterator.setText(trimmed)
    val end = iterator.next()
    val cluster = if (end != BreakIterator.DONE && end > 0) trimmed.substring(0, end) else trimmed.take(1)
    return cluster.uppercase(LocaleHelper.currentLocale())
}
