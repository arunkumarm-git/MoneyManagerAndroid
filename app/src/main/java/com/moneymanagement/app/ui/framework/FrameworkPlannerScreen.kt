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
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.material.icons.filled.PieChart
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
import com.moneymanagement.app.ui.common.InfoHelpDialog
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.SectionHeader
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProFeatureLockedScreen
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.formatMoneyWithSymbol
import com.moneymanagement.app.ui.common.labelRes
import com.moneymanagement.app.ui.common.localizedBucketName
import com.moneymanagement.app.ui.common.localizedBucketSubtitle
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedFrameworkDescription
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.localizedFrameworkName
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.soundClick
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    ReportDrawnWhen { state.frameworks.isNotEmpty() || state.activeSnapshot != null }

    FrameworkPlannerContent(
        state = state,
        privacyMode = privacyMode,
        currencySymbol = currencySymbol,
        isProUnlocked = entitlement.hasProAccess,
        onUnlockClick = { launchPaywall(ProFeatureHighlight.FRAMEWORK) },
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
    isProUnlocked: Boolean,
    onUnlockClick: () -> Unit,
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
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var reassigningCategory by remember { mutableStateOf<Category?>(null) }
    var showCustomBuilder by remember { mutableStateOf(false) }
    var editingCustomFramework by remember { mutableStateOf<BudgetFramework?>(null) }
    var deletingCustomFramework by remember { mutableStateOf<BudgetFramework?>(null) }
    var showWaterfall by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val activeSnapshot = state.activeSnapshot

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.fw_screen_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = soundClick(onBack)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.help_framework_cd),
                        onClick = { showHelpDialog = true },
                    )
                    if (isProUnlocked) {
                        IconButton(onClick = soundClick { showSettingsSheet = true }) {
                            Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.fw_income_settings_cd))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (!isProUnlocked) {
            ProFeatureLockedScreen(
                feature = ProFeatureHighlight.FRAMEWORK,
                icon = Icons.Filled.PieChart,
                bullets = listOf(
                    stringResource(R.string.fw_locked_b1),
                    stringResource(R.string.fw_locked_b2),
                    stringResource(R.string.fw_locked_b3),
                ),
                savedDataNote = stringResource(R.string.fw_locked_saved_note),
                onUnlockClick = onUnlockClick,
                modifier = Modifier.padding(innerPadding),
            )
            if (showHelpDialog) {
                InfoHelpDialog(
                    title = stringResource(R.string.tip_framework_title),
                    message = stringResource(R.string.fw_desc_banner),
                    secondaryNote = stringResource(R.string.tip_framework_body),
                    onDismiss = { showHelpDialog = false },
                )
            }
            return@Scaffold
        }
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
                            onHelpClick = { showHelpDialog = true },
                        )
                    }
                }

                // 3. Framework Switcher (Pre-built & Custom)
                item(key = "framework_header") {
                    SectionHeader(
                        title = stringResource(R.string.fw_choose_header),
                        trailing = {
                            TextButton(
                                onClick = soundClick {
                                    editingCustomFramework = null
                                    showCustomBuilder = true
                                },
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.fw_custom_btn))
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
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }

                // 4. One-Tap Missing Starter Categories Prompt (Zero Friction)
                if (state.missingStarterCategories.isNotEmpty()) {
                    item(key = "starter_categories") {
                        StarterCategoriesCard(
                            missingNames = state.missingStarterCategories,
                            frameworkName = activeSnapshot?.framework?.let { localizedFrameworkName(it) }
                                ?: stringResource(R.string.fw_this_framework),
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
                            title = stringResource(R.string.fw_pillars_header, localizedFrameworkName(activeSnapshot.framework)),
                            trailing = {
                                Text(
                                    stringResource(R.string.fw_tap_to_move),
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
                            modifier = Modifier.animateItem(),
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
                "${stringResource(it.source.labelRes)}: ${formatMoneyWithSymbol(it.amount, 0, privacyMode)}"
            } ?: stringResource(R.string.fw_auto_detected),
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
            title = stringResource(R.string.fw_delete_title),
            message = stringResource(R.string.fw_delete_msg, localizedFrameworkName(fw)),
            onConfirm = { onDeleteCustomFramework(fw.id) },
            onDismiss = { deletingCustomFramework = null },
        )
    }

    if (showHelpDialog) {
        InfoHelpDialog(
            title = stringResource(R.string.tip_framework_title),
            message = stringResource(R.string.fw_desc_banner),
            secondaryNote = stringResource(R.string.tip_framework_body),
            onDismiss = { showHelpDialog = false },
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
    val label = "${Month.of(month).getDisplayName(TextStyle.FULL, LocaleHelper.currentLocale())} $year"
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
                Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.fw_prev_month_cd))
            }
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = soundClick(onNext)) {
                Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.fw_next_month_cd))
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
    onHelpClick: () -> Unit,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.fw_safe_today_header),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            letterSpacing = 0.8.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        InfoHelpIconButton(
                            contentDescription = stringResource(R.string.help_safe_to_spend_cd),
                            onClick = onHelpClick,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.requiredSize(28.dp),
                            iconSize = 16.dp,
                        )
                    }
                    Text(
                        text = localizedFrameworkName(snapshot.framework),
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
                            stringResource(R.string.fw_set_income_cta)
                        } else {
                            stringResource(R.string.fw_income_pill, formatMoneyWithSymbol(sts.effectiveMonthlyIncome, 0, privacyMode))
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
                    text = stringResource(R.string.fw_no_income_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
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
                            stringResource(R.string.dashboard_daily_rate_masked, currencySymbol)
                        } else {
                            stringResource(R.string.dashboard_daily_rate, formatMoneyWithSymbol(sts.dailySafeToSpend, 0, false))
                        },
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.fw_left_amount, formatMoneyWithSymbol(sts.effectiveMonthlySafeToSpend, 0, privacyMode)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = pluralStringResource(R.plurals.fw_days_left_month, sts.daysRemainingInMonth, sts.daysRemainingInMonth),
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
                            text = stringResource(R.string.fw_lifestyle_daily, formatMoneyWithSymbol(sts.discretionaryDailySafeToSpend, 0, privacyMode)),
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
                                text = stringResource(R.string.fw_cash_capped),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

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
                        text = if (showWaterfall) stringResource(R.string.fw_hide_calc) else stringResource(R.string.fw_how_calc),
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
                                label = stringResource(R.string.fw_waterfall_income_basis, stringResource(sts.incomeBasisSource.labelRes)),
                                value = formatMoneyWithSymbol(sts.effectiveMonthlyIncome, 0, privacyMode),
                            )
                            WaterfallRow(
                                label = stringResource(R.string.fw_waterfall_protected),
                                value = "-${formatMoneyWithSymbol(sts.protectedTargetAmount, 0, privacyMode)}",
                            )
                            WaterfallRow(
                                label = stringResource(R.string.fw_waterfall_living_pool, formatMoney((sts.spendableMonthlyPool / sts.effectiveMonthlyIncome * 100.0).coerceIn(0.0, 100.0), 0)),
                                value = formatMoneyWithSymbol(sts.spendableMonthlyPool, 0, privacyMode),
                                bold = true,
                            )
                            WaterfallRow(
                                label = stringResource(R.string.fw_waterfall_living_spent),
                                value = "-${formatMoneyWithSymbol(sts.spentFromSpendable, 0, privacyMode)}",
                            )
                            if (sts.unmappedExpenseAmount > 0.0) {
                                WaterfallRow(
                                    label = stringResource(R.string.fw_waterfall_unmapped),
                                    value = "-${formatMoneyWithSymbol(sts.unmappedExpenseAmount, 0, privacyMode)}",
                                )
                            }
                            if (sts.upcomingRecurringBills > 0.0) {
                                WaterfallRow(
                                    label = stringResource(R.string.fw_waterfall_bills),
                                    value = "-${formatMoneyWithSymbol(sts.upcomingRecurringBills, 0, privacyMode)}",
                                )
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                            WaterfallRow(
                                label = stringResource(R.string.fw_waterfall_allowance_left),
                                value = formatMoneyWithSymbol(sts.frameworkRemaining, 0, privacyMode),
                                bold = true,
                            )
                            WaterfallRow(
                                label = stringResource(R.string.fw_waterfall_liquid_cash),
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = localizedFrameworkName(framework),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (framework.id == FrameworkEngine.FRAMEWORK_VEDIC_ID) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = stringResource(R.string.fw_recommended_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (isSelected) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.fw_selected_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = localizedFrameworkDescription(framework),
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
                        text = stringResource(R.string.fw_safe_pill, formatMoneyWithSymbol(preview.safeToSpend.dailySafeToSpend, 0, privacyMode)),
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
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.fw_edit_custom_cd), modifier = Modifier.size(18.dp))
                        }
                    }
                    if (onDelete != null) {
                        IconButton(onClick = soundClick(onDelete)) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.fw_delete_custom_cd), tint = ExpenseRed, modifier = Modifier.size(18.dp))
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
    val context = LocalContext.current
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
                    text = stringResource(R.string.fw_starter_prompt, frameworkName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = missingNames.joinToString(", ") { DisplayNameMapper.categoryName(context, it) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = soundClick(onAddAll)) {
                Text(stringResource(R.string.action_add))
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
                text = stringResource(R.string.fw_unmapped_header, categories.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.fw_unmapped_sub),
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
                        label = { Text("${localizedCategoryName(cat.name)} +") },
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
            BucketHealthStatus.FULFILLED -> stringResource(R.string.fw_status_fulfilled)
            else -> stringResource(R.string.fw_status_left_allocate, formatMoneyWithSymbol((status.targetAmount - status.actualAmount).coerceAtLeast(0.0), 0, privacyMode))
        }
    } else {
        if (status.remainingAmount < 0.0) {
            stringResource(R.string.fw_status_over, formatMoneyWithSymbol(kotlin.math.abs(status.remainingAmount), 0, privacyMode))
        } else {
            stringResource(R.string.fw_left_amount, formatMoneyWithSymbol(status.remainingAmount, 0, privacyMode))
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
                            text = "${localizedBucketName(bucket)} · ${formatMoney(bucket.targetPercent, 0)}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val localizedSub = localizedBucketSubtitle(bucket)
                        if (localizedSub.isNotBlank()) {
                            Text(
                                text = localizedSub,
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
                        text = if (status.role.isProtected) stringResource(R.string.fw_badge_protected) else stringResource(R.string.fw_badge_spendable),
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
                    text = stringResource(
                        R.string.fw_tracked_plus_surplus,
                        currencySymbol,
                        formatMoney(status.trackedSpendAmount, 0),
                        formatMoney(status.retainedSurplusAmount, 0),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (status.upcomingCommittedAmount > 0.0 && !privacyMode) {
                Text(
                    text = stringResource(
                        R.string.fw_reserves_bills,
                        currencySymbol,
                        formatMoney(status.upcomingCommittedAmount, 0),
                    ),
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
                                    text = localizedCategoryName(cat.name),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    Icons.Filled.SwapHoriz,
                                    contentDescription = stringResource(R.string.fw_move_category_cd),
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
                        stringResource(R.string.fw_empty_wealth_hint)
                    } else {
                        stringResource(R.string.fw_empty_other_hint)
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
    var showAdvancedRules by remember { mutableStateOf(false) }

    EditSheet(onDismiss = onDismiss, title = stringResource(R.string.fw_settings_sheet_title)) { dismiss ->
        Text(
            text = stringResource(R.string.fw_current_basis, detectedBasis),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AmountField(
            label = stringResource(R.string.fw_expected_income_field),
            value = incomeText,
            onValueChange = { incomeText = it },
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            onClick = soundClick { showAdvancedRules = !showAdvancedRules },
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.fw_advanced_rules_toggle),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = if (showAdvancedRules) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AnimatedVisibility(visible = showAdvancedRules) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.fw_cap_liquidity_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.fw_cap_liquidity_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = capByLiquidity, onCheckedChange = onToggleCapByLiquidity)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.fw_reserve_bills_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.fw_reserve_bills_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = includeUpcomingBills, onCheckedChange = onToggleIncludeBills)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.fw_count_wealth_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.fw_count_wealth_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = countUnspentAsWealth, onCheckedChange = onToggleCountUnspent)
                }
            }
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
                Text(stringResource(R.string.fw_use_auto_btn))
            }
            Button(
                onClick = soundClick {
                    val parsed = incomeText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onSaveOverride(parsed)
                    dismiss()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.fw_save_settings_btn))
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
    val catDisplayName = localizedCategoryName(category.name)
    EditSheet(onDismiss = onDismiss, title = stringResource(R.string.fw_move_sheet_title, catDisplayName)) { dismiss ->
        Text(
            text = stringResource(R.string.fw_move_sheet_prompt, catDisplayName),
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
                            text = "${localizedBucketName(bucket)} (${formatMoney(bucket.targetPercent, 0)}%)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val localizedSub = localizedBucketSubtitle(bucket)
                        if (localizedSub.isNotBlank()) {
                            Text(
                                text = localizedSub,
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
    val context = LocalContext.current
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
                add(DraftBucket("essentials", context.getString(R.string.fw_draft_essentials_name), context.getString(R.string.fw_draft_essentials_sub), "50", BucketRole.ESSENTIAL, PILLAR_COLORS[0]))
                add(DraftBucket("wealth", context.getString(R.string.fw_draft_wealth_name), context.getString(R.string.fw_draft_wealth_sub), "30", BucketRole.WEALTH_SAVINGS, PILLAR_COLORS[1]))
                add(DraftBucket("lifestyle", context.getString(R.string.fw_draft_lifestyle_name), context.getString(R.string.fw_draft_lifestyle_sub), "20", BucketRole.DISCRETIONARY, PILLAR_COLORS[2]))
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
        title = if (existingFramework != null) stringResource(R.string.fw_builder_edit_title) else stringResource(R.string.fw_builder_create_title),
    ) { dismiss ->
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; errorText = null },
            label = { Text(stringResource(R.string.fw_builder_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.fw_builder_total_pct, formatMoney(validation.totalPercent, 1)),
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
                Text(stringResource(R.string.fw_auto_balance))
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
                            label = { Text(stringResource(R.string.fw_pillar_name_label)) },
                            singleLine = true,
                            modifier = Modifier.weight(1.7f),
                        )
                        OutlinedTextField(
                            value = item.percentText,
                            onValueChange = { draftBuckets[idx] = item.copy(percentText = it) },
                            label = { Text(stringResource(R.string.fw_pillar_pct_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.9f),
                        )
                        if (draftBuckets.size > 2) {
                            IconButton(
                                onClick = soundClick { draftBuckets.removeAt(idx) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.fw_remove_pillar_cd), tint = ExpenseRed)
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
                                            BucketRole.ESSENTIAL -> stringResource(R.string.fw_role_chip_essential)
                                            BucketRole.DISCRETIONARY -> stringResource(R.string.fw_role_chip_lifestyle)
                                            BucketRole.WEALTH_SAVINGS -> stringResource(R.string.fw_role_chip_wealth)
                                            BucketRole.GIVING -> stringResource(R.string.fw_role_chip_giving)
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
                            name = context.getString(R.string.fw_default_pillar_name, idx + 1),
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
                Text(stringResource(R.string.fw_add_pillar_btn, draftBuckets.size))
            }
        }

        val displayError = errorText ?: if (!validation.isValid) validation.errorUi?.asString() else null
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
            TextButton(onClick = soundClick(dismiss)) { Text(stringResource(R.string.action_cancel)) }
            Button(
                onClick = soundClick {
                    if (name.isBlank()) {
                        errorText = context.getString(R.string.fw_error_name)
                    } else if (!validation.isValid) {
                        errorText = validation.errorUi?.resolve(context)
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
                Text(stringResource(R.string.fw_save_framework_btn))
            }
        }
    }
}
