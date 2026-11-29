package com.tbterminal.app.data.local.receipt

import androidx.room.withTransaction
import com.tbterminal.app.data.local.database.CachedTerminalConfig
import com.tbterminal.app.data.local.database.LocalAppSettingsDataSource
import com.tbterminal.app.data.local.database.TbTerminalDatabase
import com.tbterminal.app.data.local.entity.LocalReceiptCounterEntity
import com.tbterminal.app.data.model.PosTerminalDto
import com.tbterminal.app.data.model.ReassignTerminalRequestDto
import com.tbterminal.app.data.model.ReassignTerminalResponseDto
import com.tbterminal.app.data.model.RegisterTerminalRequestDto
import com.tbterminal.app.data.network.SystemApi
import com.tbterminal.app.data.remote.NetworkResult
import com.tbterminal.app.data.remote.SalesApi
import com.tbterminal.app.data.remote.safeApiCall
import com.tbterminal.app.data.sync.TrustedOfflineClock
import com.tbterminal.app.data.sync.defaultElapsedRealtimeMillis
import java.time.LocalDate

data class AllocatedReceiptNumber(
    val receiptNumber: String,
    val terminalCode: String,
    val dateWib: String,
    val sequence: Int,
    val issuedAtMillis: Long,
    val issuedAtIso: String,
)

sealed interface ReceiptAllocationResult {
    data class Success(val allocation: AllocatedReceiptNumber) : ReceiptAllocationResult
    data class TerminalNotRegistered(val message: String) : ReceiptAllocationResult
    data class RecoveryRequiredAfterRestore(val message: String) : ReceiptAllocationResult
    data class Failed(val message: String) : ReceiptAllocationResult
}

sealed interface TerminalSyncResult {
    data class Synced(
        val terminal: PosTerminalDto,
        val serverMaxSequence: Int,
        val effectiveLocalSequence: Int,
    ) : TerminalSyncResult

    data class Unregistered(val message: String) : TerminalSyncResult
    data class Failed(val code: String, val message: String) : TerminalSyncResult
}

sealed interface TerminalActionResult<out T> {
    data class Success<T>(val data: T) : TerminalActionResult<T>
    data class Error(val code: String, val message: String) : TerminalActionResult<Nothing>
}

class TerminalReceiptSequenceManager(
    private val database: TbTerminalDatabase,
    private val localAppSettingsDataSource: LocalAppSettingsDataSource,
    private val deviceIdProvider: () -> String,
    private val trustedOfflineClock: TrustedOfflineClock? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val elapsedRealtimeMillis: () -> Long = { defaultElapsedRealtimeMillis() },
    private val systemApiProvider: (() -> SystemApi)? = null,
    private val salesApiProvider: (() -> SalesApi)? = null,
) {
    fun getDeviceId(): String = deviceIdProvider().trim()

    suspend fun getCachedTerminalConfig(): CachedTerminalConfig {
        return localAppSettingsDataSource.getTerminalConfig()
    }

    suspend fun isRecoveryRequiredAfterRestore(): Boolean {
        return localAppSettingsDataSource.isReceiptCounterRecoveryRequired()
    }

    /**
     * Allocates the next receipt number inside an already-open Room transaction.
     * Used by [com.tbterminal.app.data.local.checkout.LocalCheckoutService] so transaction insert,
     * stock decrement, sync queue insert, and counter increment commit atomically.
     */
    suspend fun allocateInsideCurrentTransaction(occurredAtMillis: Long): ReceiptAllocationResult {
        if (localAppSettingsDataSource.isReceiptCounterRecoveryRequired()) {
            return ReceiptAllocationResult.RecoveryRequiredAfterRestore(
                RECOVERY_REQUIRED_MESSAGE
            )
        }
        val terminalCode = localAppSettingsDataSource.getTerminalCode()
        if (!ReceiptNumberFormatter.isValidTerminalCode(terminalCode)) {
            return ReceiptAllocationResult.TerminalNotRegistered(
                TERMINAL_NOT_REGISTERED_MESSAGE
            )
        }
        val validCode = terminalCode!!
        val date = ReceiptNumberFormatter.dateWibFromMillis(occurredAtMillis)
        val dateWib = ReceiptNumberFormatter.isoDateWib(date)
        val counterDao = database.receiptCounterDao()
        val existing = counterDao.get(validCode, dateWib)
        val nextSeq = (existing?.lastSequence ?: 0) + 1
        if (nextSeq > MAX_DAILY_SEQUENCE) {
            return ReceiptAllocationResult.Failed(
                "Batas nomor nota harian (999999) pada terminal $validCode sudah tercapai."
            )
        }
        counterDao.upsert(
            LocalReceiptCounterEntity(
                terminalCode = validCode,
                dateWib = dateWib,
                lastSequence = nextSeq,
                updatedAt = occurredAtMillis,
            )
        )
        val receiptNumber = ReceiptNumberFormatter.format(date, validCode, nextSeq)
        return ReceiptAllocationResult.Success(
            AllocatedReceiptNumber(
                receiptNumber = receiptNumber,
                terminalCode = validCode,
                dateWib = dateWib,
                sequence = nextSeq,
                issuedAtMillis = occurredAtMillis,
                issuedAtIso = ReceiptNumberFormatter.toWibOffsetIso(occurredAtMillis),
            )
        )
    }

    /**
     * Allocates the next receipt number in its own Room transaction right before online checkout POST.
     * If recovery after backup restore is required or local terminal code is empty, tries syncing
     * with the server first.
     */
    suspend fun allocateForOnlineCheckout(): ReceiptAllocationResult {
        val needsSync = localAppSettingsDataSource.isReceiptCounterRecoveryRequired() ||
            !ReceiptNumberFormatter.isValidTerminalCode(localAppSettingsDataSource.getTerminalCode())
        if (needsSync) {
            when (val syncResult = syncFromServer()) {
                is TerminalSyncResult.Unregistered -> {
                    return ReceiptAllocationResult.TerminalNotRegistered(TERMINAL_NOT_REGISTERED_MESSAGE)
                }
                is TerminalSyncResult.Failed -> {
                    if (localAppSettingsDataSource.isReceiptCounterRecoveryRequired()) {
                        return ReceiptAllocationResult.RecoveryRequiredAfterRestore(RECOVERY_REQUIRED_MESSAGE)
                    }
                    if (!ReceiptNumberFormatter.isValidTerminalCode(localAppSettingsDataSource.getTerminalCode())) {
                        return ReceiptAllocationResult.TerminalNotRegistered(TERMINAL_NOT_REGISTERED_MESSAGE)
                    }
                }
                is TerminalSyncResult.Synced -> Unit
            }
        }
        val issuedAtMillis = trustedOfflineClock?.nowMillis() ?: clockMillis()
        trustedOfflineClock?.advanceLastTrustedFloor(issuedAtMillis)
        return database.withTransaction {
            allocateInsideCurrentTransaction(issuedAtMillis)
        }
    }

    /**
     * Rolls back the local sequence by 1 ONLY if [receiptNumber] is still the latest sequence
     * for its (terminalCode, dateWib). Used on definite non-ambiguous 4xx rejections.
     */
    suspend fun rollbackIfLatest(receiptNumber: String): Boolean {
        val parsed = ReceiptNumberFormatter.parse(receiptNumber) ?: return false
        val updatedAt = trustedOfflineClock?.nowMillis() ?: clockMillis()
        return database.withTransaction {
            database.receiptCounterDao().rollbackIfLatest(
                terminalCode = parsed.terminalCode,
                dateWib = parsed.isoDateWib,
                expectedSequence = parsed.sequence,
                updatedAt = updatedAt,
            ) > 0
        }
    }

    suspend fun syncFromServer(): TerminalSyncResult {
        val systemApi = systemApiProvider?.invoke()
            ?: return TerminalSyncResult.Failed("API_UNAVAILABLE", "Layanan sinkronisasi terminal belum tersedia.")
        val deviceId = getDeviceId()
        if (deviceId.isBlank()) {
            return TerminalSyncResult.Failed("DEVICE_ID_REQUIRED", "Device ID perangkat tidak tersedia.")
        }

        val meResult = safeApiCall {
            systemApi.getMyTerminal(deviceId = deviceId, headerDeviceId = deviceId)
        }
        return when (meResult) {
            is NetworkResult.Success -> {
                val body = meResult.data
                if (!body.success) {
                    TerminalSyncResult.Failed(
                        code = body.code ?: "TERMINAL_SYNC_FAILED",
                        message = body.message ?: body.error ?: "Gagal memeriksa status terminal.",
                    )
                } else {
                    val terminal = body.data
                    val now = trustedOfflineClock?.nowMillis() ?: clockMillis()
                    if (terminal == null || !terminal.isActive) {
                        localAppSettingsDataSource.clearTerminalConfig(now)
                        TerminalSyncResult.Unregistered(
                            body.message ?: "Perangkat belum terdaftar ke kode terminal."
                        )
                    } else {
                        localAppSettingsDataSource.setTerminalConfig(
                            terminalCode = terminal.terminalCode,
                            label = terminal.label,
                            syncedAtMillis = now,
                        )
                        syncMaxSequenceForTerminal(terminal)
                    }
                }
            }
            is NetworkResult.Error -> TerminalSyncResult.Failed(meResult.code, meResult.message)
            is NetworkResult.Exception -> TerminalSyncResult.Failed(
                code = "NETWORK_UNAVAILABLE",
                message = meResult.e.message ?: "Koneksi ke server bermasalah.",
            )
        }
    }

    private suspend fun syncMaxSequenceForTerminal(terminal: PosTerminalDto): TerminalSyncResult {
        val salesApi = salesApiProvider?.invoke()
            ?: return TerminalSyncResult.Failed("API_UNAVAILABLE", "Layanan sinkronisasi nomor nota belum tersedia.")
        val deviceId = getDeviceId()
        val reqElapsed = elapsedRealtimeMillis()
        val maxResult = safeApiCall {
            salesApi.getReceiptSequenceMax(
                deviceId = deviceId,
                terminalCode = terminal.terminalCode,
                headerDeviceId = deviceId,
            )
        }
        val resElapsed = elapsedRealtimeMillis()

        return when (maxResult) {
            is NetworkResult.Success -> {
                val body = maxResult.data
                val dto = body.data
                if (!body.success || dto == null) {
                    TerminalSyncResult.Failed(
                        code = body.code ?: "SEQUENCE_SYNC_FAILED",
                        message = body.message ?: body.error ?: "Gagal mengambil urutan nota terakhir dari server.",
                    )
                } else {
                    if (!dto.serverTime.isNullOrBlank()) {
                        trustedOfflineClock?.recordServerSample(dto.serverTime, reqElapsed, resElapsed)
                    }
                    val now = trustedOfflineClock?.nowMillis() ?: clockMillis()
                    val date = runCatching { LocalDate.parse(dto.date) }.getOrNull()
                        ?: ReceiptNumberFormatter.dateWibFromMillis(now)
                    val dateWib = ReceiptNumberFormatter.isoDateWib(date)
                    val datePrefix = "TRX-${ReceiptNumberFormatter.ddMMyyyy(date)}-${terminal.terminalCode}-%"
                    val localTxMax = database.transactionDao()
                        .getTransactionCodesForDatePrefix(datePrefix)
                        .mapNotNull { ReceiptNumberFormatter.parse(it)?.sequence }
                        .maxOrNull() ?: 0

                    var effectiveSeq = 0
                    database.withTransaction {
                        val existing = database.receiptCounterDao().get(terminal.terminalCode, dateWib)
                        effectiveSeq = maxOf(
                            existing?.lastSequence ?: 0,
                            localTxMax,
                            dto.maxSequence,
                        )
                        database.receiptCounterDao().upsert(
                            LocalReceiptCounterEntity(
                                terminalCode = terminal.terminalCode,
                                dateWib = dateWib,
                                lastSequence = effectiveSeq,
                                updatedAt = now,
                            )
                        )
                    }
                    localAppSettingsDataSource.setReceiptCounterRecoveryRequired(
                        required = false,
                        updatedAtMillis = now,
                    )
                    TerminalSyncResult.Synced(
                        terminal = terminal,
                        serverMaxSequence = dto.maxSequence,
                        effectiveLocalSequence = effectiveSeq,
                    )
                }
            }
            is NetworkResult.Error -> TerminalSyncResult.Failed(maxResult.code, maxResult.message)
            is NetworkResult.Exception -> TerminalSyncResult.Failed(
                code = "NETWORK_UNAVAILABLE",
                message = maxResult.e.message ?: "Koneksi ke server bermasalah.",
            )
        }
    }

    suspend fun listAllTerminals(): TerminalActionResult<List<PosTerminalDto>> {
        val systemApi = systemApiProvider?.invoke()
            ?: return TerminalActionResult.Error("API_UNAVAILABLE", "Layanan terminal belum tersedia.")
        return when (val result = safeApiCall { systemApi.getTerminals() }) {
            is NetworkResult.Success -> {
                val body = result.data
                val list = body.data
                if (body.success && list != null) {
                    TerminalActionResult.Success(list)
                } else {
                    TerminalActionResult.Error(
                        code = body.code ?: "TERMINALS_LIST_FAILED",
                        message = body.message ?: body.error ?: "Daftar terminal gagal dimuat.",
                    )
                }
            }
            is NetworkResult.Error -> TerminalActionResult.Error(result.code, result.message)
            is NetworkResult.Exception -> TerminalActionResult.Error(
                code = "NETWORK_UNAVAILABLE",
                message = result.e.message ?: "Koneksi bermasalah saat memuat daftar terminal.",
            )
        }
    }

    suspend fun registerTerminal(
        terminalCode: String,
        label: String?,
    ): TerminalActionResult<PosTerminalDto> {
        val normalizedCode = terminalCode.trim()
        if (!ReceiptNumberFormatter.isValidTerminalCode(normalizedCode)) {
            return TerminalActionResult.Error(
                code = "INVALID_TERMINAL_CODE",
                message = "Kode terminal harus 2 digit angka antara 01 dan 99.",
            )
        }
        val systemApi = systemApiProvider?.invoke()
            ?: return TerminalActionResult.Error("API_UNAVAILABLE", "Layanan terminal belum tersedia.")
        val deviceId = getDeviceId()
        return when (
            val result = safeApiCall {
                systemApi.registerTerminal(
                    RegisterTerminalRequestDto(
                        terminalCode = normalizedCode,
                        deviceId = deviceId,
                        label = label?.trim()?.takeIf(String::isNotBlank),
                    )
                )
            }
        ) {
            is NetworkResult.Success -> {
                val body = result.data
                val terminal = body.data
                if (body.success && terminal != null) {
                    val now = trustedOfflineClock?.nowMillis() ?: clockMillis()
                    localAppSettingsDataSource.setTerminalConfig(
                        terminalCode = terminal.terminalCode,
                        label = terminal.label,
                        syncedAtMillis = now,
                    )
                    syncMaxSequenceForTerminal(terminal)
                    TerminalActionResult.Success(terminal)
                } else {
                    TerminalActionResult.Error(
                        code = body.code ?: "REGISTER_TERMINAL_FAILED",
                        message = body.message ?: body.error ?: "Gagal mendaftarkan terminal.",
                    )
                }
            }
            is NetworkResult.Error -> TerminalActionResult.Error(result.code, result.message)
            is NetworkResult.Exception -> TerminalActionResult.Error(
                code = "NETWORK_UNAVAILABLE",
                message = result.e.message ?: "Koneksi bermasalah saat mendaftarkan terminal.",
            )
        }
    }

    suspend fun reassignTerminal(
        terminalCode: String,
        label: String?,
    ): TerminalActionResult<ReassignTerminalResponseDto> {
        val normalizedCode = terminalCode.trim()
        if (!ReceiptNumberFormatter.isValidTerminalCode(normalizedCode)) {
            return TerminalActionResult.Error(
                code = "INVALID_TERMINAL_CODE",
                message = "Kode terminal harus 2 digit angka antara 01 dan 99.",
            )
        }
        val systemApi = systemApiProvider?.invoke()
            ?: return TerminalActionResult.Error("API_UNAVAILABLE", "Layanan terminal belum tersedia.")
        val deviceId = getDeviceId()
        return when (
            val result = safeApiCall {
                systemApi.reassignTerminal(
                    terminalCode = normalizedCode,
                    request = ReassignTerminalRequestDto(
                        deviceId = deviceId,
                        label = label?.trim()?.takeIf(String::isNotBlank),
                    )
                )
            }
        ) {
            is NetworkResult.Success -> {
                val body = result.data
                val payload = body.data
                if (body.success && payload != null) {
                    val now = trustedOfflineClock?.nowMillis() ?: clockMillis()
                    localAppSettingsDataSource.setTerminalConfig(
                        terminalCode = payload.terminal.terminalCode,
                        label = payload.terminal.label,
                        syncedAtMillis = now,
                    )
                    syncMaxSequenceForTerminal(payload.terminal)
                    TerminalActionResult.Success(payload)
                } else {
                    TerminalActionResult.Error(
                        code = body.code ?: "REASSIGN_TERMINAL_FAILED",
                        message = body.message ?: body.error ?: "Gagal memindahkan kode terminal.",
                    )
                }
            }
            is NetworkResult.Error -> TerminalActionResult.Error(result.code, result.message)
            is NetworkResult.Exception -> TerminalActionResult.Error(
                code = "NETWORK_UNAVAILABLE",
                message = result.e.message ?: "Koneksi bermasalah saat memindahkan kode terminal.",
            )
        }
    }

    companion object {
        const val MAX_DAILY_SEQUENCE = 999_999
        const val TERMINAL_NOT_REGISTERED_MESSAGE =
            "Perangkat belum terdaftar ke kode terminal. Buka Pengaturan Perangkat untuk mendaftarkan terminal terlebih dahulu."
        const val RECOVERY_REQUIRED_MESSAGE =
            "Database baru dipulihkan dari backup. Hubungkan ke server terlebih dahulu untuk menyinkronkan nomor nota sebelum bertransaksi."
    }
}
