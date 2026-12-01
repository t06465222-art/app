package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.remote.GoogleAuthHelper
import com.example.model.DonationRecord
import com.example.model.ThemePreference
import com.example.notifications.ReliefNotificationHelper
import com.example.ui.QuietReliefViewModel
import com.example.ui.components.CampaignGoalCelebrationDialog
import com.example.ui.components.CurrencyPickerBottomSheet
import com.example.ui.screens.AdminQrScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CampaignDetailScreen
import com.example.ui.screens.DonateBottomSheet
import com.example.ui.screens.ImpactTrackerScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.ReliefExploreScreen
import com.example.ui.screens.VerifiedReceiptDialog
import com.example.ui.theme.LocalReliefColors
import com.example.ui.theme.QuietReliefTheme
import com.example.util.AnnualSummaryPdfGenerator
import com.example.util.NotificationTopic
import com.example.util.ReceiptPdfContentBuilder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

const val ROUTE_RELIEF = "relief"
const val ROUTE_IMPACT = "impact"
const val ROUTE_LEDGER = "ledger"
const val ROUTE_CAMPAIGN_DETAIL = "campaign/{campaignId}"
const val ROUTE_ADMIN_QR = "admin_qr"
const val ROUTE_QR_SCANNER = "qr_scanner"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private var pendingRouteFromNotification by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRouteFromNotification = intent?.getStringExtra(ReliefNotificationHelper.EXTRA_TARGET_ROUTE)
        setContent {
            val currentUser by GoogleAuthHelper.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            if (currentUser == null) {
                QuietReliefTheme {
                    AuthScreen(
                        onAuthSuccess = {}
                    )
                }
            } else {
                val user = currentUser!!
                key(user.uid) {
                    val app = application
                    val viewModel: QuietReliefViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                QuietReliefViewModel(
                                    application = app,
                                    currentUserId = user.uid,
                                    currentUserDisplayName = user.displayName ?: "Quiet Relief Donor",
                                    currentUserEmail = user.email ?: ""
                                )
                            }
                        }
                    )
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    val checkoutState by viewModel.checkoutState.collectAsStateWithLifecycle()

                    val darkTheme = when (uiState.preferences.themePreference) {
                        ThemePreference.SYSTEM -> isSystemInDarkTheme()
                        ThemePreference.LIGHT -> false
                        ThemePreference.DARK -> true
                    }

                    QuietReliefTheme(darkTheme = darkTheme) {
                        when {
                            uiState.isLoading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            !uiState.preferences.hasCompletedOnboarding -> {
                                OnboardingScreen(
                                    preferences = uiState.preferences,
                                    fxRates = uiState.fxRates,
                                    userDisplayName = uiState.currentUserDisplayName,
                                    onCompleteOnboarding = viewModel::completeOnboarding
                                )
                            }
                            else -> {
                                QuietReliefApp(
                                    viewModel = viewModel,
                                    uiState = uiState,
                                    checkoutState = checkoutState,
                                    pendingNotificationRoute = pendingRouteFromNotification,
                                    onConsumeNotificationRoute = { pendingRouteFromNotification = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRouteFromNotification = intent.getStringExtra(ReliefNotificationHelper.EXTRA_TARGET_ROUTE)
    }
}

@Composable
private fun QuietReliefApp(
    viewModel: QuietReliefViewModel,
    uiState: com.example.ui.MainUiState,
    checkoutState: com.example.ui.CheckoutUiState,
    pendingNotificationRoute: String?,
    onConsumeNotificationRoute: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val reliefColors = LocalReliefColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var pendingSafRecord by remember { mutableStateOf<DonationRecord?>(null) }
    var pendingSafAnnualYear by remember { mutableStateOf<Int?>(null) }
    var hasNotificationPermission by remember {
        mutableStateOf(ReliefNotificationHelper.hasNotificationPermission(context))
    }
    var pendingPreviewTopic by remember { mutableStateOf<NotificationTopic?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = ReliefNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || ReliefNotificationHelper.hasNotificationPermission(context)
        val queuedTopic = pendingPreviewTopic
        pendingPreviewTopic = null
        if (queuedTopic != null) {
            viewModel.sendGentleNotification(queuedTopic)
        } else if (granted) {
            viewModel.updateNotificationPreferences(notificationsEnabled = true)
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    val navigateToTargetRoute: (String) -> Unit = { targetRoute ->
        when {
            targetRoute == ROUTE_LEDGER || targetRoute == ROUTE_IMPACT || targetRoute == ROUTE_RELIEF -> {
                navController.navigate(targetRoute) {
                    popUpTo(ROUTE_RELIEF) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            targetRoute.startsWith("campaign/") -> {
                navController.navigate(targetRoute) {
                    launchSingleTop = true
                }
            }
        }
    }

    LaunchedEffect(pendingNotificationRoute) {
        if (pendingNotificationRoute != null) {
            navigateToTargetRoute(pendingNotificationRoute)
            onConsumeNotificationRoute()
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { targetUri ->
        val record = pendingSafRecord
        val annualYear = pendingSafAnnualYear
        pendingSafRecord = null
        pendingSafAnnualYear = null
        if (targetUri != null) {
            when {
                record != null -> viewModel.exportReceiptPdfToUri(record, targetUri)
                annualYear != null -> viewModel.exportAnnualPdfToUri(annualYear, targetUri)
            }
        }
    }

    val handleDownloadReceiptPdf: (DonationRecord) -> Unit = { record ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModel.downloadReceiptPdf(record)
        } else {
            val matchedCampaign = uiState.campaigns.firstOrNull { it.id == record.campaignId }
            val suggestedName = ReceiptPdfContentBuilder.build(record, matchedCampaign).suggestedFileName
            pendingSafRecord = record
            viewModel.downloadReceiptPdf(record)
            createPdfLauncher.launch(suggestedName)
        }
    }

    val handleExportAnnualPdf: (Int) -> Unit = { year ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModel.exportAnnualSummaryPdf(year)
        } else {
            pendingSafAnnualYear = year
            viewModel.exportAnnualSummaryPdf(year)
            createPdfLauncher.launch(AnnualSummaryPdfGenerator.suggestedFileName(year))
        }
    }

    val navItems = remember {
        listOf(
            NavDestinationItem(
                route = ROUTE_RELIEF,
                labelRes = R.string.nav_relief,
                selectedIcon = Icons.Filled.VolunteerActivism,
                unselectedIcon = Icons.Outlined.VolunteerActivism,
                testTag = "nav_relief"
            ),
            NavDestinationItem(
                route = ROUTE_IMPACT,
                labelRes = R.string.nav_impact,
                selectedIcon = Icons.Filled.TrackChanges,
                unselectedIcon = Icons.Outlined.TrackChanges,
                testTag = "nav_impact"
            ),
            NavDestinationItem(
                route = ROUTE_LEDGER,
                labelRes = R.string.nav_ledger,
                selectedIcon = Icons.Filled.ReceiptLong,
                unselectedIcon = Icons.Outlined.ReceiptLong,
                testTag = "nav_ledger"
            )
        )
    }

    // Offline SnackBar notification informing user that updates & transfers will sync when connected
    val offlineMessage = stringResource(R.string.offline_snackbar_message)
    LaunchedEffect(uiState.isOnline) {
        if (!uiState.isOnline) {
            snackbarHostState.showSnackbar(
                message = offlineMessage,
                duration = SnackbarDuration.Indefinite,
                withDismissAction = true
            )
        } else {
            val current = snackbarHostState.currentSnackbarData
            if (current != null && current.visuals.message == offlineMessage) {
                current.dismiss()
            }
        }
    }

    LaunchedEffect(uiState.statusMessage, uiState.lastSavedReceiptPdf, uiState.lastSavedAnnualPdf) {
        val message = uiState.statusMessage
        if (message != null) {
            val savedReceiptPdf = uiState.lastSavedReceiptPdf
            val savedAnnualPdf = uiState.lastSavedAnnualPdf
            val shareUri: Uri? = when {
                savedAnnualPdf != null && message.contains("Annual Summary PDF", ignoreCase = true) -> savedAnnualPdf.shareableUri
                savedReceiptPdf != null && message.contains("PDF receipt", ignoreCase = true) -> savedReceiptPdf.shareableUri
                else -> null
            }
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (shareUri != null) "Open PDF" else null
            )
            if (result == SnackbarResult.ActionPerformed && shareUri != null) {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(shareUri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val opened = runCatching { context.startActivity(viewIntent) }.isSuccess
                if (!opened) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Open or Share PDF"))
                }
            }
            viewModel.clearStatusMessage()
        }
    }

    val isTopLevelRoute = currentRoute in setOf(ROUTE_RELIEF, ROUTE_IMPACT, ROUTE_LEDGER)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp && isTopLevelRoute

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(item.route) {
                                            popUpTo(ROUTE_RELIEF) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (isTopLevelRoute && !useNavRail) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, reliefColors.cardBorder)
                        ) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (!selected) {
                                                navController.navigate(item.route) {
                                                    popUpTo(ROUTE_RELIEF) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(item.labelRes)) },
                                        modifier = Modifier.testTag(item.testTag),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_RELIEF,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(ROUTE_RELIEF) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            ReliefExploreScreen(
                                uiState = uiState,
                                onSelectCauseFilter = viewModel::selectCauseFilter,
                                onSelectUrgencyFilter = viewModel::selectUrgencyFilter,
                                onSelectSortOption = viewModel::selectSortOption,
                                onResetFilters = viewModel::resetCampaignFilters,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onOpenCurrencyPicker = viewModel::openCurrencySheet,
                                onOpenCampaignDetail = { campaignId ->
                                    navController.navigate("campaign/$campaignId")
                                },
                                onDonateToCampaign = { campaign ->
                                    viewModel.openDonationSheet(campaign)
                                },
                                onOneClickTransfer = { campaign, usdAmount ->
                                    viewModel.oneClickWalletTransfer(campaign, usdAmount)
                                },
                                onTopUpWallet = viewModel::topUpUserWallet,
                                onOpenAdminQr = {
                                    navController.navigate(ROUTE_ADMIN_QR)
                                },
                                onOpenQrScanner = {
                                    navController.navigate(ROUTE_QR_SCANNER)
                                },
                                onOpenTopDonorsBoard = {
                                    navController.navigate(ROUTE_IMPACT) {
                                        popUpTo(ROUTE_RELIEF) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onCelebrateGoal = viewModel::triggerGoalCelebration,
                                onQuickDonate = {
                                    viewModel.openDonationSheet()
                                }
                            )
                        }
                    }

                    composable(ROUTE_IMPACT) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            ImpactTrackerScreen(
                                uiState = uiState,
                                onSelectImpactCampaignFilter = viewModel::selectImpactCampaignFilter,
                                onOpenCurrencyPicker = viewModel::openCurrencySheet,
                                onParticipateClick = { viewModel.openDonationSheet() }
                            )
                        }
                    }

                    composable(ROUTE_LEDGER) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            LedgerScreen(
                                uiState = uiState,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = requestNotificationPermission,
                                onToggleMasterNotifications = { enabled ->
                                    viewModel.updateNotificationPreferences(notificationsEnabled = enabled)
                                    if (enabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onToggleRecurringReminders = { enabled ->
                                    viewModel.updateNotificationPreferences(recurringRemindersEnabled = enabled)
                                },
                                onToggleSupportedUpdates = { enabled ->
                                    viewModel.updateNotificationPreferences(supportedCampaignUpdatesEnabled = enabled)
                                },
                                onToggleWorldDispatches = { enabled ->
                                    viewModel.updateNotificationPreferences(worldReliefUpdatesEnabled = enabled)
                                },
                                onSelectReminderCadence = { cadence ->
                                    viewModel.updateNotificationPreferences(reminderCadence = cadence)
                                },
                                onSelectMonthlyGoalUsd = { goalUsd ->
                                    viewModel.updateNotificationPreferences(monthlyGivingGoalUsd = goalUsd)
                                },
                                onSendPreviewNotification = { topic ->
                                    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        pendingPreviewTopic = topic
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.sendGentleNotification(topic)
                                    }
                                },
                                onOpenReminderRoute = { targetRoute ->
                                    viewModel.dismissInAppReminder()
                                    navigateToTargetRoute(targetRoute)
                                },
                                onDismissInAppReminder = viewModel::dismissInAppReminder,
                                onOpenCurrencyPicker = viewModel::openCurrencySheet,
                                onRefreshFx = viewModel::refreshFxRates,
                                onSelectDonationFilter = viewModel::selectDonationFilter,
                                onToggleQuietDefault = viewModel::setQuietAnonymousDefault,
                                onSelectTheme = viewModel::setThemePreference,
                                onUpdateAdminDestinations = viewModel::updateAdminSettlementDetails,
                                onTopUpWallet = viewModel::topUpUserWallet,
                                onTransferAdminPoolToOwnAccount = viewModel::transferAdminPoolToOwnAccount,
                                onOpenAdminQr = {
                                    navController.navigate(ROUTE_ADMIN_QR)
                                },
                                onOpenReceipt = viewModel::showReceipt,
                                onDownloadReceiptPdf = handleDownloadReceiptPdf,
                                onExportAnnualSummaryPdf = handleExportAnnualPdf,
                                onToggleRecurringPause = viewModel::toggleRecurringPause,
                                onCancelRecurring = viewModel::cancelRecurring,
                                onStartDonation = { viewModel.openDonationSheet() },
                                onSyncNow = { viewModel.syncPendingChanges(announceOnReconnect = false) },
                                onSignOut = {
                                    GoogleAuthHelper.signOut(
                                        context = context,
                                        scope = scope,
                                        onBeforeSignOut = { viewModel.prepareForSignOut() }
                                    )
                                }
                            )
                        }
                    }

                    composable(
                        route = ROUTE_CAMPAIGN_DETAIL,
                        arguments = listOf(navArgument("campaignId") { type = NavType.StringType })
                    ) { entry ->
                        val campaignId = entry.arguments?.getString("campaignId")
                        val campaign = uiState.campaigns.firstOrNull { it.id == campaignId }
                        CampaignDetailScreen(
                            campaign = campaign,
                            impactEvents = uiState.impactEvents,
                            displayCurrency = uiState.preferences.preferredCurrency,
                            fxRates = uiState.fxRates,
                            onBack = { navController.popBackStack() },
                            onOpenCurrencyPicker = viewModel::openCurrencySheet,
                            onDonateWithUsdAmount = { cmp, usdAmount ->
                                viewModel.openDonationSheet(cmp, usdAmount)
                            },
                            onCelebrateGoal = viewModel::triggerGoalCelebration
                        )
                    }

                    composable(ROUTE_ADMIN_QR) {
                        AdminQrScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onOpenCurrencyPicker = viewModel::openCurrencySheet,
                            onCopyField = viewModel::notifyCopied,
                            onOneClickTransferFromQr = { cmp, usdAmount ->
                                viewModel.oneClickWalletTransfer(cmp, usdAmount)
                            },
                            onOpenCustomTransfer = { cmp, usdAmount ->
                                viewModel.openDonationSheet(cmp, usdAmount)
                            },
                            onOpenQrScanner = {
                                navController.navigate(ROUTE_QR_SCANNER)
                            }
                        )
                    }

                    composable(ROUTE_QR_SCANNER) {
                        QrScannerScreen(
                            onBack = { navController.popBackStack() },
                            onScannedPayload = { payload ->
                                navController.popBackStack()
                                viewModel.applyScannedQrPayload(payload)
                            }
                        )
                    }
                }
            }
        }
    }

    if (uiState.isCurrencySheetOpen) {
        CurrencyPickerBottomSheet(
            preferences = uiState.preferences,
            fxRates = uiState.fxRates,
            onSelectCurrency = viewModel::setPreferredCurrency,
            onResetToLocale = viewModel::resetCurrencyToLocale,
            onRefreshFx = viewModel::refreshFxRates,
            onDismiss = viewModel::closeCurrencySheet
        )
    }

    if (checkoutState.isOpen) {
        DonateBottomSheet(
            checkoutState = checkoutState,
            campaigns = uiState.campaigns,
            fxRates = uiState.fxRates,
            preferences = uiState.preferences,
            walletBalances = uiState.walletBalances,
            onTopUpWallet = viewModel::topUpUserWallet,
            onOpenAdminQr = {
                viewModel.closeDonationSheet()
                navController.navigate(ROUTE_ADMIN_QR)
            },
            onSelectCampaign = viewModel::selectCheckoutCampaign,
            onSelectCurrency = viewModel::selectCheckoutCurrency,
            onUpdateAmount = viewModel::updateCheckoutAmount,
            onSelectFrequency = viewModel::selectCheckoutFrequency,
            onToggleDonorCoversFee = viewModel::toggleDonorCoversFee,
            onSelectPaymentMethod = viewModel::selectPaymentMethod,
            onUpdateSenderWalletOrAccount = viewModel::updateSenderWalletOrAccount,
            onUpdateTransferReference = viewModel::updateTransferReference,
            onToggleAnonymous = viewModel::toggleCheckoutAnonymous,
            onUpdateNote = viewModel::updateDedicationNote,
            onCopyDestination = viewModel::notifyCopied,
            onSubmit = viewModel::submitDonation,
            onDismiss = viewModel::closeDonationSheet
        )
    }

    val celebratingCampaign = uiState.celebratingGoalCampaign
    val receipt = uiState.completedReceipt
    if (celebratingCampaign != null) {
        val displayCurrency = uiState.preferences.preferredCurrency
        CampaignGoalCelebrationDialog(
            campaign = celebratingCampaign,
            displayCurrency = displayCurrency,
            rateFromUsd = uiState.fxRates.rateFor(displayCurrency),
            hasPendingReceipt = receipt != null,
            onDismiss = viewModel::dismissGoalCelebration
        )
    } else if (receipt != null) {
        VerifiedReceiptDialog(
            receipt = receipt,
            campaigns = uiState.campaigns,
            isGeneratingPdf = uiState.isGeneratingReceiptPdf,
            lastSavedPdf = uiState.lastSavedReceiptPdf,
            onDownloadPdf = handleDownloadReceiptPdf,
            onDelete = viewModel::deleteDonation,
            onDismiss = viewModel::dismissReceipt
        )
    }
}
