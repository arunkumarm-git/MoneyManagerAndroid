package com.moneymanagement.app.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.EmergencyCyan
import com.moneymanagement.app.ui.theme.ExpenseRed
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

private enum class OnboardingStep {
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
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val currentSavedCurrency by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val currentSavedFramework by AppSettings.activeFrameworkId.collectAsStateWithLifecycle()
    var selectedCurrency by remember { mutableStateOf(currentSavedCurrency) }
    var selectedFrameworkId by remember { mutableStateOf(currentSavedFramework) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val pages = remember(primaryColor) {
        listOf(
            OnboardingPageMeta(
                step = OnboardingStep.CASH_FLOW,
                title = "Spend With Clarity Every Day",
                subtitle = "See your daily Safe-to-Spend guardrail, account cash flow, and category limits in one place.",
                badgeText = "Safe-to-Spend & Budgets",
                icon = Icons.Filled.SwapHoriz,
                accentColor = primaryColor,
            ),
            OnboardingPageMeta(
                step = OnboardingStep.PRIVACY_AUTOMATION,
                title = "Private Auto-SMS & Safety Net",
                subtitle = "Auto-detect bank SMS locally on your phone, plan your emergency cushion, and lock with biometrics.",
                badgeText = "100% Offline & Private",
                icon = Icons.Filled.Sms,
                accentColor = IncomeGreen,
            ),
            OnboardingPageMeta(
                step = OnboardingStep.PERSONALIZATION,
                title = "Set Your Currency & Style",
                subtitle = "Pick your currency and starting framework. You can adjust rules or categories anytime.",
                badgeText = "Quick Setup",
                icon = Icons.Filled.Paid,
                accentColor = AmberWarning,
            ),
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val lastPageIndex = pages.lastIndex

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
                            text = "Aura Money",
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
                                contentDescription = "Close tutorial",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        AnimatedVisibility(
                            visible = pagerState.currentPage < lastPageIndex,
                            enter = if (reducedMotion) EnterTransition.None else fadeIn(),
                            exit = if (reducedMotion) ExitTransition.None else fadeOut(),
                        ) {
                            TextButton(
                                onClick = soundClick {
                                    AppSettings.setCurrencySymbol(selectedCurrency)
                                    AppSettings.setHasCompletedOnboarding(true)
                                    onFinish()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    "Skip",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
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
                            OnboardingStep.CASH_FLOW -> SlideCashFlowPreview(selectedCurrency)
                            OnboardingStep.PRIVACY_AUTOMATION -> SlideAutomationSafetyPreview(selectedCurrency)
                            OnboardingStep.PERSONALIZATION -> SlideCurrencyPicker(
                                selectedCurrency = selectedCurrency,
                                onSelectCurrency = { selectedCurrency = it },
                                selectedFrameworkId = selectedFrameworkId,
                                onSelectFramework = { selectedFrameworkId = it },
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
                                Text("Back")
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
                                    AppSettings.setCurrencySymbol(selectedCurrency)
                                    if (!isReplayMode) {
                                        AppSettings.setActiveFrameworkId(selectedFrameworkId, markConfigured = true)
                                        onFrameworkConfirmed?.invoke(selectedFrameworkId)
                                    }
                                    AppSettings.setHasCompletedOnboarding(true)
                                    onFinish()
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
                                    if (isReplayMode) "Done" else "Get Started"
                                } else {
                                    "Next"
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
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Slide 1 Graphic: Cash Flow Mockup Card
// ──────────────────────────────────────────────────────────────
@Composable
private fun SlideCashFlowPreview(currency: String) {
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
                    "Monthly Summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = IncomeGreen.copy(alpha = 0.14f),
                ) {
                    Text(
                        "Safe: $currency 1,340/day",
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
                        Text("Income", style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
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
                        Text("Expenses", style = MaterialTheme.typography.labelSmall, color = ExpenseRed)
                        Text(
                            "-$currency 24,800",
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
                    Text("Swajana & Kama Guardrail", style = MaterialTheme.typography.labelSmall)
                    Text("68% spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { 0.68f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Slide 2 Graphic: Private SMS & Safety Net Mockup Card
// ──────────────────────────────────────────────────────────────
@Composable
private fun SlideAutomationSafetyPreview(currency: String) {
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
                        Text("Bank SMS Detected On-Device", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Acct XX1029 debited $currency 450.00 at Coffee Club.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = IncomeGreen.copy(alpha = 0.12f),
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
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = IncomeGreen,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text("Coffee Club", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("Dining · Auto-Categorized", style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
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
                        Text("Emergency Cushion & Biometric Lock", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Zero cloud upload · Encrypted JSON/CSV backup anytime", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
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
                "Tap to select your currency",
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
                    "Choose your money framework (editable anytime)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                val options = listOf(
                    Triple(
                        FrameworkEngine.FRAMEWORK_VEDIC_ID,
                        "Ancient Vedic Way",
                        "35% Swajana · 30% Artha · 20% Kama · 10% Yashas · 5% Donation",
                    ),
                    Triple(
                        FrameworkEngine.FRAMEWORK_50_30_20_ID,
                        "50/30/20 Modern",
                        "50% Needs · 30% Wants · 20% Savings & Debt",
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
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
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
                        "✨ 14 Days of Aura Pro Included — No card or signup required",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}
