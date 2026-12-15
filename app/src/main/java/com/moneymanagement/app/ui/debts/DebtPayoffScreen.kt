package com.moneymanagement.app.ui.debts

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Debt
import com.moneymanagement.app.data.DebtPayoffStrategy
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.StrategyComparison
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProFeatureLockedScreen
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.DebtHorizonIllustration
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.labelRes
import com.moneymanagement.app.ui.common.localizedDebtType
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.common.taglineRes
import com.moneymanagement.app.ui.common.whatItDoesRes
import com.moneymanagement.app.ui.common.whyUsefulRes
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.IncomeGreenContainer
import com.moneymanagement.app.ui.theme.LocalAppColors
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

private val DEBT_TYPES = listOf(
    "credit_card" to "Credit Card",
    "personal_loan" to "Personal Loan",
    "auto_loan" to "Auto Loan",
    "student_loan" to "Student Loan",
    "mortgage" to "Home Mortgage",
    "other" to "Other Debt",
)

private val DEBT_COLORS = listOf(
    "#EF4444" to "Red",
    "#F97316" to "Orange",
    "#8B5CF6" to "Purple",
    "#06B6D4" to "Cyan",
    "#3B82F6" to "Blue",
    "#64748B" to "Slate",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtPayoffScreen(
    repository: MoneyRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: DebtPayoffViewModel = viewModel(
        factory = GenericViewModelFactory { DebtPayoffViewModel(repository) }
    )

    val debts by viewModel.debts.collectAsStateWithLifecycle()
    val strategy by viewModel.selectedStrategy.collectAsStateWithLifecycle()
    val comparison by viewModel.comparison.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<Debt?>(null) }
    var deletingDebt by remember { mutableStateOf<Debt?>(null) }
    var showStrategyHelpDialog by remember { mutableStateOf(false) }
    val reduceMotion = LocalReducedMotion.current
    var isRecalculating by remember { mutableStateOf(false) }
    var budgetRevision by remember { mutableStateOf(0) }

    LaunchedEffect(strategy, budgetRevision) {
        if (debts.isNotEmpty() && budgetRevision > 0 && !reduceMotion) {
            isRecalculating = true
            delay(360L)
            isRecalculating = false
        }
    }

    val gateDebtAction: (() -> Unit) -> Unit = { action ->
        if (entitlement.hasProAccess) action() else launchPaywall(ProFeatureHighlight.DEBT_PAYOFF)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.debt_title)) },
                navigationIcon = {
                    IconButton(onClick = soundClick(onBack)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.help_debt_strategy_cd),
                        onClick = { showStrategyHelpDialog = true },
                    )
                    if (entitlement.hasProAccess) {
                        IconButton(
                            onClick = soundClick {
                                gateDebtAction {
                                    viewModel.syncFromCreditCards { count ->
                                        val msg = if (count > 0) {
                                            context.resources.getQuantityString(R.plurals.debt_synced_count, count, count)
                                        } else {
                                            context.getString(R.string.debt_already_in_sync)
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = stringResource(R.string.debt_sync_cards_cd))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (entitlement.hasProAccess) {
                ExtendedFloatingActionButton(
                    onClick = soundClick { gateDebtAction { showAddDialog = true } },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.debt_add_loan_cta)) },
                )
            }
        },
    ) { innerPadding ->
        if (!entitlement.hasProAccess) {
            ProFeatureLockedScreen(
                feature = ProFeatureHighlight.DEBT_PAYOFF,
                icon = Icons.Filled.MoneyOff,
                bullets = listOf(
                    stringResource(R.string.debt_locked_b1),
                    stringResource(R.string.debt_locked_b2),
                    stringResource(R.string.debt_locked_b3),
                ),
                savedDataNote = if (debts.isNotEmpty()) {
                    pluralStringResource(R.plurals.debt_locked_saved_note, debts.size, debts.size)
                } else {
                    null
                },
                onUnlockClick = { launchPaywall(ProFeatureHighlight.DEBT_PAYOFF) },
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
        if (debts.isEmpty()) {
            Box(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    EmptyState(
                        icon = Icons.Filled.MoneyOff,
                        title = stringResource(R.string.debt_empty_title),
                        subtitle = stringResource(R.string.debt_empty_sub),
                        illustration = { DebtHorizonIllustration() },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = soundClick {
                                gateDebtAction {
                                    viewModel.syncFromCreditCards { count ->
                                        val msg = if (count > 0) {
                                            context.resources.getQuantityString(R.plurals.debt_imported_count, count, count)
                                        } else {
                                            context.getString(R.string.debt_none_positive)
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.debt_import_cta))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Strategy Selector
                item {
                    TypeSegmentedControl(
                        options = listOf("avalanche", "snowball"),
                        selected = if (strategy == DebtPayoffStrategy.AVALANCHE) "avalanche" else "snowball",
                        onSelect = {
                            gateDebtAction {
                                viewModel.setStrategy(if (it == "avalanche") DebtPayoffStrategy.AVALANCHE else DebtPayoffStrategy.SNOWBALL)
                                budgetRevision++
                            }
                        },
                        labels = mapOf(
                            "avalanche" to stringResource(R.string.debt_tab_avalanche),
                            "snowball" to stringResource(R.string.debt_tab_snowball),
                        ),
                    )
                }

                // Comparison & Hero Result Banner
                comparison?.let { comp ->
                    item {
                        StrategyHeroCard(
                            comparison = comp,
                            currentStrategy = strategy,
                            currencySymbol = currencySymbol,
                            isRecalculating = isRecalculating,
                        )
                    }

                    // Monthly Payment Accelerator Slider
                    item {
                        MonthlyBudgetCard(
                            totalMinPayment = comp.totalMinPaymentRequired,
                            currentBudget = comp.monthlyBudget,
                            currencySymbol = currencySymbol,
                            onBudgetChange = { newBudget ->
                                gateDebtAction {
                                    viewModel.setMonthlyBudget(newBudget)
                                    budgetRevision++
                                }
                            },
                        )
                    }

                    // This Month's Payment Action Plan
                    item {
                        val activeResult = if (strategy == DebtPayoffStrategy.AVALANCHE) comp.avalanche else comp.snowball
                        ActionPlanCard(
                            payments = activeResult.firstMonthPayments,
                            currencySymbol = currencySymbol,
                            strategy = strategy,
                        )
                    }
                }

                // Section Header: Debts Inventory
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.debt_your_debts_header, debts.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(
                            onClick = soundClick {
                                gateDebtAction {
                                    viewModel.syncFromCreditCards { count ->
                                        val msg = if (count > 0) {
                                            context.resources.getQuantityString(R.plurals.debt_synced_short, count, count)
                                        } else {
                                            context.getString(R.string.debt_all_synced)
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.debt_sync_cta))
                        }
                    }
                }

                items(debts, key = { it.id }) { debt ->
                    DebtCardItem(
                        debt = debt,
                        currencySymbol = currencySymbol,
                        onEdit = { gateDebtAction { editingDebt = debt } },
                        onDelete = { deletingDebt = debt },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }
        }
        }
    }

    if (showAddDialog) {
        DebtEditSheet(
            debt = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, type, balance, apr, minPay, color ->
                viewModel.addDebt(name, type, balance, apr, minPay, color)
                showAddDialog = false
                Toast.makeText(context, context.getString(R.string.debt_added_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    editingDebt?.let { debt ->
        DebtEditSheet(
            debt = debt,
            onDismiss = { editingDebt = null },
            onSave = { name, type, balance, apr, minPay, color ->
                viewModel.updateDebt(debt.id, name, type, balance, apr, minPay, color)
                editingDebt = null
                Toast.makeText(context, context.getString(R.string.debt_updated_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    deletingDebt?.let { debt ->
        ConfirmDeleteDialog(
            message = stringResource(R.string.debt_delete_msg, debt.name),
            onConfirm = {
                viewModel.deleteDebt(debt.id)
                deletingDebt = null
                Toast.makeText(context, context.getString(R.string.debt_removed_toast), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { deletingDebt = null },
        )
    }

    if (showStrategyHelpDialog) {
        val selectedForHelp = if (debts.isEmpty()) null else strategy
        AlertDialog(
            onDismissRequest = { showStrategyHelpDialog = false },
            title = { Text(stringResource(R.string.help_debt_strategy_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(DebtPayoffStrategy.AVALANCHE, DebtPayoffStrategy.SNOWBALL).forEach { item ->
                        StrategyGuideItem(strategy = item)
                    }
                    if (selectedForHelp != null) {
                        val alternate = if (selectedForHelp == DebtPayoffStrategy.AVALANCHE) {
                            DebtPayoffStrategy.SNOWBALL
                        } else {
                            DebtPayoffStrategy.AVALANCHE
                        }
                        val altLabel = stringResource(alternate.labelRes)
                        val altTagline = stringResource(alternate.taglineRes).replaceFirstChar { it.lowercase() }
                        Text(
                            text = stringResource(R.string.debt_tip_switch, altLabel, altTagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = soundClick { showStrategyHelpDialog = false }) {
                    Text(stringResource(R.string.action_got_it))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StrategyHeroCard(
    comparison: StrategyComparison,
    currentStrategy: DebtPayoffStrategy,
    currencySymbol: String,
    isRecalculating: Boolean = false,
) {
    val appColors = LocalAppColors.current
    val activeResult = if (currentStrategy == DebtPayoffStrategy.AVALANCHE) comparison.avalanche else comparison.snowball
    val isAvalanche = currentStrategy == DebtPayoffStrategy.AVALANCHE
    val cardColor = if (isAvalanche) appColors.proHeroEnd else appColors.proHeroStart

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(cardColor, cardColor.copy(alpha = 0.85f))),
                    MaterialTheme.shapes.large,
                )
                .padding(20.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.align(Alignment.CenterVertically),
                ) {
                    Text(
                        text = if (isAvalanche) stringResource(R.string.debt_mode_avalanche) else stringResource(R.string.debt_mode_snowball),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                if (comparison.interestSavingsDifference > 100.0) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = IncomeGreen.copy(alpha = 0.35f),
                        modifier = Modifier.align(Alignment.CenterVertically),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                stringResource(
                                    R.string.debt_avalanche_saves,
                                    currencySymbol,
                                    formatMoney(comparison.interestSavingsDifference, 0),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreenContainer,
                                maxLines = 2,
                            )
                        }
                    }
                    if (isAvalanche) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Text(
                                text = stringResource(R.string.debt_optimal_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (isRecalculating) {
                    Text(
                        text = stringResource(R.string.debt_recalculating_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                stringResource(R.string.debt_target_date_header),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
            )
            Text(
                if (activeResult.totalMonths == 0) stringResource(R.string.debt_free_badge) else activeResult.debtFreeDate,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                stringResource(R.string.debt_free_in_months, activeResult.totalMonths, formatMoney(activeResult.totalMonths / 12.0, 1)),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = Color.Black.copy(alpha = 0.25f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.debt_total_interest), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            "$currencySymbol ${formatMoney(activeResult.totalInterestPaid, 0)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = Color.Black.copy(alpha = 0.25f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.debt_interest_saved), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            "$currencySymbol ${formatMoney(activeResult.interestSavedVsMinimumOnly, 0)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = IncomeGreenContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrategyGuideItem(strategy: DebtPayoffStrategy) {
    val prefix = if (strategy == DebtPayoffStrategy.AVALANCHE) "⚡" else "⛄"
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "$prefix ${stringResource(strategy.labelRes)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(R.string.debt_used_for, stringResource(strategy.whatItDoesRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.debt_why_useful, stringResource(strategy.whyUsefulRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MonthlyBudgetCard(
    totalMinPayment: Double,
    currentBudget: Double,
    currencySymbol: String,
    onBudgetChange: (Double) -> Unit,
) {
    val maxSlider = (totalMinPayment * 3.5).coerceAtLeast(totalMinPayment + 30000.0)
    var sliderValue by remember(currentBudget) { mutableFloatStateOf(currentBudget.toFloat()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(stringResource(R.string.debt_monthly_budget_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.debt_min_required, currencySymbol, formatMoney(totalMinPayment, 0)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = stringResource(R.string.debt_per_month, currencySymbol, formatMoney(currentBudget, 0)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Slider(
                value = sliderValue,
                onValueChange = {
                    sliderValue = it
                    onBudgetChange(it.toDouble())
                },
                valueRange = totalMinPayment.toFloat()..maxSlider.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(R.string.debt_min_label, currencySymbol, formatMoney(totalMinPayment, 0)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val accelerator = currentBudget - totalMinPayment
                if (accelerator > 0.0) {
                    Text(
                        stringResource(R.string.debt_accelerator_extra, currencySymbol, formatMoney(accelerator, 0)),
                        style = MaterialTheme.typography.labelSmall,
                        color = IncomeGreen,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    "$currencySymbol ${formatMoney(maxSlider, 0)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionPlanCard(
    payments: List<com.moneymanagement.app.data.DebtPaymentDetail>,
    currencySymbol: String,
    strategy: DebtPayoffStrategy,
) {
    if (payments.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.debt_allocations_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                stringResource(R.string.debt_allocations_sub, stringResource(strategy.labelRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            payments.forEachIndexed { index, p ->
                val isPriorityTarget = index == 0 && payments.size > 1 && p.amountPaid > (p.interestCharged + 50.0)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isPriorityTarget) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    p.debtName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                                if (isPriorityTarget) {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                    ) {
                                        Text(
                                            stringResource(R.string.debt_target_card_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 2,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(R.string.debt_remaining_label, currencySymbol, formatMoney(p.remainingBalance, 0)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Text(
                            text = "$currencySymbol ${formatMoney(p.amountPaid, 0)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isPriorityTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtCardItem(
    debt: Debt,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.errorContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (debt.debtType == "credit_card") Icons.Filled.CreditCard else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(debt.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = localizedDebtType(debt.debtType),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = soundClick(onEdit), modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = soundClick(onDelete), modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete), modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(stringResource(R.string.debt_balance_owed), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "$currencySymbol ${formatMoney(debt.balance, 2)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        stringResource(R.string.debt_apr_badge, formatMoney(debt.interestRateApr, 1)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.debt_min_due_mo), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "$currencySymbol ${formatMoney(debt.minPayment, 2)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtEditSheet(
    debt: Debt?,
    onDismiss: () -> Unit,
    onSave: (name: String, debtType: String, balance: Double, apr: Double, minPayment: Double, colorHex: String) -> Unit,
) {
    var name by remember { mutableStateOf(debt?.name ?: "") }
    var debtType by remember { mutableStateOf(debt?.debtType ?: "credit_card") }
    var balanceText by remember { mutableStateOf(debt?.balance?.takeIf { it > 0 }?.toString() ?: "") }
    var aprText by remember { mutableStateOf(debt?.interestRateApr?.toString() ?: "42.0") }
    var minPaymentText by remember { mutableStateOf(debt?.minPayment?.takeIf { it > 0 }?.toString() ?: "") }
    var selectedColor by remember { mutableStateOf(debt?.colorHex ?: "#EF4444") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    EditSheet(onDismiss = onDismiss) { dismiss ->
        Text(
            if (debt != null) stringResource(R.string.debt_dialog_edit_title) else stringResource(R.string.debt_dialog_add_title),
            style = MaterialTheme.typography.titleLarge,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.debt_field_name)) },
            placeholder = { Text(stringResource(R.string.debt_field_name_hint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        DropdownField(
            label = stringResource(R.string.debt_field_type),
            options = DEBT_TYPES.map { it.first },
            selected = debtType,
            labelOf = { typeKey -> DisplayNameMapper.debtTypeLabel(context, typeKey) },
            onSelect = { selectedType ->
                debtType = selectedType
                // Auto-suggest standard APR if changed
                if (debt == null) {
                    aprText = when (debtType) {
                        "credit_card" -> "42.0"
                        "personal_loan" -> "13.5"
                        "auto_loan" -> "8.5"
                        "student_loan" -> "9.0"
                        "mortgage" -> "8.25"
                        else -> "12.0"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        AmountField(
            label = stringResource(R.string.debt_field_balance),
            value = balanceText,
            onValueChange = { balanceText = it },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = aprText,
                onValueChange = { aprText = it },
                label = { Text(stringResource(R.string.debt_field_apr)) },
                placeholder = { Text(stringResource(R.string.debt_field_apr_hint)) },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )

            OutlinedTextField(
                value = minPaymentText,
                onValueChange = { minPaymentText = it },
                label = { Text(stringResource(R.string.debt_min_due_mo)) },
                placeholder = { Text(stringResource(R.string.debt_field_min_hint)) },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
        }

        if (errorText != null) {
            Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = soundClick(dismiss)) { Text(stringResource(R.string.action_cancel)) }
            Button(
                onClick = soundClick {
                    val bal = balanceText.toDoubleOrNull()
                    val apr = aprText.toDoubleOrNull()
                    val minDue = minPaymentText.toDoubleOrNull() ?: if (bal != null) (bal * 0.05).coerceAtLeast(500.0) else 0.0

                    when {
                        name.isBlank() -> errorText = context.getString(R.string.debt_error_name)
                        bal == null || bal <= 0.0 -> errorText = context.getString(R.string.debt_error_balance)
                        apr == null || apr < 0.0 -> errorText = context.getString(R.string.debt_error_apr)
                        else -> {
                            onSave(name.trim(), debtType, bal, apr, minDue, selectedColor)
                            dismiss()
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (debt != null) stringResource(R.string.action_save_changes) else stringResource(R.string.debt_add_cta))
            }
        }
    }
}
