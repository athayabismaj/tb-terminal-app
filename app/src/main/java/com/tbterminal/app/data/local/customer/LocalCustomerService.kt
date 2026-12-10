package com.tbterminal.app.data.local.customer

import androidx.room.withTransaction
import com.tbterminal.app.data.local.database.TbTerminalDatabase
import com.tbterminal.app.data.local.entity.LocalCustomerEntity
import com.tbterminal.app.data.local.entity.SyncQueueEntity
import com.tbterminal.app.data.local.model.ScaledDecimal2
import com.tbterminal.app.data.local.model.SyncEntityType
import com.tbterminal.app.data.local.model.SyncOperation
import com.tbterminal.app.data.local.model.SyncStatus
import com.tbterminal.app.data.model.Customer
import com.tbterminal.app.data.model.CustomerCommand
import com.tbterminal.app.data.sync.v1.SyncPayloads

/**
 * Pelanggan baru saat offline: disimpan lokal dan diantrekan `POST /customers`
 * (`deviceId` + `clientGeneratedId`). Sampai tersinkron, transaksi merujuknya lewat
 * `customerRef {clientGeneratedId}` dan [Customer.id] berisi clientGeneratedId tersebut.
 */
class LocalCustomerService(
    private val database: TbTerminalDatabase,
    private val deviceId: String,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun createOffline(command: CustomerCommand, ownerUserId: String?): Customer {
        val name = command.name.trim()
        require(name.isNotEmpty()) { "Nama pelanggan wajib diisi." }
        val now = clockMillis()
        val clientGeneratedId = SyncPayloads.newClientGeneratedId()
        val entity = LocalCustomerEntity(
            serverId = null,
            clientGeneratedId = clientGeneratedId,
            deviceId = deviceId,
            name = name,
            phone = command.phone?.trim()?.takeIf(String::isNotEmpty),
            address = command.address?.trim()?.takeIf(String::isNotEmpty),
            isContractor = command.isContractor,
            creditAllowed = command.creditLimit.signum() > 0,
            creditLimit = ScaledDecimal2.ofExact(command.creditLimit.setScale(2)),
            paymentTermDays = command.paymentTermDays,
            isActive = true,
            syncStatus = SyncStatus.PENDING,
            createdAt = now,
            updatedAt = now,
        )
        database.withTransaction {
            val localId = database.customerDao().upsert(entity)
            database.syncQueueDao().enqueue(
                SyncQueueEntity(
                    entityType = SyncEntityType.CUSTOMER,
                    entityLocalId = localId,
                    operation = SyncOperation.CREATE,
                    payloadJson = SyncPayloads.customer(entity, deviceId),
                    status = SyncStatus.PENDING,
                    createdAt = now,
                    updatedAt = now,
                    clientGeneratedId = clientGeneratedId,
                    ownerUserId = ownerUserId,
                    eventAt = now,
                )
            )
        }
        return Customer(
            id = clientGeneratedId,
            name = entity.name,
            phone = entity.phone,
            address = entity.address,
            isContractor = entity.isContractor,
            creditLimit = command.creditLimit,
            paymentTermDays = entity.paymentTermDays,
            isActive = true,
            createdAt = "",
            updatedAt = "",
        )
    }
}
