package com.moneymanagement.app.ui.sms

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.SmsInbox
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.sms.SmsScanStage
import com.moneymanagement.app.ui.recurring.RecurringOrEmiEditorSheet
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProFeatureLockedScreen
import com.moneymanagement.app.ui.common.AuraMascot
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.ProgressStage
import com.moneymanagement.app.ui.common.SmsVaultIllustration
import com.moneymanagement.app.ui.common.StageStatus
import com.moneymanagement.app.ui.common.StagedProgressCard
import com.moneymanagement.app.ui.common.amountColor
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedRelativeDateLabel
import com.moneymanagement.app.ui.common.localizedTransactionType
import com.moneymanagement.app.ui.common.signedAmountText
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.transactions.TransactionDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmsInboxScreen(
    repository: MoneyRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: SmsInboxViewModel = viewModel(
        factory = GenericViewModelFactory { SmsInboxViewModel(repository) }
    )

    val pendingList by viewModel.pendingSms.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val recurringTransactions by viewModel.recurringTransactions.collectAsStateWithLifecycle()
    val frameworkSnapshot by viewModel.frameworkSnapshot.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanStage by viewModel.scanStage.collectAsStateWithLifecycle()
    val approvedSessionCount by viewModel.approvedSessionCount.collectAsStateWithLifecycle()
    val scanDays by viewModel.selectedScanDays.collectAsStateWithLifecycle()
    val scanMessage by viewModel.scanMessage.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    var editingSms by remember { mutableStateOf<SmsInbox?>(null) }
    var scheduleSetupSms by remember { mutableStateOf<Pair<SmsInbox, Long?>?>(null) }
    var showApproveAllConfirmDialog by remember { mutableStateOf(false) }

    val scanDurationOptions = listOf(7, 30, 60, 90)

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.READ_SMS] == true ||
                      permissions[Manifest.permission.RECEIVE_SMS] == true
        if (granted) {
            AppSettings.setSmsTrackingEnabled(true)
            viewModel.scanPastSms(context, days = scanDays)
        } else {
            Toast.makeText(context, context.getString(R.string.sms_permission_required), Toast.LENGTH_SHORT).show()
        }
    }

    val triggerSmsScan = {
        if (!entitlement.hasProAccess) {
            launchPaywall(ProFeatureHighlight.SMS_TRACKING)
        } else {
            val hasReadSms = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasReadSms) {
                viewModel.scanPastSms(context, days = scanDays)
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

    LaunchedEffect(scanMessage) {
        scanMessage?.let { msg ->
            Toast.makeText(context, msg.resolve(context), Toast.LENGTH_LONG).show()
            viewModel.clearScanMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.common_sms_transactions))
                        if (pendingList.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(start = 8.dp),
                            ) {
                                Text(
                                    text = pendingList.size.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = soundClick(onBack)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (entitlement.hasProAccess) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 16.dp).size(24.dp),
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            IconButton(onClick = soundClick { triggerSmsScan() }) {
                                Icon(Icons.Filled.Sync, contentDescription = stringResource(R.string.sms_scan_cd))
                            }
                        }

                        if (pendingList.size > 1 && accounts.isNotEmpty()) {
                            IconButton(
                                onClick = soundClick {
                                    showApproveAllConfirmDialog = true
                                }
                            ) {
                                Icon(Icons.Filled.DoneAll, contentDescription = stringResource(R.string.sms_approve_all_cd))
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        if (!entitlement.hasProAccess) {
            ProFeatureLockedScreen(
                feature = ProFeatureHighlight.SMS_TRACKING,
                icon = Icons.Filled.Sms,
                bullets = listOf(
                    stringResource(R.string.sms_locked_b1),
                    stringResource(R.string.sms_locked_b2),
                    stringResource(R.string.sms_locked_b3),
                ),
                savedDataNote = if (pendingList.isNotEmpty()) {
                    pluralStringResource(R.plurals.sms_locked_pending_note, pendingList.size, pendingList.size)
                } else {
                    null
                },
                onUnlockClick = { launchPaywall(ProFeatureHighlight.SMS_TRACKING) },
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
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
        ) {
            // Duration selector bar
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(R.string.sms_scan_range_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(end = 4.dp),
                )
                scanDurationOptions.forEach { days ->
                    FilterChip(
                        selected = scanDays == days,
                        onClick = soundClick { viewModel.setScanDays(days) },
                        label = { Text(stringResource(R.string.settings_days_chip, days), maxLines = 1, softWrap = false) },
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }

            if (isScanning) {
                val activeOrdinal = scanStage?.ordinal ?: 0
                val stageLabels = listOf(
                    stringResource(R.string.sms_scan_stage_reading, scanDays),
                    stringResource(R.string.sms_scan_stage_parsing),
                    stringResource(R.string.sms_scan_stage_matching),
                    stringResource(R.string.sms_scan_stage_dedup),
                )
                val stages = stageLabels.mapIndexed { idx, label ->
                    ProgressStage(
                        label = label,
                        status = when {
                            idx < activeOrdinal -> StageStatus.DONE
                            idx == activeOrdinal -> StageStatus.ACTIVE
                            else -> StageStatus.PENDING
                        },
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    StagedProgressCard(
                        title = stringResource(R.string.sms_scan_progress_title),
                        stages = stages,
                    )
                }
            } else if (pendingList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (approvedSessionCount > 0) {
                            AuraMascot(
                                celebrateNonce = approvedSessionCount,
                                modifier = Modifier.size(132.dp),
                            )
                            Text(
                                text = stringResource(R.string.sms_inbox_zero_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = stringResource(R.string.sms_inbox_zero_sub, approvedSessionCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        } else {
                            EmptyState(
                                icon = Icons.Filled.Sms,
                                title = stringResource(R.string.sms_empty_title),
                                subtitle = stringResource(R.string.sms_empty_sub, scanDays),
                                illustration = { SmsVaultIllustration() },
                            )
                        }

                        Button(
                            onClick = soundClick { triggerSmsScan() },
                            enabled = !isScanning,
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when {
                                    isScanning -> stringResource(R.string.sms_scanning_label)
                                    !entitlement.hasProAccess -> stringResource(R.string.sms_unlock_auto_scan)
                                    else -> stringResource(R.string.sms_scan_past_btn, scanDays)
                                }
                            )
                        }
                    }
                }
            } else {
                // Header action card when items exist
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            pluralStringResource(R.plurals.sms_pending_review_count, pendingList.size, pendingList.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TextButton(
                            onClick = soundClick { triggerSmsScan() },
                            enabled = !isScanning,
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (entitlement.hasProAccess) {
                                    stringResource(R.string.sms_rescan_btn, scanDays)
                                } else {
                                    stringResource(R.string.sms_unlock_scan_btn)
                                }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(pendingList, key = { it.id }) { sms ->
                        SmsDraftCard(
                            sms = sms,
                            accounts = accounts,
                            categories = categories,
                            creditCards = creditCards,
                            onApprove = { accId, ccId, catId, type, note ->
                                viewModel.approveSms(
                                    sms = sms,
                                    accountId = accId,
                                    categoryId = catId,
                                    toAccountId = null,
                                    note = note,
                                    creditCardId = ccId,
                                    overrideType = type,
                                    tags = "",
                                    defaultNote = context.getString(R.string.sms_default_note),
                                    notifyContext = context,
                                )
                                Toast.makeText(context, context.getString(R.string.sms_txn_logged_toast), Toast.LENGTH_SHORT).show()
                            },
                            onDismiss = {
                                viewModel.dismissSms(sms.id)
                            },
                            onEdit = {
                                editingSms = sms
                            },
                            onLinkCardLast4 = { cardId, last4 ->
                                viewModel.linkLastFourToCard(cardId, last4)
                                val cardName = creditCards.find { it.id == cardId }?.cardName ?: ""
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.sms_card_linked_toast, last4, cardName),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onSetupSchedule = { cardId ->
                                if (entitlement.hasProAccess) {
                                    scheduleSetupSms = sms to cardId
                                } else {
                                    launchPaywall(ProFeatureHighlight.RECURRING)
                                }
                            },
                        )
                    }
                }
            }
        }
        }
    }

    editingSms?.let { sms ->
        val matchedCard = com.moneymanagement.app.sms.SmsParser.findMatchingCreditCard(
            creditCards = creditCards,
            accountReference = sms.accountReference,
            rawBody = sms.rawBody,
            type = sms.type,
            suggestedCreditCardId = sms.suggestedCreditCardId,
        )
        val matchedAccount = accounts.find { it.id == sms.suggestedAccountId }
            ?: accounts.find { acc ->
                sms.accountReference != null && acc.name.contains(sms.accountReference.replace("XX", ""), ignoreCase = true)
            }
            ?: preferredDefaultAccount(accounts)

        val matchedCategory = categories.find {
            it.name.equals(sms.suggestedCategory, ignoreCase = true) &&
            it.type.equals(sms.type, ignoreCase = true)
        } ?: categories.find {
            (it.name.equals("Other", ignoreCase = true) || it.name.equals("Others", ignoreCase = true) || it.name.equals("Other Income", ignoreCase = true)) &&
            it.type.equals(sms.type, ignoreCase = true)
        } ?: categories.firstOrNull { it.type == sms.type }

        val initialRow = com.moneymanagement.app.data.TransactionRow(
            txn = com.moneymanagement.app.data.Transaction(
                id = 0,
                accountId = if (matchedCard != null) null else (matchedAccount?.id ?: preferredDefaultAccount(accounts)?.id ?: 1L),
                toAccountId = null,
                categoryId = matchedCategory?.id,
                creditCardId = matchedCard?.id,
                type = sms.type,
                amount = sms.amount,
                note = sms.merchantOrNote,
                txnDate = if (sms.txnDate.length >= 10) sms.txnDate.substring(0, 10) else java.time.LocalDate.now().toString(),
                createdAt = com.moneymanagement.app.data.nowIso(),
            ),
            categoryName = matchedCategory?.name,
            accountName = if (matchedCard != null) null else matchedAccount?.name,
            toAccountName = null,
            creditCardName = matchedCard?.cardName,
        )

        TransactionDialog(
            accounts = accounts,
            categories = categories,
            creditCards = creditCards,
            initial = initialRow,
            initialType = sms.type,
            frameworkSnapshot = frameworkSnapshot,
            recurringTransactions = recurringTransactions,
            onDismiss = { editingSms = null },
            onSave = { accountId, type, amount, txnDate, categoryId, toAccountId, creditCardId, note, tags ->
                viewModel.approveSms(
                    sms = sms,
                    accountId = accountId,
                    categoryId = categoryId,
                    toAccountId = toAccountId,
                    note = note,
                    creditCardId = creditCardId,
                    overrideType = type,
                    overrideAmount = amount,
                    overrideTxnDate = txnDate,
                    tags = tags,
                    defaultNote = context.getString(R.string.sms_default_note),
                    notifyContext = context,
                )
                editingSms = null
                Toast.makeText(context, context.getString(R.string.sms_txn_logged_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    scheduleSetupSms?.let { (sms, chosenCardId) ->
        val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
        val isEmiHint = sms.suggestedTags.contains("EMI", ignoreCase = true) ||
            sms.rawBody.contains("emi", ignoreCase = true) ||
            sms.rawBody.contains("installment", ignoreCase = true)
        RecurringOrEmiEditorSheet(
            item = null,
            accounts = accounts,
            creditCards = creditCards,
            categories = categories,
            currencySymbol = currencySymbol,
            defaultCreditCardId = chosenCardId ?: sms.suggestedCreditCardId,
            defaultScheduleKind = if (isEmiHint) {
                RecurringTransaction.SCHEDULE_KIND_EMI
            } else {
                RecurringTransaction.SCHEDULE_KIND_STANDARD
            },
            defaultAmount = sms.amount,
            defaultNote = sms.merchantOrNote,
            recurringTransactions = recurringTransactions,
            onDismiss = { scheduleSetupSms = null },
            onSave = { draft ->
                viewModel.addRecurringSchedule(draft, smsId = sms.id, notifyContext = context)
                scheduleSetupSms = null
                Toast.makeText(context, context.getString(R.string.cc_schedule_saved_toast), Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showApproveAllConfirmDialog && pendingList.isNotEmpty() && accounts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showApproveAllConfirmDialog = false },
            icon = { Icon(Icons.Filled.DoneAll, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.sms_approve_all_title)) },
            text = {
                Text(pluralStringResource(R.plurals.sms_approve_all_body, pendingList.size, pendingList.size))
            },
            confirmButton = {
                Button(
                    onClick = soundClick {
                        showApproveAllConfirmDialog = false
                        viewModel.approveAll(
                            defaultAccountId = preferredDefaultAccount(accounts)?.id ?: accounts.first().id,
                            defaultNote = context.getString(R.string.sms_default_note),
                            notifyContext = context,
                        )
                        Toast.makeText(context, context.getString(R.string.sms_approved_all_toast), Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(stringResource(R.string.sms_approve_all_cta))
                }
            },
            dismissButton = {
                TextButton(onClick = { showApproveAllConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmsDraftCard(
    sms: SmsInbox,
    accounts: List<Account>,
    categories: List<Category>,
    creditCards: List<com.moneymanagement.app.data.CreditCard>,
    onApprove: (accountId: Long?, creditCardId: Long?, categoryId: Long?, type: String, note: String?) -> Unit,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onLinkCardLast4: (cardId: Long, last4: String) -> Unit = { _, _ -> },
    onSetupSchedule: (selectedCardId: Long?) -> Unit = {},
) {
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    var currentType by remember(sms.id) { mutableStateOf(sms.type) }

    val initialCardMatch = remember(sms.id, creditCards) {
        com.moneymanagement.app.sms.SmsParser.findMatchingCreditCard(
            creditCards = creditCards,
            accountReference = sms.accountReference,
            rawBody = sms.rawBody,
            type = sms.type,
            suggestedCreditCardId = sms.suggestedCreditCardId,
        )
    }
    val smsLast4 = remember(sms.accountReference) {
        com.moneymanagement.app.sms.SmsParser.extractLast4Digits(sms.accountReference)
    }
    val isCardSms = remember(sms.rawBody) {
        com.moneymanagement.app.sms.SmsParser.isLikelyCardSms(sms.rawBody)
    }
    // Always show saved credit cards on expense SMS (matched card first, never hiding alternatives)
    val visibleCreditCards = remember(currentType, creditCards, initialCardMatch) {
        if (currentType != "expense") {
            emptyList()
        } else if (initialCardMatch != null) {
            listOf(initialCardMatch) + creditCards.filter { it.id != initialCardMatch.id }
        } else {
            creditCards
        }
    }
    val isEmiOrSubscriptionHint = remember(sms.suggestedTags, sms.rawBody, currentType) {
        currentType == "expense" && (
            sms.suggestedTags.contains("EMI", ignoreCase = true) ||
                sms.suggestedTags.contains("Subscription", ignoreCase = true) ||
                sms.rawBody.contains("emi", ignoreCase = true) ||
                sms.rawBody.contains("autopay", ignoreCase = true) ||
                sms.rawBody.contains("subscription", ignoreCase = true)
            )
    }
    var selectedCreditCardId by remember(sms.id, creditCards) {
        mutableStateOf(if (sms.type == "expense") initialCardMatch?.id else null)
    }
    var selectedAccountId by remember(sms.id, accounts, creditCards) {
        val matched = accounts.find { acc ->
            sms.suggestedAccountId != null && acc.id == sms.suggestedAccountId
        } ?: accounts.find { acc ->
            sms.accountReference != null && acc.name.contains(sms.accountReference.replace("XX", ""), ignoreCase = true)
        } ?: preferredDefaultAccount(accounts)
        mutableStateOf(if (initialCardMatch != null && sms.type == "expense") null else matched?.id)
    }

    var selectedCategoryId by remember(sms.id, categories, currentType) {
        val matched = categories.find { cat ->
            cat.name.equals(sms.suggestedCategory, ignoreCase = true) &&
            cat.type.equals(currentType, ignoreCase = true)
        } ?: categories.find { cat ->
            (cat.name.equals("Other", ignoreCase = true) || cat.name.equals("Others", ignoreCase = true) || cat.name.equals("Other Income", ignoreCase = true)) &&
            cat.type.equals(currentType, ignoreCase = true)
        } ?: categories.firstOrNull { it.type == currentType }
        mutableStateOf(matched?.id)
    }

    var expandedSms by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Title/Merchant, Amount & Type Avatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = sms.merchantOrNote ?: stringResource(R.string.sms_default_note),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(localizedRelativeDateLabel(sms.txnDate))
                            if (!sms.accountReference.isNullOrBlank()) {
                                append(" • ")
                                append(sms.accountReference)
                            }
                            append(" (${sms.sender})")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = "${if (currentType == "expense") "-" else "+"}$currencySymbol ${formatMoney(sms.amount, 2)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (currentType == "expense") ExpenseRed else IncomeGreen,
                )
            }

            // Type Selector Chips: Expense vs Income
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = currentType == "expense",
                    onClick = soundClick {
                        currentType = "expense"
                    },
                    label = { Text(localizedTransactionType("expense"), style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(14.dp), tint = ExpenseRed)
                    },
                )
                FilterChip(
                    selected = currentType == "income",
                    onClick = soundClick {
                        currentType = "income"
                        if (selectedCreditCardId != null) {
                            selectedCreditCardId = null
                            if (selectedAccountId == null) {
                                selectedAccountId = preferredDefaultAccount(accounts)?.id
                            }
                        }
                    },
                    label = { Text(localizedTransactionType("income"), style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(14.dp), tint = IncomeGreen)
                    },
                )
            }

            // Raw SMS expandable preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clickable(onClick = soundClick { expandedSms = !expandedSms }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (expandedSms) sms.rawBody else stringResource(R.string.sms_view_original),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expandedSms) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Picker Chips (dynamically filtered by currentType)
            val filteredCategories = categories.filter { it.type == currentType }
            if (filteredCategories.isNotEmpty()) {
                Text(stringResource(R.string.sms_category_prefix), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    filteredCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = soundClick { selectedCategoryId = cat.id },
                            label = { Text(localizedCategoryName(cat.name), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Account / Credit Card Picker Chips
            val showCardChoices = currentType == "expense" && visibleCreditCards.isNotEmpty()
            if (accounts.isNotEmpty() || showCardChoices) {
                Text(
                    stringResource(if (showCardChoices) R.string.sms_pay_target_prefix else R.string.sms_account_prefix),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedCreditCardId == null && selectedAccountId == acc.id,
                            onClick = soundClick {
                                selectedAccountId = acc.id
                                selectedCreditCardId = null
                            },
                            label = { Text(localizedAccountName(acc.name), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                    if (showCardChoices) {
                        visibleCreditCards.forEach { card ->
                            val isSuggested = initialCardMatch?.id == card.id
                            val baseLabel = if (!card.lastFourDigits.isNullOrBlank()) {
                                stringResource(R.string.sms_card_last4_chip_label, card.cardName, card.lastFourDigits)
                            } else {
                                stringResource(R.string.sms_card_chip_label, card.cardName)
                            }
                            val cardLabel = if (isSuggested) {
                                "$baseLabel · ${stringResource(R.string.sms_card_suggested_chip)}"
                            } else {
                                baseLabel
                            }
                            FilterChip(
                                selected = selectedCreditCardId == card.id,
                                onClick = soundClick {
                                    selectedCreditCardId = card.id
                                    selectedAccountId = null
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.CreditCard,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                                label = { Text(cardLabel, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                if (currentType == "expense" && isCardSms && smsLast4 != null && initialCardMatch == null && selectedCreditCardId != null) {
                    SuggestionChip(
                        onClick = soundClick { onLinkCardLast4(selectedCreditCardId!!, smsLast4) },
                        icon = { Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                text = stringResource(R.string.sms_card_link_last4_cta, smsLast4),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            if (isEmiOrSubscriptionHint) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.sms_detected_emi_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = soundClick { onSetupSchedule(if (currentType == "expense") selectedCreditCardId else null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.sms_setup_monthly_cta),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons: Approve, Edit, Dismiss
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = soundClick(onDismiss),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.sms_dismiss_cta), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }

                IconButton(
                    onClick = soundClick(onEdit),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit), tint = MaterialTheme.colorScheme.primary)
                }

                Button(
                    onClick = soundClick {
                        val ccId = if (currentType == "expense") selectedCreditCardId else null
                        val accId = if (ccId != null) null else (selectedAccountId ?: preferredDefaultAccount(accounts)?.id ?: 1L)
                        onApprove(accId, ccId, selectedCategoryId, currentType, sms.merchantOrNote)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1.3f),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.sms_confirm_cta), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
