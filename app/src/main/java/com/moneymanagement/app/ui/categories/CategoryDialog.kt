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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.TypeSegmentedControl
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

    EditSheet(onDismiss = onDismiss) { dismiss ->
        Text(
            if (category != null) "Edit Category" else "Add Category",
            style = MaterialTheme.typography.titleLarge,
        )

        TypeSegmentedControl(
            options = CATEGORY_TYPES,
            selected = type,
            onSelect = { type = it },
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
            label = { Text("Category name") },
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        AmountField(
            label = "Monthly budget (optional)",
            value = budgetText,
            onValueChange = { budgetText = it; budgetError = null },
            isError = budgetError != null,
            supportingText = budgetError,
            modifier = Modifier.fillMaxWidth(),
        )

        if (type == "expense" && frameworkBuckets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Framework Pillar (auto-tagged)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    frameworkBuckets.forEach { bucket ->
                        FilterChip(
                            selected = selectedBucketId == bucket.id,
                            onClick = soundClick {
                                selectedBucketId = bucket.id
                                hasManuallyPickedBucket = true
                            },
                            label = { Text(bucket.name) },
                        )
                    }
                }
            }
        }

        val saveAction = rememberHapticClick {
            val trimmedName = name.trim()
            val hasBudgetText = budgetText.isNotBlank()
            val parsedBudget = if (hasBudgetText) parseValidatedDouble(budgetText, allowZero = false) else null

            nameError = if (trimmedName.isEmpty()) "Enter a category name" else null
            budgetError = if (hasBudgetText && parsedBudget == null) "Enter a budget greater than 0" else null

            if (nameError == null && budgetError == null) {
                onSave(trimmedName, type, parsedBudget, if (type == "expense") selectedBucketId else null)
                dismiss()
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = soundClick(dismiss)) { Text("Cancel") }
            Button(
                onClick = saveAction,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (category != null) "Save Changes" else "Add Category")
            }
        }
    }
}
