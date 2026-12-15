package com.moneymanagement.app.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.ui.theme.EmergencyCyan
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.SavingsGold

/**
 * Distinct layered vector + Canvas illustrations for empty states (Von Restorff Effect).
 * Replaces uniform single-icon circles with memorable visual anchors.
 */
@Composable
fun LayeredEmptyIllustration(
    primaryIcon: ImageVector,
    badgeIcon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val ringColor = accentColor.copy(alpha = 0.22f)
    val badgeBg = MaterialTheme.colorScheme.surfaceContainerLowest
    Box(
        modifier = modifier.size(104.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(104.dp)) {
            drawCircle(
                color = ringColor,
                radius = size.minDimension / 2f - 4.dp.toPx(),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.08f),
                radius = size.minDimension / 2f - 12.dp.toPx(),
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.45f),
                radius = 3.5.dp.toPx(),
                center = Offset(18.dp.toPx(), 24.dp.toPx()),
            )
            drawCircle(
                color = SavingsGold.copy(alpha = 0.55f),
                radius = 2.5.dp.toPx(),
                center = Offset(size.width - 14.dp.toPx(), size.height - 26.dp.toPx()),
            )
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accentColor.copy(alpha = 0.85f), accentColor),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = primaryIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
        Surface(
            shape = CircleShape,
            color = badgeBg,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-6).dp, y = (-6).dp)
                .size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun GoalTargetIllustration(modifier: Modifier = Modifier) {
    LayeredEmptyIllustration(
        primaryIcon = Icons.Filled.Flag,
        badgeIcon = Icons.Filled.AutoAwesome,
        accentColor = SavingsGold,
        modifier = modifier,
    )
}

@Composable
fun DebtHorizonIllustration(modifier: Modifier = Modifier) {
    LayeredEmptyIllustration(
        primaryIcon = Icons.AutoMirrored.Filled.TrendingDown,
        badgeIcon = Icons.Filled.Shield,
        accentColor = IncomeGreen,
        modifier = modifier,
    )
}

@Composable
fun SmsVaultIllustration(modifier: Modifier = Modifier) {
    LayeredEmptyIllustration(
        primaryIcon = Icons.Filled.Sms,
        badgeIcon = Icons.Filled.Shield,
        accentColor = EmergencyCyan,
        modifier = modifier,
    )
}

@Composable
fun TransactionsLedgerIllustration(modifier: Modifier = Modifier) {
    LayeredEmptyIllustration(
        primaryIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        badgeIcon = Icons.Filled.AutoAwesome,
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

@Composable
fun CategoriesGridIllustration(modifier: Modifier = Modifier) {
    LayeredEmptyIllustration(
        primaryIcon = Icons.Filled.Category,
        badgeIcon = Icons.Filled.AutoAwesome,
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}
