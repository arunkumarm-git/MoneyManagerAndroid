package com.moneymanagement.app.ui.nav

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.billing.EntitlementStatus
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.ExitBehavior
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.accounts.AccountsScreen
import com.moneymanagement.app.ui.cards.CreditCardsScreen
import com.moneymanagement.app.ui.categories.CategoriesScreen
import com.moneymanagement.app.ui.common.DASHBOARD_WALKTHROUGH_STEPS
import com.moneymanagement.app.ui.common.InteractiveWalkthroughOverlay
import com.moneymanagement.app.ui.common.LocalWalkthroughRegistry
import com.moneymanagement.app.ui.common.WalkthroughTargetId
import com.moneymanagement.app.ui.common.WalkthroughTargetRegistry
import com.moneymanagement.app.ui.common.WhatsNewDialog
import com.moneymanagement.app.ui.common.findActivity
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.common.walkthroughTarget
import com.moneymanagement.app.ui.dashboard.DashboardScreen
import com.moneymanagement.app.ui.debts.DebtPayoffScreen
import com.moneymanagement.app.ui.emergency.EmergencyFundScreen
import com.moneymanagement.app.ui.framework.FrameworkPlannerScreen
import com.moneymanagement.app.ui.goals.SavingsGoalsScreen
import com.moneymanagement.app.ui.onboarding.OnboardingScreen
import com.moneymanagement.app.ui.pro.LocalPaywallLauncher
import com.moneymanagement.app.ui.pro.PaywallBottomSheet
import com.moneymanagement.app.ui.pro.ProFeatureHighlight
import com.moneymanagement.app.ui.pro.TrialEndedDialog
import com.moneymanagement.app.ui.recurring.RecurringScreen
import com.moneymanagement.app.ui.reports.ReportsScreen
import com.moneymanagement.app.ui.sms.SmsInboxScreen
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.theme.LocalReducedMotion
import com.moneymanagement.app.ui.transactions.TransactionsScreen
import com.moneymanagement.app.ui.wrapped.MonthlyWrappedScreen
import kotlinx.coroutines.launch

private data class BottomNavItem(val route: String, @StringRes val labelRes: Int, val icon: ImageVector)

private val bottomNavItems = listOf(
    BottomNavItem("dashboard", R.string.nav_home, Icons.Filled.Home),
    BottomNavItem("transactions", R.string.nav_history, Icons.Filled.SwapHoriz),
    BottomNavItem("goals", R.string.nav_goals, Icons.Filled.Flag),
    BottomNavItem("recurring", R.string.nav_recurring, Icons.Filled.Autorenew),
    BottomNavItem("reports", R.string.nav_reports, Icons.Filled.PieChart),
)

@Composable
fun AppRoot(
    repository: MoneyRepository,
    initialRoute: String? = null,
    openPaywallSignal: Boolean = false,
    onPaywallSignalConsumed: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val hasCompletedOnboarding by AppSettings.hasCompletedOnboarding.collectAsStateWithLifecycle()
    val exitBehavior by AppSettings.exitBehavior.collectAsStateWithLifecycle()
    val walkthroughPending by AppSettings.walkthroughPending.collectAsStateWithLifecycle()
    val shouldShowWhatsNew by AppSettings.shouldShowWhatsNew.collectAsStateWithLifecycle()
    val entitlementStatus by EntitlementManager.status.collectAsStateWithLifecycle()
    val billingNotice by EntitlementManager.billingNotice.collectAsStateWithLifecycle()
    var activePaywallFeature by remember { mutableStateOf<ProFeatureHighlight?>(null) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    var walkthroughStepIndex by remember { mutableIntStateOf(0) }
    val walkthroughRegistry = remember { WalkthroughTargetRegistry() }

    val txns by repository.transactions.collectAsStateWithLifecycle(initialValue = emptyList())
    val accounts by repository.accounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val goals by repository.savingsGoals.collectAsStateWithLifecycle(initialValue = emptyList())
    val detectedSmsCount by repository.detectedSmsCount.collectAsStateWithLifecycle(initialValue = 0)
    val recurringList by repository.recurringTransactions.collectAsStateWithLifecycle(initialValue = emptyList())
    val creditCards by repository.creditCards.collectAsStateWithLifecycle(initialValue = emptyList())
    val paymentReminders by repository.paymentReminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val debts by repository.debts.collectAsStateWithLifecycle(initialValue = emptyList())
    val emergencyFunds by repository.emergencyFunds.collectAsStateWithLifecycle(initialValue = emptyList())

    val usageSummary = remember(
        detectedSmsCount,
        accounts.size,
        goals.size,
        recurringList,
        creditCards.size,
        txns.size,
        paymentReminders,
        debts.size,
        emergencyFunds.size,
    ) {
        ProUsageSummary(
            detectedSmsCount = detectedSmsCount,
            accountsCount = accounts.size,
            goalsCount = goals.size,
            activeRecurringCount = recurringList.count { it.isActive },
            creditCardsCount = creditCards.size,
            transactionCount = txns.size,
            activeReminderCount = paymentReminders.count { it.isActive },
            debtsCount = debts.size,
            emergencyLocationsCount = emergencyFunds.size,
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTutorialRoute = currentRoute == "tutorial_guide"
    val isWalkthroughActive = hasCompletedOnboarding &&
        walkthroughPending &&
        currentRoute == "dashboard" &&
        activePaywallFeature == null &&
        !shouldShowWhatsNew
    val activeWalkthroughTarget = if (isWalkthroughActive) {
        DASHBOARD_WALKTHROUGH_STEPS.getOrNull(walkthroughStepIndex)?.targetId
    } else {
        null
    }
    val useNavRail = LocalConfiguration.current.screenWidthDp >= 600
    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(walkthroughPending) {
        if (walkthroughPending) {
            walkthroughStepIndex = 0
            if (hasCompletedOnboarding && currentRoute != null && currentRoute != "dashboard") {
                navigateToTopLevel("dashboard")
            }
        }
    }

    LaunchedEffect(billingNotice?.id) {
        billingNotice?.let { notice ->
            Toast.makeText(context, notice.uiText.resolve(context), Toast.LENGTH_LONG).show()
            EntitlementManager.clearBillingNotice()
        }
    }

    LaunchedEffect(entitlementStatus) {
        if (entitlementStatus is EntitlementStatus.ProUnlocked) {
            activePaywallFeature = null
        }
    }

    LaunchedEffect(hasCompletedOnboarding) {
        if (hasCompletedOnboarding) {
            EntitlementManager.syncTrialReminderSchedule()
        }
    }

    LaunchedEffect(initialRoute, hasCompletedOnboarding) {
        if (hasCompletedOnboarding && !initialRoute.isNullOrBlank() && initialRoute != "dashboard") {
            navController.navigate(initialRoute) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(openPaywallSignal, hasCompletedOnboarding, entitlementStatus) {
        if (openPaywallSignal && hasCompletedOnboarding) {
            if (entitlementStatus !is EntitlementStatus.ProUnlocked) {
                activePaywallFeature = ProFeatureHighlight.GENERAL
            }
            onPaywallSignalConsumed()
        }
    }

    if (!hasCompletedOnboarding) {
        OnboardingScreen(
            isReplayMode = false,
            onFrameworkConfirmed = { frameworkId ->
                scope.launch {
                    repository.seedStarterCategoriesForFramework(frameworkId)
                }
            },
            onFinish = { /* State flips to dashboard cleanly */ },
        )
        return
    }

    val freeStatus = entitlementStatus as? EntitlementStatus.FreeTier
    val isExpirySheetVisible = freeStatus?.expirySheetPending == true
    val shouldInterceptHomeBack = currentRoute == "dashboard" &&
        activePaywallFeature == null &&
        !isWalkthroughActive &&
        !shouldShowWhatsNew &&
        !isExpirySheetVisible &&
        exitBehavior != ExitBehavior.INSTANT_EXIT

    BackHandler(enabled = shouldInterceptHomeBack) {
        when (exitBehavior) {
            ExitBehavior.CONFIRM_DIALOG -> showExitConfirmDialog = true
            ExitBehavior.DOUBLE_BACK -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs <= 2000L) {
                    context.findActivity()?.finish()
                } else {
                    lastBackPressMs = now
                    val localized = LocaleHelper.localizedContext(context)
                    Toast.makeText(
                        localized,
                        localized.getString(R.string.exit_double_back_toast),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            ExitBehavior.INSTANT_EXIT -> Unit
        }
    }

    CompositionLocalProvider(
        LocalPaywallLauncher provides { feature -> activePaywallFeature = feature },
        LocalWalkthroughRegistry provides walkthroughRegistry,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!isTutorialRoute && !useNavRail) {
                        AppBottomBar(
                            items = bottomNavItems,
                            currentRoute = currentRoute,
                            onNavigate = navigateToTopLevel,
                            modifier = Modifier.walkthroughTarget(
                                WalkthroughTargetId.NAVIGATION_BAR,
                                walkthroughRegistry,
                            ),
                        )
                    }
                },
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (!isTutorialRoute && useNavRail) {
                        AppNavRail(
                            items = bottomNavItems,
                            currentRoute = currentRoute,
                            onNavigate = navigateToTopLevel,
                            modifier = Modifier.walkthroughTarget(
                                WalkthroughTargetId.NAVIGATION_BAR,
                                walkthroughRegistry,
                            ),
                        )
                    }
                    val reduceMotion = LocalReducedMotion.current
                    val topLevelRoutes = remember { bottomNavItems.map { it.route }.toSet() }
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = if (!isTutorialRoute) {
                            Modifier
                                .weight(1f)
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding)
                                .let { base ->
                                    if (useNavRail) {
                                        base.consumeWindowInsets(
                                            WindowInsets.systemBars.only(WindowInsetsSides.Start)
                                        )
                                    } else {
                                        base
                                    }
                                }
                        } else {
                            Modifier.fillMaxSize()
                        },
                        enterTransition = {
                            when {
                                reduceMotion -> EnterTransition.None
                                targetState.destination.route in topLevelRoutes -> fadeIn(
                                    animationSpec = tween(AppMotion.SHORT_4, easing = AppMotion.EmphasizedDecelerate)
                                ) + scaleIn(
                                    initialScale = 0.97f,
                                    animationSpec = tween(AppMotion.SHORT_4, easing = AppMotion.EmphasizedDecelerate),
                                )
                                else -> slideInHorizontally(
                                    initialOffsetX = { it / 5 },
                                    animationSpec = tween(AppMotion.MEDIUM_1, easing = AppMotion.EmphasizedDecelerate),
                                ) + fadeIn(tween(AppMotion.SHORT_4))
                            }
                        },
                        exitTransition = {
                            when {
                                reduceMotion -> ExitTransition.None
                                targetState.destination.route in topLevelRoutes -> fadeOut(
                                    animationSpec = tween(AppMotion.SHORT_3, easing = AppMotion.EmphasizedAccelerate)
                                )
                                else -> slideOutHorizontally(
                                    targetOffsetX = { -it / 8 },
                                    animationSpec = tween(AppMotion.SHORT_4, easing = AppMotion.EmphasizedAccelerate),
                                ) + fadeOut(tween(AppMotion.SHORT_3))
                            }
                        },
                        popEnterTransition = {
                            when {
                                reduceMotion -> EnterTransition.None
                                initialState.destination.route in topLevelRoutes && targetState.destination.route in topLevelRoutes -> fadeIn(
                                    animationSpec = tween(AppMotion.SHORT_4, easing = AppMotion.EmphasizedDecelerate)
                                )
                                else -> slideInHorizontally(
                                    initialOffsetX = { -it / 6 },
                                    animationSpec = tween(AppMotion.MEDIUM_1, easing = AppMotion.EmphasizedDecelerate),
                                ) + fadeIn(tween(AppMotion.SHORT_4))
                            }
                        },
                        popExitTransition = {
                            when {
                                reduceMotion -> ExitTransition.None
                                initialState.destination.route in topLevelRoutes && targetState.destination.route in topLevelRoutes -> fadeOut(
                                    animationSpec = tween(AppMotion.SHORT_3, easing = AppMotion.EmphasizedAccelerate)
                                )
                                else -> slideOutHorizontally(
                                    targetOffsetX = { it / 4 },
                                    animationSpec = tween(AppMotion.SHORT_4, easing = AppMotion.EmphasizedAccelerate),
                                ) + fadeOut(tween(AppMotion.SHORT_3))
                            }
                        },
                    ) {
                        composable("tutorial_guide") {
                            OnboardingScreen(
                                isReplayMode = true,
                                onFinish = {
                                    navController.popBackStack()
                                },
                            )
                        }
                        composable("dashboard") {
                            DashboardScreen(
                                repository = repository,
                                usageSummary = usageSummary,
                                activeWalkthroughTarget = activeWalkthroughTarget,
                                onSeeAllTransactions = {
                                    navController.navigate("transactions") {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onNavigateToSms = {
                                    navController.navigate("sms_inbox")
                                },
                                onNavigateToCards = {
                                    navController.navigate("cards")
                                },
                                onNavigateToCategories = {
                                    navController.navigate("categories")
                                },
                                onNavigateToAccounts = {
                                    navController.navigate("accounts")
                                },
                                onNavigateToEmergencyFund = {
                                    navController.navigate("emergency_fund")
                                },
                                onNavigateToDebtPayoff = {
                                    navController.navigate("debt_payoff")
                                },
                                onNavigateToFramework = {
                                    navController.navigate("budget_framework")
                                },
                                onNavigateToTutorial = {
                                    navController.navigate("tutorial_guide")
                                },
                                onNavigateToRecurring = {
                                    navController.navigate("recurring") {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenWrapped = { y, m ->
                                    navController.navigate("wrapped/$y/$m")
                                },
                                onCheckForUpdates = onCheckForUpdates,
                            )
                        }
                        composable("transactions") {
                            TransactionsScreen(
                                repository = repository,
                                onNavigateToSms = { navController.navigate("sms_inbox") },
                            )
                        }
                        composable("accounts") {
                            AccountsScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() },
                                onNavigateToCards = { navController.navigate("cards") },
                            )
                        }
                        composable("categories") {
                            CategoriesScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() },
                                onNavigateToFramework = { navController.navigate("budget_framework") },
                            )
                        }
                        composable("goals") {
                            SavingsGoalsScreen(
                                repository = repository,
                                onNavigateToEmergencyFund = { navController.navigate("emergency_fund") },
                            )
                        }
                        composable("recurring") {
                            RecurringScreen(
                                repository = repository,
                                onNavigateToCards = { navController.navigate("cards") },
                            )
                        }
                        composable("reports") {
                            ReportsScreen(
                                repository = repository,
                                onNavigateToFramework = { navController.navigate("budget_framework") },
                                onOpenWrapped = { y, m -> navController.navigate("wrapped/$y/$m") },
                            )
                        }
                        composable(
                            route = "wrapped/{year}/{month}",
                            arguments = listOf(
                                navArgument("year") { type = NavType.IntType },
                                navArgument("month") { type = NavType.IntType },
                            ),
                        ) { backStackEntry ->
                            val now = java.time.LocalDate.now()
                            val y = backStackEntry.arguments?.getInt("year") ?: now.year
                            val m = backStackEntry.arguments?.getInt("month") ?: now.monthValue
                            MonthlyWrappedScreen(
                                repository = repository,
                                year = y,
                                month = m,
                                onClose = { navController.popBackStack() },
                            )
                        }
                        composable("emergency_fund") {
                            EmergencyFundScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("sms_inbox") {
                            SmsInboxScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("cards") {
                            CreditCardsScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() },
                                onNavigateToDebtPayoff = { navController.navigate("debt_payoff") },
                            )
                        }
                        composable("debt_payoff") {
                            DebtPayoffScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("budget_framework") {
                            FrameworkPlannerScreen(
                                repository = repository,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }

            if (isWalkthroughActive) {
                InteractiveWalkthroughOverlay(
                    steps = DASHBOARD_WALKTHROUGH_STEPS,
                    currentIndex = walkthroughStepIndex,
                    registry = walkthroughRegistry,
                    onStepBack = { walkthroughStepIndex = (walkthroughStepIndex - 1).coerceAtLeast(0) },
                    onStepNext = {
                        if (walkthroughStepIndex < DASHBOARD_WALKTHROUGH_STEPS.lastIndex) {
                            walkthroughStepIndex += 1
                        }
                    },
                    onSkip = { AppSettings.skipAllWalkthrough() },
                    onFinish = { AppSettings.completeDashboardWalkthrough() },
                )
            }

            if (showExitConfirmDialog) {
                ExitConfirmationDialog(
                    onConfirmExit = { dontAskAgain ->
                        if (dontAskAgain) {
                            AppSettings.setExitBehavior(ExitBehavior.INSTANT_EXIT)
                        }
                        showExitConfirmDialog = false
                        context.findActivity()?.finish()
                    },
                    onStay = { showExitConfirmDialog = false },
                )
            }

            if (!isTutorialRoute && shouldShowWhatsNew && !isWalkthroughActive) {
                WhatsNewDialog(
                    onTakeTour = {
                        AppSettings.markWhatsNewSeen()
                        AppSettings.resetWalkthroughForReplay()
                    },
                    onDismiss = { AppSettings.markWhatsNewSeen() },
                )
            }

            if (!isTutorialRoute && freeStatus?.expirySheetPending == true) {
                TrialEndedDialog(
                    transactionCount = txns.size,
                    accountCount = accounts.size,
                    goalCount = goals.size,
                    clockTampered = freeStatus.clockTampered,
                    usageSummary = usageSummary,
                    onUnlockClick = {
                        EntitlementManager.markExpirySheetShown()
                        activePaywallFeature = ProFeatureHighlight.GENERAL
                    },
                    onContinueFree = {
                        EntitlementManager.markExpirySheetShown()
                    },
                )
            }

            activePaywallFeature?.let { feature ->
                PaywallBottomSheet(
                    feature = feature,
                    usageSummary = usageSummary,
                    onDismiss = { activePaywallFeature = null },
                )
            }
        }
    }
}

/**
 * Material 3 bottom navigation bar with persistent concise labels, selected indicator pill,
 * and standard accessible touch targets.
 */
@Composable
private fun AppBottomBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val itemLabel = stringResource(item.labelRes)
                NavigationBarItem(
                    selected = selected,
                    onClick = soundClick { onNavigate(item.route) },
                    alwaysShowLabel = true,
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = itemLabel,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    label = {
                        Text(
                            text = itemLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

/**
 * Adaptive navigation rail shown on tablet and foldable widths (>= 600dp).
 */
@Composable
private fun AppNavRail(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.width(84.dp),
        ) {
            Spacer(modifier = Modifier.weight(1f))
            items.forEach { item ->
                val selected = currentRoute == item.route
                val itemLabel = stringResource(item.labelRes)
                NavigationRailItem(
                    selected = selected,
                    onClick = soundClick { onNavigate(item.route) },
                    alwaysShowLabel = true,
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = itemLabel,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    label = {
                        Text(
                            text = itemLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
        HorizontalDivider(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        )
    }
}
