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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.billing.OfferLoadState
import com.moneymanagement.app.billing.PlanOfferUi
import com.moneymanagement.app.billing.ProPlanOption
import com.moneymanagement.app.billing.UnlockedPlanType
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.UiText
import com.moneymanagement.app.ui.common.findActivity
import com.moneymanagement.app.ui.common.rememberHapticClick
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalAppColors
import java.util.Locale

enum class ProFeatureHighlight(
    @androidx.annotation.StringRes val titleRes: Int,
    @androidx.annotation.StringRes val descriptionRes: Int,
) {
    GENERAL(
        titleRes = R.string.paywall_feat_general_title,
        descriptionRes = R.string.paywall_feat_general_desc,
    ),
    SMS_TRACKING(
        titleRes = R.string.paywall_feat_sms_title,
        descriptionRes = R.string.paywall_feat_sms_desc,
    ),
    ACCOUNTS(
        titleRes = R.string.paywall_feat_accounts_title,
        descriptionRes = R.string.paywall_feat_accounts_desc,
    ),
    GOALS(
        titleRes = R.string.paywall_feat_goals_title,
        descriptionRes = R.string.paywall_feat_goals_desc,
    ),
    RECURRING(
        titleRes = R.string.paywall_feat_recurring_title,
        descriptionRes = R.string.paywall_feat_recurring_desc,
    ),
    FRAMEWORK(
        titleRes = R.string.paywall_feat_framework_title,
        descriptionRes = R.string.paywall_feat_framework_desc,
    ),
    EMERGENCY_FUND(
        titleRes = R.string.paywall_feat_ef_title,
        descriptionRes = R.string.paywall_feat_ef_desc,
    ),
    DEBT_PAYOFF(
        titleRes = R.string.paywall_feat_debt_title,
        descriptionRes = R.string.paywall_feat_debt_desc,
    ),
    CREDIT_CARDS(
        titleRes = R.string.paywall_feat_cc_title,
        descriptionRes = R.string.paywall_feat_cc_desc,
    ),
    REPORTS(
        titleRes = R.string.paywall_feat_reports_title,
        descriptionRes = R.string.paywall_feat_reports_desc,
    ),
    BACKUP_RESTORE(
        titleRes = R.string.paywall_feat_backup_title,
        descriptionRes = R.string.paywall_feat_backup_desc,
    ),
}

val LocalPaywallLauncher = staticCompositionLocalOf<(ProFeatureHighlight) -> Unit> { {} }

internal fun formatOfferPriceLabel(
    state: OfferLoadState,
    isAnnual: Boolean = false,
): UiText = when (state) {
    OfferLoadState.Loading -> UiText.Res(R.string.paywall_price_loading)
    is OfferLoadState.Loaded -> if (isAnnual) {
        UiText.Res(R.string.paywall_price_loaded_annual, state.offer.formattedPrice)
    } else {
        UiText.Plain(state.offer.formattedPrice)
    }
    is OfferLoadState.Unavailable -> UiText.Res(R.string.paywall_price_unavailable)
}

internal fun formatUnlockCtaLabel(prefix: String, price: String?): String =
    if (price != null) "$prefix — $price" else prefix

internal fun buildSelectedPlanCtaLabel(
    selectedPlan: ProPlanOption,
    annualOffer: PlanOfferUi?,
    lifetimeOffer: PlanOfferUi?,
    isAnnualSubscriber: Boolean,
): UiText = when (selectedPlan) {
    ProPlanOption.ANNUAL ->
        annualOffer?.formattedPrice?.let { UiText.Res(R.string.paywall_cta_annual_price, it) }
            ?: UiText.Res(R.string.paywall_cta_annual)
    ProPlanOption.LIFETIME -> {
        val price = lifetimeOffer?.formattedPrice
        when {
            isAnnualSubscriber && price != null -> UiText.Res(R.string.paywall_cta_upgrade_lifetime_price, price)
            isAnnualSubscriber -> UiText.Res(R.string.settings_upgrade_lifetime)
            price != null -> UiText.Res(R.string.paywall_cta_unlock_forever_price, price)
            else -> UiText.Res(R.string.paywall_cta_unlock_forever)
        }
    }
}

internal fun computeLifetimeMultiplierNote(
    annualOffer: PlanOfferUi?,
    lifetimeOffer: PlanOfferUi?,
): UiText? {
    val annualMicros = annualOffer?.priceAmountMicros ?: return null
    val lifetimeMicros = lifetimeOffer?.priceAmountMicros ?: return null
    if (annualMicros <= 0L || lifetimeMicros <= 0L) return null
    val yearsToBreakEven = lifetimeMicros.toDouble() / annualMicros.toDouble()
    if (yearsToBreakEven < 1.1 || yearsToBreakEven > 3.5) return null
    val formatted = String.format(Locale.US, "%.1f", yearsToBreakEven).removeSuffix(".0")
    return UiText.Res(R.string.paywall_pays_off_yrs, formatted)
}

private val DEFAULT_PERK_RES = listOf(
    R.string.paywall_perk_sms,
    R.string.paywall_perk_ef,
    R.string.paywall_perk_debt,
    R.string.paywall_perk_cc,
    R.string.paywall_perk_unlimited,
    R.string.paywall_perk_frameworks,
    R.string.paywall_perk_reports,
)

internal fun orderedPerksForFeature(feature: ProFeatureHighlight): List<UiText> {
    val leadIndex = when (feature) {
        ProFeatureHighlight.GENERAL,
        ProFeatureHighlight.SMS_TRACKING -> 0
        ProFeatureHighlight.EMERGENCY_FUND -> 1
        ProFeatureHighlight.DEBT_PAYOFF -> 2
        ProFeatureHighlight.CREDIT_CARDS -> 3
        ProFeatureHighlight.ACCOUNTS,
        ProFeatureHighlight.GOALS,
        ProFeatureHighlight.RECURRING -> 4
        ProFeatureHighlight.FRAMEWORK -> 5
        ProFeatureHighlight.REPORTS,
        ProFeatureHighlight.BACKUP_RESTORE -> 6
    }
    if (leadIndex == 0) return DEFAULT_PERK_RES.map { UiText.Res(it) }
    val reordered = mutableListOf(UiText.Res(DEFAULT_PERK_RES[leadIndex]))
    DEFAULT_PERK_RES.forEachIndexed { idx, resId ->
        if (idx != leadIndex) reordered += UiText.Res(resId)
    }
    return reordered
}

internal fun buildPersonalizedUsageHighlights(summary: ProUsageSummary): List<UiText> {
    val items = mutableListOf<UiText>()
    if (summary.detectedSmsCount > 0) {
        items += UiText.Plural(R.plurals.paywall_usage_sms, summary.detectedSmsCount, summary.detectedSmsCount)
    }
    if (summary.creditCardsCount > 0) {
        items += UiText.Plural(R.plurals.paywall_usage_cards, summary.creditCardsCount, summary.creditCardsCount)
    }
    if (summary.activeRecurringCount > 0) {
        items += UiText.Plural(R.plurals.paywall_usage_recurring, summary.activeRecurringCount, summary.activeRecurringCount)
    }
    if (summary.accountsCount > 2) {
        items += UiText.Res(R.string.paywall_usage_accounts, summary.accountsCount)
    }
    if (summary.goalsCount > 1) {
        items += UiText.Res(R.string.paywall_usage_goals, summary.goalsCount)
    }
    if (summary.activeReminderCount > 0) {
        items += UiText.Plural(R.plurals.paywall_usage_reminders, summary.activeReminderCount, summary.activeReminderCount)
    }
    if (summary.debtsCount > 0) {
        items += UiText.Plural(R.plurals.paywall_usage_debts, summary.debtsCount, summary.debtsCount)
    }
    if (summary.emergencyLocationsCount > 0) {
        items += UiText.Plural(R.plurals.paywall_usage_ef, summary.emergencyLocationsCount, summary.emergencyLocationsCount)
    }
    return items.take(4)
}

internal fun buildPlanPriceSummary(annualPrice: String?, lifetimePrice: String?): UiText? = when {
    annualPrice != null && lifetimePrice != null -> UiText.Res(R.string.paywall_price_both, annualPrice, lifetimePrice)
    lifetimePrice != null -> UiText.Res(R.string.paywall_price_lifetime, lifetimePrice)
    annualPrice != null -> UiText.Res(R.string.paywall_price_annual, annualPrice)
    else -> null
}

internal fun buildTrialCountdownSubtitle(
    annualPrice: String?,
    lifetimePrice: String?,
    usageSummary: ProUsageSummary,
): UiText {
    val priceNote = buildPlanPriceSummary(annualPrice, lifetimePrice)
    fun withPrice(base: UiText): UiText =
        if (priceNote != null) UiText.Joined(" · ", listOf(base, priceNote)) else base

    return when {
        usageSummary.detectedSmsCount > 0 ->
            withPrice(UiText.Res(R.string.paywall_trial_keep_sms, usageSummary.detectedSmsCount))
        usageSummary.creditCardsCount > 0 ->
            withPrice(UiText.Plural(R.plurals.paywall_trial_keep_cards, usageSummary.creditCardsCount, usageSummary.creditCardsCount))
        annualPrice != null && lifetimePrice != null ->
            UiText.Res(R.string.paywall_trial_choose_both, annualPrice, lifetimePrice)
        lifetimePrice != null ->
            UiText.Res(R.string.paywall_trial_unlock_lifetime, lifetimePrice)
        annualPrice != null ->
            UiText.Res(R.string.paywall_trial_keep_annual, annualPrice)
        else -> UiText.Res(R.string.paywall_trial_default_sub)
    }
}

internal fun buildCheckoutReassuranceText(
    currencySymbol: String,
    selectedPlan: ProPlanOption,
    annualPrice: String?,
): UiText = when (selectedPlan) {
    ProPlanOption.ANNUAL -> if (annualPrice != null) {
        UiText.Res(R.string.paywall_checkout_annual_price, annualPrice)
    } else {
        UiText.Res(R.string.paywall_checkout_annual)
    }
    ProPlanOption.LIFETIME -> if (currencySymbol == "₹") {
        UiText.Res(R.string.paywall_checkout_lifetime_upi)
    } else {
        UiText.Res(R.string.paywall_checkout_lifetime_play)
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
                            stringResource(R.string.paywall_header_upgrade)
                        } else {
                            stringResource(R.string.paywall_header_both)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = appColors.proHighlightTint,
                    )
                }
                Text(
                    text = stringResource(feature.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = stringResource(feature.descriptionRes),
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
                        text = stringResource(R.string.paywall_already_active_header),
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
                                text = item.asString(),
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
                text = stringResource(R.string.paywall_everything_included),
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
                    Text(perk.asString(), style = MaterialTheme.typography.bodyMedium)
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
                        text = stringResource(R.string.paywall_pays_for_itself_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.paywall_pays_for_itself_sub),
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
                        text = stringResource(R.string.paywall_pending_body),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    TextButton(
                        onClick = soundClick { EntitlementManager.restorePurchases() },
                    ) {
                        Text(stringResource(R.string.paywall_check_payment_status), fontWeight = FontWeight.SemiBold)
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
                        text = stringResource(R.string.paywall_lifetime_active),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                    )
                    if (unlocked?.isAnnualStillRenewing == true) {
                        Text(
                            text = stringResource(R.string.paywall_annual_still_renewing),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = soundClick { EntitlementManager.openPlaySubscriptionsManagement(context) },
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(stringResource(R.string.paywall_cancel_old_annual))
                        }
                    }
                }
            }
        } else {
            // Two-option plan selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.paywall_choose_plan),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )

                PlanOptionCard(
                    title = stringResource(R.string.paywall_lifetime_title),
                    subtitle = stringResource(R.string.paywall_lifetime_sub),
                    priceLabel = formatOfferPriceLabel(lifetimeOfferState).asString(),
                    badge = multiplierNote?.asString() ?: stringResource(R.string.paywall_best_value),
                    selected = selectedPlan == ProPlanOption.LIFETIME,
                    enabled = true,
                    onClick = rememberHapticClick { selectedPlan = ProPlanOption.LIFETIME },
                )

                PlanOptionCard(
                    title = if (isAnnualSubscriber) {
                        stringResource(R.string.paywall_annual_current_title)
                    } else {
                        stringResource(R.string.paywall_annual_title)
                    },
                    subtitle = if (isAnnualSubscriber) {
                        stringResource(R.string.paywall_annual_current_sub)
                    } else {
                        stringResource(R.string.paywall_annual_sub)
                    },
                    priceLabel = formatOfferPriceLabel(annualOfferState, isAnnual = true).asString(),
                    badge = if (isAnnualSubscriber) stringResource(R.string.paywall_active_badge) else null,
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
                            text = selectedUnavailable.uiText.asString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = soundClick { EntitlementManager.retryProductDetails() },
                        ) {
                            Text(stringResource(R.string.action_retry), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                stringResource(R.string.paywall_renews_at, yearly)
                            } else {
                                stringResource(R.string.paywall_flexible_yearly)
                            }
                        } else {
                            val once = lifetimeOffer?.formattedPrice
                            if (once != null) {
                                stringResource(R.string.paywall_pay_once_price, once)
                            } else {
                                stringResource(R.string.paywall_pay_once_forever)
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
                        isPending -> stringResource(R.string.paywall_waiting_confirmation)
                        selectedOfferState is OfferLoadState.Unavailable ->
                            stringResource(
                                if (selectedPlan == ProPlanOption.LIFETIME) R.string.paywall_retry_lifetime else R.string.paywall_retry_annual
                            )
                        selectedOfferState is OfferLoadState.Loading ->
                            stringResource(
                                if (selectedPlan == ProPlanOption.LIFETIME) R.string.paywall_loading_lifetime else R.string.paywall_loading_annual
                            )
                        else -> buildSelectedPlanCtaLabel(
                            selectedPlan = selectedPlan,
                            annualOffer = annualOffer,
                            lifetimeOffer = lifetimeOffer,
                            isAnnualSubscriber = isAnnualSubscriber,
                        ).asString()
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
                ).asString(),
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
                Text(stringResource(R.string.paywall_restore_purchase))
            }
            TextButton(onClick = soundClick { dismiss() }) {
                Text(
                    stringResource(
                        if (isAlreadyLifetime || isAnnualSubscriber) R.string.action_close else R.string.paywall_continue_free
                    )
                )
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
                                overflow = TextOverflow.Ellipsis,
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
            stringResource(R.string.paywall_option_both, annualPrice, lifetimePrice)
        lifetimePrice != null ->
            stringResource(R.string.paywall_option_lifetime, lifetimePrice)
        annualPrice != null ->
            stringResource(R.string.paywall_option_annual, annualPrice)
        else -> stringResource(R.string.paywall_option_default)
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
                text = stringResource(
                    if (clockTampered) R.string.paywall_trial_ended_tampered else R.string.paywall_trial_ended_14d
                ),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.paywall_data_safe, transactionCount, accountCount, goalCount),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.paywall_free_plan_summary),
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
                                text = stringResource(
                                    R.string.paywall_during_trial,
                                    UiText.Joined(" · ", usageHighlights.take(2)).asString(),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = stringResource(R.string.paywall_keep_pro_body, optionSummary),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = soundClick(onUnlockClick)) {
                Text(stringResource(R.string.paywall_choose_plan_cta), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = soundClick(onContinueFree)) {
                Text(stringResource(R.string.paywall_continue_free))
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
                        text = if (daysLeft == 1) {
                            stringResource(R.string.paywall_trial_last_day)
                        } else {
                            pluralStringResource(R.plurals.paywall_trial_days_left, daysLeft, daysLeft)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = buildTrialCountdownSubtitle(
                            annualPrice = annualOffer?.formattedPrice,
                            lifetimePrice = lifetimeOffer?.formattedPrice,
                            usageSummary = usageSummary,
                        ).asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.paywall_keep_pro_arrow),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
    val buttonLabel = annualOffer?.formattedPrice?.let { stringResource(R.string.paywall_from_yr, it) }
        ?: lifetimeOffer?.formattedPrice
        ?: stringResource(R.string.common_unlock)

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
                Text(buttonLabel, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun ProChipBadge(
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.pro_badge_short),
) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(10.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Full-screen hard-gate preview shown in place of Pro-only screens once the 14-day trial expires.
 */
@Composable
fun ProFeatureLockedScreen(
    feature: ProFeatureHighlight,
    icon: ImageVector,
    bullets: List<String>,
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    savedDataNote: String? = null,
) {
    val annualOffer by EntitlementManager.annualOffer.collectAsStateWithLifecycle()
    val lifetimeOffer by EntitlementManager.lifetimeOffer.collectAsStateWithLifecycle()
    val appColors = LocalAppColors.current

    LaunchedEffect(Unit) {
        EntitlementManager.refreshProductDetailsIfNeeded()
    }

    val ctaLabel = annualOffer?.formattedPrice?.let { stringResource(R.string.pro_locked_cta_from_yr, it) }
        ?: lifetimeOffer?.formattedPrice?.let { stringResource(R.string.pro_locked_cta_once, it) }
        ?: stringResource(R.string.pro_locked_cta_default)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(
                        Brush.linearGradient(
                            listOf(appColors.proHeroStart, appColors.proHeroMid, appColors.proHeroEnd)
                        )
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = appColors.proHighlightTint,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(R.string.pro_locked_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = appColors.proHighlightTint,
                            )
                        }
                    }
                    Text(
                        text = stringResource(feature.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(feature.descriptionRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (!savedDataNote.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = savedDataNote,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.paywall_everything_included),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    bullets.forEach { line ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = IncomeGreen,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp),
                            )
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = rememberHapticClick { onUnlockClick() },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = stringResource(R.string.pro_locked_reassurance),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            TextButton(onClick = soundClick { EntitlementManager.restorePurchases() }) {
                Text(stringResource(R.string.paywall_restore_purchase))
            }
        }
    }
}
