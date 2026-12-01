package com.moneymanagement.app.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.CreditLimitCheckStatus
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.AppDatePickerField
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.rememberHapticClick
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import java.time.LocalDate

// Transfer has been removed – expense and income only
private val TXN_TYPES = listOf("expense", "income")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionDialog(
    accounts: List<Account>,
    categories: List<Category>,
    creditCards: List<CreditCard> = emptyList(),
    initial: TransactionRow?,
    onDismiss: () -> Unit,
    onSave: (
        accountId: Long?,
        type: String,
        amount: Double,
        txnDate: String,
        categoryId: Long?,
        toAccountId: Long?,
        creditCardId: Long?,
        note: String,
    ) -> Unit,
    initialType: String = "expense",
    frameworkSnapshot: FrameworkMonthlySnapshot? = null,
) {
    var type by remember { mutableStateOf(initial?.txn?.type?.let { if (it == "transfer") "expense" else it } ?: initialType) }
    var amountText by remember { mutableStateOf(initial?.txn?.amount?.toString() ?: "") }
    var note by remember { mutableStateOf(initial?.txn?.note ?: "") }
    var txnDate by remember {
        mutableStateOf(initial?.txn?.txnDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now())
    }
    var accountId by remember { mutableStateOf(initial?.txn?.accountId ?: preferredDefaultAccount(accounts)?.id) }
    var categoryId by remember {
        mutableStateOf(initial?.txn?.categoryId ?: categories.firstOrNull { it.type == type }?.id)
    }

    // Payment source: "account" (Cash/Bank) or "card" (Credit Card)
    val initialCCId = initial?.txn?.creditCardId
    var paySource by remember { mutableStateOf(if (initialCCId != null) "card" else "account") }
    var creditCardId by remember { mutableStateOf(initialCCId ?: creditCards.firstOrNull()?.id) }

    var errorText by remember { mutableStateOf<String?>(null) }
    var showOverLimitConfirmDialog by remember { mutableStateOf(false) }

    val amountFocusRequester = remember { FocusRequester() }
    LaunchedEffect(initial == null) {
        if (initial == null) {
            runCatching { amountFocusRequester.requestFocus() }
        }
    }

    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val categoryOptions = remember(categories, type) { categories.filter { it.type == type } }
    val bucketByCategoryId = remember(frameworkSnapshot) {
        buildMap {
            frameworkSnapshot?.bucketStatuses?.forEach { bs ->
                bs.mappedCategories.forEach { cat -> put(cat.id, bs) }
            }
        }
    }
    val selectedCard = creditCards.find { it.id == creditCardId }
    val enteredAmount = amountText.toDoubleOrNull() ?: 0.0
    val cardCheck = if (type == "expense" && paySource == "card" && selectedCard != null && enteredAmount > 0.0) {
        Calculations.checkDebitVersusCardLimit(selectedCard, enteredAmount)
    } else null

    EditSheet(onDismiss = onDismiss) { dismiss ->
        Text(
            if (initial != null) "Edit Transaction" else "Add Transaction",
            style = MaterialTheme.typography.titleLarge,
        )

        TypeSegmentedControl(
            options = TXN_TYPES,
            selected = type,
            onSelect = { newType ->
                type = newType
                if (categoryOptionFor(categories, newType, categoryId) == null) {
                    categoryId = categories.firstOrNull { it.type == newType }?.id
                }
                // Credit card payment only makes sense for expenses
                if (newType != "expense") paySource = "account"
            },
        )

        AmountField(
            label = "Amount",
            value = amountText,
            onValueChange = { amountText = it; errorText = null },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(amountFocusRequester),
            isError = errorText != null,
        )

        if (initial == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(100, 500, 1000).forEach { quickAmt ->
                    SuggestionChip(
                        onClick = soundClick {
                            val current = amountText.toDoubleOrNull() ?: 0.0
                            val next = current + quickAmt
                            amountText = if (next % 1.0 == 0.0) next.toLong().toString() else next.toString()
                            errorText = null
                        },
                        label = { Text("+$currencySymbol$quickAmt") },
                    )
                }
            }
        }

        // Payment source toggle (only for expenses and when credit cards exist)
        if (type == "expense" && creditCards.isNotEmpty()) {
            Text(
                "Pay with",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TypeSegmentedControl(
                options = listOf("account", "card"),
                selected = paySource,
                onSelect = { paySource = it },
                labels = mapOf("account" to "Bank / Cash", "card" to "Credit Card"),
            )
        }

        // 1-tap chips for up to 4 accounts / 3 cards; Dropdown fallback for larger lists
        if (type != "expense" || paySource == "account") {
            if (accounts.size in 1..4) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Account",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        accounts.forEach { acc ->
                            FilterChip(
                                selected = accountId == acc.id,
                                onClick = soundClick { accountId = acc.id },
                                label = { Text(acc.name) },
                            )
                        }
                    }
                }
            } else {
                DropdownField(
                    label = "Account",
                    options = accounts.map { it.name },
                    selected = accounts.find { it.id == accountId }?.name ?: "",
                    onSelect = { name -> accountId = accounts.find { it.name == name }?.id },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            if (creditCards.size in 1..3) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Credit Card",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        creditCards.forEach { card ->
                            FilterChip(
                                selected = creditCardId == card.id,
                                onClick = soundClick { creditCardId = card.id },
                                label = { Text(card.cardName) },
                            )
                        }
                    }
                }
            } else {
                DropdownField(
                    label = "Credit Card",
                    options = creditCards.map { "${it.cardName} (${it.bankName})" },
                    selected = creditCards.find { it.id == creditCardId }?.let { "${it.cardName} (${it.bankName})" } ?: "",
                    onSelect = { label ->
                        creditCardId = creditCards.find { "${it.cardName} (${it.bankName})" == label }?.id
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Real-time credit card debit vs balance/limit warning banner
        if (type == "expense" && paySource == "card" && cardCheck != null) {
            if (cardCheck.status == CreditLimitCheckStatus.EXCEEDS_AVAILABLE_LIMIT) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Over-Limit Warning: Debit of $currencySymbol ${formatMoney(enteredAmount, 2)} exceeds available limit ($currencySymbol ${formatMoney(cardCheck.availableLimit, 2)}) by $currencySymbol ${formatMoney(cardCheck.excessAmount, 2)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            } else if (cardCheck.status == CreditLimitCheckStatus.HIGH_UTILIZATION) {
                Surface(
                    color = AmberWarning.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = AmberWarning,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "High Utilization Alert: Pushes card usage to ${(cardCheck.resultingUtilization * 100).toInt()}% (recommended to stay under 30%).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // 1-tap category chips with pillar color dot (falls back to Dropdown when > 12 categories)
        if (categoryOptions.size <= 12) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categoryOptions.forEach { cat ->
                        val bucketStatus = if (type == "expense") bucketByCategoryId[cat.id] else null
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = soundClick { categoryId = cat.id },
                            leadingIcon = if (bucketStatus != null) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(bucketStatus.bucket.colorHex, MaterialTheme.colorScheme.primary)),
                                    )
                                }
                            } else null,
                            label = { Text(cat.name) },
                        )
                    }
                }
            }
        } else {
            DropdownField(
                label = "Category",
                options = categoryOptions.map { it.name },
                selected = categoryOptions.find { it.id == categoryId }?.name ?: "",
                onSelect = { name -> categoryId = categoryOptions.find { it.name == name }?.id },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (type == "expense" && frameworkSnapshot != null) {
            val matchedBucket = categoryId?.let { bucketByCategoryId[it] }
            if (matchedBucket != null) {
                val sts = frameworkSnapshot.safeToSpend
                val dotColor = parseHexColor(matchedBucket.bucket.colorHex, MaterialTheme.colorScheme.primary)
                val projectedAfter = sts.effectiveMonthlySafeToSpend - enteredAmount
                val showSafeHeadsUp = initial == null &&
                    enteredAmount > 0.0 &&
                    sts.effectiveMonthlyIncome > 0.0 &&
                    !matchedBucket.role.isProtected &&
                    projectedAfter < 0.0

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (showSafeHeadsUp) {
                        AmberWarning.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pillar: ${matchedBucket.bucket.name} (${formatMoney(matchedBucket.bucket.targetPercent, 0)}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val helperLine = when {
                                showSafeHeadsUp ->
                                    "Heads up: Exceeds monthly Safe-to-Spend by $currencySymbol ${formatMoney(kotlin.math.abs(projectedAfter), 0)}"
                                initial == null && enteredAmount > 0.0 && sts.effectiveMonthlyIncome > 0.0 && matchedBucket.role.isProtected ->
                                    "Counts toward your ${matchedBucket.bucket.name} goal"
                                initial == null && enteredAmount > 0.0 && sts.effectiveMonthlyIncome > 0.0 -> {
                                    val newDaily = projectedAfter.coerceAtLeast(0.0) / sts.daysRemainingInMonth
                                    "Leaves $currencySymbol ${formatMoney(newDaily, 0)}/day Safe-to-Spend"
                                }
                                matchedBucket.targetAmount > 0.0 && !matchedBucket.role.isProtected ->
                                    "$currencySymbol ${formatMoney(kotlin.math.abs(matchedBucket.remainingAmount), 0)} ${if (matchedBucket.remainingAmount >= 0.0) "left in ${matchedBucket.bucket.name}" else "over ${matchedBucket.bucket.name}"}"
                                else -> matchedBucket.bucket.subtitle
                            }
                            if (helperLine.isNotBlank()) {
                                Text(
                                    text = helperLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        AppDatePickerField(
            label = "Date",
            value = txnDate,
            onChange = { txnDate = it },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            modifier = Modifier.fillMaxWidth(),
        )

        if (errorText != null) {
            Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        val saveTransaction = rememberHapticClick {
            val amount = amountText.toDoubleOrNull()
            val usingCard = type == "expense" && paySource == "card" && creditCards.isNotEmpty()
            val accId = if (usingCard) null else accountId
            val ccId = if (usingCard) creditCardId else null

            errorText = when {
                amount == null || amount <= 0 -> "Enter an amount greater than 0"
                !usingCard && accId == null -> "Create or select an account first"
                usingCard && ccId == null -> "Select a credit card"
                else -> null
            }
            if (errorText == null && amount != null) {
                if (usingCard && cardCheck?.status == CreditLimitCheckStatus.EXCEEDS_AVAILABLE_LIMIT) {
                    showOverLimitConfirmDialog = true
                } else {
                    onSave(
                        accId,
                        type,
                        amount,
                        txnDate.toString(),
                        categoryId,
                        null,       // toAccountId always null (transfer removed)
                        ccId,
                        note.trim(),
                    )
                    dismiss()
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = soundClick(dismiss)) { Text("Cancel") }
            Button(
                onClick = saveTransaction,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    when {
                        initial != null -> "Save Changes"
                        type == "income" -> "Add Income"
                        else -> "Add Expense"
                    }
                )
            }
        }

        if (showOverLimitConfirmDialog) {
            val excess = cardCheck?.excessAmount ?: 0.0
            val cardTitle = selectedCard?.cardName ?: "Credit Card"
            AlertDialog(
                onDismissRequest = { showOverLimitConfirmDialog = false },
                icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                title = { Text("Over-Limit Warning") },
                text = {
                    Text(
                        "This expense of $currencySymbol ${formatMoney(enteredAmount, 2)} will exceed the credit limit on $cardTitle by $currencySymbol ${formatMoney(excess, 2)}.\n\nDo you want to proceed anyway?",
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            showOverLimitConfirmDialog = false
                            val amount = amountText.toDoubleOrNull() ?: return@Button
                            val usingCard = type == "expense" && paySource == "card" && creditCards.isNotEmpty()
                            val accId = if (usingCard) null else accountId
                            val ccId = if (usingCard) creditCardId else null
                            onSave(
                                accId,
                                type,
                                amount,
                                txnDate.toString(),
                                categoryId,
                                null,
                                ccId,
                                note.trim(),
                            )
                            dismiss()
                        },
                    ) {
                        Text("Proceed Anyway")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showOverLimitConfirmDialog = false }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

private fun categoryOptionFor(categories: List<Category>, type: String, categoryId: Long?): Category? =
    categories.firstOrNull { it.type == type && it.id == categoryId }
