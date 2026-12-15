package com.moneymanagement.app.ui.emergency

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.EmergencyFundAllocation
import com.moneymanagement.app.data.EmergencyHealthStatus
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.StorageTypeBreakdown
import com.moneymanagement.app.data.StreakCalculator
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.LayeredEmptyIllustration
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProFeatureLockedScreen
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.UiText
import com.moneymanagement.app.ui.common.descriptionRes
import com.moneymanagement.app.ui.common.labelRes
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedStorageType
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.theme.EmergencyCyan
import com.moneymanagement.app.ui.theme.LocalAppColors
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.InfoHelpDialog
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.SectionHeader
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalAppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyFundScreen(
    repository: MoneyRepository,
    onBack: (() -> Unit)? = null,
    viewModel: EmergencyFundViewModel = viewModel(
        factory = com.moneymanagement.app.ui.common.GenericViewModelFactory {
            EmergencyFundViewModel(repository)
        }
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val privacyMode by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingAllocation by remember { mutableStateOf<EmergencyFundAllocation?>(null) }
    var deletingAllocation by remember { mutableStateOf<EmergencyFundAllocation?>(null) }
    var adjustingAllocation by remember { mutableStateOf<EmergencyFundAllocation?>(null) }
    var showTargetConfigDialog by remember { mutableStateOf(false) }
    var showRuleHelpDialog by remember { mutableStateOf(false) }

    val gateEmergencyEdit: (() -> Unit) -> Unit = { action ->
        if (entitlement.hasProAccess) action() else launchPaywall(ProFeatureHighlight.EMERGENCY_FUND)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(EmergencyCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = EmergencyCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                stringResource(R.string.dashboard_ef_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(R.string.ef_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = soundClick { onBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.help_ef_rule_cd),
                        onClick = { showRuleHelpDialog = true },
                    )
                    if (entitlement.hasProAccess) {
                        IconButton(onClick = soundClick { gateEmergencyEdit { showTargetConfigDialog = true } }) {
                            Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.ef_configure_cd))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            if (entitlement.hasProAccess) {
                ExtendedFloatingActionButton(
                    onClick = soundClick { gateEmergencyEdit { showAddDialog = true } },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.ef_add_location_cta)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        if (!entitlement.hasProAccess) {
            ProFeatureLockedScreen(
                feature = ProFeatureHighlight.EMERGENCY_FUND,
                icon = Icons.Filled.Shield,
                accentColor = EmergencyCyan,
                bullets = listOf(
                    stringResource(R.string.ef_locked_b1),
                    stringResource(R.string.ef_locked_b2),
                    stringResource(R.string.ef_locked_b3),
                ),
                savedDataNote = if (state.allocations.isNotEmpty()) {
                    pluralStringResource(R.plurals.ef_locked_saved_note, state.allocations.size, state.allocations.size)
                } else {
                    null
                },
                onUnlockClick = { launchPaywall(ProFeatureHighlight.EMERGENCY_FUND) },
                modifier = Modifier.padding(innerPadding),
            )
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            // ─────────────────────────────────────────────────────
            // 1. Hero Emergency Fund Status Card
            // ─────────────────────────────────────────────────────
            item {
                EmergencyHeroCard(
                    analysis = state.analysis,
                    currencySymbol = currencySymbol,
                    privacyMode = privacyMode,
                    onConfigureClick = soundClick { gateEmergencyEdit { showTargetConfigDialog = true } },
                )
            }

            // ─────────────────────────────────────────────────────
            // 2. Storage Distribution Bar (Where It's Stored)
            // ─────────────────────────────────────────────────────
            if (state.analysis.storageBreakdown.isNotEmpty()) {
                item {
                    StorageBreakdownCard(
                        breakdown = state.analysis.storageBreakdown,
                        currencySymbol = currencySymbol,
                        privacyMode = privacyMode,
                    )
                }
            }

            // ─────────────────────────────────────────────────────
            // 3. Stored Allocations Header & List
            // ─────────────────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.ef_where_stored_header, state.allocations.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (state.allocations.isEmpty()) {
                        TextButton(onClick = soundClick { gateEmergencyEdit { viewModel.seedStarterData() } }) {
                            Text(stringResource(R.string.ef_sample_setup))
                        }
                    }
                }
            }

            if (state.allocations.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Security,
                        title = stringResource(R.string.ef_empty_title),
                        subtitle = stringResource(R.string.ef_empty_sub),
                        illustration = {
                            LayeredEmptyIllustration(
                                primaryIcon = Icons.Filled.Shield,
                                badgeIcon = Icons.Filled.Security,
                                accentColor = EmergencyCyan,
                            )
                        },
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                items(state.allocations, key = { it.id }) { allocation ->
                    val typeMeta = storageTypeToMeta(allocation.storageType)
                    val sharePct = if (state.analysis.totalSaved > 0.0) {
                        (allocation.amount / state.analysis.totalSaved * 100.0)
                    } else 0.0

                    AllocationCard(
                        allocation = allocation,
                        meta = typeMeta,
                        sharePercentage = sharePct,
                        currencySymbol = currencySymbol,
                        privacyMode = privacyMode,
                        onAdjust = { gateEmergencyEdit { adjustingAllocation = allocation } },
                        onEdit = { gateEmergencyEdit { editingAllocation = allocation } },
                        onDelete = { deletingAllocation = allocation },
                    )
                }
            }

            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // Dialogs & Sheets
    // ─────────────────────────────────────────────────────────

    if (showAddDialog) {
        AddEditAllocationSheet(
            initial = null,
            accounts = state.accounts,
            onDismiss = { showAddDialog = false },
            onSave = { name, inst, type, amt, rate, notes, accId ->
                viewModel.addAllocation(name, inst, type, amt, rate, notes, accId)
                showAddDialog = false
            },
        )
    }

    editingAllocation?.let { item ->
        AddEditAllocationSheet(
            initial = item,
            accounts = state.accounts,
            onDismiss = { editingAllocation = null },
            onSave = { name, inst, type, amt, rate, notes, accId ->
                viewModel.updateAllocation(item.id, name, inst, type, amt, rate, notes, accId)
                editingAllocation = null
            },
        )
    }

    deletingAllocation?.let { item ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.ef_delete_title),
            message = stringResource(R.string.ef_delete_msg, item.name, currencySymbol, formatMoney(item.amount)),
            onDismiss = { deletingAllocation = null },
            onConfirm = {
                viewModel.deleteAllocation(item.id)
                deletingAllocation = null
            },
        )
    }

    adjustingAllocation?.let { item ->
        QuickAdjustFundDialog(
            allocation = item,
            currencySymbol = currencySymbol,
            onDismiss = { adjustingAllocation = null },
            onAdjust = { delta ->
                viewModel.adjustAmount(item.id, delta)
                adjustingAllocation = null
            },
        )
    }

    if (showTargetConfigDialog) {
        TargetConfigDialog(
            currentMonths = state.targetMonths,
            currentCustomTarget = state.customTarget,
            currentExpenseOverride = state.expenseOverride,
            monthlyExpenseCalculated = state.analysis.monthlyExpense,
            currencySymbol = currencySymbol,
            onDismiss = { showTargetConfigDialog = false },
            onSave = { months, customTarget, expenseOverride ->
                viewModel.saveTargetSettings(months, customTarget, expenseOverride)
                showTargetConfigDialog = false
            },
        )
    }

    if (showRuleHelpDialog) {
        InfoHelpDialog(
            title = stringResource(R.string.ef_rule_title),
            message = stringResource(R.string.ef_rule_body),
            secondaryNote = stringResource(R.string.ef_recommendation, state.analysis.recommendationUi.asString()),
            onDismiss = { showRuleHelpDialog = false },
        )
    }
}

// ─────────────────────────────────────────────────────────
// Hero Card
// ─────────────────────────────────────────────────────────

@Composable
private fun EmergencyHeroCard(
    analysis: com.moneymanagement.app.data.EmergencyFundAnalysis,
    currencySymbol: String,
    privacyMode: Boolean,
    onConfigureClick: () -> Unit,
) {
    val appColors = LocalAppColors.current
    val reduceMotion = LocalReducedMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = (analysis.progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) snap() else tween(AppMotion.LONG_2, easing = AppMotion.EmphasizedEasing),
        label = "hero_progress",
    )

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            appColors.safetyNetStart,
            appColors.safetyNetMid,
            appColors.safetyNetEnd,
        )
    )
    val healthTint = parseHexColor(analysis.healthStatus.colorHex, appColors.safetyNetAccent)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .shadow(elevation = 10.dp, shape = MaterialTheme.shapes.large, ambientColor = EmergencyCyan),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = MaterialTheme.shapes.large,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBrush)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Header row: Shield badge + Status Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = analysis.healthStatus.emoji,
                            fontSize = 20.sp,
                        )
                        Text(
                            text = stringResource(R.string.ef_runway_header),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.72f),
                            letterSpacing = 1.2.sp,
                        )
                    }

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = healthTint.copy(alpha = 0.22f),
                    ) {
                        Text(
                            text = stringResource(analysis.healthStatus.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = healthTint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                // Main Metric: Total saved with tabular typography
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (privacyMode) "$currencySymbol ••••••" else "$currencySymbol ${formatMoney(analysis.totalSaved, 0)}",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = (-0.5).sp,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.ef_target_display,
                                if (privacyMode) "••••••" else "$currencySymbol ${formatMoney(analysis.targetAmount, 0)}",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Text(
                            text = "•",
                            color = Color.White.copy(alpha = 0.45f),
                        )
                        Text(
                            text = stringResource(R.string.ef_percent_funded, analysis.progressPercent.toInt()),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = appColors.safetyNetAccent,
                        )
                    }
                }

                // Progress Bar with milestone ticks
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = appColors.safetyNetAccent,
                        trackColor = Color.White.copy(alpha = 0.18f),
                        strokeCap = StrokeCap.Round,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.ef_0_mo),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Text(
                            text = stringResource(R.string.ef_3_mo_half),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Text(
                            text = stringResource(R.string.ef_n_mo_target, analysis.targetMonths),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                    val efMilestones = remember(analysis.totalSaved, analysis.monthlyExpense, analysis.targetMonths) {
                        StreakCalculator.computeEmergencyMilestones(
                            totalSaved = analysis.totalSaved,
                            monthlyBaseline = analysis.monthlyExpense,
                            targetMonths = analysis.targetMonths,
                        )
                    }
                    val milestoneText = when {
                        analysis.progressPercent >= 100f -> stringResource(R.string.ef_all_milestones_funded)
                        efMilestones.nextMonthMilestone != null && efMilestones.amountToNextMonth > 0.0 ->
                            stringResource(
                                R.string.ef_next_milestone_nudge,
                                if (privacyMode) "" else currencySymbol,
                                if (privacyMode) "••••" else formatMoney(efMilestones.amountToNextMonth, 0),
                                efMilestones.nextMonthMilestone,
                            )
                        else -> null
                    }
                    if (milestoneText != null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = milestoneText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.safetyNetAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Runway badge & configure CTA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(appColors.safetyNetSubPanel)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.ef_months_living, formatMoney(analysis.coverageMonths, 1)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(
                                R.string.ef_based_on_spend,
                                if (privacyMode) "••••••" else "$currencySymbol ${formatMoney(analysis.monthlyExpense, 0)}",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }

                    TextButton(
                        onClick = onConfigureClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = appColors.safetyNetAccent),
                    ) {
                        Text(stringResource(R.string.ef_edit_target), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Storage Distribution Breakdown Card
// ─────────────────────────────────────────────────────────

@Composable
private fun StorageBreakdownCard(
    breakdown: List<StorageTypeBreakdown>,
    currencySymbol: String,
    privacyMode: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                Text(
                    stringResource(R.string.ef_storage_dist_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    pluralStringResource(R.plurals.ef_categories_count, breakdown.size, breakdown.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Segmented colored bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                breakdown.forEach { item ->
                    val weight = (item.percentage / 100.0).toFloat().coerceAtLeast(0.02f)
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxSize()
                            .background(Color(android.graphics.Color.parseColor(item.colorHex)))
                    )
                }
            }

            // Legend items
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                breakdown.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(item.colorHex)))
                            )
                            Text(
                                text = "${item.icon} ${localizedStorageType(item.type)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (privacyMode) "••••••" else "$currencySymbol ${formatMoney(item.amount, 0)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "(${formatMoney(item.percentage, 0)}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Individual Allocation Item Card
// ─────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllocationCard(
    allocation: EmergencyFundAllocation,
    meta: StorageMeta,
    sharePercentage: Double,
    currencySymbol: String,
    privacyMode: Boolean,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    // Avatar Icon
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(Color(android.graphics.Color.parseColor(meta.colorHex)).copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = meta.icon, fontSize = 22.sp)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = allocation.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = allocation.institution.ifBlank { localizedStorageType(allocation.storageType) },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                            if (allocation.returnRate != null && allocation.returnRate > 0.0) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = IncomeGreen.copy(alpha = 0.15f),
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                ) {
                                    Text(
                                        text = stringResource(R.string.ef_rate_pa, allocation.returnRate.toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = IncomeGreen,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // More Menu
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more_options))
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ef_deposit_withdraw)) },
                            leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null) },
                            onClick = soundClick {
                                menuExpanded = false
                                onAdjust()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ef_edit_details)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = soundClick {
                                menuExpanded = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ef_delete_location), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = soundClick {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            // Notes / Liquidity Info if provided
            if (!allocation.notes.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "ℹ️ ${allocation.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Amount + Quick Adjust Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (privacyMode) "••••••" else "$currencySymbol ${formatMoney(allocation.amount, 0)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.ef_percent_of_total, formatMoney(sharePercentage, 1)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FilledTonalButton(
                    onClick = soundClick(onAdjust),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.ef_adjust_amount), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Dialog: Add / Edit Allocation
// ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditAllocationSheet(
    initial: EmergencyFundAllocation?,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (name: String, institution: String, type: String, amount: Double, returnRate: Double?, notes: String?, linkedAccountId: Long?) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var institution by remember { mutableStateOf(initial?.institution ?: "") }
    var storageType by remember { mutableStateOf(initial?.storageType ?: "bank_savings") }
    var amountText by remember { mutableStateOf(if (initial != null) "%.2f".format(initial.amount) else "") }
    var returnRateText by remember { mutableStateOf(if (initial?.returnRate != null) "${initial.returnRate}" else "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var selectedAccountId by remember { mutableStateOf(initial?.linkedAccountId) }

    val storageTypes = listOf(
        "bank_savings" to R.string.ef_chip_bank_savings,
        "liquid_fund" to R.string.ef_chip_liquid_fund,
        "fixed_deposit" to R.string.ef_chip_fixed_deposit,
        "cash" to R.string.ef_chip_cash,
        "other" to R.string.ef_chip_other,
    )

    EditSheet(
        title = if (initial == null) stringResource(R.string.ef_sheet_add_title) else stringResource(R.string.ef_sheet_edit_title),
        onDismiss = onDismiss,
    ) { dismiss ->
        // Storage Type Chips
        Text(
            stringResource(R.string.ef_storage_cat_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            storageTypes.take(3).forEach { (typeKey, labelResId) ->
                FilterChip(
                    selected = storageType == typeKey,
                    onClick = { storageType = typeKey },
                    label = { Text(stringResource(labelResId)) },
                    colors = FilterChipDefaults.filterChipColors(),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            storageTypes.drop(3).forEach { (typeKey, labelResId) ->
                FilterChip(
                    selected = storageType == typeKey,
                    onClick = { storageType = typeKey },
                    label = { Text(stringResource(labelResId)) },
                    colors = FilterChipDefaults.filterChipColors(),
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.ef_field_name)) },
            placeholder = { Text(stringResource(R.string.ef_field_name_hint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = institution,
            onValueChange = { institution = it },
            label = { Text(stringResource(R.string.ef_field_institution)) },
            placeholder = { Text(stringResource(R.string.ef_field_institution_hint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text(stringResource(R.string.ef_field_amount)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = returnRateText,
            onValueChange = { returnRateText = it },
            label = { Text(stringResource(R.string.ef_field_rate)) },
            placeholder = { Text(stringResource(R.string.ef_field_rate_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(R.string.ef_field_notes)) },
            placeholder = { Text(stringResource(R.string.ef_field_notes_hint)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )

        if (accounts.isNotEmpty()) {
            val noneOption = stringResource(R.string.common_none_standalone)
            DropdownField(
                label = stringResource(R.string.ef_field_link_account),
                options = listOf<Account?>(null) + accounts,
                selected = accounts.find { it.id == selectedAccountId },
                labelOf = { it?.let { acc -> DisplayNameMapper.accountName(context, acc.name) } ?: noneOption },
                onSelect = { selectedAccountId = it?.id },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = soundClick {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                val rate = returnRateText.toDoubleOrNull()
                if (name.isNotBlank() && amt > 0.0) {
                    onSave(
                        name.trim(),
                        institution.trim(),
                        storageType,
                        amt,
                        rate,
                        notes.trim().ifBlank { null },
                        selectedAccountId,
                    )
                    dismiss()
                }
            },
            enabled = name.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(if (initial == null) stringResource(R.string.ef_save_location) else stringResource(R.string.ef_update_location), fontWeight = FontWeight.Bold)
        }
    }
}

// ─────────────────────────────────────────────────────────
// Dialog: Quick Adjust Amount (+ Deposit / - Withdraw)
// ─────────────────────────────────────────────────────────

@Composable
private fun QuickAdjustFundDialog(
    allocation: EmergencyFundAllocation,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onAdjust: (delta: Double) -> Unit,
) {
    var deltaText by remember { mutableStateOf("") }
    var isDeposit by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ef_adjust_title, allocation.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.ef_adjust_current, currencySymbol, formatMoney(allocation.amount)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = isDeposit,
                        onClick = { isDeposit = true },
                        label = { Text(stringResource(R.string.ef_deposit_chip)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = IncomeGreen.copy(alpha = 0.2f)),
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = !isDeposit,
                        onClick = { isDeposit = false },
                        label = { Text(stringResource(R.string.ef_withdraw_chip)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { deltaText = it },
                    label = { Text(if (isDeposit) stringResource(R.string.ef_deposit_amount) else stringResource(R.string.ef_withdraw_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                val deltaVal = deltaText.toDoubleOrNull() ?: 0.0
                val resultingAmount = if (isDeposit) allocation.amount + deltaVal else (allocation.amount - deltaVal).coerceAtLeast(0.0)

                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.ef_new_balance, currencySymbol, formatMoney(resultingAmount)),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = soundClick {
                    val amount = deltaText.toDoubleOrNull() ?: 0.0
                    if (amount > 0.0) {
                        val finalDelta = if (isDeposit) amount else -amount
                        onAdjust(finalDelta)
                    }
                }
            ) {
                Text(stringResource(R.string.ef_confirm_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

// ─────────────────────────────────────────────────────────
// Dialog: Configure Target & Months
// ─────────────────────────────────────────────────────────

@Composable
private fun TargetConfigDialog(
    currentMonths: Int,
    currentCustomTarget: Double,
    currentExpenseOverride: Double,
    monthlyExpenseCalculated: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (months: Int, customTarget: Double, expenseOverride: Double) -> Unit,
) {
    var selectedMonths by remember { mutableIntStateOf(currentMonths) }
    var useManualTarget by remember { mutableStateOf(currentCustomTarget > 0.0) }
    var manualTargetText by remember { mutableStateOf(if (currentCustomTarget > 0.0) "%.0f".format(currentCustomTarget) else "") }
    var expenseOverrideText by remember { mutableStateOf(if (currentExpenseOverride > 0.0) "%.0f".format(currentExpenseOverride) else "") }

    val presetMonths = listOf(3, 6, 9, 12)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ef_target_settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.ef_target_settings_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presetMonths.forEach { m ->
                        FilterChip(
                            selected = selectedMonths == m && !useManualTarget,
                            onClick = {
                                selectedMonths = m
                                useManualTarget = false
                            },
                            label = { Text(stringResource(R.string.ef_n_months, m)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedTextField(
                    value = expenseOverrideText,
                    onValueChange = { expenseOverrideText = it },
                    label = { Text(stringResource(R.string.ef_monthly_benchmark)) },
                    placeholder = { Text(stringResource(R.string.ef_auto_calculated, currencySymbol, formatMoney(monthlyExpenseCalculated, 0))) },
                    supportingText = { Text(stringResource(R.string.ef_blank_auto_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = manualTargetText,
                    onValueChange = {
                        manualTargetText = it
                        useManualTarget = it.isNotBlank()
                    },
                    label = { Text(stringResource(R.string.ef_fixed_target)) },
                    placeholder = { Text(stringResource(R.string.ef_fixed_target_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                val effectiveMonthly = expenseOverrideText.toDoubleOrNull() ?: monthlyExpenseCalculated
                val targetPreview = if (useManualTarget && manualTargetText.toDoubleOrNull() != null) {
                    manualTargetText.toDoubleOrNull()!!
                } else {
                    selectedMonths * effectiveMonthly
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.ef_resulting_target),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.ef_months_runway, currencySymbol, formatMoney(targetPreview, 0), selectedMonths),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = soundClick {
                    val customTarget = if (useManualTarget) manualTargetText.toDoubleOrNull() ?: 0.0 else 0.0
                    val overrideExpense = expenseOverrideText.toDoubleOrNull() ?: 0.0
                    onSave(selectedMonths, customTarget, overrideExpense)
                }
            ) {
                Text(stringResource(R.string.ef_save_target))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

// ─────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────

private data class StorageMeta(val displayName: String, val icon: String, val colorHex: String)

private fun storageTypeToMeta(type: String): StorageMeta = when (type) {
    "bank_savings" -> StorageMeta("High-Yield Bank Savings", "🏦", "#3B82F6")
    "liquid_fund" -> StorageMeta("Liquid Mutual Fund", "💧", "#06B6D4")
    "fixed_deposit" -> StorageMeta("Fixed Deposit / HYSA", "📜", "#8B5CF6")
    "cash" -> StorageMeta("Cash on Hand", "💵", "#10B981")
    else -> StorageMeta("Other Liquid Reserve", "🪙", "#F59E0B")
}
