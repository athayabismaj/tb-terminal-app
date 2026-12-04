package com.tbterminal.app.ui.dashboard.cashier

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.TbTerminalApplication
import com.tbterminal.app.data.auth.PinUnlockService
import com.tbterminal.app.data.local.database.DevicePreferences
import com.tbterminal.app.data.sync.OfflineStatus
import com.tbterminal.app.navigation.LocalCashierSyncNavigator
import com.tbterminal.app.ui.auth.LocalPinUnlockService
import com.tbterminal.app.ui.auth.LocalQuickPinLockClockConfig
import com.tbterminal.app.ui.auth.QuickPinLockController
import com.tbterminal.app.ui.auth.QuickPinLockUiState
import com.tbterminal.app.ui.auth.QuickPinLockViewModel
import com.tbterminal.app.ui.checkout.components.QuickPinLockOverlay
import com.tbterminal.app.ui.common.LocalStoreIdentity
import com.tbterminal.app.ui.common.LocalTerminalIdentity
import com.tbterminal.app.ui.common.displayStoreName
import com.tbterminal.app.ui.common.displayTerminalCode
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Navigasi & chrome khusus role kasir yang disuntikkan ke layar `Owner*`
 * tanpa mengubah tampilan visual atau top bar layar Owner tersebut.
 */
internal data class CashierScreenChrome(
    val activeDestination: CashierDestination,
    val showPhoneBottomBar: Boolean,
    val onBack: () -> Unit,
    val onCustomersClick: () -> Unit,
    val onReceivablePaymentsClick: () -> Unit,
    val tabletSidebar: @Composable () -> Unit,
    val phoneBottomBar: @Composable () -> Unit,
)

internal val LocalCashierScreenChrome = staticCompositionLocalOf<CashierScreenChrome?> { null }

/**
 * Pembungkus layar `Owner*` saat dibuka oleh role kasir:
 * menyediakan [LocalCashierScreenChrome] (sidebar tablet, bottom bar HP, aksi back, dan pintasan),
 * status shift/offline, modal info terminal/akun, serta [QuickPinLockOverlay].
 */
@Composable
internal fun CashierOwnerScreenHost(
    userName: String,
    role: String,
    activeDestination: CashierDestination,
    showPhoneBottomBar: Boolean,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onDashboardClick: (() -> Unit)? = null,
    onPosClick: (() -> Unit)? = null,
    onCashSessionClick: (() -> Unit)? = null,
    onTransactionHistoryClick: (() -> Unit)? = null,
    onReceivablesClick: (() -> Unit)? = null,
    onCustomersClick: (() -> Unit)? = null,
    onReceivablePaymentsClick: (() -> Unit)? = null,
    onProfileClick: (() -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
    onSyncDataClick: (() -> Unit)? = null,
    onLockScreen: (() -> Unit)? = null,
    pinUnlockService: PinUnlockService? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as? TbTerminalApplication
    val appContainer = app?.appContainer
    val offlineStatusFlow = remember(appContainer) { appContainer?.offlineStatusRepository?.status }
    val offlineStatus by (offlineStatusFlow?.collectAsState(initial = OfflineStatus()) ?: remember { mutableStateOf(OfflineStatus()) })
    var devicePreferences by remember { mutableStateOf(DevicePreferences()) }
    LaunchedEffect(appContainer) {
        devicePreferences = withContext(Dispatchers.IO) {
            appContainer?.localAppSettingsDataSource?.getDevicePreferences() ?: DevicePreferences()
        }
    }
    var hasActiveShift by remember { mutableStateOf(false) }
    LaunchedEffect(activeDestination, appContainer) {
        val session = withContext(Dispatchers.IO) {
            val cashierId = appContainer?.sessionManager?.resolveOwnerUserId()
            if (cashierId.isNullOrBlank()) {
                null
            } else {
                appContainer.cashSessionLocalDataSource.getLatestOpenSession(cashierId)
            }
        }
        hasActiveShift = (session != null)
    }

    var showAccountBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showTerminalModal by rememberSaveable { mutableStateOf(false) }

    val adminNavigator = LocalAdminDestinationNavigator.current
    val cashierSyncNavigator = LocalCashierSyncNavigator.current
    val openDashboard: () -> Unit = onDashboardClick ?: {
        adminNavigator?.invoke(AdminDestination.Dashboard)
        Unit
    }
    val openPos: () -> Unit = onPosClick ?: {
        adminNavigator?.invoke(AdminDestination.NewTransaction)
        Unit
    }
    val openCashSession: () -> Unit = onCashSessionClick ?: {
        adminNavigator?.invoke(AdminDestination.CashierCashSession)
        Unit
    }
    val openTransactionHistory: () -> Unit = onTransactionHistoryClick ?: {
        adminNavigator?.invoke(AdminDestination.CashierTransactionHistory)
        Unit
    }
    val openReceivables: () -> Unit = onReceivablesClick ?: {
        adminNavigator?.invoke(AdminDestination.Receivables)
        Unit
    }
    val openCustomers: () -> Unit = onCustomersClick ?: {
        adminNavigator?.invoke(AdminDestination.Customers)
        Unit
    }
    val openReceivablePayments: () -> Unit = onReceivablePaymentsClick ?: {
        adminNavigator?.invoke(AdminDestination.ReceivablePayments)
        Unit
    }
    val openProfile: () -> Unit = onProfileClick ?: {
        adminNavigator?.invoke(AdminDestination.Profile)
        Unit
    }
    val openSettings: () -> Unit = onSettingsClick ?: {
        adminNavigator?.invoke(AdminDestination.Settings)
        Unit
    }
    val openSyncData: () -> Unit = onSyncDataClick ?: {
        cashierSyncNavigator?.invoke()
        Unit
    }
    val syncBadgeCount = offlineStatus.totalSyncBadgeCount

    val storeIdentity = LocalStoreIdentity.current
    val terminalIdentity = LocalTerminalIdentity.current
    val resolvedStoreName = storeIdentity.displayStoreName()
    val resolvedTerminalCode = terminalIdentity.displayTerminalCode()

    val effectivePinUnlockService = pinUnlockService ?: LocalPinUnlockService.current ?: appContainer?.pinUnlockService
    val clockConfig = LocalQuickPinLockClockConfig.current
    val viewModelStoreOwner = LocalViewModelStoreOwner.current
    val lockViewModel = if (onLockScreen == null && viewModelStoreOwner != null) {
        viewModel<QuickPinLockViewModel>(
            viewModelStoreOwner = viewModelStoreOwner,
            key = "cashier_owner_host_quick_pin_lock_${activeDestination.name}",
            factory = QuickPinLockViewModel.factory(
                pinUnlockService = effectivePinUnlockService,
                clockMillis = clockConfig.clockMillis,
                elapsedRealtimeMillis = clockConfig.elapsedRealtimeMillis,
                lockoutTickIntervalMillis = clockConfig.lockoutTickIntervalMillis,
            ),
        )
    } else {
        null
    }
    val fallbackScope = rememberCoroutineScope()
    val fallbackController = if (onLockScreen == null && lockViewModel == null) {
        remember(effectivePinUnlockService, clockConfig) {
            QuickPinLockController(
                scope = fallbackScope,
                pinUnlockService = effectivePinUnlockService,
                clockMillis = clockConfig.clockMillis,
                elapsedRealtimeMillis = clockConfig.elapsedRealtimeMillis,
                lockoutTickIntervalMillis = clockConfig.lockoutTickIntervalMillis,
            )
        }
    } else {
        null
    }
    if (fallbackController != null) {
        DisposableEffect(fallbackController) {
            onDispose { fallbackController.clear() }
        }
    }
    val quickPinLockState by (
        lockViewModel?.uiState ?: fallbackController?.uiState
        )?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(QuickPinLockUiState()) }

    val lifecycleOwner = LocalLifecycleOwner.current
    if (onLockScreen == null && quickPinLockState.isScreenLocked) {
        DisposableEffect(lifecycleOwner, lockViewModel, fallbackController) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    lockViewModel?.refreshLockout() ?: fallbackController?.refreshLockout()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    val handleLock: () -> Unit = {
        if (onLockScreen != null) {
            onLockScreen()
        } else {
            lockViewModel?.lockScreen() ?: fallbackController?.lockScreen()
        }
    }

    val chrome = CashierScreenChrome(
        activeDestination = activeDestination,
        showPhoneBottomBar = showPhoneBottomBar,
        onBack = onBack,
        onCustomersClick = openCustomers,
        onReceivablePaymentsClick = openReceivablePayments,
        tabletSidebar = {
            CashierShellSidebar(
                userName = userName,
                role = role,
                storeName = resolvedStoreName,
                activeDestination = activeDestination,
                onDashboardClick = openDashboard,
                onPosClick = openPos,
                onCashSessionClick = openCashSession,
                onTransactionHistoryClick = openTransactionHistory,
                onCustomersClick = openCustomers,
                onReceivablesClick = openReceivables,
                onReceivablePaymentsClick = openReceivablePayments,
                onProfileClick = openProfile,
                onSettingsClick = openSettings,
                onSyncDataClick = openSyncData,
                syncBadgeCount = syncBadgeCount,
                onLogout = onLogout,
                onLockClick = handleLock,
                onTerminalInfoClick = { showTerminalModal = true },
                modifier = Modifier.width(248.dp)
            )
        },
        phoneBottomBar = {
            CashierBottomNavigation(
                activeDestination = activeDestination,
                onDashboardClick = openDashboard,
                onPosClick = openPos,
                onCashSessionClick = openCashSession,
                onTransactionHistoryClick = openTransactionHistory,
                onReceivablesClick = openReceivables
            )
        }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCashierScreenChrome provides chrome) {
            content()
        }

        if (showAccountBottomSheet) {
            CashierAccountBottomSheet(
                userName = userName,
                role = role,
                terminalId = resolvedTerminalCode,
                storeName = resolvedStoreName,
                offlineStatus = offlineStatus,
                devicePreferences = devicePreferences,
                hasActiveShift = hasActiveShift,
                onDismiss = { showAccountBottomSheet = false },
                onLockScreen = handleLock,
                onSwitchCashier = handleLock,
                onChangePin = openProfile,
                onSettingsClick = openSettings,
                onSyncDataClick = openSyncData,
                syncBadgeCount = syncBadgeCount,
                onLogout = onLogout
            )
        }

        if (showTerminalModal) {
            CashierTerminalInfoModalSheet(
                userName = userName,
                storeName = resolvedStoreName,
                terminalCode = resolvedTerminalCode,
                syncBadgeCount = syncBadgeCount,
                onSyncDataClick = openSyncData,
                onDismiss = { showTerminalModal = false }
            )
        }

        if (onLockScreen == null && quickPinLockState.isScreenLocked) {
            QuickPinLockOverlay(
                cashierName = userName,
                pinInput = quickPinLockState.pinInput,
                errorMessage = quickPinLockState.errorMessage,
                onPinChange = { pin ->
                    lockViewModel?.updatePinInput(pin) ?: fallbackController?.updatePinInput(pin)
                },
                onUnlock = {
                    lockViewModel?.unlockScreen() ?: fallbackController?.unlockScreen()
                },
                isLoading = quickPinLockState.isUnlocking,
                isLockedOut = quickPinLockState.isLockedOut,
            )
        }
    }
}
