package com.moneymanagement.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.BuildConfig
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.billing.UnlockedPlanType
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.backup.CsvHelper
import com.moneymanagement.app.review.InAppReviewManager
import com.moneymanagement.app.security.BiometricAuthManager
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.common.ClickSound
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.findActivity
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.buildPlanPriceSummary
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    repository: MoneyRepository,
    onDismiss: () -> Unit,
    onNavigateToAccounts: (() -> Unit)? = null,
    onNavigateToCategories: (() -> Unit)? = null,
    onNavigateToFramework: (() -> Unit)? = null,
    onNavigateToTutorial: (() -> Unit)? = null,
    onCheckForUpdates: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val soundEnabled by AppSettings.soundEnabled.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val themeMode by AppSettings.themeMode.collectAsStateWithLifecycle()
    val biometricEnabled by AppSettings.biometricLockEnabled.collectAsStateWithLifecycle()
    val privacyMode by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val annualOffer by EntitlementManager.annualOffer.collectAsStateWithLifecycle()
    val lifetimeOffer by EntitlementManager.lifetimeOffer.collectAsStateWithLifecycle()
    val launchPaywall = LocalPaywallLauncher.current

    var expandSmsSection by remember { mutableStateOf(false) }
    var expandCardAlertsSection by remember { mutableStateOf(false) }
    var expandBackupSection by remember { mutableStateOf(false) }
    var expandDangerSection by remember { mutableStateOf(false) }

    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showCsvGuideDialog by remember { mutableStateOf(false) }
    var pendingCsvPreview by remember { mutableStateOf<CsvHelper.CsvImportPreview?>(null) }
    var fileSizeError by remember { mutableStateOf<String?>(null) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }


    // Export CSV Launcher
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val transactions = repository.transactions.first()
                    val csv = com.moneymanagement.app.data.backup.CsvHelper.exportToCsv(transactions)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "CSV exported successfully!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Download Sample CSV Template Launcher
    val downloadSampleCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(CsvHelper.SAMPLE_CSV_CONTENT.toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "Sample CSV template saved!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to save sample: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Export JSON Launcher
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = repository.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "Backup exported successfully!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Backup failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Import CSV Launcher with 5MB Size Guard & Preview
    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val fileSize = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                        val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && cursor.moveToFirst()) cursor.getLong(sizeIdx) else null
                    } ?: context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L

                    if (fileSize > CsvHelper.MAX_FILE_SIZE_BYTES) {
                        val sizeMb = "%.2f MB".format(fileSize / (1024.0 * 1024.0))
                        fileSizeError = "Selected file size ($sizeMb) exceeds the maximum allowed limit of ${CsvHelper.MAX_FILE_SIZE_MB_DISPLAY}. Please choose a smaller file."
                        return@launch
                    }

                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    }

                    val preview = CsvHelper.generateImportPreview(content)
                    if (preview.validRows.isEmpty()) {
                        Toast.makeText(context, "No valid transactions found in CSV. Please ensure headers match the required format.", Toast.LENGTH_LONG).show()
                    } else {
                        pendingCsvPreview = preview
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "CSV Import failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Restore Backup JSON Launcher
    val restoreJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    }
                    pendingRestoreJson = content
                } catch (e: Exception) {
                    Toast.makeText(context, "Could not read backup file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }


    EditSheet(onDismiss = onDismiss) {
        Text("Settings & Data", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            // --- Aura Pro & Trial Status Card ---
            ElevatedCard(
                shape = MaterialTheme.shapes.medium,
                colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val priceSummary = buildPlanPriceSummary(
                        annualPrice = annualOffer?.formattedPrice,
                        lifetimePrice = lifetimeOffer?.formattedPrice,
                    )
                    val (statusTitle, statusSubtitle) = when (val s = entitlement) {
                        is EntitlementStatus.ProUnlocked -> when (s.planType) {
                            UnlockedPlanType.LIFETIME ->
                                "Aura Pro · Active Forever" to "All automation, wealth planners, and analytics are unlocked permanently."
                            UnlockedPlanType.ANNUAL ->
                                "Aura Pro · Annual Plan" to "Your yearly Pro subscription is active."
                        }
                        is EntitlementStatus.TrialActive ->
                            "Aura Pro Trial · ${s.daysLeft} day${if (s.daysLeft == 1) "" else "s"} left" to
                                "All Pro features are unlocked during your 14-day reverse trial." +
                                (priceSummary?.let { " Plans start $it." } ?: "")
                        is EntitlementStatus.FreeTier ->
                            "Aura Free Plan" to if (priceSummary != null) {
                                "Unlock auto SMS tracking, wealth planners & 6-month trends $priceSummary."
                            } else {
                                "Unlock auto SMS tracking, wealth planners & 6-month trends with Annual or Lifetime Pro."
                            }
                    }
                    Text(statusTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(statusSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    when (val s = entitlement) {
                        is EntitlementStatus.ProUnlocked -> {
                            if (s.planType == UnlockedPlanType.ANNUAL) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Button(
                                        onClick = soundClick {
                                            onDismiss()
                                            launchPaywall(ProFeatureHighlight.GENERAL)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.small,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        val lifetimePrice = lifetimeOffer?.formattedPrice
                                        Text(
                                            text = lifetimePrice?.let { "Upgrade · $it" } ?: "Upgrade to Lifetime",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = soundClick { EntitlementManager.openPlaySubscriptionsManagement(context) },
                                        shape = MaterialTheme.shapes.small,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Text("Manage Plan", maxLines = 1, softWrap = false)
                                    }
                                }
                            } else if (s.isAnnualStillRenewing) {
                                OutlinedButton(
                                    onClick = soundClick { EntitlementManager.openPlaySubscriptionsManagement(context) },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Cancel Old Annual Renewal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = soundClick {
                                        onDismiss()
                                        launchPaywall(ProFeatureHighlight.GENERAL)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    val entryLabel = annualOffer?.formattedPrice?.let { "Pro · From $it/yr" }
                                        ?: lifetimeOffer?.formattedPrice?.let { "Unlock Pro — $it" }
                                        ?: "View Pro Plans"
                                    Text(entryLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(
                                    onClick = soundClick { EntitlementManager.restorePurchases() },
                                ) {
                                    Text("Restore", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            // --- Section: Preferences ---
            Text(
                "Preferences",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            // Button Click Sound
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Column {
                        Text("Button click sound", style = MaterialTheme.typography.bodyLarge)
                        Text("Play a subtle sound on interactions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = { checked ->
                        if (checked) ClickSound.play()
                        AppSettings.setSoundEnabled(checked)
                    },
                )
            }

            // Currency Symbol
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Paid, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Text("Currency Symbol", style = MaterialTheme.typography.bodyLarge)
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppSettings.supportedCurrencies.forEach { symbol ->
                        FilterChip(
                            selected = currencySymbol == symbol,
                            onClick = soundClick { AppSettings.setCurrencySymbol(symbol) },
                            label = { Text(symbol, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }

            // Theme Mode
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.bodyLarge)
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = soundClick { AppSettings.setThemeMode(mode) },
                            label = { Text(label, maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- Section: Security & Privacy ---
            // --- Section: Security & Privacy ---
            Text(
                "Security & Privacy",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            // Biometric Lock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Column {
                        Text("App Biometric Lock", style = MaterialTheme.typography.bodyLarge)
                        Text("Require fingerprint, face or PIN to open app", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = { checked ->
                        if (checked && !BiometricAuthManager.isBiometricAvailable(context)) {
                            Toast.makeText(context, "No biometrics or screen lock set on device", Toast.LENGTH_LONG).show()
                        } else {
                            AppSettings.setBiometricLockEnabled(checked)
                        }
                    },
                )
            }

            // Privacy Masking
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Column {
                        Text("Privacy Mask Mode", style = MaterialTheme.typography.bodyLarge)
                        Text("Mask financial amounts on dashboard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = privacyMode,
                    onCheckedChange = { checked -> AppSettings.setPrivacyModeEnabled(checked) },
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- Section: SMS Auto-Tracking ---
            val smsTrackingEnabled by AppSettings.smsTrackingEnabled.collectAsStateWithLifecycle()
            val autoApproveSms by AppSettings.autoApproveSms.collectAsStateWithLifecycle()
            var scanDaysChoice by remember { mutableStateOf(30) }
            var isScanningSms by remember { mutableStateOf(false) }

            val historicalSmsLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                val granted = permissions[android.Manifest.permission.READ_SMS] == true ||
                              permissions[android.Manifest.permission.RECEIVE_SMS] == true
                if (granted) {
                    AppSettings.setSmsTrackingEnabled(true)
                    scope.launch {
                        isScanningSms = true
                        try {
                            val stats = com.moneymanagement.app.sms.SmsSyncManager.scanHistoricalSmsDetailed(context, repository, scanDaysChoice)
                            val total = stats.transactionsFound + stats.billsFound
                            val msg = if (total > 0) "Found $total new transactions from SMS!" else "No new transactions found in SMS."
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Scan error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        } finally {
                            isScanningSms = false
                        }
                    }
                } else {
                    Toast.makeText(context, "SMS permission denied", Toast.LENGTH_SHORT).show()
                }
            }

            val smsPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                val granted = permissions[android.Manifest.permission.READ_SMS] == true ||
                              permissions[android.Manifest.permission.RECEIVE_SMS] == true
                if (granted) {
                    AppSettings.setSmsTrackingEnabled(true)
                    Toast.makeText(context, "SMS Auto-Tracking enabled!", Toast.LENGTH_SHORT).show()
                } else {
                    AppSettings.setSmsTrackingEnabled(false)
                    Toast.makeText(context, "SMS permission denied", Toast.LENGTH_SHORT).show()
                }
            }

            val smsSummary = when {
                !entitlement.hasProAccess -> "Pro feature · Tap to configure"
                smsTrackingEnabled && autoApproveSms -> "On · Instant Auto-Add"
                smsTrackingEnabled -> "On · Review in SMS Inbox"
                else -> "Off · Tap to enable"
            }

            SettingsExpandableCard(
                title = "SMS Auto-Tracking",
                summary = smsSummary,
                icon = Icons.Filled.Sms,
                expanded = expandSmsSection,
                onToggle = { expandSmsSection = !expandSmsSection },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                        Column {
                            Text("Read Bank SMS", style = MaterialTheme.typography.bodyLarge)
                            Text("Automatically detect debit/credit SMS messages locally", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = smsTrackingEnabled && entitlement.hasProAccess,
                        onCheckedChange = { checked ->
                            if (checked && !entitlement.hasProAccess) {
                                onDismiss()
                                launchPaywall(ProFeatureHighlight.SMS_TRACKING)
                                return@Switch
                            }
                            if (checked) {
                                val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.RECEIVE_SMS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                                if (hasPermission) {
                                    AppSettings.setSmsTrackingEnabled(true)
                                } else {
                                    smsPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.RECEIVE_SMS,
                                            android.Manifest.permission.READ_SMS,
                                        )
                                    )
                                }
                            } else {
                                AppSettings.setSmsTrackingEnabled(false)
                            }
                        },
                    )
                }

                if (smsTrackingEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                            Column {
                                Text("Instant Auto-Add", style = MaterialTheme.typography.bodyLarge)
                                Text("Log transactions instantly without waiting for review", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = autoApproveSms,
                            onCheckedChange = { checked -> AppSettings.setAutoApproveSms(checked) },
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text("Scan Past SMS Messages", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Scan previous banking SMS stored on device to extract transactions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(7, 30, 60, 90).forEach { d ->
                            FilterChip(
                                selected = scanDaysChoice == d,
                                onClick = soundClick { scanDaysChoice = d },
                                label = { Text("${d}d", maxLines = 1, softWrap = false) },
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = soundClick {
                            if (!entitlement.hasProAccess) {
                                onDismiss()
                                launchPaywall(ProFeatureHighlight.SMS_TRACKING)
                                return@soundClick
                            }
                            val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                context, android.Manifest.permission.READ_SMS
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                scope.launch {
                                    isScanningSms = true
                                    try {
                                        val stats = com.moneymanagement.app.sms.SmsSyncManager.scanHistoricalSmsDetailed(context, repository, scanDaysChoice)
                                        val total = stats.transactionsFound + stats.billsFound
                                        val msg = if (total > 0) "Found $total new items from SMS!" else "No new transactions found in SMS."
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Scan error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isScanningSms = false
                                    }
                                }
                            } else {
                                historicalSmsLauncher.launch(
                                    arrayOf(
                                        android.Manifest.permission.READ_SMS,
                                        android.Manifest.permission.RECEIVE_SMS,
                                    )
                                )
                            }
                        },
                        enabled = !isScanningSms,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    ) {
                        if (isScanningSms) {
                            androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scanning SMS...", maxLines = 1, softWrap = false)
                        } else {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Past ${scanDaysChoice} Days", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // --- Section: Credit Card Alerts ---
            val ccAlertsEnabled by AppSettings.creditCardAlertsEnabled.collectAsStateWithLifecycle()
            val ccDeficitAlertsEnabled by AppSettings.ccDeficitAlertsEnabled.collectAsStateWithLifecycle()
            val ccUtilThreshold by AppSettings.ccUtilizationThreshold.collectAsStateWithLifecycle()

            val ccSummary = when {
                !entitlement.hasProAccess -> "Pro feature · Tap to configure"
                ccAlertsEnabled -> "On · Warn at $ccUtilThreshold% limit"
                else -> "Off · Tap to configure"
            }

            SettingsExpandableCard(
                title = "Credit Card Alerts & Health",
                summary = ccSummary,
                icon = Icons.Filled.CreditCard,
                expanded = expandCardAlertsSection,
                onToggle = { expandCardAlertsSection = !expandCardAlertsSection },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Credit Card Alerts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Due date, over-limit, & high utilization warnings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = ccAlertsEnabled && entitlement.hasProAccess,
                        onCheckedChange = { checked ->
                            if (checked && !entitlement.hasProAccess) {
                                onDismiss()
                                launchPaywall(ProFeatureHighlight.CREDIT_CARDS)
                            } else {
                                AppSettings.setCreditCardAlertsEnabled(checked)
                            }
                        },
                    )
                }

                if (ccAlertsEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 36.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bank Deficit Warning", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Warn when bank balance is lower than upcoming card bill", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = ccDeficitAlertsEnabled,
                            onCheckedChange = { AppSettings.setCcDeficitAlertsEnabled(it) },
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth().padding(start = 36.dp, top = 4.dp)) {
                        Text("Utilization Warning Threshold", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Alert when card balance exceeds this % of limit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(50, 70, 80).forEach { threshold ->
                                FilterChip(
                                    selected = ccUtilThreshold == threshold,
                                    onClick = soundClick { AppSettings.setCcUtilizationThreshold(threshold) },
                                    label = { Text("$threshold%", maxLines = 1, softWrap = false) },
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- Section: Manage ---
            Text(
                "Manage",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            if (onNavigateToAccounts != null) {
                FilledTonalButton(
                    onClick = soundClick {
                        onNavigateToAccounts.invoke()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text("Manage Accounts")
                }
            }

            FilledTonalButton(
                onClick = soundClick {
                    onNavigateToCategories?.invoke()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Filled.Category,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text("Manage Categories")
            }

            if (onNavigateToFramework != null) {
                FilledTonalButton(
                    onClick = soundClick {
                        onNavigateToFramework.invoke()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Filled.PieChart,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text("Budget Framework & Safe-to-Spend")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- Section: Data Backup & Portability ---
            SettingsExpandableCard(
                title = "Data & Backup",
                summary = "Backup JSON · Export & Import CSV",
                icon = Icons.Filled.Backup,
                expanded = expandBackupSection,
                onToggle = { expandBackupSection = !expandBackupSection },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = soundClick {
                            if (!entitlement.hasProAccess) {
                                onDismiss()
                                launchPaywall(ProFeatureHighlight.BACKUP_RESTORE)
                            } else {
                                val fileName = "money_manager_backup_${System.currentTimeMillis()}.json"
                                exportJsonLauncher.launch(fileName)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup JSON", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = soundClick {
                            if (!entitlement.hasProAccess) {
                                onDismiss()
                                launchPaywall(ProFeatureHighlight.BACKUP_RESTORE)
                            } else {
                                restoreJsonLauncher.launch(arrayOf("application/json", "*/*"))
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore JSON", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = soundClick {
                            val fileName = "transactions_${System.currentTimeMillis()}.csv"
                            exportCsvLauncher.launch(fileName)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export CSV", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = soundClick {
                            if (!entitlement.hasProAccess) {
                                onDismiss()
                                launchPaywall(ProFeatureHighlight.BACKUP_RESTORE)
                            } else {
                                showCsvGuideDialog = true
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import CSV", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // --- Section: Danger Zone (Reset App) ---
            SettingsExpandableCard(
                title = "Danger Zone",
                summary = "Reset app & erase all local data",
                icon = Icons.Filled.Warning,
                expanded = expandDangerSection,
                onToggle = { expandDangerSection = !expandDangerSection },
                accentColor = MaterialTheme.colorScheme.error,
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f),
            ) {
                Text(
                    "Permanently delete all transactions, accounts, categories, credit cards, emergency funds, and SMS history, restoring default settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = soundClick { showResetConfirmDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fully Reset All Data")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- Section: Help & Tutorials ---
            Text(
                "Help & Tutorials",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            ElevatedCard(
                shape = MaterialTheme.shapes.medium,
                colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                "App Tour & Feature Guide",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Explore SMS tracking, budgets & goals",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = soundClick {
                            onDismiss()
                            onNavigateToTutorial?.invoke()
                        },
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text("View")
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- Section: App Info & Updates ---
            Text(
                "About & Updates",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(IncomeGreen, CircleShape),
                        )
                        Text("Aura Money", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · Offline First",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = soundClick {
                            AppSettings.markReviewCompleted()
                            val hostActivity = context.findActivity()
                            InAppReviewManager.openPlayStore(hostActivity ?: context)
                        },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rate Us", maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = soundClick { onCheckForUpdates() },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update", maxLines = 1, softWrap = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
    }

    // Confirmation dialog before restoring backup
    pendingRestoreJson?.let { _ ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Restore Backup?") },
            text = { Text("Restoring a backup will replace your current accounts, categories, emergency funds, and transactions with the backup file data. Do you want to continue?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val content = pendingRestoreJson
                        pendingRestoreJson = null
                        if (content != null) {
                            scope.launch {
                                try {
                                    repository.restoreBackupJson(content)
                                    Toast.makeText(context, "Database restored successfully!", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Restore failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                ) {
                    Text("Restore", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // CSV Format & Guidance Dialog
    if (showCsvGuideDialog) {
        AlertDialog(
            onDismissRequest = { showCsvGuideDialog = false },
            icon = { Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Import CSV Format & Limits") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
                            Text(
                                text = "Max File Size: ${CsvHelper.MAX_FILE_SIZE_MB_DISPLAY} (~50,000 rows)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Text(
                        text = "Your CSV file should have the following headers:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Date,Type,Amount,Category,Account,ToAccount,Note",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("• Date: YYYY-MM-DD (e.g. 2026-08-18)", style = MaterialTheme.typography.bodySmall)
                        Text("• Type: expense, income, or transfer", style = MaterialTheme.typography.bodySmall)
                        Text("• Amount: Numbers only (e.g. 250.00)", style = MaterialTheme.typography.bodySmall)
                        Text("• Encoding: UTF-8 standard CSV", style = MaterialTheme.typography.bodySmall)
                    }

                    OutlinedButton(
                        onClick = soundClick {
                            downloadSampleCsvLauncher.launch("money_manager_sample.csv")
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Download Sample CSV Template")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = soundClick {
                        showCsvGuideDialog = false
                        importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*"))
                    }
                ) {
                    Text("Select CSV File")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCsvGuideDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // File Size Limit Exceeded Error Dialog
    fileSizeError?.let { errorMsg ->
        AlertDialog(
            onDismissRequest = { fileSizeError = null },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("File Size Limit Exceeded") },
            text = { Text(errorMsg) },
            confirmButton = {
                Button(onClick = { fileSizeError = null }) {
                    Text("Got It")
                }
            }
        )
    }

    // Pre-Import Summary & Confirmation Dialog
    pendingCsvPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { pendingCsvPreview = null },
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Confirm CSV Import") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Found ${preview.validRows.size} valid transactions to import:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "• Expense: ${preview.expenseCount} transactions ($currencySymbol ${formatMoney(preview.totalExpenseAmount, 2)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                "• Income: ${preview.incomeCount} transactions ($currencySymbol ${formatMoney(preview.totalIncomeAmount, 2)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            if (preview.transferCount > 0) {
                                Text(
                                    "• Transfers: ${preview.transferCount} transactions",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    if (preview.skippedRowsCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.padding(end = 6.dp))
                            Text(
                                text = "${preview.skippedRowsCount} rows skipped (missing date or amount)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = soundClick {
                        val rowsToImport = preview.validRows
                        pendingCsvPreview = null
                        scope.launch {
                            try {
                                val count = repository.importParsedTransactions(rowsToImport)
                                Toast.makeText(context, "Successfully imported $count transactions!", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Import failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("Confirm & Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCsvPreview = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // High-caution confirmation dialog before fully resetting all data
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            icon = {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = {
                Text(
                    "Reset All Data to Defaults?",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "CAUTION: This action cannot be undone!",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text("The following will be permanently erased:")
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text("• All transactions & transfer history", style = MaterialTheme.typography.bodySmall)
                            Text("• All accounts & balance configurations", style = MaterialTheme.typography.bodySmall)
                            Text("• All categories & custom budgets", style = MaterialTheme.typography.bodySmall)
                            Text("• All credit cards & upcoming bills", style = MaterialTheme.typography.bodySmall)
                            Text("• All emergency funds & savings goals", style = MaterialTheme.typography.bodySmall)
                            Text("• All pending & historical SMS records", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        "Fresh default Bank and Cash accounts will be created. We strongly recommend taking a JSON backup first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    onClick = soundClick {
                        showResetConfirmDialog = false
                        scope.launch {
                            try {
                                repository.resetAllData()
                                Toast.makeText(context, "All data has been reset to defaults!", Toast.LENGTH_LONG).show()
                                onDismiss()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Reset failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("Yes, Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsExpandableCard(
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = soundClick(onToggle))
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (accentColor == MaterialTheme.colorScheme.error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content,
                )
            }
        }
    }
}

