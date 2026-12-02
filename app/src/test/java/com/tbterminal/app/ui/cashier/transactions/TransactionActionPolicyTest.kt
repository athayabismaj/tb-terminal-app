package com.tbterminal.app.ui.cashier.transactions

import androidx.compose.ui.graphics.Color
import com.tbterminal.app.data.model.CashTransactionDetail
import com.tbterminal.app.data.model.ManagerApprovalAction
import com.tbterminal.app.data.model.ManagerApprovalGrant
import com.tbterminal.app.data.model.ManagerApprovalResourceType
import com.tbterminal.app.data.model.ManagerApprovalStatus
import com.tbterminal.app.ui.salestransactions.buildReceiptShareText
import com.tbterminal.app.ui.salestransactions.getStatusBadgeStyle
import com.tbterminal.app.ui.salestransactions.statusColor
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionActionPolicyTest {
    @Test
    fun ownerCanVoidAndRefundDirectlyAndAdminHasNoAccess() {
        val ownerAccess = transactionActionAccess("OWNER", "LUNAS", "PENJUALAN")
        assertTrue(ownerAccess.canVoid)
        assertTrue(ownerAccess.canRefund)
        assertFalse(ownerAccess.requiresManagerApproval)

        val adminAccess = transactionActionAccess("ADMIN", "LUNAS", "PENJUALAN")
        assertFalse(adminAccess.canVoid)
        assertFalse(adminAccess.canRefund)
        assertFalse(adminAccess.requiresManagerApproval)
    }

    @Test
    fun cashierCanUseActionsOnlyWithManagerApproval() {
        val access = transactionActionAccess("KASIR", "LUNAS", "PENJUALAN")
        assertTrue(access.canVoid)
        assertTrue(access.canRefund)
        assertTrue(access.requiresManagerApproval)
    }

    @Test
    fun terminalStatusesHideInvalidActions() {
        val voided = transactionActionAccess("OWNER", "VOIDED", "PENJUALAN")
        val refunded = transactionActionAccess("KASIR", "REFUNDED", "PENJUALAN")
        assertFalse(voided.canRefund)
        assertFalse(refunded.canVoid)
        assertFalse(refunded.canRefund)
    }

    @Test
    fun approvalMustMatchActionAndTransaction() {
        val transaction = transaction()
        assertNotNull(
            validateActionApproval(
                ManagerApprovalAction.VOID_TRANSACTION,
                transaction,
                grant(ManagerApprovalAction.REFUND_TRANSACTION, transaction.id),
            ),
        )
        assertNotNull(
            validateActionApproval(
                ManagerApprovalAction.VOID_TRANSACTION,
                transaction,
                grant(ManagerApprovalAction.VOID_TRANSACTION, "other-transaction"),
            ),
        )
        assertNull(
            validateActionApproval(
                ManagerApprovalAction.VOID_TRANSACTION,
                transaction,
                grant(ManagerApprovalAction.VOID_TRANSACTION, transaction.id),
            ),
        )
    }

    @Test
    fun expiredApprovalRequiresNewApproval() {
        assertTrue(requiresNewActionApproval("MANAGER_APPROVAL_EXPIRED"))
        assertTrue(requiresNewActionApproval("MANAGER_APPROVAL_SCOPE_MISMATCH"))
        assertFalse(requiresNewActionApproval("TRANSACTION_NOT_REFUNDABLE"))
    }

    @Test
    fun refundedStatusUsesRefundBadgeColorAndShareText() {
        assertEquals(Color(0xFFE11D48), "refunded".statusColor())
        val badge = getStatusBadgeStyle("refunded", BigDecimal.ZERO)
        assertTrue(badge.label == "REFUND")
        val shareText = buildReceiptShareText(transaction().copy(status = "REFUNDED"))
        assertTrue(shareText.contains("Status    : REFUND"))
        assertFalse(shareText.contains("Status    : LUNAS"))
    }

    private fun transaction() = CashTransactionDetail(
        id = "transaction-1",
        receiptId = "TRX-1",
        sessionId = "session-1",
        customerId = null,
        customerName = null,
        type = "PENJUALAN",
        status = "LUNAS",
        total = BigDecimal("100000"),
        paidAmount = BigDecimal("100000"),
        amountTendered = BigDecimal("100000"),
        changeAmount = BigDecimal.ZERO,
        createdAt = "2026-09-01T00:00:00Z",
        items = emptyList(),
    )

    private fun grant(action: ManagerApprovalAction, resourceId: String) = ManagerApprovalGrant(
        approvalId = "approval-1",
        action = action,
        resourceType = ManagerApprovalResourceType.TRANSACTION,
        resourceId = resourceId,
        status = ManagerApprovalStatus.APPROVED,
        createdAt = "2026-09-01T00:00:00Z",
        expiresAt = "2026-09-01T00:05:00Z",
    )
}
