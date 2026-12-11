package com.moneymanagement.app.ui.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.data.BudgetStatusRow
import com.moneymanagement.app.data.BucketHealthStatus
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.PaymentReminder
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.data.SafeToSpendStatus
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.review.InAppReviewManager
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.sms.SmsSyncManager
import com.moneymanagement.app.ui.common.BadgedSmsIconButton
import com.moneymanagement.app.ui.common.CategoryAvatar
import com.moneymanagement.app.ui.common.DashboardSkeleton
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.InfoHelpDialog
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.LocalWalkthroughRegistry
import com.moneymanagement.app.ui.common.ReviewPromptDialog
import com.moneymanagement.app.ui.common.SectionHeader
import com.moneymanagement.app.ui.common.TransactionTagBadgesRow
import com.moneymanagement.app.ui.common.TransactionTypeAvatar
import com.moneymanagement.app.ui.common.WalkthroughTargetId
import com.moneymanagement.app.ui.common.WalkthroughTargetRegistry
import com.moneymanagement.app.ui.common.amountColor
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.formatMoneyWithSymbol
import com.moneymanagement.app.ui.common.joinDisplayParts
import com.moneymanagement.app.ui.common.labelRes
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedBucketName
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedFrameworkName
import com.moneymanagement.app.ui.common.localizedRelativeDateLabel
import com.moneymanagement.app.ui.common.localizedTransactionSourceLabel
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.findActivity
import com.moneymanagement.app.ui.common.signedAmountText
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.common.walkthroughTarget
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.TrialCountdownBanner
import com.moneymanagement.app.ui.recurring.MarkPaymentReminderPaidDialog
import com.moneymanagement.app.ui.settings.SettingsSheet
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.EmergencyCyan
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalAppColors
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import com.moneymanagement.app.ui.theme.TransferBlue
import com.moneymanagement.app.ui.transactions.TransactionDialog
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    repository: MoneyRepository,
    usageSummary: ProUsageSummary = ProUsageSummary(),
    activeWalkthroughTarget: WalkthroughTargetId? = null,
    onSeeAllTransactions: () -> Unit = {},
    onNavigateToSms: () -> Unit = {},
    onNavigateToAccounts: () -> Unit = {},
    onNavigateToCards: () -> Unit = {},
    onNavigateToCategories: () -> Unit = {},
    onNavigateToEmergencyFund: () -> Unit = {},
    onNavigateToDebtPayoff: () -> Unit = {},
    onNavigateToFramework: () -> Unit = {},
    onNavigateToRecurring: () -> Unit = {},
    onOpenWrapped: (year: Int, month: Int) -> Unit = { _, _ -> },
    onNavigateToTutorial: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: DashboardViewModel = viewModel(factory = GenericViewModelFactory { DashboardViewModel(repository) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingSmsCount by repository.pendingSmsCount.collectAsStateWithLifecycle(initialValue = 0)
    val upcomingBills by repository.upcomingCreditCardBills.collectAsStateWithLifecycle(initialValue = emptyList())
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current
    var pendingType by rememberSaveable { mutableStateOf<String?>(null) }
    var editingRecentTxnId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showReviewDialog by rememberSaveable { mutableStateOf(false) }
    var isQuickScanning by remember { mutableStateOf(false) }
    var payingReminder by remember { mutableStateOf<PaymentReminder?>(null) }
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()

    ReportDrawnWhen { !state.isLoading }

    LaunchedEffect(Unit) {
        if (AppSettings.shouldShowReviewPrompt()) {
            showReviewDialog = true
            AppSettings.recordReviewPromptShown()
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.READ_SMS] == true ||
            permissions[Manifest.permission.RECEIVE_SMS] == true
        if (granted) {
            AppSettings.setSmsTrackingEnabled(true)
            scope.launch {
                isQuickScanning = true
                try {
                    val stats = SmsSyncManager.scanHistoricalSmsDetailed(context, repository, 30)
                    val total = stats.transactionsFound + stats.billsFound
                        val msg = if (total > 0) {
                            context.resources.getQuantityString(R.plurals.settings_sms_found_items_toast, total, total)
                        } else {
                            context.getString(R.string.settings_sms_none_found)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, context.getString(R.string.dashboard_scan_failed, e.localizedMessage ?: ""), Toast.LENGTH_SHORT).show()
                    } finally {
                        isQuickScanning = false
                    }
                }
            } else {
                Toast.makeText(context, context.getString(R.string.dashboard_sms_permission_required), Toast.LENGTH_SHORT).show()
            }
        }

    val triggerSmsScan: () -> Unit = {
        if (!entitlement.hasProAccess) {
            launchPaywall(ProFeatureHighlight.SMS_TRACKING)
        } else {
            val hasReadSms = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED

            if (hasReadSms) {
                scope.launch {
                    isQuickScanning = true
                    try {
                        val stats = SmsSyncManager.scanHistoricalSmsDetailed(context, repository, 30)
                        val total = stats.transactionsFound + stats.billsFound
                        val msg = if (total > 0) {
                            context.resources.getQuantityString(R.plurals.settings_sms_found_items_toast, total, total)
                        } else {
                            context.getString(R.string.settings_sms_none_found)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, context.getString(R.string.dashboard_scan_failed, e.localizedMessage ?: ""), Toast.LENGTH_SHORT).show()
                    } finally {
                        isQuickScanning = false
                    }
                }
            } else {
                smsPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_SMS,
                        Manifest.permission.RECEIVE_SMS,
                    )
                )
            }
        }
    }

    DashboardContent(
        state = state,
        pendingSmsCount = pendingSmsCount,
        upcomingBills = upcomingBills,
        entitlement = entitlement,
        usageSummary = usageSummary,
        activeWalkthroughTarget = activeWalkthroughTarget,
        isQuickScanning = isQuickScanning,
        onQuickAddTransaction = { pendingType = it },
        onEditRecentTransaction = { editingRecentTxnId = it.txn.id },
        onTriggerSmsScan = triggerSmsScan,
        onOpenSettings = { showSettings = true },
        onOpenPaywall = launchPaywall,
        onSeeAllTransactions = onSeeAllTransactions,
        onNavigateToSms = onNavigateToSms,
        onNavigateToAccounts = onNavigateToAccounts,
        onNavigateToCards = onNavigateToCards,
        onNavigateToEmergencyFund = onNavigateToEmergencyFund,
        onNavigateToDebtPayoff = onNavigateToDebtPayoff,
        onNavigateToFramework = onNavigateToFramework,
        onNavigateToRecurring = onNavigateToRecurring,
        onOpenWrapped = onOpenWrapped,
        onMarkReminderPaid = { payingReminder = it },
        onSnoozeReminder = { viewModel.snoozePaymentReminder(it.id, 1) },
        onDismissWrappedPrompt = { y, m -> viewModel.dismissWrappedPrompt(y, m) },
    )

    pendingType?.let { presetType ->
        TransactionDialog(
            accounts = state.accounts,
            categories = state.categories,
            creditCards = state.creditCards,
            initial = null,
            initialType = presetType,
            frameworkSnapshot = state.frameworkSnapshot,
            availableTags = state.availableTags,
            recurringTransactions = state.recurringTransactions,
            onDismiss = { pendingType = null },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags ->
                viewModel.addTransaction(accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags, notifyContext = context)
                AppSettings.incrementTransactionCountForReview()
                if (AppSettings.shouldShowReviewPrompt()) {
                    showReviewDialog = true
                    AppSettings.recordReviewPromptShown()
                }
            },
            onSaveRecurring = { draft ->
                viewModel.addRecurringSchedule(draft, notifyContext = context)
            },
        )
    }

    val editingRecentTxn = remember(editingRecentTxnId, state.recentTransactions) {
        editingRecentTxnId?.let { id -> state.recentTransactions.find { it.txn.id == id } }
    }
    editingRecentTxn?.let { row ->
        TransactionDialog(
            accounts = state.accounts,
            categories = state.categories,
            creditCards = state.creditCards,
            initial = row,
            frameworkSnapshot = state.frameworkSnapshot,
            availableTags = state.availableTags,
            recurringTransactions = state.recurringTransactions,
            onDismiss = { editingRecentTxnId = null },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags ->
                viewModel.updateTransaction(row.txn.id, accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags, notifyContext = context)
            },
        )
    }

    if (showReviewDialog) {
        ReviewPromptDialog(
            onRate = {
                showReviewDialog = false
                AppSettings.markReviewCompleted()
                val hostActivity = context.findActivity()
                InAppReviewManager.openPlayStore(hostActivity ?: context)
            },
            onFeedback = {
                showReviewDialog = false
                InAppReviewManager.openFeedbackEmail(context)
                AppSettings.markReviewCompleted()
            },
            onDismiss = {
                showReviewDialog = false
                AppSettings.recordReviewDismissed()
            },
        )
    }

    if (showSettings) {
        SettingsSheet(
            repository = repository,
            onDismiss = { showSettings = false },
            onNavigateToAccounts = onNavigateToAccounts,
            onNavigateToCards = onNavigateToCards,
            onNavigateToCategories = onNavigateToCategories,
            onNavigateToFramework = onNavigateToFramework,
            onNavigateToTutorial = onNavigateToTutorial,
            onCheckForUpdates = onCheckForUpdates,
        )
    }

    payingReminder?.let { reminder ->
        MarkPaymentReminderPaidDialog(
            reminder = reminder,
            currencySymbol = currencySymbol,
            onDismiss = { payingReminder = null },
            onConfirm = { amount, logTxn ->
                viewModel.markPaymentReminderPaid(reminder.id, amount, logTxn)
                payingReminder = null
                Toast.makeText(
                    context,
                    context.getString(R.string.payment_reminder_paid_toast),
                    Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun DashboardContent(
    state: DashboardUiState,
    pendingSmsCount: Int,
    upcomingBills: List<CreditCard>,
    entitlement: EntitlementStatus,
    usageSummary: ProUsageSummary,
    activeWalkthroughTarget: WalkthroughTargetId?,
    isQuickScanning: Boolean,
    onQuickAddTransaction: (String) -> Unit,
    onEditRecentTransaction: (TransactionRow) -> Unit,
    onTriggerSmsScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPaywall: (ProFeatureHighlight) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onNavigateToSms: () -> Unit,
    onNavigateToAccounts: () -> Unit,
    onNavigateToCards: () -> Unit,
    onNavigateToEmergencyFund: () -> Unit,
    onNavigateToDebtPayoff: () -> Unit,
    onNavigateToFramework: () -> Unit,
    onNavigateToRecurring: () -> Unit,
    onOpenWrapped: (Int, Int) -> Unit,
    onMarkReminderPaid: (PaymentReminder) -> Unit,
    onSnoozeReminder: (PaymentReminder) -> Unit,
    onDismissWrappedPrompt: (Int, Int) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val walkthroughRegistry = LocalWalkthroughRegistry.current
    val listState = rememberLazyListState()
    val reduceMotion = LocalReducedMotion.current

    val activeTrial = entitlement as? EntitlementStatus.TrialActive
    val endingTrial = activeTrial?.takeIf { it.isEndingSoon }
    val hasCardAlerts = state.creditCards.any { it.creditLimit > 0.0 && it.currentBalance > it.creditLimit } || upcomingBills.isNotEmpty()
    val hasScanCard = pendingSmsCount == 0 && !hasCardAlerts && endingTrial == null

    LaunchedEffect(activeWalkthroughTarget, state.isLoading) {
        if (state.isLoading || activeWalkthroughTarget == null) return@LaunchedEffect
        val targetIndex = when (activeWalkthroughTarget) {
            WalkthroughTargetId.BALANCE_PRIVACY -> 0
            WalkthroughTargetId.SAFE_TO_SPEND -> if (state.frameworkSnapshot != null) 1 else null
            WalkthroughTargetId.WEALTH_TOOLS -> {
                var idx = 1
                if (state.frameworkSnapshot != null) idx++
                if (pendingSmsCount > 0) idx++
                if (hasCardAlerts) idx++
                if (endingTrial != null) idx++
                if (hasScanCard) idx++
                idx
            }
            WalkthroughTargetId.ADD_TRANSACTION_FAB,
            WalkthroughTargetId.NAVIGATION_BAR -> null
        }
        if (targetIndex != null) {
            if (reduceMotion) listState.scrollToItem(targetIndex)
            else listState.animateScrollToItem(targetIndex)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(IncomeGreen),
                        )
                        Column {
                            Text(
                                stringResource(R.string.dashboard_brand_short),
                                style = MaterialTheme.typography.titleLarge.copy(lineHeight = 26.sp),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(R.string.dashboard_tagline),
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    BadgedSmsIconButton(
                        count = pendingSmsCount,
                        onClick = onNavigateToSms,
                    )
                    IconButton(onClick = soundClick(onNavigateToAccounts)) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = stringResource(R.string.accounts_title))
                    }
                    IconButton(onClick = soundClick(onOpenSettings)) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.dashboard_settings_cd))
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = soundClick { onQuickAddTransaction("expense") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_add), fontWeight = FontWeight.SemiBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.walkthroughTarget(
                    WalkthroughTargetId.ADD_TRANSACTION_FAB,
                    walkthroughRegistry,
                ),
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
                        .padding(top = 4.dp),
                )
            } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
            ) {
                item(key = "summary_card") {
                    SummaryCard(
                        totalBalance = state.totalBalance,
                        income = state.monthIncome,
                        expense = state.monthExpense,
                        netSavings = state.monthNetSavings,
                        isDeficit = state.isMonthDeficit,
                        onOpenAccounts = onNavigateToAccounts,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .walkthroughTarget(WalkthroughTargetId.BALANCE_PRIVACY, walkthroughRegistry),
                    )
                }

                state.frameworkSnapshot?.let { snapshot ->
                    item(key = "safe_to_spend") {
                        SafeToSpendDashboardCard(
                            snapshot = snapshot,
                            isFrameworkConfigured = state.isFrameworkConfigured,
                            onClick = soundClick(onNavigateToFramework),
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .walkthroughTarget(WalkthroughTargetId.SAFE_TO_SPEND, walkthroughRegistry),
                        )
                    }
                }

                if (pendingSmsCount > 0) {
                    item(key = "pending_sms") {
                        PendingSmsBanner(
                            count = pendingSmsCount,
                            onClick = soundClick(onNavigateToSms),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                if (hasCardAlerts) {
                    item(key = "card_alerts") {
                        CreditCardAlertBanner(
                            allCards = state.creditCards,
                            bills = upcomingBills,
                            onClick = soundClick(onNavigateToCards),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                state.wrappedPromptYearMonth?.let { (wYear, wMonth) ->
                    item(key = "monthly_wrapped_prompt") {
                        MonthlyWrappedDashboardBanner(
                            year = wYear,
                            month = wMonth,
                            onOpen = { onOpenWrapped(wYear, wMonth) },
                            onDismiss = { onDismissWrappedPrompt(wYear, wMonth) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                if (state.upcomingPaymentReminders.isNotEmpty()) {
                    item(key = "upcoming_payment_reminders") {
                        UpcomingPaymentRemindersCard(
                            reminders = state.upcomingPaymentReminders,
                            onMarkPaid = onMarkReminderPaid,
                            onSnooze = onSnoozeReminder,
                            onSeeAll = onNavigateToRecurring,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                if (endingTrial != null) {
                    item(key = "trial_ending") {
                        TrialCountdownBanner(
                            daysLeft = endingTrial.daysLeft,
                            usageSummary = usageSummary,
                            onUpgradeClick = { onOpenPaywall(ProFeatureHighlight.GENERAL) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                if (hasScanCard) {
                    item(key = "scan_sms_quick") {
                        ScanSmsQuickCard(
                            isScanning = isQuickScanning,
                            isProUnlocked = entitlement.hasProAccess,
                            onScanClick = soundClick { onTriggerSmsScan() },
                            onOpenInbox = soundClick(onNavigateToSms),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                item(key = "quick_tools") {
                    QuickToolsRow(
                        onIncome = { onQuickAddTransaction("income") },
                        onSafetyNet = onNavigateToEmergencyFund,
                        onDebtPayoff = onNavigateToDebtPayoff,
                        onCards = onNavigateToCards,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .walkthroughTarget(WalkthroughTargetId.WEALTH_TOOLS, walkthroughRegistry),
                    )
                }

                item {
                    SectionHeader(
                        stringResource(R.string.dashboard_budget_watch),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                if (state.budgetWatchItems.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Filled.Savings,
                            title = stringResource(R.string.dashboard_budgets_on_track),
                            subtitle = stringResource(R.string.dashboard_budgets_on_track_sub),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                } else {
                    items(state.budgetWatchItems, key = { it.key }) { item ->
                        BudgetAlertRow(
                            item = item,
                            onClick = if (item.isPillar) onNavigateToFramework else null,
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .animateItemPlacement(),
                        )
                    }
                }

                item {
                    SectionHeader(
                        stringResource(R.string.dashboard_recent_txns),
                        trailing = { TextButton(onClick = soundClick(onSeeAllTransactions)) { Text(stringResource(R.string.dashboard_see_all)) } },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                if (state.recentTransactions.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            title = stringResource(R.string.txns_empty_title),
                            subtitle = stringResource(R.string.dashboard_recent_empty_sub),
                            actionLabel = stringResource(R.string.txns_add_cta),
                            onAction = { onQuickAddTransaction("expense") },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                } else {
                    items(state.recentTransactions, key = { "txn-${it.txn.id}" }) { row ->
                        RecentTransactionRow(
                            row = row,
                            onClick = soundClick {
                                if (!row.txn.isCardBillSettlement) {
                                    onEditRecentTransaction(row)
                                } else {
                                    onNavigateToCards()
                                }
                            },
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .animateItemPlacement(),
                        )
                    }
                }
            }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Summary / Hero Card
// ─────────────────────────────────────────────────────────

@Composable
private fun SummaryCard(
    totalBalance: Double,
    income: Double,
    expense: Double,
    netSavings: Double,
    isDeficit: Boolean,
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val privacyMode by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val appColors = LocalAppColors.current
    val reduceMotion = LocalReducedMotion.current
    val animatedBalance by animateFloatAsState(
        targetValue = totalBalance.toFloat(),
        animationSpec = if (reduceMotion) snap() else tween(AppMotion.MEDIUM_4, easing = AppMotion.EmphasizedEasing),
        label = "hero_balance",
    )
    val displayBalance = if (reduceMotion) totalBalance else animatedBalance.toDouble()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .shadow(
                elevation = 8.dp,
                shape = MaterialTheme.shapes.extraLarge,
                ambientColor = appColors.gradientEnd.copy(alpha = 0.3f),
                spotColor = appColors.gradientEnd.copy(alpha = 0.3f),
            )
            .background(
                Brush.linearGradient(
                    listOf(appColors.gradientStart, appColors.gradientEnd, appColors.gradientAccent),
                ),
            )
            .clickable(onClick = soundClick(onOpenAccounts)),
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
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
                        stringResource(R.string.accounts_total_balance),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        letterSpacing = 0.8.sp,
                    )
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = Color.White.copy(alpha = 0.16f),
                    ) {
                        Text(
                            stringResource(R.string.dashboard_accounts_pill),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                IconButton(
                    onClick = soundClick {
                        AppSettings.setPrivacyModeEnabled(!privacyMode)
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        if (privacyMode) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(R.string.dashboard_toggle_privacy_cd),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                formatMoneyWithSymbol(displayBalance, 2, privacyMode),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )

            // Monthly Net Cash Flow Badge
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isDeficit) ExpenseRed.copy(alpha = 0.24f) else IncomeGreen.copy(alpha = 0.24f),
                modifier = Modifier.padding(bottom = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (privacyMode) {
                            stringResource(R.string.dashboard_month_net_masked)
                        } else if (isDeficit) {
                            stringResource(R.string.dashboard_month_net_deficit, currencySymbol, formatMoney(kotlin.math.abs(netSavings), 0))
                        } else {
                            stringResource(R.string.dashboard_month_net_saved, currencySymbol, formatMoney(netSavings, 0))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MoneyPill(
                    icon = Icons.Filled.ArrowUpward,
                    label = stringResource(R.string.type_income),
                    amount = income,
                    currency = currencySymbol,
                    prefix = "+",
                    masked = privacyMode,
                    modifier = Modifier.weight(1f),
                )
                MoneyPill(
                    icon = Icons.Filled.ArrowDownward,
                    label = stringResource(R.string.type_expense),
                    amount = expense,
                    currency = currencySymbol,
                    prefix = "-",
                    masked = privacyMode,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MoneyPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    amount: Double,
    currency: String,
    prefix: String = "",
    masked: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color.White.copy(alpha = 0.15f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
            Text(
                if (masked) "••••" else "$prefix$currency ${formatMoney(amount, 0)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Safe-to-Spend & Active Framework Dashboard Card
// ─────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SafeToSpendDashboardCard(
    snapshot: FrameworkMonthlySnapshot,
    isFrameworkConfigured: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val privacyMode by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    val sts = snapshot.safeToSpend
    var showHelpDialog by remember { mutableStateOf(false) }

    val (badgeLabelRes, badgeColor) = when (sts.status) {
        SafeToSpendStatus.COMFORTABLE -> R.string.dashboard_status_on_pace to IncomeGreen
        SafeToSpendStatus.TIGHT -> R.string.dashboard_status_running_tight to AmberWarning
        SafeToSpendStatus.CASH_CONSTRAINED -> R.string.dashboard_status_cash_limited to AmberWarning
        SafeToSpendStatus.OVER_BUDGET -> R.string.dashboard_status_over_pool to ExpenseRed
        SafeToSpendStatus.NO_INCOME_BASELINE -> R.string.dashboard_status_setup to MaterialTheme.colorScheme.primary
    }
    val badgeLabel = stringResource(badgeLabelRes)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(badgeColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "🧭", fontSize = 18.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_safe_to_spend_today),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            InfoHelpIconButton(
                                contentDescription = stringResource(R.string.help_safe_to_spend_cd),
                                onClick = { showHelpDialog = true },
                                modifier = Modifier.requiredSize(30.dp),
                                iconSize = 17.dp,
                            )
                        }
                        Text(
                            text = localizedFrameworkName(snapshot.framework),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = badgeColor.copy(alpha = 0.15f),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (sts.status == SafeToSpendStatus.NO_INCOME_BASELINE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.fw_no_income_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.fw_set_income_cta),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (privacyMode) {
                                stringResource(R.string.dashboard_daily_rate_masked, AppSettings.currencySymbol.value)
                            } else {
                                stringResource(R.string.dashboard_daily_rate, formatMoneyWithSymbol(sts.dailySafeToSpend, 0, false))
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!privacyMode && sts.discretionaryDailySafeToSpend > 0.0) {
                            Text(
                                text = stringResource(R.string.dashboard_guilt_free_daily, formatMoneyWithSymbol(sts.discretionaryDailySafeToSpend, 0, false)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.dashboard_left_days, formatMoneyWithSymbol(sts.effectiveMonthlySafeToSpend, 0, privacyMode), sts.daysRemainingInMonth),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        color = if (sts.effectiveMonthlySafeToSpend < 0.0) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Multi-pillar proportional utilization bar
                if (snapshot.bucketStatuses.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        snapshot.bucketStatuses.forEach { bs ->
                            val rawColor = parseHexColor(bs.bucket.colorHex, MaterialTheme.colorScheme.primary)
                            val fillColor = if (bs.health == BucketHealthStatus.EXCEEDED) ExpenseRed else rawColor
                            val fillFraction = bs.utilizationRatio.toFloat().coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .weight(bs.bucket.targetPercent.toFloat().coerceAtLeast(1f))
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(rawColor.copy(alpha = 0.16f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fillFraction)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(fillColor),
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        snapshot.bucketStatuses.forEach { bs ->
                            val rawColor = parseHexColor(bs.bucket.colorHex, MaterialTheme.colorScheme.primary)
                            val chipColor = if (bs.health == BucketHealthStatus.EXCEEDED) ExpenseRed else rawColor
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = chipColor.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = "${localizedBucketName(bs.bucket)} ${(bs.utilizationRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = chipColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (sts.status != SafeToSpendStatus.NO_INCOME_BASELINE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (sts.isLiquidityConstrained) {
                        Text(
                            text = stringResource(R.string.dashboard_fw_liquidity_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarning,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isFrameworkConfigured) R.string.dashboard_explore_cta else R.string.dashboard_choose_cta),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }

    if (showHelpDialog) {
        val primaryMsg = stringResource(
            if (sts.status == SafeToSpendStatus.NO_INCOME_BASELINE) {
                R.string.dashboard_safe_no_income_desc
            } else {
                R.string.dashboard_safe_desc
            }
        )
        val noteMsg = stringResource(
            when {
                !isFrameworkConfigured -> R.string.dashboard_fw_switch_hint
                sts.isLiquidityConstrained -> R.string.dashboard_fw_liquidity_hint
                else -> R.string.dashboard_fw_inspect_hint
            }
        )
        InfoHelpDialog(
            title = stringResource(R.string.dashboard_safe_to_spend_today),
            message = primaryMsg,
            secondaryNote = noteMsg,
            onDismiss = { showHelpDialog = false },
        )
    }
}

// ─────────────────────────────────────────────────────────
// Emergency Fund Dashboard Card
// ─────────────────────────────────────────────────────────

@Composable
private fun EmergencyFundDashboardCard(
    analysis: com.moneymanagement.app.data.EmergencyFundAnalysis,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val privacyMode by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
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
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(EmergencyCyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "🛡️", fontSize = 18.sp)
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_ef_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.dashboard_ef_months_living, formatMoney(analysis.coverageMonths, 1)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = parseHexColor(analysis.healthStatus.colorHex, EmergencyCyan).copy(alpha = 0.15f),
                ) {
                    Text(
                        text = stringResource(analysis.healthStatus.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = parseHexColor(analysis.healthStatus.colorHex, EmergencyCyan),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Amount row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = if (privacyMode) "$currencySymbol ••••••" else "$currencySymbol ${formatMoney(analysis.totalSaved, 0)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        R.string.dashboard_ef_goal,
                        if (privacyMode) "••••••" else "$currencySymbol ${formatMoney(analysis.targetAmount, 0)}",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Progress Bar
            LinearProgressIndicator(
                progress = { (analysis.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = EmergencyCyan,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
            )

            // Storage breakdown badges preview
            if (analysis.storageBreakdown.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    analysis.storageBreakdown.take(4).forEach { item ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = parseHexColor(item.colorHex, EmergencyCyan).copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "${item.icon} ${formatMoney(item.percentage, 0)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = parseHexColor(item.colorHex, EmergencyCyan),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = stringResource(R.string.dashboard_ef_view_breakdown),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmergencyCyan,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_ef_track_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.dashboard_ef_manage),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmergencyCyan,
                    )
                }
            }
        }
    }
}


// ─────────────────────────────────────────────────────────
// Quick Tools Row (non-redundant with primary Add Expense FAB)
// ─────────────────────────────────────────────────────────

@Composable
private fun QuickToolsRow(
    onIncome: () -> Unit,
    onSafetyNet: () -> Unit,
    onDebtPayoff: () -> Unit,
    onCards: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appColors = LocalAppColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WealthStripChip(
            label = stringResource(R.string.type_income),
            icon = Icons.Filled.ArrowUpward,
            accent = IncomeGreen,
            onClick = onIncome,
            modifier = Modifier.weight(1f),
        )
        WealthStripChip(
            label = stringResource(R.string.dashboard_quick_safety_net),
            icon = Icons.Filled.Shield,
            accent = EmergencyCyan,
            onClick = onSafetyNet,
            modifier = Modifier.weight(1f),
        )
        WealthStripChip(
            label = stringResource(R.string.dashboard_quick_debt_plan),
            icon = Icons.Filled.AutoAwesome,
            accent = appColors.plannerPurple,
            onClick = onDebtPayoff,
            modifier = Modifier.weight(1f),
        )
        WealthStripChip(
            label = stringResource(R.string.dashboard_quick_cards),
            icon = Icons.Filled.CreditCard,
            accent = MaterialTheme.colorScheme.primary,
            onClick = onCards,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WealthStripChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = soundClick(onClick))
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Budget Alert Row — animated gradient progress bar
// ─────────────────────────────────────────────────────────

@Composable
private fun BudgetAlertRow(
    item: BudgetWatchItem,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val limit = item.limit.takeIf { it > 0.0 } ?: return
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val reduceMotion = LocalReducedMotion.current
    val pct = (item.spent / limit).coerceIn(0.0, 1.0)
    val rawPct = ((item.spent / limit) * 100.0).toInt()
    val animatedPct by animateFloatAsState(
        targetValue = pct.toFloat(),
        animationSpec = if (reduceMotion) snap() else tween(600),
        label = "budget_pct",
    )
    val barColor = when {
        item.spent >= limit -> ExpenseRed
        pct >= 0.8 -> AmberWarning
        else -> IncomeGreen
    }
    val titleText = when {
        item.isPillar && item.bucket != null -> localizedBucketName(item.bucket)
        item.categoryName != null -> localizedCategoryName(item.categoryName)
        else -> return
    }
    val cardModifier = modifier
        .fillMaxWidth()
        .let { m -> if (onClick != null) m.clickable(onClick = soundClick(onClick)) else m }
        .semantics(mergeDescendants = true) {}

    Card(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (item.isPillar) {
                val pillarColor = parseHexColor(item.colorHex ?: "#3B82F6", MaterialTheme.colorScheme.primary)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(pillarColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(pillarColor),
                    )
                }
            } else {
                CategoryAvatar(item.categoryId ?: 0L, titleText)
            }
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.isPillar) {
                            val badgeColor = parseHexColor(item.colorHex ?: "#3B82F6", MaterialTheme.colorScheme.primary)
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = badgeColor.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_budget_watch_pillar_tag),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        "${rawPct}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = barColor,
                    )
                }
                Text(
                    stringResource(R.string.dashboard_budget_of, currencySymbol, formatMoney(item.spent, 0), formatMoney(limit, 0)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { animatedPct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.extraSmall),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Recent Transaction Row — with accent border
// ─────────────────────────────────────────────────────────

@Composable
private fun RecentTransactionRow(
    row: TransactionRow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val txn = row.txn
    val label = when {
        txn.type == Transaction.TYPE_CARD_PAYMENT -> stringResource(R.string.type_card_payment)
        else -> row.categoryName?.let { localizedCategoryName(it) }
            ?: stringResource(if (txn.type == "transfer") R.string.type_transfer else R.string.common_uncategorized)
    }
    val accentColor = when (txn.type) {
        "income" -> IncomeGreen
        "expense" -> ExpenseRed
        else -> TransferBlue
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransactionTypeAvatar(txn.type)
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    val sourceLabel = localizedTransactionSourceLabel(row)
                    val sourceSummary = joinDisplayParts(localizedRelativeDateLabel(txn.txnDate), sourceLabel)
                    Text(
                        sourceSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TransactionTagBadgesRow(
                        rawTags = txn.tags,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Text(
                    signedAmountText(txn.type, txn.amount),
                    color = amountColor(txn.type),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Banners
// ─────────────────────────────────────────────────────────

@Composable
private fun PendingSmsBanner(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$count",
                        color = MaterialTheme.colorScheme.onTertiary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(
                        text = pluralStringResource(R.plurals.dashboard_pending_sms_title, count, count),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.dashboard_pending_sms_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.dashboard_review_cta),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun CreditCardAlertBanner(
    allCards: List<CreditCard>,
    bills: List<CreditCard>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val overLimitCard = allCards.firstOrNull { it.creditLimit > 0.0 && it.currentBalance > it.creditLimit }
    val firstBill = bills.firstOrNull()

    if (overLimitCard == null && firstBill == null) return

    val daysUntil = firstBill?.dueDate?.let {
        val target = runCatching { java.time.LocalDate.parse(it) }.getOrNull()
        if (target != null) java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), target) else null
    }

    val isOverLimit = overLimitCard != null
    val isUrgent = isOverLimit || (daysUntil != null && daysUntil <= 3)
    val containerColor = if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val onContainerColor = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isOverLimit) Icons.Filled.Warning else Icons.Filled.CreditCard,
                        contentDescription = null,
                        tint = if (isUrgent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    if (overLimitCard != null) {
                        val excess = overLimitCard.currentBalance - overLimitCard.creditLimit
                        Text(
                            text = stringResource(R.string.dashboard_cc_over_limit_title, overLimitCard.cardName),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = onContainerColor,
                        )
                        Text(
                            text = stringResource(
                                R.string.dashboard_cc_over_limit_sub,
                                currencySymbol,
                                formatMoney(excess, 0),
                                formatMoney(overLimitCard.currentBalance, 0),
                                formatMoney(overLimitCard.creditLimit, 0),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = onContainerColor.copy(alpha = 0.90f),
                        )
                    } else if (firstBill != null) {
                        Text(
                            text = stringResource(R.string.dashboard_cc_due_title, firstBill.cardName, currencySymbol, formatMoney(firstBill.totalDue, 0)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = onContainerColor,
                        )
                        Text(
                            text = when {
                                daysUntil == null -> stringResource(R.string.dashboard_cc_due_raw, firstBill.dueDate ?: "")
                                daysUntil < 0 -> pluralStringResource(R.plurals.dashboard_cc_overdue_days, (-daysUntil).toInt(), (-daysUntil).toInt())
                                daysUntil == 0L -> stringResource(R.string.dashboard_cc_due_today)
                                daysUntil == 1L -> stringResource(R.string.dashboard_cc_due_tomorrow)
                                else -> pluralStringResource(R.plurals.dashboard_cc_due_in_days, daysUntil.toInt(), daysUntil.toInt(), firstBill.dueDate ?: "")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isUrgent) FontWeight.SemiBold else FontWeight.Normal,
                            color = onContainerColor.copy(alpha = 0.85f),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(if (isOverLimit) R.string.dashboard_fix_cta else R.string.dashboard_pay_cta),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = onContainerColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ScanSmsQuickCard(
    isScanning: Boolean,
    isProUnlocked: Boolean,
    onScanClick: () -> Unit,
    onOpenInbox: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).clickable(onClick = onOpenInbox),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.padding(start = 12.dp, end = 8.dp)) {
                    Text(
                        text = stringResource(if (isProUnlocked) R.string.dashboard_sms_sync_title else R.string.dashboard_sms_sync_pro_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(if (isProUnlocked) R.string.dashboard_sms_sync_sub else R.string.dashboard_sms_sync_pro_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FilledTonalButton(
                onClick = onScanClick,
                enabled = !isScanning,
                modifier = Modifier.height(36.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        stringResource(if (isProUnlocked) R.string.dashboard_scan_30d else R.string.common_unlock),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyWrappedDashboardBanner(
    year: Int,
    month: Int,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthLabel = remember(year, month) {
        java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = soundClick(onOpen)),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.wrapped_banner_title, monthLabel),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.wrapped_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }
            IconButton(onClick = soundClick(onDismiss)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun UpcomingPaymentRemindersCard(
    reminders: List<PaymentReminder>,
    onMarkPaid: (PaymentReminder) -> Unit,
    onSnooze: (PaymentReminder) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currency by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val today = remember { java.time.LocalDate.now() }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.dashboard_upcoming_bills_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(onClick = soundClick(onSeeAll)) {
                    Text(stringResource(R.string.dashboard_see_all))
                }
            }
            reminders.take(3).forEach { rem ->
                val daysUntil = runCatching {
                    java.time.temporal.ChronoUnit.DAYS.between(today, java.time.LocalDate.parse(rem.nextDueDate))
                }.getOrNull() ?: 0L
                val dueLabel = when {
                    daysUntil < 0 -> stringResource(R.string.recurring_days_overdue, (-daysUntil).toInt())
                    daysUntil == 0L -> stringResource(R.string.recurring_due_today)
                    daysUntil == 1L -> stringResource(R.string.recurring_due_tomorrow)
                    else -> stringResource(R.string.recurring_in_days_soon, daysUntil.toInt())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rem.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val amountText = rem.amount?.takeIf { it > 0.0 }?.let { " • $currency${formatMoney(it, 0)}" } ?: ""
                        Text(
                            text = "$dueLabel$amountText",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (daysUntil <= 1L) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = soundClick { onSnooze(rem) }) {
                            Text(stringResource(R.string.payment_reminder_snooze_short))
                        }
                        FilledTonalButton(
                            onClick = soundClick { onMarkPaid(rem) },
                            modifier = Modifier.height(34.dp),
                        ) {
                            Text(stringResource(R.string.payment_reminder_paid_short), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
