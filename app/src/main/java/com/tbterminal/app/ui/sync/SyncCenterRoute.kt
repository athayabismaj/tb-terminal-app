package com.tbterminal.app.ui.sync

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.data.repository.SyncMonitoringRepository
import com.tbterminal.app.navigation.AppAccessPolicy
import com.tbterminal.app.navigation.AppCapability
import com.tbterminal.app.ui.components.RefreshableContent
import com.tbterminal.app.ui.dashboard.LocalBackofficePageNavigation
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import com.tbterminal.app.ui.dashboard.owner.DashboardNavDestination

@Suppress("UNUSED_PARAMETER")
@Composable
fun SyncCenterRoute(
    name: String,
    role: String,
    syncMonitoringRepository: SyncMonitoringRepository,
    onDashboardClick: () -> Unit,
    onProductsClick: () -> Unit,
    onAddProductClick: () -> Unit,
    onProductCategoriesClick: () -> Unit,
    onProductUnitsClick: () -> Unit,
    onCashReconciliationClick: () -> Unit = {},
    onSalesTransactionsClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onSyncCenterClick: () -> Unit = {},
    onPriceManagementClick: () -> Unit = {},
    onStockOpnameClick: () -> Unit,
    onStockOpnameFormClick: () -> Unit,
    onIncomingGoodsClick: () -> Unit,
    onIncomingGoodsFormClick: () -> Unit,
    onSupplierDebtsClick: () -> Unit,
    onReceivablesClick: () -> Unit,
    onCustomersClick: () -> Unit,
    onOperationalAuditClick: () -> Unit = {},
    onUserManagementClick: () -> Unit = {},
    onSecurityLogClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onBackToPrevious: (() -> Unit)? = null,
    onLogout: () -> Unit,
    viewModel: SyncCenterViewModel = viewModel(
        factory = SyncCenterViewModel.factory(
            repository = syncMonitoringRepository,
            canRetry = AppAccessPolicy.can(role, AppCapability.RETRY_SYNC)
        )
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showStatusSheet by rememberSaveable { mutableStateOf(false) }

    val destinationNavigator = LocalAdminDestinationNavigator.current
    val pageBack = LocalBackofficePageNavigation.current.onBack
    val navigateBack: () -> Unit = onBackToPrevious ?: pageBack ?: {
        destinationNavigator?.invoke(AdminDestination.MoreHub) ?: onDashboardClick()
    }

    fun handleNavSelect(destination: DashboardNavDestination) {
        when (destination) {
            DashboardNavDestination.BERANDA ->
                destinationNavigator?.invoke(AdminDestination.Dashboard) ?: onDashboardClick()
            DashboardNavDestination.TRANSAKSI ->
                destinationNavigator?.invoke(AdminDestination.TransactionsHub) ?: onSalesTransactionsClick()
            DashboardNavDestination.KEUANGAN ->
                destinationNavigator?.invoke(AdminDestination.FinanceHub) ?: onCashReconciliationClick()
            DashboardNavDestination.STOK ->
                destinationNavigator?.invoke(AdminDestination.StockHub) ?: onStockOpnameClick()
            DashboardNavDestination.MENU -> navigateBack()
        }
    }

    RefreshableContent(
        isRefreshing = uiState.isRefreshing,
        onRefresh = viewModel::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        SyncCenterScreen(
            uiState = uiState,
            onRetryItem = viewModel::retryItem,
            onMarkConflictReviewed = viewModel::markConflictReviewed,
            onRetryAllPending = viewModel::retryAllPending,
            onRetryAllFailed = viewModel::retryAllFailed,
            onDismissMessage = viewModel::clearMessage,
            showStatusSheet = showStatusSheet,
            onOpenStatusSheet = { showStatusSheet = true },
            onDismissStatusSheet = { showStatusSheet = false },
            onBack = navigateBack,
            onNavSelect = ::handleNavSelect,
        )
    }
}
