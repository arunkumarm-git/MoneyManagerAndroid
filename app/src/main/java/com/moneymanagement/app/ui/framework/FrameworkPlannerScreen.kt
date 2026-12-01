package com.moneymanagement.app.ui.framework

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.data.BudgetFramework
import com.moneymanagement.app.data.BucketHealthStatus
import com.moneymanagement.app.data.BucketRole
import com.moneymanagement.app.data.BucketStatus
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.IncomeBasisSource
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.SafeToSpendStatus
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.SectionHeader
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.formatMoneyWithSymbol
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalAppColors
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val PILLAR_COLORS = listOf(
    "#3B82F6",
    "#10B981",
    "#F59E0B",
    "#8B5CF6",
    "#EC4899",
    "#06B6D4",
)

@Composable
fun FrameworkPlannerScreen(
    repository: MoneyRepository,
    onBack: () -> Unit,
) {
    val viewModel: FrameworkPlannerViewModel = viewModel(
        factory = GenericViewModelFactory { FrameworkPlannerViewModel(repository) }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val privacyMode by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()

    ReportDrawnWhen { state.frameworks.isNotEmpty() || state.activeSnapshot != null }

    FrameworkPlannerContent(
        state = state,
        privacyMode = privacyMode,
        currencySymbol = currencySymbol,
        onBack = onBack,
        onChangeMonth = viewModel::changeMonth,
        onSelectFramework = viewModel::selectFramework,
        onAddMissingStarterCategories = viewModel::addMissingStarterCategories,
        onAssignCategoryToBucket = viewModel::assignCategoryToBucket,
        onSetMonthlyIncomeOverride = viewModel::setMonthlyIncomeOverride,
        onSetCapByLiquidity = viewModel::setCapByLiquidity,
        onSetIncludeUpcomingBills = viewModel::setIncludeUpcomingBills,
        onSetCountUnspentAsWealth = viewModel::setCountUnspentAsWealth,
        onCreateCustomFramework = viewModel::createCustomFramework,
        onUpdateCustomFramework = viewModel::updateCustomFramework,
        onDeleteCustomFramework = viewModel::deleteCustomFramework,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun FrameworkPlannerContent(
    state: FrameworkPlannerUiState,
    privacyMode: Boolean,
    currencySymbol: String,
    onBack: () -> Unit,
    onChangeMonth: (Int) -> Unit,
    onSelectFramework: (String) -> Unit,
    onAddMissingStarterCategories: () -> Unit,
    onAssignCategoryToBucket: (Long, Long) -> Unit,
    onSetMonthlyIncomeOverride: (Double) -> Unit,
    onSetCapByLiquidity: (Boolean) -> Unit,
    onSetIncludeUpcomingBills: (Boolean) -> Unit,
    onSetCountUnspentAsWealth: (Boolean) -> Unit,
    onCreateCustomFramework: (String, String, List<FrameworkBucket>) -> Unit,
    onUpdateCustomFramework: (String, String, String, List<FrameworkBucket>) -> Unit,
    onDeleteCustomFramework: (String) -> Unit,
) {
    var showSettingsSheet by remember { mutableStateOf(false) }
    var reassigningCategory by remember { mutableStateOf<Category?>(null) }
    var showCustomBuilder by remember { mutableStateOf(false) }
    var editingCustomFramework by remember { mutableStateOf<BudgetFramework?>(null) }
    var deletingCustomFramework by remember { mutableStateOf<BudgetFramework?>(null) }
    var showWaterfall by remember { mutableStateOf(false) }

    val activeSnapshot = state.activeSnapshot

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Framework & Safe-to-Spend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = soundClick(onBack)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = soundClick { showSettingsSheet = true }) {
                        Icon(Icons.Filled.Tune, contentDescription = "Income & Safe-to-Spend Settings")
                    }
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Month Stepper
                item(key = "month_stepper") {
                    MonthStepperCard(
                        year = state.viewYear,
                        month = state.viewMonth,
                        onPrev = { onChangeMonth(-1) },
                        onNext = { onChangeMonth(1) },
                    )
                }

                // 2. Safe-to-Spend Hero Card + Expandable Waterfall
                if (activeSnapshot != null) {
                    item(key = "safe_to_spend_hero") {
                        SafeToSpendHeroCard(
                            snapshot = activeSnapshot,
                            currencySymbol = currencySymbol,
                            privacyMode = privacyMode,
                            showWaterfall = showWaterfall,
                            onToggleWaterfall = { showWaterfall = !showWaterfall },
                            onAdjustIncome = { showSettingsSheet = true },
                        )
                    }
                }

                // 3. Framework Switcher (Pre-built & Custom)
                item(key = "framework_header") {
                    SectionHeader(
                        title = "Choose Framework",
                        trailing = {
                            TextButton(
                                onClick = soundClick {
                                    editingCustomFramework = null
                                    showCustomBuilder = true
                                },
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Custom")
                            }
                        },
                    )
                }

                item(key = "framework_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.frameworks, key = { it.id }) { fw ->
                            val preview = state.frameworkPreviews[fw.id]
                            val isSelected = fw.id == state.activeFrameworkId
                            FrameworkOptionCard(
                                framework = fw,
                                preview = preview,
                                isSelected = isSelected,
                                privacyMode = privacyMode,
                                onSelect = { onSelectFramework(fw.id) },
                                onEdit = if (!fw.isBuiltIn) {
                                    {
                                        editingCustomFramework = fw
                                        showCustomBuilder = true
                                    }
                                } else null,
                                onDelete = if (!fw.isBuiltIn) {
                                    { deletingCustomFramework = fw }
                                } else null,
                                modifier = Modifier.animateItemPlacement(),
                            )
                        }
                    }
                }

                // 4. One-Tap Missing Starter Categories Prompt (Zero Friction)
                if (state.missingStarterCategories.isNotEmpty()) {
                    item(key = "starter_categories") {
                        StarterCategoriesCard(
                            missingNames = state.missingStarterCategories,
                            frameworkName = activeSnapshot?.framework?.name ?: "this framework",
                            onAddAll = onAddMissingStarterCategories,
                        )
                    }
                }

                // 5. Unmapped Expense Categories Card
                if (activeSnapshot != null && activeSnapshot.unmappedCategories.isNotEmpty()) {
                    item(key = "unmapped_categories") {
                        UnmappedCategoriesCard(
                            categories = activeSnapshot.unmappedCategories,
                            onMapCategory = { reassigningCategory = it },
                        )
                    }
                }

                // 6. Pillar-by-Pillar Breakdown with Inline Category Chips
                if (activeSnapshot != null) {
                    item(key = "pillars_header") {
                        SectionHeader(
                            title = "${activeSnapshot.framework.name} Pillars",
                            trailing = {
                                Text(
                                    "Tap category to move",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }

                    items(activeSnapshot.bucketStatuses, key = { "bucket-${it.bucket.id}" }) { status ->
                        BucketBreakdownCard(
                            status = status,
                            currencySymbol = currencySymbol,
                            privacyMode = privacyMode,
                            onCategoryClick = { cat -> reassigningCategory = cat },
                            modifier = Modifier.animateItemPlacement(),
                        )
                    }
                }

                item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showSettingsSheet) {
        SafeToSpendSettingsSheet(
            currentOverride = state.incomeOverride,
            detectedBasis = activeSnapshot?.incomeBasis?.let {
                "${it.source.label}: ${formatMoneyWithSymbol(it.amount, 0, privacyMode)}"
            } ?: "Auto-detected from transactions",
            capByLiquidity = state.capByLiquidity,
            includeUpcomingBills = state.includeUpcomingBills,
            countUnspentAsWealth = state.countUnspentAsWealthBucket,
            onSaveOverride = onSetMonthlyIncomeOverride,
            onToggleCapByLiquidity = onSetCapByLiquidity,
            onToggleIncludeBills = onSetIncludeUpcomingBills,
            onToggleCountUnspent = onSetCountUnspentAsWealth,
            onDismiss = { showSettingsSheet = false },
        )
    }

    reassigningCategory?.let { category ->
        val buckets = state.allBuckets
            .filter { it.frameworkId == state.activeFrameworkId }
            .sortedWith(compareBy<FrameworkBucket> { it.sortOrder }.thenBy { it.id })
        val currentBucketId = state.allMappings
            .firstOrNull { it.frameworkId == state.activeFrameworkId && it.categoryId == category.id }
            ?.bucketId

        ReassignCategorySheet(
            category = category,
            buckets = buckets,
            selectedBucketId = currentBucketId,
            onSelectBucket = { bucket ->
                onAssignCategoryToBucket(category.id, bucket.id)
                reassigningCategory = null
            },
            onDismiss = { reassigningCategory = null },
        )
    }

    if (showCustomBuilder) {
        val initialBuckets = editingCustomFramework?.let { fw ->
            state.allBuckets
                .filter { it.frameworkId == fw.id }
                .sortedWith(compareBy<FrameworkBucket> { it.sortOrder }.thenBy { it.id })
        }
        CustomFrameworkBuilderSheet(
            existingFramework = editingCustomFramework,
            initialBuckets = initialBuckets,
            onSave = { name, desc, buckets ->
                val editing = editingCustomFramework
                if (editing != null) {
                    onUpdateCustomFramework(editing.id, name, desc, buckets)
                } else {
                    onCreateCustomFramework(name, desc, buckets)
                }
                showCustomBuilder = false
                editingCustomFramework = null
            },
            onDismiss = {
                showCustomBuilder = false
                editingCustomFramework = null
            },
        )
    }

    deletingCustomFramework?.let { fw ->
        ConfirmDeleteDialog(
            title = "Delete Custom Framework?",
            message = "Remove '${fw.name}'? Your transactions and categories will remain untouched.",
            onConfirm = { onDeleteCustomFramework(fw.id) },
            onDismiss = { deletingCustomFramework = null },
        )
    }
}

@Composable
private fun MonthStepperCard(
    year: Int,
    month: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val label = "${Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())} $year"
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = soundClick(onPrev)) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
            }
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = soundClick(onNext)) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
            }
        }
    }
}

@Composable
private fun SafeToSpendHeroCard(
    snapshot: FrameworkMonthlySnapshot,
    currencySymbol: String,
    privacyMode: Boolean,
    showWaterfall: Boolean,
    onToggleWaterfall: () -> Unit,
    onAdjustIncome: () -> Unit,
) {
    val appColors = LocalAppColors.current
    val reducedMotion = LocalReducedMotion.current
    val sts = snapshot.safeToSpend

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(
                    listOf(appColors.gradientStart, appColors.gradientEnd, appColors.gradientAccent)
                )
            ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "SAFE TO SPEND TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = snapshot.framework.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.clickable(onClick = soundClick(onAdjustIncome)),
                ) {
                    Text(
                        text = if (sts.effectiveMonthlyIncome <= 0.0) {
                            "Set Income →"
                        } else {
                            "Income: ${formatMoneyWithSymbol(sts.effectiveMonthlyIncome, 0, privacyMode)} ✎"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (sts.status == SafeToSpendStatus.NO_INCOME_BASELINE) {
                Text(
                    text = "No income baseline yet",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = "Log a salary/income transaction or tap 'Set Income' above to calculate your Safe-to-Spend allowance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
                SafeToSpendDescriptionBanner()
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = if (privacyMode) {
                            "$currencySymbol ••••••/day"
                        } else {
                            "${formatMoneyWithSymbol(sts.dailySafeToSpend, 0, false)}/day"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${formatMoneyWithSymbol(sts.effectiveMonthlySafeToSpend, 0, privacyMode)} left",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = "${sts.daysRemainingInMonth} days left in month",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                }

                // Guilt-free discretionary & liquidity status pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = Color.White.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = "Lifestyle (Kama/Wants): ${formatMoneyWithSymbol(sts.discretionaryDailySafeToSpend, 0, privacyMode)}/day",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    if (sts.isLiquidityConstrained) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = AmberWarning.copy(alpha = 0.28f),
                        ) {
                            Text(
                                text = "Cash Capped",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                SafeToSpendDescriptionBanner()

                // Expandable waterfall breakdown
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = soundClick(onToggleWaterfall))
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showWaterfall) "Hide calculation" else "How is this calculated?",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Icon(
                        if (showWaterfall) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }

                AnimatedVisibility(
                    visible = showWaterfall,
                    enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                    exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = Color.Black.copy(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            WaterfallRow(
                                label = "Income Basis (${sts.incomeBasisSource.label})",
                                value = formatMoneyWithSymbol(sts.effectiveMonthlyIncome, 0, privacyMode),
                            )
                            WaterfallRow(
                                label = "Protected Wealth & Giving",
                                value = "-${formatMoneyWithSymbol(sts.protectedTargetAmount, 0, privacyMode)}",
                            )
                            WaterfallRow(
                                label = "Living Pool (${formatMoney((sts.spendableMonthlyPool / sts.effectiveMonthlyIncome * 100.0).coerceIn(0.0, 100.0), 0)}%)",
                                value = formatMoneyWithSymbol(sts.spendableMonthlyPool, 0, privacyMode),
                                bold = true,
                            )
                            WaterfallRow(
                                label = "Living Expenses Spent",
                                value = "-${formatMoneyWithSymbol(sts.spentFromSpendable, 0, privacyMode)}",
                            )
                            if (sts.unmappedExpenseAmount > 0.0) {
                                WaterfallRow(
                                    label = "Uncategorized / Unmapped Spend",
                                    value = "-${formatMoneyWithSymbol(sts.unmappedExpenseAmount, 0, privacyMode)}",
                                )
                            }
                            if (sts.upcomingRecurringBills > 0.0) {
                                WaterfallRow(
                                    label = "Upcoming Recurring Bills",
                                    value = "-${formatMoneyWithSymbol(sts.upcomingRecurringBills, 0, privacyMode)}",
                                )
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                            WaterfallRow(
                                label = "Framework Allowance Left",
                                value = formatMoneyWithSymbol(sts.frameworkRemaining, 0, privacyMode),
                                bold = true,
                            )
                            WaterfallRow(
                                label = "Liquid Cash After Unpaid Card Bills",
                                value = formatMoneyWithSymbol(sts.liquidityAvailableAfterBills, 0, privacyMode),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeToSpendDescriptionBanner() {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = Color.White.copy(alpha = 0.14f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "What it's used for: Tracks your daily guilt-free spending limit after setting aside savings and upcoming bills—so you stay on budget without touching your goals.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun WaterfallRow(
    label: String,
    value: String,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = Color.White.copy(alpha = if (bold) 1f else 0.82f),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = Color.White,
        )
    }
}

@Composable
private fun FrameworkOptionCard(
    framework: BudgetFramework,
    preview: FrameworkMonthlySnapshot?,
    isSelected: Boolean,
    privacyMode: Boolean,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .width(228.dp)
            .clip(MaterialTheme.shapes.medium)
            .semantics(mergeDescendants = true) {}
            .clickable(onClick = soundClick(onSelect)),
        shape = MaterialTheme.shapes.medium,
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = framework.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isSelected) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = framework.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (preview != null && preview.safeToSpend.effectiveMonthlyIncome > 0.0) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                ) {
                    Text(
                        text = "Safe: ${formatMoneyWithSymbol(preview.safeToSpend.dailySafeToSpend, 0, privacyMode)}/day",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (onEdit != null || onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (onEdit != null) {
                        IconButton(onClick = soundClick(onEdit)) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit custom framework", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (onDelete != null) {
                        IconButton(onClick = soundClick(onDelete)) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete custom framework", tint = ExpenseRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterCategoriesCard(
    missingNames: List<String>,
    frameworkName: String,
    onAddAll: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Add starter categories for $frameworkName?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = missingNames.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = soundClick(onAddAll)) {
                Text("Add")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnmappedCategoriesCard(
    categories: List<Category>,
    onMapCategory: (Category) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = AmberWarning.copy(alpha = 0.12f)
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Unmapped Categories (${categories.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Tap any category below to assign it to a pillar:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = false,
                        onClick = soundClick { onMapCategory(cat) },
                        label = { Text("${cat.name} +") },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BucketBreakdownCard(
    status: BucketStatus,
    currencySymbol: String,
    privacyMode: Boolean,
    onCategoryClick: (Category) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bucket = status.bucket
    val baseColor = parseHexColor(bucket.colorHex, MaterialTheme.colorScheme.primary)
    val barColor = when (status.health) {
        BucketHealthStatus.EXCEEDED -> ExpenseRed
        BucketHealthStatus.NEAR_LIMIT, BucketHealthStatus.UNDER_ALLOCATED -> AmberWarning
        BucketHealthStatus.FULFILLED -> IncomeGreen
        BucketHealthStatus.ON_TRACK -> baseColor
    }

    val statusText = if (status.role.isProtected) {
        when (status.health) {
            BucketHealthStatus.FULFILLED -> "Goal fulfilled"
            else -> "${formatMoneyWithSymbol((status.targetAmount - status.actualAmount).coerceAtLeast(0.0), 0, privacyMode)} left to allocate"
        }
    } else {
        if (status.remainingAmount < 0.0) {
            "${formatMoneyWithSymbol(kotlin.math.abs(status.remainingAmount), 0, privacyMode)} over"
        } else {
            "${formatMoneyWithSymbol(status.remainingAmount, 0, privacyMode)} left"
        }
    }

    Card(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(baseColor),
                    )
                    Column {
                        Text(
                            text = "${bucket.name} · ${formatMoney(bucket.targetPercent, 0)}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (bucket.subtitle.isNotBlank()) {
                            Text(
                                text = bucket.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = barColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = if (status.role.isProtected) "Protected" else "Spendable",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = barColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "${formatMoneyWithSymbol(status.actualAmount, 0, privacyMode)} / ${formatMoneyWithSymbol(status.targetAmount, 0, privacyMode)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = barColor,
                )
            }

            LinearProgressIndicator(
                progress = { status.utilizationRatio.toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
            )

            if (status.retainedSurplusAmount > 0.0 && !privacyMode) {
                Text(
                    text = "Includes $currencySymbol ${formatMoney(status.trackedSpendAmount, 0)} tracked + $currencySymbol ${formatMoney(status.retainedSurplusAmount, 0)} retained surplus",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (status.upcomingCommittedAmount > 0.0 && !privacyMode) {
                Text(
                    text = "Reserves $currencySymbol ${formatMoney(status.upcomingCommittedAmount, 0)} for upcoming recurring bills",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (status.mappedCategories.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    status.mappedCategories.forEach { cat ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.extraSmall)
                                .clickable(onClick = soundClick { onCategoryClick(cat) }),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    Icons.Filled.SwapHoriz,
                                    contentDescription = "Move category",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = if (status.role == BucketRole.WEALTH_SAVINGS) {
                        "Tracks investments, debt EMIs, or retained surplus automatically."
                    } else {
                        "No categories mapped yet — tap any category in another pillar to move it here."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SafeToSpendSettingsSheet(
    currentOverride: Double,
    detectedBasis: String,
    capByLiquidity: Boolean,
    includeUpcomingBills: Boolean,
    countUnspentAsWealth: Boolean,
    onSaveOverride: (Double) -> Unit,
    onToggleCapByLiquidity: (Boolean) -> Unit,
    onToggleIncludeBills: (Boolean) -> Unit,
    onToggleCountUnspent: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var incomeText by remember {
        mutableStateOf(if (currentOverride > 0.0) currentOverride.toLong().toString() else "")
    }

    EditSheet(onDismiss = onDismiss, title = "Safe-to-Spend & Income") { dismiss ->
        Text(
            text = "Current basis: $detectedBasis",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AmountField(
            label = "Expected monthly income (leave blank for Auto)",
            value = incomeText,
            onValueChange = { incomeText = it },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Cap by Cash & Bank Balance", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Prevent overspending beyond actual liquid funds", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = capByLiquidity, onCheckedChange = onToggleCapByLiquidity)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Reserve Upcoming Bills", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Subtract scheduled recurring bills & due card statements", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = includeUpcomingBills, onCheckedChange = onToggleIncludeBills)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Count Retained Cash as Wealth", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Include unspent salary buffer toward Artha / Savings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = countUnspentAsWealth, onCheckedChange = onToggleCountUnspent)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                onClick = soundClick {
                    onSaveOverride(0.0)
                    dismiss()
                },
            ) {
                Text("Use Auto")
            }
            Button(
                onClick = soundClick {
                    val parsed = incomeText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onSaveOverride(parsed)
                    dismiss()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Save Settings")
            }
        }
    }
}

@Composable
private fun ReassignCategorySheet(
    category: Category,
    buckets: List<FrameworkBucket>,
    selectedBucketId: Long?,
    onSelectBucket: (FrameworkBucket) -> Unit,
    onDismiss: () -> Unit,
) {
    EditSheet(onDismiss = onDismiss, title = "Move \"${category.name}\"") { dismiss ->
        Text(
            text = "Choose which pillar tracks expenses from ${category.name}:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        buckets.forEach { bucket ->
            val isSelected = bucket.id == selectedBucketId
            val color = parseHexColor(bucket.colorHex, MaterialTheme.colorScheme.primary)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isSelected) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(
                        onClick = soundClick {
                            onSelectBucket(bucket)
                            dismiss()
                        }
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${bucket.name} (${formatMoney(bucket.targetPercent, 0)}%)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (bucket.subtitle.isNotBlank()) {
                            Text(
                                text = bucket.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (isSelected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = color)
                    }
                }
            }
        }
    }
}

private data class DraftBucket(
    val key: String,
    val name: String,
    val subtitle: String,
    val percentText: String,
    val role: BucketRole,
    val colorHex: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomFrameworkBuilderSheet(
    existingFramework: BudgetFramework?,
    initialBuckets: List<FrameworkBucket>?,
    onSave: (name: String, description: String, buckets: List<FrameworkBucket>) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(existingFramework?.name ?: "") }
    val draftBuckets = remember {
        mutableStateListOf<DraftBucket>().apply {
            if (!initialBuckets.isNullOrEmpty()) {
                addAll(
                    initialBuckets.mapIndexed { idx, b ->
                        DraftBucket(
                            key = b.bucketKey,
                            name = b.name,
                            subtitle = b.subtitle,
                            percentText = b.targetPercent.toInt().toString(),
                            role = BucketRole.fromWire(b.role),
                            colorHex = b.colorHex.ifBlank { PILLAR_COLORS[idx % PILLAR_COLORS.size] },
                        )
                    }
                )
            } else {
                add(DraftBucket("essentials", "Essentials", "Bills, food & transport", "50", BucketRole.ESSENTIAL, PILLAR_COLORS[0]))
                add(DraftBucket("wealth", "Wealth & Goals", "Investments & savings", "30", BucketRole.WEALTH_SAVINGS, PILLAR_COLORS[1]))
                add(DraftBucket("lifestyle", "Lifestyle", "Fun, dining & wants", "20", BucketRole.DISCRETIONARY, PILLAR_COLORS[2]))
            }
        }
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val convertedBuckets = draftBuckets.mapIndexed { idx, d ->
        FrameworkBucket(
            frameworkId = existingFramework?.id ?: "draft",
            bucketKey = d.key.ifBlank { "pillar_$idx" },
            name = d.name,
            subtitle = d.subtitle,
            targetPercent = d.percentText.toDoubleOrNull() ?: 0.0,
            role = d.role.wireValue,
            colorHex = d.colorHex,
            sortOrder = idx,
        )
    }
    val validation = FrameworkEngine.validateBuckets(convertedBuckets)

    EditSheet(
        onDismiss = onDismiss,
        title = if (existingFramework != null) "Edit Custom Framework" else "Create Custom Framework",
    ) { dismiss ->
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; errorText = null },
            label = { Text("Framework name (e.g. Aggressive Saver)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Total: ${formatMoney(validation.totalPercent, 1)}% / 100%",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (validation.isValid) IncomeGreen else AmberWarning,
            )
            TextButton(
                onClick = soundClick {
                    val balanced = FrameworkEngine.normalizePercentagesTo100(convertedBuckets)
                    balanced.forEachIndexed { idx, b ->
                        val cur = draftBuckets[idx]
                        draftBuckets[idx] = cur.copy(percentText = formatMoney(b.targetPercent, 1).replace(",", ""))
                    }
                },
            ) {
                Text("Auto-Balance 100%")
            }
        }

        draftBuckets.forEachIndexed { idx, item ->
            Card(
                shape = MaterialTheme.shapes.small,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = item.name,
                            onValueChange = { draftBuckets[idx] = item.copy(name = it) },
                            label = { Text("Pillar name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.7f),
                        )
                        OutlinedTextField(
                            value = item.percentText,
                            onValueChange = { draftBuckets[idx] = item.copy(percentText = it) },
                            label = { Text("%") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.9f),
                        )
                        if (draftBuckets.size > 2) {
                            IconButton(
                                onClick = soundClick { draftBuckets.removeAt(idx) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove pillar", tint = ExpenseRed)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BucketRole.entries.forEach { role ->
                            FilterChip(
                                selected = item.role == role,
                                onClick = soundClick { draftBuckets[idx] = item.copy(role = role) },
                                label = {
                                    Text(
                                        when (role) {
                                            BucketRole.ESSENTIAL -> "Essential"
                                            BucketRole.DISCRETIONARY -> "Lifestyle"
                                            BucketRole.WEALTH_SAVINGS -> "Wealth (Protected)"
                                            BucketRole.GIVING -> "Giving (Protected)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        if (draftBuckets.size < 6) {
            OutlinedButton(
                onClick = soundClick {
                    val idx = draftBuckets.size
                    draftBuckets.add(
                        DraftBucket(
                            key = "pillar_${System.currentTimeMillis()}_$idx",
                            name = "Pillar ${idx + 1}",
                            subtitle = "",
                            percentText = "0",
                            role = BucketRole.DISCRETIONARY,
                            colorHex = PILLAR_COLORS[idx % PILLAR_COLORS.size],
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Pillar (${draftBuckets.size}/6)")
            }
        }

        val displayError = errorText ?: if (!validation.isValid) validation.errorMessage else null
        if (displayError != null) {
            Text(
                text = displayError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = soundClick(dismiss)) { Text("Cancel") }
            Button(
                onClick = soundClick {
                    if (name.isBlank()) {
                        errorText = "Enter a framework name"
                    } else if (!validation.isValid) {
                        errorText = validation.errorMessage
                    } else {
                        val summaryDesc = convertedBuckets.joinToString(" · ") {
                            "${it.targetPercent.toInt()}% ${it.name.trim()}"
                        }
                        onSave(name.trim(), summaryDesc, convertedBuckets)
                        dismiss()
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Save Framework")
            }
        }
    }
}
