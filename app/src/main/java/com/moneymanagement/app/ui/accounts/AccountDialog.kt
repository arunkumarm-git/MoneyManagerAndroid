package com.moneymanagement.app.ui.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.parseValidatedDouble
import com.moneymanagement.app.ui.common.rememberHapticClick
import com.moneymanagement.app.ui.common.soundClick

private val ACCOUNT_TYPE_OPTIONS = listOf(
    "cash" to "Cash",
    "bank" to "Bank",
    "card" to "Card",
    "wallet" to "Wallet",
    "other" to "Other",
)

@Composable
fun AccountDialog(
    account: Account?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, initialBalance: Double) -> Unit,
) {
    var name by remember { mutableStateOf(account?.name ?: "") }
    var type by remember { mutableStateOf(account?.type ?: ACCOUNT_TYPE_OPTIONS.first().first) }
    var balanceText by remember {
        mutableStateOf(
            account?.initialBalance?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "0"
        )
    }
    var nameError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }

    EditSheet(onDismiss = onDismiss) { dismiss ->
        Text(
            if (account != null) "Edit Account" else "Add Account",
            style = MaterialTheme.typography.titleLarge,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; nameError = null },
            label = { Text("Account name") },
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownField(
            label = "Account type",
            options = ACCOUNT_TYPE_OPTIONS.map { it.second },
            selected = ACCOUNT_TYPE_OPTIONS.firstOrNull { it.first == type }?.second ?: "Cash",
            onSelect = { label ->
                type = ACCOUNT_TYPE_OPTIONS.firstOrNull { it.second == label }?.first ?: "cash"
            },
            modifier = Modifier.fillMaxWidth(),
        )
        AmountField(
            label = "Opening balance",
            value = balanceText,
            onValueChange = { balanceText = it; balanceError = null },
            isError = balanceError != null,
            supportingText = balanceError,
            modifier = Modifier.fillMaxWidth(),
        )

        val saveAction = rememberHapticClick {
            val trimmedName = name.trim()
            val balance = if (balanceText.isBlank()) 0.0 else parseValidatedDouble(balanceText, allowZero = true)
            nameError = if (trimmedName.isEmpty()) "Enter an account name" else null
            balanceError = if (balance == null) "Enter a valid opening balance" else null
            if (nameError == null && balanceError == null && balance != null) {
                onSave(trimmedName, type, balance)
                dismiss()
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = soundClick(dismiss)) { Text("Cancel") }
            Button(
                onClick = saveAction,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (account != null) "Save Changes" else "Add Account")
            }
        }
    }
}
