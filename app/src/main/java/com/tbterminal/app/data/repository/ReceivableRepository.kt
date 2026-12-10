package com.tbterminal.app.data.repository

import com.tbterminal.app.data.model.CreateReceivablePaymentCommand
import com.tbterminal.app.data.model.CreateOpeningReceivableCommand
import com.tbterminal.app.data.model.CreateReceivableAdjustmentCommand
import com.tbterminal.app.data.model.CustomerReceivableSummary
import com.tbterminal.app.data.model.CustomerReceivableSummaryPage
import com.tbterminal.app.data.model.Receivable
import com.tbterminal.app.data.model.ReceivablePage
import com.tbterminal.app.data.model.ReceivablePaymentHistory
import com.tbterminal.app.data.model.ReceivablePaymentHistoryPage
import com.tbterminal.app.data.model.ReceivablePaymentReceipt
import com.tbterminal.app.data.model.ReverseReceivablePaymentCommand
import com.tbterminal.app.data.remote.ReceivableApi
import com.tbterminal.app.data.remote.ReceivablePaymentResponseDto
import com.tbterminal.app.data.remote.ReceivableResponseDto
import com.tbterminal.app.data.remote.ReverseReceivablePaymentRequestDto
import com.tbterminal.app.data.remote.CreateStandaloneReceivableRequestDto
import com.tbterminal.app.data.remote.safeApiCall

interface ReceivableRepository {
    suspend fun getReceivables(
        page: Int = 1,
        limit: Int = 20,
        customerId: String? = null,
        status: String? = null,
        dueFilter: String? = null,
        dueFrom: String? = null,
        dueTo: String? = null
    ): RepositoryResult<ReceivablePage>

    suspend fun createOpeningBalance(command: CreateOpeningReceivableCommand): RepositoryResult<Receivable>

    suspend fun createAdjustment(command: CreateReceivableAdjustmentCommand): RepositoryResult<Receivable>

    suspend fun getCustomerSummaries(
        page: Int = 1,
        limit: Int = 20,
        dueFilter: String? = null
    ): RepositoryResult<CustomerReceivableSummaryPage>

    suspend fun getReceivableById(id: String): RepositoryResult<Receivable>

    suspend fun createReceivablePayment(
        command: CreateReceivablePaymentCommand
    ): RepositoryResult<ReceivablePaymentReceipt>

    suspend fun getReceivablePayments(
        page: Int = 1,
        limit: Int = 20,
        receivableId: String? = null,
        customerId: String? = null,
        method: String? = null,
        userId: String? = null,
        customerSearch: String? = null,
        receiverSearch: String? = null,
        status: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): RepositoryResult<ReceivablePaymentHistoryPage>

    suspend fun getReceivablePaymentReceipt(paymentId: String): RepositoryResult<ReceivablePaymentHistory>

    suspend fun reverseReceivablePayment(
        command: ReverseReceivablePaymentCommand
    ): RepositoryResult<ReceivablePaymentReceipt>
}

/**
 * Sisa Ktor khusus OWNER: saldo awal, penyesuaian, pembatalan pembayaran. Daftar/detail piutang,
 * pembayaran dan kuitansi memakai `v1.V1ReceivableRepository`.
 */
class RemoteReceivableRepository(
    private val receivableApi: ReceivableApi
) : ReceivableRepository {
    override suspend fun getReceivables(
        page: Int,
        limit: Int,
        customerId: String?,
        status: String?,
        dueFilter: String?,
        dueFrom: String?,
        dueTo: String?,
    ): RepositoryResult<ReceivablePage> = migrated()

    override suspend fun getCustomerSummaries(page: Int, limit: Int, dueFilter: String?): RepositoryResult<CustomerReceivableSummaryPage> = migrated()

    override suspend fun getReceivableById(id: String): RepositoryResult<Receivable> = migrated()

    override suspend fun createReceivablePayment(command: CreateReceivablePaymentCommand): RepositoryResult<ReceivablePaymentReceipt> = migrated()

    override suspend fun getReceivablePayments(
        page: Int,
        limit: Int,
        receivableId: String?,
        customerId: String?,
        method: String?,
        userId: String?,
        customerSearch: String?,
        receiverSearch: String?,
        status: String?,
        dateFrom: String?,
        dateTo: String?,
    ): RepositoryResult<ReceivablePaymentHistoryPage> = migrated()

    override suspend fun getReceivablePaymentReceipt(paymentId: String): RepositoryResult<ReceivablePaymentHistory> = migrated()

    private fun migrated(): RepositoryResult.Error =
        RepositoryResult.Error("ENDPOINT_MIGRATED", "Fitur ini memakai API v1. Muat ulang aplikasi.")

    override suspend fun createOpeningBalance(
        command: CreateOpeningReceivableCommand
    ): RepositoryResult<Receivable> {
        val request = CreateStandaloneReceivableRequestDto(
            customerId = command.customerId,
            amount = command.amount,
            debtDate = command.debtDate,
            dueDate = command.dueDate,
            legacyInvoiceNumber = command.legacyInvoiceNumber?.takeIf(String::isNotBlank),
            notes = command.notes?.takeIf(String::isNotBlank)
        )
        return safeApiCall { receivableApi.createOpeningBalance(request) }
            .toRepositoryResult { response ->
                val receivable = response.data
                if (!response.success || receivable == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "CREATE_OPENING_RECEIVABLE_FAILED",
                        message = response.message ?: response.error ?: "Saldo awal piutang gagal dicatat."
                    )
                } else RepositoryResult.Success(receivable.toReceivable())
            }
    }

    override suspend fun createAdjustment(
        command: CreateReceivableAdjustmentCommand
    ): RepositoryResult<Receivable> {
        val request = CreateStandaloneReceivableRequestDto(
            customerId = command.customerId,
            amount = command.amount,
            debtDate = command.debtDate,
            dueDate = command.dueDate,
            legacyInvoiceNumber = command.reference.trim(),
            source = "ADJUSTMENT",
            notes = command.reason.trim()
        )
        return safeApiCall { receivableApi.createAdjustment(request) }
            .toRepositoryResult { response ->
                val receivable = response.data
                if (!response.success || receivable == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "CREATE_RECEIVABLE_ADJUSTMENT_FAILED",
                        message = response.message ?: response.error ?: "Adjustment piutang gagal dicatat."
                    )
                } else RepositoryResult.Success(receivable.toReceivable())
            }
    }

    override suspend fun reverseReceivablePayment(
        command: ReverseReceivablePaymentCommand
    ): RepositoryResult<ReceivablePaymentReceipt> {
        return safeApiCall {
            receivableApi.reverseReceivablePayment(
                command.paymentId,
                ReverseReceivablePaymentRequestDto(command.idempotencyKey, command.reason)
            )
        }.toRepositoryResult { response ->
            val reversal = response.data
            if (!response.success || reversal == null) {
                RepositoryResult.Error(
                    code = response.code ?: "PAYMENT_REVERSAL_FAILED",
                    message = response.message ?: response.error ?: "Reversal pembayaran gagal dicatat."
                )
            } else RepositoryResult.Success(reversal.toReceipt())
        }
    }
}

private fun ReceivableResponseDto.toReceivable(): Receivable {
    return Receivable(
        id = id,
        customerId = customerId,
        customerName = customerName,
        transactionId = transactionId,
        source = source,
        amount = amount,
        paidAmount = paidAmount,
        remainingAmount = remainingAmount,
        debtDate = debtDate,
        dueDate = dueDate,
        status = status,
        legacyInvoiceNumber = legacyInvoiceNumber,
        notes = notes,
        createdBy = createdBy,
        isActive = isActive,
        createdAt = createdAt
    )
}

private fun ReceivablePaymentResponseDto.toReceipt(): ReceivablePaymentReceipt {
    return ReceivablePaymentReceipt(
        id = id,
        paymentNumber = paymentNumber,
        receivableId = receivableId,
        customerId = customerId,
        customerName = customerName,
        amount = amount,
        method = method,
        reference = reference,
        notes = notes,
        paidAt = paidAt,
        paymentDate = paymentDate,
        entryType = entryType,
        reversedPaymentId = reversedPaymentId,
        receivedBy = receivedBy,
        receivedByName = receivedByName,
        balanceBefore = balanceBefore,
        balanceAfter = balanceAfter,
        receivableStatus = receivableStatus,
        receivableRemainingAmount = receivableRemainingAmount,
        idempotentReplay = idempotentReplay
    )
}
