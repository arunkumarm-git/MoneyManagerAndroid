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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.CreditLimitCheckStatus
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.FormDraftStore
import com.moneymanagement.app.settings.TransactionFormDraft
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.AppDatePickerField
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.FormDiscardDraftDialog
import com.moneymanagement.app.ui.common.FormDraftRestoredBanner
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedBucketName
import com.moneymanagement.app.ui.common.localizedBucketSubtitle
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.rememberHapticClick
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import java.time.LocalDate
import kotlin.math.abs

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
        tags: String,
    ) -> Unit,
    initialType: String = "expense",
    frameworkSnapshot: FrameworkMonthlySnapshot? = null,
    @Suppress("UNUSED_PARAMETER") availableTags: List<String> = emptyList(),
    initialPaySource: String? = null,
    initialCreditCardId: Long? = null,
) {
    // SmsInbox passes temporary rows with id == 0L; skip draft store for those one-off SMS approvals
    val draftKey = remember(initial?.txn?.id, initialType, initialCreditCardId) {
        when {
            initial != null && initial.txn.id > 0L -> "edit_${initial.txn.id}"
            initial != null -> null
            initialCreditCardId != null -> "add_card_$initialCreditCardId"
            else -> "add_$initialType"
        }
    }
    val restoredDraft = remember(draftKey) {
        draftKey?.let { FormDraftStore.getTransactionDraft(it) }
    }
    var draftRestored by remember(draftKey) { mutableStateOf(restoredDraft != null) }
    var draftClearedOrSaved by remember(draftKey) { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val baseType = initial?.txn?.type?.let { if (it == "transfer") "expense" else it } ?: initialType
    val baseAmountText = initial?.txn?.amount?.let { amt ->
        if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
    } ?: ""
    val baseNote = initial?.txn?.note ?: ""
    val preservedTags = initial?.txn?.tags ?: ""
    val baseTxnDate = initial?.txn?.txnDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
    val baseAccountId = initial?.txn?.accountId ?: preferredDefaultAccount(accounts)?.id
    val baseCategoryId = initial?.txn?.categoryId ?: categories.firstOrNull { it.type == baseType }?.id
    val initialCCId = initial?.txn?.creditCardId
    val basePaySource = remember(initial, initialPaySource, initialCreditCardId, creditCards, baseType) {
        when {
            initial != null -> if (initialCCId != null && baseType == "expense") "card" else "account"
            initialPaySource == "card" && creditCards.isNotEmpty() -> "card"
            initialCreditCardId != null && creditCards.any { it.id == initialCreditCardId } -> "card"
            baseType == "expense" && AppSettings.lastTransactionPaySource.value == "card" && creditCards.isNotEmpty() -> "card"
            else -> "account"
        }
    }
    val baseCardId = initialCCId
        ?: initialCreditCardId?.takeIf { id -> creditCards.any { it.id == id } }
        ?: AppSettings.lastUsedCreditCardId.value?.takeIf { id -> creditCards.any { it.id == id } }
        ?: creditCards.firstOrNull()?.id

    var type by remember(draftKey) { mutableStateOf(restoredDraft?.type ?: baseType) }
    var amountText by remember(draftKey) { mutableStateOf(restoredDraft?.amountText ?: baseAmountText) }
    var note by remember(draftKey) { mutableStateOf(restoredDraft?.note ?: baseNote) }
    var txnDate by remember(draftKey) {
        mutableStateOf(
            restoredDraft?.txnDate?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: baseTxnDate
        )
    }
    var accountId by remember(draftKey) {
        mutableStateOf(
            restoredDraft?.accountId?.takeIf { id -> accounts.any { it.id == id } } ?: baseAccountId
        )
    }
    var categoryId by remember(draftKey) {
        mutableStateOf(
            restoredDraft?.categoryId?.takeIf { id -> categories.any { it.id == id } } ?: baseCategoryId
        )
    }
    var paySource by remember(draftKey) {
        mutableStateOf(
            restoredDraft?.paySource?.takeIf { it == "account" || (it == "card" && creditCards.isNotEmpty()) }
                ?: basePaySource
        )
    }
    var creditCardId by remember(draftKey) {
        mutableStateOf(
            restoredDraft?.creditCardId?.takeIf { id -> creditCards.any { it.id == id } } ?: baseCardId
        )
    }

    val hasDirtyChanges = if (initial != null && initial.txn.id > 0L) {
        type != baseType ||
            amountText != baseAmountText ||
            note != baseNote ||
            txnDate != baseTxnDate ||
            accountId != baseAccountId ||
            categoryId != baseCategoryId ||
            paySource != basePaySource ||
            creditCardId != baseCardId
    } else {
        amountText.isNotBlank() || note.isNotBlank()
    }

    LaunchedEffect(
        draftKey,
        draftClearedOrSaved,
        type,
        amountText,
        note,
        txnDate,
        accountId,
        categoryId,
        paySource,
        creditCardId,
    ) {
        if (draftKey != null && !draftClearedOrSaved) {
            if (hasDirtyChanges) {
                FormDraftStore.saveTransactionDraft(
                    draftKey,
                    TransactionFormDraft(
                        type = type,
                        amountText = amountText,
                        note = note,
                        txnDate = txnDate.toString(),
                        accountId = accountId,
                        categoryId = categoryId,
                        paySource = paySource,
                        creditCardId = creditCardId,
                        tags = preservedTags,
                    ),
                )
            } else {
                FormDraftStore.clearTransactionDraft(draftKey)
            }
        }
    }

    var errorText by remember { mutableStateOf<String?>(null) }
    var showOverLimitConfirmDialog by remember { mutableStateOf(false) }

    val amountFocusRequester = remember { FocusRequester() }
    LaunchedEffect(initial == null) {
        if (initial == null) {
            runCatching { amountFocusRequester.requestFocus() }
        }
    }

    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val ccUtilThreshold by AppSettings.ccUtilizationThreshold.collectAsStateWithLifecycle()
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
        Calculations.checkDebitVersusCardLimit(selectedCard, enteredAmount, ccUtilThreshold)
    } else null

    val errAmount = stringResource(R.string.txn_error_amount)
    val errAccount = stringResource(R.string.txn_error_account)
    val errCard = stringResource(R.string.txn_error_card)

    EditSheet(
        onDismiss = onDismiss,
        title = stringResource(if (initial != null) R.string.txns_edit_title else R.string.txns_add_cta),
    ) { dismiss ->
        if (draftRestored) {
            FormDraftRestoredBanner(
                onClear = {
                    draftKey?.let { FormDraftStore.clearTransactionDraft(it) }
                    draftRestored = false
                    type = baseType
                    amountText = baseAmountText
                    note = baseNote
                    txnDate = baseTxnDate
                    accountId = baseAccountId
                    categoryId = baseCategoryId
                    paySource = basePaySource
                    creditCardId = baseCardId
                },
            )
        }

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
            labels = mapOf(
                "expense" to stringResource(R.string.type_expense),
                "income" to stringResource(R.string.type_income),
            ),
        )

        AmountField(
            label = stringResource(R.string.txn_field_amount),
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
                stringResource(R.string.txn_field_pay_with),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TypeSegmentedControl(
                options = listOf("account", "card"),
                selected = paySource,
                onSelect = { paySource = it },
                labels = mapOf(
                    "account" to stringResource(R.string.txn_pay_source_account),
                    "card" to stringResource(R.string.common_credit_card),
                ),
            )
        }

        // 1-tap chips for up to 4 accounts / 3 cards; Dropdown fallback for larger lists
        if (type != "expense" || paySource == "account") {
            if (accounts.size in 1..4) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.txn_field_account),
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
                                label = { Text(localizedAccountName(acc.name)) },
                            )
                        }
                    }
                }
            } else {
                val accountLabels = accounts.associate { it.id to localizedAccountName(it.name) }
                DropdownField(
                    label = stringResource(R.string.txn_field_account),
                    options = accounts,
                    selected = accounts.find { it.id == accountId },
                    labelOf = { accountLabels[it.id] ?: it.name },
                    onSelect = { accountId = it.id },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            if (creditCards.size in 1..3) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.common_credit_card),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        creditCards.forEach { card ->
                            val chipLabel = if (!card.lastFourDigits.isNullOrBlank()) {
                                "${card.cardName} ••${card.lastFourDigits}"
                            } else {
                                card.cardName
                            }
                            FilterChip(
                                selected = creditCardId == card.id,
                                onClick = soundClick { creditCardId = card.id },
                                label = { Text(chipLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            } else {
                DropdownField(
                    label = stringResource(R.string.common_credit_card),
                    options = creditCards,
                    selected = creditCards.find { it.id == creditCardId },
                    labelOf = {
                        if (!it.lastFourDigits.isNullOrBlank()) {
                            "${it.cardName} ••${it.lastFourDigits} (${it.bankName})"
                        } else {
                            "${it.cardName} (${it.bankName})"
                        }
                    },
                    onSelect = { creditCardId = it.id },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Live credit card balance impact preview for 1st & consecutive purchases
            if (selectedCard != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val baselineUsed = if (initial?.txn?.creditCardId == selectedCard.id && initial.txn.type == "expense") {
                            (selectedCard.currentBalance - abs(initial.txn.amount)).coerceAtLeast(0.0)
                        } else {
                            selectedCard.currentBalance
                        }
                        if (enteredAmount > 0.0 && selectedCard.creditLimit > 0.0) {
                            val projectedUsed = baselineUsed + enteredAmount
                            val projectedAvail = (selectedCard.creditLimit - projectedUsed).coerceAtLeast(0.0)
                            Text(
                                text = stringResource(
                                    R.string.txn_card_projection,
                                    currencySymbol,
                                    formatMoney(projectedUsed, 0),
                                    formatMoney(projectedAvail, 0),
                                    formatMoney(selectedCard.creditLimit, 0),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        } else {
                            val availNow = Calculations.getCreditCardAvailableLimit(selectedCard)
                            Text(
                                text = stringResource(
                                    R.string.txn_card_current_used,
                                    currencySymbol,
                                    formatMoney(selectedCard.currentBalance, 0),
                                    formatMoney(availNow, 0),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.txn_card_bank_intact_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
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
                            text = stringResource(
                                R.string.txn_over_limit_inline,
                                currencySymbol,
                                formatMoney(enteredAmount, 2),
                                formatMoney(cardCheck.availableLimit, 2),
                                formatMoney(cardCheck.excessAmount, 2),
                            ),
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
                            text = stringResource(R.string.txn_high_util_inline, (cardCheck.resultingUtilization * 100).toInt()),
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
                    stringResource(R.string.txns_filter_category),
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
                            label = { Text(localizedCategoryName(cat.name)) },
                        )
                    }
                }
            }
        } else {
            val categoryLabels = categoryOptions.associate { it.id to localizedCategoryName(it.name) }
            DropdownField(
                label = stringResource(R.string.txns_filter_category),
                options = categoryOptions,
                selected = categoryOptions.find { it.id == categoryId },
                labelOf = { categoryLabels[it.id] ?: it.name },
                onSelect = { categoryId = it.id },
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
                        val bucketName = localizedBucketName(matchedBucket.bucket)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.txn_pillar_title, bucketName, formatMoney(matchedBucket.bucket.targetPercent, 0)),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val helperLine = when {
                                showSafeHeadsUp ->
                                    stringResource(R.string.txn_pillar_heads_up, currencySymbol, formatMoney(kotlin.math.abs(projectedAfter), 0))
                                initial == null && enteredAmount > 0.0 && sts.effectiveMonthlyIncome > 0.0 && matchedBucket.role.isProtected ->
                                    stringResource(R.string.txn_pillar_counts_toward, bucketName)
                                initial == null && enteredAmount > 0.0 && sts.effectiveMonthlyIncome > 0.0 -> {
                                    val newDaily = projectedAfter.coerceAtLeast(0.0) / sts.daysRemainingInMonth
                                    stringResource(R.string.txn_pillar_leaves_daily, currencySymbol, formatMoney(newDaily, 0))
                                }
                                matchedBucket.targetAmount > 0.0 && !matchedBucket.role.isProtected ->
                                    if (matchedBucket.remainingAmount >= 0.0) {
                                        stringResource(R.string.txn_pillar_left_in, currencySymbol, formatMoney(kotlin.math.abs(matchedBucket.remainingAmount), 0), bucketName)
                                    } else {
                                        stringResource(R.string.txn_pillar_over_in, currencySymbol, formatMoney(kotlin.math.abs(matchedBucket.remainingAmount), 0), bucketName)
                                    }
                                else -> localizedBucketSubtitle(matchedBucket.bucket)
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
            label = stringResource(R.string.txn_field_date),
            value = txnDate,
            onChange = { txnDate = it },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.txn_field_note)) },
            modifier = Modifier.fillMaxWidth(),
        )

        if (errorText != null) {
            Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        val commitSave: (Double) -> Unit = { amount ->
            val usingCard = type == "expense" && paySource == "card" && creditCards.isNotEmpty()
            val accId = if (usingCard) null else accountId
            val ccId = if (usingCard) creditCardId else null
            if (type == "expense") {
                AppSettings.recordLastTransactionPaymentMethod(if (usingCard) "card" else "account", ccId)
            }
            draftClearedOrSaved = true
            draftKey?.let { FormDraftStore.clearTransactionDraft(it) }
            onSave(
                accId,
                type,
                amount,
                txnDate.toString(),
                categoryId,
                null,       // toAccountId always null (transfer removed)
                ccId,
                note.trim(),
                preservedTags,
            )
            dismiss()
        }

        val saveTransaction = rememberHapticClick {
            val amount = amountText.toDoubleOrNull()
            val usingCard = type == "expense" && paySource == "card" && creditCards.isNotEmpty()
            val accId = if (usingCard) null else accountId
            val ccId = if (usingCard) creditCardId else null

            errorText = when {
                amount == null || amount <= 0 -> errAmount
                !usingCard && accId == null -> errAccount
                usingCard && ccId == null -> errCard
                else -> null
            }
            if (errorText == null && amount != null) {
                if (usingCard && cardCheck?.status == CreditLimitCheckStatus.EXCEEDS_AVAILABLE_LIMIT) {
                    showOverLimitConfirmDialog = true
                } else {
                    commitSave(amount)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                onClick = soundClick {
                    if (draftKey != null && hasDirtyChanges) {
                        showDiscardDialog = true
                    } else {
                        dismiss()
                    }
                },
            ) { Text(stringResource(R.string.action_cancel)) }
            Button(
                onClick = saveTransaction,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    stringResource(
                        when {
                            initial != null -> R.string.action_save_changes
                            type == "income" -> R.string.txn_add_income_cta
                            else -> R.string.txn_add_expense_cta
                        }
                    )
                )
            }
        }

        if (showDiscardDialog) {
            FormDiscardDraftDialog(
                onKeepDraft = {
                    showDiscardDialog = false
                    dismiss()
                },
                onDiscard = {
                    showDiscardDialog = false
                    draftClearedOrSaved = true
                    draftKey?.let { FormDraftStore.clearTransactionDraft(it) }
                    dismiss()
                },
                onDismissRequest = { showDiscardDialog = false },
            )
        }

        if (showOverLimitConfirmDialog) {
            val excess = cardCheck?.excessAmount ?: 0.0
            val cardTitle = selectedCard?.cardName ?: stringResource(R.string.common_credit_card)
            AlertDialog(
                onDismissRequest = { showOverLimitConfirmDialog = false },
                icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                title = { Text(stringResource(R.string.txn_over_limit_title)) },
                text = {
                    Text(
                        stringResource(
                            R.string.txn_over_limit_body,
                            currencySymbol,
                            formatMoney(enteredAmount, 2),
                            cardTitle,
                            formatMoney(excess, 2),
                        ),
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            showOverLimitConfirmDialog = false
                            val amount = amountText.toDoubleOrNull() ?: return@Button
                            commitSave(amount)
                        },
                    ) {
                        Text(stringResource(R.string.txn_proceed_anyway))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showOverLimitConfirmDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
    }
}

private fun categoryOptionFor(categories: List<Category>, type: String, categoryId: Long?): Category? =
    categories.firstOrNull { it.type == type && it.id == categoryId }
