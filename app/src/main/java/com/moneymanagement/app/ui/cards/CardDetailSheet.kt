package com.moneymanagement.app.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.calculateEmiProgressFraction
import com.moneymanagement.app.data.calculateRemainingEmiAmount
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.amountColor
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedFrequency
import com.moneymanagement.app.ui.common.localizedTransactionItemDate
import com.moneymanagement.app.ui.common.signedAmountText
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.TransferBlue
import com.moneymanagement.app.ui.theme.tabular

enum class CardDetailTab {
    ACTIVITY,
    PLANS,
    DETAILS,
}

/**
 * Clean M3 bottom-sheet hub showing a card's purchases, EMIs/monthly plans, and cycle/bill controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardDetailSheet(
    card: CreditCard,
    accounts: List<Account>,
    transactions: List<TransactionRow>,
    categories: List<Category>,
    cardSchedules: List<RecurringTransaction>,
    currencySymbol: String,
    ccUtilThreshold: Int,
    initialTab: CardDetailTab = CardDetailTab.ACTIVITY,
    onDismiss: () -> Unit,
    onUseCard: (CardPaymentMode) -> Unit,
    onPayBill: () -> Unit,
    onTogglePaid: (Boolean) -> Unit,
    onEditCard: () -> Unit,
    onDeleteCard: () -> Unit,
    onEditTransaction: (TransactionRow) -> Unit,
    onDeleteTransaction: (TransactionRow) -> Unit,
    onConvertTransactionToEmi: (TransactionRow) -> Unit,
    onAddSchedule: (defaultKind: String) -> Unit,
    onEditSchedule: (RecurringTransaction) -> Unit,
    onDeleteSchedule: (RecurringTransaction) -> Unit,
    onToggleScheduleActive: (RecurringTransaction, Boolean) -> Unit,
    onRecordInstallmentNow: (RecurringTransaction) -> Unit,
) {
    var selectedTab by rememberSaveable(card.id, initialTab) { mutableStateOf(initialTab) }
    val cardTransactions = remember(transactions, card.id) {
        transactions.filter { it.txn.creditCardId == card.id }
    }
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val risk = remember(card, accounts, transactions, cardSchedules, ccUtilThreshold) {
        Calculations.evaluateCreditCardRisk(card, accounts, transactions, ccUtilThreshold, cardSchedules)
    }
    val billBreakdown = remember(card, cardSchedules) {
        Calculations.calculateCreditCardBillBreakdown(card, cardSchedules)
    }
    val interestFreeDays = remember(card.billingCycleDay) {
        Calculations.calculateInterestFreeDaysRemaining(card.billingCycleDay)
    }
    val nextStatementDate = remember(card.billingCycleDay) {
        Calculations.nextBillingCycleDate(card.billingCycleDay)
    }

    val headerTitle = buildString {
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

        EditSheet(
        onDismiss = onDismiss,
        title = headerTitle,
    ) { _ ->
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = stringResource(R.string.cc_breakdown_this_month),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "$currencySymbol${formatMoney(billBreakdown.estimatedMonthlyBillTotal, 0)}",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed,
                    )
                    if (billBreakdown.monthlyEmiTotal > 0.0) {
                        Text(
                            text = stringResource(
                                R.string.cc_breakdown_split_short,
                                currencySymbol,
                                formatMoney(billBreakdown.regularSpendBalance, 0),
                                currencySymbol,
                                formatMoney(billBreakdown.monthlyEmiTotal, 0),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(modifier = Modifier.weight(0.95f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.cc_breakdown_locked_emi),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "$currencySymbol${formatMoney(billBreakdown.blockedEmiPrincipal, 0)}",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(modifier = Modifier.weight(0.85f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.cc_breakdown_available),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "$currencySymbol${formatMoney(billBreakdown.availableLimit, 0)}",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                    )
                }
            }
        }
        TypeSegmentedControl(
            options = listOf(
                CardDetailTab.ACTIVITY.name,
                CardDetailTab.PLANS.name,
                CardDetailTab.DETAILS.name,
            ),
            selected = selectedTab.name,
            onSelect = { selectedTab = CardDetailTab.valueOf(it) },
            labels = mapOf(
                CardDetailTab.ACTIVITY.name to stringResource(R.string.cc_tab_activity),
                CardDetailTab.PLANS.name to stringResource(R.string.cc_tab_plans),
                CardDetailTab.DETAILS.name to stringResource(R.string.cc_tab_details),
            ),
        )

        when (selectedTab) {
            CardDetailTab.ACTIVITY -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.cc_tab_activity),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    FilledTonalButton(
                        onClick = soundClick {
                            onDismiss()
                            onUseCard(CardPaymentMode.SINGLE)
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.cc_use_card_cta))
                    }
                }

                if (cardTransactions.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.cc_hub_empty_activity),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        cardTransactions.forEach { row ->
                            CardActivityRow(
                                row = row,
                                onEdit = { onEditTransaction(row) },
                                onDelete = { onDeleteTransaction(row) },
                                onConvertToEmi = if (row.txn.type == Transaction.TYPE_EXPENSE) {
                                    { onConvertTransactionToEmi(row) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }

            CardDetailTab.PLANS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = soundClick { onAddSchedule(RecurringTransaction.SCHEDULE_KIND_EMI) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.txn_cc_mode_emi),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = soundClick { onAddSchedule(RecurringTransaction.SCHEDULE_KIND_STANDARD) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.txn_cc_mode_monthly),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (cardSchedules.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.cc_hub_empty_plans),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        cardSchedules.forEach { schedule ->
                            val catName = schedule.categoryId?.let { id ->
                                categoryById[id]?.name?.let { localizedCategoryName(it) }
                            } ?: stringResource(R.string.cc_recurring_badge)
                            CardPlanItem(
                                schedule = schedule,
                                fallbackTitle = catName,
                                currencySymbol = currencySymbol,
                                onToggleActive = { active -> onToggleScheduleActive(schedule, active) },
                                onRecordNow = { onRecordInstallmentNow(schedule) },
                                onEdit = { onEditSchedule(schedule) },
                                onDelete = { onDeleteSchedule(schedule) },
                            )
                        }
                    }
                }
            }

            CardDetailTab.DETAILS -> {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DetailStatRow(
                            label = stringResource(R.string.cc_used_label, currencySymbol, formatMoney(card.currentBalance, 0)),
                            value = if (card.creditLimit > 0.0) {
                                stringResource(R.string.cc_limit_label, currencySymbol, formatMoney(card.creditLimit, 0))
                            } else {
                                stringResource(R.string.cc_needs_limit_review_badge)
                            },
                        )
                        if (risk.blockedEmiBalance > 0.0) {
                            DetailStatRow(
                                label = stringResource(
                                    R.string.cc_emi_blocked_legend,
                                    currencySymbol,
                                    formatMoney(risk.blockedEmiBalance, 0),
                                ),
                                value = stringResource(
                                    R.string.cc_detail_utilization,
                                    (risk.utilizationPct * 100.0).toInt(),
                                ),
                            )
                        } else if (card.creditLimit > 0.0) {
                            DetailStatRow(
                                label = stringResource(
                                    R.string.cc_detail_utilization,
                                    (risk.utilizationPct * 100.0).toInt(),
                                ),
                                value = stringResource(
                                    R.string.cc_portfolio_available,
                                ) + " " + currencySymbol + formatMoney(
                                    (card.creditLimit - risk.effectiveBalance).coerceAtLeast(0.0),
                                    0,
                                ),
                            )
                        }
                        HorizontalDivider()
                        card.billingCycleDay?.let { cycleDay ->
                            DetailStatRow(
                                label = stringResource(R.string.cc_detail_cycle_day, cycleDay),
                                value = interestFreeDays?.let {
                                    stringResource(R.string.cc_cycle_window_pill, it)
                                } ?: "",
                            )
                        }
                        if (nextStatementDate != null) {
                            DetailStatRow(
                                label = stringResource(R.string.cc_detail_next_statement),
                                value = localizedTransactionItemDate(nextStatementDate.toString()),
                            )
                        }
                        if (billBreakdown.monthlyEmiTotal > 0.0) {
                            DetailStatRow(
                                label = stringResource(R.string.cc_detail_monthly_emis),
                                value = "+ $currencySymbol ${formatMoney(billBreakdown.monthlyEmiTotal)}",
                            )
                            DetailStatRow(
                                label = stringResource(R.string.cc_detail_est_cycle_bill),
                                value = "$currencySymbol ${formatMoney(billBreakdown.estimatedMonthlyBillTotal)}",
                            )
                        }
                        if (!card.lastFourDigits.isNullOrBlank()) {
                            DetailStatRow(
                                label = stringResource(R.string.cc_detail_last4, card.lastFourDigits),
                                value = "",
                            )
                        }
                        val linkedAcc = accounts.find { it.id == card.linkedAccountId }
                        if (linkedAcc != null) {
                            DetailStatRow(
                                label = stringResource(R.string.cc_field_linked_account),
                                value = localizedAccountName(linkedAcc.name),
                            )
                        }
                        DetailStatRow(
                            label = stringResource(R.string.cc_total_bill_due),
                            value = "$currencySymbol ${formatMoney(card.totalDue)}",
                        )
                        DetailStatRow(
                            label = stringResource(R.string.cc_due_date_label),
                            value = card.dueDate?.let { localizedTransactionItemDate(it) }
                                ?: stringResource(R.string.cc_due_not_set),
                        )
                        if (billBreakdown.monthlyEmiTotal > 0.0) {
                            Text(
                                text = stringResource(R.string.cc_detail_cycle_emi_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!card.isPaid && (card.totalDue > 0.0 || card.currentBalance > 0.0 || risk.blockedEmiBalance > 0.0 || billBreakdown.monthlyEmiTotal > 0.0)) {
                        Button(
                            onClick = soundClick {
                                onDismiss()
                                onPayBill()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(if (card.totalDue > 0.0) R.string.cc_pay_bill_cta else R.string.cc_pay_card_cta))
                        }
                    } else if (card.isPaid && card.totalDue > 0.0) {
                        OutlinedButton(
                            onClick = soundClick { onTogglePaid(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.cc_mark_unpaid_cta))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = soundClick {
                                onDismiss()
                                onEditCard()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_edit))
                        }
                        OutlinedButton(
                            onClick = soundClick {
                                onDismiss()
                                onDeleteCard()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (value.isNotBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CardActivityRow(
    row: TransactionRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConvertToEmi: (() -> Unit)?,
) {
    val txn = row.txn
    var menuOpen by remember { mutableStateOf(false) }
    val title = when {
        txn.type == Transaction.TYPE_CARD_PAYMENT -> stringResource(R.string.type_card_payment)
        !txn.note.isNullOrBlank() -> txn.note
        else -> row.categoryName?.let { localizedCategoryName(it) } ?: stringResource(R.string.common_uncategorized)
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(amountColor(txn.type)),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = localizedTransactionItemDate(txn.txnDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (txn.type == Transaction.TYPE_CARD_PAYMENT) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = TransferBlue.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = stringResource(R.string.txn_card_payment_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = TransferBlue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            Text(
                text = signedAmountText(txn.type, txn.amount),
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = amountColor(txn.type),
            )
            if (onConvertToEmi != null && !txn.isCardBillSettlement && txn.type == Transaction.TYPE_EXPENSE) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = soundClick(onConvertToEmi),
                    modifier = Modifier.padding(start = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.cc_to_emi_short),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Box {
                IconButton(
                    onClick = soundClick { menuOpen = true },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more_options))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (onConvertToEmi != null && !txn.isCardBillSettlement) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.txn_convert_emi_cta)) },
                            leadingIcon = { Icon(Icons.Filled.CreditScore, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onConvertToEmi() },
                        )
                    }
                    if (!txn.isCardBillSettlement) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onEdit() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        leadingIcon = {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = soundClick { menuOpen = false; onDelete() },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardPlanItem(
    schedule: RecurringTransaction,
    fallbackTitle: String,
    currencySymbol: String,
    onToggleActive: (Boolean) -> Unit,
    onRecordNow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val titleLabel = schedule.note?.takeIf { it.isNotBlank() } ?: fallbackTitle
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = titleLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = if (schedule.isEmi) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                        ) {
                            Text(
                                text = stringResource(
                                    if (schedule.isEmi) R.string.cc_emi_badge else R.string.cc_recurring_badge
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "$currencySymbol ${formatMoney(schedule.amount)} / ${localizedFrequency(schedule.frequency)} · ${
                            stringResource(R.string.cc_schedule_next_due, localizedTransactionItemDate(schedule.nextDueDate))
                        }",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = schedule.isActive, onCheckedChange = onToggleActive)
                    Box {
                        IconButton(
                            onClick = soundClick { menuOpen = true },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more_options))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (schedule.isActive) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (schedule.isEmi) R.string.emi_record_now_cta
                                                else R.string.recurring_record_now_cta
                                            )
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                                    onClick = soundClick { menuOpen = false; onRecordNow() },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit)) },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = soundClick { menuOpen = false; onEdit() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = soundClick { menuOpen = false; onDelete() },
                            )
                        }
                    }
                }
            }

            if (schedule.isEmi && schedule.totalInstallments != null && schedule.totalInstallments > 0) {
                val remaining = calculateRemainingEmiAmount(schedule)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(
                            R.string.emi_progress_count,
                            schedule.completedInstallments,
                            schedule.totalInstallments,
                        ),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(
                            R.string.emi_remaining_amount,
                            currencySymbol,
                            formatMoney(remaining, 0),
                        ),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { calculateEmiProgressFraction(schedule) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                )
            }
        }
    }
}
