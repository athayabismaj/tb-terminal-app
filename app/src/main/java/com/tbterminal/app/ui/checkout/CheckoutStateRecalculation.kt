package com.tbterminal.app.ui.checkout

import com.tbterminal.app.data.model.CheckoutDiscount
import com.tbterminal.app.ui.common.parseWholeRupiahInput
import com.tbterminal.app.ui.common.toWholeRupiahInputText
import java.math.BigDecimal

internal fun CheckoutUiState.recalculateCheckoutState(
    items: List<CartItem>,
    discount: CheckoutDiscount?,
    deliveryFeeAmount: BigDecimal = if (isDeliveryEnabled) deliveryFee else BigDecimal.ZERO,
    preserveAmbiguousCheckout: Boolean = false,
): CheckoutUiState {
    val repricedItems = repriceCartItemsForCheckout(
        items = items,
        isContractorCustomer = selectedCustomer?.isContractor == true,
    )
    val totals = estimateCheckoutTotals(repricedItems, discount)
    val taxCalc = estimateTaxCalculation(
        netGoodsTotal = totals.netTotal,
        taxEnabled = taxEnabled,
        taxRate = taxRate,
        taxMode = taxMode,
        taxLabel = taxLabel,
    )
    val totalBeforeRounding = taxCalc.totalWithTax.add(deliveryFeeAmount).coerceAtLeast(BigDecimal.ZERO)
    val hasCashPayment = if (isSplitPaymentEnabled) {
        splitPaymentLines.any {
            it.method == PaymentMethod.TUNAI &&
                (parseWholeRupiahInput(it.amountInput) ?: BigDecimal.ZERO) > BigDecimal.ZERO
        }
    } else {
        selectedPaymentMethod == PaymentMethod.TUNAI
    }
    val roundingCalc = estimateCashRoundingCalculation(
        totalBeforeRounding = totalBeforeRounding,
        hasCashPayment = hasCashPayment,
        roundingUnit = cashRoundingUnit,
        roundingRule = cashRoundingRule,
    )
    val calculatedFinalTotal = roundingCalc.finalTotal
    return copy(
        cartItems = repricedItems,
        subtotal = totals.grossSubtotal,
        itemDiscountTotal = totals.itemDiscountTotal,
        transactionDiscount = discount,
        transactionDiscountAmount = totals.transactionDiscountAmount,
        totalDiscount = totals.totalDiscountAmount,
        taxableBase = taxCalc.taxableBase,
        taxAmount = taxCalc.taxAmount,
        roundingAmount = roundingCalc.roundingAmount,
        finalTotal = calculatedFinalTotal,
        checkoutPreview = null,
        approvedManagerApprovalId = null,
        hasAmbiguousCheckout = if (preserveAmbiguousCheckout) hasAmbiguousCheckout else false,
        isPreviewLoading = false,
        amountPaidInput = when (selectedPaymentMethod) {
            PaymentMethod.HUTANG -> "0"
            PaymentMethod.DP -> amountPaidInput
            else -> calculatedFinalTotal.toWholeRupiahInputText()
        },
        errorEvent = null,
    )
}
