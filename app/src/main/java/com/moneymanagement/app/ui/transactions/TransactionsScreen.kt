package com.moneymanagement.app.ui.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.TimeRangePreset
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.AppDatePickerField
import com.moneymanagement.app.ui.common.BadgedSmsIconButton
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.ListScreenSkeleton
import com.moneymanagement.app.ui.common.TransactionTypeAvatar
import com.moneymanagement.app.ui.common.amountColor
import com.moneymanagement.app.ui.common.formatMoneyWithSymbol
import com.moneymanagement.app.ui.common.formatTransactionItemDate
import com.moneymanagement.app.ui.common.relativeDateLabel
import com.moneymanagement.app.ui.common.signedAmountText
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.TransferBlue
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(
    repository: MoneyRepository,
    onNavigateToSms: (() -> Unit)? = null,
) {
    val viewModel: TransactionsViewModel = viewModel(factory = GenericViewModelFactory { TransactionsViewModel(repository) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingSmsCount by repository.pendingSmsCount.collectAsStateWithLifecycle(initialValue = 0)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTxn by remember { mutableStateOf<TransactionRow?>(null) }
    var deletingTxn by remember { mutableStateOf<TransactionRow?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showDateMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showSourceMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val options = state.filterOptions
    val visibleCategories = remember(state.categories, options.typeFilter) {
        if (options.typeFilter == "All") {
            state.categories
        } else {
            state.categories.filter { it.type.equals(options.typeFilter, ignoreCase = true) }
        }
    }
    val grouped = remember(state.transactions, options.isAmountSorted) {
        if (options.isAmountSorted) emptyMap() else state.transactions.groupBy { relativeDateLabel(it.txn.txnDate) }
    }

    val handleSwipeDelete: (TransactionRow) -> Unit = { itemToDelete ->
        viewModel.deleteTransaction(itemToDelete.txn.id)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Transaction deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.addTransaction(
                    accountId = itemToDelete.txn.accountId,
                    type = itemToDelete.txn.type,
                    amount = itemToDelete.txn.amount,
                    txnDate = itemToDelete.txn.txnDate,
                    categoryId = itemToDelete.txn.categoryId,
                    toAccountId = itemToDelete.txn.toAccountId,
                    creditCardId = itemToDelete.txn.creditCardId,
                    note = itemToDelete.txn.note ?: "",
                )
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Transactions",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    IconButton(onClick = soundClick { showSearchBar = !showSearchBar }) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search transactions",
                            tint = if (showSearchBar || options.searchQuery.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                    IconButton(onClick = soundClick { showFilterSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (options.activeOptionCount > 0) {
                                    Badge { Text("${options.activeOptionCount}") }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Filter options",
                                tint = if (options.hasAnyActiveFilter) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                    if (onNavigateToSms != null) {
                        BadgedSmsIconButton(
                            count = pendingSmsCount,
                            onClick = onNavigateToSms,
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = soundClick { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add Transaction", fontWeight = FontWeight.SemiBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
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
                AnimatedVisibility(visible = showSearchBar || options.searchQuery.isNotEmpty()) {
                    OutlinedTextField(
                        value = options.searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Search notes, category, account, card, amount...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (options.searchQuery.isNotEmpty()) {
                                IconButton(onClick = soundClick { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }

                // Filter Chips Bar (Type + Quick Option Filters)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TRANSACTION_FILTERS.forEach { name ->
                        FilterChip(
                            selected = state.filter == name,
                            onClick = soundClick { viewModel.setFilter(name) },
                            label = {
                                Text(
                                    name,
                                    fontWeight = if (state.filter == name) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }

                    // All Filters Sheet Chip
                    FilterChip(
                        selected = options.activeOptionCount > 0,
                        onClick = soundClick { showFilterSheet = true },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                if (options.activeOptionCount > 0) "Filters (${options.activeOptionCount})" else "Filters",
                                fontWeight = if (options.activeOptionCount > 0) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                    )

                    // Date Range Quick Dropdown Chip
                    Box {
                        val dateLabel = when (options.timeRangePreset) {
                            TimeRangePreset.ALL_TIME -> "All Time"
                            TimeRangePreset.CUSTOM -> {
                                val s = options.customStartDate
                                val e = options.customEndDate
                                if (s != null && e != null) "$s – $e" else "Custom"
                            }
                            else -> options.timeRangePreset.displayName
                        }
                        FilterChip(
                            selected = options.timeRangePreset != TimeRangePreset.ALL_TIME,
                            onClick = soundClick { showDateMenu = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.DateRange,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(dateLabel) },
                        )
                        DropdownMenu(
                            expanded = showDateMenu,
                            onDismissRequest = { showDateMenu = false },
                        ) {
                            TimeRangePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.displayName) },
                                    onClick = soundClick {
                                        showDateMenu = false
                                        if (preset == TimeRangePreset.CUSTOM) {
                                            showFilterSheet = true
                                        } else {
                                            viewModel.setTimeRangePreset(preset)
                                        }
                                    },
                                )
                            }
                        }
                    }

                    // Category Quick Dropdown Chip
                    Box {
                        val selectedCategory = state.categories.find { it.id == options.categoryId }
                        FilterChip(
                            selected = selectedCategory != null,
                            onClick = soundClick { showCategoryMenu = true },
                            label = { Text(selectedCategory?.name ?: "Category") },
                        )
                        DropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Categories") },
                                onClick = soundClick {
                                    viewModel.setCategoryFilter(null)
                                    showCategoryMenu = false
                                },
                            )
                            visibleCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = soundClick {
                                        viewModel.setCategoryFilter(cat.id)
                                        showCategoryMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Account / Credit Card Quick Dropdown Chip
                    Box {
                        val selectedAccount = state.accounts.find { it.id == options.accountId }
                        val selectedCard = state.creditCards.find { it.id == options.creditCardId }
                        val sourceLabel = selectedAccount?.name ?: selectedCard?.cardName ?: "Account / Card"
                        FilterChip(
                            selected = selectedAccount != null || selectedCard != null,
                            onClick = soundClick { showSourceMenu = true },
                            label = { Text(sourceLabel) },
                        )
                        DropdownMenu(
                            expanded = showSourceMenu,
                            onDismissRequest = { showSourceMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Accounts & Cards") },
                                onClick = soundClick {
                                    viewModel.setAccountFilter(null)
                                    viewModel.setCreditCardFilter(null)
                                    showSourceMenu = false
                                },
                            )
                            if (state.accounts.isNotEmpty()) {
                                HorizontalDivider()
                                state.accounts.forEach { acc ->
                                    DropdownMenuItem(
                                        text = { Text(acc.name) },
                                        onClick = soundClick {
                                            viewModel.setAccountFilter(acc.id)
                                            showSourceMenu = false
                                        },
                                    )
                                }
                            }
                            if (state.creditCards.isNotEmpty()) {
                                HorizontalDivider()
                                state.creditCards.forEach { card ->
                                    DropdownMenuItem(
                                        text = { Text("${card.cardName} (Card)") },
                                        onClick = soundClick {
                                            viewModel.setCreditCardFilter(card.id)
                                            showSourceMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Sort Quick Dropdown Chip
                    Box {
                        FilterChip(
                            selected = options.sortOption != TransactionSortOption.DATE_DESC,
                            onClick = soundClick { showSortMenu = true },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    if (options.sortOption == TransactionSortOption.DATE_DESC) "Sort" else options.sortOption.label
                                )
                            },
                        )
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                        ) {
                            TransactionSortOption.entries.forEach { sortOpt ->
                                DropdownMenuItem(
                                    text = { Text(sortOpt.label) },
                                    onClick = soundClick {
                                        viewModel.setSortOption(sortOpt)
                                        showSortMenu = false
                                    },
                                )
                            }
                        }
                    }

                    if (options.hasAnyActiveFilter) {
                        TextButton(
                            onClick = soundClick {
                                showSearchBar = false
                                viewModel.resetFilters()
                            },
                        ) {
                            Text("Reset")
                        }
                    }
                }

                // Active Filter Summary Strip
                if (options.hasAnyActiveFilter && state.transactions.isNotEmpty()) {
                    FilterSummaryStrip(
                        shownCount = state.transactions.size,
                        totalCount = state.totalCount,
                        filteredIncome = state.filteredIncome,
                        filteredExpense = state.filteredExpense,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }

                if (state.isLoading) {
                    ListScreenSkeleton(modifier = Modifier.padding(top = 8.dp))
                } else if (state.transactions.isEmpty()) {
                    if (state.totalCount > 0) {
                        EmptyState(
                            icon = Icons.Filled.Tune,
                            title = "No matching transactions",
                            subtitle = "Try adjusting or clearing your filter options.",
                            actionLabel = "Clear filters",
                            onAction = {
                                showSearchBar = false
                                viewModel.resetFilters()
                            },
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        EmptyState(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            title = "No transactions yet",
                            subtitle = "Record an expense, income, or transfer in seconds.",
                            actionLabel = "Add transaction",
                            onAction = { showAddDialog = true },
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (options.isAmountSorted) {
                            items(state.transactions, key = { "txn-${it.txn.id}" }) { row ->
                                SwipeableTransactionItem(
                                    row = row,
                                    onEdit = { editingTxn = row },
                                    onDelete = { deletingTxn = row },
                                    onSwipeDelete = { handleSwipeDelete(row) },
                                    modifier = Modifier.animateItemPlacement(),
                                )
                            }
                        } else {
                            grouped.forEach { (label, rows) ->
                                item(key = "header-$label") {
                                    Surface(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                items(rows, key = { "txn-${it.txn.id}" }) { row ->
                                    SwipeableTransactionItem(
                                        row = row,
                                        onEdit = { editingTxn = row },
                                        onDelete = { deletingTxn = row },
                                        onSwipeDelete = { handleSwipeDelete(row) },
                                        modifier = Modifier.animateItemPlacement(),
                                    )
                                }
                            }
                        }
                        // Bottom padding for FAB
                        item(key = "fab_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        TransactionFilterSheet(
            initialOptions = options,
            accounts = state.accounts,
            categories = state.categories,
            creditCards = state.creditCards,
            onApply = { updated ->
                viewModel.applyFilterOptions(updated)
                showFilterSheet = false
            },
            onReset = {
                showSearchBar = false
                viewModel.resetFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    if (showAddDialog) {
        TransactionDialog(
            accounts = state.accounts,
            categories = state.categories,
            creditCards = state.creditCards,
            initial = null,
            frameworkSnapshot = state.frameworkSnapshot,
            onDismiss = { showAddDialog = false },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note ->
                viewModel.addTransaction(accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note)
                AppSettings.incrementTransactionCountForReview()
            },
        )
    }
    editingTxn?.let { row ->
        TransactionDialog(
            accounts = state.accounts,
            categories = state.categories,
            creditCards = state.creditCards,
            initial = row,
            frameworkSnapshot = state.frameworkSnapshot,
            onDismiss = { editingTxn = null },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note ->
                viewModel.updateTransaction(row.txn.id, accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note)
            },
        )
    }
    deletingTxn?.let { row ->
        ConfirmDeleteDialog(
            title = "Delete Transaction?",
            message = "Delete this transaction from your ledger?",
            confirmLabel = "Delete Transaction",
            onConfirm = { viewModel.deleteTransaction(row.txn.id) },
            onDismiss = { deletingTxn = null },
        )
    }
}

@Composable
private fun FilterSummaryStrip(
    shownCount: Int,
    totalCount: Int,
    filteredIncome: Double,
    filteredExpense: Double,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Showing $shownCount of $totalCount",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (filteredIncome > 0.0) {
                    Text(
                        text = "+${formatMoneyWithSymbol(filteredIncome, 0)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IncomeGreen,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (filteredExpense > 0.0) {
                    Text(
                        text = "-${formatMoneyWithSymbol(filteredExpense, 0)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ExpenseRed,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransactionItem(
    row: TransactionRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSwipeDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { dismissValue ->
            if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                onSwipeDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        modifier = modifier,
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val color by animateColorAsState(
                when (dismissState.targetValue) {
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                    else -> Color.Transparent
                },
                animationSpec = tween(200),
                label = "swipe_color",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color, shape = MaterialTheme.shapes.large)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        TransactionCard(
            row = row,
            onEdit = onEdit,
            onDelete = onDelete,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionFilterSheet(
    initialOptions: TransactionFilterOptions,
    accounts: List<Account>,
    categories: List<Category>,
    creditCards: List<CreditCard>,
    onApply: (TransactionFilterOptions) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(initialOptions) { mutableStateOf(initialOptions) }
    val today = remember { LocalDate.now() }
    val startLocalDate = remember(draft.customStartDate) {
        draft.customStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today.minusDays(30)
    }
    val endLocalDate = remember(draft.customEndDate) {
        draft.customEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    }
    val sheetCategories = remember(categories, draft.typeFilter) {
        if (draft.typeFilter == "All") {
            categories
        } else {
            categories.filter { it.type.equals(draft.typeFilter, ignoreCase = true) }
        }
    }

    EditSheet(onDismiss = onDismiss, title = "Filter & Sort Transactions") {
        // 1. Transaction Type
        Text("Type", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TRANSACTION_FILTERS.forEach { name ->
                FilterChip(
                    selected = draft.typeFilter == name,
                    onClick = soundClick {
                        val selectedCat = categories.find { it.id == draft.categoryId }
                        val compatibleCatId = if (
                            name != "All" &&
                            selectedCat != null &&
                            !selectedCat.type.equals(name, ignoreCase = true)
                        ) {
                            null
                        } else {
                            draft.categoryId
                        }
                        draft = draft.copy(typeFilter = name, categoryId = compatibleCatId)
                    },
                    label = { Text(name) },
                )
            }
        }

        // 2. Date Range
        Text("Date Range", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TimeRangePreset.entries.forEach { preset ->
                FilterChip(
                    selected = draft.timeRangePreset == preset,
                    onClick = soundClick {
                        draft = if (preset == TimeRangePreset.CUSTOM && draft.customStartDate == null && draft.customEndDate == null) {
                            draft.copy(
                                timeRangePreset = preset,
                                customStartDate = startLocalDate.toString(),
                                customEndDate = endLocalDate.toString(),
                            )
                        } else {
                            draft.copy(timeRangePreset = preset)
                        }
                    },
                    label = { Text(preset.displayName) },
                )
            }
        }

        if (draft.timeRangePreset == TimeRangePreset.CUSTOM) {
            val updateRange: (String, String) -> Unit = { s, e ->
                val ordered = if (s <= e) s to e else e to s
                draft = draft.copy(customStartDate = ordered.first, customEndDate = ordered.second)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppDatePickerField(
                    label = "From",
                    value = startLocalDate,
                    onChange = { date -> updateRange(date.toString(), endLocalDate.toString()) },
                    modifier = Modifier.weight(1f),
                )
                AppDatePickerField(
                    label = "To",
                    value = endLocalDate,
                    onChange = { date -> updateRange(startLocalDate.toString(), date.toString()) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3. Category
        Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = draft.categoryId == null,
                onClick = soundClick { draft = draft.copy(categoryId = null) },
                label = { Text("All Categories") },
            )
            sheetCategories.forEach { cat ->
                FilterChip(
                    selected = draft.categoryId == cat.id,
                    onClick = soundClick { draft = draft.copy(categoryId = cat.id) },
                    label = { Text(cat.name) },
                )
            }
        }

        // 4. Account / Credit Card
        Text("Account & Card", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = draft.accountId == null && draft.creditCardId == null,
                onClick = soundClick { draft = draft.copy(accountId = null, creditCardId = null) },
                label = { Text("All") },
            )
            accounts.forEach { acc ->
                FilterChip(
                    selected = draft.accountId == acc.id,
                    onClick = soundClick { draft = draft.copy(accountId = acc.id, creditCardId = null) },
                    label = { Text(acc.name) },
                )
            }
            creditCards.forEach { card ->
                FilterChip(
                    selected = draft.creditCardId == card.id,
                    onClick = soundClick { draft = draft.copy(creditCardId = card.id, accountId = null) },
                    label = { Text("${card.cardName} (Card)") },
                )
            }
        }

        // 5. Sort By
        Text("Sort By", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TransactionSortOption.entries.forEach { sortOpt ->
                FilterChip(
                    selected = draft.sortOption == sortOpt,
                    onClick = soundClick { draft = draft.copy(sortOption = sortOpt) },
                    label = { Text(sortOpt.label) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = soundClick(onReset),
                modifier = Modifier.weight(1f),
            ) {
                Text("Reset All")
            }
            Button(
                onClick = soundClick { onApply(draft) },
                modifier = Modifier.weight(1f),
            ) {
                Text("Apply Filters", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TransactionCard(row: TransactionRow, onEdit: () -> Unit, onDelete: () -> Unit) {
    val txn = row.txn
    var menuOpen by remember { mutableStateOf(false) }
    // Build subtitle: credit card name, or account · category
    val subtitle = when {
        row.creditCardName != null -> "${row.creditCardName} · ${row.categoryName ?: "Uncategorized"}"
        else -> "${row.accountName ?: ""} · ${row.categoryName ?: "Uncategorized"}"
    }
    val accentColor = when (txn.type) {
        "income" -> IncomeGreen
        "expense" -> ExpenseRed
        else -> TransferBlue
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Left accent border clipped by Card shape
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(72.dp)
                    .background(accentColor),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransactionTypeAvatar(txn.type)
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    val note = txn.note ?: ""
                    if (note.isNotBlank()) {
                        Text(
                            note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        formatTransactionItemDate(txn.txnDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                Text(
                    signedAmountText(txn.type, txn.amount),
                    color = amountColor(txn.type),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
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
        }
    }
}
