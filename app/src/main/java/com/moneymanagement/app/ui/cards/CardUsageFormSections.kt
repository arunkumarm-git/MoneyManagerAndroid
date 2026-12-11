package com.moneymanagement.app.ui.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.CardRecommendationTier
import com.moneymanagement.app.data.CardSpendSuggestion
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.calculateEmiScheduleSummary
import com.moneymanagement.app.data.calculateMonthlyEmiAmount
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.AppDatePickerField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedFrequency
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.TransferBlue
import com.moneymanagement.app.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class CardPaymentMode {
    SINGLE,
    EMI,
    MONTHLY,
}

enum class EmiInputMode {
    FROM_TOTAL_PRICE,
    KNOW_MONTHLY_EMI,
}

data class EmiValidationResult(
    val titleError: Int? = null,
    val tenureError: Int? = null,
    val completedError: Int? = null,
    val amountError: Int? = null,
) {
    val isValid: Boolean
        get() = titleError == null && tenureError == null && completedError == null && amountError == null
}

/**
 * Validates EMI fields consistently across transaction entry and recurring schedule sheets.
 */
fun validateEmiFields(
    title: String,
    monthlyAmount: Double?,
    tenureMonths: Int?,
    completedInstallments: Int,
): EmiValidationResult {
    val titleErr = if (title.isBlank()) R.string.emi_err_title_required else null
    val tenureErr = if (tenureMonths == null || tenureMonths < 1) R.string.emi_err_tenure_required else null
    val completedErr = if (tenureMonths != null && completedInstallments >= tenureMonths) {
        R.string.emi_err_paid_exceeds_tenure
    } else {
        null
    }
    val amountErr = if (monthlyAmount == null || monthlyAmount <= 0.0) {
        R.string.emi_err_amount_required
    } else {
        null
    }
    return EmiValidationResult(
        titleError = titleErr,
        tenureError = tenureErr,
        completedError = completedErr,
        amountError = amountErr,
    )
}

/**
 * Computes effective monthly EMI either from the total price calculator or the manually entered amount.
 */
fun resolveEffectiveMonthlyEmi(
    inputMode: EmiInputMode,
    principalText: String,
    aprText: String,
    tenureText: String,
    manualMonthlyText: String,
): Double? {
    return when (inputMode) {
        EmiInputMode.FROM_TOTAL_PRICE -> {
            val principal = principalText.toDoubleOrNull()?.takeIf { it > 0.0 }
            val tenure = tenureText.toIntOrNull()?.takeIf { it >= 1 }
            val apr = aprText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            if (principal != null && tenure != null) {
                calculateMonthlyEmiAmount(principal, apr, tenure)
            } else {
                manualMonthlyText.toDoubleOrNull()?.takeIf { it > 0.0 }
            }
        }
        EmiInputMode.KNOW_MONTHLY_EMI -> manualMonthlyText.toDoubleOrNull()?.takeIf { it > 0.0 }
    }
}

private val SHARED_EMI_QUICK_TENURES = listOf(3, 6, 9, 12, 18, 24)
private val SHARED_RECURRING_FREQUENCIES = listOf("daily", "weekly", "monthly", "yearly")
private val EMI_FINISH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())

/**
 * Displays ranked credit cards for a spend amount, explaining which card is safest and why.
 */
@Composable
fun CardSuggestionPicker(
    cards: List<CreditCard>,
    selectedCardId: Long?,
    onSelectCard: (Long) -> Unit,
    plannedAmount: Double,
    currencySymbol: String,
    recurringTransactions: List<RecurringTransaction> = emptyList(),
    utilizationThresholdPct: Int = 70,
    lastUsedCardId: Long? = null,
    onAddCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val suggestions = remember(cards, plannedAmount, utilizationThresholdPct, recurringTransactions, currencySymbol) {
        Calculations.rankCreditCardsForSpend(
            cards = cards,
            spendAmount = plannedAmount,
            utilizationThresholdPct = utilizationThresholdPct,
            recurringTransactions = recurringTransactions,
            currencySymbol = currencySymbol,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.txn_cc_which_card_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            if (lastUsedCardId != null && lastUsedCardId != selectedCardId) {
                val lastCard = cards.firstOrNull { it.id == lastUsedCardId }
                if (lastCard != null) {
                    val lastLabel = if (!lastCard.lastFourDigits.isNullOrBlank()) {
                        "${lastCard.cardName} ••${lastCard.lastFourDigits}"
                    } else {
                        lastCard.cardName
                    }
                    FilterChip(
                        selected = false,
                        onClick = soundClick { onSelectCard(lastCard.id) },
                        label = {
                            Text(
                                text = stringResource(R.string.txn_cc_use_last_chip, lastLabel),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.heightIn(min = 36.dp),
                    )
                }
            }
        }

        if (suggestions.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CreditCard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.txn_cc_add_first_card),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onAddCardClick != null) {
                        OutlinedButton(onClick = soundClick(onAddCardClick)) {
                            Text(stringResource(R.string.cc_add_cta))
                        }
                    }
                }
            }
            return@Column
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(suggestions, key = { it.card.id }) { suggestion ->
                val isSelected = suggestion.card.id == selectedCardId
                SuggestionCardChip(
                    suggestion = suggestion,
                    isSelected = isSelected,
                    currencySymbol = currencySymbol,
                    singleCardMode = suggestions.size == 1,
                    onClick = soundClick { onSelectCard(suggestion.card.id) },
                )
            }
        }

        val selectedSuggestion = suggestions.firstOrNull { it.card.id == selectedCardId } ?: suggestions.firstOrNull()
        if (selectedSuggestion != null && selectedSuggestion.card.creditLimit > 0.0) {
            val remainingAfterSpend = (selectedSuggestion.availableLimit - plannedAmount.coerceAtLeast(0.0)).coerceAtLeast(0.0)
            val pctAfter = selectedSuggestion.resultingUtilizationPct.toInt().coerceAtLeast(0)
            val impactTint = when (selectedSuggestion.tier) {
                CardRecommendationTier.AVOID -> ExpenseRed
                CardRecommendationTier.CAUTION -> AmberWarning
                CardRecommendationTier.RECOMMENDED -> IncomeGreen
                CardRecommendationTier.GOOD -> MaterialTheme.colorScheme.primary
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = impactTint.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (plannedAmount > 0.0) {
                            stringResource(
                                R.string.txn_cc_after_spend,
                                currencySymbol,
                                formatMoney(remainingAfterSpend, decimals = 0),
                                pctAfter,
                            )
                        } else {
                            selectedSuggestion.reasonUi.asString()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = impactTint,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    selectedSuggestion.interestFreeDays?.let { days ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.txn_cc_cycle_days, days),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionCardChip(
    suggestion: CardSpendSuggestion,
    isSelected: Boolean,
    currencySymbol: String,
    singleCardMode: Boolean,
    onClick: () -> Unit,
) {
    val card = suggestion.card
    val tierColor = when (suggestion.tier) {
        CardRecommendationTier.RECOMMENDED -> IncomeGreen
        CardRecommendationTier.GOOD -> TransferBlue
        CardRecommendationTier.CAUTION -> AmberWarning
        CardRecommendationTier.AVOID -> ExpenseRed
    }
    val tierLabel = when (suggestion.tier) {
        CardRecommendationTier.RECOMMENDED -> stringResource(R.string.txn_cc_best_badge)
        CardRecommendationTier.GOOD -> stringResource(R.string.txn_cc_ready_badge)
        CardRecommendationTier.CAUTION -> stringResource(R.string.txn_cc_caution_badge)
        CardRecommendationTier.AVOID -> stringResource(R.string.txn_cc_avoid_badge)
    }
    val borderColor = when {
        isSelected -> tierColor
        suggestion.tier == CardRecommendationTier.RECOMMENDED -> IncomeGreen.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = if (isSelected) {
        tierColor.copy(alpha = 0.1f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .then(if (singleCardMode) Modifier.fillMaxWidth() else Modifier.width(232.dp))
            .heightIn(min = 76.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(card.colorHex, MaterialTheme.colorScheme.primary)),
                    )
                    val title = buildString {
                        if (card.bankName.isNotBlank()) {
                            append(card.bankName)
                            append(" · ")
                        }
                        append(card.cardName)
                        if (!card.lastFourDigits.isNullOrBlank()) {
                            append(" ••")
                            append(card.lastFourDigits)
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = tierColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tierColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val availStr = if (card.creditLimit > 0.0) {
                    stringResource(
                        R.string.txn_cc_avail_short,
                        currencySymbol,
                        formatMoney(suggestion.availableLimit, decimals = 0),
                    )
                } else {
                    stringResource(R.string.cc_suggest_reason_ready)
                }
                Text(
                    text = availStr,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = tierColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                text = suggestion.reasonUi.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Reusable EMI plan setup section shared by card purchases, recurring plans, and purchase-to-EMI conversion.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardEmiPlanSection(
    title: String,
    onTitleChange: (String) -> Unit,
    inputMode: EmiInputMode,
    onInputModeChange: (EmiInputMode) -> Unit,
    principalText: String,
    onPrincipalChange: (String) -> Unit,
    aprText: String,
    onAprChange: (String) -> Unit,
    tenureText: String,
    onTenureChange: (String) -> Unit,
    completedInstallments: Int,
    onCompletedInstallmentsChange: (Int) -> Unit,
    monthlyAmountText: String,
    onMonthlyAmountChange: (String) -> Unit,
    nextDueDate: LocalDate,
    onNextDueDateChange: (LocalDate) -> Unit,
    showCardBlockToggle: Boolean,
    blocksCardLimit: Boolean,
    onBlocksCardLimitChange: (Boolean) -> Unit,
    autoApply: Boolean,
    onAutoApplyChange: (Boolean) -> Unit,
    autoApplyLabel: String,
    autoApplySubLabel: String,
    currencySymbol: String,
    validation: EmiValidationResult = EmiValidationResult(),
    showErrors: Boolean = false,
    showAutoApplyToggle: Boolean = true,
) {
    val parsedPrincipal = principalText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val parsedTenure = tenureText.toIntOrNull()?.takeIf { it >= 1 }
    val effectiveMonthly = resolveEffectiveMonthlyEmi(
        inputMode = inputMode,
        principalText = principalText,
        aprText = aprText,
        tenureText = tenureText,
        manualMonthlyText = monthlyAmountText,
    )

    OutlinedTextField(
        value = title,
        onValueChange = onTitleChange,
        label = { Text(stringResource(R.string.emi_field_title)) },
        placeholder = { Text(stringResource(R.string.emi_field_title_hint)) },
        singleLine = true,
        isError = showErrors && validation.titleError != null,
        supportingText = if (showErrors && validation.titleError != null) {
            { Text(stringResource(validation.titleError)) }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    )

    TypeSegmentedControl(
        options = listOf(EmiInputMode.KNOW_MONTHLY_EMI.name, EmiInputMode.FROM_TOTAL_PRICE.name),
        selected = inputMode.name,
        onSelect = { selected ->
            val mode = EmiInputMode.valueOf(selected)
            onInputModeChange(mode)
        },
        labels = mapOf(
            EmiInputMode.KNOW_MONTHLY_EMI.name to stringResource(R.string.emi_calc_mode_monthly),
            EmiInputMode.FROM_TOTAL_PRICE.name to stringResource(R.string.emi_calc_mode_total),
        ),
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.emi_field_tenure),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SHARED_EMI_QUICK_TENURES.forEach { months ->
                    FilterChip(
                        selected = parsedTenure == months,
                        onClick = soundClick {
                            onTenureChange(months.toString())
                            if (completedInstallments >= months) {
                                onCompletedInstallmentsChange((months - 1).coerceAtLeast(0))
                            }
                        },
                        label = { Text(stringResource(R.string.emi_months_chip, months)) },
                    )
                }
            }

            if (inputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AmountField(
                        label = stringResource(R.string.emi_field_principal, currencySymbol),
                        value = principalText,
                        onValueChange = onPrincipalChange,
                        modifier = Modifier.weight(1.4f),
                        imeAction = ImeAction.Next,
                    )
                    OutlinedTextField(
                        value = aprText,
                        onValueChange = onAprChange,
                        label = { Text(stringResource(R.string.emi_field_apr)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = tenureText,
                    onValueChange = onTenureChange,
                    label = { Text(stringResource(R.string.emi_field_tenure)) },
                    singleLine = true,
                    isError = showErrors && validation.tenureError != null,
                    supportingText = if (showErrors && validation.tenureError != null) {
                        { Text(stringResource(validation.tenureError)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AmountField(
                        label = stringResource(R.string.emi_field_monthly_amount, currencySymbol),
                        value = monthlyAmountText,
                        onValueChange = onMonthlyAmountChange,
                        isError = showErrors && validation.amountError != null,
                        supportingText = if (showErrors && validation.amountError != null) {
                            stringResource(validation.amountError)
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1.3f),
                        imeAction = ImeAction.Next,
                    )
                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = onTenureChange,
                        label = { Text(stringResource(R.string.emi_field_tenure)) },
                        singleLine = true,
                        isError = showErrors && validation.tenureError != null,
                        supportingText = if (showErrors && validation.tenureError != null) {
                            { Text(stringResource(validation.tenureError)) }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.weight(0.9f),
                    )
                }
                AmountField(
                    label = stringResource(R.string.emi_field_principal, currencySymbol),
                    value = principalText,
                    onValueChange = onPrincipalChange,
                    modifier = Modifier.fillMaxWidth(),
                    imeAction = ImeAction.Next,
                )
            }

            if (effectiveMonthly != null && effectiveMonthly > 0.0 && parsedTenure != null && parsedTenure >= 1) {
                val totalPayable = effectiveMonthly * parsedTenure
                val interestCost = if (parsedPrincipal != null && totalPayable > parsedPrincipal) {
                    totalPayable - parsedPrincipal
                } else 0.0
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (interestCost > 1.0) {
                                stringResource(
                                    R.string.cc_emi_preview_with_interest,
                                    currencySymbol,
                                    formatMoney(totalPayable, 0),
                                    currencySymbol,
                                    formatMoney(interestCost, 0),
                                )
                            } else {
                                stringResource(
                                    R.string.cc_emi_preview_no_interest,
                                    currencySymbol,
                                    formatMoney(totalPayable, 0),
                                    parsedTenure,
                                )
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (showCardBlockToggle && blocksCardLimit) {
                            val blockedAmt = parsedPrincipal ?: totalPayable
                            Text(
                                text = stringResource(
                                    R.string.cc_emi_preview_limit_block,
                                    currencySymbol,
                                    formatMoney(blockedAmt, 0),
                                    currencySymbol,
                                    formatMoney(effectiveMonthly, 0),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Already paid EMIs stepper
            val maxCompleted = ((parsedTenure ?: 1) - 1).coerceAtLeast(0)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.emi_paid_count_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    if (showErrors && validation.completedError != null) {
                        Text(
                            text = stringResource(validation.completedError),
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseRed,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = soundClick {
                            onCompletedInstallmentsChange((completedInstallments - 1).coerceAtLeast(0))
                        },
                        enabled = completedInstallments > 0,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = null)
                    }
                    Text(
                        text = if (parsedTenure != null) "$completedInstallments/$parsedTenure" else "$completedInstallments",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                    )
                    FilledTonalIconButton(
                        onClick = soundClick {
                            onCompletedInstallmentsChange((completedInstallments + 1).coerceAtMost(maxCompleted))
                        },
                        enabled = completedInstallments < maxCompleted,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                    }
                }
            }

            if (effectiveMonthly != null && effectiveMonthly > 0.0 && parsedTenure != null) {
                val summary = calculateEmiScheduleSummary(
                    principal = parsedPrincipal,
                    tenureMonths = parsedTenure,
                    monthlyAmount = effectiveMonthly,
                    firstDueDate = nextDueDate,
                    completedInstallments = completedInstallments,
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.emi_auto_preview_line,
                                currencySymbol,
                                formatMoney(summary.monthlyEmi),
                            ),
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.emi_total_repayable,
                                    currencySymbol,
                                    formatMoney(summary.totalPayable, decimals = 0),
                                ),
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            if (summary.totalInterest > 0.5) {
                                Text(
                                    text = stringResource(
                                        R.string.emi_interest_cost,
                                        currencySymbol,
                                        formatMoney(summary.totalInterest, decimals = 0),
                                    ),
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.emi_finish_month,
                                    summary.estimatedEndDate.format(EMI_FINISH_FORMATTER),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }

    AppDatePickerField(
        label = stringResource(R.string.emi_field_next_due),
        value = nextDueDate,
        onChange = onNextDueDateChange,
        modifier = Modifier.fillMaxWidth(),
    )

    if (showCardBlockToggle) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.emi_blocks_limit_label),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(R.string.emi_blocks_limit_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = blocksCardLimit, onCheckedChange = onBlocksCardLimitChange)
        }
    }

    if (showAutoApplyToggle) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(autoApplyLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    text = autoApplySubLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = autoApply, onCheckedChange = onAutoApplyChange)
        }
    }
}

/**
 * Reusable recurring schedule controls shared between TransactionDialog Monthly mode and RecurringOrEmiEditorSheet.
 */
@Composable
fun CardRecurringMonthlySection(
    frequency: String,
    onFrequencyChange: (String) -> Unit,
    nextDueDate: LocalDate,
    onNextDueDateChange: (LocalDate) -> Unit,
    autoApply: Boolean,
    onAutoApplyChange: (Boolean) -> Unit,
    autoApplyLabel: String,
    autoApplySubLabel: String,
    allowedFrequencies: List<String> = SHARED_RECURRING_FREQUENCIES,
    dateLabel: String = stringResource(R.string.recurring_field_next_due),
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.recurring_field_frequency),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            allowedFrequencies.forEach { freqKey ->
                FilterChip(
                    selected = frequency == freqKey,
                    onClick = soundClick { onFrequencyChange(freqKey) },
                    label = { Text(localizedFrequency(freqKey)) },
                )
            }
        }

        AppDatePickerField(
            label = dateLabel,
            value = nextDueDate,
            onChange = onNextDueDateChange,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(autoApplyLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    text = autoApplySubLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = autoApply, onCheckedChange = onAutoApplyChange)
        }
    }
}

/**
 * Modal bottom sheet that converts a single credit card purchase into a tracked EMI installment plan.
 */
@Composable
fun ConvertToEmiSheet(
    row: TransactionRow,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConvert: (
        creditCardId: Long,
        categoryId: Long?,
        monthlyAmount: Double,
        totalInstallments: Int,
        principalAmount: Double?,
        interestRateApr: Double?,
        firstDueDate: String,
        note: String?,
        autoApply: Boolean,
        blocksCardLimit: Boolean,
    ) -> Unit,
) {
    val cardId = row.txn.creditCardId ?: return
    val defaultTitle = row.txn.note?.takeIf { it.isNotBlank() }
        ?: row.categoryName
        ?: stringResource(R.string.cc_emi_badge)
    val initialPrincipal = kotlin.math.round(row.txn.amount * 100.0) / 100.0
    val initialPrincipalText = if (initialPrincipal % 1.0 == 0.0) {
        initialPrincipal.toLong().toString()
    } else {
        initialPrincipal.toString()
    }

    var title by remember(row.txn.id) { mutableStateOf(defaultTitle) }
    var inputMode by remember(row.txn.id) { mutableStateOf(EmiInputMode.FROM_TOTAL_PRICE) }
    var principalText by remember(row.txn.id) { mutableStateOf(initialPrincipalText) }
    var aprText by remember(row.txn.id) { mutableStateOf("0") }
    var tenureText by remember(row.txn.id) { mutableStateOf("6") }
    var completedInstallments by remember(row.txn.id) { mutableIntStateOf(0) }
    var monthlyAmountText by remember(row.txn.id) {
        val defaultEmi = calculateMonthlyEmiAmount(initialPrincipal, 0.0, 6)
        val rounded = kotlin.math.round(defaultEmi * 100.0) / 100.0
        mutableStateOf(if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString())
    }
    var nextDueDate by remember(row.txn.id) { mutableStateOf(LocalDate.now().plusMonths(1)) }
    var blocksCardLimit by remember(row.txn.id) { mutableStateOf(true) }
    var autoApply by remember(row.txn.id) { mutableStateOf(true) }
    var showErrors by remember(row.txn.id) { mutableStateOf(false) }

    val parsedTenure = tenureText.toIntOrNull()?.takeIf { it in 1..360 }
    val parsedPrincipal = principalText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val parsedApr = aprText.toDoubleOrNull()?.coerceAtLeast(0.0)
    val effectiveMonthly = resolveEffectiveMonthlyEmi(
        inputMode = inputMode,
        principalText = principalText,
        aprText = aprText,
        tenureText = tenureText,
        manualMonthlyText = monthlyAmountText,
    )
    val validation = validateEmiFields(
        title = title,
        monthlyAmount = effectiveMonthly,
        tenureMonths = parsedTenure,
        completedInstallments = completedInstallments,
    )

    EditSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.txn_convert_emi_cta),
    ) { dismiss ->
        Text(
            text = stringResource(
                R.string.txn_convert_emi_subtitle,
                currencySymbol,
                formatMoney(row.txn.amount),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CardEmiPlanSection(
            title = title,
            onTitleChange = { title = it },
            inputMode = inputMode,
            onInputModeChange = { nextMode ->
                if (nextMode == EmiInputMode.KNOW_MONTHLY_EMI && effectiveMonthly != null) {
                    val rounded = kotlin.math.round(effectiveMonthly * 100.0) / 100.0
                    monthlyAmountText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                }
                inputMode = nextMode
            },
            principalText = principalText,
            onPrincipalChange = { input ->
                principalText = input
                if (inputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                    resolveEffectiveMonthlyEmi(
                        EmiInputMode.FROM_TOTAL_PRICE,
                        input,
                        aprText,
                        tenureText,
                        monthlyAmountText,
                    )?.let { emi ->
                        val rounded = kotlin.math.round(emi * 100.0) / 100.0
                        monthlyAmountText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                    }
                }
            },
            aprText = aprText,
            onAprChange = { input ->
                aprText = input
                if (inputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                    resolveEffectiveMonthlyEmi(
                        EmiInputMode.FROM_TOTAL_PRICE,
                        principalText,
                        input,
                        tenureText,
                        monthlyAmountText,
                    )?.let { emi ->
                        val rounded = kotlin.math.round(emi * 100.0) / 100.0
                        monthlyAmountText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                    }
                }
            },
            tenureText = tenureText,
            onTenureChange = { input ->
                val digits = input.filter { it.isDigit() }
                tenureText = digits
                val maxPaid = ((digits.toIntOrNull() ?: 1) - 1).coerceAtLeast(0)
                if (completedInstallments > maxPaid) completedInstallments = maxPaid
                if (inputMode == EmiInputMode.FROM_TOTAL_PRICE) {
                    resolveEffectiveMonthlyEmi(
                        EmiInputMode.FROM_TOTAL_PRICE,
                        principalText,
                        aprText,
                        digits,
                        monthlyAmountText,
                    )?.let { emi ->
                        val rounded = kotlin.math.round(emi * 100.0) / 100.0
                        monthlyAmountText = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
                    }
                }
            },
            completedInstallments = completedInstallments,
            onCompletedInstallmentsChange = { completedInstallments = it },
            monthlyAmountText = monthlyAmountText,
            onMonthlyAmountChange = { monthlyAmountText = it },
            nextDueDate = nextDueDate,
            onNextDueDateChange = { nextDueDate = it },
            showCardBlockToggle = true,
            blocksCardLimit = blocksCardLimit,
            onBlocksCardLimitChange = { blocksCardLimit = it },
            autoApply = autoApply,
            onAutoApplyChange = { autoApply = it },
            autoApplyLabel = stringResource(R.string.recurring_auto_log_card_label),
            autoApplySubLabel = stringResource(R.string.recurring_auto_log_card_sub),
            currencySymbol = currencySymbol,
            validation = validation,
            showErrors = showErrors,
        )

        Button(
            onClick = soundClick {
                if (!validation.isValid || effectiveMonthly == null || parsedTenure == null) {
                    showErrors = true
                    return@soundClick
                }
                onConvert(
                    cardId,
                    row.txn.categoryId,
                    effectiveMonthly,
                    parsedTenure,
                    parsedPrincipal ?: row.txn.amount,
                    parsedApr,
                    nextDueDate.toString(),
                    title.trim().ifBlank { null },
                    autoApply,
                    blocksCardLimit,
                )
                dismiss()
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.txn_convert_emi_cta), fontWeight = FontWeight.Bold)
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
