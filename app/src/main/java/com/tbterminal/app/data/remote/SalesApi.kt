package com.tbterminal.app.data.remote

import java.math.BigDecimal
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Sisa endpoint Ktor `/api/sales/…` yang masih dipakai layar OWNER (riwayat & tutup paksa sesi,
 * riwayat pengeluaran). Alur kasir (checkout, sync offline, void/refund, pelunasan, RAB) memakai `/api/v1`.
 */
interface SalesApi {
    @GET("/api/sales/sessions")
    suspend fun getSessions(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10,
        @Query("status") status: String? = null,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<ApiResponse<PaginatedResponse<CashSessionResponseDto>>>

    @GET("/api/sales/sessions/{sessionId}")
    suspend fun getSessionById(
        @Path("sessionId") sessionId: String
    ): Response<ApiResponse<CashSessionResponseDto>>

    @POST("/api/sales/sessions/{sessionId}/force-close")
    suspend fun forceCloseSession(
        @Path("sessionId") sessionId: String,
        @Body request: CloseSessionRequestDto
    ): Response<ApiResponse<CashSessionResponseDto>>

    @GET("/api/sales/sessions/expenses")
    suspend fun getExpenseHistory(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10,
        @Query("sessionId") sessionId: String? = null,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<ApiResponse<PaginatedResponse<CashExpenseResponseDto>>>
}

@Serializable
data class CloseSessionRequestDto(
    @Serializable(with = BigDecimalStringSerializer::class) val endingCashPhysical: BigDecimal,
    val notes: String? = null
)

@Serializable
data class CashSessionResponseDto(
    val id: String,
    val userId: String,
    val userName: String? = null,
    val openedAt: String,
    val closedAt: String?,
    @Serializable(with = BigDecimalStringSerializer::class) val openingCash: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val closingCash: BigDecimal?,
    @Serializable(with = BigDecimalStringSerializer::class) val systemCash: BigDecimal?,
    @Serializable(with = BigDecimalStringSerializer::class) val difference: BigDecimal?,
    @Serializable(with = BigDecimalStringSerializer::class) val totalExpenses: BigDecimal = BigDecimal.ZERO,
    val notes: String?,
    val status: String
)

@Serializable
data class CashExpenseResponseDto(
    val id: String,
    val sessionId: String,
    val userId: String,
    val userName: String? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val description: String,
    val createdAt: String
)
