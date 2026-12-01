package com.moneymanagement.app.ui.pro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.billing.OfferLoadState
import com.moneymanagement.app.billing.PlanOfferUi
import com.moneymanagement.app.billing.ProPlanOption
import com.moneymanagement.app.billing.UnlockedPlanType
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.findActivity
import com.moneymanagement.app.ui.common.rememberHapticClick
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalAppColors
import java.util.Locale

enum class ProFeatureHighlight(
    val title: String,
    val description: String,
) {
    GENERAL(
        title = "Unlock Aura Pro",
        description = "Choose flexible Annual access or pay once for Lifetime ownership — zero ads, 100% offline & private.",
    ),
    SMS_TRACKING(
        title = "Auto Bank & UPI SMS Tracking",
        description = "Automatically detect debit/credit SMS alerts locally without data ever leaving your phone.",
    ),
    ACCOUNTS(
        title = "Unlimited Accounts",
        description = "Free tier supports up to 2 accounts. Upgrade to track unlimited banks, cards, and wallets.",
    ),
    GOALS(
        title = "Unlimited Savings Goals",
        description = "Free tier supports 1 savings goal. Upgrade to create unlimited goal buckets.",
    ),
    RECURRING(
        title = "Automated Recurring Bills",
        description = "Auto-log rent, salary, and subscriptions on schedule without manual entry.",
    ),
    EMERGENCY_FUND(
        title = "Emergency Safety Net Planner",
        description = "Edit multi-location reserves, set target runway months, and balance your 3-bucket tiers.",
    ),
    DEBT_PAYOFF(
        title = "Debt Payoff Strategist",
        description = "Simulate Snowball vs. Avalanche strategies, sync credit cards, and track debt-free dates.",
    ),
    CREDIT_CARDS(
        title = "Smart Credit Card Alerts",
        description = "Add unlimited cards and receive 7d/3d/1d bill reminders, utilization alerts, and deficit warnings.",
    ),
    REPORTS(
        title = "6-Month Trends & Custom Analytics",
        description = "Explore multi-month cash flow trends, historical months, and custom date range filters.",
    ),
    BACKUP_RESTORE(
        title = "Full JSON Restore & CSV Import",
        description = "Import bank CSV statements and restore full database JSON snapshots anytime.",
    ),
}

val LocalPaywallLauncher = staticCompositionLocalOf<(ProFeatureHighlight) -> Unit> { {} }

internal fun formatOfferPriceLabel(
    state: OfferLoadState,
    suffix: String = "",
): String = when (state) {
    OfferLoadState.Loading -> "Loading..."
    is OfferLoadState.Loaded -> "${state.offer.formattedPrice}$suffix"
    is OfferLoadState.Unavailable -> "Unavailable"
}

internal fun formatUnlockCtaLabel(prefix: String, price: String?): String =
    if (price != null) "$prefix — $price" else prefix

internal fun buildSelectedPlanCtaLabel(
    selectedPlan: ProPlanOption,
    annualOffer: PlanOfferUi?,
    lifetimeOffer: PlanOfferUi?,
    isAnnualSubscriber: Boolean,
): String = when (selectedPlan) {
    ProPlanOption.ANNUAL ->
        annualOffer?.formattedPrice?.let { "Start Annual Pro — $it/yr" } ?: "Start Annual Pro"
    ProPlanOption.LIFETIME -> {
        val prefix = if (isAnnualSubscriber) "Upgrade to Lifetime" else "Unlock Forever"
        formatUnlockCtaLabel(prefix, lifetimeOffer?.formattedPrice)
    }
}

internal fun computeLifetimeMultiplierNote(
    annualOffer: PlanOfferUi?,
    lifetimeOffer: PlanOfferUi?,
): String? {
    val annualMicros = annualOffer?.priceAmountMicros ?: return null
    val lifetimeMicros = lifetimeOffer?.priceAmountMicros ?: return null
    if (annualMicros <= 0L || lifetimeMicros <= 0L) return null
    val yearsToBreakEven = lifetimeMicros.toDouble() / annualMicros.toDouble()
    if (yearsToBreakEven < 1.1 || yearsToBreakEven > 3.5) return null
    val formatted = String.format(Locale.US, "%.1f", yearsToBreakEven).removeSuffix(".0")
    return "Pays off in ${formatted} yrs"
}

private val DEFAULT_PERKS = listOf(
    "Automatic local Bank & UPI SMS tracking",
    "Emergency Safety Net & 3-bucket runway planner",
    "Debt Payoff (Snowball & Avalanche) simulator",
    "Credit card bill due & low-balance alerts",
    "Unlimited accounts, goals & recurring auto-log",
    "6-month trends, custom dates & JSON/CSV restore",
)

internal fun orderedPerksForFeature(feature: ProFeatureHighlight): List<String> {
    val leadIndex = when (feature) {
        ProFeatureHighlight.GENERAL,
        ProFeatureHighlight.SMS_TRACKING -> 0
        ProFeatureHighlight.EMERGENCY_FUND -> 1
        ProFeatureHighlight.DEBT_PAYOFF -> 2
        ProFeatureHighlight.CREDIT_CARDS -> 3
        ProFeatureHighlight.ACCOUNTS,
        ProFeatureHighlight.GOALS,
        ProFeatureHighlight.RECURRING -> 4
        ProFeatureHighlight.REPORTS,
        ProFeatureHighlight.BACKUP_RESTORE -> 5
    }
    if (leadIndex == 0) return DEFAULT_PERKS
    val reordered = mutableListOf(DEFAULT_PERKS[leadIndex])
    DEFAULT_PERKS.forEachIndexed { idx, perk ->
        if (idx != leadIndex) reordered += perk
    }
    return reordered
}

internal fun buildPersonalizedUsageHighlights(summary: ProUsageSummary): List<String> {
    val items = mutableListOf<String>()
    if (summary.detectedSmsCount > 0) {
        val plural = if (summary.detectedSmsCount == 1) "" else "s"
        items += "${summary.detectedSmsCount} bank & UPI alert$plural auto-detected"
    }
    if (summary.creditCardsCount > 0) {
        val plural = if (summary.creditCardsCount == 1) "" else "s"
        items += "${summary.creditCardsCount} credit card$plural watched for bills & limits"
    }
    if (summary.activeRecurringCount > 0) {
        val plural = if (summary.activeRecurringCount == 1) "" else "s"
        items += "${summary.activeRecurringCount} recurring bill$plural scheduled"
    }
    if (summary.accountsCount > 2) {
        items += "${summary.accountsCount} accounts tracked (Free plan caps at 2)"
    }
    if (summary.goalsCount > 1) {
        items += "${summary.goalsCount} savings goals active (Free plan caps at 1)"
    }
    return items.take(4)
}

internal fun buildPlanPriceSummary(annualPrice: String?, lifetimePrice: String?): String? = when {
    annualPrice != null && lifetimePrice != null -> "from $annualPrice/yr or $lifetimePrice once"
    lifetimePrice != null -> "for $lifetimePrice once"
    annualPrice != null -> "from $annualPrice/yr"
    else -> null
}

internal fun buildTrialCountdownSubtitle(
    annualPrice: String?,
    lifetimePrice: String?,
    usageSummary: ProUsageSummary,
): String {
    val priceNote = buildPlanPriceSummary(annualPrice, lifetimePrice)?.let { " · $it" } ?: ""
    return when {
        usageSummary.detectedSmsCount > 0 ->
            "Keep ${usageSummary.detectedSmsCount} auto-detected SMS alerts & Pro$priceNote"
        usageSummary.creditCardsCount > 0 -> {
            val plural = if (usageSummary.creditCardsCount == 1) "" else "s"
            "Keep bill alerts for ${usageSummary.creditCardsCount} card$plural$priceNote"
        }
        annualPrice != null && lifetimePrice != null ->
            "Choose $annualPrice/yr or unlock forever for $lifetimePrice"
        lifetimePrice != null ->
            "Unlock forever for $lifetimePrice (one-time)"
        annualPrice != null ->
            "Keep Pro from $annualPrice/yr (cancel anytime)"
        else -> "Choose Annual Pro or Lifetime unlock after your trial"
    }
}

internal fun buildCheckoutReassuranceText(
    currencySymbol: String,
    selectedPlan: ProPlanOption,
    annualPrice: String?,
): String = when (selectedPlan) {
    ProPlanOption.ANNUAL -> {
        val pricePart = annualPrice?.let { " at $it" } ?: ""
        "Auto-renews yearly$pricePart · Cancel anytime in Google Play · 100% Offline"
    }
    ProPlanOption.LIFETIME -> if (currencySymbol == "₹") {
        "Pay once via UPI, GPay, PhonePe or Cards · Own forever via Restore Purchase"
    } else {
        "Pay once via Google Play · Own forever across devices via Restore Purchase"
    }
}

@Composable
fun PaywallBottomSheet(
    feature: ProFeatureHighlight,
    usageSummary: ProUsageSummary = ProUsageSummary(),
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val annualOffer by EntitlementManager.annualOffer.collectAsStateWithLifecycle()
    val lifetimeOffer by EntitlementManager.lifetimeOffer.collectAsStateWithLifecycle()
    val annualOfferState by EntitlementManager.annualOfferState.collectAsStateWithLifecycle()
    val lifetimeOfferState by EntitlementManager.lifetimeOfferState.collectAsStateWithLifecycle()
    val isPending by EntitlementManager.isPurchasePending.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val appColors = LocalAppColors.current
    val usageHighlights = remember(usageSummary) { buildPersonalizedUsageHighlights(usageSummary) }
    val perks = remember(feature) { orderedPerksForFeature(feature) }

    val unlocked = entitlement as? EntitlementStatus.ProUnlocked
    val isAlreadyLifetime = unlocked?.planType == UnlockedPlanType.LIFETIME
    val isAnnualSubscriber = unlocked?.planType == UnlockedPlanType.ANNUAL
    var selectedPlan by remember { mutableStateOf(ProPlanOption.LIFETIME) }
    val multiplierNote = remember(annualOffer, lifetimeOffer) {
        computeLifetimeMultiplierNote(annualOffer, lifetimeOffer)
    }

    LaunchedEffect(Unit) {
        EntitlementManager.refreshProductDetailsIfNeeded()
    }

    EditSheet(onDismiss = onDismiss) { dismiss ->
        // Hero header
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(
                    Brush.linearGradient(
                        listOf(appColors.proHeroStart, appColors.proHeroMid, appColors.proHeroEnd)
                    )
                ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = appColors.proHighlightTint,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = if (isAnnualSubscriber) {
                            "AURA PRO · UPGRADE TO LIFETIME"
                        } else {
                            "AURA PRO · ANNUAL OR LIFETIME"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = appColors.proHighlightTint,
                    )
                }
                Text(
                    text = feature.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = feature.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }

        if (usageHighlights.isNotEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Already active in your Aura setup",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    usageHighlights.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        // Everything included list
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Everything included in Aura Pro:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            perks.forEach { perk ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = IncomeGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(perk, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // "Pays for itself" value anchor
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = IncomeGreen,
                    modifier = Modifier.size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pays for itself on day one",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Costs less than 1 missed credit card late fee or 1 forgotten subscription — choose flexible yearly billing or pay once forever.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (isPending) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = AmberWarning.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Payment pending confirmation from UPI/Google Play. Aura Pro will unlock automatically once confirmed.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    TextButton(
                        onClick = soundClick { EntitlementManager.restorePurchases() },
                    ) {
                        Text("Check Payment Status", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (isAlreadyLifetime) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = IncomeGreen.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Aura Pro Lifetime is active forever",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                    )
                    if (unlocked?.isAnnualStillRenewing == true) {
                        Text(
                            text = "You still have an active Annual subscription renewal on Google Play. Cancel it so you won't be billed again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = soundClick { EntitlementManager.openPlaySubscriptionsManagement(context) },
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text("Cancel Old Annual Subscription")
                        }
                    }
                }
            }
        } else {
            // Two-option plan selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose your plan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )

                PlanOptionCard(
                    title = "Lifetime Pro",
                    subtitle = "Pay once, own forever · 0 renewals",
                    priceLabel = formatOfferPriceLabel(lifetimeOfferState),
                    badge = multiplierNote ?: "Best Value",
                    selected = selectedPlan == ProPlanOption.LIFETIME,
                    enabled = true,
                    onClick = rememberHapticClick { selectedPlan = ProPlanOption.LIFETIME },
                )

                PlanOptionCard(
                    title = if (isAnnualSubscriber) "Annual Pro (Current Plan)" else "Annual Pro",
                    subtitle = if (isAnnualSubscriber) {
                        "Your yearly subscription is currently active"
                    } else {
                        "Billed yearly · Cancel anytime in Google Play"
                    },
                    priceLabel = formatOfferPriceLabel(annualOfferState, suffix = "/yr"),
                    badge = if (isAnnualSubscriber) "Active" else null,
                    selected = !isAnnualSubscriber && selectedPlan == ProPlanOption.ANNUAL,
                    enabled = !isAnnualSubscriber,
                    onClick = rememberHapticClick { selectedPlan = ProPlanOption.ANNUAL },
                )
            }

            val selectedUnavailable = when (selectedPlan) {
                ProPlanOption.LIFETIME -> lifetimeOfferState as? OfferLoadState.Unavailable
                ProPlanOption.ANNUAL -> annualOfferState as? OfferLoadState.Unavailable
            }
            if (selectedUnavailable != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AmberWarning.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = selectedUnavailable.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = soundClick { EntitlementManager.retryProductDetails() },
                        ) {
                            Text("Retry", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (selectedPlan == ProPlanOption.ANNUAL) {
                            val yearly = annualOffer?.formattedPrice
                            if (yearly != null) {
                                "Renews at $yearly/yr · Cancel anytime · 100% Offline & Private"
                            } else {
                                "Flexible yearly billing · Cancel anytime · 100% Offline & Private"
                            }
                        } else {
                            val once = lifetimeOffer?.formattedPrice
                            if (once != null) {
                                "Pay $once once · Zero renewals · 100% Offline & Private"
                            } else {
                                "Pay once, own forever · Zero renewals · 100% Offline & Private"
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val selectedOfferState = when (selectedPlan) {
                ProPlanOption.LIFETIME -> lifetimeOfferState
                ProPlanOption.ANNUAL -> annualOfferState
            }
            Button(
                onClick = rememberHapticClick {
                    if (selectedOfferState is OfferLoadState.Unavailable) {
                        EntitlementManager.retryProductDetails()
                    } else if (activity != null) {
                        EntitlementManager.launchPurchase(activity, selectedPlan)
                    }
                },
                enabled = !isPending && (selectedOfferState is OfferLoadState.Unavailable || activity != null),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isPending -> "Waiting for Payment Confirmation..."
                        selectedOfferState is OfferLoadState.Unavailable ->
                            if (selectedPlan == ProPlanOption.LIFETIME) "Retry Loading Lifetime Price" else "Retry Loading Annual Price"
                        selectedOfferState is OfferLoadState.Loading ->
                            if (selectedPlan == ProPlanOption.LIFETIME) "Loading Lifetime Price..." else "Loading Annual Price..."
                        else -> buildSelectedPlanCtaLabel(
                            selectedPlan = selectedPlan,
                            annualOffer = annualOffer,
                            lifetimeOffer = lifetimeOffer,
                            isAnnualSubscriber = isAnnualSubscriber,
                        )
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = buildCheckoutReassuranceText(
                    currencySymbol = currencySymbol,
                    selectedPlan = selectedPlan,
                    annualPrice = annualOffer?.formattedPrice,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = soundClick { EntitlementManager.restorePurchases() }) {
                Text("Restore Purchase")
            }
            TextButton(onClick = soundClick { dismiss() }) {
                Text(if (isAlreadyLifetime || isAnnualSubscriber) "Close" else "Continue Free")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanOptionCard(
    title: String,
    subtitle: String,
    priceLabel: String,
    badge: String?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        !enabled -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    if (badge != null) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = priceLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
fun TrialEndedDialog(
    transactionCount: Int,
    accountCount: Int,
    goalCount: Int,
    clockTampered: Boolean,
    usageSummary: ProUsageSummary = ProUsageSummary(),
    onUnlockClick: () -> Unit,
    onContinueFree: () -> Unit,
) {
    val annualOffer by EntitlementManager.annualOffer.collectAsStateWithLifecycle()
    val lifetimeOffer by EntitlementManager.lifetimeOffer.collectAsStateWithLifecycle()
    val usageHighlights = remember(usageSummary) { buildPersonalizedUsageHighlights(usageSummary) }
    val annualPrice = annualOffer?.formattedPrice
    val lifetimePrice = lifetimeOffer?.formattedPrice
    val optionSummary = when {
        annualPrice != null && lifetimePrice != null ->
            "Annual Pro ($annualPrice/yr) or a one-time Lifetime unlock ($lifetimePrice)"
        lifetimePrice != null ->
            "a one-time Lifetime unlock ($lifetimePrice) or Annual Pro"
        annualPrice != null ->
            "Annual Pro ($annualPrice/yr) or a one-time Lifetime unlock"
        else -> "Annual Pro or a one-time Lifetime unlock"
    }

    LaunchedEffect(Unit) {
        EntitlementManager.refreshProductDetailsIfNeeded()
    }

    AlertDialog(
        onDismissRequest = onContinueFree,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
        },
        title = {
            Text(
                text = if (clockTampered) "Pro Trial Ended" else "Your 14-Day Pro Trial Ended",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "All your data is completely safe ($transactionCount transactions, $accountCount accounts, $goalCount goals).",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Aura has switched to the Free Plan: unlimited daily expense/income logging, budgets, biometric lock, and CSV export remain free forever.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (usageHighlights.isNotEmpty()) {
                            Text(
                                text = "During your trial: ${usageHighlights.take(2).joinToString(" · ")}.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "Keep SMS auto-tracking, Emergency Safety Net editing, Debt Payoff, Credit Card alerts, and 6-month trends with $optionSummary — pays for itself the first time you avoid a card late fee or forgotten subscription.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = soundClick(onUnlockClick)) {
                Text("Choose Your Plan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = soundClick(onContinueFree)) {
                Text("Continue Free")
            }
        },
    )
}

@Composable
fun TrialCountdownBanner(
    daysLeft: Int,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    usageSummary: ProUsageSummary = ProUsageSummary(),
) {
    val annualOffer by EntitlementManager.annualOffer.collectAsStateWithLifecycle()
    val lifetimeOffer by EntitlementManager.lifetimeOffer.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        EntitlementManager.refreshProductDetailsIfNeeded()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = soundClick(onUpgradeClick)),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (daysLeft == 1) "Last day of your Aura Pro trial" else "$daysLeft days left in your Pro trial",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = buildTrialCountdownSubtitle(
                            annualPrice = annualOffer?.formattedPrice,
                            lifetimePrice = lifetimeOffer?.formattedPrice,
                            usageSummary = usageSummary,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Keep Pro →",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun ProPausedBanner(
    title: String,
    subtitle: String,
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val annualOffer by EntitlementManager.annualOffer.collectAsStateWithLifecycle()
    val lifetimeOffer by EntitlementManager.lifetimeOffer.collectAsStateWithLifecycle()
    val buttonLabel = annualOffer?.formattedPrice?.let { "From $it/yr" }
        ?: lifetimeOffer?.formattedPrice
        ?: "Unlock"

    LaunchedEffect(Unit) {
        EntitlementManager.refreshProductDetailsIfNeeded()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = soundClick(onUnlockClick)),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = soundClick(onUnlockClick),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(buttonLabel, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}
