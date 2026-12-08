package com.moneymanagement.app.ui.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.localizedAccountType
import com.moneymanagement.app.ui.common.parseValidatedDouble
import com.moneymanagement.app.ui.common.rememberHapticClick
import com.moneymanagement.app.ui.common.soundClick

private val ACCOUNT_TYPE_KEYS = listOf("bank", "cash", "card", "wallet", "other")
private val NEW_ACCOUNT_TYPE_KEYS = listOf("bank", "cash", "wallet", "other")

@Composable
fun AccountDialog(
    account: Account?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, initialBalance: Double) -> Unit,
    onNavigateToCards: (() -> Unit)? = null,
) {
    val selectableTypes = if (account?.type == "card") ACCOUNT_TYPE_KEYS else NEW_ACCOUNT_TYPE_KEYS
    var name by remember { mutableStateOf(account?.name ?: "") }
    var type by remember { mutableStateOf(account?.type ?: selectableTypes.first()) }
    var balanceText by remember {
        mutableStateOf(
            account?.initialBalance?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "0"
        )
    }
    var nameError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    val errNameMsg = stringResource(R.string.accounts_error_name)
    val errBalanceMsg = stringResource(R.string.accounts_error_balance)

    EditSheet(onDismiss = onDismiss) { dismiss ->
        Text(
            stringResource(if (account != null) R.string.accounts_edit_title else R.string.accounts_add_cta),
            style = MaterialTheme.typography.titleLarge,
        )

        if (onNavigateToCards != null && (account == null || account.type == "card")) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.account_card_redirect_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.account_card_redirect_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    OutlinedButton(
                        onClick = soundClick {
                            dismiss()
                            onNavigateToCards()
                        },
                    ) {
                        Text(stringResource(R.string.account_card_redirect_cta))
                    }
                }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; nameError = null },
            label = { Text(stringResource(R.string.accounts_field_name)) },
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val typeLabels = selectableTypes.associateWith { localizedAccountType(it) }
        DropdownField(
            label = stringResource(R.string.accounts_field_type),
            options = selectableTypes,
            selected = type,
            labelOf = { typeLabels[it] ?: it },
            onSelect = { type = it },
            modifier = Modifier.fillMaxWidth(),
        )
        AmountField(
            label = stringResource(R.string.accounts_field_opening_balance),
            value = balanceText,
            onValueChange = { balanceText = it; balanceError = null },
            isError = balanceError != null,
            supportingText = balanceError,
            modifier = Modifier.fillMaxWidth(),
        )

        val saveAction = rememberHapticClick {
            val trimmedName = name.trim()
            val balance = if (balanceText.isBlank()) 0.0 else parseValidatedDouble(balanceText, allowZero = true)
            nameError = if (trimmedName.isEmpty()) errNameMsg else null
            balanceError = if (balance == null) errBalanceMsg else null
            if (nameError == null && balanceError == null && balance != null) {
                onSave(trimmedName, type, balance)
                dismiss()
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = soundClick(dismiss)) { Text(stringResource(R.string.action_cancel)) }
            Button(
                onClick = saveAction,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(if (account != null) R.string.action_save_changes else R.string.accounts_add_cta))
            }
        }
    }
}
