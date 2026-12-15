package com.moneymanagement.app.ui.transactions

import android.widget.Toast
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditScore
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.TimeRangePreset
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.ui.cards.ConvertToEmiSheet
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.AppDatePickerField
import com.moneymanagement.app.ui.common.BadgedSmsIconButton
import com.moneymanagement.app.ui.common.CategoryAvatar
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.InfoHelpDialog
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.ListScreenSkeleton
import com.moneymanagement.app.ui.common.PeakConfirmationBanner
import com.moneymanagement.app.ui.common.TransactionTypeAvatar
import com.moneymanagement.app.ui.common.TransactionsLedgerIllustration
import com.moneymanagement.app.ui.common.amountColor
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.formatMoneyWithSymbol
import com.moneymanagement.app.ui.common.joinDisplayParts
import com.moneymanagement.app.ui.common.labelRes
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedTagName
import com.moneymanagement.app.ui.common.localizedTransactionItemDate
import com.moneymanagement.app.ui.common.localizedTransactionSourceLabel
import com.moneymanagement.app.ui.common.relativeDateLabel
import com.moneymanagement.app.ui.common.signedAmountText
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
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
    val context = LocalContext.current
    LocalConfiguration.current
    val viewModel: TransactionsViewModel = viewModel(factory = GenericViewModelFactory { TransactionsViewModel(repository) })
    androidx.compose.runtime.LaunchedEffect(context) {
        viewModel.attachLocalizedContext(context)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingSmsCount by repository.pendingSmsCount.collectAsStateWithLifecycle(initialValue = 0)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingTxnId by rememberSaveable { mutableStateOf<Long?>(null) }
    var convertingToEmiTxn by remember { mutableStateOf<TransactionRow?>(null) }
    var deletingTxn by remember { mutableStateOf<TransactionRow?>(null) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showTransactionsHelpDialog by rememberSaveable { mutableStateOf(false) }
    var peakBanner by remember { mutableStateOf<Pair<String, String?>?>(null) }
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    val options = state.filterOptions
    val searchInput by viewModel.searchQueryInput.collectAsStateWithLifecycle()
    val localeTag by AppSettings.appLanguage.collectAsStateWithLifecycle()
    val grouped = remember(state.transactions, options.isAmountSorted, localeTag) {
        if (options.isAmountSorted) emptyMap() else state.transactions.groupBy { relativeDateLabel(it.txn.txnDate, context) }
    }

    val deletedMsg = stringResource(R.string.txns_deleted_snackbar)
    val undoLabel = stringResource(R.string.txns_undo)
    val handleSwipeDelete: (TransactionRow) -> Unit = { itemToDelete ->
        viewModel.deleteTransaction(itemToDelete.txn.id)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = deletedMsg,
                actionLabel = undoLabel,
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
                    tags = itemToDelete.txn.tags,
                )
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.txns_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    IconButton(onClick = soundClick { showSearchBar = !showSearchBar }) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.txns_search_cd),
                            tint = if (showSearchBar || searchInput.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                    IconButton(onClick = soundClick { showFilterSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (options.sheetFilterCount > 0) {
                                    Badge { Text("${options.sheetFilterCount}") }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = stringResource(R.string.txns_filter_sort_cd),
                                tint = if (options.sheetFilterCount > 0) {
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
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.help_txns_cd),
                        onClick = { showTransactionsHelpDialog = true },
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = soundClick { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.txns_add_cta), fontWeight = FontWeight.SemiBold) },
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
                AnimatedVisibility(visible = showSearchBar || searchInput.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text(stringResource(R.string.txns_search_placeholder)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchInput.isNotEmpty()) {
                                IconButton(onClick = soundClick { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.common_clear_search))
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

                // Primary Type & Tag Filter Chips Bar (Secondary filters live in TopAppBar Filter Sheet)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TRANSACTION_FILTERS.forEach { name ->
                            val filterLabel = when (name) {
                                "Income" -> stringResource(R.string.type_income)
                                "Expense" -> stringResource(R.string.type_expense)
                                else -> stringResource(R.string.type_all)
                            }
                            FilterChip(
                                selected = state.filter == name,
                                onClick = soundClick { viewModel.setFilter(name) },
                                label = {
                                    Text(
                                        filterLabel,
                                        fontWeight = if (state.filter == name) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                        // Choice Overload: 1-tap quick preset chips for the most common narrows
                        val isThisMonth = options.timeRangePreset == TimeRangePreset.THIS_MONTH
                        FilterChip(
                            selected = isThisMonth,
                            onClick = soundClick {
                                viewModel.setTimeRangePreset(
                                    if (isThisMonth) TimeRangePreset.ALL_TIME else TimeRangePreset.THIS_MONTH
                                )
                            },
                            label = { Text(stringResource(R.string.txns_quick_this_month)) },
                        )
                        if (state.creditCards.isNotEmpty()) {
                            val isCardsTag = options.tagFilter.equals(Transaction.TAG_CREDIT_CARD, ignoreCase = true)
                            FilterChip(
                                selected = isCardsTag,
                                onClick = soundClick {
                                    viewModel.setTagFilter(if (isCardsTag) null else Transaction.TAG_CREDIT_CARD)
                                },
                                label = { Text(stringResource(R.string.txns_quick_cards)) },
                            )
                        }
                    }

                    if (options.hasAnyActiveFilter) {
                        TextButton(
                            onClick = soundClick {
                                showSearchBar = false
                                viewModel.resetFilters()
                            },
                        ) {
                            Text(stringResource(R.string.common_reset))
                        }
                    }
                }

                // Active secondary filter indicators (dismissible in 1 tap when applied from Filter Sheet)
                AnimatedVisibility(visible = options.sheetFilterCount > 0) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (options.timeRangePreset != TimeRangePreset.ALL_TIME) {
                            val dateLabel = if (options.timeRangePreset == TimeRangePreset.CUSTOM) {
                                val s = options.customStartDate
                                val e = options.customEndDate
                                if (s != null && e != null) "$s – $e" else stringResource(R.string.txns_custom_label)
                            } else {
                                stringResource(options.timeRangePreset.labelRes)
                            }
                            ActiveFilterChip(
                                label = dateLabel,
                                onClear = { viewModel.setTimeRangePreset(TimeRangePreset.ALL_TIME) },
                            )
                        }
                        state.categories.find { it.id == options.categoryId }?.let { cat ->
                            ActiveFilterChip(
                                label = localizedCategoryName(cat.name),
                                onClear = { viewModel.setCategoryFilter(null) },
                            )
                        }
                        val selectedSourceLabel = state.accounts.find { it.id == options.accountId }?.let { localizedAccountName(it.name) }
                            ?: state.creditCards.find { it.id == options.creditCardId }?.let { stringResource(R.string.common_card_suffix, it.cardName) }
                        if (selectedSourceLabel != null) {
                            ActiveFilterChip(
                                label = selectedSourceLabel,
                                onClear = {
                                    viewModel.setAccountFilter(null)
                                    viewModel.setCreditCardFilter(null)
                                },
                            )
                        }
                        if (options.sortOption != TransactionSortOption.DATE_DESC) {
                            ActiveFilterChip(
                                label = stringResource(options.sortOption.labelRes),
                                onClear = { viewModel.setSortOption(TransactionSortOption.DATE_DESC) },
                            )
                        }
                        options.tagFilter?.let { tag ->
                            ActiveFilterChip(
                                label = localizedTagName(tag),
                                onClear = { viewModel.setTagFilter(null) },
                            )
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
                            title = stringResource(R.string.txns_empty_filtered_title),
                            subtitle = stringResource(R.string.txns_empty_filtered_subtitle),
                            actionLabel = stringResource(R.string.txns_clear_filters),
                            onAction = {
                                showSearchBar = false
                                viewModel.resetFilters()
                            },
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        EmptyState(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            title = stringResource(R.string.txns_empty_title),
                            subtitle = stringResource(R.string.txns_empty_subtitle),
                            actionLabel = stringResource(R.string.txns_add_btn_lower),
                            onAction = { showAddDialog = true },
                            illustration = { TransactionsLedgerIllustration() },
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
                                    onEdit = { editingTxnId = row.txn.id },
                                    onDelete = { deletingTxn = row },
                                    onConvertToEmi = if (row.txn.type == "expense" && row.txn.creditCardId != null) {
                                        {
                                            if (entitlement.hasProAccess) {
                                                convertingToEmiTxn = row
                                            } else {
                                                launchPaywall(ProFeatureHighlight.RECURRING)
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    onSwipeDelete = { handleSwipeDelete(row) },
                                    modifier = Modifier.animateItem(),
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
                                        onEdit = { editingTxnId = row.txn.id },
                                        onDelete = { deletingTxn = row },
                                        onConvertToEmi = if (row.txn.type == "expense" && row.txn.creditCardId != null) {
                                            {
                                                if (entitlement.hasProAccess) {
                                                    convertingToEmiTxn = row
                                                } else {
                                                    launchPaywall(ProFeatureHighlight.RECURRING)
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                        onSwipeDelete = { handleSwipeDelete(row) },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                        }
                        // Bottom padding for FAB
                        item(key = "fab_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
            PeakConfirmationBanner(
                visible = peakBanner != null,
                title = peakBanner?.first.orEmpty(),
                detail = peakBanner?.second,
                onDismiss = { peakBanner = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }

    if (showFilterSheet) {
        TransactionFilterSheet(
            initialOptions = options,
            accounts = state.accounts,
            categories = state.categories,
            creditCards = state.creditCards,
            availableTags = state.availableTags,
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
            availableTags = state.availableTags,
            recurringTransactions = state.recurringTransactions,
            recentCategoryIds = state.recentCategoryIds,
            onDismiss = { showAddDialog = false },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags ->
                viewModel.addTransaction(accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags, notifyContext = context)
                val sts = state.frameworkSnapshot?.safeToSpend
                val detail = if (sts != null && sts.effectiveMonthlyIncome > 0.0 && type == "expense") {
                    val remaining = (sts.effectiveMonthlySafeToSpend - amount).coerceAtLeast(0.0)
                    val dailyLeft = remaining / sts.daysRemainingInMonth.coerceAtLeast(1)
                    context.getString(R.string.peak_txn_saved_safe_sub, currencySymbol, formatMoney(dailyLeft, 0))
                } else {
                    null
                }
                peakBanner = context.getString(R.string.peak_txn_saved_title) to detail
                AppSettings.incrementTransactionCountForReview()
            },
            onSaveRecurring = { draft ->
                viewModel.addRecurringSchedule(draft, notifyContext = context)
            },
        )
    }
    val editingTxn = remember(editingTxnId, state.transactions) {
        editingTxnId?.let { id -> state.transactions.find { it.txn.id == id } }
    }
    editingTxn?.let { row ->
        TransactionDialog(
            accounts = state.accounts,
            categories = state.categories,
            creditCards = state.creditCards,
            initial = row,
            frameworkSnapshot = state.frameworkSnapshot,
            availableTags = state.availableTags,
            recurringTransactions = state.recurringTransactions,
            recentCategoryIds = state.recentCategoryIds,
            onDismiss = { editingTxnId = null },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags ->
                viewModel.updateTransaction(row.txn.id, accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags, notifyContext = context)
            },
        )
    }
    convertingToEmiTxn?.let { row ->
        val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
        ConvertToEmiSheet(
            row = row,
            currencySymbol = currencySymbol,
            onDismiss = { convertingToEmiTxn = null },
            onConvert = { cardId, categoryId, monthly, tenure, principal, apr, firstDueDate, title, autoApply, blocksLimit ->
                viewModel.convertTransactionToEmi(
                    transactionId = row.txn.id,
                    creditCardId = cardId,
                    categoryId = categoryId,
                    monthlyAmount = monthly,
                    totalInstallments = tenure,
                    principalAmount = principal,
                    interestRateApr = apr,
                    firstDueDate = firstDueDate,
                    note = title,
                    autoApply = autoApply,
                    blocksCardLimit = blocksLimit,
                    notifyContext = context,
                )
                Toast.makeText(
                    context,
                    context.getString(R.string.emi_converted_toast, tenure),
                    Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }
    deletingTxn?.let { row ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.txns_delete_title),
            message = stringResource(R.string.txns_delete_message),
            confirmLabel = stringResource(R.string.txns_delete_confirm),
            onConfirm = { viewModel.deleteTransaction(row.txn.id) },
            onDismiss = { deletingTxn = null },
        )
    }
    if (showTransactionsHelpDialog) {
        InfoHelpDialog(
            title = stringResource(R.string.tip_txns_title),
            message = stringResource(R.string.tip_txns_body),
            onDismiss = { showTransactionsHelpDialog = false },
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
                text = stringResource(R.string.txns_showing_count, shownCount, totalCount),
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

@Composable
private fun ActiveFilterChip(
    label: String,
    onClear: () -> Unit,
) {
    FilterChip(
        selected = true,
        onClick = soundClick(onClear),
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Filled.Clear,
                contentDescription = stringResource(R.string.txns_clear_filter_cd, label),
                modifier = Modifier.size(14.dp),
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransactionItem(
    row: TransactionRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConvertToEmi: (() -> Unit)? = null,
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
                    contentDescription = stringResource(R.string.action_delete),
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
            onConvertToEmi = onConvertToEmi,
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
    availableTags: List<String>,
    onApply: (TransactionFilterOptions) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(initialOptions) { mutableStateOf(initialOptions) }
    var categoryQuery by remember { mutableStateOf("") }
    val today = remember { LocalDate.now() }
    val startLocalDate = remember(draft.customStartDate) {
        draft.customStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today.minusDays(30)
    }
    val endLocalDate = remember(draft.customEndDate) {
        draft.customEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    }
    val sheetCategories = remember(categories, draft.typeFilter, categoryQuery) {
        val typed = if (draft.typeFilter == "All") {
            categories
        } else {
            categories.filter { it.type.equals(draft.typeFilter, ignoreCase = true) }
        }
        val q = categoryQuery.trim()
        if (q.isEmpty()) typed else typed.filter { it.name.contains(q, ignoreCase = true) }
    }

    EditSheet(onDismiss = onDismiss, title = stringResource(R.string.txns_filter_sheet_title)) {
        // 1. Date Range
        Text(stringResource(R.string.txns_filter_date_range), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                    label = { Text(stringResource(preset.labelRes)) },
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
                    label = stringResource(R.string.common_from),
                    value = startLocalDate,
                    onChange = { date -> updateRange(date.toString(), endLocalDate.toString()) },
                    modifier = Modifier.weight(1f),
                )
                AppDatePickerField(
                    label = stringResource(R.string.common_to),
                    value = endLocalDate,
                    onChange = { date -> updateRange(startLocalDate.toString(), date.toString()) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 2. Tags (Choice Overload categorization filter)
        if (availableTags.isNotEmpty()) {
            Text(stringResource(R.string.txns_filter_tags), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = draft.tagFilter == null,
                    onClick = soundClick { draft = draft.copy(tagFilter = null) },
                    label = { Text(stringResource(R.string.txns_filter_all_tags)) },
                )
                availableTags.forEach { tag ->
                    FilterChip(
                        selected = draft.tagFilter.equals(tag, ignoreCase = true),
                        onClick = soundClick {
                            draft = draft.copy(
                                tagFilter = if (draft.tagFilter.equals(tag, ignoreCase = true)) null else tag
                            )
                        },
                        label = { Text(localizedTagName(tag)) },
                    )
                }
            }
        }

        // 3. Category
        Text(stringResource(R.string.txns_filter_category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (categories.size > 8) {
            OutlinedTextField(
                value = categoryQuery,
                onValueChange = { categoryQuery = it },
                placeholder = { Text(stringResource(R.string.txn_category_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = draft.categoryId == null,
                onClick = soundClick { draft = draft.copy(categoryId = null) },
                label = { Text(stringResource(R.string.txns_filter_all_categories)) },
            )
            sheetCategories.forEach { cat ->
                FilterChip(
                    selected = draft.categoryId == cat.id,
                    onClick = soundClick { draft = draft.copy(categoryId = cat.id) },
                    label = { Text(localizedCategoryName(cat.name)) },
                )
            }
        }

        // 4. Account / Credit Card
        Text(stringResource(R.string.txns_filter_account_card), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = draft.accountId == null && draft.creditCardId == null,
                onClick = soundClick { draft = draft.copy(accountId = null, creditCardId = null) },
                label = { Text(stringResource(R.string.type_all)) },
            )
            accounts.forEach { acc ->
                FilterChip(
                    selected = draft.accountId == acc.id,
                    onClick = soundClick { draft = draft.copy(accountId = acc.id, creditCardId = null) },
                    label = { Text(localizedAccountName(acc.name)) },
                )
            }
            creditCards.forEach { card ->
                FilterChip(
                    selected = draft.creditCardId == card.id,
                    onClick = soundClick { draft = draft.copy(creditCardId = card.id, accountId = null) },
                    label = { Text(stringResource(R.string.common_card_suffix, card.cardName)) },
                )
            }
        }

        // 5. Sort By
        Text(stringResource(R.string.txns_filter_sort_by), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TransactionSortOption.entries.forEach { sortOpt ->
                FilterChip(
                    selected = draft.sortOption == sortOpt,
                    onClick = soundClick { draft = draft.copy(sortOption = sortOpt) },
                    label = { Text(stringResource(sortOpt.labelRes)) },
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
                Text(stringResource(R.string.txns_filter_reset_all))
            }
            Button(
                onClick = soundClick { onApply(draft) },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.txns_filter_apply), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TransactionCard(
    row: TransactionRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConvertToEmi: (() -> Unit)? = null,
) {
    val txn = row.txn
    var menuOpen by remember { mutableStateOf(false) }
    val catLabel = row.categoryName?.let { localizedCategoryName(it) } ?: stringResource(R.string.common_uncategorized)
    val sourceLabel = localizedTransactionSourceLabel(row)
    val subtitle = if (txn.type.equals(Transaction.TYPE_CARD_PAYMENT, ignoreCase = true)) {
        sourceLabel ?: catLabel
    } else {
        joinDisplayParts(sourceLabel, catLabel)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left accent border clipped by Card shape
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (row.categoryName != null && txn.type != Transaction.TYPE_CARD_PAYMENT && txn.type != "transfer") {
                    CategoryAvatar(
                        id = txn.categoryId ?: 0L,
                        name = catLabel,
                        canonicalName = row.categoryName,
                    )
                } else {
                    TransactionTypeAvatar(txn.type)
                }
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            localizedTransactionItemDate(txn.txnDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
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
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                Text(
                    signedAmountText(txn.type, txn.amount),
                    color = amountColor(txn.type),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
                Box {
                    IconButton(onClick = soundClick { menuOpen = true }) {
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
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}
