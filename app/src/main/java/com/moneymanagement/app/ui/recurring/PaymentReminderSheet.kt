package com.moneymanagement.app.ui.recurring

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.PaymentReminder
import com.moneymanagement.app.data.nowIso
import com.moneymanagement.app.data.parseReminderOffsets
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.soundClick
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentReminderEditorSheet(
    item: PaymentReminder?,
    accounts: List<Account>,
    creditCards: List<CreditCard>,
    categories: List<Category>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (PaymentReminder) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(item?.title ?: "") }
    var amountText by remember {
        mutableStateOf(
            item?.amount?.takeIf { it > 0.0 }?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            } ?: ""
        )
    }
    var frequency by remember { mutableStateOf(item?.frequency ?: PaymentReminder.FREQUENCY_MONTHLY) }
    var nextDueDate by remember { mutableStateOf(item?.nextDueDate ?: LocalDate.now().toString()) }
    var selectedOffsets by remember {
        mutableStateOf(parseReminderOffsets(item?.remindDaysBefore ?: "3,1,0").toSet())
    }
    var paySource by remember {
        mutableStateOf(if (item?.creditCardId != null) "card" else "account")
    }
    var selectedAccountId by remember {
        mutableStateOf(item?.accountId ?: preferredDefaultAccount(accounts)?.id)
    }
    var selectedCardId by remember {
        mutableStateOf(item?.creditCardId ?: creditCards.firstOrNull()?.id)
    }
    val expenseCategories = remember(categories) {
        categories.filter { it.type.equals("expense", ignoreCase = true) }
    }
    var selectedCategoryId by remember {
        mutableStateOf(
            item?.categoryId
                ?: expenseCategories.firstOrNull { it.name.equals("Bills", ignoreCase = true) }?.id
                ?: expenseCategories.firstOrNull()?.id
        )
    }
    var note by remember { mutableStateOf(item?.note ?: "") }

    val frequencies = listOf(
        PaymentReminder.FREQUENCY_MONTHLY to stringResource(R.string.freq_monthly),
        PaymentReminder.FREQUENCY_WEEKLY to stringResource(R.string.freq_weekly),
        PaymentReminder.FREQUENCY_YEARLY to stringResource(R.string.freq_yearly),
        PaymentReminder.FREQUENCY_ONCE to stringResource(R.string.payment_reminder_freq_once),
    )

    val offsetChoices = listOf(
        0 to stringResource(R.string.payment_reminder_offset_same_day),
        1 to stringResource(R.string.payment_reminder_offset_1d),
        3 to stringResource(R.string.payment_reminder_offset_3d),
        7 to stringResource(R.string.payment_reminder_offset_7d),
    )

    EditSheet(
        onDismiss = onDismiss,
        title = stringResource(
            if (item == null) R.string.payment_reminder_add_title else R.string.payment_reminder_edit_title
        ),
    ) { dismiss ->
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.payment_reminder_title_label)) },
            placeholder = { Text(stringResource(R.string.payment_reminder_title_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))

        AmountField(
            label = stringResource(R.string.payment_reminder_amount_optional_label),
            value = amountText,
            onValueChange = { amountText = it },
        )
        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            frequencies.forEach { (key, label) ->
                FilterChip(
                    selected = frequency == key,
                    onClick = soundClick { frequency = key },
                    label = { Text(label) },
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = soundClick {
                val parsed = runCatching { LocalDate.parse(nextDueDate) }.getOrNull() ?: LocalDate.now()
                DatePickerDialog(
                    context,
                    { _, year, month, dayOfMonth ->
                        nextDueDate = LocalDate.of(year, month + 1, dayOfMonth).toString()
                    },
                    parsed.year,
                    parsed.monthValue - 1,
                    parsed.dayOfMonth,
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.payment_reminder_due_date_button, nextDueDate))
        }
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.payment_reminder_remind_before_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            offsetChoices.forEach { (offset, label) ->
                val isSelected = offset in selectedOffsets
                FilterChip(
                    selected = isSelected,
                    onClick = soundClick {
                        selectedOffsets = if (isSelected && selectedOffsets.size > 1) {
                            selectedOffsets - offset
                        } else {
                            selectedOffsets + offset
                        }
                    },
                    label = { Text(label) },
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (creditCards.isNotEmpty()) {
            Text(
                text = stringResource(R.string.recurring_pay_source_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = paySource == "account",
                    onClick = soundClick { paySource = "account" },
                    leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.recurring_source_account)) },
                )
                FilterChip(
                    selected = paySource == "card",
                    onClick = soundClick { paySource = "card" },
                    leadingIcon = { Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.reports_filter_cards)) },
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (paySource == "account" && accounts.isNotEmpty()) {
            val selectedAcc = accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.first()
            DropdownField(
                label = stringResource(R.string.common_account),
                options = accounts.map { it.name },
                selected = selectedAcc.name,
                onSelect = { name ->
                    selectedAccountId = accounts.firstOrNull { it.name == name }?.id
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
        } else if (paySource == "card" && creditCards.isNotEmpty()) {
            val selectedCard = creditCards.firstOrNull { it.id == selectedCardId } ?: creditCards.first()
            DropdownField(
                label = stringResource(R.string.reports_filter_cards),
                options = creditCards.map { it.cardName },
                selected = selectedCard.cardName,
                onSelect = { name ->
                    selectedCardId = creditCards.firstOrNull { it.cardName == name }?.id
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (expenseCategories.isNotEmpty()) {
            val selectedCat = expenseCategories.firstOrNull { it.id == selectedCategoryId } ?: expenseCategories.first()
            DropdownField(
                label = stringResource(R.string.common_category),
                options = expenseCategories.map { it.name },
                selected = selectedCat.name,
                onSelect = { name ->
                    selectedCategoryId = expenseCategories.firstOrNull { it.name == name }?.id
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.recurring_field_note)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = soundClick {
                val trimmedTitle = title.trim()
                if (trimmedTitle.isEmpty()) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.payment_reminder_title_required),
                        Toast.LENGTH_SHORT,
                    ).show()
                    return@soundClick
                }
                val parsedAmount = amountText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                val parsedDue = runCatching { LocalDate.parse(nextDueDate) }.getOrNull() ?: LocalDate.now()
                val offsetsStr = (selectedOffsets.ifEmpty { setOf(0) })
                    .sortedDescending()
                    .joinToString(",")
                val reminder = PaymentReminder(
                    id = item?.id ?: 0L,
                    title = trimmedTitle,
                    amount = parsedAmount,
                    accountId = if (paySource == "account") selectedAccountId else null,
                    creditCardId = if (paySource == "card") selectedCardId else null,
                    categoryId = selectedCategoryId,
                    frequency = frequency,
                    dueDayOfMonth = if (frequency == PaymentReminder.FREQUENCY_MONTHLY) parsedDue.dayOfMonth else null,
                    nextDueDate = parsedDue.toString(),
                    remindDaysBefore = offsetsStr,
                    snoozedUntil = item?.snoozedUntil,
                    lastNotifiedDate = item?.lastNotifiedDate,
                    lastPaidDate = item?.lastPaidDate,
                    isActive = item?.isActive ?: true,
                    note = note.trim().takeIf { it.isNotEmpty() },
                    createdAt = item?.createdAt ?: nowIso(),
                )
                onSave(reminder)
                dismiss()
            },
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

@Composable
fun MarkPaymentReminderPaidDialog(
    reminder: PaymentReminder,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double?, logTransaction: Boolean) -> Unit,
) {
    var amountText by remember {
        mutableStateOf(
            reminder.amount?.takeIf { it > 0.0 }?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            } ?: ""
        )
    }
    var logTransaction by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.payment_reminder_mark_paid_title, reminder.title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AmountField(
                    label = stringResource(R.string.payment_reminder_paid_amount_label),
                    value = amountText,
                    onValueChange = { amountText = it },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { logTransaction = !logTransaction }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = logTransaction,
                        onCheckedChange = { logTransaction = it },
                    )
                    Text(
                        text = stringResource(R.string.payment_reminder_log_txn_checkbox),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = soundClick {
                    val parsed = amountText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                    onConfirm(parsed, logTransaction)
                },
            ) {
                Text(stringResource(R.string.payment_reminder_action_mark_paid))
            }
        },
        dismissButton = {
            TextButton(onClick = soundClick(onDismiss)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
