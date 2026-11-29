package com.tbterminal.app.data.sync

import androidx.room.withTransaction
import com.tbterminal.app.data.local.database.TbTerminalDatabase
import com.tbterminal.app.data.local.entity.LocalCashExpenseEntity
import com.tbterminal.app.data.local.model.SyncEntityType
import com.tbterminal.app.data.local.model.SyncOperation
import com.tbterminal.app.data.local.model.SyncStatus
import com.tbterminal.app.data.remote.OfflineCashExpenseSyncRequestDto
import com.tbterminal.app.data.remote.SalesApi
import com.tbterminal.app.data.remote.ServerUnavailabilityClassifier
import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId

class OfflineCashExpenseSyncService(
    private val database: TbTerminalDatabase,
    private val salesApi: SalesApi,
    private val deviceId: String,
    private val cashSessionSyncService: OfflineCashSessionSyncService,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val activeUserIdProvider: (() -> String?)? = null,
    private val trustedOfflineClock: TrustedOfflineClock? = null,
) {
    suspend fun recoverStaleSyncing(nowMillis: Long = clockMillis()) {
        OfflineSyncCoordinator.withSyncLock {
            recoverStaleSyncingUnlocked(nowMillis)
        }
    }

    internal suspend fun recoverStaleSyncingUnlocked(
        nowMillis: Long = clockMillis(),
        recoverAll: Boolean = false,
    ) {
        val cutoff = if (recoverAll) Long.MAX_VALUE else nowMillis - SYNC_STALE_TIMEOUT_MS
        database.withTransaction {
            database.syncQueueDao().recoverStaleSyncingCashExpenses(
                syncing = SyncStatus.SYNCING,
                targetStatus = SyncStatus.PENDING,
                syncedStatus = SyncStatus.SYNCED,
                entityType = SyncEntityType.CASH_EXPENSE,
                cutoffUpdatedAt = cutoff,
                lastError = SYNC_STALE_ERROR,
                updatedAt = nowMillis,
            )
            database.cashExpenseDao().recoverStaleSyncing(
                syncing = SyncStatus.SYNCING,
                targetStatus = SyncStatus.PENDING,
                cutoffUpdatedAt = cutoff,
                updatedAt = nowMillis,
            )
        }
    }

    suspend fun syncExpense(localExpenseId: Long): OfflineCashExpenseSyncResult {
        return OfflineSyncCoordinator.withSyncLock {
            syncExpenseUnlocked(localExpenseId)
        }
    }

    internal suspend fun syncExpenseUnlocked(localExpenseId: Long): OfflineCashExpenseSyncResult {
        recoverStaleSyncingUnlocked()
        val preflightExpense = database.cashExpenseDao().getByLocalId(localExpenseId)
        val preflightOwner = preflightExpense?.cashSessionLocalId?.let { sessionId ->
            database.cashSessionDao().getByLocalId(sessionId)?.cashierUserId
        }
        if (preflightExpense != null && !matchesActiveUser(preflightOwner)) {
            return OfflineCashExpenseSyncResult.Failed(
                message = "Mutasi kas milik kasir lain menunggu login akun terkait.",
                kind = OfflineCheckoutSyncFailureKind.VALIDATION,
            )
        }
        if (preflightExpense != null) {
            val preflightQueue = database.syncQueueDao().getLatestForEntityAndOperation(
                entityLocalId = localExpenseId,
                entityType = SyncEntityType.CASH_EXPENSE,
                operation = SyncOperation.CREATE,
            )
            val validTrustedNow = trustedOfflineClock?.readValidNowMillis()
            if (OfflineTimeConflictPolicy.shouldDeferBeforeSend(
                    queueStatus = preflightQueue?.status,
                    queueErrorCode = preflightQueue?.lastErrorCode,
                    occurredAtMillis = preflightExpense.occurredAt,
                    trustedNowMillis = validTrustedNow,
                )
            ) {
                val nowMillis = validTrustedNow!!
                return OfflineCashExpenseSyncResult.Deferred(
                    message = preflightQueue?.lastError
                        ?: "Menunggu jam server melewati waktu pengeluaran kas.",
                    eligibleAtMillis = OfflineTimeConflictPolicy.eligibleAtMillis(preflightExpense.occurredAt),
                    retryAfterSeconds = OfflineTimeConflictPolicy.secondsUntilEligible(
                        occurredAtMillis = preflightExpense.occurredAt,
                        trustedNowMillis = nowMillis,
                    ),
                )
            }
        }
        if (!markSyncingIfAllowed(localExpenseId)) {
            return OfflineCashExpenseSyncResult.Failed("Pengeluaran kas sedang disinkronkan atau sudah selesai.")
        }

        return runSuspendCatching {
            val expense = database.cashExpenseDao().getByLocalId(localExpenseId)
                ?: return@runSuspendCatching fail(localExpenseId, "Pengeluaran kas lokal tidak ditemukan.", 1)

            val expenseForSync = when (val ensureResult = ensureCashSessionServerId(expense)) {
                is EnsureExpenseSessionResult.Success -> ensureResult.expense
                is EnsureExpenseSessionResult.Error -> {
                    return@runSuspendCatching fail(
                        localExpenseId = localExpenseId,
                        message = ensureResult.message,
                        retryIncrement = 1,
                        kind = ensureResult.kind,
                        retryAfterSeconds = ensureResult.retryAfterSeconds,
                        isServerUnavailable = ensureResult.isServerUnavailable,
                    )
                }
            }

            val request = when (val buildResult = buildRequest(expenseForSync)) {
                is BuildExpenseSyncRequestResult.Success -> buildResult.request
                is BuildExpenseSyncRequestResult.Error -> {
                    return@runSuspendCatching fail(
                        localExpenseId = localExpenseId,
                        message = buildResult.message,
                        retryIncrement = 1,
                        kind = SyncErrorClassifier.classifyMessage(buildResult.message).toFailureKind()
                    )
                }
            }

            val response = salesApi.syncCashExpense(request)
            if (!response.isSuccessful) {
                val parsedError = SyncErrorResponseParser.parseHttpError(
                    response = response,
                    defaultMessage = if (response.code() in 400..499) {
                        "Server menolak pengeluaran kas offline (${response.code()})"
                    } else {
                        "Gagal terhubung ke server (${response.code()})"
                    },
                    clockMillis = clockMillis,
                )
                val message = if (response.code() >= 500) {
                    "Gagal terhubung ke server (${response.code()})"
                } else {
                    parsedError.message
                }
                val errorCode = if (response.code() >= 500) null else parsedError.code
                val validTrustedNow = trustedOfflineClock?.readValidNowMillis()
                if (OfflineTimeConflictPolicy.isFutureTimeRejection(
                        errorCode = errorCode,
                        occurredAtMillis = expenseForSync.occurredAt,
                        trustedNowMillis = validTrustedNow,
                    )
                ) {
                    return@runSuspendCatching deferFutureOccurredAt(
                        localExpenseId = localExpenseId,
                        message = message,
                        errorCode = errorCode!!,
                        occurredAtMillis = expenseForSync.occurredAt,
                        trustedNowMillis = validTrustedNow!!,
                    )
                }
                return@runSuspendCatching fail(
                    localExpenseId = localExpenseId,
                    message = message,
                    errorCode = errorCode,
                    retryIncrement = 1,
                    kind = SyncErrorClassifier.classify(
                        httpCode = response.code(),
                        message = message,
                        errorCode = errorCode
                    ).toFailureKind(),
                    retryAfterSeconds = parsedError.retryAfterSeconds,
                    isServerUnavailable = ServerUnavailabilityClassifier.isServerUnavailableHttpStatus(response.code()),
                )
            }

            val body = response.body()
            val syncResponse = body?.data
            if (body?.success != true || syncResponse == null) {
                val errorCode = body?.code?.takeIf(String::isNotBlank)
                val message = body?.message ?: body?.error ?: "Response sync pengeluaran kas tidak valid"
                return@runSuspendCatching fail(
                    localExpenseId = localExpenseId,
                    message = message,
                    errorCode = errorCode,
                    retryIncrement = 1,
                    kind = SyncErrorClassifier.classifyMessage(message, errorCode).toFailureKind()
                )
            }

            val acceptedStatus = syncResponse.syncStatus.uppercase()
            if (acceptedStatus != "CREATED" && acceptedStatus != "DUPLICATE") {
                return@runSuspendCatching fail(
                    localExpenseId = localExpenseId,
                    message = "Status sync pengeluaran kas tidak dikenali: ${syncResponse.syncStatus}",
                    retryIncrement = 1,
                    kind = OfflineCheckoutSyncFailureKind.VALIDATION
                )
            }

            markSynced(localExpenseId, syncResponse.serverExpenseId)
            OfflineCashExpenseSyncResult.Success(syncResponse.serverExpenseId, syncResponse.syncStatus)
        }.getOrElse { error ->
            fail(
                localExpenseId = localExpenseId,
                message = error.message ?: "Sinkronisasi pengeluaran kas offline gagal",
                retryIncrement = 1,
                kind = SyncErrorClassifier.classify(
                    message = error.message,
                    throwable = error
                ).toFailureKind(),
                isServerUnavailable = ServerUnavailabilityClassifier.isServerUnavailableThrowable(error),
            )
        }
    }

    suspend fun syncPendingExpenses(
        limit: Int = DEFAULT_AUTO_SYNC_LIMIT,
        includeFailed: Boolean = false
    ): OfflineCashExpenseBulkSyncResult {
        return OfflineSyncCoordinator.withSyncLock {
            syncPendingExpensesUnlocked(limit = limit, includeFailed = includeFailed)
        }
    }

    internal suspend fun syncPendingExpensesUnlocked(
        limit: Int = DEFAULT_AUTO_SYNC_LIMIT,
        includeFailed: Boolean = false,
        cashierUserId: String? = resolvedActiveUserIdFilter(),
    ): OfflineCashExpenseBulkSyncResult {
        if (activeUserIdProvider != null && cashierUserId == null) {
            return OfflineCashExpenseBulkSyncResult(total = 0, successCount = 0, failedCount = 0)
        }
        recoverStaleSyncingUnlocked()
        val failedStatus = if (includeFailed) SyncStatus.FAILED else SyncStatus.PENDING
        val expenses = database.cashExpenseDao().getSyncCandidates(
            pending = SyncStatus.PENDING,
            failed = failedStatus,
            limit = limit,
            cashierUserId = cashierUserId,
        )
        return syncBatch(expenses)
    }

    internal suspend fun syncPendingWithoutLocalSessionUnlocked(
        limit: Int = DEFAULT_AUTO_SYNC_LIMIT,
        includeFailed: Boolean = false,
        excludeLocalIds: Set<Long> = emptySet(),
        cashierUserId: String? = resolvedActiveUserIdFilter(),
    ): OfflineCashExpenseBulkSyncResult {
        if (activeUserIdProvider != null && cashierUserId == null) {
            return OfflineCashExpenseBulkSyncResult(total = 0, successCount = 0, failedCount = 0)
        }
        recoverStaleSyncingUnlocked()
        val failedStatus = if (includeFailed) SyncStatus.FAILED else SyncStatus.PENDING
        val expenses = database.cashExpenseDao().getSyncCandidatesWithoutLocalSession(
            pending = SyncStatus.PENDING,
            failed = failedStatus,
            limit = limit,
            cashierUserId = cashierUserId,
        ).filterNot { it.localId in excludeLocalIds }
        return syncBatch(expenses)
    }

    suspend fun syncPendingExpensesForSession(
        cashSessionLocalId: Long,
        limit: Int = DEFAULT_AUTO_SYNC_LIMIT,
        includeFailed: Boolean = false
    ): OfflineCashExpenseBulkSyncResult {
        return OfflineSyncCoordinator.withSyncLock {
            syncPendingExpensesForSessionUnlocked(
                cashSessionLocalId = cashSessionLocalId,
                limit = limit,
                includeFailed = includeFailed,
            )
        }
    }

    internal suspend fun syncPendingExpensesForSessionUnlocked(
        cashSessionLocalId: Long,
        limit: Int = DEFAULT_AUTO_SYNC_LIMIT,
        includeFailed: Boolean = false,
        excludeLocalIds: Set<Long> = emptySet(),
        cashierUserId: String? = resolvedActiveUserIdFilter(),
    ): OfflineCashExpenseBulkSyncResult {
        if (activeUserIdProvider != null && cashierUserId == null) {
            return OfflineCashExpenseBulkSyncResult(total = 0, successCount = 0, failedCount = 0)
        }
        recoverStaleSyncingUnlocked()
        val failedStatus = if (includeFailed) SyncStatus.FAILED else SyncStatus.PENDING
        val expenses = database.cashExpenseDao().getSyncCandidatesByCashSession(
            cashSessionLocalId = cashSessionLocalId,
            pending = SyncStatus.PENDING,
            failed = failedStatus,
            limit = limit,
            cashierUserId = cashierUserId,
        ).filterNot { it.localId in excludeLocalIds }
        return syncBatch(expenses)
    }

    private fun resolvedActiveUserIdFilter(): String? {
        return activeUserIdProvider?.invoke()?.trim()?.takeIf(String::isNotBlank)
    }

    private fun matchesActiveUser(sessionCashierUserId: String?): Boolean {
        val provider = activeUserIdProvider ?: return true
        val activeUserId = provider()?.trim()?.takeIf(String::isNotBlank) ?: return false
        val owner = sessionCashierUserId?.trim()?.takeIf(String::isNotBlank) ?: return true
        return owner == activeUserId
    }

    private suspend fun syncBatch(expenses: List<LocalCashExpenseEntity>): OfflineCashExpenseBulkSyncResult {
        if (expenses.isEmpty()) {
            return OfflineCashExpenseBulkSyncResult(total = 0, successCount = 0, failedCount = 0)
        }

        var successCount = 0
        var failedCount = 0
        var deferredCount = 0
        var authFailureCount = 0
        var transientFailureCount = 0
        var serverUnavailableFailureCount = 0
        var validationFailureCount = 0
        var maxRetryAfterSeconds: Long? = null
        var minDeferredRetryAfterSeconds: Long? = null
        val failedLocalIds = mutableSetOf<Long>()
        val deferredLocalIds = mutableSetOf<Long>()
        expenses.forEach { expense ->
            when (val result = syncExpenseUnlocked(expense.localId)) {
                is OfflineCashExpenseSyncResult.Success -> successCount += 1
                is OfflineCashExpenseSyncResult.Deferred -> {
                    deferredCount += 1
                    deferredLocalIds += expense.localId
                    minDeferredRetryAfterSeconds = minNullableSeconds(
                        current = minDeferredRetryAfterSeconds,
                        candidate = result.retryAfterSeconds,
                    )
                }
                is OfflineCashExpenseSyncResult.Failed -> {
                    failedCount += 1
                    failedLocalIds += expense.localId
                    maxRetryAfterSeconds = maxNullableSeconds(maxRetryAfterSeconds, result.retryAfterSeconds)
                    if (result.isServerUnavailable) {
                        serverUnavailableFailureCount += 1
                    }
                    when (result.kind) {
                        OfflineCheckoutSyncFailureKind.AUTH -> authFailureCount += 1
                        OfflineCheckoutSyncFailureKind.TRANSIENT -> transientFailureCount += 1
                        OfflineCheckoutSyncFailureKind.VALIDATION -> validationFailureCount += 1
                        OfflineCheckoutSyncFailureKind.CONFLICT -> validationFailureCount += 1
                        OfflineCheckoutSyncFailureKind.UNKNOWN -> validationFailureCount += 1
                    }
                    if (result.kind == OfflineCheckoutSyncFailureKind.AUTH) {
                        return OfflineCashExpenseBulkSyncResult(
                            total = expenses.size,
                            successCount = successCount,
                            failedCount = failedCount,
                            deferredCount = deferredCount,
                            authFailureCount = authFailureCount,
                            transientFailureCount = transientFailureCount,
                            serverUnavailableFailureCount = serverUnavailableFailureCount,
                            validationFailureCount = validationFailureCount,
                            maxRetryAfterSeconds = maxRetryAfterSeconds,
                            minDeferredRetryAfterSeconds = minDeferredRetryAfterSeconds,
                            failedLocalIds = failedLocalIds,
                            deferredLocalIds = deferredLocalIds,
                        )
                    }
                }
            }
        }

        return OfflineCashExpenseBulkSyncResult(
            total = expenses.size,
            successCount = successCount,
            failedCount = failedCount,
            deferredCount = deferredCount,
            authFailureCount = authFailureCount,
            transientFailureCount = transientFailureCount,
            serverUnavailableFailureCount = serverUnavailableFailureCount,
            validationFailureCount = validationFailureCount,
            maxRetryAfterSeconds = maxRetryAfterSeconds,
            minDeferredRetryAfterSeconds = minDeferredRetryAfterSeconds,
            failedLocalIds = failedLocalIds,
            deferredLocalIds = deferredLocalIds,
        )
    }

    private suspend fun ensureCashSessionServerId(
        expense: LocalCashExpenseEntity
    ): EnsureExpenseSessionResult {
        if (!expense.cashSessionServerId.isNullOrBlank()) {
            return EnsureExpenseSessionResult.Success(expense)
        }

        val cashSessionLocalId = expense.cashSessionLocalId
            ?: return EnsureExpenseSessionResult.Error(
                message = "Sesi kas lokal pengeluaran belum tersedia.",
                kind = OfflineCheckoutSyncFailureKind.VALIDATION
            )

        return when (val result = cashSessionSyncService.syncOpenSessionUnlocked(cashSessionLocalId)) {
            is OfflineCashSessionSyncResult.Success -> {
                database.cashExpenseDao().updateCashSessionServerIdForLocalSession(
                    cashSessionLocalId = cashSessionLocalId,
                    serverId = result.serverCashSessionId,
                    updatedAt = System.currentTimeMillis()
                )
                val updatedExpense = database.cashExpenseDao().getByLocalId(expense.localId)
                    ?: return EnsureExpenseSessionResult.Error(
                        message = "Pengeluaran kas lokal tidak ditemukan setelah sync sesi kas.",
                        kind = OfflineCheckoutSyncFailureKind.VALIDATION
                    )
                if (updatedExpense.cashSessionServerId.isNullOrBlank()) {
                    EnsureExpenseSessionResult.Error(
                        message = "Sesi kas server belum tersedia untuk pengeluaran kas.",
                        kind = OfflineCheckoutSyncFailureKind.VALIDATION
                    )
                } else {
                    EnsureExpenseSessionResult.Success(updatedExpense)
                }
            }
            is OfflineCashSessionSyncResult.Failed ->
                EnsureExpenseSessionResult.Error(
                    message = result.message,
                    kind = result.kind,
                    retryAfterSeconds = result.retryAfterSeconds,
                    isServerUnavailable = result.isServerUnavailable,
                )
            is OfflineCashSessionSyncResult.Skipped -> EnsureExpenseSessionResult.Error(
                message = result.message,
                kind = OfflineCheckoutSyncFailureKind.VALIDATION
            )
            is OfflineCashSessionSyncResult.Deferred -> EnsureExpenseSessionResult.Error(
                message = result.message,
                kind = OfflineCheckoutSyncFailureKind.VALIDATION
            )
        }
    }

    private suspend fun buildRequest(expense: LocalCashExpenseEntity): BuildExpenseSyncRequestResult {
        val resolvedDeviceId = expense.deviceId?.takeIf { it.isNotBlank() } ?: deviceId.takeIf { it.isNotBlank() }
        val sessionServerId = expense.cashSessionServerId?.takeIf { it.isNotBlank() }
        val sessionLocalId = expense.cashSessionLocalId
        if (expense.clientGeneratedId.isBlank()) {
            return BuildExpenseSyncRequestResult.Error("Client ID pengeluaran kas lokal belum tersedia.")
        }
        if (resolvedDeviceId == null) {
            return BuildExpenseSyncRequestResult.Error("Device ID belum tersedia. Pengeluaran kas belum bisa disinkronkan.")
        }
        if (sessionServerId == null) {
            return BuildExpenseSyncRequestResult.Error("Sesi kas server belum tersedia. Sync open harus berhasil lebih dulu.")
        }
        if (sessionLocalId == null) {
            return BuildExpenseSyncRequestResult.Error("Sesi kas lokal pengeluaran belum tersedia.")
        }
        val session = database.cashSessionDao().getByLocalId(sessionLocalId)
            ?: return BuildExpenseSyncRequestResult.Error("Sesi kas lokal pengeluaran tidak ditemukan.")
        if (session.cashierUserId.isBlank()) {
            return BuildExpenseSyncRequestResult.Error("Kasir pengeluaran kas lokal belum tersedia.")
        }
        if (!expense.amount.isPositive) {
            return BuildExpenseSyncRequestResult.Error("Nominal pengeluaran kas harus lebih besar dari nol.")
        }
        val note = expense.description?.trim()?.takeIf { it.isNotBlank() }
            ?: return BuildExpenseSyncRequestResult.Error("Catatan pengeluaran kas wajib diisi.")

        return BuildExpenseSyncRequestResult.Success(
            OfflineCashExpenseSyncRequestDto(
                clientGeneratedId = expense.clientGeneratedId,
                deviceId = resolvedDeviceId,
                cashierUserId = session.cashierUserId,
                serverCashSessionId = sessionServerId,
                amount = expense.amount.toBigDecimal(),
                category = expense.category?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_CATEGORY,
                note = note,
                occurredAt = expense.occurredAt.toOffsetDateTimeString()
            )
        )
    }

    private suspend fun markSyncingIfAllowed(localExpenseId: Long): Boolean {
        val now = System.currentTimeMillis()
        var locked = false
        database.withTransaction {
            locked = database.cashExpenseDao().markSyncingIfPendingOrFailed(
                localId = localExpenseId,
                syncing = SyncStatus.SYNCING,
                pending = SyncStatus.PENDING,
                failed = SyncStatus.FAILED,
                conflict = SyncStatus.CONFLICT,
                updatedAt = now
            ) > 0
            if (locked) {
                database.syncQueueDao().getLatestForEntityAndOperation(
                    entityLocalId = localExpenseId,
                    entityType = SyncEntityType.CASH_EXPENSE,
                    operation = SyncOperation.CREATE
                )?.let { queue ->
                    database.syncQueueDao().updateStatus(
                        id = queue.id,
                        status = SyncStatus.SYNCING,
                        lastError = null,
                        lastErrorCode = null,
                        retryIncrement = 0,
                        updatedAt = now
                    )
                }
            }
        }
        return locked
    }

    private suspend fun markSynced(localExpenseId: Long, serverId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            database.cashExpenseDao().markSynced(
                localId = localExpenseId,
                serverId = serverId,
                status = SyncStatus.SYNCED,
                syncedAt = now,
                updatedAt = now
            )
            database.syncQueueDao().getLatestForEntityAndOperation(
                entityLocalId = localExpenseId,
                entityType = SyncEntityType.CASH_EXPENSE,
                operation = SyncOperation.CREATE
            )?.let { queue ->
                database.syncQueueDao().updateStatus(
                    id = queue.id,
                    status = SyncStatus.SYNCED,
                    lastError = null,
                    lastErrorCode = null,
                    retryIncrement = 0,
                    updatedAt = now
                )
            }
        }
    }

    private suspend fun fail(
        localExpenseId: Long,
        message: String,
        retryIncrement: Int,
        kind: OfflineCheckoutSyncFailureKind = OfflineCheckoutSyncFailureKind.VALIDATION,
        errorCode: String? = null,
        retryAfterSeconds: Long? = null,
        isServerUnavailable: Boolean = false,
    ): OfflineCashExpenseSyncResult.Failed {
        val now = clockMillis()
        val effectiveRetryIncrement = if (kind == OfflineCheckoutSyncFailureKind.AUTH) 0 else retryIncrement
        database.withTransaction {
            val queue = database.syncQueueDao().getLatestForEntityAndOperation(
                entityLocalId = localExpenseId,
                entityType = SyncEntityType.CASH_EXPENSE,
                operation = SyncOperation.CREATE
            )
            val status = resolveSyncFailureStatus(
                kind = kind,
                existingRetryCount = queue?.retryCount ?: 0,
                retryIncrement = effectiveRetryIncrement,
            )
            database.cashExpenseDao().updateSyncStatus(
                localId = localExpenseId,
                status = status,
                syncedAt = null,
                updatedAt = now
            )
            queue?.let {
                database.syncQueueDao().updateStatus(
                    id = it.id,
                    status = status,
                    lastError = message,
                    lastErrorCode = errorCode,
                    retryIncrement = effectiveRetryIncrement,
                    updatedAt = now
                )
            }
        }
        return OfflineCashExpenseSyncResult.Failed(message, kind, retryAfterSeconds, isServerUnavailable)
    }

    private suspend fun deferFutureOccurredAt(
        localExpenseId: Long,
        message: String,
        errorCode: String,
        occurredAtMillis: Long,
        trustedNowMillis: Long,
    ): OfflineCashExpenseSyncResult.Deferred {
        database.withTransaction {
            database.cashExpenseDao().updateSyncStatus(
                localId = localExpenseId,
                status = SyncStatus.PENDING,
                syncedAt = null,
                updatedAt = trustedNowMillis,
            )
            database.syncQueueDao().getLatestForEntityAndOperation(
                entityLocalId = localExpenseId,
                entityType = SyncEntityType.CASH_EXPENSE,
                operation = SyncOperation.CREATE,
            )?.let { queue ->
                database.syncQueueDao().updateStatus(
                    id = queue.id,
                    status = SyncStatus.PENDING,
                    lastError = message,
                    lastErrorCode = errorCode,
                    retryIncrement = 0,
                    updatedAt = trustedNowMillis,
                )
            }
        }
        return OfflineCashExpenseSyncResult.Deferred(
            message = message,
            eligibleAtMillis = OfflineTimeConflictPolicy.eligibleAtMillis(occurredAtMillis),
            retryAfterSeconds = OfflineTimeConflictPolicy.secondsUntilEligible(
                occurredAtMillis = occurredAtMillis,
                trustedNowMillis = trustedNowMillis,
            ),
        )
    }

    private fun Long.toOffsetDateTimeString(): String =
        Instant.ofEpochMilli(this)
            .atZone(ZoneId.of("Asia/Jakarta"))
            .toOffsetDateTime()
            .toString()

    private sealed interface EnsureExpenseSessionResult {
        data class Success(val expense: LocalCashExpenseEntity) : EnsureExpenseSessionResult
        data class Error(
            val message: String,
            val kind: OfflineCheckoutSyncFailureKind,
            val retryAfterSeconds: Long? = null,
            val isServerUnavailable: Boolean = false,
        ) : EnsureExpenseSessionResult
    }

    private sealed interface BuildExpenseSyncRequestResult {
        data class Success(val request: OfflineCashExpenseSyncRequestDto) : BuildExpenseSyncRequestResult
        data class Error(val message: String) : BuildExpenseSyncRequestResult
    }

    private companion object {
        const val DEFAULT_AUTO_SYNC_LIMIT = 10
        const val DEFAULT_CATEGORY = "OPERASIONAL"
    }
}

sealed interface OfflineCashExpenseSyncResult {
    data class Success(
        val serverExpenseId: String,
        val syncStatus: String
    ) : OfflineCashExpenseSyncResult

    data class Deferred(
        val message: String,
        val eligibleAtMillis: Long,
        val retryAfterSeconds: Long? = null,
    ) : OfflineCashExpenseSyncResult

    data class Failed(
        val message: String,
        val kind: OfflineCheckoutSyncFailureKind = OfflineCheckoutSyncFailureKind.UNKNOWN,
        val retryAfterSeconds: Long? = null,
        val isServerUnavailable: Boolean = false,
    ) : OfflineCashExpenseSyncResult
}

data class OfflineCashExpenseBulkSyncResult(
    val total: Int,
    val successCount: Int,
    val failedCount: Int,
    val deferredCount: Int = 0,
    val authFailureCount: Int = 0,
    val transientFailureCount: Int = 0,
    val serverUnavailableFailureCount: Int = 0,
    val validationFailureCount: Int = 0,
    val maxRetryAfterSeconds: Long? = null,
    val minDeferredRetryAfterSeconds: Long? = null,
    val failedLocalIds: Set<Long> = emptySet(),
    val deferredLocalIds: Set<Long> = emptySet(),
) {
    val hasAuthFailure: Boolean get() = authFailureCount > 0
    val hasTransientFailure: Boolean get() = transientFailureCount > 0
    val hasServerUnavailableFailure: Boolean get() = serverUnavailableFailureCount > 0
}
