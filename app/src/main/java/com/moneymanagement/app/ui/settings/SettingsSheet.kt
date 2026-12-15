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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneymanagement.app.BuildConfig
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.billing.UnlockedPlanType
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.backup.CsvHelper
import com.moneymanagement.app.review.InAppReviewManager
import com.moneymanagement.app.security.BiometricAuthManager
import com.moneymanagement.app.settings.AppLanguage
import com.moneymanagement.app.settings.AppLinks
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.ExitBehavior
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.CelebrationPayload
import com.moneymanagement.app.ui.common.ClickSound
import com.moneymanagement.app.ui.common.EditSheet
import com.moneymanagement.app.ui.common.FeedbackSurveyDialog
import com.moneymanagement.app.ui.common.MilestoneCelebrationSheet
import com.moneymanagement.app.ui.common.ProgressStage
import com.moneymanagement.app.ui.common.ShareAppDialog
import com.moneymanagement.app.ui.common.StageStatus
import com.moneymanagement.app.ui.common.StagedProgressDialog
import com.moneymanagement.app.ui.common.WhatsNewDialog
import com.moneymanagement.app.ui.common.findActivity
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.ProChipBadge
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.buildPlanPriceSummary
import com.moneymanagement.app.ui.theme.AmberWarning
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsCategoryFilter(val labelRes: Int) {
    ALL(R.string.settings_tab_all),
    GENERAL(R.string.settings_tab_general),
    AUTOMATION(R.string.settings_tab_automation),
    DATA_SECURITY(R.string.settings_tab_data),
    ABOUT(R.string.settings_tab_about),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    repository: MoneyRepository,
    onDismiss: () -> Unit,
    onNavigateToAccounts: (() -> Unit)? = null,
    onNavigateToCards: (() -> Unit)? = null,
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
    val appLanguage by AppSettings.appLanguage.collectAsStateWithLifecycle()
    val biometricEnabled by AppSettings.biometricLockEnabled.collectAsStateWithLifecycle()
    val privacyMode by AppSettings.privacyModeEnabled.collectAsStateWithLifecycle()
    val subtractCreditCard by AppSettings.subtractCreditCardOnDashboard.collectAsStateWithLifecycle()
    val exitBehavior by AppSettings.exitBehavior.collectAsStateWithLifecycle()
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
    var showShareDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var settingsSearchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SettingsCategoryFilter.ALL) }
    var restoreStageIndex by remember { mutableIntStateOf(-1) }
    var celebrationPayload by remember { mutableStateOf<CelebrationPayload?>(null) }
    val reduceMotion = LocalReducedMotion.current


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
                    Toast.makeText(context, context.getString(R.string.settings_csv_exported), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, context.getString(R.string.settings_export_failed, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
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
                    Toast.makeText(context, context.getString(R.string.settings_sample_csv_saved), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, context.getString(R.string.settings_sample_csv_failed, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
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
                    Toast.makeText(context, context.getString(R.string.settings_backup_exported), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, context.getString(R.string.settings_backup_failed, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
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
                        fileSizeError = context.getString(R.string.settings_file_size_error, sizeMb, CsvHelper.MAX_FILE_SIZE_MB_DISPLAY)
                        return@launch
                    }

                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    }

                    val preview = CsvHelper.generateImportPreview(content)
                    if (preview.validRows.isEmpty()) {
                        Toast.makeText(context, context.getString(R.string.settings_csv_no_valid_rows), Toast.LENGTH_LONG).show()
                    } else {
                        pendingCsvPreview = preview
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, context.getString(R.string.settings_csv_import_failed, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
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
                    Toast.makeText(context, context.getString(R.string.settings_backup_read_error, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
                }
            }
        }
    }


    EditSheet(onDismiss = onDismiss) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            // --- Aura Pro & Trial Status Card ---
            val proCardBg = MaterialTheme.colorScheme.primaryContainer
                .copy(alpha = 0.55f)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = proCardBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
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
                                stringResource(R.string.settings_pro_lifetime_title) to
                                    stringResource(R.string.settings_pro_lifetime_subtitle)
                            UnlockedPlanType.ANNUAL ->
                                stringResource(R.string.settings_pro_annual_title) to
                                    stringResource(R.string.settings_pro_annual_subtitle)
                        }
                        is EntitlementStatus.TrialActive ->
                            pluralStringResource(R.plurals.settings_trial_days_left_title, s.daysLeft, s.daysLeft) to
                                (priceSummary?.let {
                                    stringResource(R.string.settings_trial_subtitle_with_price, it.asString())
                                } ?: stringResource(R.string.settings_trial_subtitle_base))
                        is EntitlementStatus.FreeTier ->
                            stringResource(R.string.settings_free_title) to if (priceSummary != null) {
                                stringResource(R.string.settings_free_subtitle_with_price, priceSummary.asString())
                            } else {
                                stringResource(R.string.settings_free_subtitle_default)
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
                                            text = lifetimePrice?.let { stringResource(R.string.settings_upgrade_price, it) }
                                                ?: stringResource(R.string.settings_upgrade_lifetime),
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
                                        Text(stringResource(R.string.settings_manage_plan), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            } else if (s.isAnnualStillRenewing) {
                                OutlinedButton(
                                    onClick = soundClick { EntitlementManager.openPlaySubscriptionsManagement(context) },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.settings_cancel_old_annual), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                    val entryLabel = annualOffer?.formattedPrice?.let { stringResource(R.string.settings_pro_from_price, it) }
                                        ?: lifetimeOffer?.formattedPrice?.let { stringResource(R.string.settings_unlock_pro_price, it) }
                                        ?: stringResource(R.string.settings_view_pro_plans)
                                    Text(entryLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(
                                    onClick = soundClick { EntitlementManager.restorePurchases() },
                                ) {
                                    Text(stringResource(R.string.settings_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // --- Section: Preferences ---
            // Choice Overload: quick search & category filter tabs for 18+ settings
            OutlinedTextField(
                value = settingsSearchQuery,
                onValueChange = { settingsSearchQuery = it },
                placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (settingsSearchQuery.isNotEmpty()) {
                        IconButton(onClick = soundClick { settingsSearchQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.common_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsCategoryFilter.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedCategory == tab,
                        onClick = soundClick { selectedCategory = tab },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }

            val q = settingsSearchQuery.trim().lowercase()
            val matchesQuery: (List<String>) -> Boolean = { keywords ->
                q.isEmpty() || keywords.any { it.lowercase().contains(q) }
            }
            val showPreferencesSection = (selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == SettingsCategoryFilter.GENERAL) &&
                matchesQuery(
                    listOf(
                        "sound", "click", "currency", "symbol", "language", "theme", "dark", "light", "exit", "back",
                        stringResource(R.string.settings_section_preferences),
                        stringResource(R.string.settings_sound_title),
                        stringResource(R.string.settings_currency_symbol),
                        stringResource(R.string.settings_app_language),
                        stringResource(R.string.settings_theme_mode),
                        stringResource(R.string.settings_exit_behavior_title),
                    )
                )
            val showSecuritySection = (selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == SettingsCategoryFilter.DATA_SECURITY) &&
                matchesQuery(
                    listOf(
                        "biometric", "fingerprint", "lock", "privacy", "mask", "credit card", "debt", "offline", "security",
                        stringResource(R.string.settings_section_security),
                        stringResource(R.string.settings_biometric_title),
                        stringResource(R.string.settings_privacy_title),
                        stringResource(R.string.settings_subtract_cc_title),
                        stringResource(R.string.settings_privacy_promise_title),
                    )
                )
            val showAutomationSection = (selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == SettingsCategoryFilter.AUTOMATION) &&
                matchesQuery(
                    listOf(
                        "sms", "upi", "bank", "auto", "scan", "reminder", "payment", "credit", "card", "alert", "utilization", "threshold",
                        stringResource(R.string.settings_sms_title),
                        stringResource(R.string.settings_payment_reminders_title),
                        stringResource(R.string.settings_cc_alerts_card_title),
                    )
                )
            val showManageSection = (selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == SettingsCategoryFilter.GENERAL) &&
                matchesQuery(
                    listOf(
                        "manage", "account", "card", "category", "categories", "framework", "budget", "safe",
                        stringResource(R.string.settings_section_manage),
                        stringResource(R.string.settings_manage_accounts),
                        stringResource(R.string.settings_manage_cards),
                        stringResource(R.string.settings_manage_categories),
                        stringResource(R.string.settings_manage_framework),
                    )
                )
            val showBackupSection = (selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == SettingsCategoryFilter.DATA_SECURITY) &&
                matchesQuery(
                    listOf(
                        "backup", "restore", "json", "csv", "export", "import", "reset", "danger", "erase", "data",
                        stringResource(R.string.settings_backup_card_title),
                        stringResource(R.string.settings_danger_title),
                    )
                )
            val showHelpSection = (selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == SettingsCategoryFilter.ABOUT) &&
                matchesQuery(
                    listOf(
                        "help", "tour", "tutorial", "walkthrough", "feedback", "community", "reddit",
                        stringResource(R.string.settings_section_help),
                        stringResource(R.string.settings_tour_title),
                    )
                )
            val showAboutSection = (selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == SettingsCategoryFilter.ABOUT) &&
                matchesQuery(
                    listOf(
                        "about", "version", "share", "rate", "update", "what's new", "changelog",
                        stringResource(R.string.settings_section_about),
                        stringResource(R.string.settings_share_app_btn),
                        stringResource(R.string.settings_whats_new_btn),
                    )
                )

            if (q.isNotEmpty() && !showPreferencesSection && !showSecuritySection && !showAutomationSection &&
                !showManageSection && !showBackupSection && !showHelpSection && !showAboutSection
            ) {
                Text(
                    text = stringResource(R.string.settings_search_empty, settingsSearchQuery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }

            if (showPreferencesSection) {
            Text(
                stringResource(R.string.settings_section_preferences),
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
                        Text(stringResource(R.string.settings_sound_title), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.settings_sound_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text(stringResource(R.string.settings_currency_symbol), style = MaterialTheme.typography.bodyLarge)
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

            // App Language
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Column {
                        Text(stringResource(R.string.settings_app_language), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.settings_app_language_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val selectedLang = AppLanguage.fromTag(appLanguage)
                    AppLanguage.entries.forEach { language ->
                        FilterChip(
                            selected = selectedLang == language,
                            onClick = soundClick { LocaleHelper.selectLanguage(context, language.tag) },
                            label = { Text(language.nativeLabel, maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }

            // Theme Mode
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Text(stringResource(R.string.settings_theme_mode), style = MaterialTheme.typography.bodyLarge)
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        "system" to R.string.settings_theme_system,
                        "light" to R.string.settings_theme_light,
                        "dark" to R.string.settings_theme_dark,
                    ).forEach { (mode, labelRes) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = soundClick { AppSettings.setThemeMode(mode) },
                            label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }

            // Back Button Exit Behavior
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Column {
                        Text(stringResource(R.string.settings_exit_behavior_title), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.settings_exit_behavior_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        ExitBehavior.CONFIRM_DIALOG to R.string.settings_exit_confirm,
                        ExitBehavior.DOUBLE_BACK to R.string.settings_exit_double,
                        ExitBehavior.INSTANT_EXIT to R.string.settings_exit_instant,
                    ).forEach { (mode, labelRes) ->
                        FilterChip(
                            selected = exitBehavior == mode,
                            onClick = soundClick { AppSettings.setExitBehavior(mode) },
                            label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            // --- Section: Security & Privacy ---
            if (showSecuritySection) {
            Text(
                stringResource(R.string.settings_section_security),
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
                        Text(stringResource(R.string.settings_biometric_title), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.settings_biometric_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = { checked ->
                        if (checked && !BiometricAuthManager.isBiometricAvailable(context)) {
                            Toast.makeText(context, context.getString(R.string.settings_biometric_unavailable), Toast.LENGTH_LONG).show()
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
                        Text(stringResource(R.string.settings_privacy_title), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.settings_privacy_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = privacyMode,
                    onCheckedChange = { checked -> AppSettings.setPrivacyModeEnabled(checked) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    Column {
                        Text(stringResource(R.string.settings_subtract_cc_title), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.settings_subtract_cc_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = subtractCreditCard,
                    onCheckedChange = { checked -> AppSettings.setSubtractCreditCardOnDashboard(checked) },
                )
            }

            // Offline Privacy & Data Security Guarantee Card
            val privacyCardBg = IncomeGreen
                .copy(alpha = 0.12f)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            Surface(
                onClick = soundClick { showPrivacySheet = true },
                shape = MaterialTheme.shapes.medium,
                color = privacyCardBg,
                border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = IncomeGreen,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_privacy_promise_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_promise_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_view_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            // --- Section: SMS Auto-Tracking ---
            if (showAutomationSection) {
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
                            val msg = if (total > 0) {
                                context.resources.getQuantityString(R.plurals.settings_sms_found_toast, total, total)
                            } else {
                                context.getString(R.string.settings_sms_none_found)
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, context.getString(R.string.sms_scan_error, e.localizedMessage ?: ""), Toast.LENGTH_SHORT).show()
                        } finally {
                            isScanningSms = false
                        }
                    }
                } else {
                    Toast.makeText(context, context.getString(R.string.settings_sms_permission_denied), Toast.LENGTH_SHORT).show()
                }
            }

            val smsPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                val hasReceive = permissions[android.Manifest.permission.RECEIVE_SMS] == true
                val hasRead = permissions[android.Manifest.permission.READ_SMS] == true
                if (hasReceive || hasRead) {
                    AppSettings.setSmsTrackingEnabled(true)
                    Toast.makeText(context, context.getString(R.string.settings_sms_enabled_toast), Toast.LENGTH_SHORT).show()
                    if (hasRead && entitlement.hasProAccess) {
                        scope.launch {
                            isScanningSms = true
                            try {
                                val stats = com.moneymanagement.app.sms.SmsSyncManager.scanHistoricalSmsDetailed(context, repository, days = 7)
                                val total = stats.transactionsFound + stats.billsFound
                                if (total > 0) {
                                    Toast.makeText(
                                        context,
                                        context.resources.getQuantityString(R.plurals.settings_sms_found_toast, total, total),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            } catch (_: Exception) {
                            } finally {
                                isScanningSms = false
                            }
                        }
                    }
                } else {
                    AppSettings.setSmsTrackingEnabled(false)
                    Toast.makeText(context, context.getString(R.string.settings_sms_permission_denied), Toast.LENGTH_SHORT).show()
                }
            }

            val smsSummary = when {
                !entitlement.hasProAccess -> stringResource(R.string.settings_pro_feature_summary)
                smsTrackingEnabled && autoApproveSms -> stringResource(R.string.settings_sms_summary_instant)
                smsTrackingEnabled -> stringResource(R.string.settings_sms_summary_review)
                else -> stringResource(R.string.settings_sms_summary_off)
            }

            SettingsExpandableCard(
                title = stringResource(R.string.settings_sms_title),
                summary = smsSummary,
                icon = Icons.Filled.Sms,
                expanded = expandSmsSection && entitlement.hasProAccess,
                showProBadge = !entitlement.hasProAccess,
                onToggle = {
                    if (!entitlement.hasProAccess) {
                        onDismiss()
                        launchPaywall(ProFeatureHighlight.SMS_TRACKING)
                    } else {
                        expandSmsSection = !expandSmsSection
                    }
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                        Column {
                            Text(stringResource(R.string.settings_sms_read_title), style = MaterialTheme.typography.bodyLarge)
                            Text(stringResource(R.string.settings_sms_read_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                val hasReceive = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.RECEIVE_SMS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val hasRead = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.READ_SMS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                                if (hasReceive && hasRead) {
                                    AppSettings.setSmsTrackingEnabled(true)
                                    scope.launch {
                                        isScanningSms = true
                                        try {
                                            val stats = com.moneymanagement.app.sms.SmsSyncManager.scanHistoricalSmsDetailed(context, repository, days = 7)
                                            val total = stats.transactionsFound + stats.billsFound
                                            if (total > 0) {
                                                Toast.makeText(
                                                    context,
                                                    context.resources.getQuantityString(R.plurals.settings_sms_found_toast, total, total),
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            }
                                        } catch (_: Exception) {
                                        } finally {
                                            isScanningSms = false
                                        }
                                    }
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

                if (smsTrackingEnabled && entitlement.hasProAccess) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                            Column {
                                Text(stringResource(R.string.settings_sms_instant_title), style = MaterialTheme.typography.bodyLarge)
                                Text(stringResource(R.string.settings_sms_instant_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = autoApproveSms,
                            onCheckedChange = { checked -> AppSettings.setAutoApproveSms(checked) },
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(stringResource(R.string.settings_sms_scan_past_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.settings_sms_scan_past_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(7, 30, 60, 90).forEach { d ->
                            FilterChip(
                                selected = scanDaysChoice == d,
                                onClick = soundClick { scanDaysChoice = d },
                                label = { Text(stringResource(R.string.settings_days_chip, d), maxLines = 1, softWrap = false) },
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
                                        val msg = if (total > 0) {
                                            context.resources.getQuantityString(R.plurals.settings_sms_found_items_toast, total, total)
                                        } else {
                                            context.getString(R.string.settings_sms_none_found)
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, context.getString(R.string.sms_scan_error, e.localizedMessage ?: ""), Toast.LENGTH_SHORT).show()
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
                            Text(stringResource(R.string.settings_scanning_sms), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        } else {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_scan_past_days, scanDaysChoice), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // --- Section: Payment Reminders ---
            val paymentRemindersEnabled by AppSettings.paymentRemindersEnabled.collectAsStateWithLifecycle()
            Surface(
                onClick = soundClick {
                    if (!entitlement.hasProAccess) {
                        onDismiss()
                        launchPaywall(ProFeatureHighlight.RECURRING)
                    }
                },
                enabled = !entitlement.hasProAccess,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                tonalElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    stringResource(R.string.settings_payment_reminders_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (!entitlement.hasProAccess) {
                                    ProChipBadge()
                                }
                            }
                            Text(
                                stringResource(
                                    if (entitlement.hasProAccess) {
                                        R.string.settings_payment_reminders_subtitle
                                    } else {
                                        R.string.settings_pro_feature_summary
                                    }
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = paymentRemindersEnabled && entitlement.hasProAccess,
                        onCheckedChange = { checked ->
                            if (checked && !entitlement.hasProAccess) {
                                onDismiss()
                                launchPaywall(ProFeatureHighlight.RECURRING)
                            } else {
                                AppSettings.setPaymentRemindersEnabled(checked)
                            }
                        },
                    )
                }
            }

            // --- Section: Credit Card Alerts ---
            val ccAlertsEnabled by AppSettings.creditCardAlertsEnabled.collectAsStateWithLifecycle()
            val ccDeficitAlertsEnabled by AppSettings.ccDeficitAlertsEnabled.collectAsStateWithLifecycle()
            val ccUtilThreshold by AppSettings.ccUtilizationThreshold.collectAsStateWithLifecycle()

            val ccSummary = when {
                !entitlement.hasProAccess -> stringResource(R.string.settings_pro_feature_summary)
                ccAlertsEnabled -> stringResource(R.string.settings_cc_summary_on, ccUtilThreshold)
                else -> stringResource(R.string.settings_cc_summary_off)
            }

            SettingsExpandableCard(
                title = stringResource(R.string.settings_cc_alerts_card_title),
                summary = ccSummary,
                icon = Icons.Filled.CreditCard,
                expanded = expandCardAlertsSection && entitlement.hasProAccess,
                showProBadge = !entitlement.hasProAccess,
                onToggle = {
                    if (!entitlement.hasProAccess) {
                        onDismiss()
                        launchPaywall(ProFeatureHighlight.CREDIT_CARDS)
                    } else {
                        expandCardAlertsSection = !expandCardAlertsSection
                    }
                },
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
                            Text(stringResource(R.string.settings_cc_alerts_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.settings_cc_alerts_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                if (ccAlertsEnabled && entitlement.hasProAccess) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 36.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_cc_deficit_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(stringResource(R.string.settings_cc_deficit_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = ccDeficitAlertsEnabled,
                            onCheckedChange = { AppSettings.setCcDeficitAlertsEnabled(it) },
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth().padding(start = 36.dp, top = 4.dp)) {
                        Text(stringResource(R.string.settings_cc_util_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.settings_cc_util_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(30, 50, 70, 80, 90).forEach { threshold ->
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
            }

            // --- Section: Manage ---
            if (showManageSection) {
            Text(
                stringResource(R.string.settings_section_manage),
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
                    Text(stringResource(R.string.settings_manage_accounts))
                }
            }

            if (onNavigateToCards != null) {
                FilledTonalButton(
                    onClick = soundClick {
                        onNavigateToCards.invoke()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Filled.CreditCard,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(stringResource(R.string.settings_manage_cards))
                    if (!entitlement.hasProAccess) {
                        Spacer(modifier = Modifier.width(8.dp))
                        ProChipBadge()
                    }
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
                Text(stringResource(R.string.settings_manage_categories))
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
                    Text(stringResource(R.string.settings_manage_framework))
                    if (!entitlement.hasProAccess) {
                        Spacer(modifier = Modifier.width(8.dp))
                        ProChipBadge()
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            // --- Section: Data Backup & Portability ---
            if (showBackupSection) {
            SettingsExpandableCard(
                title = stringResource(R.string.settings_backup_card_title),
                summary = stringResource(R.string.settings_backup_card_summary),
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
                        Text(stringResource(R.string.settings_backup_json), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        Text(stringResource(R.string.settings_restore_json), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        Text(stringResource(R.string.settings_export_csv), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        Text(stringResource(R.string.settings_import_csv), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // --- Section: Danger Zone (Reset App) ---
            SettingsExpandableCard(
                title = stringResource(R.string.settings_danger_title),
                summary = stringResource(R.string.settings_danger_summary),
                icon = Icons.Filled.Warning,
                expanded = expandDangerSection,
                onToggle = { expandDangerSection = !expandDangerSection },
                accentColor = MaterialTheme.colorScheme.error,
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f),
            ) {
                Text(
                    stringResource(R.string.settings_danger_desc),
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
                    Text(stringResource(R.string.settings_reset_all_btn))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            // --- Section: Help & Tutorials ---
            if (showHelpSection) {
            Text(
                stringResource(R.string.settings_section_help),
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.settings_tour_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                stringResource(R.string.settings_tour_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = soundClick {
                                AppSettings.resetWalkthroughForReplay()
                                onDismiss()
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.settings_guided_tour_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = soundClick {
                                onDismiss()
                                onNavigateToTutorial?.invoke()
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.settings_overview_slides_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = soundClick { showFeedbackDialog = true },
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Feedback, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_feedback_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = soundClick { InAppReviewManager.openExternalUrl(context, AppLinks.COMMUNITY_REDDIT_URL) },
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_community_btn), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            // --- Section: App Info & Updates ---
            if (showAboutSection) {
            Text(
                stringResource(R.string.settings_section_about),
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
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        stringResource(R.string.settings_version_line, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = soundClick { showShareDialog = true },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_share_app_btn), fontWeight = FontWeight.Bold)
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
                        Text(stringResource(R.string.settings_rate_us), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        Text(stringResource(R.string.settings_update), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = soundClick { showWhatsNewDialog = true },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.NewReleases,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_whats_new_btn))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            }
    }

    // Staged integrity verification dialog while restoring JSON backup (Labor Illusion)
    if (restoreStageIndex >= 0) {
        val stageLabels = listOf(
            stringResource(R.string.settings_restore_stage1),
            stringResource(R.string.settings_restore_stage2),
            stringResource(R.string.settings_restore_stage3),
        )
        val stages = stageLabels.mapIndexed { idx, label ->
            ProgressStage(
                label = label,
                status = when {
                    idx < restoreStageIndex -> StageStatus.DONE
                    idx == restoreStageIndex -> StageStatus.ACTIVE
                    else -> StageStatus.PENDING
                },
            )
        }
        StagedProgressDialog(
            title = stringResource(R.string.settings_restore_progress_title),
            stages = stages,
        )
    }

    // Confirmation dialog before restoring backup
    pendingRestoreJson?.let { _ ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text(stringResource(R.string.settings_restore_dialog_title)) },
            text = { Text(stringResource(R.string.settings_restore_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val content = pendingRestoreJson
                        pendingRestoreJson = null
                        if (content != null) {
                            scope.launch {
                                try {
                                    restoreStageIndex = 0
                                    if (!reduceMotion) delay(320L)
                                    restoreStageIndex = 1
                                    if (!reduceMotion) delay(320L)
                                    restoreStageIndex = 2
                                    val hasSmsPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                        context, android.Manifest.permission.RECEIVE_SMS
                                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
                                        androidx.core.content.ContextCompat.checkSelfPermission(
                                            context, android.Manifest.permission.READ_SMS
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                    repository.restoreBackupJson(content, hasSmsPermission = hasSmsPermission)
                                    if (!reduceMotion) delay(240L)
                                    restoreStageIndex = -1
                                    celebrationPayload = CelebrationPayload(
                                        title = context.getString(R.string.settings_restore_peak_title),
                                        subtitle = context.getString(R.string.settings_restore_peak_sub),
                                        primaryCtaLabel = context.getString(R.string.action_done),
                                    )
                                } catch (e: Exception) {
                                    restoreStageIndex = -1
                                    Toast.makeText(context, context.getString(R.string.settings_restore_failed, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_restore), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // CSV Format & Guidance Dialog
    if (showCsvGuideDialog) {
        AlertDialog(
            onDismissRequest = { showCsvGuideDialog = false },
            icon = { Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.settings_csv_guide_title)) },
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
                                text = stringResource(R.string.settings_csv_max_size, CsvHelper.MAX_FILE_SIZE_MB_DISPLAY),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_csv_headers_intro),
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
                        Text(stringResource(R.string.settings_csv_bullet_date), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.settings_csv_bullet_type), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.settings_csv_bullet_amount), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.settings_csv_bullet_encoding), style = MaterialTheme.typography.bodySmall)
                    }

                    OutlinedButton(
                        onClick = soundClick {
                            downloadSampleCsvLauncher.launch("money_manager_sample.csv")
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text(stringResource(R.string.settings_csv_sample_btn))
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
                    Text(stringResource(R.string.settings_csv_select_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCsvGuideDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // File Size Limit Exceeded Error Dialog
    fileSizeError?.let { errorMsg ->
        AlertDialog(
            onDismissRequest = { fileSizeError = null },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.settings_file_size_dialog_title)) },
            text = { Text(errorMsg) },
            confirmButton = {
                Button(onClick = { fileSizeError = null }) {
                    Text(stringResource(R.string.action_got_it))
                }
            }
        )
    }

    // Pre-Import Summary & Confirmation Dialog
    pendingCsvPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { pendingCsvPreview = null },
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.settings_csv_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings_csv_found_rows, preview.validRows.size),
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
                                stringResource(
                                    R.string.settings_csv_expense_summary,
                                    preview.expenseCount,
                                    currencySymbol,
                                    formatMoney(preview.totalExpenseAmount, 2),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                stringResource(
                                    R.string.settings_csv_income_summary,
                                    preview.incomeCount,
                                    currencySymbol,
                                    formatMoney(preview.totalIncomeAmount, 2),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            if (preview.transferCount > 0) {
                                Text(
                                    stringResource(R.string.settings_csv_transfer_summary, preview.transferCount),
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
                                text = stringResource(R.string.settings_csv_skipped_rows, preview.skippedRowsCount),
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
                                celebrationPayload = CelebrationPayload(
                                    title = context.getString(R.string.settings_csv_peak_title),
                                    subtitle = context.getString(R.string.settings_csv_peak_sub, count),
                                    primaryCtaLabel = context.getString(R.string.action_done),
                                )
                            } catch (e: Exception) {
                                Toast.makeText(context, context.getString(R.string.settings_csv_import_error, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_csv_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCsvPreview = null }) {
                    Text(stringResource(R.string.action_cancel))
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
                    stringResource(R.string.settings_reset_dialog_title),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.settings_reset_caution),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(stringResource(R.string.settings_reset_erased_intro))
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(stringResource(R.string.settings_reset_bullet_txns), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.settings_reset_bullet_accounts), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.settings_reset_bullet_categories), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.settings_reset_bullet_cards), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.settings_reset_bullet_goals), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.settings_reset_bullet_sms), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        stringResource(R.string.settings_reset_note),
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
                                Toast.makeText(context, context.getString(R.string.settings_reset_success), Toast.LENGTH_LONG).show()
                                onDismiss()
                            } catch (e: Exception) {
                                Toast.makeText(context, context.getString(R.string.settings_reset_failed, e.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_reset_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showShareDialog) {
        ShareAppDialog(onDismiss = { showShareDialog = false })
    }

    if (showFeedbackDialog) {
        FeedbackSurveyDialog(onDismiss = { showFeedbackDialog = false })
    }

    if (showPrivacySheet) {
        PrivacyPromiseSheet(onDismiss = { showPrivacySheet = false })
    }

    if (showWhatsNewDialog) {
        WhatsNewDialog(
            onTakeTour = {
                showWhatsNewDialog = false
                AppSettings.resetWalkthroughForReplay()
                onDismiss()
            },
            onDismiss = { showWhatsNewDialog = false },
        )
    }

    celebrationPayload?.let { payload ->
        MilestoneCelebrationSheet(
            payload = payload,
            onDismiss = { celebrationPayload = null },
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
    showProBadge: Boolean = false,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (accentColor == MaterialTheme.colorScheme.error) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (showProBadge) {
                            ProChipBadge()
                        }
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) {
                        stringResource(R.string.settings_collapse_cd, title)
                    } else {
                        stringResource(R.string.settings_expand_cd, title)
                    },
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

