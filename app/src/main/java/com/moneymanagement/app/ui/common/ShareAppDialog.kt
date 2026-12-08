package com.moneymanagement.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanagement.app.R
import com.moneymanagement.app.share.ShareAppHelper
import com.moneymanagement.app.share.ShareMessagePreset

/**
 * Sheet allowing users to choose or customize a pre-formatted recommendation message
 * before launching the Android Sharesheet or copying the Play Store link.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareAppDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedPreset by remember { mutableStateOf(ShareMessagePreset.ALL_IN_ONE) }
    var messageText by remember(context) {
        mutableStateOf(ShareAppHelper.getLocalizedMessage(context, ShareMessagePreset.ALL_IN_ONE))
    }

    EditSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.share_dialog_title),
    ) {
        Text(
            text = stringResource(R.string.share_dialog_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.share_preset_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ShareMessagePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = soundClick {
                            selectedPreset = preset
                            messageText = ShareAppHelper.getLocalizedMessage(context, preset)
                        },
                        label = {
                            Text(
                                text = stringResource(preset.labelRes),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = messageText,
            onValueChange = { messageText = it },
            label = { Text(stringResource(R.string.share_message_label)) },
            minLines = 4,
            maxLines = 7,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = soundClick { ShareAppHelper.copyStoreLink(context) },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.share_copy_link))
            }

            Button(
                onClick = soundClick {
                    ShareAppHelper.shareText(context, messageText)
                    onDismiss()
                },
                enabled = messageText.isNotBlank(),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1.2f),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.share_now_cta), fontWeight = FontWeight.Bold)
            }
        }
    }
}
