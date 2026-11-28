package com.moneymanagement.app.ui.debts

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Button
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Debt
import com.moneymanagement.app.data.DebtPayoffStrategy
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.StrategyComparison
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProPausedBanner
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen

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

    val debts by viewModel.debts.collectAsState()
    val strategy by viewModel.selectedStrategy.collectAsState()
    val comparison by viewModel.comparison.collectAsState()
    val currencySymbol by AppSettings.currencySymbol.collectAsState()
    val entitlement by EntitlementManager.status.collectAsState()
    val launchPaywall = LocalPaywallLauncher.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<Debt?>(null) }
    var deletingDebt by remember { mutableStateOf<Debt?>(null) }

    val gateDebtAction: (() -> Unit) -> Unit = { action ->
        if (entitlement.hasProAccess) action() else launchPaywall(ProFeatureHighlight.DEBT_PAYOFF)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Debt Payoff Planner") },
                navigationIcon = {
                    IconButton(onClick = soundClick(onBack)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = soundClick {
                            gateDebtAction {
                                viewModel.syncFromCreditCards { count ->
                                    val msg = if (count > 0) "Synced $count cards into debt planner!" else "Credit cards are already in sync."
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = "Sync Cards")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = soundClick { gateDebtAction { showAddDialog = true } },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add Debt / Loan") },
            )
        },
    ) { innerPadding ->
        if (debts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!entitlement.hasProAccess) {
                        ProPausedBanner(
                            title = "Debt Payoff Planner · Pro",
                            subtitle = "Compare Avalanche vs. Snowball payoff timelines and sync credit cards with Aura Pro.",
                            onUnlockClick = { launchPaywall(ProFeatureHighlight.DEBT_PAYOFF) },
                        )
                    }
                    EmptyState(
                        icon = Icons.Filled.MoneyOff,
                        title = "No Debts Tracked",
                        subtitle = "Track credit card balances and personal loans, or import your tracked credit cards to simulate your fastest debt-free date using Snowball & Avalanche strategies.",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = soundClick {
                                gateDebtAction {
                                    viewModel.syncFromCreditCards { count ->
                                        val msg = if (count > 0) "Imported $count cards!" else "No credit cards with positive balance found."
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Import from Credit Cards")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!entitlement.hasProAccess) {
                    item {
                        ProPausedBanner(
                            title = "Debt Payoff Planner Read-Only",
                            subtitle = "Your tracked debts stay visible. Unlock Pro to edit debts, sync cards, or adjust payoff sliders.",
                            onUnlockClick = { launchPaywall(ProFeatureHighlight.DEBT_PAYOFF) },
                        )
                    }
                }
                // Strategy Selector
                item {
                    TypeSegmentedControl(
                        options = listOf("avalanche", "snowball"),
                        selected = if (strategy == DebtPayoffStrategy.AVALANCHE) "avalanche" else "snowball",
                        onSelect = {
                            gateDebtAction {
                                viewModel.setStrategy(if (it == "avalanche") DebtPayoffStrategy.AVALANCHE else DebtPayoffStrategy.SNOWBALL)
                            }
                        },
                        labels = mapOf(
                            "avalanche" to "⚡ Avalanche (Highest APR)",
                            "snowball" to "⛄ Snowball (Smallest Balance)",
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
                        )
                    }

                    // Monthly Payment Accelerator Slider
                    item {
                        MonthlyBudgetCard(
                            totalMinPayment = comp.totalMinPaymentRequired,
                            currentBudget = comp.monthlyBudget,
                            currencySymbol = currencySymbol,
                            onBudgetChange = { newBudget ->
                                gateDebtAction { viewModel.setMonthlyBudget(newBudget) }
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
                            text = "Your Debts & Loans (${debts.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(
                            onClick = soundClick {
                                gateDebtAction {
                                    viewModel.syncFromCreditCards { count ->
                                        val msg = if (count > 0) "Synced $count cards!" else "All cards already up to date."
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync Cards")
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

    if (showAddDialog) {
        DebtEditSheet(
            debt = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, type, balance, apr, minPay, color ->
                viewModel.addDebt(name, type, balance, apr, minPay, color)
                showAddDialog = false
                Toast.makeText(context, "Debt added to planner", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "Debt updated", Toast.LENGTH_SHORT).show()
            },
        )
    }

    deletingDebt?.let { debt ->
        ConfirmDeleteDialog(
            message = "Remove '${debt.name}' from your debt payoff plan?",
            onConfirm = {
                viewModel.deleteDebt(debt.id)
                deletingDebt = null
                Toast.makeText(context, "Debt removed", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { deletingDebt = null },
        )
    }
}

@Composable
private fun StrategyHeroCard(
    comparison: StrategyComparison,
    currentStrategy: DebtPayoffStrategy,
    currencySymbol: String,
) {
    val activeResult = if (currentStrategy == DebtPayoffStrategy.AVALANCHE) comparison.avalanche else comparison.snowball
    val isAvalanche = currentStrategy == DebtPayoffStrategy.AVALANCHE
    val cardColor = if (isAvalanche) Color(0xFF1E3A8A) else Color(0xFF0F766E)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(cardColor, cardColor.copy(alpha = 0.85f))),
                    RoundedCornerShape(20.dp),
                )
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = if (isAvalanche) "⚡ Avalanche Mode" else "⛄ Snowball Mode",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                if (comparison.interestSavingsDifference > 100.0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IncomeGreen.copy(alpha = 0.35f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Avalanche saves $currencySymbol ${formatMoney(comparison.interestSavingsDifference, 0)} more",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA7F3D0),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "DEBT-FREE TARGET DATE",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
            )
            Text(
                activeResult.debtFreeDate,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                "Debt-free in ${activeResult.totalMonths} months (${formatMoney(activeResult.totalMonths / 12.0, 1)} years)",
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
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Total Interest", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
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
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Interest Saved", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            "$currencySymbol ${formatMoney(activeResult.interestSavedVsMinimumOnly, 0)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA7F3D0),
                        )
                    }
                }
            }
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Monthly Debt Payoff Budget", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Min required: $currencySymbol ${formatMoney(totalMinPayment, 0)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "$currencySymbol ${formatMoney(currentBudget, 0)}/mo",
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
                    "Min ($currencySymbol ${formatMoney(totalMinPayment, 0)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val accelerator = currentBudget - totalMinPayment
                if (accelerator > 0.0) {
                    Text(
                        "+$currencySymbol ${formatMoney(accelerator, 0)} accelerator extra",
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

@Composable
private fun ActionPlanCard(
    payments: List<com.moneymanagement.app.data.DebtPaymentDetail>,
    currencySymbol: String,
    strategy: DebtPayoffStrategy,
) {
    if (payments.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "This Month's Payment Allocations",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                "Pay the exact amounts below this month to stay on the fastest track under ${strategy.label}:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            payments.forEachIndexed { index, p ->
                val isPriorityTarget = index == 0 && payments.size > 1 && p.amountPaid > (p.interestCharged + 50.0)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPriorityTarget) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.debtName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                if (isPriorityTarget) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            "Target Card",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Remaining: $currencySymbol ${formatMoney(p.remainingBalance, 0)}",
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
        shape = RoundedCornerShape(16.dp),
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
                            text = DEBT_TYPES.find { it.first == debt.debtType }?.second ?: debt.debtType,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = soundClick(onEdit), modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = soundClick(onDelete), modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp))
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
                    Text("Balance Owed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "$currencySymbol ${formatMoney(debt.balance, 2)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        "${formatMoney(debt.interestRateApr, 1)}% APR",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Min Due / Mo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    EditSheet(onDismiss = onDismiss) { dismiss ->
        Text(
            if (debt != null) "Edit Debt / Loan" else "Add Debt / Loan",
            style = MaterialTheme.typography.titleLarge,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Debt / Loan Name") },
            placeholder = { Text("e.g. HDFC Credit Card, Car Loan") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        DropdownField(
            label = "Debt Type",
            options = DEBT_TYPES.map { it.second },
            selected = DEBT_TYPES.find { it.first == debtType }?.second ?: "Credit Card",
            onSelect = { selectedLabel ->
                debtType = DEBT_TYPES.find { it.second == selectedLabel }?.first ?: "credit_card"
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
            label = "Current Outstanding Balance",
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
                label = { Text("Annual APR %") },
                placeholder = { Text("42.0") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )

            OutlinedTextField(
                value = minPaymentText,
                onValueChange = { minPaymentText = it },
                label = { Text("Min Due / Mo") },
                placeholder = { Text("Auto") },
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
            TextButton(onClick = soundClick(dismiss)) { Text("Cancel") }
            Button(
                onClick = soundClick {
                    val bal = balanceText.toDoubleOrNull()
                    val apr = aprText.toDoubleOrNull()
                    val minDue = minPaymentText.toDoubleOrNull() ?: if (bal != null) (bal * 0.05).coerceAtLeast(500.0) else 0.0

                    when {
                        name.isBlank() -> errorText = "Enter a name"
                        bal == null || bal <= 0.0 -> errorText = "Enter a valid balance"
                        apr == null || apr < 0.0 -> errorText = "Enter a valid APR percentage"
                        else -> {
                            onSave(name.trim(), debtType, bal, apr, minDue, selectedColor)
                            dismiss()
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Save")
            }
        }
    }
}
