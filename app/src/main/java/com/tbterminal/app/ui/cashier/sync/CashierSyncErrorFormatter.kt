package com.tbterminal.app.ui.cashier.sync

import com.tbterminal.app.data.local.model.SyncStatus
import com.tbterminal.app.data.sync.CashSessionActiveBlockingMatcher
import com.tbterminal.app.data.sync.OfflineTimeConflictPolicy
import com.tbterminal.app.data.sync.SyncErrorCategory
import com.tbterminal.app.data.sync.SyncErrorClassifier
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object CashierSyncErrorFormatter {
    fun formatReason(
        syncStatus: SyncStatus,
        lastError: String?,
        lastErrorCode: String?,
        deferredUntilMillis: Long? = null,
    ): String? {
        if (syncStatus == SyncStatus.SYNCED) return null
        val normalizedCode = lastErrorCode?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val rawMessage = lastError?.trim().orEmpty()

        if (syncStatus == SyncStatus.PENDING &&
            OfflineTimeConflictPolicy.isOccurredAtInvalidCode(normalizedCode) &&
            deferredUntilMillis != null
        ) {
            val hhmm = Instant.ofEpochMilli(deferredUntilMillis)
                .atZone(ZoneId.systemDefault())
                .format(TIME_FORMATTER)
            return "Jam data lebih maju dari jam server. Akan dikirim otomatis setelah $hhmm."
        }

        if (normalizedCode == CashSessionActiveBlockingMatcher.ERROR_CODE_ACTIVE_SESSION_BLOCKING_OPEN) {
            return "Menunggu sesi kas sebelumnya selesai ditutup di server."
        }

        KNOWN_CODE_MESSAGES[normalizedCode]?.let { return it }

        if (rawMessage.isBlank()) {
            return when (syncStatus) {
                SyncStatus.FAILED -> "Data belum bisa dikirim ke server. Coba sinkronkan ulang."
                SyncStatus.CONFLICT -> "Data berbeda dengan aturan di server. Perlu dicek owner."
                SyncStatus.IN_REVIEW -> "Data menunggu tinjauan owner."
                SyncStatus.PENDING, SyncStatus.SYNCING, SyncStatus.SYNCED -> null
            }
        }

        val classification = SyncErrorClassifier.classifyMessage(
            message = rawMessage,
            errorCode = normalizedCode.ifBlank { null },
        )

        return when (classification.category) {
            SyncErrorCategory.NETWORK ->
                "Koneksi ke server terputus saat mengirim data. Data akan dikirim ulang saat server tersambung."
            SyncErrorCategory.AUTH ->
                "Sesi login sudah berakhir. Silakan login ulang untuk melanjutkan pengiriman data."
            SyncErrorCategory.CONFLICT -> formatConflictMessage(rawMessage, classification.recommendation)
            SyncErrorCategory.VALIDATION -> cleanTechnicalText(rawMessage)
                .ifBlank { "Data tidak sesuai ketentuan server. Periksa kembali lalu coba lagi." }
            SyncErrorCategory.UNKNOWN -> cleanTechnicalText(rawMessage)
                .ifBlank { "Data belum bisa dikirim ke server. Coba sinkronkan ulang." }
        }
    }

    private fun formatConflictMessage(rawMessage: String, defaultRecommendation: String): String {
        val lower = rawMessage.lowercase(Locale.ROOT)
        return when {
            lower.contains("stok") || lower.contains("stock") || lower.contains("insufficient") ->
                "Stok barang di server tidak mencukupi. Minta owner mengecek stok sebelum kirim ulang."
            lower.contains("pelanggan") || lower.contains("customer") ->
                "Data pelanggan belum terdaftar atau berubah di server. Perlu dicek oleh owner."
            lower.contains("sesi kas") || lower.contains("cash session") || lower.contains("already closed") || lower.contains("sudah ditutup") ->
                "Sesi kas di server sudah ditutup atau berbeda. Minta owner meninjau data ini."
            lower.contains("produk") || lower.contains("product") ->
                "Produk tidak ditemukan atau berubah di server. Perlu dicek oleh owner."
            else -> defaultRecommendation
        }
    }

    private fun cleanTechnicalText(raw: String): String {
        return raw
            .replace(Regex("\\s*\\(\\d{3}\\)\\s*$"), "")
            .replace(Regex("HTTP\\s+\\d{3}", RegexOption.IGNORE_CASE), "kendala server")
            .trim()
    }

    private val KNOWN_CODE_MESSAGES = mapOf(
        "OFFLINE_PRICE_CONFLICT" to "Harga produk di server berubah. Minta owner meninjau transaksi ini.",
        "OFFLINE_ROUNDING_CONFLICT" to "Aturan pembulatan kas di server berubah. Perlu dicek owner.",
        "OFFLINE_TAX_CONFLICT" to "Aturan pajak di server berubah. Perlu dicek owner.",
        "OFFLINE_UNIT_CONFLICT" to "Satuan produk berbeda dengan data server. Perlu dicek owner.",
        "OFFLINE_OCCURRED_AT_INVALID" to "Jam perangkat tidak cocok atau waktu transaksi di luar rentang sesi kas.",
        "OFFLINE_OPENED_AT_INVALID" to "Sesi kas offline melewati batas 72 jam atau jam perangkat terlalu cepat dari server.",
        "OFFLINE_CLOSED_AT_INVALID" to "Waktu tutup sesi tidak sesuai dengan waktu buka sesi atau jam server.",
        "FORBIDDEN_CASH_SESSION_ROLE" to "Akun ini tidak memiliki izin untuk membuka sesi kas.",
        "RATE_LIMITED" to "Server sedang sibuk. Coba sinkronkan lagi beberapa saat lagi.",
        "TOO_MANY_REQUESTS" to "Server sedang sibuk. Coba sinkronkan lagi beberapa saat lagi.",
        "INVALID_RECEIPT_NUMBER_FORMAT" to "Format nomor nota tidak valid. Hubungi owner untuk memeriksa versi aplikasi.",
        "INVALID_TERMINAL_CODE" to "Kode terminal tidak valid. Periksa pengaturan terminal pada perangkat ini.",
        "DEVICE_ID_REQUIRED" to "ID perangkat tidak terbaca saat mengirim transaksi.",
        "RECEIPT_ISSUED_AT_REQUIRED" to "Waktu penerbitan nomor nota tidak lengkap.",
        "INVALID_RECEIPT_ISSUED_AT" to "Format waktu penerbitan nomor nota tidak valid.",
        "TERMINAL_NOT_FOUND" to "Kode terminal tidak ditemukan di server. Hubungi owner untuk mendaftarkan ulang.",
        "TERMINAL_CODE_TAKEN" to "Kode terminal sudah dipakai oleh perangkat lain.",
        "TERMINAL_DEVICE_ALREADY_REGISTERED" to "Perangkat ini sudah terdaftar pada kode terminal lain.",
        "TERMINAL_NOT_REGISTERED" to "Perangkat belum terdaftar atau sudah dipindahkan ke HP lain. Buka Pengaturan Perangkat untuk cek status terminal.",
        "TERMINAL_DEVICE_MISMATCH" to "Kode terminal pada nota tidak cocok dengan perangkat ini di server. Sinkronkan status terminal.",
        "RECEIPT_DATE_MISMATCH" to "Tanggal nomor nota tidak cocok dengan waktu transaksi di server. Periksa jam perangkat.",
        "RECEIPT_NUMBER_CONFLICT" to "Nomor nota sudah dipakai transaksi lain di server. Minta owner meninjau atau sinkronkan urutan terminal.",
    )

    private val TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("id-ID"))
}
