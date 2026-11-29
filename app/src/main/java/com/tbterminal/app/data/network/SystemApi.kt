package com.tbterminal.app.data.network

import com.tbterminal.app.data.model.AuditLogPage
import com.tbterminal.app.data.model.PosTerminalDto
import com.tbterminal.app.data.model.ReassignTerminalRequestDto
import com.tbterminal.app.data.model.ReassignTerminalResponseDto
import com.tbterminal.app.data.model.RegisterTerminalRequestDto
import com.tbterminal.app.data.model.StoreSettings
import com.tbterminal.app.data.model.UpdateStoreSettingsCommand
import com.tbterminal.app.data.model.UpdateTerminalRequestDto
import com.tbterminal.app.data.remote.ApiResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface SystemApi {
    @GET("/api/system/audit-logs")
    suspend fun getAuditLogs(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("action") action: String?,
        @Query("range") range: String?
    ): Response<ApiResponse<AuditLogPage>>

    @GET("/api/system/settings")
    suspend fun getStoreSettings(): Response<ApiResponse<StoreSettings>>

    @PUT("/api/system/settings")
    suspend fun updateStoreSettings(
        @Body command: UpdateStoreSettingsCommand
    ): Response<ApiResponse<StoreSettings>>

    @GET("/api/system/terminals")
    suspend fun getTerminals(): Response<ApiResponse<List<PosTerminalDto>>>

    @GET("/api/system/terminals/me")
    suspend fun getMyTerminal(
        @Query("deviceId") deviceId: String,
        @Header("X-Device-Id") headerDeviceId: String = deviceId,
    ): Response<ApiResponse<PosTerminalDto?>>

    @POST("/api/system/terminals")
    suspend fun registerTerminal(
        @Body request: RegisterTerminalRequestDto,
    ): Response<ApiResponse<PosTerminalDto>>

    @PUT("/api/system/terminals/{terminalCode}")
    suspend fun updateTerminal(
        @Path("terminalCode") terminalCode: String,
        @Body request: UpdateTerminalRequestDto,
    ): Response<ApiResponse<PosTerminalDto>>

    @PUT("/api/system/terminals/{terminalCode}/reassign")
    suspend fun reassignTerminal(
        @Path("terminalCode") terminalCode: String,
        @Body request: ReassignTerminalRequestDto,
    ): Response<ApiResponse<ReassignTerminalResponseDto>>
}
