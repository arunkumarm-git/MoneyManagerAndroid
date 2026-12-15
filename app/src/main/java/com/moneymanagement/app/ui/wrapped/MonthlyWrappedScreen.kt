package com.moneymanagement.app.ui.wrapped

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.MonthlyWrappedSummary
import com.moneymanagement.app.data.WrappedPersona
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.AuraMascot
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.ProgressStage
import com.moneymanagement.app.ui.common.StageStatus
import com.moneymanagement.app.ui.common.StagedProgressCard
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import java.io.File
import java.io.FileOutputStream
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SLIDE_COUNT = 6
private const val SLIDE_DURATION_MS = 6000L

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MonthlyWrappedScreen(
    repository: MoneyRepository,
    year: Int,
    month: Int,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: MonthlyWrappedViewModel = viewModel(
        key = "wrapped-$year-$month",
        factory = GenericViewModelFactory { MonthlyWrappedViewModel(repository, year, month) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val privacyDefault by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    var hideAmounts by remember(privacyDefault) { mutableStateOf(privacyDefault) }
    val reduceMotion = LocalReducedMotion.current
    val monthName = remember(year, month) {
        Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())
    }
    var revealStage by remember(year, month, reduceMotion) { mutableIntStateOf(if (reduceMotion) 3 else 0) }
    LaunchedEffect(state.isLoading, revealStage, reduceMotion) {
        if (!state.isLoading && state.summary != null && revealStage in 0..2) {
            if (!reduceMotion) delay(300L)
            revealStage++
        }
    }

    val summary = state.summary
    if (state.isLoading || summary == null || revealStage < 3) {
        val stageLabels = listOf(
            stringResource(R.string.wrapped_analyzing_stage1),
            stringResource(R.string.wrapped_analyzing_stage2),
            stringResource(R.string.wrapped_analyzing_stage3),
        )
        val stages = stageLabels.mapIndexed { idx, label ->
            ProgressStage(
                label = label,
                status = when {
                    idx < revealStage -> StageStatus.DONE
                    idx == revealStage -> StageStatus.ACTIVE
                    else -> StageStatus.PENDING
                },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF0F172A))))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            StagedProgressCard(
                title = stringResource(R.string.wrapped_analyzing_title, monthName),
                stages = stages,
                containerColor = Color.White.copy(alpha = 0.12f),
                contentColor = Color.White,
                accentColor = Color(0xFFFDE68A),
            )
        }
        return
    }

    if (!summary.hasEnoughData) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF0F172A)))
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
        ) {
            IconButton(
                onClick = soundClick(onClose),
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close), tint = Color.White)
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(56.dp))
                Text(
                    text = stringResource(R.string.wrapped_not_enough_data_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.wrapped_not_enough_data_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = soundClick(onClose)) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { SLIDE_COUNT })
    val scope = rememberCoroutineScope()
    var isPaused by remember { mutableStateOf(false) }

    // Auto-advance timer (paused on last slide, when user holds, or if reduced motion is enabled)
    LaunchedEffect(pagerState.currentPage, isPaused, reduceMotion) {
        if (reduceMotion || isPaused || pagerState.currentPage >= SLIDE_COUNT - 1) return@LaunchedEffect
        delay(SLIDE_DURATION_MS)
        pagerState.animateScrollToPage(pagerState.currentPage + 1)
    }

    val slideGradients = listOf(
        listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F172A)),
        listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF0F172A)),
        listOf(Color(0xFF4C1D95), Color(0xFF6D28D9), Color(0xFF1E1B4B)),
        listOf(Color(0xFF7C2D12), Color(0xFFC2410C), Color(0xFF1C1917)),
        listOf(Color(0xFF0C4A6E), Color(0xFF0369A1), Color(0xFF0F172A)),
        listOf(Color(0xFF111827), Color(0xFF1F2937), Color(0xFF0F172A)),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(slideGradients[pagerState.currentPage]))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(pagerState.currentPage) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        },
                        onTap = { offset ->
                            val isLeft = offset.x < size.width * 0.35f
                            scope.launch {
                                if (isLeft && pagerState.currentPage > 0) {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                } else if (!isLeft && pagerState.currentPage < SLIDE_COUNT - 1) {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                    )
                },
        ) { page ->
            val masked = "••••"
            fun fmt(amount: Double): String = if (hideAmounts) masked else "$currency${formatMoney(amount, 0)}"

            when (page) {
                0 -> IntroPersonaSlide(monthName = monthName, year = year, summary = summary)
                1 -> MoneyFlowSlide(summary = summary, fmt = ::fmt)
                2 -> TopCategoriesSlide(summary = summary, fmt = ::fmt)
                3 -> HabitsSlide(summary = summary, fmt = ::fmt)
                4 -> WinsAndStreaksSlide(summary = summary, fmt = ::fmt)
                else -> ShareSummarySlide(
                    monthName = monthName,
                    year = year,
                    summary = summary,
                    hideAmounts = hideAmounts,
                    onToggleHideAmounts = { hideAmounts = !hideAmounts },
                    fmt = ::fmt,
                    onShare = {
                        shareWrappedImage(
                            context = context,
                            monthName = monthName,
                            year = year,
                            summary = summary,
                            currency = currency,
                            hideAmounts = hideAmounts,
                        )
                    },
                )
            }
        }

        // Top Story Progress & Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(SLIDE_COUNT) { idx ->
                    val target = when {
                        idx < pagerState.currentPage -> 1f
                        idx == pagerState.currentPage -> 1f
                        else -> 0f
                    }
                    val progress by animateFloatAsState(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 300),
                        label = "story-bar-$idx",
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.28f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$monthName $year",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Row {
                    IconButton(onClick = soundClick { hideAmounts = !hideAmounts }) {
                        Icon(
                            imageVector = if (hideAmounts) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = stringResource(R.string.wrapped_hide_amounts),
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = soundClick(onClose)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroPersonaSlide(
    monthName: String,
    year: Int,
    summary: MonthlyWrappedSummary,
) {
    val (personaTitle, personaDesc) = when (summary.persona) {
        WrappedPersona.THE_SAVER -> stringResource(R.string.wrapped_persona_saver) to stringResource(R.string.wrapped_persona_saver_desc)
        WrappedPersona.STREAK_MASTER -> stringResource(R.string.wrapped_persona_streak) to stringResource(R.string.wrapped_persona_streak_desc)
        WrappedPersona.WEEKEND_SPENDER -> stringResource(R.string.wrapped_persona_weekend) to stringResource(R.string.wrapped_persona_weekend_desc)
        WrappedPersona.STEADY_TRACKER -> stringResource(R.string.wrapped_persona_steady) to stringResource(R.string.wrapped_persona_steady_desc)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.15f),
        ) {
            Text(
                text = stringResource(R.string.wrapped_slide_intro_kicker, monthName, year),
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFFDE68A),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = personaTitle,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = personaDesc,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatPill(
                value = "${summary.transactionCount}",
                label = stringResource(R.string.wrapped_txns_logged),
            )
            StatPill(
                value = "${summary.activeSpendDays}",
                label = stringResource(R.string.wrapped_active_days),
            )
        }
    }
}

@Composable
private fun MoneyFlowSlide(
    summary: MonthlyWrappedSummary,
    fmt: (Double) -> String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.wrapped_slide_flow_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(24.dp))
        WrappedMetricBlock(
            label = stringResource(R.string.type_income),
            value = fmt(summary.totalIncome),
            accent = Color(0xFF6EE7B7),
        )
        Spacer(modifier = Modifier.height(16.dp))
        WrappedMetricBlock(
            label = stringResource(R.string.type_expense),
            value = fmt(summary.totalExpense),
            accent = Color(0xFFFCA5A5),
        )
        Spacer(modifier = Modifier.height(16.dp))
        WrappedMetricBlock(
            label = stringResource(R.string.wrapped_net_saved),
            value = fmt(summary.netSavings),
            accent = if (summary.netSavings >= 0) Color(0xFFFDE68A) else Color(0xFFF87171),
        )
        if (summary.totalIncome > 0.0) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.wrapped_savings_rate_label, summary.savingsRatePct.toInt()),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun TopCategoriesSlide(
    summary: MonthlyWrappedSummary,
    fmt: (Double) -> String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.wrapped_slide_categories_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(24.dp))
        if (summary.topCategories.isEmpty()) {
            Text(
                text = stringResource(R.string.wrapped_no_expenses),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.8f),
            )
        } else {
            summary.topCategories.forEachIndexed { idx, cat ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "#${idx + 1} ${localizedCategoryName(cat.name)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${fmt(cat.amount)} (${cat.percentage.toInt()}%)",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFE9D5FF),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (cat.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = Color(0xFFC084FC),
                        trackColor = Color.White.copy(alpha = 0.16f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitsSlide(
    summary: MonthlyWrappedSummary,
    fmt: (Double) -> String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(R.string.wrapped_slide_habits_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
        summary.topMerchantName?.let { merchant ->
            WrappedMetricBlock(
                label = stringResource(R.string.wrapped_top_merchant_label, summary.topMerchantCount),
                value = "$merchant • ${fmt(summary.topMerchantAmount)}",
                accent = Color(0xFFFED7AA),
            )
        }
        summary.peakDayOfWeek?.let { dow ->
            WrappedMetricBlock(
                label = stringResource(R.string.wrapped_peak_day_label),
                value = "$dow • ${fmt(summary.peakDayOfWeekAmount)}",
                accent = Color(0xFFFDBA74),
            )
        }
        summary.biggestSpendDay?.let { biggest ->
            WrappedMetricBlock(
                label = stringResource(R.string.wrapped_biggest_day_label),
                value = "${biggest.date} • ${fmt(biggest.amount)}",
                accent = Color(0xFFFCA5A5),
            )
        }
    }
}

@Composable
private fun WinsAndStreaksSlide(
    summary: MonthlyWrappedSummary,
    fmt: (Double) -> String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(R.string.wrapped_slide_wins_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
        WrappedMetricBlock(
            label = stringResource(R.string.wrapped_no_spend_streak_label),
            value = stringResource(R.string.wrapped_days_value, summary.longestNoSpendStreakDays),
            accent = Color(0xFF7DD3FC),
        )
        summary.biggestBudgetWin?.let { win ->
            WrappedMetricBlock(
                label = stringResource(R.string.wrapped_budget_win_label),
                value = "${localizedCategoryName(win.categoryName)} (+${fmt(win.savedUnderBudget)})",
                accent = Color(0xFF86EFAC),
            )
        }
        summary.expenseDeltaPct?.let { delta ->
            val trendLabel = if (delta <= 0) {
                stringResource(R.string.wrapped_spent_less_pct, (-delta).toInt())
            } else {
                stringResource(R.string.wrapped_spent_more_pct, delta.toInt())
            }
            WrappedMetricBlock(
                label = stringResource(R.string.wrapped_mom_change_label),
                value = trendLabel,
                accent = if (delta <= 0) Color(0xFF6EE7B7) else Color(0xFFFDE68A),
            )
        }
    }
}

@Composable
private fun ShareSummarySlide(
    monthName: String,
    year: Int,
    summary: MonthlyWrappedSummary,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit,
    fmt: (Double) -> String,
    onShare: () -> Unit,
) {
    val personaLabel = when (summary.persona) {
        WrappedPersona.THE_SAVER -> stringResource(R.string.wrapped_persona_saver)
        WrappedPersona.STREAK_MASTER -> stringResource(R.string.wrapped_persona_streak)
        WrappedPersona.WEEKEND_SPENDER -> stringResource(R.string.wrapped_persona_weekend)
        WrappedPersona.STEADY_TRACKER -> stringResource(R.string.wrapped_persona_steady)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuraMascot(
            celebrateNonce = 1,
            isDark = true,
            modifier = Modifier
                .size(92.dp)
                .padding(bottom = 8.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.12f),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "$monthName $year",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = personaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFDE68A),
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(stringResource(R.string.type_income), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text(fmt(summary.totalIncome), color = Color(0xFF6EE7B7), fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(stringResource(R.string.type_expense), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text(fmt(summary.totalExpense), color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(stringResource(R.string.wrapped_savings_rate_short), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text("${summary.savingsRatePct.toInt()}%", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                summary.topCategories.firstOrNull()?.let { top ->
                    Text(
                        text = stringResource(R.string.wrapped_top_category_summary, localizedCategoryName(top.name), top.percentage.toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
                Text(
                    text = stringResource(R.string.wrapped_streak_summary, summary.longestNoSpendStreakDays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(
            onClick = soundClick(onToggleHideAmounts),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
        ) {
            Icon(
                imageVector = if (hideAmounts) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                stringResource(
                    if (hideAmounts) R.string.wrapped_show_amounts else R.string.wrapped_hide_amounts
                )
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = soundClick(onShare),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color(0xFF111827),
            ),
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.wrapped_share_cta), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatPill(value: String, label: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.14f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun WrappedMetricBlock(
    label: String,
    value: String,
    accent: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.1f),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.78f))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = accent)
        }
    }
}

private fun shareWrappedImage(
    context: Context,
    monthName: String,
    year: Int,
    summary: MonthlyWrappedSummary,
    currency: String,
    hideAmounts: Boolean,
) {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(0xFF1E1B4B.toInt(), 0xFF312E81.toInt(), 0xFF0F172A.toInt()),
            null,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x22FFFFFF
    }
    canvas.drawRoundRect(RectF(72f, 160f, width - 72f, height - 160f), 48f, 48f, cardPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 68f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFDE68A.toInt()
        textSize = 44f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE2E8F0.toInt()
        textSize = 40f
    }

    canvas.drawText("$monthName $year Wrapped", 120f, 290f, titlePaint)
    canvas.drawText(
        when (summary.persona) {
            WrappedPersona.THE_SAVER -> context.getString(R.string.wrapped_persona_saver)
            WrappedPersona.STREAK_MASTER -> context.getString(R.string.wrapped_persona_streak)
            WrappedPersona.WEEKEND_SPENDER -> context.getString(R.string.wrapped_persona_weekend)
            WrappedPersona.STEADY_TRACKER -> context.getString(R.string.wrapped_persona_steady)
        },
        120f,
        375f,
        subPaint,
    )

    fun fmt(v: Double): String = if (hideAmounts) "••••" else "$currency${formatMoney(v, 0)}"
    var y = 490f
    val lines = buildList {
        add("${context.getString(R.string.type_income)}: ${fmt(summary.totalIncome)}")
        add("${context.getString(R.string.type_expense)}: ${fmt(summary.totalExpense)}")
        add("${context.getString(R.string.wrapped_net_saved)}: ${fmt(summary.netSavings)}")
        add("${context.getString(R.string.wrapped_savings_rate_short)}: ${summary.savingsRatePct.toInt()}%")
        summary.topCategories.firstOrNull()?.let {
            add("${context.getString(R.string.wrapped_top_category_short)}: ${it.name} (${it.percentage.toInt()}%)")
        }
        add("${context.getString(R.string.wrapped_no_spend_streak_label)}: ${summary.longestNoSpendStreakDays}d")
    }
    for (line in lines) {
        canvas.drawText(line, 120f, y, bodyPaint)
        y += 88f
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        textSize = 32f
    }
    canvas.drawText(context.getString(R.string.app_name), 120f, height - 210f, footerPaint)

    val dir = File(context.cacheDir, "wrapped").apply { mkdirs() }
    val outFile = File(dir, "wrapped_${year}_${summary.month}.png")
    FileOutputStream(outFile).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.wrapped_share_cta)))
}
