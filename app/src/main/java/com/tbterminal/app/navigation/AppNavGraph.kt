package com.tbterminal.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import com.tbterminal.app.data.di.AppContainer
import com.tbterminal.app.data.local.database.CachedStoreConfig
import com.tbterminal.app.data.local.database.CachedTerminalConfig
import com.tbterminal.app.data.session.SessionManager
import com.tbterminal.app.data.sync.BackendStatus
import com.tbterminal.app.data.sync.OfflineStatus
import com.tbterminal.app.ui.auth.AuthViewModel
import com.tbterminal.app.ui.auth.LocalPinUnlockService
import com.tbterminal.app.ui.managerapproval.LocalOwnerPinSetupBridge
import com.tbterminal.app.ui.managerapproval.OwnerPinSetupBridge
import com.tbterminal.app.ui.common.LocalStoreIdentity
import com.tbterminal.app.ui.common.LocalTerminalIdentity
import com.tbterminal.app.ui.components.notifications.AppNotifier
import com.tbterminal.app.ui.components.notifications.ConnectionToastEvent
import com.tbterminal.app.ui.components.notifications.ConnectionTransitionTracker
import com.tbterminal.app.ui.components.notifications.LocalAppNotifier
import com.tbterminal.app.ui.components.notifications.LocalOfflineStatus
import com.tbterminal.app.ui.components.notifications.LocalStatusDetailNavigator
import com.tbterminal.app.ui.components.notifications.ToastHost
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import com.tbterminal.app.ui.dashboard.BackofficePageNavigation
import com.tbterminal.app.ui.dashboard.LocalBackofficeSidebarState
import com.tbterminal.app.ui.dashboard.LocalBackofficePageNavigation
import com.tbterminal.app.ui.dashboard.isOwnerPersona
import com.tbterminal.app.ui.dashboard.rememberBackofficeSidebarState

internal val LocalPendingProductSearch = staticCompositionLocalOf<MutableState<String?>> {
    mutableStateOf(null)
}

internal val LocalCashierSyncNavigator = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String,
    authViewModel: AuthViewModel,
    sessionManager: SessionManager,
    appContainer: AppContainer
) {
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val sessionRole = sessionManager.readSessionUser()?.role
    val offlineStatus by remember(appContainer) {
        appContainer.offlineStatusRepository.status
    }.collectAsState(initial = OfflineStatus())
    val storeIdentity by remember(appContainer) {
        appContainer.localAppSettingsDataSource.observeCachedStoreConfig()
    }.collectAsState(initial = CachedStoreConfig())
    val terminalIdentity by remember(appContainer) {
        appContainer.localAppSettingsDataSource.observeTerminalConfig()
    }.collectAsState(initial = CachedTerminalConfig())
    val backofficeSidebarState = rememberBackofficeSidebarState()
    val pendingProductSearch = remember { mutableStateOf<String?>(null) }
    val appNotifier = remember { AppNotifier() }
    val connectionTracker = remember { ConnectionTransitionTracker() }

    LaunchedEffect(sessionRole) {
        if (!sessionRole.isNullOrBlank()) {
            runCatching { appContainer.systemRepository.getStoreSettings() }
        }
    }

    LaunchedEffect(currentRoute, sessionRole) {
        if (currentRoute != null && !AppRouteAccessPolicy.isAllowed(currentRoute, sessionRole)) {
            val canOpenDashboard = sessionManager.hasAccessToken() && AppAccessPolicy.isSupportedRole(sessionRole)
            val fallback = if (canOpenDashboard) {
                resolveLandingRouteForRole(sessionRole)
            } else {
                if (sessionManager.hasAccessToken() || sessionRole != null) {
                    sessionManager.clearSession()
                }
                AppRoute.Login.route
            }
            navController.navigate(fallback) {
                popUpTo(currentRoute) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val canOpenPersonalSyncPage = AppRouteAccessPolicy.isAllowed(AppRoute.CashierSync.route, sessionRole)
    val cashierSyncNavigator: (() -> Unit)? = if (canOpenPersonalSyncPage) {
        {
            if (navController.currentBackStackEntry?.destination?.route != AppRoute.CashierSync.route) {
                navController.navigate(AppRoute.CashierSync.route) {
                    launchSingleTop = true
                }
            }
        }
    } else {
        null
    }

    val isAuthRoute = currentRoute == AppRoute.Login.route ||
        currentRoute == AppRoute.Pin.route ||
        currentRoute == AppRoute.ResetPin.route
    val onStatusDetailClick: () -> Unit = {
        when {
            isAuthRoute -> {
                appContainer.offlineStatusRepository.refreshBackendHealthAsync(force = true)
            }
            AppRouteAccessPolicy.isAllowed(AppRoute.CashierSync.route, sessionRole) -> {
                if (navController.currentBackStackEntry?.destination?.route != AppRoute.CashierSync.route) {
                    navController.navigate(AppRoute.CashierSync.route) {
                        launchSingleTop = true
                    }
                }
            }
            AppRouteAccessPolicy.isAllowed(AppRoute.SyncCenter.route, sessionRole) -> {
                if (navController.currentBackStackEntry?.destination?.route != AppRoute.SyncCenter.route) {
                    navController.navigate(AppRoute.SyncCenter.route) {
                        launchSingleTop = true
                    }
                }
            }
            else -> {
                appContainer.offlineStatusRepository.refreshBackendHealthAsync(force = true)
            }
        }
    }

    LaunchedEffect(offlineStatus, isAuthRoute) {
        appNotifier.isServerUnavailable = false
        appNotifier.isConnectionOfflineOrUnreachable = !offlineStatus.isInternetOnline ||
            offlineStatus.backendStatus == BackendStatus.UNREACHABLE
        connectionTracker.onStatus(offlineStatus, isAuthRoute = isAuthRoute).forEach { event ->
            when (event) {
                is ConnectionToastEvent.Warning -> {
                    appNotifier.warning(
                        title = event.title,
                        key = event.key,
                        durationMillis = 4000L,
                    )
                }
                is ConnectionToastEvent.Error -> {
                    appNotifier.error(
                        title = event.title,
                        key = event.key,
                        actionLabel = event.actionLabel,
                        onAction = {
                            onStatusDetailClick()
                            true
                        },
                        bypassServerDownSuppression = true,
                    )
                }
                is ConnectionToastEvent.Success -> {
                    appNotifier.success(
                        title = event.title,
                        key = event.key,
                        durationMillis = 3500L,
                    )
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalAppNotifier provides appNotifier,
        LocalOfflineStatus provides offlineStatus,
        LocalStatusDetailNavigator provides onStatusDetailClick,
        LocalBackofficeSidebarState provides backofficeSidebarState,
        LocalPendingProductSearch provides pendingProductSearch,
        LocalCashierSyncNavigator provides cashierSyncNavigator,
        LocalPinUnlockService provides appContainer.pinUnlockService,
        LocalOwnerPinSetupBridge provides OwnerPinSetupBridge(
            isActiveSessionOwner = sessionRole?.trim().equals("OWNER", ignoreCase = true),
            isCurrentUserPinConfirmed = { appContainer.isCurrentUserPinConfirmed() },
            createOwnerPin = { currentPassword, newPin ->
                appContainer.authRepository.resetPinWithPassword(currentPassword, newPin)
            },
        ),
        LocalStoreIdentity provides storeIdentity,
        LocalTerminalIdentity provides terminalIdentity,
        LocalBackofficePageNavigation provides BackofficePageNavigation(
            title = if (isOwnerPersona(sessionRole)) {
                backofficeRouteTitleRes(currentRoute, sessionRole)?.let { stringResource(it) }
                    ?: backofficeRouteTitle(currentRoute, sessionRole)
            } else null,
            onBack = if (AppAccessPolicy.can(sessionRole, AppCapability.BACKOFFICE) && currentRoute != null &&
                !isBackofficePrimaryRoute(currentRoute, sessionRole)) ({
                val menuParent = ownerMenuParentRoute(currentRoute, sessionRole)
                if (menuParent != null) {
                    navController.returnToBackofficePage(menuParent, sessionRole)
                } else if (!navController.popBackStack()) {
                    navController.navigateBackofficePage(AppRoute.Dashboard.route, sessionRole)
                }
            }) else null,
        ),
        LocalAdminDestinationNavigator provides { destination ->
            destination.adminRouteOrNull(sessionRole)?.let { route ->
                val destinationRoute = if (AppRouteAccessPolicy.isAllowed(route, sessionRole)) {
                    route
                } else {
                    AppRoute.Dashboard.route
                }
                if (AppAccessPolicy.can(sessionRole, AppCapability.BACKOFFICE)) {
                    navController.navigateBackofficePage(destinationRoute, sessionRole)
                } else if (destinationRoute == AppRoute.CashierPos.route) {
                    navController.navigateToCashierPosRoot()
                } else if (navController.currentBackStackEntry?.destination?.route != destinationRoute) {
                    navController.navigate(destinationRoute) {
                        launchSingleTop = true
                        popUpTo(AppRoute.CashierPos.route) { inclusive = false }
                    }
                }
            }
        }
    ) {
        val isTablet = LocalConfiguration.current.screenWidthDp >= 840
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                authGraph(navController, authViewModel, sessionManager, appContainer)
                dashboardGraph(navController, sessionManager, appContainer)
                checkoutGraph(navController, sessionManager, appContainer)
                inventoryGraph(navController, sessionManager, appContainer)
                salesGraph(navController, sessionManager, appContainer)
                purchasingGraph(navController, sessionManager, appContainer)
                receivableGraph(navController, sessionManager, appContainer)
                auditGraph(navController, sessionManager, appContainer)
                userGraph(navController, sessionManager, appContainer)
            }

            ToastHost(
                notifier = appNotifier,
                activeBannerCount = 0,
                modifier = Modifier
                    .align(if (isTablet) Alignment.TopEnd else Alignment.TopCenter)
                    .zIndex(1000f),
            )
        }
    }
}

internal fun AdminDestination.adminRouteOrNull(role: String?): String? {
    if (!AppAccessPolicy.isSupportedRole(role)) return null
    val isCashier = role?.trim()?.equals("kasir", ignoreCase = true) == true
    return when (this) {
        AdminDestination.Dashboard -> if (isCashier) AppRoute.CashierPos.route else AppRoute.Dashboard.route
        AdminDestination.TransactionsHub -> AppRoute.BackofficeTransactions.route
        AdminDestination.FinanceHub -> AppRoute.BackofficeFinance.route
        AdminDestination.StockHub -> AppRoute.BackofficeStock.route
        AdminDestination.MoreHub -> if (isCashier) AppRoute.CashierMenu.route else AppRoute.BackofficeMore.route
        AdminDestination.NewTransaction -> AppRoute.CashierPos.route
        AdminDestination.CashierCashSession -> AppRoute.CashierCashSession.route
        AdminDestination.CashierTransactionHistory -> AppRoute.CashierTransactionHistory.route
        AdminDestination.Products -> if (isCashier) AppRoute.CashierPos.route else AppRoute.Products.route
        AdminDestination.AddProduct -> AppRoute.AddProduct.route
        AdminDestination.ProductCategories -> AppRoute.ProductCategories.route
        AdminDestination.ProductUnits -> AppRoute.ProductUnits.route
        AdminDestination.PriceManagement -> AppRoute.PriceManagement.route
        AdminDestination.StockOpname -> AppRoute.StockOpname.route
        AdminDestination.StockOpnameForm -> AppRoute.StockOpnameForm.createRoute()
        AdminDestination.IncomingGoodsForm -> AppRoute.IncomingGoodsForm.createRoute()
        AdminDestination.Suppliers -> AppRoute.Suppliers.route
        AdminDestination.SupplierForm -> AppRoute.SupplierForm.route
        AdminDestination.PurchaseHistory -> AppRoute.PurchaseHistory.route
        AdminDestination.StockReport -> AppRoute.StockReport.route
        AdminDestination.Customers -> AppRoute.Customers.route
        AdminDestination.Receivables -> AppRoute.Receivables.route
        AdminDestination.CashReconciliation -> if (isCashier) AppRoute.CashierCashSession.route else AppRoute.CashReconciliation.route
        AdminDestination.SalesTransactions -> if (isCashier) AppRoute.CashierTransactionHistory.route else AppRoute.SalesTransactions.route
        AdminDestination.Quotations -> AppRoute.Quotations.route
        AdminDestination.SupplierDebts -> AppRoute.SupplierDebts.route
        AdminDestination.OpeningSupplierDebtForm -> AppRoute.OpeningSupplierDebtForm.createRoute()
        AdminDestination.AdjustmentSupplierDebtForm -> AppRoute.AdjustmentSupplierDebtForm.createRoute()
        AdminDestination.CashSessionHistory -> if (isCashier) AppRoute.CashierCashSession.route else AppRoute.CashSessionHistory.route
        AdminDestination.CashReconciliationDetail -> if (isCashier) AppRoute.CashierCashSession.route else AppRoute.CashReconciliationDetail.createRoute()
        AdminDestination.CashExpenses -> if (isCashier) AppRoute.CashierCashSession.route else AppRoute.CashExpenses.route
        AdminDestination.ReceivablePayments -> AppRoute.ReceivablePayments.route
        AdminDestination.OpeningReceivableForm -> AppRoute.OpeningReceivableForm.createRoute()
        AdminDestination.AdjustmentReceivableForm -> AppRoute.AdjustmentReceivableForm.createRoute()
        AdminDestination.Reports -> AppRoute.Reports.route
        AdminDestination.ExportData -> AppRoute.DataExport.route
        AdminDestination.OperationalAudit -> AppRoute.OperationalAudit.route
        AdminDestination.SyncCenter -> AppRoute.SyncCenter.route
        AdminDestination.UserManagement -> AppRoute.UserManagement.route
        AdminDestination.Profile -> if (isCashier) AppRoute.CashierProfile.route else AppRoute.AdminProfile.route
        AdminDestination.Settings -> if (isCashier) AppRoute.CashierSettings.route else AppRoute.AdminSettings.route
        AdminDestination.StoreSettings -> AppRoute.AdminStoreSettings.route
        AdminDestination.DeviceSettings -> if (isCashier) AppRoute.CashierSettings.route else AppRoute.AdminDeviceSettings.route
        AdminDestination.ReceiptSettings -> AppRoute.AdminReceiptSettings.route
        else -> null
    }
}
