package com.moneymanagement.app.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.BuildConfig
import com.moneymanagement.app.R
import com.moneymanagement.app.review.InAppReviewManager
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.theme.AmberWarning

private enum class FeedbackTopic(@param:StringRes val labelRes: Int, val tag: String) {
    UI_UX(R.string.feedback_topic_ui, "UI/UX"),
    BUDGETS(R.string.feedback_topic_budgets, "Budgets & Safe-to-Spend"),
    SMS(R.string.feedback_topic_sms, "SMS Tracking"),
    PERFORMANCE(R.string.feedback_topic_performance, "Performance"),
    FEATURE(R.string.feedback_topic_feature, "Feature Request"),
    BUG(R.string.feedback_topic_bug, "Bug Report"),
}

/**
 * Feedback & Survey sheet combining Google Play Store feedback/review deep-linking
 * with a structured direct offline-queued email survey (zero financial data attached).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackSurveyDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var rating by remember { mutableIntStateOf(5) }
    var selectedTopic by remember { mutableStateOf(FeedbackTopic.FEATURE) }
    var feedbackNotes by remember { mutableStateOf("") }
    var includeDiagnostics by remember { mutableStateOf(true) }

    EditSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.feedback_dialog_title),
    ) {
        // Primary: Google Play Store Feedback / Review
        val reviewCardBg = MaterialTheme.colorScheme.primaryContainer
            .copy(alpha = 0.55f)
            .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = reviewCardBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RateReview,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.feedback_play_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = stringResource(R.string.feedback_play_card_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = soundClick {
                        AppSettings.markReviewCompleted()
                        val hostActivity = context.findActivity()
                        InAppReviewManager.openPlayStore(hostActivity ?: context)
                        onDismiss()
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.feedback_play_cta),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        HorizontalDivider()

        // Secondary: Structured Direct Survey via Email
        Text(
            text = stringResource(R.string.feedback_direct_section),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.feedback_rating_label),
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                (1..5).forEach { star ->
                    val filled = star <= rating
                    IconButton(
                        onClick = soundClick { rating = star },
                    ) {
                        Icon(
                            imageVector = if (filled) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = pluralStringResource(R.plurals.feedback_star_cd, star, star),
                            tint = if (filled) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.feedback_topic_label),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FeedbackTopic.entries.forEach { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = soundClick { selectedTopic = topic },
                        label = {
                            Text(
                                text = stringResource(topic.labelRes),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = feedbackNotes,
            onValueChange = { feedbackNotes = it },
            label = { Text(stringResource(R.string.feedback_notes_label)) },
            placeholder = { Text(stringResource(R.string.feedback_notes_hint)) },
            minLines = 3,
            maxLines = 6,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Checkbox) { includeDiagnostics = !includeDiagnostics }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = includeDiagnostics,
                onCheckedChange = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.feedback_include_diagnostics),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedButton(
            onClick = soundClick {
                val subject = "Aura Money Survey (${selectedTopic.tag} · ${rating}/5 · v${BuildConfig.VERSION_NAME})"
                val body = buildString {
                    appendLine("Rating: $rating / 5")
                    appendLine("Topic: ${selectedTopic.tag}")
                    appendLine()
                    appendLine("Feedback:")
                    appendLine(feedbackNotes.trim().ifEmpty { "(Write your thoughts here)" })
                }
                InAppReviewManager.openFeedbackEmail(
                    context = context,
                    subject = subject,
                    bodyPrefix = body,
                    includeDeviceInfo = includeDiagnostics,
                )
                onDismiss()
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.feedback_send_email_cta), fontWeight = FontWeight.SemiBold)
        }
    }
}
