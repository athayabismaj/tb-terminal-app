package com.tbterminal.app.ui.checkout

import com.tbterminal.app.data.local.checkout.LocalCheckoutCommand
import com.tbterminal.app.data.local.checkout.LocalCheckoutItemCommand
import com.tbterminal.app.data.local.checkout.LocalCheckoutLookupService
import com.tbterminal.app.data.local.checkout.LocalCheckoutPaymentLineCommand
import com.tbterminal.app.data.local.checkout.OfflineItemUnitResolution
import com.tbterminal.app.data.local.checkout.resolveOfflineCheckoutItemUnit
import com.tbterminal.app.ui.common.parseWholeRupiahInput
import java.math.BigDecimal

internal sealed interface LocalCheckoutCommandBuildResult {
    data class Success(val command: LocalCheckoutCommand) : LocalCheckoutCommandBuildResult
    data class Failed(val reason: String) : LocalCheckoutCommandBuildResult
}

internal data class PreAllocatedLocalReceipt(
    val clientGeneratedId: String,
    val receiptNumber: String,
    val occurredAtMillis: Long?,
)

internal fun PaymentMethod.requiresRegisteredCustomer(): Boolean =
    this == PaymentMethod.HUTANG || this == PaymentMethod.DP

/** Menyusun [LocalCheckoutCommand] untuk checkout offline dari state keranjang. */
internal class CheckoutLocalCommandAssembler(
    private val lookupService: LocalCheckoutLookupService?,
) {
    suspend fun build(
        state: CheckoutUiState,
        preAllocated: PreAllocatedLocalReceipt? = null,
    ): LocalCheckoutCommandBuildResult {
        if (state.cartItems.isEmpty()) {
            return LocalCheckoutCommandBuildResult.Failed("Keranjang masih kosong.")
        }

        val lookupService = lookupService
            ?: return LocalCheckoutCommandBuildResult.Failed("Lookup data lokal belum tersedia.")

        val activeSession = state.activeCashSession
            ?: return LocalCheckoutCommandBuildResult.Failed("Sesi kasir aktif belum tersedia.")

        if (activeSession.cashierUserId.isBlank()) {
            return LocalCheckoutCommandBuildResult.Failed("Kasir sesi aktif belum valid.")
        }

        val cashSessionLocalId = activeSession.localId
            ?: lookupService.findCashSessionByServerId(activeSession.serverId)?.localId
            ?: return LocalCheckoutCommandBuildResult.Failed("Sesi kasir lokal belum tersedia.")

        val subtotal = state.subtotal
        val discount = state.totalDiscount
        val total = state.finalTotal
        val selectedCustomer = state.selectedCustomer
        val splitValidation = if (state.isSplitPaymentEnabled) {
            validateSplitCheckoutPayment(
                lines = state.splitPaymentLines,
                total = state.finalTotal,
                isDpMode = state.isSplitDpMode,
                customerSelected = selectedCustomer != null
            )
        } else null
        if (splitValidation?.error != null) {
            return LocalCheckoutCommandBuildResult.Failed(splitValidation.error)
        }
        val paidAmount = if (state.isSplitPaymentEnabled) {
            if (state.isSplitDpMode) splitValidation!!.totalTendered else state.finalTotal
        } else {
            resolveLocalCheckoutPaidAmount(state)
                ?: return LocalCheckoutCommandBuildResult.Failed("Nominal bayar belum valid.")
        }

        if (subtotal < BigDecimal.ZERO || discount < BigDecimal.ZERO || total < BigDecimal.ZERO) {
            return LocalCheckoutCommandBuildResult.Failed("Nilai transaksi lokal belum valid.")
        }
        if (paidAmount < BigDecimal.ZERO) {
            return LocalCheckoutCommandBuildResult.Failed("Nominal bayar tidak boleh negatif.")
        }
        if (paidAmount > total) {
            return LocalCheckoutCommandBuildResult.Failed("Nominal bayar melebihi total transaksi.")
        }

        if (!state.isSplitPaymentEnabled && state.selectedPaymentMethod.requiresRegisteredCustomer() && selectedCustomer == null) {
            return LocalCheckoutCommandBuildResult.Failed("Hutang/DP wajib memakai pelanggan terdaftar.")
        }

        val customerLookup = selectedCustomer?.let { customer ->
            lookupService.findCustomerByServerId(customer.id)
        }
        val typedCustomerName = state.customerSearchQuery.trim()
        val items = mutableListOf<LocalCheckoutItemCommand>()

        for (cartItem in state.cartItems) {
            if (cartItem.quantity <= 0) {
                return LocalCheckoutCommandBuildResult.Failed("Qty ${cartItem.productName} belum valid.")
            }

            val productLookup = lookupService.findProductByServerId(cartItem.productId)
                ?: return LocalCheckoutCommandBuildResult.Failed(
                    "Data lokal produk ${cartItem.productName} belum tersedia."
                )
            val quantity = cartItem.quantity.toBigDecimal()
            val unitResolution = resolveOfflineCheckoutItemUnit(
                productName = cartItem.productName,
                quantity = cartItem.quantity,
                isSecondaryUnit = cartItem.isSecondaryUnit,
                cartBaseUnitId = cartItem.baseUnitId,
                cartSecondaryUnitId = cartItem.secondaryUnitId,
                cartSecondaryUnitFactor = cartItem.secondaryUnitFactor,
                cachedBaseUnitId = productLookup.baseUnitServerId,
                cachedSecondaryUnitId = productLookup.secondaryUnitServerId,
                cachedSecondaryUnitFactor = productLookup.secondaryUnitFactor
            )
            if (unitResolution is OfflineItemUnitResolution.Error) {
                return LocalCheckoutCommandBuildResult.Failed(unitResolution.reason)
            }
            unitResolution as OfflineItemUnitResolution.Success
            val totalProductBaseQty = state.cartItems
                .filter { it.productId == cartItem.productId }
                .fold(BigDecimal.ZERO) { acc, item ->
                    val itemFactor = if (item.isSecondaryUnit) {
                        item.secondaryUnitFactor ?: productLookup.secondaryUnitFactor ?: BigDecimal.ONE
                    } else {
                        BigDecimal.ONE
                    }
                    acc.add(item.quantity.toBigDecimal().multiply(itemFactor))
                }
            if (productLookup.stock < totalProductBaseQty) {
                return LocalCheckoutCommandBuildResult.Failed(
                    "Stok lokal ${cartItem.productName} tidak cukup."
                )
            }

            val lineSubtotal = cartItem.unitPrice
                .multiply(quantity)
                .setScale(2, java.math.RoundingMode.HALF_UP)
            val lineCogs = productLookup.cogsAtTransaction
                .multiply(unitResolution.conversionFactor)
                .setScale(2, java.math.RoundingMode.HALF_UP)
            items += LocalCheckoutItemCommand(
                productLocalId = productLookup.localId,
                productServerId = cartItem.productId,
                productNameSnapshot = cartItem.productName,
                skuSnapshot = cartItem.sku.takeIf(String::isNotBlank),
                unitNameSnapshot = cartItem.unitName.takeIf(String::isNotBlank),
                quantity = quantity,
                baseQuantity = unitResolution.baseQuantity,
                conversionFactor = unitResolution.conversionFactor,
                priceAtTransaction = cartItem.unitPrice,
                cogsAtTransaction = lineCogs,
                discount = BigDecimal.ZERO,
                subtotal = lineSubtotal,
                note = cartItem.note,
                unitServerId = unitResolution.unitServerId,
                baseQuantityExact = unitResolution.baseQuantity,
                conversionFactorExact = unitResolution.conversionFactor
            )
        }

        val remainingAmount = total.subtract(paidAmount).coerceAtLeast(BigDecimal.ZERO)
        val localSplitLines = if (state.isSplitPaymentEnabled) {
            val remainingCashApplied = if (!state.isSplitDpMode) {
                state.finalTotal.subtract(splitValidation!!.nonCashPaid).coerceAtLeast(BigDecimal.ZERO)
            } else null
            state.splitPaymentLines.mapNotNull { line ->
                val rawAmt = parseWholeRupiahInput(line.amountInput) ?: return@mapNotNull null
                val appliedAmt = if (line.method == PaymentMethod.TUNAI && remainingCashApplied != null) {
                    remainingCashApplied
                } else rawAmt
                LocalCheckoutPaymentLineCommand(
                    method = line.method.apiValue(),
                    amount = appliedAmt,
                    reference = line.reference.trim().takeIf { it.isNotEmpty() }
                )
            }
        } else null
        return LocalCheckoutCommandBuildResult.Success(
            LocalCheckoutCommand(
                cashierUserId = activeSession.cashierUserId,
                cashSessionLocalId = cashSessionLocalId,
                cashSessionServerId = activeSession.serverId,
                customerLocalId = customerLookup?.localId,
                customerServerId = selectedCustomer?.id,
                customerName = selectedCustomer?.name ?: typedCustomerName.takeIf(String::isNotBlank),
                paymentMethod = if (state.isSplitPaymentEnabled) {
                    if (state.isSplitDpMode) "dp" else "tunai"
                } else state.selectedPaymentMethod.apiValue(),
                payments = localSplitLines,
                subtotal = subtotal,
                discount = discount,
                taxEnabled = state.taxEnabled,
                taxMode = if (state.taxEnabled) state.taxMode else null,
                taxRate = if (state.taxEnabled) state.taxRate else BigDecimal.ZERO,
                taxLabel = if (state.taxEnabled) state.taxLabel else null,
                taxableBase = if (state.taxEnabled) state.taxableBase else BigDecimal.ZERO,
                taxAmount = if (state.taxEnabled) state.taxAmount else BigDecimal.ZERO,
                roundingAmount = state.roundingAmount,
                total = total,
                paidAmount = paidAmount,
                remainingAmount = remainingAmount,
                items = items,
                occurredAt = preAllocated?.occurredAtMillis,
                note = checkoutCustomerNote(state, typedCustomerName),
                preAllocatedClientGeneratedId = preAllocated?.clientGeneratedId,
                preAllocatedReceiptNumber = preAllocated?.receiptNumber,
            )
        )
    }

    internal fun resolveLocalCheckoutPaidAmount(state: CheckoutUiState): BigDecimal? {
        return when (state.selectedPaymentMethod) {
            PaymentMethod.HUTANG -> BigDecimal.ZERO
            PaymentMethod.DP -> parseWholeRupiahInput(state.amountPaidInput)
            else -> state.finalTotal
        }
    }
}

internal fun checkoutCustomerNote(state: CheckoutUiState, typedCustomerName: String): String? {
    val customerName = state.selectedCustomer?.name
        ?: typedCustomerName.takeIf(String::isNotBlank)

    val parts = mutableListOf<String>()
    customerName?.let { parts.add("Pelanggan: $it") }
    if (state.isDeliveryEnabled) {
        val deliveryInfo = buildString {
            append("[PENGIRIMAN] Ongkir: Rp ${state.deliveryFee.toPlainString()}")
            if (state.deliveryAddress.isNotBlank()) append(" | Alamat: ${state.deliveryAddress.trim()}")
            if (state.deliveryFleet.isNotBlank()) append(" | Armada: ${state.deliveryFleet.trim()}")
            if (state.deliveryCourier.isNotBlank()) append(" | Supir: ${state.deliveryCourier.trim()}")
            if (state.deliveryRecipientPhone.isNotBlank()) append(" | Telp: ${state.deliveryRecipientPhone.trim()}")
            if (state.deliveryVehiclePlate.isNotBlank()) append(" | Plat: ${state.deliveryVehiclePlate.trim()}")
            if (state.deliverySpecialInstructions.isNotBlank()) append(" | Catatan: ${state.deliverySpecialInstructions.trim()}")
        }
        parts.add(deliveryInfo)
    }
    return if (parts.isNotEmpty()) parts.joinToString(" • ") else null
}
