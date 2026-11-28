package com.moneymanagement.app.ui.pro

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.IncomeGreen

enum class ProFeatureHighlight(
    val title: String,
    val description: String,
) {
    GENERAL(
        title = "Keep Aura Pro Forever",
        description = "Pay once, own every feature permanently — no subscriptions, no ads, 100% offline.",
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun PaywallBottomSheet(
    feature: ProFeatureHighlight,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val price by EntitlementManager.formattedProPrice.collectAsState()
    val isPending by EntitlementManager.isPurchasePending.collectAsState()

    EditSheet(onDismiss = onDismiss) { dismiss ->
        // Hero header
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0F766E), Color(0xFF065F46), Color(0xFF1E3A8A))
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
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "AURA PRO · ONE-TIME LIFETIME UNLOCK",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A),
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

        // Everything included list
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Everything unlocked forever:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            val perks = listOf(
                "Automatic local Bank & UPI SMS tracking",
                "Emergency Safety Net & 3-bucket runway planner",
                "Debt Payoff (Snowball & Avalanche) simulator",
                "Credit card bill due & low-balance alerts",
                "Unlimited accounts, goals & recurring auto-log",
                "6-month trends, custom dates & JSON/CSV restore",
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

        if (isPending) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberWarning.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Payment pending confirmation from UPI/Google Play. Aura Pro will unlock automatically once confirmed.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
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
                    text = "Pay $price once · Zero subscriptions · 100% Offline & Private",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Button(
            onClick = soundClick {
                if (activity != null) {
                    EntitlementManager.launchPurchase(activity)
                }
            },
            enabled = !isPending && activity != null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPending) "Waiting for Payment Confirmation..." else "Unlock Forever — $price",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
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
                Text("Continue Free")
            }
        }
    }
}

@Composable
fun TrialEndedDialog(
    transactionCount: Int,
    accountCount: Int,
    goalCount: Int,
    clockTampered: Boolean,
    onUnlockClick: () -> Unit,
    onContinueFree: () -> Unit,
) {
    val price by EntitlementManager.formattedProPrice.collectAsState()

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
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Keep SMS auto-tracking, Emergency Safety Net editing, Debt Payoff, Credit Card alerts, and 6-month trends forever with a single $price unlock.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = soundClick(onUnlockClick)) {
                Text("Unlock Pro — $price", fontWeight = FontWeight.Bold)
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
) {
    val price by EntitlementManager.formattedProPrice.collectAsState()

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
                        text = "Unlock forever for $price (one-time, no subscription)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = "Keep Pro →",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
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
    val price by EntitlementManager.formattedProPrice.collectAsState()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = soundClick(onUnlockClick)),
        shape = RoundedCornerShape(16.dp),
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
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(price, fontWeight = FontWeight.Bold)
            }
        }
    }
}
