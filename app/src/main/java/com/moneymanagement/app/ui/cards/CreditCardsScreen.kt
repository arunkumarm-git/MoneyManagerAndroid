package com.moneymanagement.app.ui.cards

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.CreditCardFormDraft
import com.moneymanagement.app.settings.FormDraftStore
import com.moneymanagement.app.ui.common.AmountField
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.DropdownField
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.FormDiscardDraftDialog
import com.moneymanagement.app.ui.common.FormDraftRestoredBanner
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.OptionalAppDatePickerField
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedTransactionItemDate
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProFeatureLockedScreen
import com.moneymanagement.app.ui.recurring.RecurringOrEmiEditorSheet
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import com.moneymanagement.app.ui.theme.tabular
import com.moneymanagement.app.ui.transactions.TransactionDialog
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val CARD_COLORS = listOf(
    "#1E293B" to "Midnight Slate",
    "#1E3A8A" to "Royal Navy",
    "#065F46" to "Emerald Dark",
    "#831843" to "Burgundy Wine",
    "#4C1D95" to "Deep Violet",
    "#78350F" to "Copper Bronze",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditCardsScreen(
    repository: MoneyRepository,
    onBack: () -> Unit,
    onNavigateToDebtPayoff: () -> Unit = {},
) {
    val context = LocalContext.current
    val viewModel: CreditCardsViewModel = viewModel(
        factory = GenericViewModelFactory { CreditCardsViewModel(repository) }
    )

    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val frameworkSnapshot by viewModel.frameworkSnapshot.collectAsStateWithLifecycle()
    val availableTags by viewModel.availableTags.collectAsStateWithLifecycle()
    val recurringTransactions by viewModel.recurringTransactions.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val ccUtilThreshold by AppSettings.ccUtilizationThreshold.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showHowAlertsWorkDialog by rememberSaveable { mutableStateOf(false) }
    var editingCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingCard by remember { mutableStateOf<CreditCard?>(null) }
    var payingCard by remember { mutableStateOf<CreditCard?>(null) }
    var purchasingCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var purchasingInitialMode by rememberSaveable { mutableStateOf(CardPaymentMode.SINGLE) }
    var detailCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailInitialTab by rememberSaveable { mutableStateOf(CardDetailTab.ACTIVITY) }
    var editingCardTxn by remember { mutableStateOf<TransactionRow?>(null) }
    var deletingCardTxn by remember { mutableStateOf<TransactionRow?>(null) }
    var convertingToEmiTxn by remember { mutableStateOf<TransactionRow?>(null) }
    var addingScheduleForCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var addingScheduleKind by rememberSaveable { mutableStateOf(RecurringTransaction.SCHEDULE_KIND_EMI) }
    var editingSchedule by remember { mutableStateOf<RecurringTransaction?>(null) }
    var deletingSchedule by remember { mutableStateOf<RecurringTransaction?>(null) }

    val gateCardEdit: (() -> Unit) -> Unit = { action ->
        if (entitlement.hasProAccess) action() else launchPaywall(ProFeatureHighlight.CREDIT_CARDS)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.cc_title)) },
                navigationIcon = {
                    IconButton(onClick = soundClick(onBack)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (entitlement.hasProAccess) {
                        IconButton(onClick = soundClick(onNavigateToDebtPayoff)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = stringResource(R.string.cc_debt_planner_cd))
                        }
                    }
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.cc_how_alerts_cd),
                        onClick = { showHowAlertsWorkDialog = true },
                    )
                },
            )
        },
        floatingActionButton = {
            if (entitlement.hasProAccess) {
                ExtendedFloatingActionButton(
                    onClick = soundClick { gateCardEdit { showAddDialog = true } },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.cc_add_cta)) },
                )
            }
        },
    ) { innerPadding ->
        if (!entitlement.hasProAccess) {
            ProFeatureLockedScreen(
                feature = ProFeatureHighlight.CREDIT_CARDS,
                icon = Icons.Filled.CreditCard,
                bullets = listOf(
                    stringResource(R.string.cc_locked_b1),
                    stringResource(R.string.cc_locked_b2),
                    stringResource(R.string.cc_locked_b3),
                ),
                savedDataNote = if (cards.isNotEmpty()) {
                    pluralStringResource(R.plurals.cc_locked_saved_note, cards.size, cards.size)
                } else {
                    null
                },
                onUnlockClick = { launchPaywall(ProFeatureHighlight.CREDIT_CARDS) },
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
            if (cards.isEmpty()) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EmptyState(
                        icon = Icons.Filled.CreditCard,
                        title = stringResource(R.string.cc_empty_title),
                        subtitle = stringResource(R.string.cc_empty_sub),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "portfolio-summary") {
                        PortfolioSummaryCard(
                            cards = cards,
                            recurringTransactions = recurringTransactions,
                            currencySymbol = currencySymbol,
                        )
                    }

                    item(key = "which-card-helper") {
                        WhichCardSuggestionHelper(
                            cards = cards,
                            recurringTransactions = recurringTransactions,
                            currencySymbol = currencySymbol,
                            utilizationThresholdPct = ccUtilThreshold,
                            onUseCard = { selectedId ->
                                purchasingInitialMode = CardPaymentMode.SINGLE
                                purchasingCardId = selectedId
                            },
                        )
                    }

                    // Debt Payoff Planner Banner
                    item(key = "debt-banner") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = soundClick(onNavigateToDebtPayoff)),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        stringResource(R.string.cc_debt_banner_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                    Text(
                                        stringResource(R.string.cc_debt_banner_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = soundClick(onNavigateToDebtPayoff),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.cc_plan_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    items(cards, key = { it.id }) { card ->
                        val cardSchedules = remember(recurringTransactions, card.id) {
                            recurringTransactions.filter { it.creditCardId == card.id }
                        }
                        CreditCardItem(
                            card = card,
                            accounts = accounts,
                            transactions = transactions,
                            cardSchedules = cardSchedules,
                            currencySymbol = currencySymbol,
                            ccUtilThreshold = ccUtilThreshold,
                            onOpenDetail = { tab ->
                                detailInitialTab = tab
                                detailCardId = card.id
                            },
                            onUseCard = {
                                purchasingInitialMode = CardPaymentMode.SINGLE
                                purchasingCardId = card.id
                            },
                            onPay = { payingCard = card },
                            onEdit = { gateCardEdit { editingCardId = card.id } },
                            onDelete = { deletingCard = card },
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CreditCardDialog(
            card = null,
            accounts = accounts,
            onDismiss = { showAddDialog = false },
            onSave = { cardName, bankName, last4, limit, balance, totalDue, minDue, dueDate, billingDay, colorHex, linkedAccId ->
                viewModel.addCreditCard(cardName, bankName, last4, limit, balance, totalDue, minDue, dueDate, billingDay, colorHex, linkedAccId)
                showAddDialog = false
                Toast.makeText(context, context.getString(R.string.cc_added_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    val editingCard = remember(editingCardId, cards) {
        editingCardId?.let { id -> cards.find { it.id == id } }
    }
    editingCard?.let { card ->
        CreditCardDialog(
            card = card,
            accounts = accounts,
            onDismiss = { editingCardId = null },
            onSave = { cardName, bankName, last4, limit, balance, totalDue, minDue, dueDate, billingDay, colorHex, linkedAccId ->
                viewModel.updateCreditCard(card.id, cardName, bankName, last4, limit, balance, totalDue, minDue, dueDate, card.isPaid, billingDay, colorHex, linkedAccId, notifyContext = context)
                editingCardId = null
                Toast.makeText(context, context.getString(R.string.cc_updated_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    val detailCard = remember(detailCardId, cards) {
        detailCardId?.let { id -> cards.find { it.id == id } }
    }
    detailCard?.let { card ->
        CardDetailSheet(
            card = card,
            accounts = accounts,
            transactions = transactions,
            categories = categories,
            cardSchedules = recurringTransactions.filter { it.creditCardId == card.id },
            currencySymbol = currencySymbol,
            ccUtilThreshold = ccUtilThreshold,
            initialTab = detailInitialTab,
            onDismiss = { detailCardId = null },
            onUseCard = { mode ->
                purchasingInitialMode = mode
                purchasingCardId = card.id
            },
            onPayBill = { payingCard = card },
            onTogglePaid = { isPaid ->
                viewModel.markBillPaid(card.id, isPaid)
                val msg = if (isPaid) {
                    context.getString(R.string.cc_marked_paid_toast)
                } else {
                    context.getString(R.string.cc_marked_unpaid_toast)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onEditCard = { gateCardEdit { editingCardId = card.id } },
            onDeleteCard = { deletingCard = card },
            onEditTransaction = { row -> editingCardTxn = row },
            onDeleteTransaction = { row -> deletingCardTxn = row },
            onConvertTransactionToEmi = { row -> gateCardEdit { convertingToEmiTxn = row } },
            onAddSchedule = { defaultKind ->
                gateCardEdit {
                    addingScheduleKind = defaultKind
                    addingScheduleForCardId = card.id
                }
            },
            onEditSchedule = { item -> gateCardEdit { editingSchedule = item } },
            onDeleteSchedule = { item -> deletingSchedule = item },
            onToggleScheduleActive = { item, active ->
                gateCardEdit { viewModel.toggleRecurringActive(item.id, active) }
            },
            onRecordInstallmentNow = { item ->
                gateCardEdit {
                    viewModel.recordRecurringInstallmentNow(item, notifyContext = context)
                    Toast.makeText(
                        context,
                        context.getString(R.string.recurring_logged_toast),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
    }

    val purchasingCard = remember(purchasingCardId, cards) {
        purchasingCardId?.let { id -> cards.find { it.id == id } }
    }
    purchasingCard?.let { card ->
        TransactionDialog(
            accounts = accounts,
            categories = categories,
            creditCards = cards,
            initial = null,
            initialType = "expense",
            initialPaySource = "card",
            initialCreditCardId = card.id,
            frameworkSnapshot = frameworkSnapshot,
            availableTags = availableTags,
            recurringTransactions = recurringTransactions,
            initialCardPaymentMode = purchasingInitialMode,
            onDismiss = { purchasingCardId = null },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags ->
                viewModel.addTransaction(accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags, notifyContext = context)
                AppSettings.incrementTransactionCountForReview()
            },
            onSaveRecurring = { draft ->
                viewModel.addCardRecurringSchedule(draft)
            },
        )
    }

    editingCardTxn?.let { row ->
        TransactionDialog(
            accounts = accounts,
            categories = categories,
            creditCards = cards,
            initial = row,
            frameworkSnapshot = frameworkSnapshot,
            availableTags = availableTags,
            recurringTransactions = recurringTransactions,
            onDismiss = { editingCardTxn = null },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags ->
                viewModel.updateTransaction(
                    id = row.txn.id,
                    accountId = accountId,
                    type = type,
                    amount = amount,
                    txnDate = txnDate,
                    categoryId = categoryId,
                    toAccountId = toAccountId,
                    creditCardId = creditCardId,
                    note = note,
                    tags = tags,
                    notifyContext = context,
                )
            },
        )
    }

    deletingCardTxn?.let { row ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.txns_delete_title),
            message = stringResource(R.string.txns_delete_message),
            confirmLabel = stringResource(R.string.txns_delete_confirm),
            onConfirm = {
                viewModel.deleteTransaction(row.txn.id)
                deletingCardTxn = null
            },
            onDismiss = { deletingCardTxn = null },
        )
    }

    convertingToEmiTxn?.let { row ->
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

    deletingCard?.let { card ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.cc_delete_title),
            message = stringResource(R.string.cc_delete_message, card.cardName),
            confirmLabel = stringResource(R.string.cc_delete_confirm),
            onConfirm = {
                viewModel.deleteCard(card.id)
                deletingCard = null
                Toast.makeText(context, context.getString(R.string.cc_deleted_toast), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { deletingCard = null },
        )
    }

    payingCard?.let { card ->
        val cardSchedules = remember(recurringTransactions, card.id) {
            recurringTransactions.filter { it.creditCardId == card.id }
        }
        PayBillDialog(
            card = card,
            accounts = accounts,
            transactions = transactions,
            cardSchedules = cardSchedules,
            onDismiss = { payingCard = null },
            onConfirmPay = { fromAccountId, amount, settledEmiIds ->
                viewModel.markBillPaid(card.id, true, fromAccountId, amount, settledEmiIds)
                payingCard = null
                Toast.makeText(context, context.getString(R.string.cc_bill_paid_toast), Toast.LENGTH_SHORT).show()
            },
            onMarkSettledExternal = { settledEmiIds ->
                viewModel.markBillPaid(card.id, true, settledEmiIds = settledEmiIds)
                payingCard = null
                Toast.makeText(context, context.getString(R.string.cc_bill_settled_external_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (addingScheduleForCardId != null || editingSchedule != null) {
        RecurringOrEmiEditorSheet(
            item = editingSchedule,
            accounts = accounts,
            creditCards = cards,
            categories = categories,
            currencySymbol = currencySymbol,
            defaultCreditCardId = editingSchedule?.creditCardId ?: addingScheduleForCardId,
            defaultScheduleKind = editingSchedule?.scheduleKind ?: addingScheduleKind,
            recurringTransactions = recurringTransactions,
            onDismiss = {
                addingScheduleForCardId = null
                editingSchedule = null
            },
            onSave = { draft ->
                val current = editingSchedule
                if (current != null) {
                    viewModel.updateCardRecurringSchedule(current.id, draft)
                } else {
                    viewModel.addCardRecurringSchedule(draft)
                }
                addingScheduleForCardId = null
                editingSchedule = null
                Toast.makeText(context, context.getString(R.string.cc_schedule_saved_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    deletingSchedule?.let { schedule ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.recurring_delete_title),
            message = stringResource(R.string.recurring_delete_message),
            onDismiss = { deletingSchedule = null },
            onConfirm = {
                viewModel.deleteRecurringSchedule(schedule.id)
                deletingSchedule = null
            },
        )
    }

    if (showHowAlertsWorkDialog) {
        AlertDialog(
            onDismissRequest = { showHowAlertsWorkDialog = false },
            icon = {
                Icon(
                    Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = {
                Text(stringResource(R.string.cc_how_title), fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        stringResource(R.string.cc_how_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                stringResource(R.string.cc_how_due_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(stringResource(R.string.cc_how_due_1), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.cc_how_due_2), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.cc_how_due_3), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.cc_how_due_4), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                stringResource(R.string.cc_how_exp_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(stringResource(R.string.cc_how_exp_1), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.cc_how_exp_2), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.cc_how_exp_3), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                stringResource(R.string.cc_how_util_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed,
                            )
                            Text(stringResource(R.string.cc_how_util_body), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = soundClick { showHowAlertsWorkDialog = false }) {
                    Text(stringResource(R.string.action_got_it))
                }
            },
        )
    }
}

@Composable
private fun PortfolioSummaryCard(
    cards: List<CreditCard>,
    recurringTransactions: List<RecurringTransaction>,
    currencySymbol: String,
) {
    val totalAvailable = remember(cards, recurringTransactions) {
        cards.sumOf { Calculations.getCreditCardAvailableLimit(it, recurringTransactions) }
    }
    val totalUsed = remember(cards, recurringTransactions) {
        cards.sumOf { Calculations.calculateCardEffectiveUsed(it, recurringTransactions) }
    }
    val totalDue = remember(cards) {
        cards.sumOf { if (!it.isPaid && it.totalDue > 0.0) it.totalDue else 0.0 }
    }
    val activeEmiMonthly = remember(recurringTransactions) {
        recurringTransactions
            .filter { it.creditCardId != null && it.isActive && it.isEmi && it.remainingInstallments > 0 }
            .sumOf { it.amount }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.cc_portfolio_summary_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryMetricTile(
                    label = stringResource(R.string.cc_portfolio_available),
                    value = "$currencySymbol ${formatMoney(totalAvailable, 0)}",
                    valueColor = IncomeGreen,
                    modifier = Modifier.weight(1f),
                )
                SummaryMetricTile(
                    label = stringResource(R.string.cc_portfolio_used),
                    value = "$currencySymbol ${formatMoney(totalUsed, 0)}",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryMetricTile(
                    label = stringResource(R.string.cc_portfolio_due),
                    value = "$currencySymbol ${formatMoney(totalDue, 0)}",
                    valueColor = if (totalDue > 0.0) ExpenseRed else IncomeGreen,
                    modifier = Modifier.weight(1f),
                )
                SummaryMetricTile(
                    label = stringResource(R.string.cc_portfolio_emi_monthly),
                    value = "$currencySymbol ${formatMoney(activeEmiMonthly, 0)}",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WhichCardSuggestionHelper(
    cards: List<CreditCard>,
    recurringTransactions: List<RecurringTransaction>,
    currencySymbol: String,
    utilizationThresholdPct: Int,
    onUseCard: (Long) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var spendText by rememberSaveable { mutableStateOf("") }
    val plannedAmount = spendText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val topCard = remember(cards, plannedAmount, utilizationThresholdPct, recurringTransactions, currencySymbol) {
        Calculations.rankCreditCardsForSpend(
            cards = cards,
            spendAmount = plannedAmount,
            utilizationThresholdPct = utilizationThresholdPct,
            recurringTransactions = recurringTransactions,
            currencySymbol = currencySymbol,
        ).firstOrNull()?.card
    }
    var selectedCardId by remember(cards, topCard?.id) {
        mutableStateOf(topCard?.id ?: cards.firstOrNull()?.id)
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = soundClick { expanded = !expanded }),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cc_suggest_helper_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = topCard?.let {
                            "${it.cardName} · ${
                                stringResource(
                                    R.string.txn_cc_avail_short,
                                    currencySymbol,
                                    formatMoney(Calculations.getCreditCardAvailableLimit(it, recurringTransactions), 0),
                                )
                            }"
                        } ?: stringResource(R.string.cc_suggest_helper_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                )
            }

            AnimatedVisibility(visible = expanded && !LocalReducedMotion.current || expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AmountField(
                        label = stringResource(R.string.cc_suggest_amount_hint, currencySymbol),
                        value = spendText,
                        onValueChange = { spendText = it },
                        imeAction = ImeAction.Done,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    CardSuggestionPicker(
                        cards = cards,
                        selectedCardId = selectedCardId,
                        onSelectCard = { selectedCardId = it },
                        plannedAmount = plannedAmount,
                        currencySymbol = currencySymbol,
                        recurringTransactions = recurringTransactions,
                        utilizationThresholdPct = utilizationThresholdPct,
                    )
                    val targetCard = cards.find { it.id == selectedCardId } ?: topCard
                    if (targetCard != null) {
                        Button(
                            onClick = soundClick { onUseCard(targetCard.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("${stringResource(R.string.cc_use_card_cta)}: ${targetCard.cardName}")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreditCardItem(
    card: CreditCard,
    accounts: List<Account>,
    transactions: List<TransactionRow>,
    cardSchedules: List<RecurringTransaction>,
    currencySymbol: String,
    ccUtilThreshold: Int,
    onOpenDetail: (CardDetailTab) -> Unit,
    onUseCard: () -> Unit,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val cardColor = parseHexColor(card.colorHex)
    val risk = Calculations.evaluateCreditCardRisk(card, accounts, transactions, ccUtilThreshold, cardSchedules)
    val daysUntilDue = calculateDaysUntil(card.dueDate)
    val interestFreeDays = remember(card.billingCycleDay) {
        Calculations.calculateInterestFreeDaysRemaining(card.billingCycleDay)
    }
    val activeEmiCount = remember(cardSchedules) {
        cardSchedules.count { it.isEmi && it.isActive && it.remainingInstallments > 0 }
    }
    val activeMonthlyCount = remember(cardSchedules) {
        cardSchedules.count { !it.isEmi && it.isActive }
    }
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = soundClick { onOpenDetail(CardDetailTab.ACTIVITY) }),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(cardColor, cardColor.copy(alpha = 0.88f)),
                    ),
                    RoundedCornerShape(20.dp),
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (risk.isOverLimit) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = lerp(ExpenseRed, Color.Black, 0.55f).copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = lerp(ExpenseRed, Color.White, 0.45f), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(
                                R.string.cc_over_limit_banner,
                                currencySymbol,
                                formatMoney(risk.overLimitAmount, 0),
                                (risk.utilizationPct * 100).toInt(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            } else if (risk.isBankDeficit) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = lerp(AmberWarning, Color.Black, 0.60f).copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = lerp(AmberWarning, Color.White, 0.50f), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        val linkedName = risk.linkedAccountName?.let { localizedAccountName(it) }
                            ?: stringResource(R.string.cc_linked_account_fallback)
                        Text(
                            stringResource(
                                R.string.cc_low_bank_banner,
                                linkedName,
                                currencySymbol,
                                formatMoney(risk.linkedAccountBalance ?: 0.0, 0),
                                formatMoney(risk.deficitAmount, 0),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }

            // Header Row: Bank/Name/Last4 + Interest-Free Cycle Pill + >=48dp Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = card.bankName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (!card.lastFourDigits.isNullOrBlank()) {
                            "${card.cardName} ••${card.lastFourDigits}"
                        } else {
                            card.cardName
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (interestFreeDays != null) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.cc_cycle_window_pill, interestFreeDays),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = soundClick { menuOpen = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.common_more_options),
                            tint = Color.White,
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.cc_view_activity_cta)) },
                            leadingIcon = { Icon(Icons.Filled.ReceiptLong, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onOpenDetail(CardDetailTab.ACTIVITY) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete)) },
                            leadingIcon = {
                                Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = soundClick { menuOpen = false; onDelete() },
                        )
                    }
                }
            }

            // Segmented Utilization Section (Regular Used + EMI Blocked vs Limit)
            if (card.creditLimit > 0.0) {
                val regularRatio = (card.currentBalance / card.creditLimit).coerceIn(0.0, 1.0).toFloat()
                val blockedRatio = (risk.blockedEmiBalance / card.creditLimit)
                    .coerceIn(0.0, (1.0f - regularRatio).toDouble())
                    .toFloat()
                val regularColor = when {
                    risk.isOverLimit || risk.isHighUtilization -> ExpenseRed
                    risk.utilizationPct >= (ccUtilThreshold / 100.0) * 0.65 -> AmberWarning
                    else -> IncomeGreen
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val avail = Calculations.getCreditCardAvailableLimit(card, cardSchedules)
                        Text(
                            text = stringResource(
                                R.string.txn_cc_avail_short,
                                currencySymbol,
                                formatMoney(avail, 0),
                            ),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(
                                R.string.cc_limit_label,
                                currencySymbol,
                                formatMoney(card.creditLimit, 0),
                            ),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                    ) {
                        if (regularRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(regularRatio.coerceAtLeast(0.001f))
                                    .background(regularColor),
                            )
                        }
                        if (blockedRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(blockedRatio.coerceAtLeast(0.001f))
                                    .background(AmberWarning.copy(alpha = 0.9f)),
                            )
                        }
                        val freeWeight = (1f - regularRatio - blockedRatio).coerceAtLeast(0f)
                        if (freeWeight > 0f) {
                            Spacer(modifier = Modifier.weight(freeWeight))
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (risk.blockedEmiBalance > 0.0) {
                                stringResource(
                                    R.string.cc_regular_used_legend,
                                    currencySymbol,
                                    formatMoney(card.currentBalance, 0),
                                )
                            } else {
                                stringResource(
                                    R.string.cc_used_label,
                                    currencySymbol,
                                    formatMoney(card.currentBalance, 0),
                                )
                            },
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        if (risk.blockedEmiBalance > 0.0) {
                            Text(
                                text = stringResource(
                                    R.string.cc_emi_blocked_legend,
                                    currencySymbol,
                                    formatMoney(risk.blockedEmiBalance, 0),
                                ),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = lerp(AmberWarning, Color.White, 0.4f),
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AmberWarning.copy(alpha = 0.24f),
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = soundClick(onEdit)),
                ) {
                    Text(
                        text = stringResource(R.string.cc_needs_limit_review_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Crisp Bill Status & Active Plans Summary
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = Color.Black.copy(alpha = 0.24f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                stringResource(R.string.cc_total_bill_due),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                            Text(
                                "$currencySymbol ${formatMoney(card.totalDue, 2)}",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                stringResource(R.string.cc_due_date_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                            Text(
                                card.dueDate?.let { localizedTransactionItemDate(it) }
                                    ?: stringResource(R.string.cc_due_not_set),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            if (card.isPaid) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = IncomeGreen.copy(alpha = 0.28f),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.cc_paid_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = lerp(IncomeGreen, Color.White, 0.35f),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            } else if (daysUntilDue != null) {
                                val dueTag = when {
                                    daysUntilDue < 0 -> stringResource(R.string.cc_overdue_tag, (-daysUntilDue).toInt())
                                    daysUntilDue == 0L -> stringResource(R.string.cc_due_today_tag)
                                    daysUntilDue == 1L -> stringResource(R.string.cc_due_tomorrow_tag)
                                    else -> stringResource(R.string.cc_due_in_tag, daysUntilDue.toInt())
                                }
                                Text(
                                    text = dueTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (daysUntilDue <= 2L) lerp(ExpenseRed, Color.White, 0.45f) else Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    if (activeEmiCount > 0 || activeMonthlyCount > 0) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.extraSmall)
                                .clickable(onClick = soundClick { onOpenDetail(CardDetailTab.PLANS) }),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.cc_activity_summary_pill,
                                    activeEmiCount,
                                    activeMonthlyCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Two Clean Primary Actions (>=48dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = soundClick(onUseCard),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = cardColor,
                    ),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.cc_use_card_cta),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val showPayBill = !card.isPaid && (card.totalDue > 0.0 || card.currentBalance > 0.0 || risk.blockedEmiBalance > 0.0)
                OutlinedButton(
                    onClick = soundClick {
                        if (showPayBill) onPay() else onOpenDetail(CardDetailTab.ACTIVITY)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                ) {
                    Icon(
                        imageVector = if (showPayBill) Icons.Filled.Payment else Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(
                            when {
                                !card.isPaid && card.totalDue > 0.0 -> R.string.cc_pay_bill_cta
                                showPayBill -> R.string.cc_pay_card_cta
                                else -> R.string.cc_view_activity_cta
                            }
                        ),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private enum class PayBillPreset {
    PURCHASES_PLUS_EMI,
    STATEMENT_DUE,
    MIN_DUE,
    FULL_BALANCE,
    CUSTOM,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PayBillDialog(
    card: CreditCard,
    accounts: List<Account>,
    transactions: List<TransactionRow>,
    cardSchedules: List<RecurringTransaction>,
    onDismiss: () -> Unit,
    onConfirmPay: (fromAccountId: Long?, amount: Double, settledEmiIds: List<Long>) -> Unit,
    onMarkSettledExternal: (settledEmiIds: List<Long>) -> Unit,
) {
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val breakdown = remember(card, cardSchedules) {
        Calculations.calculateCreditCardBillBreakdown(card, cardSchedules)
    }
    var selectedEmiIds by remember(card.id, breakdown.activeEmis) {
        mutableStateOf(breakdown.activeEmis.map { it.id }.toSet())
    }
    val selectedEmiTotal = breakdown.activeEmis
        .filter { it.id in selectedEmiIds }
        .sumOf { kotlin.math.abs(it.amount) }
    val purchasesPlusEmiAmount = breakdown.regularSpendBalance + selectedEmiTotal

    val hasStatementDue = !card.isPaid && card.totalDue > 0.0
    val hasMinDue = !card.isPaid && card.minDue > 0.0
    val hasActiveEmis = breakdown.activeEmis.isNotEmpty()
    val defaultPayAmount = when {
        hasStatementDue -> card.totalDue
        hasActiveEmis -> purchasesPlusEmiAmount
        else -> card.currentBalance
    }
    val initialPreset = when {
        hasStatementDue -> PayBillPreset.STATEMENT_DUE
        hasActiveEmis -> PayBillPreset.PURCHASES_PLUS_EMI
        card.currentBalance > 0.0 -> PayBillPreset.FULL_BALANCE
        else -> PayBillPreset.CUSTOM
    }

    var selectedPreset by remember(card.id) { mutableStateOf(initialPreset) }
    var selectedAccountId by remember(card.id) {
        mutableStateOf(
            card.linkedAccountId?.takeIf { id -> accounts.any { it.id == id } }
                ?: preferredDefaultAccount(accounts)?.id
        )
    }
    var payAmountText by remember(card.id) { mutableStateOf(formatEditableAmount(defaultPayAmount)) }
    var showDeficitConfirmDialog by remember(card.id) { mutableStateOf(false) }

    val selectedAccount = accounts.find { it.id == selectedAccountId }
    val availableBalance = selectedAccount?.let { Calculations.accountBalance(it, transactions) } ?: 0.0
    val enteredAmt = payAmountText.toDoubleOrNull() ?: 0.0
    val balanceCheck = selectedAccount?.let {
        Calculations.checkPaymentVersusAccountBalance(it, transactions, enteredAmt)
    }
    val hasDeficit = balanceCheck != null && !balanceCheck.isSufficient
    val isPayingMinOnly = hasMinDue && card.totalDue > card.minDue && enteredAmt > 0.0 && enteredAmt <= card.minDue + 0.01

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cc_pay_dialog_title, card.cardName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!card.isPaid && card.totalDue > 0.0) {
                    Text(
                        stringResource(R.string.cc_pay_total_due, currencySymbol, formatMoney(card.totalDue, 2)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (card.currentBalance > 0.0 && card.totalDue != card.currentBalance) {
                    Text(
                        stringResource(R.string.cc_pay_used_balance, currencySymbol, formatMoney(card.currentBalance, 2)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (hasActiveEmis) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.cc_pay_breakdown_regular,
                                    currencySymbol,
                                    formatMoney(breakdown.regularSpendBalance, 0),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = stringResource(R.string.cc_pay_breakdown_emis_header),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            breakdown.activeEmis.forEach { emi ->
                                val checked = emi.id in selectedEmiIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedEmiIds = if (checked) selectedEmiIds - emi.id else selectedEmiIds + emi.id
                                            if (selectedPreset == PayBillPreset.PURCHASES_PLUS_EMI) {
                                                val newEmiTotal = breakdown.activeEmis
                                                    .filter { it.id in selectedEmiIds }
                                                    .sumOf { kotlin.math.abs(it.amount) }
                                                payAmountText = formatEditableAmount(breakdown.regularSpendBalance + newEmiTotal)
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        androidx.compose.material3.Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                selectedEmiIds = if (isChecked) selectedEmiIds + emi.id else selectedEmiIds - emi.id
                                                if (selectedPreset == PayBillPreset.PURCHASES_PLUS_EMI) {
                                                    val newEmiTotal = breakdown.activeEmis
                                                        .filter { it.id in selectedEmiIds }
                                                        .sumOf { kotlin.math.abs(it.amount) }
                                                    payAmountText = formatEditableAmount(breakdown.regularSpendBalance + newEmiTotal)
                                                }
                                            },
                                        )
                                        Text(
                                            text = emi.note?.takeIf { it.isNotBlank() } ?: stringResource(R.string.txn_cc_mode_emi),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = "$currencySymbol${formatMoney(kotlin.math.abs(emi.amount), 0)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (hasActiveEmis) {
                        FilterChip(
                            selected = selectedPreset == PayBillPreset.PURCHASES_PLUS_EMI,
                            onClick = soundClick {
                                selectedPreset = PayBillPreset.PURCHASES_PLUS_EMI
                                payAmountText = formatEditableAmount(purchasesPlusEmiAmount)
                            },
                            label = { Text(stringResource(R.string.cc_bill_quick_purchases_emi)) },
                        )
                    }
                    if (hasStatementDue) {
                        FilterChip(
                            selected = selectedPreset == PayBillPreset.STATEMENT_DUE,
                            onClick = soundClick {
                                selectedPreset = PayBillPreset.STATEMENT_DUE
                                payAmountText = formatEditableAmount(card.totalDue)
                            },
                            label = { Text(stringResource(R.string.cc_bill_quick_statement)) },
                        )
                    }
                    if (hasMinDue) {
                        FilterChip(
                            selected = selectedPreset == PayBillPreset.MIN_DUE,
                            onClick = soundClick {
                                selectedPreset = PayBillPreset.MIN_DUE
                                payAmountText = formatEditableAmount(card.minDue)
                            },
                            label = { Text(stringResource(R.string.cc_bill_quick_min_due)) },
                        )
                    }
                    if (card.currentBalance > 0.0) {
                        FilterChip(
                            selected = selectedPreset == PayBillPreset.FULL_BALANCE,
                            onClick = soundClick {
                                selectedPreset = PayBillPreset.FULL_BALANCE
                                payAmountText = formatEditableAmount(card.currentBalance)
                            },
                            label = { Text(stringResource(R.string.cc_bill_quick_full_bal)) },
                        )
                    }
                    FilterChip(
                        selected = selectedPreset == PayBillPreset.CUSTOM,
                        onClick = soundClick { selectedPreset = PayBillPreset.CUSTOM },
                        label = { Text(stringResource(R.string.cc_bill_quick_custom)) },
                    )
                }

                OutlinedTextField(
                    value = payAmountText,
                    onValueChange = {
                        payAmountText = it
                        selectedPreset = PayBillPreset.CUSTOM
                    },
                    label = { Text(stringResource(R.string.cc_pay_amount_field)) },
                    leadingIcon = { Text(currencySymbol, style = MaterialTheme.typography.titleMedium) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                if (isPayingMinOnly) {
                    Surface(
                        color = AmberWarning.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.cc_bill_min_due_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (accounts.isNotEmpty()) {
                    Text(stringResource(R.string.cc_pay_from_account), style = MaterialTheme.typography.labelSmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        accounts.forEach { acc ->
                            val accBal = Calculations.accountBalance(acc, transactions)
                            FilterChip(
                                selected = selectedAccountId == acc.id,
                                onClick = soundClick { selectedAccountId = acc.id },
                                label = {
                                    Text(
                                        "${localizedAccountName(acc.name)} ($currencySymbol ${formatMoney(accBal, 0)})",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                    }
                }

                if (selectedAccount != null) {
                    Text(
                        stringResource(R.string.cc_selected_account_bal, currencySymbol, formatMoney(availableBalance, 2)),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasDeficit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (hasDeficit) FontWeight.Bold else FontWeight.Normal,
                    )
                }

                if (hasDeficit) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.cc_pay_deficit_warning,
                                    currencySymbol,
                                    formatMoney(availableBalance, 2),
                                    formatMoney(enteredAmt, 2),
                                    formatMoney(balanceCheck?.deficit ?: 0.0, 2),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                if (hasStatementDue || hasActiveEmis) {
                    TextButton(
                        onClick = soundClick { onMarkSettledExternal(selectedEmiIds.toList()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.cc_bill_settle_external_cta),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = soundClick {
                    val amt = payAmountText.toDoubleOrNull() ?: defaultPayAmount
                    if (amt <= 0.0) return@soundClick
                    if (hasDeficit) {
                        showDeficitConfirmDialog = true
                    } else {
                        onConfirmPay(selectedAccountId, amt, selectedEmiIds.toList())
                    }
                },
                enabled = enteredAmt > 0.0,
            ) {
                Text(stringResource(R.string.cc_confirm_payment_cta))
            }
        },
        dismissButton = {
            TextButton(onClick = soundClick(onDismiss)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    if (showDeficitConfirmDialog) {
        val deficit = balanceCheck?.deficit ?: 0.0
        val accName = selectedAccount?.name?.let { localizedAccountName(it) }
            ?: stringResource(R.string.cc_bank_account_fallback)
        AlertDialog(
            onDismissRequest = { showDeficitConfirmDialog = false },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.cc_overdraft_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.cc_overdraft_body,
                        accName,
                        currencySymbol,
                        formatMoney(availableBalance, 2),
                        formatMoney(enteredAmt, 2),
                        formatMoney(deficit, 2),
                    )
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = soundClick {
                        showDeficitConfirmDialog = false
                        onConfirmPay(selectedAccountId, enteredAmt, selectedEmiIds.toList())
                    },
                ) {
                    Text(stringResource(R.string.txn_proceed_anyway))
                }
            },
            dismissButton = {
                TextButton(onClick = soundClick { showDeficitConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun CreditCardDialog(
    card: CreditCard?,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (
        cardName: String,
        bankName: String,
        last4: String?,
        limit: Double,
        balance: Double,
        totalDue: Double,
        minDue: Double,
        dueDate: String?,
        billingCycleDay: Int?,
        colorHex: String,
        linkedAccountId: Long?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val draftKey = remember(card?.id) { card?.id?.let { "edit_$it" } ?: "add" }
    val restoredDraft = remember(draftKey) { FormDraftStore.getCreditCardDraft(draftKey) }
    var draftRestored by remember(draftKey) { mutableStateOf(restoredDraft != null) }
    var draftClearedOrSaved by remember(draftKey) { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val baseCardName = card?.cardName ?: ""
    val baseBankName = card?.bankName ?: ""
    val baseLast4 = card?.lastFourDigits ?: ""
    val baseLimitText = if (card != null && card.creditLimit > 0) formatEditableAmount(card.creditLimit) else ""
    val baseBalanceText = if (card != null && card.currentBalance > 0) formatEditableAmount(card.currentBalance) else ""
    val baseTotalDueText = if (card != null && card.totalDue > 0) formatEditableAmount(card.totalDue) else ""
    val baseMinDueText = if (card != null && card.minDue > 0) formatEditableAmount(card.minDue) else ""
    val baseDueDate = card?.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val baseBillingCycleDayText = card?.billingCycleDay?.toString() ?: ""
    val baseLinkedAccountId = card?.linkedAccountId
    val baseColor = card?.colorHex ?: CARD_COLORS.first().first

    var cardName by remember(draftKey) { mutableStateOf(restoredDraft?.cardName ?: baseCardName) }
    var bankName by remember(draftKey) { mutableStateOf(restoredDraft?.bankName ?: baseBankName) }
    var last4 by remember(draftKey) { mutableStateOf(restoredDraft?.last4 ?: baseLast4) }
    var limitText by remember(draftKey) { mutableStateOf(restoredDraft?.limitText ?: baseLimitText) }
    var balanceText by remember(draftKey) { mutableStateOf(restoredDraft?.balanceText ?: baseBalanceText) }
    var totalDueText by remember(draftKey) { mutableStateOf(restoredDraft?.totalDueText ?: baseTotalDueText) }
    var minDueText by remember(draftKey) { mutableStateOf(restoredDraft?.minDueText ?: baseMinDueText) }
    var dueDate by remember(draftKey) {
        mutableStateOf(
            if (restoredDraft != null) {
                restoredDraft.dueDate.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            } else {
                baseDueDate
            }
        )
    }
    var billingCycleDayText by remember(draftKey) {
        mutableStateOf(restoredDraft?.billingCycleDayText ?: baseBillingCycleDayText)
    }
    var linkedAccountId by remember(draftKey) {
        mutableStateOf(
            if (restoredDraft != null) {
                restoredDraft.linkedAccountId?.takeIf { id -> accounts.any { it.id == id } }
            } else {
                baseLinkedAccountId
            }
        )
    }
    var selectedColor by remember(draftKey) { mutableStateOf(restoredDraft?.colorHex ?: baseColor) }
    var showOptionalDetails by remember(draftKey) {
        mutableStateOf(
            baseLast4.isNotBlank() ||
                baseBillingCycleDayText.isNotBlank() ||
                baseMinDueText.isNotBlank() ||
                baseLinkedAccountId != null ||
                (restoredDraft != null && (
                    restoredDraft.last4.isNotBlank() ||
                        restoredDraft.billingCycleDayText.isNotBlank() ||
                        restoredDraft.minDueText.isNotBlank() ||
                        restoredDraft.linkedAccountId != null
                    ))
        )
    }

    val hasDirtyChanges = if (card != null) {
        cardName != baseCardName ||
            bankName != baseBankName ||
            last4 != baseLast4 ||
            billingCycleDayText != baseBillingCycleDayText ||
            limitText != baseLimitText ||
            balanceText != baseBalanceText ||
            totalDueText != baseTotalDueText ||
            minDueText != baseMinDueText ||
            dueDate != baseDueDate ||
            linkedAccountId != baseLinkedAccountId ||
            selectedColor != baseColor
    } else {
        cardName.isNotBlank() ||
            bankName.isNotBlank() ||
            last4.isNotBlank() ||
            billingCycleDayText.isNotBlank() ||
            limitText.isNotBlank() ||
            balanceText.isNotBlank() ||
            totalDueText.isNotBlank() ||
            minDueText.isNotBlank() ||
            dueDate != null ||
            linkedAccountId != null
    }

    LaunchedEffect(
        draftKey,
        draftClearedOrSaved,
        cardName,
        bankName,
        last4,
        billingCycleDayText,
        limitText,
        balanceText,
        totalDueText,
        minDueText,
        dueDate,
        linkedAccountId,
        selectedColor,
    ) {
        if (!draftClearedOrSaved) {
            if (hasDirtyChanges) {
                FormDraftStore.saveCreditCardDraft(
                    draftKey,
                    CreditCardFormDraft(
                        cardName = cardName,
                        bankName = bankName,
                        last4 = last4,
                        billingCycleDayText = billingCycleDayText,
                        limitText = limitText,
                        balanceText = balanceText,
                        totalDueText = totalDueText,
                        minDueText = minDueText,
                        dueDate = dueDate?.toString() ?: "",
                        linkedAccountId = linkedAccountId,
                        colorHex = selectedColor,
                    ),
                )
            } else {
                FormDraftStore.clearCreditCardDraft(draftKey)
            }
        }
    }

    val bankFallback = stringResource(R.string.cc_bank_fallback)
    val noneAccountLabel = stringResource(R.string.common_none_standalone)

    EditSheet(
        onDismiss = onDismiss,
        title = if (card == null) stringResource(R.string.cc_dialog_add_title) else stringResource(R.string.cc_dialog_edit_title),
    ) {
        if (draftRestored) {
            FormDraftRestoredBanner(
                onClear = {
                    FormDraftStore.clearCreditCardDraft(draftKey)
                    draftRestored = false
                    cardName = baseCardName
                    bankName = baseBankName
                    last4 = baseLast4
                    billingCycleDayText = baseBillingCycleDayText
                    limitText = baseLimitText
                    balanceText = baseBalanceText
                    totalDueText = baseTotalDueText
                    minDueText = baseMinDueText
                    dueDate = baseDueDate
                    linkedAccountId = baseLinkedAccountId
                    selectedColor = baseColor
                },
            )
        }

        OutlinedTextField(
            value = cardName,
            onValueChange = { cardName = it },
            label = { Text(stringResource(R.string.cc_field_card_name)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = bankName,
            onValueChange = { bankName = it },
            label = { Text(stringResource(R.string.cc_field_bank_name)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = it },
                label = { Text(stringResource(R.string.cc_field_limit)) },
                leadingIcon = { Text(currencySymbol, style = MaterialTheme.typography.titleMedium) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedTextField(
                value = balanceText,
                onValueChange = { balanceText = it },
                label = { Text(stringResource(R.string.cc_field_used)) },
                leadingIcon = { Text(currencySymbol, style = MaterialTheme.typography.titleMedium) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
        }

        OutlinedTextField(
            value = totalDueText,
            onValueChange = { totalDueText = it },
            label = { Text(stringResource(R.string.cc_field_total_due)) },
            leadingIcon = { Text(currencySymbol, style = MaterialTheme.typography.titleMedium) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        val enteredBalance = balanceText.toDoubleOrNull() ?: 0.0
        if (enteredBalance > 0.0 && totalDueText.isBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cc_due_vs_used_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                FilterChip(
                    selected = false,
                    onClick = soundClick { totalDueText = balanceText },
                    label = { Text(stringResource(R.string.cc_match_used_btn), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        OptionalAppDatePickerField(
            label = stringResource(R.string.cc_field_due_date_calendar),
            value = dueDate,
            onChange = { dueDate = it },
            placeholder = stringResource(R.string.cc_field_due_date_placeholder),
            initialPickerDate = dueDate ?: suggestedDueDateFromCycle(billingCycleDayText.toIntOrNull()) ?: LocalDate.now(),
            modifier = Modifier.fillMaxWidth(),
        )

        // Progressive disclosure for optional details
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = soundClick { showOptionalDetails = !showOptionalDetails }),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.cc_form_optional_details),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (showOptionalDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                AnimatedVisibility(visible = showOptionalDetails) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = last4,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }
                                    if (digits.length <= 4) last4 = digits
                                },
                                label = { Text(stringResource(R.string.cc_field_last4)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                modifier = Modifier.weight(1.2f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = billingCycleDayText,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }
                                    if (digits.length <= 2) billingCycleDayText = digits
                                },
                                label = { Text(stringResource(R.string.cc_field_billing_cycle_day)) },
                                placeholder = { Text(stringResource(R.string.cc_field_billing_cycle_hint)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }

                        OutlinedTextField(
                            value = minDueText,
                            onValueChange = { minDueText = it },
                            label = { Text(stringResource(R.string.cc_field_min_due)) },
                            leadingIcon = { Text(currencySymbol, style = MaterialTheme.typography.titleMedium) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )

                        if (accounts.isNotEmpty()) {
                            DropdownField(
                                label = stringResource(R.string.cc_field_linked_account),
                                options = listOf<Account?>(null) + accounts,
                                selected = accounts.find { it.id == linkedAccountId },
                                labelOf = { it?.let { acc -> DisplayNameMapper.accountName(context, acc.name) } ?: noneAccountLabel },
                                onSelect = { linkedAccountId = it?.id },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Text(
                            stringResource(R.string.cc_card_color),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CARD_COLORS.forEach { (hex, _) ->
                                val col = parseHexColor(hex)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = soundClick { selectedColor = hex }),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(col),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selectedColor == hex) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = soundClick {
                    if (hasDirtyChanges) {
                        showDiscardDialog = true
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
            Button(
                onClick = soundClick {
                    if (cardName.isBlank()) return@soundClick
                    val parsedCycleDay = billingCycleDayText.toIntOrNull()?.coerceIn(1, 28)
                    draftClearedOrSaved = true
                    FormDraftStore.clearCreditCardDraft(draftKey)
                    onSave(
                        cardName.trim(),
                        if (bankName.isBlank()) bankFallback else bankName.trim(),
                        last4.takeIf { it.isNotBlank() },
                        limitText.toDoubleOrNull() ?: 0.0,
                        balanceText.toDoubleOrNull() ?: 0.0,
                        totalDueText.toDoubleOrNull() ?: 0.0,
                        minDueText.toDoubleOrNull() ?: 0.0,
                        dueDate?.toString(),
                        parsedCycleDay,
                        selectedColor,
                        linkedAccountId,
                    )
                },
                enabled = cardName.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(if (card == null) stringResource(R.string.cc_dialog_add_title) else stringResource(R.string.action_save_changes))
            }
        }

        if (showDiscardDialog) {
            FormDiscardDraftDialog(
                onKeepDraft = {
                    showDiscardDialog = false
                    onDismiss()
                },
                onDiscard = {
                    showDiscardDialog = false
                    draftClearedOrSaved = true
                    FormDraftStore.clearCreditCardDraft(draftKey)
                    onDismiss()
                },
                onDismissRequest = { showDiscardDialog = false },
            )
        }
    }
}

private fun formatEditableAmount(amount: Double): String =
    if (amount <= 0.0) "" else if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()

private fun suggestedDueDateFromCycle(cycleDay: Int?): LocalDate? {
    if (cycleDay == null || cycleDay !in 1..31) return null
    val today = LocalDate.now()
    val safeDay = cycleDay.coerceAtMost(today.lengthOfMonth())
    val statementDate = today.withDayOfMonth(safeDay)
    val approxDue = statementDate.plusDays(20)
    return if (approxDue.isBefore(today)) approxDue.plusMonths(1) else approxDue
}

private fun calculateDaysUntil(dueDateStr: String?): Long? {
    if (dueDateStr.isNullOrBlank()) return null
    val target = runCatching { LocalDate.parse(dueDateStr) }.getOrNull() ?: return null
    return ChronoUnit.DAYS.between(LocalDate.now(), target)
}

private fun parseHexColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        Color(0xFF1E293B)
    }
}
