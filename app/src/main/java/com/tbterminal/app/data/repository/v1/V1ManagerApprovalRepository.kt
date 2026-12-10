package com.tbterminal.app.data.repository.v1

import com.tbterminal.app.data.model.CreateManagerApprovalCommand
import com.tbterminal.app.data.model.ManagerApprovalAction
import com.tbterminal.app.data.model.ManagerApprovalGrant
import com.tbterminal.app.data.model.ManagerApprovalResourceType
import com.tbterminal.app.data.model.ManagerApprovalStatus
import com.tbterminal.app.data.remote.ApiResponse
import com.tbterminal.app.data.remote.NetworkResult
import com.tbterminal.app.data.remote.safeApiCall
import com.tbterminal.app.data.remote.v1.ApproverOptionDto
import com.tbterminal.app.data.remote.v1.CheckoutV1Api
import com.tbterminal.app.data.remote.v1.CreateManagerApprovalRequestDto
import com.tbterminal.app.data.remote.v1.ManagerApprovalDto
import com.tbterminal.app.data.repository.ManagerApprovalRepository
import java.util.Locale

/**
 * Persetujuan owner v1: `GET /sales/approvers` → pilih owner → `POST /sales/manager-approvals`
 * dengan `approverMembershipId` + PIN. Dialog lama (akun owner + PIN) dipakai apa adanya:
 * isian "Akun owner" dicocokkan ke nama approver; bila hanya ada satu owner aktif, owner itu dipakai.
 * PIN hanya hidup di request ini dan tidak pernah dicatat (toString DTO menyamarkan PIN).
 */
class V1ManagerApprovalRepository(
    private val apiProvider: () -> CheckoutV1Api,
    private val deviceIdProvider: () -> String,
) : ManagerApprovalRepository {

    override suspend fun createApproval(
        command: CreateManagerApprovalCommand,
    ): NetworkResult<ApiResponse<ManagerApprovalGrant>> {
        val approvers = when (val result = safeApiCall { apiProvider().listApprovers() }) {
            is NetworkResult.Success -> result.data.data.orEmpty()
            is NetworkResult.Error -> return result
            is NetworkResult.Exception -> return result
        }
        val approver = selectApprover(approvers, command.approverUsername)
            ?: return NetworkResult.Error(
                code = APPROVER_NOT_FOUND,
                message = approverNotFoundMessage(approvers),
            )
        val request = CreateManagerApprovalRequestDto(
            action = command.action.name,
            resourceType = command.resourceType.name,
            resourceId = command.resourceId,
            approverMembershipId = approver.membershipId,
            approverPin = command.approverPin,
        )
        return when (val result = safeApiCall { apiProvider().createManagerApproval(request, deviceIdProvider()) }) {
            is NetworkResult.Success -> {
                val grant = result.data.data?.toGrant(approverRole = "OWNER")
                NetworkResult.Success(ApiResponse(success = grant != null, data = grant, message = if (grant == null) "Respons persetujuan kosong." else null))
            }
            is NetworkResult.Error -> result
            is NetworkResult.Exception -> result
        }
    }

    companion object {
        const val APPROVER_NOT_FOUND = "APPROVER_NOT_FOUND"

        fun selectApprover(approvers: List<ApproverOptionDto>, typedName: String): ApproverOption? {
            val wanted = typedName.trim().lowercase(Locale.ROOT)
            val exact = approvers.firstOrNull { it.name.trim().lowercase(Locale.ROOT) == wanted }
            val match = exact ?: approvers.singleOrNull()
            return match?.let { ApproverOption(it.membershipId, it.name) }
        }

        fun approverNotFoundMessage(approvers: List<ApproverOptionDto>): String =
            if (approvers.isEmpty()) {
                "Belum ada owner aktif yang dapat memberi persetujuan."
            } else {
                "Nama owner tidak dikenali. Pilih salah satu: ${approvers.joinToString(", ") { it.name }}."
            }
    }
}

data class ApproverOption(val membershipId: String, val name: String)

internal fun ManagerApprovalDto.toGrant(approverRole: String?): ManagerApprovalGrant? {
    val parsedAction = ManagerApprovalAction.entries.firstOrNull { it.name == action } ?: return null
    val parsedType = ManagerApprovalResourceType.entries.firstOrNull { it.name == resourceType } ?: return null
    val parsedStatus = ManagerApprovalStatus.entries.firstOrNull { it.name == status } ?: return null
    return ManagerApprovalGrant(
        approvalId = approvalId,
        action = parsedAction,
        resourceType = parsedType,
        resourceId = resourceId,
        status = parsedStatus,
        createdAt = createdAt,
        expiresAt = expiresAt,
        usedAt = usedAt,
        approverRole = approverRole,
    )
}
