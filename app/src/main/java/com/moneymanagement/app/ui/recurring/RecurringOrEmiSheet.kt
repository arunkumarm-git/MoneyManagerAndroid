package com.moneymanagement.app.ui.recurring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.cards.CardEmiPlanSection
import com.moneymanagement.app.ui.cards.CardRecurringMonthlySection
import com.moneymanagement.app.ui.cards.CardSuggestionPicker
import com.moneymanagement.app.ui.cards.EmiInputMode
import com.moneymanagement.app.ui.cards.resolveEffectiveMonthlyEmi
import com.moneymanagement.app.ui.cards.validateEmiFields
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.localizedTransactionType
import com.moneymanagement.app.ui.common.soundClick
import java.time.LocalDate

data class RecurringScheduleDraft(
    val accountId: Long?,
    val creditCardId: Long?,
    val categoryId: Long?,
    val type: String,
    val amount: Double,
    val frequency: String,
    val scheduleKind: String,
    val totalInstallments: Int?,
    val completedInstallments: Int,
    val principalAmount: Double?,
    val interestRateApr: Double?,
    val startDate: String,
    val nextDueDate: String,
    val note: String?,
    val autoApply: Boolean,
    val isActive: Boolean,
    val blocksCardLimit: Boolean = false,
)

private fun formatEditableDecimal(value: Double?): String {
    if (value == null || value <= 0.0) return ""
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}

private fun defaultCategoryIdFor(
    categories: List<Category>,
    type: String,
    isEmi: Boolean,
): Long? {
    val matching = categories.filter { it.type.equals(type, ignoreCase = true) }
    if (isEmi) {
        return matching.firstOrNull { it.name.equals("Debt", ignoreCase = true) }?.id
            ?: matching.firstOrNull { it.name.equals("Bills", ignoreCase = true) }?.id
            ?: matching.firstOrNull()?.id
    }
    return matching.firstOrNull { it.name.equals("Bills", ignoreCase = true) }?.id
        ?: matching.firstOrNull()?.id
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringOrEmiEditorSheet(
    item: RecurringTransaction?,
    accounts: List<Account>,
    creditCards: List<CreditCard>,
    categories: List<Category>,
    currencySymbol: String,
    defaultCreditCardId: Long? = null,
    defaultScheduleKind: String = RecurringTransaction.SCHEDULE_KIND_STANDARD,
    defaultAmount: Double? = null,
    defaultNote: String? = null,
    recurringTransactions: List<RecurringTransaction> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (RecurringScheduleDraft) -> Unit,
) {
    val context = LocalContext.current
    val utilizationThresholdPct by AppSettings.ccUtilizationThreshold.collectAsStateWithLifecycle()
    val initialScheduleKind = item?.scheduleKind ?: defaultScheduleKind
    val initialPaySource = when {
        item?.creditCardId != null -> "card"
        item?.accountId != null -> "account"
        defaultCreditCardId != null && creditCards.any { it.id == defaultCreditCardId } -> "card"
        else -> "account"
    }
    val initialCardId = item?.creditCardId
        ?: defaultCreditCardId?.takeIf { id -> creditCards.any { it.id == id } }
        ?: creditCards.firstOrNull()?.id
    val initialAccountId = item?.accountId
        ?: preferredDefaultAccount(accounts)?.id
    val initialType = if (initialPaySource == "card" || initialScheduleKind == RecurringTransaction.SCHEDULE_KIND_EMI) {
        "expense"
    } else {
        item?.type ?: "expense"
    }
    val initialInputMode = if (item != null && (item.principalAmount == null || item.principalAmount <= 0.0)) {
        EmiInputMode.KNOW_MONTHLY_EMI
    } else {
        EmiInputMode.FROM_TOTAL_PRICE
    }

    var scheduleKind by remember(item?.id, defaultScheduleKind) { mutableStateOf(initialScheduleKind) }
    val isEmi = scheduleKind == RecurringTransaction.SCHEDULE_KIND_EMI
    var paySource by remember(item?.id, defaultCreditCardId) { mutableStateOf(initialPaySource) }
    var type by remember(item?.id) { mutableStateOf(initialType) }
    var selectedAccountId by remember(item?.id) { mutableStateOf(initialAccountId) }
    var selectedCardId by remember(item?.id, defaultCreditCardId) { mutableStateOf(initialCardId) }
    var selectedCategoryId by remember(item?.id) {
        mutableStateOf(item?.categoryId ?: defaultCategoryIdFor(categories, initialType, initialScheduleKind == RecurringTransaction.SCHEDULE_KIND_EMI))
    }
    var amountText by remember(item?.id, defaultAmount) {
        mutableStateOf(formatEditableDecimal(item?.amount ?: defaultAmount))
    }
    var frequency by remember(item?.id) {
        mutableStateOf(
            if (initialScheduleKind == RecurringTransaction.SCHEDULE_KIND_EMI) "monthly" else (item?.frequency ?: "monthly")
        )
    }
    var emiInputMode by remember(item?.id) { mutableStateOf(initialInputMode) }
    var tenureText by remember(item?.id) {
        mutableStateOf(item?.totalInstallments?.toString() ?: "6")
    }
    var completedInstallments by remember(item?.id) {
        mutableIntStateOf((item?.completedInstallments ?: 0).coerceAtLeast(0))
    }
    var principalText by remember(item?.id, defaultAmount) {
        mutableStateOf(
            formatEditableDecimal(
                item?.principalAmount ?: if (initialScheduleKind == RecurringTransaction.SCHEDULE_KIND_EMI) defaultAmount else null
            )
        )
    }
    var aprText by remember(item?.id) {
        mutableStateOf(
            item?.interestRateApr?.let { if (it > 0.0) formatEditableDecimal(it) else "0" } ?: ""
        )
    }
    var nextDueDate by remember(item?.id) {
        mutableStateOf(item?.nextDueDate?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } ?: LocalDate.now())
    }
    var note by remember(item?.id, defaultNote) { mutableStateOf(item?.note ?: defaultNote.orEmpty()) }
    var autoApply by remember(item?.id) { mutableStateOf(item?.autoApply ?: true) }
    var blocksCardLimit by remember(item?.id, defaultCreditCardId) {
        mutableStateOf(item?.blocksCardLimit ?: (initialPaySource == "card"))
    }
    var showValidationErrors by remember(item?.id) { mutableStateOf(false) }

    val resolvedType = if (paySource == "card" || isEmi) "expense" else type
    val filteredCategories = remember(categories, resolvedType) {
        categories.filter { it.type.equals(resolvedType, ignoreCase = true) }
    }
    val selectedAccount = accounts.find { it.id == selectedAccountId }
    val selectedCategory = filteredCategories.find { it.id == selectedCategoryId }

    val parsedPrincipal = principalText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val parsedTenure = tenureText.toIntOrNull()?.takeIf { it in 1..360 }
    val parsedApr = aprText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val effectiveMonthlyEmi = resolveEffectiveMonthlyEmi(
        inputMode = emiInputMode,
        principalText = principalText,
        aprText = aprText,
        tenureText = tenureText,
        manualMonthlyText = amountText,
    )
    val plannedCardImpactAmount = if (isEmi && blocksCardLimit) {
        parsedPrincipal ?: (effectiveMonthlyEmi ?: 0.0)
    } else if (isEmi) {
        effectiveMonthlyEmi ?: 0.0
    } else {
        amountText.toDoubleOrNull() ?: 0.0
    }

    val titleRes = when {
        item != null && isEmi -> R.string.emi_edit_title
        item != null -> R.string.recurring_edit_title
        isEmi -> R.string.emi_create_title
        else -> R.string.recurring_create_title
    }

    EditSheet(
        onDismiss = onDismiss,
        title = stringResource(titleRes),
    ) { dismiss ->
        // Schedule kind selector: Standard recurring vs EMI installment plan
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = !isEmi,
                onClick = soundClick {
                    scheduleKind = RecurringTransaction.SCHEDULE_KIND_STANDARD
                    showValidationErrors = false
                    selectedCategoryId = defaultCategoryIdFor(categories, resolvedType, false)
                },
                label = { Text(stringResource(R.string.recurring_kind_standard)) },
            )
            FilterChip(
                selected = isEmi,
                onClick = soundClick {
                    scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI
                    type = "expense"
                    frequency = "monthly"
                    showValidationErrors = false
                    if (paySource == "card" && item == null) {
                        blocksCardLimit = true
                    }
                    selectedCategoryId = defaultCategoryIdFor(categories, "expense", true)
                },
                label = { Text(stringResource(R.string.recurring_kind_emi)) },
            )
        }

        // Expense / Income toggle for bank recurring entries (cards & EMIs are always expenses)
        if (!isEmi && paySource != "card") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("expense", "income").forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = soundClick {
                            type = t
                            selectedCategoryId = defaultCategoryIdFor(categories, t, false)
                        },
                        label = { Text(localizedTransactionType(t)) },
                    )
                }
            }
        }

        // Payment source selector (hide when opened directly for a specific credit card on add)
        val showPaySourceSelector = item != null || defaultCreditCardId == null
        if (resolvedType == "expense") {
            if (showPaySourceSelector) {
                Text(
                    text = stringResource(R.string.recurring_pay_source_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = paySource == "account",
                        onClick = soundClick {
                            paySource = "account"
                            blocksCardLimit = false
                            if (selectedAccountId == null) selectedAccountId = preferredDefaultAccount(accounts)?.id
                        },
                        leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.recurring_source_account)) },
                    )
                    FilterChip(
                        selected = paySource == "card",
                        enabled = creditCards.isNotEmpty(),
                        onClick = soundClick {
                            paySource = "card"
                            type = "expense"
                            if (isEmi && item == null) blocksCardLimit = true
                            if (selectedCardId == null) selectedCardId = creditCards.firstOrNull()?.id
                        },
                        leadingIcon = { Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.recurring_source_card)) },
                    )
                }
            }

            if (paySource == "card") {
                CardSuggestionPicker(
                    cards = creditCards,
                    selectedCardId = selectedCardId,
                    onSelectCard = { selectedCardId = it },
                    plannedAmount = plannedCardImpactAmount,
                    currencySymbol = currencySymbol,
                    recurringTransactions = recurringTransactions,
                    utilizationThresholdPct = utilizationThresholdPct,
                )
            } else if (accounts.isNotEmpty()) {
                DropdownField(
                    label = stringResource(R.string.common_account),
                    options = accounts,
                    selected = selectedAccount,
                    labelOf = { DisplayNameMapper.accountName(context, it.name) },
                    onSelect = { selectedAccountId = it.id },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (accounts.isNotEmpty()) {
            DropdownField(
                label = stringResource(R.string.common_account),
                options = accounts,
                selected = selectedAccount,
                labelOf = { DisplayNameMapper.accountName(context, it.name) },
                onSelect = { selectedAccountId = it.id },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (filteredCategories.isNotEmpty()) {
            DropdownField(
                label = stringResource(R.string.common_category),
                options = filteredCategories,
                selected = selectedCategory,
                labelOf = { DisplayNameMapper.categoryName(context, it.name) },
                onSelect = { selectedCategoryId = it.id },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val autoApplyLabel = stringResource(
            if (paySource == "card") R.string.recurring_auto_log_card_label else R.string.recurring_auto_log_label
        )
        val autoApplySubLabel = if (paySource == "card") {
            stringResource(R.string.recurring_auto_log_card_sub)
        } else {
            ""
        }

        val emiValidation = validateEmiFields(
            title = note,
            monthlyAmount = effectiveMonthlyEmi,
            tenureMonths = parsedTenure,
            completedInstallments = completedInstallments,
        )

        if (isEmi) {
            CardEmiPlanSection(
                title = note,
                onTitleChange = { note = it },
                inputMode = emiInputMode,
                onInputModeChange = { nextMode ->
                    if (nextMode == EmiInputMode.KNOW_MONTHLY_EMI && effectiveMonthlyEmi != null) {
                        amountText = formatEditableDecimal(effectiveMonthlyEmi)
                    }
                    emiInputMode = nextMode
                },
                principalText = principalText,
                onPrincipalChange = { input ->
                    principalText = input
                    if (emiInputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                        resolveEffectiveMonthlyEmi(
                            EmiInputMode.FROM_TOTAL_PRICE,
                            input,
                            aprText,
                            tenureText,
                            amountText,
                        )?.let { amountText = formatEditableDecimal(it) }
                    }
                },
                aprText = aprText,
                onAprChange = { input ->
                    aprText = input
                    if (emiInputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                        resolveEffectiveMonthlyEmi(
                            EmiInputMode.FROM_TOTAL_PRICE,
                            principalText,
                            input,
                            tenureText,
                            amountText,
                        )?.let { amountText = formatEditableDecimal(it) }
                    }
                },
                tenureText = tenureText,
                onTenureChange = { input ->
                    val digits = input.filter { it.isDigit() }
                    tenureText = digits
                    val maxPaid = ((digits.toIntOrNull() ?: 1) - 1).coerceAtLeast(0)
                    if (completedInstallments > maxPaid) completedInstallments = maxPaid
                    if (emiInputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                        resolveEffectiveMonthlyEmi(
                            EmiInputMode.FROM_TOTAL_PRICE,
                            principalText,
                            aprText,
                            digits,
                            amountText,
                        )?.let { amountText = formatEditableDecimal(it) }
                    }
                },
                completedInstallments = completedInstallments,
                onCompletedInstallmentsChange = { completedInstallments = it },
                monthlyAmountText = amountText,
                onMonthlyAmountChange = { amountText = it },
                nextDueDate = nextDueDate,
                onNextDueDateChange = { nextDueDate = it },
                showCardBlockToggle = paySource == "card",
                blocksCardLimit = blocksCardLimit,
                onBlocksCardLimitChange = { blocksCardLimit = it },
                autoApply = autoApply,
                onAutoApplyChange = { autoApply = it },
                autoApplyLabel = autoApplyLabel,
                autoApplySubLabel = autoApplySubLabel,
                currencySymbol = currencySymbol,
                validation = emiValidation,
                showErrors = showValidationErrors,
            )
        } else {
            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.recurring_field_note)) },
                placeholder = { Text(stringResource(R.string.recurring_field_note_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            AmountField(
                label = stringResource(R.string.recurring_field_amount, currencySymbol),
                value = amountText,
                onValueChange = { amountText = it },
                isError = showValidationErrors && parsedAmount <= 0.0,
                supportingText = if (showValidationErrors && parsedAmount <= 0.0) {
                    stringResource(R.string.recurring_err_amount_required)
                } else {
                    null
                },
                imeAction = ImeAction.Done,
                modifier = Modifier.fillMaxWidth(),
            )

            CardRecurringMonthlySection(
                frequency = frequency,
                onFrequencyChange = { frequency = it },
                nextDueDate = nextDueDate,
                onNextDueDateChange = { nextDueDate = it },
                autoApply = autoApply,
                onAutoApplyChange = { autoApply = it },
                autoApplyLabel = autoApplyLabel,
                autoApplySubLabel = autoApplySubLabel,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        val parsedAmount = if (isEmi) (effectiveMonthlyEmi ?: 0.0) else (amountText.toDoubleOrNull() ?: 0.0)
        val hasValidSource = if (paySource == "card") selectedCardId != null else selectedAccountId != null
        val isFormValid = hasValidSource && parsedAmount > 0.0 && (!isEmi || emiValidation.isValid)

        Button(
            onClick = soundClick {
                if (!isFormValid) {
                    showValidationErrors = true
                    return@soundClick
                }
                onSave(
                    RecurringScheduleDraft(
                        accountId = if (paySource == "card") null else selectedAccountId,
                        creditCardId = if (paySource == "card") selectedCardId else null,
                        categoryId = selectedCategoryId,
                        type = resolvedType,
                        amount = parsedAmount,
                        frequency = if (isEmi) "monthly" else frequency,
                        scheduleKind = scheduleKind,
                        totalInstallments = if (isEmi) parsedTenure else null,
                        completedInstallments = if (isEmi) completedInstallments else 0,
                        principalAmount = if (isEmi) parsedPrincipal else null,
                        interestRateApr = if (isEmi && aprText.isNotBlank()) parsedApr else null,
                        startDate = item?.startDate ?: LocalDate.now().toString(),
                        nextDueDate = nextDueDate.toString(),
                        note = note.trim().ifBlank { null },
                        autoApply = autoApply,
                        isActive = item?.isActive ?: true,
                        blocksCardLimit = if (isEmi && paySource == "card") blocksCardLimit else false,
                    )
                )
                dismiss()
            },
            enabled = hasValidSource,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.recurring_save_cta), fontWeight = FontWeight.Bold)
        }
        TextButton(
            onClick = soundClick(dismiss),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.action_cancel))
        }
    }
}
