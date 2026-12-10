package com.tbterminal.app.data.repository

import com.tbterminal.app.data.model.CreateManagerApprovalCommand
import com.tbterminal.app.data.model.ManagerApprovalGrant
import com.tbterminal.app.data.remote.ApiResponse
import com.tbterminal.app.data.remote.NetworkResult

/** Implementasi online: [com.tbterminal.app.data.repository.v1.V1ManagerApprovalRepository]. */
interface ManagerApprovalRepository {
    suspend fun createApproval(
        command: CreateManagerApprovalCommand,
    ): NetworkResult<ApiResponse<ManagerApprovalGrant>>
}
