package com.moneymanagement.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion

enum class StageStatus {
    PENDING,
    ACTIVE,
    DONE,
}

@Immutable
data class ProgressStage(
    val label: String,
    val detail: String? = null,
    val status: StageStatus = StageStatus.PENDING,
)

/**
 * Labor Illusion staged progress card showing transparent verification/analysis steps
 * for high-trust tasks (SMS scanning, Monthly Wrapped analysis, onboarding setup, backups).
 */
@Composable
fun StagedProgressCard(
    title: String,
    stages: List<ProgressStage>,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val reduceMotion = LocalReducedMotion.current
    val doneCount = stages.count { it.status == StageStatus.DONE }
    val activeBonus = if (stages.any { it.status == StageStatus.ACTIVE }) 0.35f else 0f
    val progress = if (stages.isEmpty()) 0f else ((doneCount + activeBonus) / stages.size.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.78f),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = contentColor.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stages.forEach { stage ->
                    val textColor by animateColorAsState(
                        targetValue = when (stage.status) {
                            StageStatus.DONE -> contentColor
                            StageStatus.ACTIVE -> contentColor
                            StageStatus.PENDING -> contentColor.copy(alpha = 0.5f)
                        },
                        animationSpec = if (reduceMotion) snap() else tween(AppMotion.SHORT_4),
                        label = "stage_color",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(22.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (stage.status) {
                                StageStatus.DONE -> Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = IncomeGreen,
                                    modifier = Modifier.size(20.dp),
                                )
                                StageStatus.ACTIVE -> CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.2.dp,
                                    color = accentColor,
                                )
                                StageStatus.PENDING -> Icon(
                                    imageVector = Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = contentColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stage.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (stage.status == StageStatus.ACTIVE) FontWeight.SemiBold else FontWeight.Normal,
                                color = textColor,
                            )
                            if (!stage.detail.isNullOrBlank()) {
                                Text(
                                    text = stage.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StagedProgressDialog(
    title: String,
    stages: List<ProgressStage>,
    subtitle: String? = null,
    onDismissRequest: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = { onDismissRequest?.invoke() },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                stages.forEach { stage ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            when (stage.status) {
                                StageStatus.DONE -> Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = IncomeGreen,
                                    modifier = Modifier.size(18.dp),
                                )
                                StageStatus.ACTIVE -> CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                StageStatus.PENDING -> Icon(
                                    imageVector = Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = stage.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (stage.status == StageStatus.PENDING) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (onDismissRequest != null) {
                TextButton(onClick = soundClick { onDismissRequest() }) {
                    Text(stringResource(R.string.action_skip))
                }
            }
        },
    )
}
