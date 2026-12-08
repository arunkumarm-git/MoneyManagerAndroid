package com.moneymanagement.app.ui.security

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneymanagement.app.R
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.DarkGradientEnd
import com.moneymanagement.app.ui.theme.DarkGradientStart
import com.moneymanagement.app.ui.theme.LocalAppColors
import com.moneymanagement.app.ui.theme.LocalIsDarkTheme
import com.moneymanagement.app.ui.theme.LocalReducedMotion

@Composable
fun AppLockScreen(onUnlockClick: () -> Unit) {
    val appColors = LocalAppColors.current
    val isDarkTheme = LocalIsDarkTheme.current
    val reduceMotion = LocalReducedMotion.current
    val pulseScale: Float
    val pulseAlpha: Float
    if (reduceMotion) {
        pulseScale = 1f
        pulseAlpha = 0.2f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val animScale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_scale",
        )
        val animAlpha by infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 0.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_alpha",
        )
        pulseScale = animScale
        pulseAlpha = animAlpha
    }

    val backgroundColors = if (isDarkTheme) {
        listOf(DarkGradientEnd, DarkGradientStart, appColors.lockVoidBottom)
    } else {
        listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
    val titleColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onBackground
    val subtitleColor = if (isDarkTheme) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pulseTint = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val badgeBg = if (isDarkTheme) Color.White.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLowest
    val badgeContent = if (isDarkTheme) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val unlockButtonBg = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.primary
    val unlockButtonFg = if (isDarkTheme) DarkGradientEnd else MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(colors = backgroundColors)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(40.dp),
        ) {
            // App name with premium styling
            Text(
                "💰",
                fontSize = 48.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.app_lock_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Pulsing fingerprint ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(140.dp),
            ) {
                // Outer pulse ring
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .scale(pulseScale)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(pulseTint),
                )
                // Inner solid ring
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    appColors.lockPulseStart,
                                    appColors.lockPulseEnd,
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Fingerprint,
                        contentDescription = stringResource(R.string.app_lock_fingerprint_cd),
                        tint = Color.White,
                        modifier = Modifier.size(52.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                stringResource(R.string.app_lock_tap_to_unlock),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = titleColor.copy(alpha = 0.92f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.app_lock_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = soundClick { onUnlockClick() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = unlockButtonBg,
                    contentColor = unlockButtonFg,
                ),
            ) {
                Icon(
                    Icons.Filled.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(20.dp),
                )
                Text(
                    stringResource(R.string.app_lock_unlock_button),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = badgeBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = badgeContent,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.app_lock_offline_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeContent,
                    )
                }
            }
        }
    }
}
