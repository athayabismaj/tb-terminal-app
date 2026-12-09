package com.tbterminal.app.ui.cashier.transactions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.data.model.CashTransactionDetail
import com.tbterminal.app.data.repository.CashReconciliationRepository
import com.tbterminal.app.data.repository.ManagerApprovalRepository
import com.tbterminal.app.ui.dashboard.cashier.CashierDestination
import com.tbterminal.app.ui.dashboard.cashier.CashierOwnerScreenHost
import com.tbterminal.app.ui.dashboard.owner.OwnerDetailStrukRoute

@Suppress("UNUSED_PARAMETER")
@Composable
fun CashierReceiptDetailScreen(
    name: String,
    role: String,
    transactionId: String,
    cashReconciliationRepository: CashReconciliationRepository,
    managerApprovalRepository: ManagerApprovalRepository,
    onBackClick: () -> Unit,
    onDashboardClick: () -> Unit,
    onPosClick: () -> Unit,
    onCashSessionClick: () -> Unit = {},
    onTransactionHistoryClick: () -> Unit = {},
    onStockCheckClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onLogout: () -> Unit,
    onReorderClick: (CashTransactionDetail) -> Unit = {},
    viewModel: CashierTransactionHistoryViewModel = viewModel(
        factory = CashierTransactionHistoryViewModel.factory(
            repository = cashReconciliationRepository,
            actorRole = role,
        )
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(transactionId) {
        viewModel.loadReceipt(transactionId)
    }

    CashierOwnerScreenHost(
        userName = name,
        role = role,
        activeDestination = CashierDestination.TransactionHistory,
        showPhoneBottomBar = false,
        onBack = onBackClick,
        onLogout = onLogout,
        onDashboardClick = onDashboardClick,
        onPosClick = onPosClick,
        onCashSessionClick = onCashSessionClick,
        onTransactionHistoryClick = onTransactionHistoryClick,
        onStockCheckClick = onStockCheckClick,
        onProfileClick = onProfileClick,
        onSettingsClick = onSettingsClick,
    ) {
        OwnerDetailStrukRoute(
            transactionId = transactionId,
            role = role,
            uiState = uiState,
            managerApprovalRepository = managerApprovalRepository,
            onBack = onBackClick,
            onRetry = { viewModel.loadReceipt(transactionId) },
            onCustomerClick = null,
            onShowPayDebt = viewModel::showPayDebtDialog,
            onHidePayDebt = viewModel::hidePayDebtDialog,
            onPayDebtAmountChanged = viewModel::onPayDebtAmountChanged,
            onPayDebtMethodChanged = viewModel::onPayDebtMethodChanged,
            onPayDebt = viewModel::payDebt,
            onShowVoid = viewModel::showVoidDialog,
            onHideVoid = viewModel::hideVoidDialog,
            onVoidReasonChanged = viewModel::onVoidReasonChanged,
            onSubmitVoid = viewModel::submitVoid,
            onShowRefund = viewModel::showRefundDialog,
            onHideRefund = viewModel::hideRefundDialog,
            onRefundReasonChanged = viewModel::onRefundReasonChanged,
            onRefundDispositionChanged = viewModel::onRefundDispositionChanged,
            onSubmitRefund = viewModel::submitRefund,
            onApprovalGranted = viewModel::onManagerApprovalGranted,
            onApprovalDismissed = viewModel::cancelManagerApproval,
            onClearFeedback = viewModel::clearFeedback,
            onDashboardClick = onDashboardClick,
            onProductsClick = onStockCheckClick,
            onSettingsClick = onSettingsClick,
            onReorderClick = onReorderClick,
        )
    }
}
