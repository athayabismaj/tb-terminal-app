package com.tbterminal.app.ui.checkout

import com.tbterminal.app.data.model.CheckoutPreview
import com.tbterminal.app.data.model.CheckoutPreviewCommand
import com.tbterminal.app.data.model.CheckoutSubmitItem
import com.tbterminal.app.data.repository.v1.CheckoutV1Errors
import com.tbterminal.app.data.repository.v1.CheckoutV1PaymentMapper
import com.tbterminal.app.ui.common.toWholeRupiahInputText

internal enum class CheckoutPreviewDecision {
    FINAL_CHECKOUT,
    MANAGER_APPROVAL,
}

internal fun CheckoutPreview.nextStep(): CheckoutPreviewDecision =
    if (approvalRequired) CheckoutPreviewDecision.MANAGER_APPROVAL
    else CheckoutPreviewDecision.FINAL_CHECKOUT

internal fun CheckoutUiState.canStartCheckout(): Boolean = !isLoading && !isPreviewLoading

internal fun requiresFreshDiscountPreview(errorCode: String): Boolean = errorCode in setOf(
    "DISCOUNT_APPROVAL_SCOPE_MISMATCH",
    "MANAGER_APPROVAL_SCOPE_MISMATCH",
    "MANAGER_APPROVAL_EXPIRED",
    "MANAGER_APPROVAL_ALREADY_USED",
    "INVALID_DISCOUNT",
    "DISCOUNT_EXCEEDS_AMOUNT",
) || errorCode in CheckoutV1Errors.FRESH_PREVIEW_CODES

/**
 * Preview v1 butuh paymentType + hasCashPayment agar total (pembulatan tunai, aturan kredit/DP)
 * sama persis dengan checkout; total itu dikirim balik sebagai `expectedTotal`.
 */
internal fun CheckoutUiState.buildPreviewCommand(
    items: List<CheckoutSubmitItem>,
    paymentMethod: PaymentMethod,
): CheckoutPreviewCommand {
    val methodValue = if (isSplitPaymentEnabled) {
        if (isSplitDpMode) PaymentMethod.DP.apiValue() else ""
    } else {
        paymentMethod.apiValue()
    }
    val (paymentType, hasCash) = CheckoutV1PaymentMapper.previewHints(
        paymentMethod = methodValue,
        splitMethods = splitPaymentLines.map { it.method.apiValue() }.takeIf { isSplitPaymentEnabled },
    )
    return CheckoutPreviewCommand(
        items = items,
        transactionDiscount = transactionDiscount,
        customerId = selectedCustomer?.id,
        paymentType = paymentType,
        hasCashPayment = hasCash,
    )
}

internal fun CheckoutUiState.withAuthoritativePreview(preview: CheckoutPreview): CheckoutUiState = copy(
    subtotal = preview.grossSubtotal,
    itemDiscountTotal = preview.itemDiscountTotal,
    transactionDiscountAmount = preview.transactionDiscountAmount,
    totalDiscount = preview.totalDiscountAmount,
    finalTotal = preview.netTotal,
    checkoutPreview = preview,
    approvedManagerApprovalId = null,
    hasAmbiguousCheckout = false,
    amountPaidInput = when (selectedPaymentMethod) {
        PaymentMethod.HUTANG -> "0"
        PaymentMethod.DP -> amountPaidInput
        // Uang tunai kasir dipertahankan bila cukup (kembalian tidak hilang saat preview ulang).
        PaymentMethod.TUNAI -> amountPaidInput
            .takeIf { typed -> typed.toBigDecimalOrNull()?.let { it >= preview.netTotal } == true }
            ?: preview.netTotal.toWholeRupiahInputText()
        else -> preview.netTotal.toWholeRupiahInputText()
    },
    isPreviewLoading = false,
    errorEvent = null,
    priceChangeNotice = null,
)
