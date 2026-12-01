package com.moneymanagement.app.ui.categories

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.CategoryAvatar
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.ExpenseRed

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CategoriesScreen(
    repository: MoneyRepository,
    onBack: (() -> Unit)? = null,
    onNavigateToFramework: (() -> Unit)? = null,
) {
    val viewModel: CategoriesViewModel = viewModel(factory = GenericViewModelFactory { CategoriesViewModel(repository) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }
    var tabIndex by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Categories") },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = soundClick(onBack)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = soundClick { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add category") },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
            ) {
                TabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = soundClick { tabIndex = 0 }, text = { Text("Expense") })
                    Tab(selected = tabIndex == 1, onClick = soundClick { tabIndex = 1 }, text = { Text("Income") })
                }
                val list = if (tabIndex == 0) state.expenseCategories else state.incomeCategories
                if (tabIndex == 0 && state.activeFrameworkName.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Active Framework: ${state.activeFrameworkName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (onNavigateToFramework != null) {
                                TextButton(onClick = soundClick(onNavigateToFramework)) {
                                    Text("Planner →")
                                }
                            }
                        }
                    }
                }
                if (list.isEmpty()) {
                    EmptyState(
                        icon = Icons.Filled.Category,
                        title = if (tabIndex == 0) "No expense categories yet" else "No income categories yet",
                        subtitle = "Create a category to organize budgets and reports.",
                        actionLabel = "Add category",
                        onAction = { showAddDialog = true },
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(list, key = { it.id }) { cat ->
                            CategoryRow(
                                category = cat,
                                spent = if (tabIndex == 0) state.spendByCategory[cat.id] ?: 0.0 else 0.0,
                                bucket = if (tabIndex == 0) state.bucketByCategoryId[cat.id] else null,
                                currencySymbol = currencySymbol,
                                onEdit = { editingCategory = cat },
                                onDelete = { deletingCategory = cat },
                                modifier = Modifier.animateItemPlacement(),
                            )
                        }
                        item(key = "fab_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CategoryDialog(
            category = null,
            frameworkBuckets = state.activeFrameworkBuckets,
            activeFrameworkId = state.activeFrameworkId,
            initialBucketId = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, type, budget, bucketId -> viewModel.addCategory(name, type, budget, bucketId) },
        )
    }
    editingCategory?.let { cat ->
        CategoryDialog(
            category = cat,
            frameworkBuckets = state.activeFrameworkBuckets,
            activeFrameworkId = state.activeFrameworkId,
            initialBucketId = state.bucketByCategoryId[cat.id]?.id,
            onDismiss = { editingCategory = null },
            onSave = { name, type, budget, bucketId -> viewModel.updateCategory(cat.id, name, type, budget, bucketId) },
        )
    }
    deletingCategory?.let { cat ->
        ConfirmDeleteDialog(
            message = "Delete '${cat.name}'? Existing transactions keep their history but lose this category.",
            onConfirm = { viewModel.deleteCategory(cat.id) },
            onDismiss = { deletingCategory = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryRow(
    category: Category,
    spent: Double,
    bucket: FrameworkBucket?,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(category.id, category.name)
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            category.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        if (bucket != null) {
                            val pillColor = parseHexColor(bucket.colorHex, MaterialTheme.colorScheme.primary)
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = pillColor.copy(alpha = 0.14f),
                                modifier = Modifier.align(Alignment.CenterVertically),
                            ) {
                                Text(
                                    text = bucket.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    val budgetText = category.monthlyBudget?.let { "$currencySymbol${formatMoney(it, 0)}/mo" } ?: "No budget"
                    Text(budgetText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = soundClick { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
            val budget = category.monthlyBudget
            if (category.type == "expense" && budget != null && budget > 0) {
                val pct = (spent / budget).coerceIn(0.0, 1.0)
                LinearProgressIndicator(
                    progress = { pct.toFloat() },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    color = if (pct >= 1.0) ExpenseRed else MaterialTheme.colorScheme.primary,
                )
                Text(
                    "Spent $currencySymbol${formatMoney(spent, 0)} this month",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
