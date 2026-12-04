package com.tbterminal.app.ui.receivablepayments

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.data.repository.ReceivableRepository
import com.tbterminal.app.ui.dashboard.admin.AdminDashboardShell
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.cashier.CashierDestination
import com.tbterminal.app.ui.dashboard.cashier.CashierOwnerScreenHost
import com.tbterminal.app.ui.dashboard.isOwnerPersona
import com.tbterminal.app.ui.dashboard.owner.OwnerPembayaranPiutangRoute
import com.tbterminal.app.ui.components.RefreshableContent
import com.tbterminal.app.ui.components.TopFloatingCapsule
import com.tbterminal.app.navigation.AppAccessPolicy
import com.tbterminal.app.navigation.AppCapability

@Composable
fun AdminReceivablePaymentHistoryScreen(
    name: String,
    role: String,
    receivableRepository: ReceivableRepository,
    onDashboardClick: () -> Unit,
    onProductsClick: () -> Unit,
    onStockOpnameClick: () -> Unit,
    onIncomingGoodsClick: () -> Unit,
    onSupplierDebtsClick: () -> Unit,
    onReceivablesClick: () -> Unit,
    onCustomersClick: () -> Unit,
    onReportsClick: () -> Unit,
    onOperationalAuditClick: () -> Unit,
    onLogout: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: ReceivablePaymentHistoryViewModel = viewModel(
        factory = ReceivablePaymentHistoryViewModel.factory(receivableRepository)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val canReverse = AppAccessPolicy.can(role, AppCapability.REVERSE_RECEIVABLE_PAYMENTS)
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var showFilterPopup by remember { mutableStateOf(false) }
    val isCashier = !isOwnerPersona(role)

    val renderPaymentHistory: @Composable () -> Unit = {
        OwnerPembayaranPiutangRoute(
            uiState = uiState,
            canReverse = canReverse,
            isSearchExpanded = isSearchExpanded,
            showFilterPopup = showFilterPopup,
            onOpenSearch = { isSearchExpanded = true },
            onCloseSearch = {
                isSearchExpanded = false
                if (uiState.searchQuery.isNotEmpty()) {
                    viewModel.onSearchChanged("")
                }
            },
            onSearchChanged = viewModel::onSearchChanged,
            onOpenFilter = { showFilterPopup = true },
            onDismissFilter = { showFilterPopup = false },
            onApplyFilter = { method, status, preset, dateFrom, dateTo ->
                viewModel.applyOwnerFilter(method, status, preset, dateFrom, dateTo)
            },
            onRefresh = viewModel::refresh,
            onLoadNextPage = viewModel::loadNextPage,
            onRetryLoadMore = viewModel::retryLoadMore,
            onShowDetail = viewModel::showDetail,
            onDismissDetail = viewModel::dismissDetail,
            onOpenReversal = viewModel::openReversal,
            onReversalReasonChanged = viewModel::onReversalReasonChanged,
            onDismissReversal = viewModel::dismissReversal,
            onSubmitReversal = viewModel::submitReversal,
            onDismissReversalReceipt = viewModel::dismissReversalReceipt,
            onBack = if (isCashier) (onBack ?: onReceivablesClick) else null,
            onDashboardClick = onDashboardClick,
            onFinanceClick = onReceivablesClick,
            onDismissFeedback = viewModel::clearFeedback
        )
    }

    if (!isCashier) {
        renderPaymentHistory()
        return
    }

    CashierOwnerScreenHost(
        userName = name,
        role = role,
        activeDestination = CashierDestination.ReceivablePayments,
        showPhoneBottomBar = true,
        onBack = onBack ?: onReceivablesClick,
        onLogout = onLogout,
        onDashboardClick = onDashboardClick,
        onReceivablesClick = onReceivablesClick,
        onCustomersClick = onCustomersClick,
        onReceivablePaymentsClick = {},
    ) {
        renderPaymentHistory()
    }
    return

    AdminDashboardShell(
        userName = name,
        role = role,
        activeDestination = AdminDestination.ReceivablePayments,
        pageTitle = "Pembayaran Piutang",
        onDashboardClick = onDashboardClick,
        onProductsClick = onProductsClick,
        onStockOpnameClick = onStockOpnameClick,
        onIncomingGoodsClick = onIncomingGoodsClick,
        onSupplierDebtsClick = onSupplierDebtsClick,
        onReceivablesClick = onReceivablesClick,
        onCustomersClick = onCustomersClick,
        onReportsClick = onReportsClick,
        onOperationalAuditClick = onOperationalAuditClick,
        onLogout = onLogout
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            RefreshableContent(
                isRefreshing = uiState.isLoading && uiState.payments.isNotEmpty(),
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                ReceivablePaymentHistoryScreen(
                    modifier = Modifier,
                    uiState = uiState,
                    onSearchChanged = viewModel::onSearchChanged,
                    onReceiverSearchChanged = viewModel::onReceiverSearchChanged,
                    onReceivableIdChanged = viewModel::onReceivableIdChanged,
                    onDateFromChanged = viewModel::onDateFromChanged,
                    onDateToChanged = viewModel::onDateToChanged,
                    onMethodFilterChanged = viewModel::onMethodFilterChanged,
                    onStatusFilterChanged = viewModel::onStatusFilterChanged,
                    onApplyFilters = viewModel::applyFilters,
                    onShowDetail = viewModel::showDetail,
                    onDismissDetail = viewModel::dismissDetail,
                    canReverse = AppAccessPolicy.can(role, AppCapability.REVERSE_RECEIVABLE_PAYMENTS),
                    onOpenReversal = viewModel::openReversal,
                    onReversalReasonChanged = viewModel::onReversalReasonChanged,
                    onDismissReversal = viewModel::dismissReversal,
                    onSubmitReversal = viewModel::submitReversal,
                    onPreviousPage = viewModel::previousPage,
                    onNextPage = viewModel::nextPage
                )
            }
            TopFloatingCapsule(
                message = uiState.message,
                error = uiState.errorMessage,
                onDismiss = viewModel::clearFeedback,
                modifier = Modifier.align(Alignment.TopCenter).zIndex(99f)
            )
        }
    }

    uiState.lastReversalReceipt?.let { receipt ->
        ReceivablePaymentReceiptDialog(receipt, viewModel::dismissReversalReceipt)
    }
}
