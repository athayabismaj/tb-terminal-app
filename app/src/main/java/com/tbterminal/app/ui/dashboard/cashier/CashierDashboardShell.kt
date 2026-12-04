package com.tbterminal.app.ui.dashboard.cashier

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.TbTerminalApplication
import com.tbterminal.app.data.auth.PinUnlockService
import com.tbterminal.app.data.local.database.DevicePreferences
import com.tbterminal.app.data.sync.BackendStatus
import com.tbterminal.app.data.sync.OfflineStatus
import com.tbterminal.app.navigation.LocalCashierSyncNavigator
import com.tbterminal.app.ui.auth.LocalPinUnlockService
import com.tbterminal.app.ui.auth.LocalQuickPinLockClockConfig
import com.tbterminal.app.ui.auth.QuickPinLockController
import com.tbterminal.app.ui.auth.QuickPinLockUiState
import com.tbterminal.app.ui.auth.QuickPinLockViewModel
import com.tbterminal.app.ui.common.AppBranding
import com.tbterminal.app.ui.common.LocalStoreIdentity
import com.tbterminal.app.ui.common.LocalTerminalIdentity
import com.tbterminal.app.ui.common.displayStoreName
import com.tbterminal.app.ui.common.displayTerminalCode
import com.tbterminal.app.ui.dashboard.BrandedRoleTopBar
import com.tbterminal.app.ui.dashboard.LocalBackofficePageNavigation
import com.tbterminal.app.ui.dashboard.RoleHeaderDropdownItem
import com.tbterminal.app.ui.dashboard.RoleHeaderMenuItem
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import com.tbterminal.app.ui.offline.OfflineStatusIndicatorHost
import com.tbterminal.app.ui.theme.TbBackground
import com.tbterminal.app.ui.theme.TbGreen
import com.tbterminal.app.ui.theme.TbGreenLight
import com.tbterminal.app.ui.theme.TbSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CashierShellBackground = TbBackground
private val CashierSidebarBackground = TbSurface
private val CashierSidebarTextPrimary = Color(0xFF111111)
private val CashierSidebarTextSecondary = Color(0xFF6B7378)
private val CashierSidebarLine = Color(0xFFD8E0E4)
private val CashierSidebarTeal = TbGreen
private val CashierSidebarSelected = TbGreenLight
internal val CashierExpandedBreakpoint = 840.dp

enum class CashierDestination {
    Dashboard,
    Pos,
    CashSession,
    TransactionHistory,
    Customers,
    Receivables,
    ReceivablePayments,
    StockCheck,
    SyncData,
    Profile,
    Settings
}

internal fun CashierDestination.isCashierRootDestination(): Boolean = when (this) {
    CashierDestination.Dashboard,
    CashierDestination.Pos,
    CashierDestination.CashSession,
    CashierDestination.TransactionHistory,
    CashierDestination.Receivables -> true
    CashierDestination.Customers,
    CashierDestination.ReceivablePayments,
    CashierDestination.StockCheck,
    CashierDestination.SyncData,
    CashierDestination.Profile,
    CashierDestination.Settings -> false
}

@Composable
fun CashierDashboardShell(
    userName: String,
    role: String,
    activeDestination: CashierDestination,
    onDashboardClick: () -> Unit,
    onPosClick: () -> Unit,
    onCashSessionClick: () -> Unit = {},
    onTransactionHistoryClick: () -> Unit = {},
    onStockCheckClick: () -> Unit = {},
    onReceivablesClick: (() -> Unit)? = null,
    onCustomersClick: (() -> Unit)? = null,
    onReceivablePaymentsClick: (() -> Unit)? = null,
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onSyncDataClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onLogout: () -> Unit,
    onLockScreen: (() -> Unit)? = null,
    pinUnlockService: PinUnlockService? = null,
    showHeader: Boolean = true,
    showBottomBar: Boolean = true,
    showProfileMenu: Boolean = false,
    pageTitle: String? = null,
    topBarActions: (@Composable () -> Unit)? = null,
    content: @Composable (Modifier) -> Unit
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
    val effectiveShowProfileMenu = false
    val adminNavigator = LocalAdminDestinationNavigator.current
    val cashierSyncNavigator = LocalCashierSyncNavigator.current
    val openSyncData: () -> Unit = onSyncDataClick ?: {
        cashierSyncNavigator?.invoke()
        Unit
    }
    val syncBadgeCount = offlineStatus.totalSyncBadgeCount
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

    var showTerminalModal by rememberSaveable { mutableStateOf(false) }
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
            key = "cashier_quick_pin_lock_${activeDestination.name}",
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CashierShellBackground)
    ) {
        val isExpandedScreen = maxWidth >= CashierExpandedBreakpoint

        if (isExpandedScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                CashierShellSidebar(
                    userName = userName,
                    role = role,
                    storeName = resolvedStoreName,
                    activeDestination = activeDestination,
                    onDashboardClick = onDashboardClick,
                    onPosClick = onPosClick,
                    onCashSessionClick = onCashSessionClick,
                    onTransactionHistoryClick = onTransactionHistoryClick,
                    onCustomersClick = openCustomers,
                    onReceivablesClick = openReceivables,
                    onReceivablePaymentsClick = openReceivablePayments,
                    onProfileClick = onProfileClick,
                    onSettingsClick = onSettingsClick,
                    onSyncDataClick = openSyncData,
                    syncBadgeCount = syncBadgeCount,
                    onLogout = onLogout,
                    onLockClick = handleLock,
                    onTerminalInfoClick = { showTerminalModal = true },
                    modifier = Modifier.width(266.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    content(Modifier.weight(1f))
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (showHeader) {
                    if (activeDestination == CashierDestination.CashSession) {
                        CashierKasTopBar(
                            userName = userName,
                            role = role,
                            title = pageTitle ?: "Kas Harian & Shift",
                            subtitle = resolvedStoreName.ifBlank { AppBranding.PRODUCT_NAME },
                            offlineStatus = offlineStatus,
                            devicePreferences = devicePreferences,
                            onAccountClick = { showAccountBottomSheet = true },
                            onSyncDataClick = openSyncData,
                            onLockClick = handleLock
                        )
                    } else {
                        CashierCompactTopBar(
                            userName = userName,
                            role = role,
                            title = pageTitle ?: when (activeDestination) {
                                CashierDestination.TransactionHistory -> "Riwayat Transaksi"
                                CashierDestination.Pos -> "Transaksi Kasir (POS)"
                                CashierDestination.Receivables -> "Piutang Pelanggan"
                                CashierDestination.ReceivablePayments -> "Riwayat Pembayaran Piutang"
                                CashierDestination.Customers -> "Pelanggan"
                                CashierDestination.StockCheck -> "Cek Stok"
                                CashierDestination.SyncData -> "Sinkron Data"
                                else -> "POS"
                            },
                            subtitle = resolvedStoreName.ifBlank { AppBranding.PRODUCT_NAME },
                            storeName = resolvedStoreName,
                            topBarActions = topBarActions,
                            showProfileMenu = false,
                            onBackClick = onBackClick,
                            onTerminalInfoClick = { showTerminalModal = true },
                            onProfileClick = onProfileClick,
                            onSettingsClick = onSettingsClick,
                            onLogout = onLogout,
                            onLockClick = handleLock
                        )
                    }
                }
                content(Modifier.weight(1f))
                if (showBottomBar) {
                    CashierBottomNavigation(
                        activeDestination = activeDestination,
                        onDashboardClick = onDashboardClick,
                        onPosClick = onPosClick,
                        onCashSessionClick = onCashSessionClick,
                        onTransactionHistoryClick = onTransactionHistoryClick,
                        onReceivablesClick = openReceivables
                    )
                }
            }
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
                onChangePin = onProfileClick,
                onSettingsClick = onSettingsClick,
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
            com.tbterminal.app.ui.checkout.components.QuickPinLockOverlay(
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

@Composable
internal fun CashierKasTopBar(
    userName: String,
    role: String,
    title: String,
    subtitle: String,
    offlineStatus: OfflineStatus,
    devicePreferences: DevicePreferences,
    onAccountClick: () -> Unit,
    onSyncDataClick: () -> Unit = onAccountClick,
    onLockClick: () -> Unit
) {
    val displayName = remember(userName) {
        val trimmed = userName.trim()
        if (trimmed.isEmpty() || trimmed.equals("kasir", ignoreCase = true)) {
            "Kasir"
        } else {
            trimmed
        }
    }
    val userInitial = remember(displayName) {
        displayName.firstOrNull()?.uppercase() ?: "K"
    }

    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        shadowElevation = 0.5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            // Baris 1: Judul Halaman + Chip Identitas Kasir + Tombol Gembok Kunci PIN
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Chip Identitas Kasir (Membuka Bottom Sheet Akun)
                    Surface(
                        onClick = onAccountClick,
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8F3EC)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userInitial,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B5E3C)
                                )
                            }
                            Text(
                                text = displayName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Ikon Gembok Kecil (Akses Cepat 1 Ketukan Kunci PIN)
                    IconButton(
                        onClick = onLockClick,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Kunci Layar (PIN)",
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Baris 2: Chip Status Permanen (Jaringan/Sync + Printer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CashierNetworkStatusChip(status = offlineStatus, onClick = onSyncDataClick)
                CashierPrinterStatusChip(preferences = devicePreferences, onClick = onAccountClick)
            }
        }
    }
}

@Composable
fun CashierNetworkStatusChip(
    status: OfflineStatus,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isOnline = status.isInternetOnline && status.backendStatus == BackendStatus.CONNECTED
    val syncCount = status.totalSyncBadgeCount
    val hasPending = syncCount > 0
    val dotColor = when {
        !status.isInternetOnline || status.backendStatus == BackendStatus.UNREACHABLE -> Color(0xFFD97706)
        hasPending -> Color(0xFF2563EB)
        else -> Color(0xFF10B981)
    }
    val chipBg = when {
        !isOnline -> Color(0xFFFEF3C7)
        hasPending -> Color(0xFFEFF6FF)
        else -> Color(0xFFECFDF5)
    }
    val chipBorder = when {
        !isOnline -> Color(0xFFFDE68A)
        hasPending -> Color(0xFFBFDBFE)
        else -> Color(0xFFA7F3D0)
    }
    val textColor = when {
        !isOnline -> Color(0xFFB45309)
        hasPending -> Color(0xFF1D4ED8)
        else -> Color(0xFF047857)
    }
    val label = when {
        !status.isInternetOnline -> "Offline"
        status.backendStatus == BackendStatus.UNREACHABLE -> "Server Terputus"
        hasPending -> "Sync ($syncCount)"
        else -> "Online"
    }

    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(20.dp),
        color = chipBg,
        border = BorderStroke(1.dp, chipBorder),
        modifier = modifier.heightIn(min = 30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun CashierPrinterStatusChip(
    preferences: DevicePreferences,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isConfigured = preferences.printerBluetoothAddress.isNotBlank()
    val chipBg = if (isConfigured) Color(0xFFF8FAFC) else Color(0xFFFFF7ED)
    val chipBorder = if (isConfigured) Color(0xFFE2E8F0) else Color(0xFFFFEDD5)
    val textColor = if (isConfigured) Color(0xFF334155) else Color(0xFFC2410C)
    val label = if (isConfigured) "🖨️ ${preferences.paperSize} Siap" else "🖨️ Printer Belum Diatur"

    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(20.dp),
        color = chipBg,
        border = BorderStroke(1.dp, chipBorder),
        modifier = modifier.heightIn(min = 30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}

@Composable
private fun CashierCompactTopBar(
    userName: String,
    role: String,
    title: String = AppBranding.PRODUCT_NAME,
    subtitle: String = "Terminal Kasir",
    storeName: String = "",
    topBarActions: (@Composable () -> Unit)? = null,
    showProfileMenu: Boolean = true,
    onBackClick: (() -> Unit)? = null,
    onTerminalInfoClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLogout: () -> Unit,
    onLockClick: () -> Unit = {}
) {
    val displayName = remember(userName) {
        val trimmed = userName.trim()
        if (trimmed.isEmpty() || trimmed.equals("kasir", ignoreCase = true)) {
            "Kasir"
        } else {
            trimmed
        }
    }

    val barActions: (@Composable RowScope.() -> Unit)? = if (topBarActions != null) {
        { topBarActions() }
    } else {
        null
    }

    val roleSubtitle = remember(storeName) {
        storeName.trim().takeIf(String::isNotBlank)?.let { "KASIR · ${it.uppercase()}" } ?: "KASIR"
    }

    BrandedRoleTopBar(
        displayName = displayName,
        defaultInitial = "K",
        roleSubtitle = roleSubtitle,
        statusBadgeText = "Online",
        title = title,
        subtitle = subtitle,
        onBackClick = onBackClick,
        onBrandClick = onTerminalInfoClick,
        showProfileMenu = showProfileMenu,
        actions = barActions,
        menuItems = listOf(
            RoleHeaderMenuItem(
                icon = Icons.Outlined.Person,
                label = "Profil Saya",
                textColor = Color(0xFF334155),
                iconColor = Color(0xFF64748B),
                onClick = onProfileClick,
            ),
            RoleHeaderMenuItem(
                icon = Icons.Outlined.Settings,
                label = "Pengaturan",
                textColor = Color(0xFF334155),
                iconColor = Color(0xFF64748B),
                onClick = onSettingsClick,
            ),
            RoleHeaderMenuItem(
                icon = Icons.Outlined.Lock,
                label = "Kunci Layar (PIN)",
                textColor = Color(0xFF334155),
                iconColor = Color(0xFF64748B),
                showDividerBefore = true,
                trailingBadge = "Shift",
                onClick = onLockClick,
            ),
            RoleHeaderMenuItem(
                icon = Icons.AutoMirrored.Outlined.Logout,
                label = "Keluar",
                textColor = Color(0xFFE11D48),
                iconColor = Color(0xFFE11D48),
                onClick = onLogout,
            ),
        ),
    )
}

@Composable
internal fun CashierBottomNavigation(
    activeDestination: CashierDestination,
    onDashboardClick: () -> Unit,
    onPosClick: () -> Unit,
    onCashSessionClick: () -> Unit,
    onTransactionHistoryClick: () -> Unit,
    onReceivablesClick: () -> Unit
) {
    val items = listOf(
        CashierBottomNavItem(
            destination = CashierDestination.Pos,
            label = "POS",
            icon = Icons.Outlined.PointOfSale,
            onClick = onPosClick
        ),
        CashierBottomNavItem(
            destination = CashierDestination.TransactionHistory,
            label = "Riwayat",
            icon = Icons.Outlined.History,
            onClick = onTransactionHistoryClick
        ),
        CashierBottomNavItem(
            destination = CashierDestination.CashSession,
            label = "Kas",
            icon = Icons.Outlined.Payments,
            onClick = onCashSessionClick
        ),
        CashierBottomNavItem(
            destination = CashierDestination.Receivables,
            label = "Piutang",
            icon = Icons.Outlined.AccountBalanceWallet,
            onClick = onReceivablesClick
        )
    )

    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = activeDestination == item.destination ||
                    (item.destination == CashierDestination.Receivables && activeDestination in setOf(
                        CashierDestination.Customers,
                        CashierDestination.ReceivablePayments,
                    ))

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = item.onClick)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .heightIn(min = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color(0xFFE7EFEA))
                                .padding(horizontal = 14.dp, vertical = 2.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = Color(0xFF10533C),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10533C),
                            maxLines = 1
                        )
                    } else {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private data class CashierBottomNavItem(
    val destination: CashierDestination,
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
internal fun CashierShellSidebar(
    userName: String,
    role: String,
    storeName: String = "",
    activeDestination: CashierDestination,
    onDashboardClick: () -> Unit,
    onPosClick: () -> Unit,
    onCashSessionClick: () -> Unit,
    onTransactionHistoryClick: () -> Unit,
    onCustomersClick: () -> Unit,
    onReceivablesClick: () -> Unit,
    onReceivablePaymentsClick: () -> Unit,
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onSyncDataClick: () -> Unit = {},
    syncBadgeCount: Int = 0,
    onLogout: () -> Unit,
    onLockClick: () -> Unit = {},
    onTerminalInfoClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(CashierSidebarBackground)
    ) {
        CashierSidebarBrand(
            storeName = storeName,
            onTerminalInfoClick = onTerminalInfoClick,
        )
        Text(
            text = "TERMINAL KASIR",
            color = CashierSidebarTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 27.dp, top = 30.dp, bottom = 14.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
        ) {
            CashierShellSidebarItem(
                icon = Icons.Outlined.PointOfSale,
                text = "POS",
                isActive = activeDestination == CashierDestination.Pos,
                onClick = onPosClick
            )
            CashierShellSidebarItem(
                icon = Icons.Outlined.History,
                text = "Riwayat Transaksi",
                isActive = activeDestination == CashierDestination.TransactionHistory,
                onClick = onTransactionHistoryClick
            )
            CashierShellSidebarItem(
                icon = Icons.Outlined.Payments,
                text = "Kas Harian & Shift",
                isActive = activeDestination == CashierDestination.CashSession,
                onClick = onCashSessionClick
            )
            CashierShellSidebarItem(
                icon = Icons.Outlined.AccountBalanceWallet,
                text = "Piutang Pelanggan",
                isActive = activeDestination == CashierDestination.Receivables,
                onClick = onReceivablesClick
            )
            CashierShellSidebarItem(
                icon = Icons.Outlined.Person,
                text = "Pelanggan",
                isActive = activeDestination == CashierDestination.Customers,
                onClick = onCustomersClick
            )
            CashierShellSidebarItem(
                icon = Icons.Outlined.Payments,
                text = "Pembayaran Piutang",
                isActive = activeDestination == CashierDestination.ReceivablePayments,
                onClick = onReceivablePaymentsClick
            )
            CashierShellSidebarItem(
                icon = Icons.Outlined.Sync,
                text = "Sinkron Data",
                isActive = activeDestination == CashierDestination.SyncData,
                badgeCount = syncBadgeCount,
                onClick = onSyncDataClick
            )
        }
        OfflineStatusIndicatorHost(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            onClick = onSyncDataClick,
        )
        HorizontalDivider(color = CashierSidebarLine)
        CashierSidebarProfileSection(
            userName = userName,
            role = role,
            storeName = storeName,
            onProfileClick = onProfileClick,
            onSettingsClick = onSettingsClick,
            onLogout = onLogout,
            onLockClick = onLockClick
        )
    }
}

@Composable
private fun CashierSidebarBrand(
    storeName: String = "",
    onTerminalInfoClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .clickable(onClick = onTerminalInfoClick)
            .padding(start = 22.dp, top = 24.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(38.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF4F9F5))
                    .border(1.dp, Color(0xFF1B5E3C).copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "TB",
                    color = Color(0xFF1B5E3C),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(11.dp)
                    .background(Color.White, CircleShape)
                    .padding(1.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
            }
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column(verticalArrangement = Arrangement.spacedBy((-1).dp)) {
            Text(
                text = storeName.trim().ifBlank { AppBranding.PRODUCT_NAME },
                color = Color(0xFF0F172A),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = (-0.3).sp,
                lineHeight = 18.sp
            )
            Text(
                text = "Terminal Kasir",
                color = Color(0xFF64748B),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.15).sp,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun CashierShellSidebarItem(
    icon: ImageVector,
    text: String,
    isActive: Boolean = false,
    tint: Color = CashierSidebarTextPrimary,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val contentColor = if (isActive) CashierSidebarTeal else tint

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) CashierSidebarSelected else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = text, tint = contentColor, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(13.dp))
        Text(
            text = text,
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFFEF3C7))
                    .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeCount.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB45309)
                )
            }
        }
    }
}

@Composable
private fun CashierSidebarProfileSection(
    userName: String,
    role: String,
    storeName: String = "",
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLogout: () -> Unit,
    onLockClick: () -> Unit = {}
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val displayName = remember(userName) {
        val trimmed = userName.trim()
        if (trimmed.isEmpty() || trimmed.equals("kasir", ignoreCase = true)) {
            "Kasir"
        } else {
            trimmed
        }
    }
    val userInitial = remember(displayName) {
        displayName.firstOrNull()?.uppercase() ?: "K"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (expanded) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RoleHeaderDropdownItem(
                        icon = Icons.Outlined.Person,
                        label = "Profil Saya",
                        textColor = Color(0xFF334155),
                        iconColor = Color(0xFF64748B),
                        onClick = {
                            expanded = false
                            onProfileClick()
                        }
                    )
                    RoleHeaderDropdownItem(
                        icon = Icons.Outlined.Settings,
                        label = "Pengaturan",
                        textColor = Color(0xFF334155),
                        iconColor = Color(0xFF64748B),
                        onClick = {
                            expanded = false
                            onSettingsClick()
                        }
                    )
                    HorizontalDivider(
                        color = Color(0xFFF1F5F9),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    RoleHeaderDropdownItem(
                        icon = Icons.Outlined.Lock,
                        label = "Kunci Layar (PIN)",
                        textColor = Color(0xFF334155),
                        iconColor = Color(0xFF64748B),
                        trailingBadge = "Shift",
                        onClick = {
                            expanded = false
                            onLockClick()
                        }
                    )
                    RoleHeaderDropdownItem(
                        icon = Icons.AutoMirrored.Outlined.Logout,
                        label = "Keluar",
                        textColor = Color(0xFFE11D48),
                        iconColor = Color(0xFFE11D48),
                        onClick = {
                            expanded = false
                            onLogout()
                        }
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE8F3EC)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userInitial,
                    color = Color(0xFF1B5E3C),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    color = Color(0xFF0F172A),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = storeName.trim().takeIf(String::isNotBlank)?.let { "KASIR · ${it.uppercase()}" } ?: "KASIR",
                    color = Color(0xFF64748B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = if (expanded) Color(0xFF1B5E3C) else Color(0xFF94A3B8),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashierTerminalInfoModalSheet(
    userName: String,
    storeName: String = "",
    terminalCode: String = AppBranding.UNREGISTERED_TERMINAL_LABEL,
    syncBadgeCount: Int = 0,
    onSyncDataClick: () -> Unit = {},
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFE2E8F0))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF4F9F5))
                            .border(1.dp, Color(0xFF1B5E3C).copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "TB",
                            color = Color(0xFF1B5E3C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                    }
                    Column {
                        Text(
                            text = "Detail Terminal Kasir",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Text(
                                text = "Online · Sinkronisasi Berjalan",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF047857)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1F5F9))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Status Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFECFDF5))
                    .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "STATUS JARINGAN & TERMINAL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        letterSpacing = 0.5.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ONLINE",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1B5E3C)
                        )
                        Text(
                            text = "· Tersambung Cloud Server",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569)
                        )
                    }
                    Text(
                        text = "Transaksi kasir otomatis tersinkronisasi langsung ke cloud dan data stok terintegrasi real-time.",
                        fontSize = 11.sp,
                        color = Color(0xFF475569),
                        lineHeight = 16.sp
                    )
                }
            }

            // List Info Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TerminalDetailRow(
                    label = "Nama Toko",
                    value = storeName.trim().ifBlank { "-" },
                    subValue = ""
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "ID Terminal",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$terminalCode ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "(Kasir)",
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Versi Aplikasi",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "v1.0.0 ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "(Build 1)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF047857)
                                )
                            }
                        }
                    }
                }

                TerminalDetailRow(
                    label = "Perangkat & IP",
                    value = "Terminal Android POS",
                    subValue = "(Online)"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Text(
                                text = "Printer POS",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Thermal 58mm",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFECFDF5))
                                    .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Siap Cetak",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF047857)
                                )
                            }
                        }
                    }
                }

                TerminalDetailRow(
                    label = "Kasir Bertugas",
                    value = userName.ifBlank { "Kasir" },
                    subValue = "(Shift Aktif)"
                )
            }

            // Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSyncDataClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color(0xFF334155)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (syncBadgeCount > 0) "Sinkron Data ($syncBadgeCount)" else "Sinkron Data",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1B5E3C),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Tutup",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TerminalDetailRow(
    label: String,
    value: String,
    subValue: String = ""
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color(0xFF64748B),
                fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                if (subValue.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = subValue,
                        fontSize = 10.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}
