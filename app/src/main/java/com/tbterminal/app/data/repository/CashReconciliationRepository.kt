package com.tbterminal.app.data.repository

import com.tbterminal.app.data.local.database.TransactionHistoryCacheStore
import com.tbterminal.app.data.model.CashSession
import com.tbterminal.app.data.model.CashSessionPage
import com.tbterminal.app.data.model.CashExpense
import com.tbterminal.app.data.model.CashExpensePage
import com.tbterminal.app.data.model.CashTransaction
import com.tbterminal.app.data.model.CashTransactionDetail
import com.tbterminal.app.data.model.CashTransactionItem
import com.tbterminal.app.data.model.CashTransactionPage
import com.tbterminal.app.data.model.TransactionVoidResult
import com.tbterminal.app.data.model.TransactionRefundResult
import com.tbterminal.app.data.model.RefundDisposition
import com.tbterminal.app.data.remote.CashSessionResponseDto
import com.tbterminal.app.data.remote.CloseSessionRequestDto
import com.tbterminal.app.data.remote.OpenSessionRequestDto
import com.tbterminal.app.data.remote.PaginatedResponse
import com.tbterminal.app.data.remote.SalesApi
import com.tbterminal.app.data.remote.SalesTransactionSummaryDto
import com.tbterminal.app.data.remote.ServerUnavailabilityClassifier
import com.tbterminal.app.data.remote.TransactionDetailDto
import com.tbterminal.app.data.remote.TransactionItemDto
import com.tbterminal.app.data.remote.safeApiCall
import com.tbterminal.app.data.sync.BackendHealthMonitor
import java.math.BigDecimal

interface CashReconciliationRepository {
    suspend fun getSessions(
        page: Int,
        limit: Int,
        status: String? = null,
        startDate: String? = null,
        endDate: String? = null
    ): RepositoryResult<CashSessionPage>
    suspend fun getActiveSession(): RepositoryResult<CashSession?>
    suspend fun getSessionById(id: String): RepositoryResult<CashSession>
    suspend fun openSession(startingCash: BigDecimal): RepositoryResult<CashSession>
    suspend fun closeSession(endingCashPhysical: BigDecimal, notes: String?): RepositoryResult<CashSession>
    suspend fun forceCloseSession(sessionId: String, endingCashPhysical: BigDecimal, notes: String?): RepositoryResult<CashSession>
    suspend fun getTransactions(
        page: Int,
        limit: Int,
        sessionId: String?,
        search: String? = null,
        receiptNumber: String? = null,
        cashierId: String? = null,
        customerId: String? = null,
        paymentMethod: String? = null,
        status: String? = null,
        startDate: String? = null,
        endDate: String? = null
    ): RepositoryResult<CashTransactionPage>
    suspend fun getTransactionById(id: String): RepositoryResult<CashTransactionDetail>
    suspend fun voidTransaction(
        id: String,
        reason: String,
        idempotencyKey: String,
        managerApprovalId: String? = null,
    ): RepositoryResult<TransactionVoidResult>
    suspend fun refundTransaction(
        id: String,
        reason: String,
        disposition: RefundDisposition,
        idempotencyKey: String,
        managerApprovalId: String? = null,
    ): RepositoryResult<TransactionRefundResult>
    suspend fun addExpense(amount: BigDecimal, description: String): RepositoryResult<CashExpense>

    /** Pengeluaran berkategori (v1 memisahkan `category` dan `description`). */
    suspend fun addCategorizedExpense(
        amount: BigDecimal,
        category: String,
        description: String,
    ): RepositoryResult<CashExpense> = addExpense(amount, "$description ($category)")
    suspend fun getExpenses(sessionId: String): RepositoryResult<List<CashExpense>>
    suspend fun getExpenseHistory(
        page: Int,
        limit: Int,
        sessionId: String? = null,
        startDate: String? = null,
        endDate: String? = null
    ): RepositoryResult<CashExpensePage>
    suspend fun payTransactionDebt(
        transactionId: String,
        amount: BigDecimal,
        method: String,
        idempotencyKey: String? = null
    ): RepositoryResult<CashTransactionDetail>
}

class RemoteCashReconciliationRepository(
    private val salesApi: SalesApi,
    private val backendHealthMonitor: BackendHealthMonitor? = null,
    private val transactionHistoryCacheStore: TransactionHistoryCacheStore? = null,
) : CashReconciliationRepository {
    override suspend fun getSessions(
        page: Int,
        limit: Int,
        status: String?,
        startDate: String?,
        endDate: String?
    ): RepositoryResult<CashSessionPage> {
        return safeApiCall { salesApi.getSessions(page, limit, status, startDate, endDate) }
            .toRepositoryResult { response ->
                val sessionPage = response.data
                if (!response.success || sessionPage == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "CASH_SESSIONS_FAILED",
                        message = response.message ?: response.error ?: "Riwayat sesi kas gagal dimuat."
                    )
                } else {
                    RepositoryResult.Success(sessionPage.toCashSessionPage())
                }
            }
    }

    override suspend fun getActiveSession(): RepositoryResult<CashSession?> {
        return safeApiCall { salesApi.getActiveSession() }
            .toRepositoryResult { response ->
                if (!response.success) {
                    RepositoryResult.Error(
                        code = response.code ?: "CASH_SESSION_FAILED",
                        message = response.message ?: response.error ?: "Sesi kas gagal dimuat."
                    )
                } else {
                    RepositoryResult.Success(response.data?.toCashSession())
                }
            }.updateBackendHealth()
    }

    override suspend fun getSessionById(id: String): RepositoryResult<CashSession> {
        return safeApiCall { salesApi.getSessionById(id) }
            .toRepositoryResult { response ->
                val session = response.data
                if (!response.success || session == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "CASH_SESSION_DETAIL_FAILED",
                        message = response.message ?: response.error ?: "Detail sesi kas gagal dimuat."
                    )
                } else {
                    RepositoryResult.Success(session.toCashSession())
                }
            }
    }

    override suspend fun openSession(startingCash: BigDecimal): RepositoryResult<CashSession> {
        return safeApiCall { salesApi.openSession(OpenSessionRequestDto(startingCash)) }
            .toRepositoryResult { response ->
                val session = response.data
                if (!response.success || session == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "OPEN_CASH_SESSION_FAILED",
                        message = response.message ?: response.error ?: "Sesi kas gagal dibuka."
                    )
                } else {
                    RepositoryResult.Success(session.toCashSession())
                }
            }.updateBackendHealth()
    }

    override suspend fun closeSession(
        endingCashPhysical: BigDecimal,
        notes: String?
    ): RepositoryResult<CashSession> {
        val request = CloseSessionRequestDto(
            endingCashPhysical = endingCashPhysical,
            notes = notes
        )
        return safeApiCall { salesApi.closeSession(request) }
            .toRepositoryResult { response ->
                val session = response.data
                if (!response.success || session == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "CLOSE_CASH_SESSION_FAILED",
                        message = response.message ?: response.error ?: "Sesi kas gagal ditutup."
                    )
                } else {
                    RepositoryResult.Success(session.toCashSession())
                }
            }.updateBackendHealth()
    }

    override suspend fun forceCloseSession(
        sessionId: String,
        endingCashPhysical: BigDecimal,
        notes: String?
    ): RepositoryResult<CashSession> {
        val request = CloseSessionRequestDto(
            endingCashPhysical = endingCashPhysical,
            notes = notes
        )
        return safeApiCall { salesApi.forceCloseSession(sessionId, request) }
            .toRepositoryResult { response ->
                val session = response.data
                if (!response.success || session == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "FORCE_CLOSE_CASH_SESSION_FAILED",
                        message = response.message ?: response.error ?: "Sesi kas gagal ditutup oleh supervisor."
                    )
                } else {
                    RepositoryResult.Success(session.toCashSession())
                }
            }.updateBackendHealth()
    }

    override suspend fun getTransactions(
        page: Int,
        limit: Int,
        sessionId: String?,
        search: String?,
        receiptNumber: String?,
        cashierId: String?,
        customerId: String?,
        paymentMethod: String?,
        status: String?,
        startDate: String?,
        endDate: String?
    ): RepositoryResult<CashTransactionPage> {
        return safeApiCall {
            salesApi.getTransactions(
                page = page, 
                limit = limit, 
                sessionId = sessionId,
                search = search,
                receiptNumber = receiptNumber,
                cashierId = cashierId,
                customerId = customerId,
                paymentMethod = paymentMethod,
                status = status,
                startDate = startDate,
                endDate = endDate
            )
        }.toRepositoryResult { response ->
            val transactionPage = response.data
            if (!response.success || transactionPage == null) {
                RepositoryResult.Error(
                    code = response.code ?: "CASH_TRANSACTIONS_FAILED",
                    message = response.message ?: response.error ?: "Transaksi kas gagal dimuat."
                )
            } else {
                val pageData = transactionPage.toCashTransactionPage()
                transactionHistoryCacheStore?.upsertSummaries(pageData.data)
                RepositoryResult.Success(pageData)
            }
        }.updateBackendHealth()
    }

    override suspend fun voidTransaction(
        id: String,
        reason: String,
        idempotencyKey: String,
        managerApprovalId: String?,
    ): RepositoryResult<TransactionVoidResult> {
        val request = buildVoidTransactionRequest(idempotencyKey, reason, managerApprovalId)
        return safeApiCall { salesApi.voidTransaction(id, request) }.toRepositoryResult { response ->
            val result = response.data
            if (!response.success || result == null) {
                RepositoryResult.Error(
                    response.code ?: "VOID_TRANSACTION_FAILED",
                    response.message ?: response.error ?: "Transaksi gagal dibatalkan."
                )
            } else {
                val voidResult = TransactionVoidResult(
                    voidId = result.voidId,
                    transactionId = result.transactionId,
                    receiptId = result.receiptId,
                    reason = result.reason,
                    voidedAt = result.voidedAt,
                    idempotentReplay = result.idempotentReplay,
                    voidedByName = result.voidedByName,
                )
                transactionHistoryCacheStore?.markVoided(
                    serverId = id,
                    voidedAt = result.voidedAt,
                    voidReason = result.reason,
                    voidedByName = result.voidedByName,
                )
                RepositoryResult.Success(voidResult)
            }
        }
    }

    override suspend fun refundTransaction(
        id: String,
        reason: String,
        disposition: RefundDisposition,
        idempotencyKey: String,
        managerApprovalId: String?,
    ): RepositoryResult<TransactionRefundResult> {
        val request = buildRefundTransactionRequest(
            idempotencyKey,
            reason,
            disposition,
            managerApprovalId,
        )
        return safeApiCall { salesApi.refundTransaction(id, request) }.toRepositoryResult { response ->
            val result = response.data
            if (!response.success || result == null) {
                RepositoryResult.Error(
                    response.code ?: "REFUND_TRANSACTION_FAILED",
                    response.message ?: response.error ?: "Transaksi gagal direfund.",
                )
            } else {
                val parsedDisposition = RefundDisposition.entries.firstOrNull {
                    it.apiValue.equals(result.returnDisposition, ignoreCase = true)
                }
                if (parsedDisposition == null) {
                    RepositoryResult.Error(
                        code = "INVALID_RESPONSE",
                        message = "Disposisi refund dari server tidak valid.",
                    )
                } else {
                    val refundResult = TransactionRefundResult(
                        refundId = result.refundId,
                        refundNumber = result.refundNumber,
                        transactionId = result.transactionId,
                        status = result.status,
                        transactionAmount = result.transactionAmount,
                        refundedAmount = result.refundedAmount,
                        returnDisposition = parsedDisposition,
                        reason = result.reason,
                        createdAt = result.createdAt,
                        idempotentReplay = result.idempotentReplay,
                    )
                    transactionHistoryCacheStore?.markRefunded(
                        serverId = id,
                        refundResult = refundResult,
                    )
                    RepositoryResult.Success(refundResult)
                }
            }
        }
    }

    override suspend fun getTransactionById(id: String): RepositoryResult<CashTransactionDetail> {
        return safeApiCall { salesApi.getTransactionById(id) }
            .toRepositoryResult { response ->
                val transaction = response.data
                if (!response.success || transaction == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "TRANSACTION_DETAIL_FAILED",
                        message = response.message ?: response.error ?: "Detail transaksi gagal dimuat."
                    )
                } else {
                    val detail = transaction.toCashTransactionDetail()
                    transactionHistoryCacheStore?.upsertDetail(detail)
                    RepositoryResult.Success(detail)
                }
            }.updateBackendHealth()
    }

    override suspend fun addExpense(amount: BigDecimal, description: String): RepositoryResult<CashExpense> {
        val request = com.tbterminal.app.data.remote.CashExpenseRequestDto(
            amount = amount,
            description = description
        )
        return safeApiCall { salesApi.addExpense(request) }
            .toRepositoryResult { response ->
                val expense = response.data
                if (!response.success || expense == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "ADD_EXPENSE_FAILED",
                        message = response.message ?: response.error ?: "Gagal mencatat pengeluaran."
                    )
                } else {
                    RepositoryResult.Success(expense.toCashExpense())
                }
            }.updateBackendHealth()
    }

    private fun <T> RepositoryResult<T>.updateBackendHealth(): RepositoryResult<T> {
        when {
            this is RepositoryResult.Success -> backendHealthMonitor?.markConnected()
            ServerUnavailabilityClassifier.isServerUnavailable(this) -> backendHealthMonitor?.markUnreachable()
        }
        return this
    }

    override suspend fun getExpenses(sessionId: String): RepositoryResult<List<CashExpense>> {
        return safeApiCall { salesApi.getExpenses(sessionId) }
            .toRepositoryResult { response ->
                val expenses = response.data ?: emptyList()
                if (!response.success) {
                    RepositoryResult.Error(
                        code = response.code ?: "GET_EXPENSES_FAILED",
                        message = response.message ?: response.error ?: "Gagal memuat pengeluaran."
                    )
                } else {
                    RepositoryResult.Success(expenses.map { it.toCashExpense() })
                }
            }
    }

    override suspend fun getExpenseHistory(
        page: Int,
        limit: Int,
        sessionId: String?,
        startDate: String?,
        endDate: String?
    ): RepositoryResult<CashExpensePage> {
        return safeApiCall { salesApi.getExpenseHistory(page, limit, sessionId, startDate, endDate) }
            .toRepositoryResult { response ->
                val expenses = response.data
                if (!response.success || expenses == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "GET_EXPENSE_HISTORY_FAILED",
                        message = response.message ?: response.error ?: "Gagal memuat riwayat pengeluaran."
                    )
                } else {
                    RepositoryResult.Success(expenses.toCashExpensePage())
                }
            }
    }

    override suspend fun payTransactionDebt(
        transactionId: String,
        amount: BigDecimal,
        method: String,
        idempotencyKey: String?
    ): RepositoryResult<CashTransactionDetail> {
        val request = buildPayDebtRequest(
            amount = amount,
            method = method,
            idempotencyKey = idempotencyKey
        )
        return safeApiCall { salesApi.payTransactionDebt(transactionId, request) }
            .toRepositoryResult { response ->
                val transaction = response.data
                if (!response.success || transaction == null) {
                    RepositoryResult.Error(
                        code = response.code ?: "PAY_DEBT_FAILED",
                        message = response.message ?: response.error ?: "Gagal mencatat pelunasan."
                    )
                } else {
                    val detail = transaction.toCashTransactionDetail()
                    transactionHistoryCacheStore?.upsertDetail(detail)
                    RepositoryResult.Success(detail)
                }
            }
    }
}

internal fun buildPayDebtRequest(
    amount: BigDecimal,
    method: String,
    idempotencyKey: String? = null,
) = com.tbterminal.app.data.remote.PayDebtRequestDto(
    amount = amount,
    method = method,
    idempotencyKey = idempotencyKey,
)

internal fun buildVoidTransactionRequest(
    idempotencyKey: String,
    reason: String,
    managerApprovalId: String?,
) = com.tbterminal.app.data.remote.VoidTransactionRequestDto(
    idempotencyKey = idempotencyKey,
    reason = reason.trim(),
    managerApprovalId = managerApprovalId,
)

internal fun buildRefundTransactionRequest(
    idempotencyKey: String,
    reason: String,
    disposition: RefundDisposition,
    managerApprovalId: String?,
) = com.tbterminal.app.data.remote.RefundTransactionRequestDto(
    idempotencyKey = idempotencyKey,
    reason = reason.trim(),
    returnDisposition = disposition.apiValue,
    managerApprovalId = managerApprovalId,
)

private fun com.tbterminal.app.data.remote.CashExpenseResponseDto.toCashExpense(): CashExpense {
    return CashExpense(
        id = id,
        sessionId = sessionId,
        userId = userId,
        userName = userName,
        amount = amount,
        description = description,
        createdAt = createdAt
    )
}

private fun PaginatedResponse<com.tbterminal.app.data.remote.CashExpenseResponseDto>.toCashExpensePage(): CashExpensePage {
    return CashExpensePage(
        data = data.map { it.toCashExpense() },
        total = total,
        page = page,
        limit = limit,
        totalPages = totalPages
    )
}

private fun CashSessionResponseDto.toCashSession(): CashSession {
    return CashSession(
        id = id,
        userId = userId,
        userName = userName,
        openedAt = openedAt,
        closedAt = closedAt,
        openingCash = openingCash,
        closingCash = closingCash,
        systemCash = systemCash,
        difference = difference,
        totalExpenses = totalExpenses,
        notes = notes,
        status = status
    )
}

private fun PaginatedResponse<CashSessionResponseDto>.toCashSessionPage(): CashSessionPage {
    return CashSessionPage(
        data = data.map { it.toCashSession() },
        total = total,
        page = page,
        limit = limit,
        totalPages = totalPages
    )
}

private fun SalesTransactionSummaryDto.toCashTransaction(): CashTransaction {
    return CashTransaction(
        id = id,
        receiptId = receiptId.orGeneratedReceiptId(id),
        sessionId = sessionId,
        customerId = customerId,
        customerName = customerName,
        cashierId = cashierId,
        cashierName = cashierName,
        paymentMethods = paymentMethods,
        type = type,
        status = status,
        total = total,
        paidAmount = paidAmount,
        remainingAmount = remainingAmount,
        createdAt = createdAt,
        voidedAt = voidedAt,
        voidReason = voidReason
    )
}

private fun TransactionDetailDto.toCashTransactionDetail(): CashTransactionDetail {
    return CashTransactionDetail(
        id = id,
        receiptId = receiptId.orGeneratedReceiptId(id),
        sessionId = sessionId,
        customerId = customerId,
        customerName = customerName,
        userId = userId,
        cashierName = cashierName,
        paymentMethods = paymentMethods,
        payments = payments.map {
            com.tbterminal.app.data.model.TransactionPaymentDetail(
                id = it.id,
                method = it.method,
                amount = it.amount,
                reference = it.reference,
                paymentSource = it.paymentSource,
                paidAt = it.paidAt
            )
        },
        type = type,
        status = status,
        grossSubtotal = grossSubtotal,
        itemDiscountTotal = itemDiscountTotal,
        transactionDiscountAmount = transactionDiscountAmount,
        totalDiscountAmount = totalDiscountAmount,
        taxEnabled = taxEnabled,
        taxMode = taxMode,
        taxRate = taxRate,
        taxLabel = taxLabel,
        taxableBase = taxableBase,
        taxAmount = taxAmount,
        roundingAmount = roundingAmount,
        total = total,
        paidAmount = paidAmount,
        amountTendered = amountTendered,
        changeAmount = changeAmount,
        createdAt = createdAt,
        voidedAt = voidedAt,
        voidedByName = voidedByName,
        voidReason = voidReason,
        notes = notes,
        items = items.map { it.toCashTransactionItem() }
    )
}

private fun String?.orGeneratedReceiptId(transactionId: String): String {
    return this?.takeIf(String::isNotBlank)
        ?: "TRX-${transactionId.take(8).uppercase()}"
}

private fun TransactionItemDto.toCashTransactionItem(): CashTransactionItem {
    return CashTransactionItem(
        productId = productId,
        productName = productName,
        unitId = unitId,
        unitName = unitName?.trim()?.takeIf(String::isNotBlank),
        quantity = quantity,
        priceAtTransaction = priceAtTransaction,
        subtotal = subtotal,
        note = note
    )
}

private fun PaginatedResponse<SalesTransactionSummaryDto>.toCashTransactionPage(): CashTransactionPage {
    return CashTransactionPage(
        data = data.map { it.toCashTransaction() },
        total = total,
        page = page,
        limit = limit,
        totalPages = totalPages
    )
}
