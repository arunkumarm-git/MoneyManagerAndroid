package com.moneymanagement.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.notifications.NotificationHelper
import com.moneymanagement.app.security.BiometricAuthManager
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.sms.SmsSyncManager
import com.moneymanagement.app.ui.nav.AppRoot
import com.moneymanagement.app.ui.security.AppLockScreen
import com.moneymanagement.app.ui.theme.MoneyManagerTheme
import com.moneymanagement.app.update.InAppUpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op either way */ }

    private lateinit var inAppUpdateManager: InAppUpdateManager

    private val updateResultLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode != RESULT_OK) {
                // Update flow cancelled or failed by user
            }
        }

    private var isUnlocked by mutableStateOf(false)
    private var pendingRoute by mutableStateOf<String?>(null)
    private var pendingOpenPaywall by mutableStateOf(false)
    private var lastForegroundSmsSyncAtMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.syncFromSystemIfChanged(this)
        if (savedInstanceState?.getBoolean(STATE_IS_UNLOCKED, false) == true) {
            isUnlocked = true
        }
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleIntentExtras(intent)
        val repository = (application as MoneyManagerApplication).repository

        AppSettings.recordSession()

        inAppUpdateManager = InAppUpdateManager(this)
        inAppUpdateManager.registerListener()

        if (!AppSettings.biometricLockEnabled.value || isUnlocked) {
            isUnlocked = true
            inAppUpdateManager.checkForUpdate(updateResultLauncher)
        } else {
            promptBiometric()
        }

        setContent {
            val themeMode by AppSettings.themeMode.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemDark
            }
            val desiredNightMode = when (themeMode) {
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            SideEffect {
                if (AppCompatDelegate.getDefaultNightMode() != desiredNightMode) {
                    AppCompatDelegate.setDefaultNightMode(desiredNightMode)
                }
            }
            val view = LocalView.current
            val biometricEnabled by AppSettings.biometricLockEnabled.collectAsStateWithLifecycle()
            val isUpdateDownloaded by inAppUpdateManager.isUpdateDownloaded.collectAsStateWithLifecycle()

            SideEffect {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
            MoneyManagerTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (biometricEnabled && !isUnlocked) {
                            AppLockScreen(onUnlockClick = { promptBiometric() })
                        } else {
                            AppRoot(
                                repository = repository,
                                initialRoute = pendingRoute,
                                openPaywallSignal = pendingOpenPaywall,
                                onPaywallSignalConsumed = { pendingOpenPaywall = false },
                                onCheckForUpdates = {
                                    inAppUpdateManager.checkForUpdate(updateResultLauncher, isUserInitiated = true)
                                },
                            )
                        }

                        if (isUpdateDownloaded) {
                            UpdateDownloadedBanner(
                                onRestartClick = { inAppUpdateManager.completeUpdate() },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        LocaleHelper.syncFromSystemIfChanged(this)
        val repository = (application as MoneyManagerApplication).repository
        EntitlementManager.onAppForegrounded(repository)
        runForegroundSmsCatchUpIfEligible(repository)
        if (::inAppUpdateManager.isInitialized) {
            inAppUpdateManager.checkAndResumeIfDownloaded()
        }
    }

    private fun runForegroundSmsCatchUpIfEligible(repository: MoneyRepository) {
        if (!AppSettings.smsTrackingEnabled.value || !EntitlementManager.hasProAccess) return
        val hasReadSms = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_SMS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasReadSms) return

        val now = System.currentTimeMillis()
        if (now - lastForegroundSmsSyncAtMs < 60_000L) return
        lastForegroundSmsSyncAtMs = now

        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                SmsSyncManager.scanHistoricalSmsDetailed(applicationContext, repository, days = 7)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_IS_UNLOCKED, isUnlocked)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::inAppUpdateManager.isInitialized) {
            inAppUpdateManager.unregisterListener()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentExtras(intent)
    }

    private fun handleIntentExtras(intent: android.content.Intent?) {
        intent?.getStringExtra("navigate_to")?.let { pendingRoute = it }
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_PAYWALL, false) == true) {
            pendingOpenPaywall = true
        }
    }

    private fun promptBiometric() {
        if (!BiometricAuthManager.isBiometricAvailable(this)) {
            isUnlocked = true
            inAppUpdateManager.checkForUpdate(updateResultLauncher)
            return
        }
        BiometricAuthManager.authenticate(
            activity = this,
            title = getString(R.string.biometric_unlock_title),
            subtitle = getString(R.string.biometric_unlock_subtitle),
            onSuccess = {
                isUnlocked = true
                inAppUpdateManager.checkForUpdate(updateResultLauncher)
            },
            onError = { /* Keep locked */ },
        )
    }

    companion object {
        private const val STATE_IS_UNLOCKED = "state_is_unlocked"
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun UpdateDownloadedBanner(
    onRestartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(end = 12.dp),
                )
                Column {
                    Text(
                        stringResource(R.string.update_ready_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        stringResource(R.string.update_ready_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
            Button(
                onClick = onRestartClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(stringResource(R.string.action_restart))
            }
        }
    }
}
