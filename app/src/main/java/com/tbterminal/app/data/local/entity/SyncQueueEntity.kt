package com.tbterminal.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tbterminal.app.data.local.model.SyncEntityType
import com.tbterminal.app.data.local.model.SyncOperation
import com.tbterminal.app.data.local.model.SyncStatus

@Entity(
    tableName = "sync_queue",
    indices = [
        Index("tenantId"),
        Index("status"),
        Index("entityType"),
        Index("createdAt")
    ]
)
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tenantId: String = "",
    val entityType: SyncEntityType,
    val entityLocalId: Long,
    val operation: SyncOperation,
    val payloadJson: String,
    val status: SyncStatus = SyncStatus.PENDING,
    val retryCount: Int = 0,
    val lastError: String? = null,
    val lastErrorCode: String? = null,
    val reviewId: String? = null,
    val reviewReasonCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
