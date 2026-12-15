package com.moneymanagement.app.ui.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.CategoryTotal
import com.moneymanagement.app.data.FrameworkPeriodMix
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.PeriodMetrics
import com.moneymanagement.app.data.SmartInsight
import com.moneymanagement.app.data.TimeRangePreset
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProChipBadge
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProPausedBanner
import com.moneymanagement.app.ui.common.CategoryAvatar
import com.moneymanagement.app.ui.common.DashboardSkeleton
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.InfoHelpDialog
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.SectionHeader
import com.moneymanagement.app.ui.common.TransactionTypeAvatar
import com.moneymanagement.app.ui.common.amountColor
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.joinDisplayParts
import com.moneymanagement.app.ui.common.labelRes
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedBucketName
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedFrameworkName
import com.moneymanagement.app.ui.common.localizedRelativeDateLabel
import com.moneymanagement.app.ui.common.localizedTransactionItemDate
import com.moneymanagement.app.ui.common.localizedTransactionSourceLabel
import com.moneymanagement.app.ui.common.localizedTransactionType
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.signedAmountText
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ReportsScreen(
    repository: MoneyRepository,
    onNavigateToFramework: (() -> Unit)? = null,
    onOpenWrapped: (year: Int, month: Int) -> Unit = { _, _ -> },
) {
    val viewModel: ReportsViewModel = viewModel(factory = GenericViewModelFactory { ReportsViewModel(repository) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val searchInput by viewModel.searchQueryInput.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    val totalFilteredExpense = remember(state.filteredTransactions) {
        state.filteredTransactions.filter { it.txn.type == "expense" }.sumOf { it.txn.amount }
    }

    LaunchedEffect(entitlement.hasProAccess) {
        if (!entitlement.hasProAccess && state.timeRangePreset != TimeRangePreset.THIS_MONTH) {
            viewModel.setTimeRangePreset(TimeRangePreset.THIS_MONTH)
        }
    }

    var drilldownCategory by remember { mutableStateOf<String?>(null) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showSearchRow by remember { mutableStateOf(false) }
    var showReportsHelpDialog by remember { mutableStateOf(false) }
    var showDayOfWeekHelpDialog by remember { mutableStateOf(false) }
    var chartTab by remember { mutableStateOf(0) } // 0 = Expense, 1 = Income

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.reports_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    IconButton(onClick = soundClick { onOpenWrapped(state.viewYear, state.viewMonth) }) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = stringResource(R.string.wrapped_open_cd),
                        )
                    }
                    IconButton(onClick = soundClick { showSearchRow = !showSearchRow }) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.txns_search_cd))
                    }
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.help_reports_cd),
                        onClick = { showReportsHelpDialog = true },
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (state.isLoading) {
                DashboardSkeleton(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(top = 8.dp),
                )
            } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
            // 1. Time Range Presets Bar
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TimeRangePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = state.timeRangePreset == preset,
                                onClick = soundClick {
                                    if (!entitlement.hasProAccess && preset != TimeRangePreset.THIS_MONTH) {
                                        launchPaywall(ProFeatureHighlight.REPORTS)
                                    } else if (preset == TimeRangePreset.CUSTOM) {
                                        showCustomDateDialog = true
                                    } else {
                                        viewModel.setTimeRangePreset(preset)
                                    }
                                },
                                label = {
                                    val presetLabel = stringResource(preset.labelRes)
                                    Text(
                                        if (!entitlement.hasProAccess && preset != TimeRangePreset.THIS_MONTH) {
                                            stringResource(R.string.reports_preset_pro, presetLabel)
                                        } else {
                                            presetLabel
                                        }
                                    )
                                },
                            )
                        }
                    }

                    // Month Stepper if THIS_MONTH is selected
                    if (state.timeRangePreset == TimeRangePreset.THIS_MONTH) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = soundClick {
                                        if (entitlement.hasProAccess) {
                                            viewModel.changeMonth(-1)
                                        } else {
                                            launchPaywall(ProFeatureHighlight.REPORTS)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.reports_prev_month_cd))
                                }
                                Text(
                                    "${monthName(state.viewMonth)} ${state.viewYear}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    onClick = soundClick {
                                        if (entitlement.hasProAccess) {
                                            viewModel.changeMonth(1)
                                        } else {
                                            launchPaywall(ProFeatureHighlight.REPORTS)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.reports_next_month_cd))
                                }
                            }
                        }
                    } else {
                        // Date Range Subtitle
                        Text(
                            text = pluralStringResource(
                                R.plurals.reports_date_range_summary,
                                state.metrics.daysCount,
                                localizedTransactionItemDate(state.startDate),
                                localizedTransactionItemDate(state.endDate),
                                state.metrics.daysCount,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        )
                    }
                }
            }

            // Optional Search Bar
            if (showSearchRow) {
                item {
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        placeholder = { Text(stringResource(R.string.reports_search_placeholder)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchInput.isNotEmpty()) {
                                IconButton(onClick = soundClick { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.reports_clear_cd))
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                    )
                }
            }

            // 2. Secondary Filter & Dimensions Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Type Filter
                    listOf(
                        null to R.string.reports_all_types,
                        "expense" to R.string.reports_expenses,
                        "income" to R.string.type_income,
                    ).forEach { (type, labelResId) ->
                        FilterChip(
                            selected = state.selectedType == type,
                            onClick = soundClick { viewModel.setTypeFilter(type) },
                            label = { Text(stringResource(labelResId)) },
                        )
                    }

                    // Account / Card Filter Dropdown
                    Box {
                        FilterChip(
                            selected = state.selectedAccountId != null || state.selectedCreditCardId != null,
                            onClick = soundClick { showAccountMenu = true },
                            label = {
                                val selectedAcc = state.accounts.find { it.id == state.selectedAccountId }
                                val selectedCard = state.creditCards.find { it.id == state.selectedCreditCardId }
                                val labelText = when {
                                    selectedAcc != null -> localizedAccountName(selectedAcc.name)
                                    selectedCard != null -> stringResource(R.string.common_card_suffix, selectedCard.cardName)
                                    else -> stringResource(R.string.reports_all_accounts)
                                }
                                Text(labelText)
                            },
                        )
                        DropdownMenu(
                            expanded = showAccountMenu,
                            onDismissRequest = { showAccountMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reports_all_accounts)) },
                                onClick = soundClick {
                                    viewModel.setAccountFilter(null)
                                    viewModel.setCreditCardFilter(null)
                                    showAccountMenu = false
                                },
                            )
                            state.accounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(localizedAccountName(acc.name)) },
                                    onClick = soundClick {
                                        viewModel.setAccountFilter(acc.id)
                                        showAccountMenu = false
                                    },
                                )
                            }
                            if (state.creditCards.isNotEmpty()) {
                                HorizontalDivider()
                                state.creditCards.forEach { card ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.common_card_suffix, card.cardName)) },
                                        onClick = soundClick {
                                            viewModel.setCreditCardFilter(card.id)
                                            showAccountMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Category Filter Dropdown
                    Box {
                        FilterChip(
                            selected = state.selectedCategoryId != null,
                            onClick = soundClick { showCategoryMenu = true },
                            label = {
                                val selectedCat = state.categories.find { it.id == state.selectedCategoryId }
                                Text(selectedCat?.name?.let { localizedCategoryName(it) } ?: stringResource(R.string.txns_filter_all_categories))
                            },
                        )
                        DropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.txns_filter_all_categories)) },
                                onClick = soundClick {
                                    viewModel.setCategoryFilter(null)
                                    showCategoryMenu = false
                                },
                            )
                            state.categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(localizedCategoryName(cat.name)) },
                                    onClick = soundClick {
                                        viewModel.setCategoryFilter(cat.id)
                                        showCategoryMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Sort By Menu
                    Box {
                        FilterChip(
                            selected = state.sortBy != "date_desc",
                            onClick = soundClick { showSortMenu = true },
                            label = {
                                Text(
                                    when (state.sortBy) {
                                        "amount_desc" -> stringResource(R.string.sort_highest_amount)
                                        "amount_asc" -> stringResource(R.string.sort_lowest_amount)
                                        "date_asc" -> stringResource(R.string.sort_oldest_first)
                                        else -> stringResource(R.string.reports_sort_chip)
                                    }
                                )
                            },
                        )
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reports_sort_newest_date)) },
                                onClick = soundClick {
                                    viewModel.setSortBy("date_desc")
                                    showSortMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sort_highest_amount)) },
                                onClick = soundClick {
                                    viewModel.setSortBy("amount_desc")
                                    showSortMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sort_lowest_amount)) },
                                onClick = soundClick {
                                    viewModel.setSortBy("amount_asc")
                                    showSortMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reports_sort_oldest_date)) },
                                onClick = soundClick {
                                    viewModel.setSortBy("date_asc")
                                    showSortMenu = false
                                },
                            )
                        }
                    }

                    // Clear Filters Button if any active
                    if (state.selectedType != null || state.selectedAccountId != null || state.selectedCreditCardId != null || state.selectedCategoryId != null || searchInput.isNotEmpty() || state.searchQuery.isNotEmpty()) {
                        TextButton(onClick = soundClick { viewModel.resetFilters() }) {
                            Text(stringResource(R.string.common_reset), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 3. Key Metrics Scorecard
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    KeyMetricsScorecard(
                        metrics = state.metrics,
                        prevMetrics = state.previousMetrics,
                        currencySymbol = currencySymbol,
                    )
                }
            }

            // 4. Smart Insights Carousel
            if (state.smartInsights.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.reports_smart_insights),
                            trailing = {
                                Icon(
                                    Icons.Filled.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            items(state.smartInsights) { insight ->
                                SmartInsightCard(insight)
                            }
                        }
                    }
                }
            }

            // 5. Income vs Expense Trend Chart
            item {
                if (!entitlement.hasProAccess) {
                    ProPausedBanner(
                        title = stringResource(R.string.reports_trends_pro_title),
                        subtitle = stringResource(R.string.reports_trends_pro_sub),
                        onUnlockClick = { launchPaywall(ProFeatureHighlight.REPORTS) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.reports_cash_flow_trend),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(8.dp).background(IncomeGreen, CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.type_income), style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(8.dp).background(ExpenseRed, CircleShape))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.type_expense), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            if (state.trendData.isNotEmpty()) {
                                TrendBarChart(
                                    data = state.trendData,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                )
                            } else {
                                BarChart(state.trend, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                            }
                        }
                    }
                }
            }

            // 6. Category Breakdown & Donut Chart with Toggle
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.reports_cat_breakdown),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(
                                    selected = chartTab == 0,
                                    onClick = soundClick { chartTab = 0 },
                                    label = { Text(stringResource(R.string.reports_expenses), style = MaterialTheme.typography.labelSmall) },
                                )
                                FilterChip(
                                    selected = chartTab == 1,
                                    onClick = soundClick { chartTab = 1 },
                                    label = { Text(stringResource(R.string.type_income), style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }

                        val activeBreakdown = if (chartTab == 0) state.breakdown else state.incomeBreakdown
                        if (activeBreakdown.isEmpty()) {
                            EmptyState(
                                icon = Icons.Filled.PieChart,
                                title = stringResource(R.string.reports_no_data_title),
                                subtitle = stringResource(
                                    if (chartTab == 0) R.string.reports_no_expenses_sub else R.string.reports_no_income_sub
                                ),
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        } else {
                            val total = activeBreakdown.sumOf { it.total }
                            val topLegend = activeBreakdown.take(5)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DonutChart(
                                    data = activeBreakdown,
                                    modifier = Modifier.weight(0.52f).fillMaxSize(),
                                    centerLabel = "$currencySymbol${formatMoney(total, 0)}",
                                    centerSubLabel = stringResource(if (chartTab == 0) R.string.reports_expenses else R.string.type_income),
                                )
                                ChartLegend(
                                    entries = topLegend.map {
                                        localizedCategoryName(it.name) to "$currencySymbol${formatMoney(it.total, 0)} (${formatMoney(it.total / total * 100, 0)}%)"
                                    },
                                    modifier = Modifier.weight(0.48f),
                                    onIndexClick = { idx ->
                                        drilldownCategory = topLegend[idx].name
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 7. Ranked Category Spend List
            if (state.breakdown.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.reports_top_spending_cats),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    stringResource(R.string.reports_tap_to_view),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            RankedCategoryList(
                                data = state.breakdown,
                                currencySymbol = currencySymbol,
                                onItemClick = { cat -> drilldownCategory = cat.name },
                            )
                        }
                    }
                }
            }

            // 8. Day-of-Week Spending Heat / Distribution
            if (state.dayOfWeekBreakdown.isNotEmpty() && state.metrics.expense > 0) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.reports_day_of_week_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                InfoHelpIconButton(
                                    contentDescription = stringResource(R.string.help_reports_dow_cd),
                                    onClick = { showDayOfWeekHelpDialog = true },
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            DayOfWeekBarChart(
                                data = state.dayOfWeekBreakdown,
                                currencySymbol = currencySymbol,
                            )
                        }
                    }
                }
            }

            // 9. Top Merchants & Vendors List
            if (state.topMerchants.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                stringResource(R.string.reports_top_merchants),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.topMerchants.take(5).forEachIndexed { idx, m ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                            Column(modifier = Modifier.padding(start = 10.dp)) {
                                                Text(m.merchantUi.asString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    pluralStringResource(R.plurals.insight_payments_count, m.count, m.count),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Text(
                                            "$currencySymbol${formatMoney(m.totalAmount, 0)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    if (idx < 4 && idx < state.topMerchants.size - 1) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 10. Account Spending Distribution
            if (state.accountBreakdown.isNotEmpty() && state.metrics.expense > 0) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                stringResource(R.string.reports_account_utilization),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            AccountSpendBarList(
                                data = state.accountBreakdown,
                                currencySymbol = currencySymbol,
                            )
                        }
                    }
                }
            }

            // 10b. Framework Target vs Actual Mix
            val fwMix = state.frameworkMix
            if (fwMix != null && (fwMix.totalIncome > 0.0 || fwMix.totalExpense > 0.0)) {
                item {
                    FrameworkMixComparisonCard(
                        mix = fwMix,
                        currencySymbol = currencySymbol,
                        isProUnlocked = entitlement.hasProAccess,
                        onNavigateToFramework = onNavigateToFramework,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // 11. Budget Watch
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.reports_monthly_budget_health), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val spendablePillars = state.frameworkSnapshot?.bucketStatuses
                            ?.filter { !it.role.isProtected && it.targetAmount > 0.0 }
                            .orEmpty()
                        val budgeted = state.budgetStatus.filter { it.budget != null }
                        if (spendablePillars.isEmpty() && budgeted.isEmpty()) {
                            EmptyState(
                                icon = Icons.Filled.PieChart,
                                title = stringResource(R.string.reports_no_budgets_title),
                                subtitle = stringResource(R.string.reports_no_budgets_sub),
                            )
                        } else {
                            Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (spendablePillars.isNotEmpty()) {
                                    Text(
                                        text = stringResource(R.string.reports_framework_pillar_health),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    spendablePillars.forEach { p ->
                                        BudgetHealthRow(
                                            label = localizedBucketName(p.bucket),
                                            spent = p.actualAmount,
                                            target = p.targetAmount,
                                            currencySymbol = currencySymbol,
                                            dotColor = parseHexColor(p.bucket.colorHex, MaterialTheme.colorScheme.primary),
                                        )
                                    }
                                }
                                budgeted.forEach { s ->
                                    BudgetHealthRow(
                                        label = localizedCategoryName(s.name),
                                        spent = s.spent,
                                        target = s.budget ?: 0.0,
                                        currencySymbol = currencySymbol,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 12. Filtered Transactions Preview List
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.reports_txns_header, state.filteredTransactions.size),
                        trailing = {
                            if (state.filteredTransactions.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.reports_total_expense, currencySymbol, formatMoney(totalFilteredExpense, 0)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    )
                }
            }

            if (state.filteredTransactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = stringResource(R.string.reports_no_txns_title),
                        subtitle = stringResource(R.string.reports_no_txns_sub),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            } else {
                items(state.filteredTransactions.take(15), key = { "rep-${it.txn.id}" }) { row ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .semantics(mergeDescendants = true) {}
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TransactionTypeAvatar(row.txn.type)
                            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                                val catLabel = row.categoryName?.let { localizedCategoryName(it) }
                                    ?: localizedTransactionType(row.txn.type)
                                val sourceLabel = localizedTransactionSourceLabel(row)
                                    ?: stringResource(R.string.recurring_account_fallback)
                                val headerText = if (row.txn.type.equals(Transaction.TYPE_CARD_PAYMENT, ignoreCase = true)) {
                                    sourceLabel
                                } else {
                                    joinDisplayParts(catLabel, sourceLabel)
                                }
                                Text(
                                    text = headerText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val note = row.txn.note ?: ""
                                val dateDisplay = localizedTransactionItemDate(row.txn.txnDate)
                                Text(
                                    text = if (note.isNotBlank()) "$note · $dateDisplay" else dateDisplay,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                signedAmountText(row.txn.type, row.txn.amount),
                                color = amountColor(row.txn.type),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }
            }
            }
        }
    }

    // Category Drilldown Bottom Sheet
    drilldownCategory?.let { categoryName ->
        val filteredTxns = state.filteredTransactions.filter { row ->
            row.categoryName.equals(categoryName, ignoreCase = true)
        }
        val totalSpent = filteredTxns.sumOf { it.txn.amount }
        val localizedDrilldownName = localizedCategoryName(categoryName)

        EditSheet(onDismiss = { drilldownCategory = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = localizedDrilldownName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${localizedTransactionItemDate(state.startDate)} – ${localizedTransactionItemDate(state.endDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "$currencySymbol${formatMoney(totalSpent, 0)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (filteredTxns.isEmpty()) {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = stringResource(R.string.reports_no_txns_title),
                        subtitle = stringResource(R.string.reports_drilldown_empty_sub, localizedDrilldownName),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredTxns, key = { "drill-${it.txn.id}" }) { row ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics(mergeDescendants = true) {},
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TransactionTypeAvatar(row.txn.type)
                                    Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                                        val sourceLabel = localizedTransactionSourceLabel(row)
                                        Text(
                                            joinDisplayParts(localizedRelativeDateLabel(row.txn.txnDate), sourceLabel),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        val note = row.txn.note ?: ""
                                        if (note.isNotBlank()) {
                                            Text(
                                                note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        signedAmountText(row.txn.type, row.txn.amount),
                                        color = amountColor(row.txn.type),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Date Range Dialog
    if (showCustomDateDialog) {
        var startInput by remember { mutableStateOf(state.startDate.ifEmpty { LocalDate.now().minusDays(30).toString() }) }
        var endInput by remember { mutableStateOf(state.endDate.ifEmpty { LocalDate.now().toString() }) }

        AlertDialog(
            onDismissRequest = { showCustomDateDialog = false },
            title = { Text(stringResource(R.string.reports_custom_range_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startInput,
                        onValueChange = { startInput = it },
                        label = { Text(stringResource(R.string.reports_start_date)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = endInput,
                        onValueChange = { endInput = it },
                        label = { Text(stringResource(R.string.reports_end_date)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = soundClick {
                        if (startInput.isNotBlank() && endInput.isNotBlank()) {
                            viewModel.setCustomDateRange(startInput.trim(), endInput.trim())
                            showCustomDateDialog = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.reports_apply_range))
                }
            },
            dismissButton = {
                TextButton(onClick = soundClick { showCustomDateDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showReportsHelpDialog) {
        InfoHelpDialog(
            title = stringResource(R.string.tip_reports_title),
            message = stringResource(R.string.tip_reports_body),
            onDismiss = { showReportsHelpDialog = false },
        )
    }

    if (showDayOfWeekHelpDialog) {
        InfoHelpDialog(
            title = stringResource(R.string.reports_day_of_week_title),
            message = stringResource(R.string.reports_day_of_week_sub),
            onDismiss = { showDayOfWeekHelpDialog = false },
        )
    }
}

@Composable
private fun KeyMetricsScorecard(
    metrics: PeriodMetrics,
    prevMetrics: PeriodMetrics?,
    currencySymbol: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Income & Expense Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val expChange = if (prevMetrics != null && prevMetrics.expense > 0) {
                ((metrics.expense - prevMetrics.expense) / prevMetrics.expense) * 100.0
            } else null

            val incChange = if (prevMetrics != null && prevMetrics.income > 0) {
                ((metrics.income - prevMetrics.income) / prevMetrics.income) * 100.0
            } else null

            // Expense Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.reports_total_expense_card), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        "$currencySymbol${formatMoney(metrics.expense, 0)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (expChange != null) {
                        val deltaStr = "${if (expChange >= 0) "+" else ""}${formatMoney(expChange, 0)}"
                        Text(
                            text = stringResource(R.string.reports_vs_last_period, deltaStr),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (expChange > 0) ExpenseRed else IncomeGreen,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }

            // Income Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.reports_total_income_card), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        "$currencySymbol${formatMoney(metrics.income, 0)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (incChange != null) {
                        val deltaStr = "${if (incChange >= 0) "+" else ""}${formatMoney(incChange, 0)}"
                        Text(
                            text = stringResource(R.string.reports_vs_last_period, deltaStr),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (incChange >= 0) IncomeGreen else ExpenseRed,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }

        // Net Savings & Stats Row
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = if (metrics.netSavings >= 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(stringResource(R.string.reports_net_savings), style = MaterialTheme.typography.labelMedium)
                    Text(
                        "$currencySymbol${formatMoney(metrics.netSavings, 0)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (metrics.netSavings >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.reports_savings_rate), style = MaterialTheme.typography.labelMedium)
                    Text(
                        "${formatMoney(metrics.savingsRatePct, 1)}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (metrics.savingsRatePct >= 20) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Quick Indicators Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            QuickMetricItem(
                label = stringResource(R.string.reports_daily_avg),
                value = "$currencySymbol${formatMoney(metrics.dailyAverageSpend, 0)}",
                modifier = Modifier.weight(1f),
            )
            QuickMetricItem(
                label = stringResource(R.string.reports_transactions_col),
                value = "${metrics.transactionCount}",
                modifier = Modifier.weight(1f),
            )
            QuickMetricItem(
                label = stringResource(R.string.reports_avg_spend),
                value = "$currencySymbol${formatMoney(metrics.averageTransactionAmount, 0)}",
                modifier = Modifier.weight(1f),
            )
            QuickMetricItem(
                label = stringResource(R.string.reports_top_single),
                value = "$currencySymbol${formatMoney(metrics.largestExpense, 0)}",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickMetricItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SmartInsightCard(insight: SmartInsight) {
    Card(
        modifier = Modifier
            .width(260.dp)
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = when (insight.type) {
                SmartInsight.InsightType.POSITIVE -> IncomeGreen.copy(alpha = 0.12f)
                SmartInsight.InsightType.WARNING -> ExpenseRed.copy(alpha = 0.12f)
                SmartInsight.InsightType.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            }
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(insight.icon, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = insight.titleUi.asString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = when (insight.type) {
                        SmartInsight.InsightType.POSITIVE -> IncomeGreen
                        SmartInsight.InsightType.WARNING -> ExpenseRed
                        SmartInsight.InsightType.NEUTRAL -> MaterialTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = insight.descriptionUi.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun monthName(month: Int): String =
    Month.of(month).getDisplayName(TextStyle.FULL, LocaleHelper.currentLocale())

@Composable
private fun BudgetHealthRow(
    label: String,
    spent: Double,
    target: Double,
    currencySymbol: String,
    dotColor: Color? = null,
) {
    val over = spent > target
    val pct = (spent / (if (target > 0.0) target else 1.0)).toFloat().coerceIn(0f, 1f)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (dotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "$currencySymbol${formatMoney(spent, 0)} / $currencySymbol${formatMoney(target, 0)}",
                color = if (over) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
            )
        }
        LinearProgressIndicator(
            progress = { pct },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .padding(top = 4.dp)
                .clip(CircleShape),
            color = if (over) ExpenseRed else if (pct > 0.85f) MaterialTheme.colorScheme.tertiary else IncomeGreen,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
private fun FrameworkMixComparisonCard(
    mix: FrameworkPeriodMix,
    currencySymbol: String,
    isProUnlocked: Boolean,
    onNavigateToFramework: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.reports_target_vs_actual, localizedFrameworkName(mix.framework)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(
                            if (mix.usesExpenseDenominator) R.string.reports_share_spending else R.string.reports_share_income
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onNavigateToFramework != null) {
                    TextButton(onClick = soundClick(onNavigateToFramework)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(stringResource(R.string.categories_planner_link))
                            if (!isProUnlocked) {
                                ProChipBadge()
                            }
                        }
                    }
                }
            }

            mix.rows.forEach { row ->
                val baseColor = parseHexColor(row.bucket.colorHex, MaterialTheme.colorScheme.primary)
                val barColor = when {
                    !row.role.isProtected && row.actualPercent > row.targetPercent + 2.0 -> ExpenseRed
                    row.role.isProtected && row.actualPercent >= row.targetPercent -> IncomeGreen
                    row.role.isProtected && row.actualPercent < row.targetPercent -> AmberWarning
                    else -> baseColor
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(baseColor),
                            )
                            Text(
                                text = localizedBucketName(row.bucket),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.reports_bucket_mix_stats,
                                row.actualPercent.toInt(),
                                row.targetPercent.toInt(),
                                currencySymbol,
                                formatMoney(row.actualAmount, 0),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (row.targetPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = baseColor.copy(alpha = 0.35f),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        strokeCap = StrokeCap.Round,
                    )
                    LinearProgressIndicator(
                        progress = { (row.actualPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round,
                    )
                }
            }

            if (mix.unmappedExpense > 0.0) {
                Text(
                    text = stringResource(R.string.reports_unmapped_spend, currencySymbol, formatMoney(mix.unmappedExpense, 0)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
