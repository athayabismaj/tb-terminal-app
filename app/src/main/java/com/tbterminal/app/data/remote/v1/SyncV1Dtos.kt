package com.tbterminal.app.data.remote.v1

import com.tbterminal.app.data.remote.ApiEnvelope
import java.math.BigDecimal
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Sinkronisasi offline `/api/v1/sync/…` (dagara-be docs/ARCHITECTURE.md §7).
 * Body dikirim apa adanya dari `sync_queue.payloadJson` (JSON yang dibekukan saat item dibuat)
 * sehingga payload & `clientGeneratedId` tidak pernah berubah antar-retry.
 */
interface SyncV1Api {
    @POST("/api/v1/sync/cash-sessions/open")
    suspend fun openCashSession(
        @Body body: RequestBody,
        @Header("X-Device-Id") deviceId: String,
    ): Response<ApiEnvelope<SyncResponseDataDto>>

    @POST("/api/v1/sync/cash-sessions/close")
    suspend fun closeCashSession(
        @Body body: RequestBody,
        @Header("X-Device-Id") deviceId: String,
    ): Response<ApiEnvelope<SyncResponseDataDto>>

    @POST("/api/v1/sync/cash-expenses")
    suspend fun cashExpense(
        @Body body: RequestBody,
        @Header("X-Device-Id") deviceId: String,
    ): Response<ApiEnvelope<SyncResponseDataDto>>

    @POST("/api/v1/sync/checkouts")
    suspend fun checkout(
        @Body body: RequestBody,
        @Header("X-Device-Id") deviceId: String,
    ): Response<ApiEnvelope<SyncResponseDataDto>>

    /** Pelanggan offline: `POST /customers` dengan `deviceId` + `clientGeneratedId` (200 = dedupe). */
    @POST("/api/v1/customers")
    suspend fun createCustomer(
        @Body body: RequestBody,
        @Header("X-Device-Id") deviceId: String,
    ): Response<ApiEnvelope<CustomerDataDto>>

    /** KASIR: hanya item perangkat & dirinya sendiri (tanpa payload mentah). */
    @GET("/api/v1/sync/reviews")
    suspend fun listReviews(
        @Header("X-Device-Id") deviceId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("status") status: String? = null,
    ): Response<ApiEnvelope<List<CashierSyncReviewDto>>>
}

@Serializable
data class SyncEntityRefDto(
    val serverId: String? = null,
    val clientGeneratedId: String? = null,
)

@Serializable
data class SyncOpenCashSessionRequestDto(
    val clientGeneratedId: String,
    val openedAt: String,
    val openingCash: Long,
    val note: String? = null,
)

@Serializable
data class SyncCloseCashSessionRequestDto(
    val clientGeneratedId: String,
    val sessionRef: SyncEntityRefDto,
    val closedAt: String,
    val closingCash: Long,
    val clientExpectedCash: Long? = null,
    val note: String? = null,
)

@Serializable
data class SyncCashExpenseRequestDto(
    val clientGeneratedId: String,
    val sessionRef: SyncEntityRefDto,
    val occurredAt: String,
    val amount: Long,
    val category: String,
    val description: String,
)

@Serializable
data class SyncCheckoutItemRequestDto(
    val productId: String,
    val unitId: String? = null,
    @Serializable(with = FlexibleDecimalSerializer::class) val qty: BigDecimal,
    val discountSource: String,
    val discount: CheckoutDiscountDto? = null,
    val grossAmount: Long,
    val discountAmount: Long,
    val subtotal: Long,
    val note: String? = null,
)

@Serializable
data class SyncCheckoutTotalsDto(
    val grossSubtotal: Long,
    val itemDiscountTotal: Long,
    val transactionDiscountAmount: Long = 0L,
    val taxableBase: Long,
    val taxAmount: Long,
    val roundingAmount: Long,
    val total: Long,
    val paidAmount: Long,
    val changeAmount: Long,
    val remainingAmount: Long,
)

@Serializable
data class SyncCheckoutRequestDto(
    val clientGeneratedId: String,
    val sessionRef: SyncEntityRefDto,
    val receiptNumber: String,
    val occurredAt: String,
    val customerRef: SyncEntityRefDto? = null,
    val items: List<SyncCheckoutItemRequestDto>,
    val transactionDiscount: CheckoutDiscountDto? = null,
    val paymentType: String,
    val payments: List<CheckoutPaymentRequestDto> = emptyList(),
    val totals: SyncCheckoutTotalsDto,
    val dueDays: Int? = null,
    val notes: String? = null,
)

@Serializable
data class SyncResponseDataDto(
    val syncStatus: String,
    val serverId: String? = null,
    val reviewId: String? = null,
    val sessionNumber: String? = null,
    val expenseNumber: String? = null,
    val receiptNumber: String? = null,
    val reasonCode: String? = null,
    val details: JsonObject? = null,
    val flags: List<String> = emptyList(),
    val serverExpectedCash: Long? = null,
    val clientExpectedCash: Long? = null,
    val difference: Long? = null,
    val serverTime: String? = null,
)

@Serializable
data class CashierSyncReviewDto(
    val id: String,
    val kind: String,
    val deviceId: String = "",
    val clientGeneratedId: String,
    val cashSessionId: String? = null,
    val reasonCode: String = "",
    val details: JsonObject? = null,
    val status: String,
    val resolutionNote: String? = null,
    val resolvedAt: String? = null,
    val resultingResourceId: String? = null,
    val createdAt: String = "",
)
