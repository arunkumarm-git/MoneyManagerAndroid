package com.moneymanagement.app.ui.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProChipBadge
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.localizedBucketName
import com.moneymanagement.app.ui.common.parseValidatedDouble
import com.moneymanagement.app.ui.common.rememberHapticClick
import com.moneymanagement.app.ui.common.soundClick

private val CATEGORY_TYPES = listOf("expense", "income")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDialog(
    category: Category?,
    frameworkBuckets: List<FrameworkBucket> = emptyList(),
    activeFrameworkId: String = FrameworkEngine.FRAMEWORK_VEDIC_ID,
    initialBucketId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, monthlyBudget: Double?, bucketId: Long?) -> Unit,
) {
    var name by remember { mutableStateOf(category?.name ?: "") }
    var type by remember { mutableStateOf(category?.type ?: CATEGORY_TYPES.first()) }
    var budgetText by remember {
        mutableStateOf(
            category?.monthlyBudget?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var hasManuallyPickedBucket by remember { mutableStateOf(initialBucketId != null) }
    var selectedBucketId by remember {
        mutableStateOf(
            initialBucketId ?: FrameworkEngine.suggestBucket(
                category = Category(name = category?.name ?: "", type = "expense", monthlyBudget = null, createdAt = ""),
                frameworkId = activeFrameworkId,
                buckets = frameworkBuckets,
            )?.id
        )
    }
    var nameError by remember { mutableStateOf<String?>(null) }
    var budgetError by remember { mutableStateOf<String?>(null) }
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current
    val errNameMsg = stringResource(R.string.categories_error_name)
    val errBudgetMsg = stringResource(R.string.categories_error_budget)

    EditSheet(onDismiss = onDismiss) { dismiss ->
        Text(
            stringResource(if (category != null) R.string.categories_edit_title else R.string.categories_add_title),
            style = MaterialTheme.typography.titleLarge,
        )

        TypeSegmentedControl(
            options = CATEGORY_TYPES,
            selected = type,
            onSelect = { type = it },
            labels = mapOf(
                "expense" to stringResource(R.string.type_expense),
                "income" to stringResource(R.string.type_income),
            ),
        )

        OutlinedTextField(
            value = name,
            onValueChange = { updated ->
                name = updated
                nameError = null
                if (!hasManuallyPickedBucket && frameworkBuckets.isNotEmpty()) {
                    selectedBucketId = FrameworkEngine.suggestBucket(
                        category = Category(name = updated, type = "expense", monthlyBudget = null, createdAt = ""),
                        frameworkId = activeFrameworkId,
                        buckets = frameworkBuckets,
                    )?.id
                }
            },
            label = { Text(stringResource(R.string.categories_field_name)) },
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        AmountField(
            label = stringResource(R.string.categories_field_budget),
            value = budgetText,
            onValueChange = { budgetText = it; budgetError = null },
            isError = budgetError != null,
            supportingText = budgetError,
            modifier = Modifier.fillMaxWidth(),
        )

        if (type == "expense" && frameworkBuckets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.categories_field_pillar),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!entitlement.hasProAccess) {
                        ProChipBadge()
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    frameworkBuckets.forEach { bucket ->
                        FilterChip(
                            selected = selectedBucketId == bucket.id,
                            onClick = soundClick {
                                if (entitlement.hasProAccess) {
                                    selectedBucketId = bucket.id
                                    hasManuallyPickedBucket = true
                                } else {
                                    launchPaywall(ProFeatureHighlight.FRAMEWORK)
                                }
                            },
                            label = { Text(localizedBucketName(bucket)) },
                        )
                    }
                }
                if (!entitlement.hasProAccess) {
                    Text(
                        text = stringResource(R.string.categories_pillar_pro_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        val saveAction = rememberHapticClick {
            val trimmedName = name.trim()
            val hasBudgetText = budgetText.isNotBlank()
            val parsedBudget = if (hasBudgetText) parseValidatedDouble(budgetText, allowZero = false) else null

            nameError = if (trimmedName.isEmpty()) errNameMsg else null
            budgetError = if (hasBudgetText && parsedBudget == null) errBudgetMsg else null

            if (nameError == null && budgetError == null) {
                onSave(trimmedName, type, parsedBudget, if (type == "expense") selectedBucketId else null)
                dismiss()
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = soundClick(dismiss)) { Text(stringResource(R.string.action_cancel)) }
            Button(
                onClick = saveAction,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(if (category != null) R.string.action_save_changes else R.string.categories_add_title))
            }
        }
    }
}
