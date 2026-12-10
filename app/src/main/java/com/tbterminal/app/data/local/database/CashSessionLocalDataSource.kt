package com.tbterminal.app.data.local.database

import com.tbterminal.app.data.local.dao.CashExpenseDao
import com.tbterminal.app.data.local.dao.CashSessionDao
import com.tbterminal.app.data.local.dao.SyncQueueDao
import com.tbterminal.app.data.local.dao.TransactionDao
import com.tbterminal.app.data.local.entity.LocalCashSessionEntity
import com.tbterminal.app.data.local.mapper.hasUnsyncedLocalChanges
import com.tbterminal.app.data.local.mapper.toLocalCashSessionEntity
import com.tbterminal.app.data.local.model.SyncEntityType
import com.tbterminal.app.data.local.model.SyncOperation
import com.tbterminal.app.data.local.model.SyncStatus
import com.tbterminal.app.data.model.CashSession

class CashSessionLocalDataSource(
    private val cashSessionDao: CashSessionDao,
    private val transactionDao: TransactionDao? = null,
    private val cashExpenseDao: CashExpenseDao? = null,
    private val syncQueueDao: SyncQueueDao? = null,
) {
    suspend fun getCachedCashSessionByServerId(serverId: String): LocalCashSessionEntity? {
        return cashSessionDao.getByServerId(serverId)
    }

    suspend fun getLatestOpenMirroredSession(cashierUserId: String? = null): LocalCashSessionEntity? {
        val normalizedCashierUserId = cashierUserId?.trim()?.takeIf(String::isNotBlank)
        return if (normalizedCashierUserId != null) {
            cashSessionDao.getLatestMirroredByStatusAndCashier(
                status = CASH_SESSION_OPEN,
                cashierUserId = normalizedCashierUserId
            )
        } else {
            cashSessionDao.getLatestMirroredByStatus(CASH_SESSION_OPEN)
        }
    }

    suspend fun getLatestOpenSession(cashierUserId: String? = null): LocalCashSessionEntity? {
        val normalizedCashierUserId = cashierUserId?.trim()?.takeIf(String::isNotBlank)
        return if (normalizedCashierUserId != null) {
            cashSessionDao.getLatestByStatusAndCashier(
                status = CASH_SESSION_OPEN,
                cashierUserId = normalizedCashierUserId
            )
        } else {
            cashSessionDao.getLatestByStatus(CASH_SESSION_OPEN)
        }
    }

    suspend fun getUnsyncedOfflineSessions(): List<LocalCashSessionEntity> {
        return cashSessionDao.getUnsyncedOfflineSessions()
    }

    suspend fun mirrorRemoteSession(session: CashSession): LocalCashSessionEntity {
        // v1: sesi offline TIDAK diadopsi ke sesi server yang aktif. Item antrean merujuk sesi lewat
        // clientGeneratedId yang dibekukan; server menahan buka-sesi offline (409 ACTIVE_CASH_SESSION_EXISTS)
        // sampai sesi server ditutup.
        val existing = cashSessionDao.getByServerId(session.id)
        if (existing?.hasUnsyncedLocalChanges() == true) {
            return existing
        }
        val entity = session.toLocalCashSessionEntity(existing = existing)
        val localId = cashSessionDao.upsert(entity)
        return cashSessionDao.getByLocalId(entity.localId.takeIf { it > 0L } ?: localId)
            ?: entity.copy(localId = localId)
    }

    suspend fun reconcileNoActiveRemoteSession(
        cashierUserId: String? = null,
        now: Long = System.currentTimeMillis()
    ): Int {
        val normalizedCashierUserId = cashierUserId?.trim()?.takeIf(String::isNotBlank)
        return cashSessionDao.markMirroredOpenSessionsClosed(
            cashierUserId = normalizedCashierUserId,
            closedAt = now,
            updatedAt = now,
            syncedAt = now,
        )
    }

    private companion object {
        const val CASH_SESSION_OPEN = "OPEN"
    }
}
