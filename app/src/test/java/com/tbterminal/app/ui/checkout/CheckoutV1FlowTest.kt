package com.tbterminal.app.ui.checkout

import com.tbterminal.app.data.local.receipt.AllocatedReceiptNumber
import com.tbterminal.app.data.model.CheckoutDiscount
import com.tbterminal.app.data.model.CheckoutPreview
import com.tbterminal.app.data.model.CheckoutSubmitCommand
import com.tbterminal.app.data.model.CheckoutSubmitItem
import com.tbterminal.app.data.model.DiscountType
import java.math.BigDecimal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckoutV1FlowTest {
    private val command = CheckoutSubmitCommand(
        idempotencyKey = "idem-1",
        items = listOf(CheckoutSubmitItem("p-1", BigDecimal.ONE)),
        paymentMethod = "tunai",
        amountPaid = "10000",
        receiptNumber = "TRX-09122026-01-007",
        receiptIssuedAt = "2026-12-09T10:00:00+07:00",
    )

    private fun allocation(number: String) = AllocatedReceiptNumber(number, "01", "09122026", 9, 0L, "2026-12-09T10:01:00+07:00")

    @Test
    fun receiptConflict_reissuesNewNumber_withSameIdempotencyKey() = runBlocking {
        var recoveredFrom: String? = null
        val reissued = reissueReceiptAfterConflict(
            command,
            recover = { recoveredFrom = it },
            allocate = { allocation("TRX-09122026-01-009") },
        )!!
        assertEquals("TRX-09122026-01-007", recoveredFrom)
        assertEquals("idem-1", reissued.idempotencyKey)
        assertEquals("TRX-09122026-01-009", reissued.receiptNumber)
        assertEquals("2026-12-09T10:01:00+07:00", reissued.receiptIssuedAt)
    }

    @Test
    fun receiptConflict_withoutNewNumber_givesUp() = runBlocking {
        assertNull(reissueReceiptAfterConflict(command, recover = {}, allocate = { null }))
        assertNull(reissueReceiptAfterConflict(command, recover = {}, allocate = { allocation("TRX-09122026-01-007") }))
        assertNull(reissueReceiptAfterConflict(command, recover = { error("offline") }, allocate = { error("offline") }))
    }

    @Test
    fun catalogDiscount_isNotSentAsManualDiscount() {
        val promo = CheckoutDiscount(DiscountType.FIXED_AMOUNT, BigDecimal("3000"))
        val manual = CheckoutDiscount(DiscountType.PERCENTAGE, BigDecimal("5"))
        val result = resolveOnlineCheckoutItems(
            listOf(
                CartItem("p-1", "Semen", BigDecimal("65000"), 2, discountRequest = promo, isMasterDiscountApplied = true),
                CartItem("p-2", "Pasir", BigDecimal("10000"), 1, discountRequest = manual),
            )
        ) as OnlineCheckoutItemsResult.Success
        assertNull(result.items[0].discountRequest)
        assertEquals(manual, result.items[1].discountRequest)
    }

    @Test
    fun previewCommand_carriesPaymentTypeAndCash() {
        val items = listOf(CheckoutSubmitItem("p-1", BigDecimal.ONE))
        val cash = CheckoutUiState().buildPreviewCommand(items, PaymentMethod.TUNAI)
        assertEquals("PAID", cash.paymentType)
        assertTrue(cash.hasCashPayment)
        val credit = CheckoutUiState().buildPreviewCommand(items, PaymentMethod.HUTANG)
        assertEquals("CREDIT", credit.paymentType)
        val split = CheckoutUiState(
            isSplitPaymentEnabled = true,
            splitPaymentLines = listOf(SplitPaymentLineUi(method = PaymentMethod.TRANSFER), SplitPaymentLineUi(method = PaymentMethod.QRIS)),
        ).buildPreviewCommand(items, PaymentMethod.TUNAI)
        assertEquals("PAID" to false, split.paymentType to split.hasCashPayment)
    }

    @Test
    fun authoritativePreview_keepsTypedCashAmount() {
        val preview = CheckoutPreview(
            checkoutAttemptId = "a", discountFingerprint = "", items = emptyList(),
            grossSubtotal = BigDecimal("187500"), itemDiscountTotal = BigDecimal.ZERO,
            transactionDiscountAmount = BigDecimal.ZERO, totalDiscountAmount = BigDecimal.ZERO,
            effectiveDiscountPercent = BigDecimal.ZERO, netTotal = BigDecimal("187500"),
            cashierDiscountLimitPercent = BigDecimal.TEN, approvalRequired = false, expiresAt = "",
        )
        val typed = CheckoutUiState(selectedPaymentMethod = PaymentMethod.TUNAI, amountPaidInput = "200000")
            .withAuthoritativePreview(preview)
        assertEquals("200000", typed.amountPaidInput)
        val empty = CheckoutUiState(selectedPaymentMethod = PaymentMethod.TUNAI, amountPaidInput = "")
            .withAuthoritativePreview(preview)
        assertEquals("187500", empty.amountPaidInput)
        val short = CheckoutUiState(selectedPaymentMethod = PaymentMethod.TUNAI, amountPaidInput = "150000")
            .withAuthoritativePreview(preview)
        assertEquals("187500", short.amountPaidInput)
        val transfer = CheckoutUiState(selectedPaymentMethod = PaymentMethod.TRANSFER, amountPaidInput = "1")
            .withAuthoritativePreview(preview)
        assertEquals("187500", transfer.amountPaidInput)
    }
}
