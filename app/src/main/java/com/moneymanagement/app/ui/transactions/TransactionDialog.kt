package com.moneymanagement.app.ui.transactions

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.CreditLimitCheckStatus
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.calculateMonthlyEmiAmount
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.FormDraftStore
import com.moneymanagement.app.settings.TransactionFormDraft
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.cards.CardEmiPlanSection
import com.moneymanagement.app.ui.cards.CardPaymentMode
import com.moneymanagement.app.ui.cards.CardRecurringMonthlySection
import com.moneymanagement.app.ui.cards.CardSuggestionPicker
import com.moneymanagement.app.ui.cards.EmiInputMode
import com.moneymanagement.app.ui.cards.resolveEffectiveMonthlyEmi
import com.moneymanagement.app.ui.cards.validateEmiFields
import com.moneymanagement.app.ui.recurring.RecurringScheduleDraft
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.AppDatePickerField
import com.moneymanagement.app.ui.common.CategoryAvatar
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.FormDiscardDraftDialog
import com.moneymanagement.app.ui.common.FormDraftRestoredBanner
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.InlineHelpNote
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
    recurringTransactions: List<RecurringTransaction> = emptyList(),
    initialCardPaymentMode: CardPaymentMode = CardPaymentMode.SINGLE,
    onSaveRecurring: ((RecurringScheduleDraft) -> Unit)? = null,
    recentCategoryIds: List<Long> = emptyList(),
) {
    val context = LocalContext.current
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current
    val canUseProCards = entitlement.hasProAccess || initial != null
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
    // Never default a general "+ Add" entry to credit card silently; only enter card mode when explicitly requested or editing.
    val basePaySource = remember(initial, initialPaySource, initialCreditCardId, creditCards, baseType) {
        when {
            initial != null -> if (initialCCId != null && baseType == "expense") "card" else "account"
            initialPaySource == "card" && creditCards.isNotEmpty() -> "card"
            initialCreditCardId != null && creditCards.any { it.id == initialCreditCardId } -> "card"
            else -> "account"
        }
    }
    val lastUsedCardId = AppSettings.lastUsedCreditCardId.value?.takeIf { id -> creditCards.any { it.id == id } }
    val topSuggestedCardId = remember(creditCards, recurringTransactions) {
        Calculations.rankCreditCardsForSpend(
            cards = creditCards,
            recurringTransactions = recurringTransactions,
        ).firstOrNull()?.card?.id
    }
    val baseCardId = initialCCId
        ?: initialCreditCardId?.takeIf { id -> creditCards.any { it.id == id } }
        ?: topSuggestedCardId
        ?: lastUsedCardId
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
    var paySource by remember(draftKey, canUseProCards) {
        val candidate = restoredDraft?.paySource?.takeIf { it == "account" || (it == "card" && creditCards.isNotEmpty()) }
            ?: basePaySource
        mutableStateOf(if (canUseProCards) candidate else "account")
    }
    var creditCardId by remember(draftKey) {
        mutableStateOf(
            restoredDraft?.creditCardId?.takeIf { id -> creditCards.any { it.id == id } } ?: baseCardId
        )
    }

    var cardPaymentMode by remember(draftKey, initial?.txn?.id, initialCardPaymentMode, entitlement.hasProAccess) {
        mutableStateOf(
            if (initial == null && onSaveRecurring != null && entitlement.hasProAccess) initialCardPaymentMode else CardPaymentMode.SINGLE
        )
    }
    var emiTitle by remember(draftKey) { mutableStateOf("") }
    var emiInputMode by remember(draftKey) { mutableStateOf(EmiInputMode.KNOW_MONTHLY_EMI) }
    var emiPrincipalText by remember(draftKey) { mutableStateOf("") }
    var emiAprText by remember(draftKey) { mutableStateOf("") }
    var emiTenureText by remember(draftKey) { mutableStateOf("6") }
    var emiCompletedInstallments by remember(draftKey) { mutableIntStateOf(0) }
    var emiMonthlyText by remember(draftKey) { mutableStateOf("") }
    var emiNextDueDate by remember(draftKey) { mutableStateOf(LocalDate.now().plusMonths(1)) }
    var emiBlocksCardLimit by remember(draftKey) { mutableStateOf(true) }
    var emiAutoApply by remember(draftKey) { mutableStateOf(true) }
    var showEmiErrors by remember(draftKey) { mutableStateOf(false) }

    var recurringFrequency by remember(draftKey) { mutableStateOf("monthly") }
    var recurringNextDueDate by remember(draftKey) { mutableStateOf(LocalDate.now().plusMonths(1)) }
    var recurringAutoApply by remember(draftKey) { mutableStateOf(true) }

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
    var showCategoryPickerDialog by remember { mutableStateOf(false) }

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
    val isCardExpenseFlow = type == "expense" && paySource == "card" && creditCards.isNotEmpty() && canUseProCards
    val effectiveCardMode = if (initial == null && isCardExpenseFlow && onSaveRecurring != null && entitlement.hasProAccess) {
        cardPaymentMode
    } else {
        CardPaymentMode.SINGLE
    }
    val selectedCard = creditCards.find { it.id == creditCardId }
    val effectiveEmiMonthly = resolveEffectiveMonthlyEmi(
        inputMode = emiInputMode,
        principalText = emiPrincipalText,
        aprText = emiAprText,
        tenureText = emiTenureText,
        manualMonthlyText = emiMonthlyText,
    )
    val enteredAmount = when (effectiveCardMode) {
        CardPaymentMode.SINGLE, CardPaymentMode.MONTHLY -> amountText.toDoubleOrNull() ?: 0.0
        CardPaymentMode.EMI -> if (emiBlocksCardLimit) {
            emiPrincipalText.toDoubleOrNull() ?: (effectiveEmiMonthly ?: 0.0)
        } else {
            effectiveEmiMonthly ?: 0.0
        }
    }
    val cardCheck = if (isCardExpenseFlow && effectiveCardMode == CardPaymentMode.SINGLE && selectedCard != null && enteredAmount > 0.0) {
        Calculations.checkDebitVersusCardLimit(selectedCard, enteredAmount, ccUtilThreshold, recurringTransactions)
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

        if (effectiveCardMode != CardPaymentMode.EMI) {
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
        }

        // Payment source toggle (only for expenses and when credit cards exist)
        if (type == "expense" && creditCards.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.txn_field_pay_with),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val lastCard = lastUsedCardId?.let { id -> creditCards.find { it.id == id } }
                if (initial == null && paySource == "account" && AppSettings.lastTransactionPaySource.value == "card" && lastCard != null) {
                    SuggestionChip(
                        onClick = soundClick {
                            if (canUseProCards) {
                                paySource = "card"
                                creditCardId = lastCard.id
                            } else {
                                launchPaywall(ProFeatureHighlight.CREDIT_CARDS)
                            }
                        },
                        label = { Text(stringResource(R.string.txn_cc_use_last_chip, lastCard.cardName)) },
                    )
                }
            }
            TypeSegmentedControl(
                options = listOf("account", "card"),
                selected = paySource,
                onSelect = {
                    if (it == "card" && !canUseProCards) {
                        launchPaywall(ProFeatureHighlight.CREDIT_CARDS)
                    } else {
                        paySource = it
                        errorText = null
                        showEmiErrors = false
                    }
                },
                labels = mapOf(
                    "account" to stringResource(R.string.txn_pay_source_account),
                    "card" to if (canUseProCards) {
                        stringResource(R.string.common_credit_card)
                    } else {
                        "${stringResource(R.string.common_credit_card)} · ${stringResource(R.string.pro_badge_short)}"
                    },
                ),
            )
        }

        if (initial == null && isCardExpenseFlow && onSaveRecurring != null) {
            Text(
                text = stringResource(R.string.txn_cc_mode_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TypeSegmentedControl(
                options = listOf(
                    CardPaymentMode.SINGLE.name,
                    CardPaymentMode.EMI.name,
                    CardPaymentMode.MONTHLY.name,
                ),
                selected = effectiveCardMode.name,
                onSelect = { chosen ->
                    val nextMode = CardPaymentMode.valueOf(chosen)
                    if (nextMode != CardPaymentMode.SINGLE && !entitlement.hasProAccess) {
                        launchPaywall(ProFeatureHighlight.RECURRING)
                        return@TypeSegmentedControl
                    }
                    if (nextMode == CardPaymentMode.EMI) {
                        if (emiPrincipalText.isBlank() && amountText.isNotBlank()) {
                            emiPrincipalText = amountText
                            val p = amountText.toDoubleOrNull()
                            val t = emiTenureText.toIntOrNull()
                            val r = emiAprText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            if (p != null && p > 0.0 && t != null && t >= 1) {
                                val emi = calculateMonthlyEmiAmount(p, r, t)
                                val rounded = kotlin.math.round(emi * 100.0) / 100.0
                                emiMonthlyText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                            }
                        }
                        if (emiTitle.isBlank() && note.isNotBlank()) {
                            emiTitle = note
                        }
                    }
                    cardPaymentMode = nextMode
                    errorText = null
                    showEmiErrors = false
                },
                labels = mapOf(
                    CardPaymentMode.SINGLE.name to stringResource(R.string.txn_cc_mode_single),
                    CardPaymentMode.EMI.name to stringResource(
                        if (entitlement.hasProAccess) R.string.txn_cc_mode_emi else R.string.txn_cc_mode_emi_pro
                    ),
                    CardPaymentMode.MONTHLY.name to stringResource(
                        if (entitlement.hasProAccess) R.string.txn_cc_mode_monthly else R.string.txn_cc_mode_monthly_pro
                    ),
                ),
            )
            Text(
                text = stringResource(R.string.cc_mode_helper_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // 1-tap chips for up to 4 accounts OR smart CardSuggestionPicker for cards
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
            CardSuggestionPicker(
                cards = creditCards,
                selectedCardId = creditCardId,
                onSelectCard = { creditCardId = it },
                plannedAmount = enteredAmount,
                currencySymbol = currencySymbol,
                recurringTransactions = recurringTransactions,
                utilizationThresholdPct = ccUtilThreshold,
                lastUsedCardId = lastUsedCardId,
            )

            // Live credit card balance impact hint for single purchases
            if (selectedCard != null && effectiveCardMode == CardPaymentMode.SINGLE) {
                var showCardHint by remember(selectedCard.id) { mutableStateOf(false) }
                val effectiveUsed = Calculations.calculateCardEffectiveUsed(selectedCard, recurringTransactions)
                val baselineUsed = if (initial?.txn?.creditCardId == selectedCard.id && initial.txn.type == "expense") {
                    (effectiveUsed - abs(initial.txn.amount)).coerceAtLeast(0.0)
                } else {
                    effectiveUsed
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (enteredAmount > 0.0 && selectedCard.creditLimit > 0.0) {
                            val projectedUsed = baselineUsed + enteredAmount
                            val projectedAvail = (selectedCard.creditLimit - projectedUsed).coerceAtLeast(0.0)
                            stringResource(
                                R.string.txn_card_projection,
                                currencySymbol,
                                formatMoney(projectedUsed, 0),
                                formatMoney(projectedAvail, 0),
                                formatMoney(selectedCard.creditLimit, 0),
                            )
                        } else {
                            val availNow = Calculations.getCreditCardAvailableLimit(selectedCard, recurringTransactions)
                            stringResource(
                                R.string.txn_card_current_used,
                                currencySymbol,
                                formatMoney(effectiveUsed, 0),
                                formatMoney(availNow, 0),
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.help_txn_card_hint_cd),
                        onClick = { showCardHint = !showCardHint },
                        iconSize = 16.dp,
                    )
                }
                InlineHelpNote(
                    visible = showCardHint,
                    text = stringResource(R.string.txn_card_bank_intact_hint),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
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

        // Two-tier smart category picker (Choice Overload: quick picks + searchable pillar-grouped sheet)
        val quickCategories = remember(categoryOptions, recentCategoryIds, categoryId) {
            if (categoryOptions.size <= 6) {
                categoryOptions
            } else {
                val ordered = buildList {
                    categoryOptions.find { it.id == categoryId }?.let { add(it) }
                    recentCategoryIds.forEach { recId ->
                        categoryOptions.find { it.id == recId }?.let { cat ->
                            if (none { it.id == cat.id }) add(cat)
                        }
                    }
                    categoryOptions.forEach { cat ->
                        if (size < 6 && none { it.id == cat.id }) add(cat)
                    }
                }
                ordered.take(6)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(
                        if (categoryOptions.size > 6) R.string.txn_category_quick_picks else R.string.txns_filter_category
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (categoryOptions.size > 6) {
                    TextButton(
                        onClick = soundClick { showCategoryPickerDialog = true },
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.txn_category_more_btn, categoryOptions.size))
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quickCategories.forEach { cat ->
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

        if (showCategoryPickerDialog) {
            SearchableCategoryPickerDialog(
                categories = categoryOptions,
                selectedCategoryId = categoryId,
                bucketByCategoryId = if (type == "expense") bucketByCategoryId else emptyMap(),
                onSelect = { selected ->
                    categoryId = selected.id
                    showCategoryPickerDialog = false
                },
                onDismiss = { showCategoryPickerDialog = false },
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

        val emiValidation = validateEmiFields(
            title = emiTitle,
            monthlyAmount = effectiveEmiMonthly,
            tenureMonths = emiTenureText.toIntOrNull()?.takeIf { it in 1..360 },
            completedInstallments = emiCompletedInstallments,
        )

        if (effectiveCardMode == CardPaymentMode.EMI) {
            CardEmiPlanSection(
                title = emiTitle,
                onTitleChange = { emiTitle = it },
                inputMode = emiInputMode,
                onInputModeChange = { nextMode ->
                    if (nextMode == EmiInputMode.KNOW_MONTHLY_EMI && effectiveEmiMonthly != null) {
                        val rounded = kotlin.math.round(effectiveEmiMonthly * 100.0) / 100.0
                        emiMonthlyText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                    }
                    emiInputMode = nextMode
                },
                principalText = emiPrincipalText,
                onPrincipalChange = { input ->
                    emiPrincipalText = input
                    if (emiInputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                        resolveEffectiveMonthlyEmi(
                            EmiInputMode.FROM_TOTAL_PRICE,
                            input,
                            emiAprText,
                            emiTenureText,
                            emiMonthlyText,
                        )?.let { emi ->
                            val rounded = kotlin.math.round(emi * 100.0) / 100.0
                            emiMonthlyText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                        }
                    }
                },
                aprText = emiAprText,
                onAprChange = { input ->
                    emiAprText = input
                    if (emiInputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                        resolveEffectiveMonthlyEmi(
                            EmiInputMode.FROM_TOTAL_PRICE,
                            emiPrincipalText,
                            input,
                            emiTenureText,
                            emiMonthlyText,
                        )?.let { emi ->
                            val rounded = kotlin.math.round(emi * 100.0) / 100.0
                            emiMonthlyText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                        }
                    }
                },
                tenureText = emiTenureText,
                onTenureChange = { input ->
                    val digits = input.filter { it.isDigit() }
                    emiTenureText = digits
                    val maxPaid = ((digits.toIntOrNull() ?: 1) - 1).coerceAtLeast(0)
                    if (emiCompletedInstallments > maxPaid) emiCompletedInstallments = maxPaid
                    if (emiInputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                        resolveEffectiveMonthlyEmi(
                            EmiInputMode.FROM_TOTAL_PRICE,
                            emiPrincipalText,
                            emiAprText,
                            digits,
                            emiMonthlyText,
                        )?.let { emi ->
                            val rounded = kotlin.math.round(emi * 100.0) / 100.0
                            emiMonthlyText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                        }
                    }
                },
                completedInstallments = emiCompletedInstallments,
                onCompletedInstallmentsChange = { emiCompletedInstallments = it },
                monthlyAmountText = emiMonthlyText,
                onMonthlyAmountChange = { emiMonthlyText = it },
                nextDueDate = emiNextDueDate,
                onNextDueDateChange = { emiNextDueDate = it },
                showCardBlockToggle = true,
                blocksCardLimit = emiBlocksCardLimit,
                onBlocksCardLimitChange = { emiBlocksCardLimit = it },
                autoApply = emiAutoApply,
                onAutoApplyChange = { emiAutoApply = it },
                autoApplyLabel = stringResource(R.string.recurring_auto_log_card_label),
                autoApplySubLabel = stringResource(R.string.recurring_auto_log_card_sub),
                currencySymbol = currencySymbol,
                validation = emiValidation,
                showErrors = showEmiErrors,
            )
        } else if (effectiveCardMode == CardPaymentMode.MONTHLY) {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.recurring_field_note)) },
                placeholder = { Text(stringResource(R.string.recurring_field_note_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            CardRecurringMonthlySection(
                frequency = recurringFrequency,
                onFrequencyChange = { recurringFrequency = it },
                nextDueDate = recurringNextDueDate,
                onNextDueDateChange = { recurringNextDueDate = it },
                autoApply = recurringAutoApply,
                onAutoApplyChange = { recurringAutoApply = it },
                autoApplyLabel = stringResource(R.string.recurring_auto_log_card_label),
                autoApplySubLabel = stringResource(R.string.recurring_auto_log_card_sub),
            )
        } else {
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
        }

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
            if (effectiveCardMode == CardPaymentMode.EMI && onSaveRecurring != null) {
                val ccId = creditCardId
                val tenure = emiTenureText.toIntOrNull()?.takeIf { it in 1..360 }
                if (ccId == null) {
                    errorText = errCard
                    return@rememberHapticClick
                }
                if (!emiValidation.isValid || effectiveEmiMonthly == null || tenure == null) {
                    showEmiErrors = true
                    return@rememberHapticClick
                }
                AppSettings.recordLastTransactionPaymentMethod("card", ccId)
                draftClearedOrSaved = true
                draftKey?.let { FormDraftStore.clearTransactionDraft(it) }
                onSaveRecurring(
                    RecurringScheduleDraft(
                        accountId = null,
                        creditCardId = ccId,
                        categoryId = categoryId,
                        type = "expense",
                        amount = effectiveEmiMonthly,
                        frequency = "monthly",
                        scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
                        totalInstallments = tenure,
                        completedInstallments = emiCompletedInstallments,
                        principalAmount = emiPrincipalText.toDoubleOrNull()?.takeIf { it > 0.0 },
                        interestRateApr = emiAprText.toDoubleOrNull()?.takeIf { it >= 0.0 },
                        startDate = LocalDate.now().toString(),
                        nextDueDate = emiNextDueDate.toString(),
                        note = emiTitle.trim().ifBlank { null },
                        autoApply = emiAutoApply,
                        isActive = true,
                        blocksCardLimit = emiBlocksCardLimit,
                    )
                )
                Toast.makeText(context, context.getString(R.string.cc_schedule_saved_toast), Toast.LENGTH_SHORT).show()
                dismiss()
                return@rememberHapticClick
            }

            if (effectiveCardMode == CardPaymentMode.MONTHLY && onSaveRecurring != null) {
                val amount = amountText.toDoubleOrNull()
                val ccId = creditCardId
                errorText = when {
                    amount == null || amount <= 0 -> errAmount
                    ccId == null -> errCard
                    else -> null
                }
                if (errorText == null && amount != null && ccId != null) {
                    AppSettings.recordLastTransactionPaymentMethod("card", ccId)
                    draftClearedOrSaved = true
                    draftKey?.let { FormDraftStore.clearTransactionDraft(it) }
                    onSaveRecurring(
                        RecurringScheduleDraft(
                            accountId = null,
                            creditCardId = ccId,
                            categoryId = categoryId,
                            type = "expense",
                            amount = amount,
                            frequency = recurringFrequency,
                            scheduleKind = RecurringTransaction.SCHEDULE_KIND_STANDARD,
                            totalInstallments = null,
                            completedInstallments = 0,
                            principalAmount = null,
                            interestRateApr = null,
                            startDate = LocalDate.now().toString(),
                            nextDueDate = recurringNextDueDate.toString(),
                            note = note.trim().ifBlank { null },
                            autoApply = recurringAutoApply,
                            isActive = true,
                            blocksCardLimit = false,
                        )
                    )
                    Toast.makeText(context, context.getString(R.string.cc_schedule_saved_toast), Toast.LENGTH_SHORT).show()
                    dismiss()
                }
                return@rememberHapticClick
            }

            val amount = amountText.toDoubleOrNull()
            val usingCard = type == "expense" && paySource == "card" && creditCards.isNotEmpty() && canUseProCards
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
                            effectiveCardMode != CardPaymentMode.SINGLE -> R.string.recurring_save_card_cta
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

@Composable
private fun SearchableCategoryPickerDialog(
    categories: List<Category>,
    selectedCategoryId: Long?,
    bucketByCategoryId: Map<Long, com.moneymanagement.app.data.BucketStatus>,
    onSelect: (Category) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(categories, query, context) {
        val q = query.trim()
        if (q.isEmpty()) {
            categories
        } else {
            categories.filter { cat ->
                cat.name.contains(q, ignoreCase = true) ||
                    com.moneymanagement.app.ui.common.DisplayNameMapper.categoryName(context, cat.name).contains(q, ignoreCase = true)
            }
        }
    }
    val grouped = remember(filtered, bucketByCategoryId) {
        val withBuckets = filtered.groupBy { bucketByCategoryId[it.id]?.bucket }
        withBuckets.entries
            .sortedBy { it.key?.sortOrder ?: Int.MAX_VALUE }
            .toList()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.txn_category_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.txn_category_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = soundClick { query = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.common_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.txn_category_no_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        grouped.forEach { (bucket, cats) ->
                            item(key = "header-${bucket?.id ?: -1L}") {
                                val headerTitle = bucket?.let { localizedBucketName(it) }
                                    ?: stringResource(R.string.txn_category_other_group)
                                Text(
                                    text = headerTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = bucket?.let { parseHexColor(it.colorHex, MaterialTheme.colorScheme.primary) }
                                        ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                )
                            }
                            items(cats, key = { it.id }) { cat ->
                                val isSelected = cat.id == selectedCategoryId
                                val display = localizedCategoryName(cat.name)
                                Surface(
                                    onClick = soundClick { onSelect(cat) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        CategoryAvatar(
                                            id = cat.id,
                                            name = display,
                                            canonicalName = cat.name,
                                            size = 34.dp,
                                        )
                                        Text(
                                            text = display,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = soundClick(onDismiss)) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}
