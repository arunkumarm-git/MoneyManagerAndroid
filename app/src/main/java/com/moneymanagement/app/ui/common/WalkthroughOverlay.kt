package com.moneymanagement.app.ui.common

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import kotlin.math.roundToInt

enum class WalkthroughTargetId {
    BALANCE_PRIVACY,
    SAFE_TO_SPEND,
    ADD_TRANSACTION_FAB,
    WEALTH_TOOLS,
    NAVIGATION_BAR,
}

data class WalkthroughStepSpec(
    val targetId: WalkthroughTargetId,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

val DASHBOARD_WALKTHROUGH_STEPS = listOf(
    WalkthroughStepSpec(
        targetId = WalkthroughTargetId.BALANCE_PRIVACY,
        titleRes = R.string.walkthrough_step1_title,
        bodyRes = R.string.walkthrough_step1_body,
    ),
    WalkthroughStepSpec(
        targetId = WalkthroughTargetId.SAFE_TO_SPEND,
        titleRes = R.string.walkthrough_step2_title,
        bodyRes = R.string.walkthrough_step2_body,
    ),
    WalkthroughStepSpec(
        targetId = WalkthroughTargetId.ADD_TRANSACTION_FAB,
        titleRes = R.string.walkthrough_step3_title,
        bodyRes = R.string.walkthrough_step3_body,
    ),
    WalkthroughStepSpec(
        targetId = WalkthroughTargetId.WEALTH_TOOLS,
        titleRes = R.string.walkthrough_step4_title,
        bodyRes = R.string.walkthrough_step4_body,
    ),
    WalkthroughStepSpec(
        targetId = WalkthroughTargetId.NAVIGATION_BAR,
        titleRes = R.string.walkthrough_step5_title,
        bodyRes = R.string.walkthrough_step5_body,
    ),
)

class WalkthroughTargetRegistry {
    private val boundsMap = mutableStateMapOf<WalkthroughTargetId, Rect>()

    fun updateTarget(id: WalkthroughTargetId, bounds: Rect) {
        if (!bounds.isEmpty) {
            boundsMap[id] = bounds
        }
    }

    fun getTarget(id: WalkthroughTargetId): Rect? = boundsMap[id]
}

val LocalWalkthroughRegistry = compositionLocalOf<WalkthroughTargetRegistry?> { null }

fun Modifier.walkthroughTarget(
    id: WalkthroughTargetId,
    registry: WalkthroughTargetRegistry?,
): Modifier = if (registry == null) {
    this
} else {
    this.onGloballyPositioned { coords ->
        registry.updateTarget(id, coords.boundsInRoot())
    }
}

/**
 * Full-screen interactive coach-mark spotlight overlay highlighting live UI targets
 * step by step, with Back, Next/Finish, and prominent Skip controls.
 */
@Composable
fun InteractiveWalkthroughOverlay(
    steps: List<WalkthroughStepSpec>,
    currentIndex: Int,
    registry: WalkthroughTargetRegistry,
    onStepBack: () -> Unit,
    onStepNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val step = steps.getOrNull(currentIndex) ?: return
    val isLast = currentIndex == steps.lastIndex
    val density = LocalDensity.current
    val reduceMotion = LocalReducedMotion.current
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardHeightPx by remember { mutableStateOf(0) }

    BackHandler(enabled = true) {
        if (currentIndex > 0) onStepBack() else onSkip()
    }

    val pulseAlpha = if (reduceMotion) {
        0.9f
    } else {
        val transition = rememberInfiniteTransition(label = "spotlight_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "spotlight_alpha",
        )
        anim
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val rawBounds = registry.getTarget(step.targetId)
    val localBounds = rawBounds?.translate(-overlayOrigin)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOrigin = it.positionInRoot() }
            .pointerInput(currentIndex) {
                detectTapGestures { /* Swallow background taps during guided spotlight */ }
            },
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val paddingPx = with(density) { 8.dp.toPx() }
        val cornerPx = with(density) { 18.dp.toPx() }
        val strokePx = with(density) { 2.5.dp.toPx() }
        val gapPx = with(density) { 14.dp.toPx() }

        val spotlightRect = localBounds?.let { b ->
            Rect(
                left = (b.left - paddingPx).coerceAtLeast(0f),
                top = (b.top - paddingPx).coerceAtLeast(0f),
                right = (b.right + paddingPx).coerceAtMost(containerWidthPx),
                bottom = (b.bottom + paddingPx).coerceAtMost(containerHeightPx),
            )
        }

        // Dimmed backdrop with transparent spotlight cutout
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.68f))
            if (spotlightRect != null && !spotlightRect.isEmpty) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = spotlightRect.topLeft,
                    size = spotlightRect.size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = primaryColor.copy(alpha = pulseAlpha),
                    topLeft = spotlightRect.topLeft,
                    size = spotlightRect.size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = strokePx),
                )
            }
        }

        val cardModifier = if (spotlightRect != null && !spotlightRect.isEmpty) {
            val spaceBelow = containerHeightPx - spotlightRect.bottom
            val spaceAbove = spotlightRect.top
            val placeAbove = spaceBelow < (cardHeightPx + gapPx * 2) && spaceAbove > spaceBelow
            val desiredTopPx = if (placeAbove) {
                (spotlightRect.top - gapPx - cardHeightPx).coerceAtLeast(with(density) { 36.dp.toPx() })
            } else {
                (spotlightRect.bottom + gapPx).coerceAtMost(
                    (containerHeightPx - cardHeightPx - with(density) { 24.dp.toPx() }).coerceAtLeast(0f)
                )
            }
            Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(x = 0, y = desiredTopPx.roundToInt()) }
        } else {
            Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = cardModifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .onGloballyPositioned { cardHeightPx = it.size.height },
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
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(
                                    R.string.walkthrough_step_counter,
                                    currentIndex + 1,
                                    steps.size,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    TextButton(
                        onClick = soundClick(onSkip),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.walkthrough_skip_tour),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = stringResource(step.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )

                Text(
                    text = stringResource(step.bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentIndex > 0) {
                        OutlinedButton(
                            onClick = soundClick(onStepBack),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.action_back))
                        }
                    }
                    Button(
                        onClick = soundClick {
                            if (isLast) onFinish() else onStepNext()
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.weight(1.4f),
                    ) {
                        Text(
                            text = stringResource(if (isLast) R.string.walkthrough_finish_cta else R.string.action_next),
                            fontWeight = FontWeight.Bold,
                        )
                        if (!isLast) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Non-blocking contextual prompt banner shown once when users first visit a core feature
 * screen (Transactions, Framework Planner, Savings Goals, or Reports), with Skip Tips option.
 */
@Composable
fun FeatureTipBanner(
    visible: Boolean,
    title: String,
    body: String,
    onDismiss: () -> Unit,
    onSkipAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) EnterTransition.None else expandVertically() + fadeIn(),
        exit = if (reduceMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    IconButton(
                        onClick = soundClick(onDismiss),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = soundClick(onSkipAll)) {
                        Text(
                            text = stringResource(R.string.walkthrough_skip_all_tips),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = soundClick(onDismiss),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(R.string.action_got_it),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
