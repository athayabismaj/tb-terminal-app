package com.tbterminal.app.data.repository

import com.tbterminal.app.data.local.database.LocalAppSettingsDataSource
import com.tbterminal.app.data.model.AuditLogPage
import com.tbterminal.app.data.model.PosTerminalDto
import com.tbterminal.app.data.model.ReassignTerminalRequestDto
import com.tbterminal.app.data.model.ReassignTerminalResponseDto
import com.tbterminal.app.data.model.RegisterTerminalRequestDto
import com.tbterminal.app.data.model.StoreSettings
import com.tbterminal.app.data.model.UpdateStoreSettingsCommand
import com.tbterminal.app.data.model.UpdateTerminalRequestDto
import com.tbterminal.app.data.network.SystemApi
import com.tbterminal.app.data.remote.safeApiCall
import com.tbterminal.app.data.remote.NetworkResult
import com.tbterminal.app.data.remote.ApiResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SystemRepository(
    private val systemApi: SystemApi,
    private val localAppSettingsDataSource: LocalAppSettingsDataSource? = null,
) {
    suspend fun getAuditLogs(
        page: Int = 1,
        limit: Int = 20,
        action: String? = null,
        range: String? = null
    ): NetworkResult<ApiResponse<AuditLogPage>> = withContext(Dispatchers.IO) {
        safeApiCall { systemApi.getAuditLogs(page, limit, action, range) }
    }

    suspend fun getStoreSettings(): NetworkResult<ApiResponse<StoreSettings>> = withContext(Dispatchers.IO) {
        val result = safeApiCall { systemApi.getStoreSettings() }
        if (result is NetworkResult.Success && result.data.success) {
            result.data.data?.let { settings ->
                runCatching { localAppSettingsDataSource?.setCachedStoreConfig(settings) }
            }
        }
        result
    }

    suspend fun updateStoreSettings(command: UpdateStoreSettingsCommand): NetworkResult<ApiResponse<StoreSettings>> = withContext(Dispatchers.IO) {
        val result = safeApiCall { systemApi.updateStoreSettings(command) }
        if (result is NetworkResult.Success && result.data.success) {
            result.data.data?.let { settings ->
                runCatching { localAppSettingsDataSource?.setCachedStoreConfig(settings) }
            }
        }
        result
    }

    suspend fun getTerminals(): NetworkResult<ApiResponse<List<PosTerminalDto>>> = withContext(Dispatchers.IO) {
        safeApiCall { systemApi.getTerminals() }
    }

    suspend fun getMyTerminal(deviceId: String): NetworkResult<ApiResponse<PosTerminalDto?>> = withContext(Dispatchers.IO) {
        safeApiCall { systemApi.getMyTerminal(deviceId = deviceId, headerDeviceId = deviceId) }
    }

    suspend fun registerTerminal(
        terminalCode: String,
        deviceId: String,
        label: String?,
    ): NetworkResult<ApiResponse<PosTerminalDto>> = withContext(Dispatchers.IO) {
        safeApiCall {
            systemApi.registerTerminal(
                RegisterTerminalRequestDto(
                    terminalCode = terminalCode,
                    deviceId = deviceId,
                    label = label?.trim()?.takeIf(String::isNotBlank),
                )
            )
        }
    }

    suspend fun updateTerminal(
        terminalCode: String,
        label: String?,
        isActive: Boolean?,
    ): NetworkResult<ApiResponse<PosTerminalDto>> = withContext(Dispatchers.IO) {
        safeApiCall {
            systemApi.updateTerminal(
                terminalCode = terminalCode,
                request = UpdateTerminalRequestDto(
                    label = label?.trim()?.takeIf(String::isNotBlank),
                    isActive = isActive,
                )
            )
        }
    }

    suspend fun reassignTerminal(
        terminalCode: String,
        deviceId: String,
        label: String?,
    ): NetworkResult<ApiResponse<ReassignTerminalResponseDto>> = withContext(Dispatchers.IO) {
        safeApiCall {
            systemApi.reassignTerminal(
                terminalCode = terminalCode,
                request = ReassignTerminalRequestDto(
                    deviceId = deviceId,
                    label = label?.trim()?.takeIf(String::isNotBlank),
                )
            )
        }
    }
}
