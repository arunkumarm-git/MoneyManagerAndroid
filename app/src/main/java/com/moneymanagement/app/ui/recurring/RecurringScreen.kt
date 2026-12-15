package com.moneymanagement.app.ui.recurring

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Snooze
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.PaymentReminder
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.calculateEmiProgressFraction
import com.moneymanagement.app.data.calculateRemainingEmiAmount
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.SectionHeader
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedAccountName
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedFrequency
import com.moneymanagement.app.ui.common.localizedTransactionType
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProFeatureLockedScreen
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
private fun localizedDaysUntilLabel(nextDueDateStr: String): String {
    val days = remember(nextDueDateStr) {
        runCatching {
            val today = LocalDate.now()
            val target = LocalDate.parse(nextDueDateStr)
            ChronoUnit.DAYS.between(today, target)
        }.getOrNull()
    } ?: return nextDueDateStr

    return when {
        days < 0 -> stringResource(R.string.recurring_days_overdue, (-days).toInt())
        days == 0L -> stringResource(R.string.recurring_due_today)
        days == 1L -> stringResource(R.string.recurring_due_tomorrow)
        days <= 7 -> stringResource(R.string.recurring_in_days_soon, days.toInt())
        else -> stringResource(R.string.recurring_in_days, days.toInt())
    }
}

private val FREQUENCY_ORDER = listOf("daily", "weekly", "monthly", "yearly")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun RecurringScreen(
    repository: MoneyRepository,
    onBack: (() -> Unit)? = null,
    onNavigateToCards: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val items by repository.recurringTransactions.collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by repository.paymentReminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val accounts by repository.accounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val creditCards by repository.creditCards.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by repository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<RecurringTransaction?>(null) }
    var deletingItem by remember { mutableStateOf<RecurringTransaction?>(null) }
    var showAddReminderSheet by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<PaymentReminder?>(null) }
    var deletingReminder by remember { mutableStateOf<PaymentReminder?>(null) }
    var payingReminder by remember { mutableStateOf<PaymentReminder?>(null) }
    var selectedFilter by remember { mutableStateOf("all") } // "all" | "reminders" | "cards" | "emi"

    val gateRecurringEdit: (() -> Unit) -> Unit = { action ->
        if (entitlement.hasProAccess) action() else launchPaywall(ProFeatureHighlight.RECURRING)
    }

    val accountById = remember(accounts) { accounts.associateBy { it.id } }
    val cardById = remember(creditCards) { creditCards.associateBy { it.id } }
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val filteredItems = remember(items, selectedFilter) {
        when (selectedFilter) {
            "reminders" -> emptyList()
            "cards" -> items.filter { it.creditCardId != null }
            "emi" -> items.filter { it.isEmi }
            else -> items
        }
    }
    val showRemindersSection = selectedFilter == "all" || selectedFilter == "reminders"
    val grouped = remember(filteredItems) {
        FREQUENCY_ORDER
            .mapNotNull { freq -> filteredItems.filter { it.frequency == freq }.takeIf { it.isNotEmpty() }?.let { freq to it } }
            .toMap()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.recurring_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    if (entitlement.hasProAccess) {
                        IconButton(onClick = soundClick { showAddReminderSheet = true }) {
                            Icon(
                                Icons.Filled.NotificationsActive,
                                contentDescription = stringResource(R.string.payment_reminder_add_cta),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (entitlement.hasProAccess) {
                ExtendedFloatingActionButton(
                    onClick = soundClick { gateRecurringEdit { showAddDialog = true } },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.recurring_add_cta), fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        if (!entitlement.hasProAccess) {
            ProFeatureLockedScreen(
                feature = ProFeatureHighlight.RECURRING,
                icon = Icons.Filled.Autorenew,
                bullets = listOf(
                    stringResource(R.string.recurring_locked_b1),
                    stringResource(R.string.recurring_locked_b2),
                    stringResource(R.string.recurring_locked_b3),
                ),
                savedDataNote = if (items.isNotEmpty() || reminders.isNotEmpty()) {
                    stringResource(R.string.recurring_locked_saved_note, items.size, reminders.size)
                } else {
                    null
                },
                onUnlockClick = { launchPaywall(ProFeatureHighlight.RECURRING) },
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
            if (items.isEmpty() && reminders.isEmpty()) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Filled.Autorenew,
                            title = stringResource(R.string.recurring_empty_title),
                            subtitle = stringResource(R.string.recurring_empty_sub),
                            actionLabel = stringResource(R.string.payment_reminder_add_cta),
                            onAction = { showAddReminderSheet = true },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (reminders.isNotEmpty() || items.any { it.creditCardId != null || it.isEmi }) {
                        item(key = "recurring-filters") {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = selectedFilter == "all",
                                    onClick = soundClick { selectedFilter = "all" },
                                    label = { Text(stringResource(R.string.type_all)) },
                                )
                                FilterChip(
                                    selected = selectedFilter == "reminders",
                                    onClick = soundClick { selectedFilter = "reminders" },
                                    label = { Text(stringResource(R.string.payment_reminder_filter_label)) },
                                )
                                if (items.any { it.creditCardId != null }) {
                                    FilterChip(
                                        selected = selectedFilter == "cards",
                                        onClick = soundClick { selectedFilter = "cards" },
                                        label = { Text(stringResource(R.string.recurring_filter_cards)) },
                                    )
                                }
                                if (items.any { it.isEmi }) {
                                    FilterChip(
                                        selected = selectedFilter == "emi",
                                        onClick = soundClick { selectedFilter = "emi" },
                                        label = { Text(stringResource(R.string.recurring_filter_emi)) },
                                    )
                                }
                            }
                        }
                    }
                    if (showRemindersSection && reminders.isNotEmpty()) {
                        item(key = "header-payment-reminders") {
                            SectionHeader(
                                title = stringResource(R.string.payment_reminder_section_title),
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                        }
                        items(reminders, key = { "rem-${it.id}" }) { reminder ->
                            val acc = reminder.accountId?.let { accountById[it] }
                            val card = reminder.creditCardId?.let { cardById[it] }
                            val cat = categoryById[reminder.categoryId]
                            val sourceLabel = when {
                                card != null -> stringResource(R.string.common_card_suffix, card.cardName)
                                acc != null -> localizedAccountName(acc.name)
                                else -> null
                            }
                            PaymentReminderCard(
                                reminder = reminder,
                                sourceName = sourceLabel,
                                categoryName = cat?.name?.let { localizedCategoryName(it) },
                                currencySymbol = currencySymbol,
                                onToggleActive = { active ->
                                    scope.launch { repository.togglePaymentReminderActive(reminder.id, active) }
                                },
                                onMarkPaid = { payingReminder = reminder },
                                onSnoozeOneDay = {
                                    scope.launch {
                                        repository.snoozePaymentReminder(reminder.id, 1)
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.payment_reminder_snoozed_toast),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                                onEdit = { editingReminder = reminder },
                                onDelete = { deletingReminder = reminder },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    grouped.forEach { (freq, freqItems) ->
                        item(key = "header-$freq") {
                            SectionHeader(
                                title = localizedFrequency(freq),
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                        }
                        items(freqItems, key = { it.id }) { item ->
                            val acc = item.accountId?.let { accountById[it] }
                            val card = item.creditCardId?.let { cardById[it] }
                            val cat = categoryById[item.categoryId]
                            val sourceLabel = when {
                                card != null -> stringResource(R.string.common_card_suffix, card.cardName)
                                acc != null -> localizedAccountName(acc.name)
                                else -> stringResource(R.string.recurring_account_fallback)
                            }
                            RecurringCard(
                                item = item,
                                sourceName = sourceLabel,
                                isCardSource = card != null,
                                categoryName = cat?.name?.let { localizedCategoryName(it) } ?: localizedTransactionType(item.type),
                                currencySymbol = currencySymbol,
                                onToggleActive = { active ->
                                    gateRecurringEdit {
                                        scope.launch { repository.toggleRecurringActive(item.id, active) }
                                    }
                                },
                                onRecordNow = {
                                    gateRecurringEdit {
                                        scope.launch {
                                            val posted = repository.recordRecurringInstallmentNow(item.id)
                                            if (posted) {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.recurring_logged_toast),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onEdit = { gateRecurringEdit { editingItem = item } },
                                onDelete = { deletingItem = item },
                                onViewCard = if (card != null && onNavigateToCards != null) onNavigateToCards else null,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    item(key = "fab_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAddDialog || editingItem != null) {
        RecurringOrEmiEditorSheet(
            item = editingItem,
            accounts = accounts,
            creditCards = creditCards,
            categories = categories,
            currencySymbol = currencySymbol,
            recurringTransactions = items,
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onSave = { draft ->
                scope.launch {
                    val currentEditing = editingItem
                    if (currentEditing != null) {
                        repository.updateRecurringTransaction(
                            id = currentEditing.id,
                            accountId = draft.accountId,
                            toAccountId = null,
                            creditCardId = draft.creditCardId,
                            categoryId = draft.categoryId,
                            type = draft.type,
                            amount = draft.amount,
                            frequency = draft.frequency,
                            scheduleKind = draft.scheduleKind,
                            totalInstallments = draft.totalInstallments,
                            completedInstallments = draft.completedInstallments,
                            principalAmount = draft.principalAmount,
                            interestRateApr = draft.interestRateApr,
                            startDate = draft.startDate,
                            nextDueDate = draft.nextDueDate,
                            note = draft.note,
                            autoApply = draft.autoApply,
                            isActive = draft.isActive,
                            blocksCardLimit = draft.blocksCardLimit,
                        )
                    } else {
                        repository.addRecurringTransaction(
                            accountId = draft.accountId,
                            toAccountId = null,
                            creditCardId = draft.creditCardId,
                            categoryId = draft.categoryId,
                            type = draft.type,
                            amount = draft.amount,
                            frequency = draft.frequency,
                            scheduleKind = draft.scheduleKind,
                            totalInstallments = draft.totalInstallments,
                            completedInstallments = draft.completedInstallments,
                            principalAmount = draft.principalAmount,
                            interestRateApr = draft.interestRateApr,
                            startDate = draft.startDate,
                            nextDueDate = draft.nextDueDate,
                            note = draft.note,
                            autoApply = draft.autoApply,
                            isActive = draft.isActive,
                            blocksCardLimit = draft.blocksCardLimit,
                        )
                    }
                    showAddDialog = false
                    editingItem = null
                }
            },
        )
    }

    deletingItem?.let { item ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.recurring_delete_title),
            message = stringResource(R.string.recurring_delete_message),
            onDismiss = { deletingItem = null },
            onConfirm = {
                scope.launch {
                    repository.deleteRecurringTransaction(item.id)
                    deletingItem = null
                }
            },
        )
    }

    if (showAddReminderSheet || editingReminder != null) {
        PaymentReminderEditorSheet(
            item = editingReminder,
            accounts = accounts,
            creditCards = creditCards,
            categories = categories,
            currencySymbol = currencySymbol,
            onDismiss = {
                showAddReminderSheet = false
                editingReminder = null
            },
            onSave = { reminder ->
                scope.launch {
                    repository.upsertPaymentReminder(reminder)
                    showAddReminderSheet = false
                    editingReminder = null
                }
            },
        )
    }

    payingReminder?.let { reminder ->
        MarkPaymentReminderPaidDialog(
            reminder = reminder,
            currencySymbol = currencySymbol,
            onDismiss = { payingReminder = null },
            onConfirm = { amount, logTxn ->
                scope.launch {
                    repository.markPaymentReminderPaid(
                        id = reminder.id,
                        paidAmount = amount,
                        logTransaction = logTxn,
                    )
                    payingReminder = null
                    Toast.makeText(
                        context,
                        context.getString(R.string.payment_reminder_paid_toast),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
    }

    deletingReminder?.let { reminder ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.payment_reminder_delete_title),
            message = stringResource(R.string.payment_reminder_delete_message, reminder.title),
            onDismiss = { deletingReminder = null },
            onConfirm = {
                scope.launch {
                    repository.deletePaymentReminder(reminder.id)
                    deletingReminder = null
                }
            },
        )
    }
}

@Composable
private fun RecurringCard(
    item: RecurringTransaction,
    sourceName: String,
    isCardSource: Boolean,
    categoryName: String,
    currencySymbol: String,
    onToggleActive: (Boolean) -> Unit,
    onRecordNow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewCard: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }

    val (accentStart, accentEnd) = if (item.type == "income")
        IncomeGreen.copy(alpha = 0.7f) to IncomeGreen
    else
        ExpenseRed.copy(alpha = 0.7f) to ExpenseRed

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Left accent border clipped cleanly by Card shape
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (item.isEmi) 114.dp else 88.dp)
                    .background(Brush.verticalGradient(listOf(accentStart, accentEnd))),
            )
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(accentStart, accentEnd))
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isCardSource) Icons.Filled.CreditCard else Icons.Filled.Autorenew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(
                                item.note?.ifBlank { null } ?: categoryName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                sourceName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = item.isActive,
                            onCheckedChange = { onToggleActive(it) },
                        )
                        Box {
                            IconButton(onClick = soundClick { showMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more_options), modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                if (item.isActive) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(
                                                    if (item.isEmi) R.string.emi_record_now_cta else R.string.recurring_record_now_cta
                                                )
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                                        onClick = { showMenu = false; onRecordNow() },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_edit)) },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = { showMenu = false; onEdit() },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_delete)) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = { showMenu = false; onDelete() },
                                )
                            }
                        }
                    }
                }

                if (item.isEmi && item.totalInstallments != null && item.totalInstallments > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val remainingAmt = calculateRemainingEmiAmount(item)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.emi_progress_count,
                                item.completedInstallments,
                                item.totalInstallments,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                R.string.emi_remaining_amount,
                                currencySymbol,
                                formatMoney(remainingAmt, 0),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { calculateEmiProgressFraction(item) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val isFinished = item.isEmi && item.totalInstallments != null && item.remainingInstallments == 0
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = if (isFinished) {
                                    stringResource(R.string.emi_completed_badge)
                                } else {
                                    localizedDaysUntilLabel(item.nextDueDate)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (item.isEmi) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    stringResource(R.string.cc_emi_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        } else if (item.autoApply) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    stringResource(R.string.recurring_auto_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (isCardSource && onViewCard != null) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .clickable(onClick = soundClick(onViewCard)),
                            ) {
                                Text(
                                    stringResource(R.string.recurring_view_card_hub),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    Text(
                        "$currencySymbol ${formatMoney(item.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.type == "income") IncomeGreen else ExpenseRed,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentReminderCard(
    reminder: PaymentReminder,
    sourceName: String?,
    categoryName: String?,
    currencySymbol: String,
    onToggleActive: (Boolean) -> Unit,
    onMarkPaid: () -> Unit,
    onSnoozeOneDay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dueBadge = localizedDaysUntilLabel(reminder.nextDueDate)
    val daysUntil = remember(reminder.nextDueDate) {
        runCatching {
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(reminder.nextDueDate))
        }.getOrNull() ?: 99L
    }
    val isUrgent = reminder.isActive && daysUntil <= 3L

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isUrgent) ExpenseRed.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = if (isUrgent) ExpenseRed else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = reminder.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOfNotNull(
                            localizedFrequency(reminder.frequency),
                            sourceName,
                            categoryName,
                        ).joinToString(" • ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = reminder.isActive,
                        onCheckedChange = onToggleActive,
                    )
                    Box {
                        IconButton(onClick = soundClick { menuExpanded = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit)) },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = soundClick {
                                    menuExpanded = false
                                    onEdit()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete)) },
                                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                onClick = soundClick {
                                    menuExpanded = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isUrgent) ExpenseRed.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = "$dueBadge • ${reminder.nextDueDate}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUrgent) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = reminder.amount?.takeIf { it > 0.0 }?.let { "$currencySymbol ${formatMoney(it)}" }
                        ?: stringResource(R.string.payment_reminder_variable_amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (reminder.amount != null) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (reminder.isActive) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(onClick = soundClick(onMarkPaid)) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.payment_reminder_action_mark_paid))
                    }
                    OutlinedButton(onClick = soundClick(onSnoozeOneDay)) {
                        Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.payment_reminder_action_snooze_1d))
                    }
                }
            }
        }
    }
}
