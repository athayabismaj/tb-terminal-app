package com.tbterminal.app.ui.dashboard.owner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tbterminal.app.data.model.ManagerApprovalGrant
import com.tbterminal.app.data.model.RefundDisposition
import com.tbterminal.app.data.repository.ManagerApprovalRepository
import com.tbterminal.app.ui.auth.AlertType
import com.tbterminal.app.ui.auth.AppAlert
import com.tbterminal.app.ui.auth.DotsPattern
import com.tbterminal.app.ui.auth.RingsPattern
import com.tbterminal.app.ui.cashier.transactions.CashierPayDebtDialog
import com.tbterminal.app.ui.cashier.transactions.CashierTransactionHistoryUiState
import com.tbterminal.app.ui.cashier.transactions.TransactionActionDialogs
import com.tbterminal.app.ui.cashier.transactions.transactionActionAccess
import com.tbterminal.app.ui.components.TopFloatingCapsule
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import com.tbterminal.app.ui.salestransactions.CetakStrukPreviewDialog
import com.tbterminal.app.ui.salestransactions.DeliveryOrderScreen
import com.tbterminal.app.ui.salestransactions.WhatsAppReceiptDialog
import com.tbterminal.app.ui.salestransactions.WhatsAppReceiptHelper
import com.tbterminal.app.ui.salestransactions.printTransactionReceiptPdf
import com.tbterminal.app.ui.salestransactions.shareReceiptText
import com.tbterminal.app.ui.theme.Brand
import com.tbterminal.app.ui.theme.ChipBg
import com.tbterminal.app.ui.theme.FieldErrorColor
import com.tbterminal.app.ui.theme.Ink
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OnBrand
import com.tbterminal.app.ui.theme.OwnerAmberInk
import com.tbterminal.app.ui.theme.OwnerBorder
import com.tbterminal.app.ui.theme.OwnerDivider
import com.tbterminal.app.ui.theme.SurfaceWhite
import com.tbterminal.app.ui.theme.TbterminalappTheme
import java.math.BigDecimal

private val OWNER_DETAIL_RECEIPT_TABLET_BREAKPOINT = 840.dp
private val ReceiptAmberBorderColor = Color(0xFFE5C77B)
private val ReceiptDangerBorderColor = Color(0xFFF5C6D3)

private data class DetailStrukActionState(
    val isReady: Boolean,
    val showPayDebt: Boolean,
    val canVoid: Boolean,
    val canRefund: Boolean,
    val isVoided: Boolean,
    val remainingAmount: BigDecimal,
    val isServerActionsDisabled: Boolean,
    val serverActionsDisabledMessage: String?
)

private fun resolveDetailStrukActionState(
    role: String,
    uiState: CashierTransactionHistoryUiState,
    breakdown: OwnerReceiptBreakdown?
): DetailStrukActionState {
    val tx = uiState.selectedTransaction
    if (tx == null || breakdown == null) {
        return DetailStrukActionState(
            isReady = false,
            showPayDebt = false,
            canVoid = false,
            canRefund = false,
            isVoided = false,
            remainingAmount = BigDecimal.ZERO,
            isServerActionsDisabled = false,
            serverActionsDisabledMessage = null
        )
    }
    val canAcceptPayment = role.equals("KASIR", ignoreCase = true) || role.equals("OWNER", ignoreCase = true)
    val showPayDebt = !breakdown.statusStyle.isVoided &&
        !breakdown.statusStyle.isRefunded &&
        breakdown.rawRemainingAmount > BigDecimal.ZERO &&
        canAcceptPayment
    val access = transactionActionAccess(role, tx.status, tx.type)
    return DetailStrukActionState(
        isReady = true,
        showPayDebt = showPayDebt,
        canVoid = access.canVoid,
        canRefund = access.canRefund,
        isVoided = breakdown.statusStyle.isVoided,
        remainingAmount = breakdown.rawRemainingAmount,
        isServerActionsDisabled = uiState.isServerActionsDisabled,
        serverActionsDisabledMessage = uiState.serverActionsDisabledMessage
    )
}

@Composable
internal fun OwnerDetailStrukRoute(
    transactionId: String,
    role: String,
    uiState: CashierTransactionHistoryUiState,
    managerApprovalRepository: ManagerApprovalRepository,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCustomerClick: ((String) -> Unit)? = null,
    onShowPayDebt: () -> Unit,
    onHidePayDebt: () -> Unit,
    onPayDebtAmountChanged: (String) -> Unit,
    onPayDebtMethodChanged: (String) -> Unit,
    onPayDebt: () -> Unit,
    onShowVoid: () -> Unit,
    onHideVoid: () -> Unit,
    onVoidReasonChanged: (String) -> Unit,
    onSubmitVoid: () -> Unit,
    onShowRefund: () -> Unit,
    onHideRefund: () -> Unit,
    onRefundReasonChanged: (String) -> Unit,
    onRefundDispositionChanged: (RefundDisposition) -> Unit,
    onSubmitRefund: () -> Unit,
    onApprovalGranted: (ManagerApprovalGrant) -> Unit,
    onApprovalDismissed: () -> Unit,
    onClearFeedback: () -> Unit,
    onDashboardClick: () -> Unit = {},
    onProductsClick: () -> Unit = {},
    onReceivablesClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val destinationNavigator = LocalAdminDestinationNavigator.current

    fun handleNavSelect(destination: DashboardNavDestination) {
        when (destination) {
            DashboardNavDestination.BERANDA ->
                destinationNavigator?.invoke(AdminDestination.Dashboard) ?: onDashboardClick()
            DashboardNavDestination.TRANSAKSI ->
                destinationNavigator?.invoke(AdminDestination.TransactionsHub) ?: onBack()
            DashboardNavDestination.KEUANGAN ->
                destinationNavigator?.invoke(AdminDestination.FinanceHub) ?: onReceivablesClick()
            DashboardNavDestination.STOK ->
                destinationNavigator?.invoke(AdminDestination.StockHub) ?: onProductsClick()
            DashboardNavDestination.MENU ->
                destinationNavigator?.invoke(AdminDestination.MoreHub) ?: onSettingsClick()
        }
    }

    OwnerDetailStrukHost(
        transactionId = transactionId,
        role = role,
        uiState = uiState,
        onBack = onBack,
        onRetry = onRetry,
        onCustomerClick = onCustomerClick,
        onShowPayDebt = onShowPayDebt,
        onHidePayDebt = onHidePayDebt,
        onPayDebtAmountChanged = onPayDebtAmountChanged,
        onPayDebtMethodChanged = onPayDebtMethodChanged,
        onPayDebt = onPayDebt,
        onShowVoid = onShowVoid,
        onShowRefund = onShowRefund,
        onClearFeedback = onClearFeedback,
        onNavSelect = ::handleNavSelect
    )

    TransactionActionDialogs(
        state = uiState,
        managerApprovalRepository = managerApprovalRepository,
        onDismissVoid = onHideVoid,
        onVoidReasonChanged = onVoidReasonChanged,
        onConfirmVoid = onSubmitVoid,
        onDismissRefund = onHideRefund,
        onRefundReasonChanged = onRefundReasonChanged,
        onRefundDispositionChanged = onRefundDispositionChanged,
        onConfirmRefund = onSubmitRefund,
        onApprovalGranted = onApprovalGranted,
        onApprovalDismissed = onApprovalDismissed,
    )
}

@Composable
internal fun OwnerDetailStrukHost(
    transactionId: String,
    role: String,
    uiState: CashierTransactionHistoryUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCustomerClick: ((String) -> Unit)?,
    onShowPayDebt: () -> Unit,
    onHidePayDebt: () -> Unit,
    onPayDebtAmountChanged: (String) -> Unit,
    onPayDebtMethodChanged: (String) -> Unit,
    onPayDebt: () -> Unit,
    onShowVoid: () -> Unit,
    onShowRefund: () -> Unit,
    onClearFeedback: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit
) {
    val context = LocalContext.current
    var copiedReceiptValue by remember { mutableStateOf<String?>(null) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }
    var showDeliveryOrderPage by rememberSaveable { mutableStateOf(false) }

    fun handleCopyReceiptNo(rawReceipt: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Nomor Struk", rawReceipt))
        copiedReceiptValue = rawReceipt
    }

    val selectedTx = uiState.selectedTransaction

    if (showDeliveryOrderPage && selectedTx != null) {
        DeliveryOrderScreen(
            transaction = selectedTx,
            role = role,
            showOwnerNavRail = true,
            onNavSelect = onNavSelect,
            onBack = { showDeliveryOrderPage = false }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        OwnerDetailStrukScreen(
            transactionId = transactionId,
            role = role,
            uiState = uiState,
            onBack = onBack,
            onRetry = onRetry,
            onCopyReceiptNo = ::handleCopyReceiptNo,
            onCustomerClick = onCustomerClick,
            onPrintClick = { showPrintDialog = true },
            onWhatsAppClick = { showWhatsAppDialog = true },
            onPrintPdfClick = {
                selectedTx?.let { printTransactionReceiptPdf(context, it) }
            },
            onDeliveryOrderClick = { showDeliveryOrderPage = true },
            onShareClick = {
                selectedTx?.let { shareReceiptText(context, it) }
            },
            onShowPayDebt = onShowPayDebt,
            onShowVoid = onShowVoid,
            onShowRefund = onShowRefund,
            onNavSelect = onNavSelect
        )

        TopFloatingCapsule(
            message = uiState.receiptMessage,
            error = if (uiState.selectedTransaction != null) uiState.errorMessage else null,
            onDismiss = onClearFeedback,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(99f)
        )

        AppAlert(
            type = AlertType.Success,
            title = "Nomor struk disalin",
            message = copiedReceiptValue.orEmpty(),
            visible = copiedReceiptValue != null,
            onDismiss = { copiedReceiptValue = null },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("detail-receipt-copy-toast")
        )
    }

    if (showPrintDialog && selectedTx != null) {
        CetakStrukPreviewDialog(
            transaction = selectedTx,
            onDismiss = { showPrintDialog = false }
        )
    }

    if (showWhatsAppDialog && selectedTx != null) {
        WhatsAppReceiptDialog(
            transaction = selectedTx,
            onDismissRequest = { showWhatsAppDialog = false },
            onSend = { phone ->
                showWhatsAppDialog = false
                WhatsAppReceiptHelper.sendViaWhatsApp(context, selectedTx, phone)
            }
        )
    }

    if (uiState.isPayDebtDialogOpen) {
        CashierPayDebtDialog(
            state = uiState,
            onDismiss = onHidePayDebt,
            onAmountChanged = onPayDebtAmountChanged,
            onMethodChanged = onPayDebtMethodChanged,
            onConfirm = onPayDebt
        )
    }
}

@Composable
internal fun OwnerDetailStrukScreen(
    transactionId: String,
    role: String,
    uiState: CashierTransactionHistoryUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCopyReceiptNo: (String) -> Unit,
    onCustomerClick: ((String) -> Unit)?,
    onPrintClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onPrintPdfClick: () -> Unit,
    onDeliveryOrderClick: () -> Unit,
    onShareClick: () -> Unit,
    onShowPayDebt: () -> Unit,
    onShowVoid: () -> Unit,
    onShowRefund: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val breakdown = remember(uiState.selectedTransaction) {
        uiState.selectedTransaction?.let(::resolveOwnerReceiptBreakdown)
    }
    val actionState = remember(role, uiState, breakdown) {
        resolveDetailStrukActionState(role = role, uiState = uiState, breakdown = breakdown)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceWhite)
    ) {
        val isTablet = maxWidth >= OWNER_DETAIL_RECEIPT_TABLET_BREAKPOINT
        if (isTablet) {
            TabletDetailStrukLayout(
                transactionId = transactionId,
                uiState = uiState,
                breakdown = breakdown,
                actionState = actionState,
                onBack = onBack,
                onRetry = onRetry,
                onCopyReceiptNo = onCopyReceiptNo,
                onCustomerClick = onCustomerClick,
                onPrintClick = onPrintClick,
                onWhatsAppClick = onWhatsAppClick,
                onPrintPdfClick = onPrintPdfClick,
                onDeliveryOrderClick = onDeliveryOrderClick,
                onShareClick = onShareClick,
                onShowPayDebt = onShowPayDebt,
                onShowVoid = onShowVoid,
                onShowRefund = onShowRefund,
                onNavSelect = onNavSelect
            )
        } else {
            PhoneDetailStrukLayout(
                transactionId = transactionId,
                uiState = uiState,
                breakdown = breakdown,
                actionState = actionState,
                onBack = onBack,
                onRetry = onRetry,
                onCopyReceiptNo = onCopyReceiptNo,
                onCustomerClick = onCustomerClick,
                onPrintClick = onPrintClick,
                onWhatsAppClick = onWhatsAppClick,
                onPrintPdfClick = onPrintPdfClick,
                onDeliveryOrderClick = onDeliveryOrderClick,
                onShareClick = onShareClick,
                onShowPayDebt = onShowPayDebt,
                onShowVoid = onShowVoid,
                onShowRefund = onShowRefund
            )
        }
    }
}

@Composable
private fun PhoneDetailStrukLayout(
    transactionId: String,
    uiState: CashierTransactionHistoryUiState,
    breakdown: OwnerReceiptBreakdown?,
    actionState: DetailStrukActionState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCopyReceiptNo: (String) -> Unit,
    onCustomerClick: ((String) -> Unit)?,
    onPrintClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onPrintPdfClick: () -> Unit,
    onDeliveryOrderClick: () -> Unit,
    onShareClick: () -> Unit,
    onShowPayDebt: () -> Unit,
    onShowVoid: () -> Unit,
    onShowRefund: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val viewportHeightPx = with(LocalDensity.current) { maxHeight.roundToPx() }
            val overlapPx = with(LocalDensity.current) { 28.dp.roundToPx() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Layout(
                    content = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brand)
                                .clipToBounds()
                        ) {
                            Box(modifier = Modifier.matchParentSize()) {
                                RingsPattern(
                                    radii = listOf(50.dp, 95.dp, 140.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .wrapContentSize(align = Alignment.TopEnd, unbounded = true)
                                        .offset(x = 90.dp, y = (-90).dp)
                                        .size(300.dp)
                                )

                                DotsPattern(
                                    dotRadius = 1.5.dp,
                                    step = 20.dp,
                                    maskAtBottomRight = true,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(width = 190.dp, height = 110.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 56.dp)
                            ) {
                                DetailStrukTopBar(onBack = onBack)

                                Spacer(modifier = Modifier.height(16.dp))

                                ReceiptDetailHeroHeader(
                                    transaction = uiState.selectedTransaction,
                                    breakdown = breakdown,
                                    isLoading = uiState.isReceiptLoading,
                                    onCopyReceiptNo = onCopyReceiptNo,
                                    isTablet = false
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                                .background(SurfaceWhite)
                                .let { if (!actionState.isReady) it.navigationBarsPadding() else it }
                                .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 28.dp)
                        ) {
                            DetailStrukSheetContent(
                                transactionId = transactionId,
                                uiState = uiState,
                                breakdown = breakdown,
                                actionState = actionState,
                                onRetry = onRetry,
                                onCustomerClick = onCustomerClick,
                                onWhatsAppClick = onWhatsAppClick,
                                onPrintPdfClick = onPrintPdfClick,
                                onDeliveryOrderClick = onDeliveryOrderClick,
                                onShareClick = onShareClick,
                                onShowVoid = onShowVoid,
                                onShowRefund = onShowRefund
                            )
                        }
                    }
                ) { measurables, constraints ->
                    val headerPlaceable = measurables[0].measure(
                        constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                    )
                    val minPanelHeight = (viewportHeightPx - (headerPlaceable.height - overlapPx)).coerceAtLeast(0)
                    val panelPlaceable = measurables[1].measure(
                        constraints.copy(minHeight = minPanelHeight, maxHeight = Constraints.Infinity)
                    )
                    val totalHeight = (headerPlaceable.height - overlapPx + panelPlaceable.height)
                        .coerceAtLeast(headerPlaceable.height)
                    layout(constraints.maxWidth, totalHeight) {
                        headerPlaceable.placeRelative(0, 0)
                        panelPlaceable.placeRelative(0, headerPlaceable.height - overlapPx)
                    }
                }
            }
        }

        if (actionState.isReady) {
            DetailStrukBottomBar(
                actionState = actionState,
                onPrintClick = onPrintClick,
                onShowPayDebt = onShowPayDebt,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier.navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun TabletDetailStrukLayout(
    transactionId: String,
    uiState: CashierTransactionHistoryUiState,
    breakdown: OwnerReceiptBreakdown?,
    actionState: DetailStrukActionState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCopyReceiptNo: (String) -> Unit,
    onCustomerClick: ((String) -> Unit)?,
    onPrintClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onPrintPdfClick: () -> Unit,
    onDeliveryOrderClick: () -> Unit,
    onShareClick: () -> Unit,
    onShowPayDebt: () -> Unit,
    onShowVoid: () -> Unit,
    onShowRefund: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
    ) {
        OwnerTabletNavRail(
            activeDestination = DashboardNavDestination.TRANSAKSI,
            onNavSelect = onNavSelect
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(432.dp)
                    .fillMaxHeight()
                    .background(Brand)
                    .clipToBounds()
            ) {
                RingsPattern(
                    radii = listOf(50.dp, 95.dp, 140.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .wrapContentSize(align = Alignment.TopEnd, unbounded = true)
                        .offset(x = 90.dp, y = (-90).dp)
                        .size(300.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, top = 40.dp, end = 56.dp, bottom = 40.dp)
                ) {
                    DetailStrukTopBar(onBack = onBack)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        ReceiptDetailHeroHeader(
                            transaction = uiState.selectedTransaction,
                            breakdown = breakdown,
                            isLoading = uiState.isReceiptLoading,
                            onCopyReceiptNo = onCopyReceiptNo,
                            isTablet = true
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(start = 400.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp))
                    .background(SurfaceWhite)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 64.dp, top = 32.dp, end = 32.dp, bottom = 28.dp)
                ) {
                    DetailStrukSheetContent(
                        transactionId = transactionId,
                        uiState = uiState,
                        breakdown = breakdown,
                        actionState = actionState,
                        onRetry = onRetry,
                        onCustomerClick = onCustomerClick,
                        onWhatsAppClick = onWhatsAppClick,
                        onPrintPdfClick = onPrintPdfClick,
                        onDeliveryOrderClick = onDeliveryOrderClick,
                        onShareClick = onShareClick,
                        onShowVoid = onShowVoid,
                        onShowRefund = onShowRefund
                    )
                }

                if (actionState.isReady) {
                    DetailStrukBottomBar(
                        actionState = actionState,
                        onPrintClick = onPrintClick,
                        onShowPayDebt = onShowPayDebt,
                        contentPadding = PaddingValues(start = 64.dp, top = 12.dp, end = 32.dp, bottom = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailStrukSheetContent(
    transactionId: String,
    uiState: CashierTransactionHistoryUiState,
    breakdown: OwnerReceiptBreakdown?,
    actionState: DetailStrukActionState,
    onRetry: () -> Unit,
    onCustomerClick: ((String) -> Unit)?,
    onWhatsAppClick: () -> Unit,
    onPrintPdfClick: () -> Unit,
    onDeliveryOrderClick: () -> Unit,
    onShareClick: () -> Unit,
    onShowVoid: () -> Unit,
    onShowRefund: () -> Unit
) {
    when {
        uiState.isReceiptLoading && uiState.selectedTransaction == null -> DetailStrukSkeleton()
        uiState.selectedTransaction == null -> DetailStrukErrorBlock(
            message = uiState.errorMessage ?: "Struk $transactionId belum dapat dimuat.",
            onRetry = onRetry
        )
        breakdown != null -> {
            val transaction = uiState.selectedTransaction
            if (!uiState.offlineDataLabel.isNullOrBlank()) {
                OwnerReceiptNoticeBanner(
                    text = uiState.offlineDataLabel,
                    modifier = Modifier.testTag("receipt-offline-label")
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            DetailStrukQuickActionStrip(
                onWhatsAppClick = onWhatsAppClick,
                onPrintPdfClick = onPrintPdfClick,
                onDeliveryOrderClick = onDeliveryOrderClick,
                onShareClick = onShareClick
            )

            val showOfflineActionWarning = actionState.isServerActionsDisabled &&
                !actionState.serverActionsDisabledMessage.isNullOrBlank() &&
                (actionState.showPayDebt || actionState.canVoid || actionState.canRefund)
            if (showOfflineActionWarning) {
                Spacer(modifier = Modifier.height(14.dp))
                OwnerReceiptNoticeBanner(
                    text = actionState.serverActionsDisabledMessage.orEmpty(),
                    modifier = Modifier.testTag("receipt-server-actions-disabled-note")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            ReceiptHairlineDivider()
            Spacer(modifier = Modifier.height(20.dp))

            ReceiptInfoSection(
                transaction = transaction,
                breakdown = breakdown,
                onCustomerClick = onCustomerClick
            )

            if (breakdown.deliveryInfo.isDelivery) {
                ReceiptDeliverySection(deliveryInfo = breakdown.deliveryInfo)
            }

            Spacer(modifier = Modifier.height(32.dp))

            ReceiptLineItemsSection(
                items = transaction.items,
                summaryLabel = breakdown.itemSummaryLabel
            )

            Spacer(modifier = Modifier.height(32.dp))

            ReceiptPaymentBreakdownSection(
                transaction = transaction,
                breakdown = breakdown
            )

            if (breakdown.statusStyle.isVoided || !transaction.voidReason.isNullOrBlank()) {
                ReceiptVoidSection(transaction = transaction)
            }

            uiState.refundResult?.takeIf { it.transactionId == transaction.id }?.let { refund ->
                ReceiptRefundSection(refund = refund)
            }

            if (actionState.canVoid || actionState.canRefund) {
                Spacer(modifier = Modifier.height(32.dp))
                DetailStrukCorrectionSection(
                    canVoid = actionState.canVoid,
                    canRefund = actionState.canRefund,
                    isServerActionsDisabled = actionState.isServerActionsDisabled,
                    onShowVoid = onShowVoid,
                    onShowRefund = onShowRefund
                )
            }
        }
    }
}

@Composable
private fun OwnerReceiptNoticeBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ChipBg)
            .border(1.dp, OwnerBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OwnerVectorIcon(
            imageVector = OwnerIcons.AlertCircle,
            tint = Muted,
            size = 20.dp
        )
        Text(
            text = text,
            style = ownerTextStyle(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
                color = Muted
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DetailStrukBottomBar(
    actionState: DetailStrukActionState,
    onPrintClick: () -> Unit,
    onShowPayDebt: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(OwnerDivider)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!actionState.showPayDebt) {
                Button(
                    onClick = onPrintClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("receipt-action-print"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Print,
                        contentDescription = null,
                        tint = OnBrand,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (actionState.isVoided) "Cetak struk void" else "Cetak struk",
                        style = ownerTextStyle(
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnBrand
                        ),
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onPrintClick,
                    modifier = Modifier
                        .weight(0.43f)
                        .fillMaxHeight()
                        .heightIn(min = 52.dp)
                        .testTag("receipt-action-print"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, OwnerBorder),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Print,
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Cetak struk",
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                val debtLabelColor = if (actionState.isServerActionsDisabled) Muted else OwnerAmberInk
                val debtAmountColor = if (actionState.isServerActionsDisabled) Muted else Ink
                OutlinedButton(
                    onClick = onShowPayDebt,
                    enabled = !actionState.isServerActionsDisabled,
                    modifier = Modifier
                        .weight(0.57f)
                        .fillMaxHeight()
                        .heightIn(min = 52.dp)
                        .testTag("receipt-action-pay-debt"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (actionState.isServerActionsDisabled) OwnerBorder else ReceiptAmberBorderColor
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceWhite,
                        disabledContainerColor = ChipBg
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = debtLabelColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Terima pelunasan",
                            style = ownerTextStyle(
                                fontSize = 13.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = debtLabelColor
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatRupiahWhole(actionState.remainingAmount),
                            style = ownerTextStyle(
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = debtAmountColor,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStrukCorrectionSection(
    canVoid: Boolean,
    canRefund: Boolean,
    isServerActionsDisabled: Boolean,
    onShowVoid: () -> Unit,
    onShowRefund: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Koreksi transaksi",
            style = ownerTextStyle(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (canVoid) {
                OwnerReceiptDangerButton(
                    label = "Batal / Void",
                    icon = Icons.Outlined.Delete,
                    enabled = !isServerActionsDisabled,
                    onClick = onShowVoid,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt-action-void")
                )
            }
            if (canRefund) {
                OwnerReceiptDangerButton(
                    label = "Refund barang",
                    icon = Icons.AutoMirrored.Outlined.AssignmentReturn,
                    enabled = !isServerActionsDisabled,
                    onClick = onShowRefund,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt-action-refund")
                )
            }
        }
    }
}

@Composable
private fun OwnerReceiptDangerButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = if (enabled) FieldErrorColor else Muted
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (enabled) ReceiptDangerBorderColor else OwnerBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceWhite,
            disabledContainerColor = ChipBg
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = ownerTextStyle(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun OwnerDetailStrukPhonePreview() {
    val sample = sampleReferenceReceiptLunas()
    TbterminalappTheme {
        OwnerDetailStrukScreen(
            transactionId = sample.id,
            role = "OWNER",
            uiState = CashierTransactionHistoryUiState(selectedTransaction = sample),
            onBack = {},
            onRetry = {},
            onCopyReceiptNo = {},
            onCustomerClick = {},
            onPrintClick = {},
            onWhatsAppClick = {},
            onPrintPdfClick = {},
            onDeliveryOrderClick = {},
            onShareClick = {},
            onShowPayDebt = {},
            onShowVoid = {},
            onShowRefund = {},
            onNavSelect = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun OwnerDetailStrukHutangPhonePreview() {
    val sample = sampleReferenceReceiptHutang()
    TbterminalappTheme {
        OwnerDetailStrukScreen(
            transactionId = sample.id,
            role = "OWNER",
            uiState = CashierTransactionHistoryUiState(selectedTransaction = sample),
            onBack = {},
            onRetry = {},
            onCopyReceiptNo = {},
            onCustomerClick = {},
            onPrintClick = {},
            onWhatsAppClick = {},
            onPrintPdfClick = {},
            onDeliveryOrderClick = {},
            onShareClick = {},
            onShowPayDebt = {},
            onShowVoid = {},
            onShowRefund = {},
            onNavSelect = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 1024, heightDp = 768)
@Composable
internal fun OwnerDetailStrukTabletPreview() {
    val sample = sampleReferenceReceiptLunas()
    TbterminalappTheme {
        OwnerDetailStrukScreen(
            transactionId = sample.id,
            role = "OWNER",
            uiState = CashierTransactionHistoryUiState(selectedTransaction = sample),
            onBack = {},
            onRetry = {},
            onCopyReceiptNo = {},
            onCustomerClick = {},
            onPrintClick = {},
            onWhatsAppClick = {},
            onPrintPdfClick = {},
            onDeliveryOrderClick = {},
            onShareClick = {},
            onShowPayDebt = {},
            onShowVoid = {},
            onShowRefund = {},
            onNavSelect = {}
        )
    }
}
