package com.moneymanagement.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.theme.CHART_PALETTE
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import com.moneymanagement.app.ui.theme.SavingsGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Immutable
data class CelebrationPayload(
    val title: String,
    val subtitle: String,
    val metricLabel: String? = null,
    val primaryCtaLabel: String? = null,
    val secondaryCtaLabel: String? = null,
)

/**
 * Peak-End Rule celebration modal for major financial milestones (goal completed,
 * onboarding finished, SMS inbox cleared, backup verified).
 * Combines the Rive AuraMascot celebration trigger with a lightweight Canvas sparkle burst
 * while respecting LocalReducedMotion and sound preferences.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilestoneCelebrationSheet(
    payload: CelebrationPayload,
    onPrimaryCta: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val reduceMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mascotCelebrateNonce by remember { mutableIntStateOf(0) }
    val burstProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(payload) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        ClickSound.play()
        mascotCelebrateNonce++
        if (!reduceMotion) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = AppMotion.EmphasizedDecelerate),
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (!reduceMotion) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = burstProgress.value
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension * 0.48f
                        val count = 14
                        val colors = CHART_PALETTE + listOf(SavingsGold, IncomeGreen)
                        for (i in 0 until count) {
                            val angle = (2.0 * PI * i) / count
                            val dist = maxRadius * (0.35f + 0.65f * p)
                            val alpha = (1f - p * 0.85f).coerceIn(0f, 1f)
                            val dotCenter = Offset(
                                x = center.x + (cos(angle) * dist).toFloat(),
                                y = center.y + (sin(angle) * dist).toFloat(),
                            )
                            val radius = (if (i % 2 == 0) 5.dp else 3.5.dp).toPx() * (1f - p * 0.35f)
                            drawCircle(
                                color = colors[i % colors.size].copy(alpha = alpha),
                                radius = radius,
                                center = dotCenter,
                            )
                        }
                    }
                }
                AuraMascot(
                    celebrateNonce = mascotCelebrateNonce,
                    isEmbedded = true,
                    modifier = Modifier.size(132.dp),
                )
            }

            if (!payload.metricLabel.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = IncomeGreen.copy(alpha = 0.14f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                ) {
                    Text(
                        text = payload.metricLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = payload.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = payload.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = rememberHapticClick {
                    if (onPrimaryCta != null) onPrimaryCta() else onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = payload.primaryCtaLabel ?: stringResource(R.string.action_done),
                    fontWeight = FontWeight.Bold,
                )
            }

            if (onPrimaryCta != null && !payload.secondaryCtaLabel.isNullOrBlank()) {
                TextButton(
                    onClick = soundClick(onDismiss),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(payload.secondaryCtaLabel)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Non-blocking Peak-End confirmation pill for routine daily saves (transactions,
 * milestone nudges, check-ins). Auto-dismisses cleanly without interrupting rapid input.
 */
@Composable
fun PeakConfirmationBanner(
    visible: Boolean,
    title: String,
    detail: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val reduceMotion = LocalReducedMotion.current

    LaunchedEffect(visible, title, detail, actionLabel) {
        if (visible) {
            delay(if (actionLabel != null) 4200L else 2800L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(AppMotion.SHORT_4)) + slideInVertically { -it / 2 },
        exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(AppMotion.SHORT_3)) + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        Surface(
            onClick = soundClick(onDismiss),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = IncomeGreen,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                    if (!detail.isNullOrBlank()) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.85f),
                        )
                    }
                }
                if (!actionLabel.isNullOrBlank() && onAction != null) {
                    TextButton(
                        onClick = soundClick {
                            onAction()
                            onDismiss()
                        },
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.inversePrimary,
                        )
                    }
                }
            }
        }
    }
}
