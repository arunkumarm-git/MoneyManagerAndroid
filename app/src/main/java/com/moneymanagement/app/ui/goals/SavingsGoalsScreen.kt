package com.moneymanagement.app.ui.goals

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.SavingsGoal
import com.moneymanagement.app.data.StreakCalculator
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.AppDatePickerField
import com.moneymanagement.app.ui.common.CelebrationPayload
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GoalTargetIllustration
import com.moneymanagement.app.ui.common.InfoHelpDialog
import com.moneymanagement.app.ui.common.InfoHelpIconButton
import com.moneymanagement.app.ui.common.MilestoneCelebrationSheet
import com.moneymanagement.app.ui.common.PeakConfirmationBanner
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedTransactionItemDate
import com.moneymanagement.app.ui.common.soundClick
import kotlin.math.ceil
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.ProPausedBanner
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.theme.EmergencyCyan
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import com.moneymanagement.app.ui.theme.SavingsGold
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Heuristically pick an emoji for a goal based on its name. */
private fun goalEmoji(name: String): String {
    val lower = name.lowercase()
    return when {
        "vacation" in lower || "trip" in lower || "travel" in lower || "holiday" in lower -> "✈️"
        "laptop" in lower || "computer" in lower || "pc" in lower || "mac" in lower -> "💻"
        "phone" in lower || "mobile" in lower || "iphone" in lower -> "📱"
        "car" in lower || "bike" in lower || "vehicle" in lower -> "🚗"
        "home" in lower || "house" in lower || "rent" in lower || "flat" in lower -> "🏠"
        "wedding" in lower || "marriage" in lower -> "💍"
        "baby" in lower || "child" in lower -> "👶"
        "education" in lower || "course" in lower || "degree" in lower || "school" in lower || "college" in lower -> "🎓"
        "emergency" in lower || "fund" in lower || "safety" in lower -> "🛡️"
        "invest" in lower || "stock" in lower || "crypto" in lower -> "📈"
        "health" in lower || "medical" in lower || "gym" in lower || "fitness" in lower -> "💪"
        "gift" in lower || "present" in lower -> "🎁"
        "book" in lower || "read" in lower -> "📚"
        "watch" in lower || "gold" in lower || "jewelry" in lower -> "⌚"
        else -> "🎯"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SavingsGoalsScreen(
    repository: MoneyRepository,
    onBack: (() -> Unit)? = null,
    onNavigateToEmergencyFund: (() -> Unit)? = null,
) {
    val goals by repository.savingsGoals.collectAsStateWithLifecycle(initialValue = emptyList())
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var depositingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var showGoalsHelpDialog by remember { mutableStateOf(false) }
    var celebrationPayload by remember { mutableStateOf<CelebrationPayload?>(null) }
    var peakBanner by remember { mutableStateOf<Pair<String, String?>?>(null) }

    val onAddGoalClick: () -> Unit = {
        if (entitlement.hasProAccess || goals.size < 1) {
            showAddDialog = true
        } else {
            launchPaywall(ProFeatureHighlight.GOALS)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.goals_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    InfoHelpIconButton(
                        contentDescription = stringResource(R.string.help_goals_cd),
                        onClick = { showGoalsHelpDialog = true },
                    )
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = soundClick(onAddGoalClick),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.goals_new_cta), fontWeight = FontWeight.SemiBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            ) {
                if (!entitlement.hasProAccess && goals.size >= 1) {
                    item(key = "pro_paused") {
                        ProPausedBanner(
                            title = stringResource(R.string.goals_free_banner_title),
                            subtitle = stringResource(R.string.goals_free_banner_sub),
                            onUnlockClick = { launchPaywall(ProFeatureHighlight.GOALS) },
                        )
                    }
                }
                if (onNavigateToEmergencyFund != null) {
                    item(key = "emergency_banner") {
                        EmergencyFundCalloutBanner(onClick = soundClick { onNavigateToEmergencyFund() })
                    }
                }

                if (goals.isEmpty()) {
                    item(key = "empty_goals") {
                        EmptyState(
                            icon = Icons.Filled.Savings,
                            title = stringResource(R.string.goals_empty_title),
                            subtitle = stringResource(R.string.goals_empty_sub),
                            actionLabel = stringResource(R.string.goals_create_first_cta),
                            onAction = onAddGoalClick,
                            illustration = { GoalTargetIllustration() },
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    items(goals, key = { it.id }) { goal ->
                        SavingsGoalCard(
                            goal = goal,
                            currencySymbol = currencySymbol,
                            onDepositClick = { depositingGoal = goal },
                            onEdit = { editingGoal = goal },
                            onDelete = { deletingGoal = goal },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                item(key = "fab_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
            }
            PeakConfirmationBanner(
                visible = peakBanner != null,
                title = peakBanner?.first.orEmpty(),
                detail = peakBanner?.second,
                onDismiss = { peakBanner = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }

    if (showAddDialog || editingGoal != null) {
        EditSheet(
            onDismiss = {
                showAddDialog = false
                editingGoal = null
            },
            title = if (editingGoal == null) stringResource(R.string.goals_create_title) else stringResource(R.string.goals_edit_title),
        ) { dismiss ->
            GoalSheetContent(
                goal = editingGoal,
                currencySymbol = currencySymbol,
                onDismiss = dismiss,
                onSave = { name, target, current, targetDate, colorHex ->
                    scope.launch {
                        if (editingGoal != null) {
                            repository.updateSavingsGoal(editingGoal!!.id, name, target, current, targetDate, colorHex)
                        } else {
                            repository.addSavingsGoal(name, target, current, targetDate, colorHex)
                        }
                        dismiss()
                    }
                },
            )
        }
    }

    depositingGoal?.let { goal ->
        EditSheet(
            onDismiss = { depositingGoal = null },
            title = stringResource(R.string.goals_add_funds_title, goal.name),
        ) { dismiss ->
            DepositSheetContent(
                goal = goal,
                currencySymbol = currencySymbol,
                onDismiss = dismiss,
                onConfirm = { amount ->
                    scope.launch {
                        val pre = StreakCalculator.computeGoalMilestones(goal.currentAmount, goal.targetAmount)
                        val post = StreakCalculator.computeGoalMilestones(goal.currentAmount + amount, goal.targetAmount)
                        repository.depositToSavingsGoal(goal.id, amount)
                        dismiss()
                        when {
                            !pre.isComplete && post.isComplete -> {
                                celebrationPayload = CelebrationPayload(
                                    title = context.getString(R.string.goals_celebration_title, goal.name),
                                    subtitle = context.getString(R.string.goals_celebration_sub),
                                    metricLabel = context.getString(
                                        R.string.goals_celebration_metric,
                                        currencySymbol,
                                        formatMoney(goal.targetAmount, 0),
                                    ),
                                    primaryCtaLabel = context.getString(R.string.action_done),
                                )
                            }
                            (post.percentage / 25) > (pre.percentage / 25) && post.percentage < 100 -> {
                                val milestone = (post.percentage / 25) * 25
                                peakBanner = context.getString(R.string.goals_milestone_toast_title, milestone) to
                                    context.getString(
                                        R.string.goals_deposit_banner_sub,
                                        post.percentage,
                                        currencySymbol,
                                        formatMoney(post.amountToFinish, 0),
                                    )
                            }
                            else -> {
                                peakBanner = context.getString(R.string.goals_deposit_banner_title, goal.name) to
                                    context.getString(
                                        R.string.goals_deposit_banner_sub,
                                        post.percentage,
                                        currencySymbol,
                                        formatMoney(post.amountToFinish, 0),
                                    )
                            }
                        }
                    }
                },
            )
        }
    }

    deletingGoal?.let { goal ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.goals_delete_title, goal.name),
            message = stringResource(R.string.goals_delete_message),
            confirmLabel = stringResource(R.string.goals_delete_confirm),
            onDismiss = { deletingGoal = null },
            onConfirm = {
                scope.launch {
                    repository.deleteSavingsGoal(goal.id)
                    deletingGoal = null
                }
            },
        )
    }

    if (showGoalsHelpDialog) {
        InfoHelpDialog(
            title = stringResource(R.string.tip_goals_title),
            message = stringResource(R.string.tip_goals_body),
            onDismiss = { showGoalsHelpDialog = false },
        )
    }

    celebrationPayload?.let { payload ->
        MilestoneCelebrationSheet(
            payload = payload,
            onDismiss = { celebrationPayload = null },
        )
    }
}

// ──────────────────────────────────────────────────────────────
// Goal Card with Arc Progress + Emoji
// ──────────────────────────────────────────────────────────────

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoal,
    currencySymbol: String,
    onDepositClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rawProgress = (if (goal.targetAmount > 0) goal.currentAmount / goal.targetAmount else 0.0)
        .coerceIn(0.0, 1.0)
    val milestone = remember(goal.currentAmount, goal.targetAmount) {
        StreakCalculator.computeGoalMilestones(goal.currentAmount, goal.targetAmount)
    }
    val percentage = milestone.percentage
    val isComplete = milestone.isComplete

    var showMenu by remember { mutableStateOf(false) }

    val arcColor = when {
        rawProgress >= 1.0 -> IncomeGreen
        rawProgress >= 0.8 -> SavingsGold
        rawProgress >= 0.5 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                // Arc progress ring
                ArcProgressRing(
                    progress = rawProgress.toFloat(),
                    color = arcColor,
                    emoji = goalEmoji(goal.name),
                    isComplete = isComplete,
                    modifier = Modifier.size(72.dp),
                )
                Column(
                    modifier = Modifier.padding(start = 16.dp).weight(1f),
                ) {
                    Text(
                        goal.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!goal.targetDate.isNullOrBlank()) {
                        Text(
                            stringResource(R.string.goals_target_date_label, localizedTransactionItemDate(goal.targetDate)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    // Progress text row
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "$percentage%",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = arcColor,
                        )
                        Text(
                            stringResource(R.string.goals_achieved_percent),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                Box {
                    IconButton(onClick = soundClick { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more_options))
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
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

            Spacer(modifier = Modifier.height(16.dp))

            // Amount row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        stringResource(R.string.goals_saved_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "$currencySymbol ${formatMoney(goal.currentAmount, 0)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (isComplete) stringResource(R.string.goals_completed_badge) else stringResource(R.string.goals_remaining_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        if (isComplete) "$currencySymbol ${formatMoney(goal.targetAmount, 0)}" else "$currencySymbol ${formatMoney(goal.targetAmount - goal.currentAmount, 0)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isComplete) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Goal Gradient milestone checkpoint bar & proximity nudge
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(25, 50, 75, 100).forEach { step ->
                        val prevStep = step - 25
                        val segFill = ((percentage - prevStep) / 25f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(arcColor.copy(alpha = 0.14f)),
                        ) {
                            if (segFill > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(segFill)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(arcColor),
                                )
                            }
                        }
                    }
                }
                val nudgeText = when {
                    milestone.isComplete -> stringResource(R.string.goals_milestone_completed_banner)
                    milestone.isNearFinish -> stringResource(
                        R.string.goals_milestone_almost_there,
                        currencySymbol,
                        formatMoney(milestone.amountToFinish, 0),
                    )
                    milestone.nextMilestonePct != null -> stringResource(
                        R.string.goals_milestone_next_step,
                        currencySymbol,
                        formatMoney(milestone.amountToNextMilestone, 0),
                        milestone.nextMilestonePct,
                    )
                    else -> ""
                }
                if (nudgeText.isNotEmpty()) {
                    Text(
                        text = nudgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (milestone.isNearFinish || milestone.isComplete) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            milestone.isComplete -> IncomeGreen
                            milestone.isNearFinish -> SavingsGold
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = soundClick(onDepositClick),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.goals_add_funds_cta), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Arc Progress Ring (Canvas)
// ──────────────────────────────────────────────────────────────

@Composable
private fun ArcProgressRing(
    progress: Float,
    color: Color,
    emoji: String,
    isComplete: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReducedMotion.current
    var animatedProgress by remember { mutableFloatStateOf(if (reduceMotion) progress else 0f) }
    val animated by animateFloatAsState(
        targetValue = animatedProgress,
        animationSpec = if (reduceMotion) snap() else tween(AppMotion.LONG_2, easing = AppMotion.EmphasizedEasing),
        label = "arc_progress",
    )
    LaunchedEffect(progress) { animatedProgress = progress }

    val trackColor = color.copy(alpha = 0.15f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 8.dp.toPx()
            val inset = strokeWidth / 2
            val arcRect = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Track
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcRect,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            // Progress
            if (animated > 0f) {
                drawArc(
                    color = color,
                    startAngle = 135f,
                    sweepAngle = 270f * animated,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRect,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            if (isComplete) "✅" else emoji,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// ──────────────────────────────────────────────────────────────
// Goal Sheet Content (inside EditSheet)
// ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalSheetContent(
    goal: SavingsGoal?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (name: String, target: Double, current: Double, targetDate: String?, colorHex: String) -> Unit,
) {
    var name by remember { mutableStateOf(goal?.name ?: "") }
    var targetText by remember { mutableStateOf(goal?.targetAmount?.toString() ?: "") }
    var currentText by remember { mutableStateOf(goal?.currentAmount?.toString() ?: "0") }
    var targetDate by remember {
        mutableStateOf(
            goal?.targetDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now().plusMonths(6)
        )
    }
    var hasTargetDate by remember { mutableStateOf(!goal?.targetDate.isNullOrBlank()) }

    // Emoji preview
    if (name.isNotBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(goalEmoji(name), fontSize = 40.sp)
        }
    }

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.goals_field_name)) },
        placeholder = { Text(stringResource(R.string.goals_field_name_hint)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    OutlinedTextField(
        value = targetText,
        onValueChange = { targetText = it },
        label = { Text(stringResource(R.string.goals_field_target_amount, currencySymbol)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    OutlinedTextField(
        value = currentText,
        onValueChange = { currentText = it },
        label = { Text(stringResource(R.string.goals_field_already_saved, currencySymbol)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.goals_set_target_date), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        androidx.compose.material3.Switch(
            checked = hasTargetDate,
            onCheckedChange = { hasTargetDate = it },
        )
    }

    if (hasTargetDate) {
        AppDatePickerField(
            label = stringResource(R.string.goals_field_target_date),
            value = targetDate,
            onChange = { targetDate = it },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Spacer(modifier = Modifier.height(4.dp))

    Button(
        onClick = soundClick {
            val target = targetText.toDoubleOrNull() ?: 0.0
            val current = currentText.toDoubleOrNull() ?: 0.0
            if (name.isNotBlank() && target > 0) {
                onSave(
                    name.trim(),
                    target,
                    current,
                    if (hasTargetDate) targetDate.toString() else null,
                    "#4A55A2",
                )
            }
        },
        enabled = name.isNotBlank() && (targetText.toDoubleOrNull() ?: 0.0) > 0,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(stringResource(R.string.goals_save_cta), fontWeight = FontWeight.Bold)
    }
}

// ──────────────────────────────────────────────────────────────
// Deposit Sheet Content
// ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DepositSheetContent(
    goal: SavingsGoal,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    val milestone = remember(goal.currentAmount, goal.targetAmount) {
        StreakCalculator.computeGoalMilestones(goal.currentAmount, goal.targetAmount)
    }

    Text(
        stringResource(R.string.goals_deposit_prompt, goal.name),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(500, 1000).forEach { preset ->
            SuggestionChip(
                onClick = soundClick { amountText = preset.toString() },
                label = { Text("+$currencySymbol$preset") },
            )
        }
        val nextPct = milestone.nextMilestonePct
        if (nextPct != null && nextPct < 100 && milestone.amountToNextMilestone > 0.0) {
            val roundedNext = ceil(milestone.amountToNextMilestone).toLong()
            SuggestionChip(
                onClick = soundClick { amountText = roundedNext.toString() },
                label = { Text(stringResource(R.string.goals_quick_next_milestone, nextPct)) },
            )
        }
        if (milestone.amountToFinish > 0.0) {
            val roundedFinish = ceil(milestone.amountToFinish).toLong()
            SuggestionChip(
                onClick = soundClick { amountText = roundedFinish.toString() },
                label = { Text(stringResource(R.string.goals_quick_finish_goal)) },
            )
        }
    }
    OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it },
        label = { Text(stringResource(R.string.goals_deposit_amount, currencySymbol)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Button(
        onClick = soundClick {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            if (amt > 0) onConfirm(amt)
        },
        enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(stringResource(R.string.goals_add_funds_cta), fontWeight = FontWeight.Bold)
    }
    TextButton(onClick = soundClick(onDismiss), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.action_cancel))
    }
}

@Composable
private fun EmergencyFundCalloutBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(EmergencyCyan.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "🛡️", fontSize = 22.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dashboard_ef_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.goals_ef_callout_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FilledTonalButton(
                onClick = onClick,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(stringResource(R.string.goals_ef_manage_cta), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

