package com.moneymanagement.app.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.settings.AppLanguage
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.AuraMascot
import com.moneymanagement.app.ui.common.ProgressStage
import com.moneymanagement.app.ui.common.StageStatus
import com.moneymanagement.app.ui.common.StagedProgressCard
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.theme.EmergencyCyan
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class OnboardingStep {
    LANGUAGE,
    CASH_FLOW,
    PRIVACY_AUTOMATION,
    PERSONALIZATION,
}

private data class OnboardingPageMeta(
    val step: OnboardingStep,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val icon: ImageVector,
    val accentColor: Color,
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    isReplayMode: Boolean = false,
    onFrameworkConfirmed: ((String) -> Unit)? = null,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val currentSavedLanguage by AppSettings.appLanguage.collectAsStateWithLifecycle()
    val currentSavedCurrency by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val currentSavedFramework by AppSettings.activeFrameworkId.collectAsStateWithLifecycle()
    var selectedCurrency by rememberSaveable { mutableStateOf(currentSavedCurrency) }
    var selectedFrameworkId by rememberSaveable { mutableStateOf(currentSavedFramework) }
    var celebrateNonce by remember { mutableIntStateOf(0) }
    var setupStageIndex by remember { mutableIntStateOf(-1) } // -1 = pager, 0..2 = Labor Illusion, 3 = Peak-End

    val langBadge = stringResource(R.string.onboarding_lang_badge)
    val langTitle = stringResource(R.string.onboarding_lang_title)
    val langSubtitle = stringResource(R.string.onboarding_lang_subtitle)
    val slide1Title = stringResource(R.string.onboarding_slide1_title)
    val slide1Subtitle = stringResource(R.string.onboarding_slide1_subtitle)
    val slide1Badge = stringResource(R.string.onboarding_slide1_badge)
    val slide2Title = stringResource(R.string.onboarding_slide2_title)
    val slide2Subtitle = stringResource(R.string.onboarding_slide2_subtitle)
    val slide2Badge = stringResource(R.string.onboarding_slide2_badge)
    val slide3Title = stringResource(R.string.onboarding_slide3_title)
    val slide3Subtitle = stringResource(R.string.onboarding_slide3_subtitle)
    val slide3Badge = stringResource(R.string.onboarding_slide3_badge)

    val primaryColor = MaterialTheme.colorScheme.primary
    val pages = remember(
        primaryColor,
        isReplayMode,
        langBadge,
        langTitle,
        langSubtitle,
        slide1Title,
        slide1Subtitle,
        slide1Badge,
        slide2Title,
        slide2Subtitle,
        slide2Badge,
        slide3Title,
        slide3Subtitle,
        slide3Badge,
    ) {
        buildList {
            if (!isReplayMode) {
                add(
                    OnboardingPageMeta(
                        step = OnboardingStep.LANGUAGE,
                        title = langTitle,
                        subtitle = langSubtitle,
                        badgeText = langBadge,
                        icon = Icons.Filled.Language,
                        accentColor = primaryColor,
                    )
                )
            }
            add(
                OnboardingPageMeta(
                    step = OnboardingStep.CASH_FLOW,
                    title = slide1Title,
                    subtitle = slide1Subtitle,
                    badgeText = slide1Badge,
                    icon = Icons.Filled.SwapHoriz,
                    accentColor = primaryColor,
                )
            )
            add(
                OnboardingPageMeta(
                    step = OnboardingStep.PRIVACY_AUTOMATION,
                    title = slide2Title,
                    subtitle = slide2Subtitle,
                    badgeText = slide2Badge,
                    icon = Icons.Filled.Sms,
                    accentColor = IncomeGreen,
                )
            )
            add(
                OnboardingPageMeta(
                    step = OnboardingStep.PERSONALIZATION,
                    title = slide3Title,
                    subtitle = slide3Subtitle,
                    badgeText = slide3Badge,
                    icon = Icons.Filled.Paid,
                    accentColor = AmberWarning,
                )
            )
        }
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val lastPageIndex = pages.lastIndex

    LaunchedEffect(setupStageIndex, reducedMotion) {
        if (setupStageIndex in 0..2) {
            if (!reducedMotion) delay(320L)
            setupStageIndex++
        }
    }

    val completeOnboarding: (startTour: Boolean) -> Unit = { startTour ->
        if (!isReplayMode) {
            LocaleHelper.selectLanguage(context, currentSavedLanguage)
        }
        AppSettings.setCurrencySymbol(selectedCurrency)
        if (!isReplayMode) {
            AppSettings.setActiveFrameworkId(selectedFrameworkId, markConfigured = true)
            onFrameworkConfirmed?.invoke(selectedFrameworkId)
            if (startTour) AppSettings.startInteractiveWalkthrough() else AppSettings.skipAllWalkthrough()
        }
        AppSettings.setHasCompletedOnboarding(true)
        onFinish()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
            ) {
                // Top Navigation Bar (Branding & Skip / Close)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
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
                                .background(IncomeGreen),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    if (isReplayMode) {
                        IconButton(
                            onClick = soundClick(onFinish),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.onboarding_close_tutorial),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        AnimatedVisibility(
                            visible = pagerState.currentPage < lastPageIndex && setupStageIndex < 0,
                            enter = if (reducedMotion) EnterTransition.None else fadeIn(),
                            exit = if (reducedMotion) ExitTransition.None else fadeOut(),
                        ) {
                            TextButton(
                                onClick = soundClick {
                                    LocaleHelper.selectLanguage(context, currentSavedLanguage)
                                    AppSettings.setCurrencySymbol(selectedCurrency)
                                    AppSettings.skipAllWalkthrough()
                                    AppSettings.setHasCompletedOnboarding(true)
                                    onFinish()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    stringResource(R.string.action_skip),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // Goal Gradient endowed top progress bar
                if (setupStageIndex < 0) {
                    val targetProgress = ((pagerState.currentPage + 1).toFloat() / pages.size.toFloat()).coerceIn(0f, 1f)
                    val animatedProgress by animateFloatAsState(
                        targetValue = targetProgress,
                        animationSpec = if (reducedMotion) snap() else tween(AppMotion.MEDIUM_2, easing = AppMotion.EmphasizedEasing),
                        label = "onboarding_progress",
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                        )
                        Text(
                            text = stringResource(R.string.onboarding_step_progress, pagerState.currentPage + 1, pages.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                }

                if (setupStageIndex >= 0) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (setupStageIndex <= 2) {
                            val stageLabels = listOf(
                                stringResource(R.string.onboarding_setup_stage1),
                                stringResource(R.string.onboarding_setup_stage2),
                                stringResource(R.string.onboarding_setup_stage3),
                            )
                            val stages = stageLabels.mapIndexed { idx, label ->
                                ProgressStage(
                                    label = label,
                                    status = when {
                                        idx < setupStageIndex -> StageStatus.DONE
                                        idx == setupStageIndex -> StageStatus.ACTIVE
                                        else -> StageStatus.PENDING
                                    },
                                )
                            }
                            AuraMascot(
                                isWriting = true,
                                modifier = Modifier
                                    .size(120.dp)
                                    .padding(bottom = 12.dp),
                            )
                            StagedProgressCard(
                                title = stringResource(R.string.onboarding_setup_title),
                                stages = stages,
                            )
                        } else {
                            AuraMascot(
                                celebrateNonce = 1,
                                modifier = Modifier
                                    .size(148.dp)
                                    .padding(bottom = 12.dp),
                            )
                            Text(
                                text = stringResource(R.string.onboarding_peak_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.onboarding_peak_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = soundClick { completeOnboarding(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_start_guided_tour),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = soundClick { completeOnboarding(false) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.onboarding_skip_tour_explore))
                            }
                        }
                    }
                    return@Column
                }

                // Pager for slides
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { pageIndex ->
                    val page = pages[pageIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AuraMascot(
                            isWriting = page.step == OnboardingStep.CASH_FLOW || page.step == OnboardingStep.PERSONALIZATION,
                            celebrateNonce = celebrateNonce,
                            onMascotTap = { celebrateNonce++ },
                            modifier = Modifier
                                .size(124.dp)
                                .padding(bottom = 6.dp),
                        )

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = page.accentColor.copy(alpha = 0.12f),
                            modifier = Modifier.padding(bottom = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = page.icon,
                                    contentDescription = null,
                                    tint = page.accentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = page.badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = page.accentColor,
                                )
                            }
                        }

                        Text(
                            text = page.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .semantics { heading() },
                        )

                        Text(
                            text = page.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 20.dp),
                        )

                        when (page.step) {
                            OnboardingStep.LANGUAGE -> SlideLanguagePicker(
                                selectedLanguageTag = currentSavedLanguage,
                                onSelectLanguage = { tag -> LocaleHelper.selectLanguage(context, tag) },
                            )
                            OnboardingStep.CASH_FLOW -> SlideCashFlowPreview(
                                currency = selectedCurrency,
                                onSimulateExpense = { celebrateNonce++ },
                            )
                            OnboardingStep.PRIVACY_AUTOMATION -> SlideAutomationSafetyPreview(selectedCurrency)
                            OnboardingStep.PERSONALIZATION -> SlideCurrencyPicker(
                                selectedCurrency = selectedCurrency,
                                onSelectCurrency = {
                                    selectedCurrency = it
                                    celebrateNonce++
                                },
                                selectedFrameworkId = selectedFrameworkId,
                                onSelectFramework = {
                                    selectedFrameworkId = it
                                    celebrateNonce++
                                },
                            )
                        }
                    }
                }

                // Bottom Navigation Footer (Dots indicator + Action Button)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(pages.size) { index ->
                            val isSelected = pagerState.currentPage == index
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 8.dp,
                                animationSpec = if (reducedMotion) snap() else androidx.compose.animation.core.spring(),
                                label = "dot_width_$index",
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .heightIn(min = 24.dp)
                                    .clickable {
                                        scope.launch {
                                            if (reducedMotion) pagerState.scrollToPage(index)
                                            else pagerState.animateScrollToPage(index)
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(width)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            }
                                        ),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (pagerState.currentPage > 0) {
                            OutlinedButton(
                                onClick = soundClick {
                                    scope.launch {
                                        val prev = pagerState.currentPage - 1
                                        if (reducedMotion) pagerState.scrollToPage(prev)
                                        else pagerState.animateScrollToPage(prev)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Text(stringResource(R.string.action_back))
                            }
                        }

                        Button(
                            onClick = soundClick {
                                if (pagerState.currentPage < lastPageIndex) {
                                    scope.launch {
                                        val next = pagerState.currentPage + 1
                                        if (reducedMotion) pagerState.scrollToPage(next)
                                        else pagerState.animateScrollToPage(next)
                                    }
                                } else {
                                    if (!isReplayMode) {
                                        setupStageIndex = if (reducedMotion) 3 else 0
                                    } else {
                                        AppSettings.setCurrencySymbol(selectedCurrency)
                                        AppSettings.setHasCompletedOnboarding(true)
                                        onFinish()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(if (pagerState.currentPage > 0) 1.5f else 1f)
                                .height(50.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = if (pagerState.currentPage == lastPageIndex) {
                                    stringResource(if (isReplayMode) R.string.action_done else R.string.onboarding_start_guided_tour)
                                } else {
                                    stringResource(R.string.action_next)
                                },
                                fontWeight = FontWeight.Bold,
                            )
                            if (pagerState.currentPage < lastPageIndex) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    if (!isReplayMode && pagerState.currentPage == lastPageIndex) {
                        TextButton(
                            onClick = soundClick {
                                LocaleHelper.selectLanguage(context, currentSavedLanguage)
                                AppSettings.setCurrencySymbol(selectedCurrency)
                                AppSettings.setActiveFrameworkId(selectedFrameworkId, markConfigured = true)
                                onFrameworkConfirmed?.invoke(selectedFrameworkId)
                                AppSettings.skipAllWalkthrough()
                                AppSettings.setHasCompletedOnboarding(true)
                                onFinish()
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip_tour_explore),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Slide 0 Graphic: Language Selector Cards
// ──────────────────────────────────────────────────────────────
@Composable
private fun SlideLanguagePicker(
    selectedLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppLanguage.entries.forEach { language ->
                val selected = AppLanguage.fromTag(selectedLanguageTag) == language
                Surface(
                    onClick = soundClick { onSelectLanguage(language.tag) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .semantics(mergeDescendants = true) {},
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = language.nativeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (language == AppLanguage.DEFAULT) {
                                Text(
                                    text = stringResource(R.string.onboarding_lang_default_tag),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Slide 1 Graphic: Interactive Cash Flow & Safe-to-Spend Demo
// ──────────────────────────────────────────────────────────────
@Composable
private fun SlideCashFlowPreview(
    currency: String,
    onSimulateExpense: () -> Unit = {},
) {
    var simulatedCoffeeLogged by remember { mutableStateOf(false) }
    val expenseLabel = if (simulatedCoffeeLogged) "-$currency 25,250" else "-$currency 24,800"
    val safePerDayText = if (simulatedCoffeeLogged) {
        stringResource(R.string.onboarding_preview_safe_daily_after, currency)
    } else {
        stringResource(R.string.onboarding_preview_safe_daily, currency)
    }
    val pctSpent = if (simulatedCoffeeLogged) 70 else 68

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.onboarding_preview_monthly_summary),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = IncomeGreen.copy(alpha = 0.14f),
                ) {
                    Text(
                        safePerDayText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = IncomeGreen.copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(stringResource(R.string.type_income), style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
                        Text(
                            "+$currency 65,000",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = IncomeGreen,
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ExpenseRed.copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(stringResource(R.string.type_expense), style = MaterialTheme.typography.labelSmall, color = ExpenseRed)
                        Text(
                            expenseLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ExpenseRed,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.onboarding_preview_guardrail), style = MaterialTheme.typography.labelSmall)
                    Text(stringResource(R.string.onboarding_preview_percent_spent, pctSpent), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { pctSpent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }

            FilterChip(
                selected = simulatedCoffeeLogged,
                onClick = soundClick {
                    simulatedCoffeeLogged = !simulatedCoffeeLogged
                    onSimulateExpense()
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (simulatedCoffeeLogged) Icons.Filled.CheckCircle else Icons.Filled.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        text = stringResource(
                            if (simulatedCoffeeLogged) {
                                R.string.onboarding_demo_expense_logged
                            } else {
                                R.string.onboarding_demo_tap_expense
                            },
                            currency,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Slide 2 Graphic: Private SMS & Safety Net Interactive Card
// ──────────────────────────────────────────────────────────────
@Composable
private fun SlideAutomationSafetyPreview(currency: String) {
    var approvedSample by remember { mutableStateOf(true) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.onboarding_preview_sms_detected), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.onboarding_preview_sms_body, currency),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
            }

            Surface(
                onClick = soundClick { approvedSample = !approvedSample },
                shape = MaterialTheme.shapes.small,
                color = if (approvedSample) IncomeGreen.copy(alpha = 0.12f) else AmberWarning.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = if (approvedSample) Icons.Filled.CheckCircle else Icons.Filled.TouchApp,
                            contentDescription = null,
                            tint = if (approvedSample) IncomeGreen else AmberWarning,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(stringResource(R.string.onboarding_preview_merchant_sample), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                stringResource(
                                    if (approvedSample) {
                                        R.string.onboarding_preview_merchant_cat
                                    } else {
                                        R.string.onboarding_preview_merchant_pending
                                    }
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (approvedSample) IncomeGreen else AmberWarning,
                            )
                        }
                    }
                    Text(
                        "-$currency 450",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed,
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = EmergencyCyan.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = EmergencyCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.onboarding_preview_safety_title), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.onboarding_preview_safety_subtitle), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Slide 3 Graphic: Currency & Stacked Framework Selector Cards
// ──────────────────────────────────────────────────────────────
@Composable
private fun SlideCurrencyPicker(
    selectedCurrency: String,
    onSelectCurrency: (String) -> Unit,
    selectedFrameworkId: String,
    onSelectFramework: (String) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(R.string.onboarding_pick_currency),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppSettings.supportedCurrencies.forEach { symbol ->
                    val isSelected = selectedCurrency == symbol
                    FilterChip(
                        selected = isSelected,
                        onClick = soundClick { onSelectCurrency(symbol) },
                        label = {
                            Text(
                                text = symbol,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .widthIn(min = 52.dp)
                            .heightIn(min = 48.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.onboarding_pick_framework),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                val options = listOf(
                    Triple(
                        FrameworkEngine.FRAMEWORK_VEDIC_ID,
                        stringResource(R.string.framework_vedic_name),
                        stringResource(R.string.framework_vedic_desc),
                    ),
                    Triple(
                        FrameworkEngine.FRAMEWORK_50_30_20_ID,
                        stringResource(R.string.framework_modern_name),
                        stringResource(R.string.framework_modern_desc),
                    ),
                )

                options.forEach { (id, title, breakdown) ->
                    val selected = selectedFrameworkId == id
                    Surface(
                        onClick = soundClick { onSelectFramework(id) },
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .semantics(mergeDescendants = true) {},
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (id == FrameworkEngine.FRAMEWORK_VEDIC_ID) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.onboarding_recommended_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = breakdown,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        stringResource(R.string.onboarding_trial_banner),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}
