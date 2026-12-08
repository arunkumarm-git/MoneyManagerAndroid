package com.moneymanagement.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.settings.AppLinks
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.TypeSegmentedControl
import com.moneymanagement.app.ui.common.soundClick

private const val TAB_PROMISE = "promise"
private const val TAB_POLICY = "policy"
private const val TAB_TERMS = "terms"

/**
 * Offline-readable Privacy & Security Guarantee sheet showing how Aura Money
 * stores data locally, plus readable Privacy Policy and Terms of Service summaries.
 */
@Composable
fun PrivacyPromiseSheet(
    onDismiss: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(TAB_PROMISE) }

    EditSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.privacy_sheet_title),
    ) {
        TypeSegmentedControl(
            options = listOf(TAB_PROMISE, TAB_POLICY, TAB_TERMS),
            selected = activeTab,
            onSelect = { activeTab = it },
            labels = mapOf(
                TAB_PROMISE to stringResource(R.string.privacy_tab_summary),
                TAB_POLICY to stringResource(R.string.privacy_tab_policy),
                TAB_TERMS to stringResource(R.string.privacy_tab_terms),
            ),
        )

        when (activeTab) {
            TAB_PROMISE -> {
                PrivacyPillarCard(
                    icon = Icons.Filled.Storage,
                    title = stringResource(R.string.privacy_pillar_local_title),
                    body = stringResource(R.string.privacy_pillar_local_body),
                )
                PrivacyPillarCard(
                    icon = Icons.Filled.Sms,
                    title = stringResource(R.string.privacy_pillar_sms_title),
                    body = stringResource(R.string.privacy_pillar_sms_body),
                )
                PrivacyPillarCard(
                    icon = Icons.Filled.Fingerprint,
                    title = stringResource(R.string.privacy_pillar_bio_title),
                    body = stringResource(R.string.privacy_pillar_bio_body),
                )
                PrivacyPillarCard(
                    icon = Icons.Filled.DownloadDone,
                    title = stringResource(R.string.privacy_pillar_export_title),
                    body = stringResource(R.string.privacy_pillar_export_body),
                )
            }
            TAB_POLICY -> {
                PolicySectionBlock(
                    title = stringResource(R.string.privacy_policy_s1_title),
                    body = stringResource(R.string.privacy_policy_s1_body),
                )
                PolicySectionBlock(
                    title = stringResource(R.string.privacy_policy_s2_title),
                    body = stringResource(R.string.privacy_policy_s2_body),
                )
                PolicySectionBlock(
                    title = stringResource(R.string.privacy_policy_s3_title),
                    body = stringResource(R.string.privacy_policy_s3_body, AppLinks.SUPPORT_EMAIL),
                )
            }
            TAB_TERMS -> {
                PolicySectionBlock(
                    title = stringResource(R.string.privacy_terms_s1_title),
                    body = stringResource(R.string.privacy_terms_s1_body),
                )
                PolicySectionBlock(
                    title = stringResource(R.string.privacy_terms_s2_title),
                    body = stringResource(R.string.privacy_terms_s2_body),
                )
                PolicySectionBlock(
                    title = stringResource(R.string.privacy_terms_s3_title),
                    body = stringResource(R.string.privacy_terms_s3_body, AppLinks.SUPPORT_EMAIL),
                )
            }
        }

        Button(
            onClick = soundClick(onDismiss),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.action_got_it), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PrivacyPillarCard(
    icon: ImageVector,
    title: String,
    body: String,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PolicySectionBlock(
    title: String,
    body: String,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
