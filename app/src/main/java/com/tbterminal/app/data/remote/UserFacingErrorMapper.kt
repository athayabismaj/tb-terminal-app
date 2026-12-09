package com.tbterminal.app.data.remote

import java.util.Locale

/**
 * One source of truth for transport & API error messages shown to users.
 * Decisions are driven strictly by `error.code`, `httpStatus`, and structured `details`.
 */
internal object UserFacingErrorMapper {
    fun message(
        httpStatus: Int? = null,
        code: String? = null,
        backendMessage: String? = null,
        retryAfterSeconds: Long? = null,
        parsedError: ParsedApiError? = null,
    ): String {
        val normalizedCode = code?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val resolvedStatus = httpStatus ?: normalizedCode
            .removePrefix("HTTP_")
            .toIntOrNull()
        val effectiveRetryAfter = retryAfterSeconds ?: parsedError?.retryAfterSeconds
        val waitDuration = effectiveRetryAfter?.takeIf { it > 0L }?.let(::formatRetryWaitDuration)

        return when {
            normalizedCode == ApiErrorCodes.NETWORK_TIMEOUT ->
                "Request terlalu lama. Periksa koneksi lalu coba lagi."
            normalizedCode == ApiErrorCodes.NETWORK_UNAVAILABLE ->
                "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler."
            normalizedCode == ApiErrorCodes.CONNECTION_FAILED || normalizedCode == ApiErrorCodes.CONNECT_TIMEOUT ->
                "Server tidak merespons. Pastikan server aktif atau coba lagi nanti."
            normalizedCode == ApiErrorCodes.CONNECTION_INTERRUPTED ->
                "Koneksi bermasalah. Periksa jaringan dan status server."
            normalizedCode in INVALID_RESPONSE_CODES ->
                "Respons server tidak dapat diproses. Silakan coba lagi."

            normalizedCode == ApiErrorCodes.APP_UPDATE_REQUIRED || resolvedStatus == 426 ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Versi aplikasi sudah tidak didukung. Silakan perbarui aplikasi."
            normalizedCode == ApiErrorCodes.TENANT_SUSPENDED ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Usaha sedang dinonaktifkan sementara. Hubungi administrator."
            normalizedCode == ApiErrorCodes.MEMBERSHIP_DISABLED ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Keanggotaan Anda pada usaha ini dinonaktifkan. Hubungi pemilik usaha."
            normalizedCode == ApiErrorCodes.PASSWORD_CHANGE_REQUIRED ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Anda wajib mengganti kata sandi terlebih dahulu sebelum melanjutkan."
            normalizedCode == ApiErrorCodes.TENANT_SELECTION_REQUIRED ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Akun ini memiliki lebih dari satu usaha. Pilih usaha untuk melanjutkan."
            normalizedCode == ApiErrorCodes.DEFAULT_CREDENTIAL_FORBIDDEN ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Kredensial bawaan tidak diizinkan pada environment production."
            normalizedCode == ApiErrorCodes.RESET_CODE_INVALID ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Kode verifikasi tidak valid atau telah kedaluwarsa."

            normalizedCode == ApiErrorCodes.PLAN_LIMIT_REACHED -> formatPlanLimitMessage(parsedError, backendMessage)

            normalizedCode == ApiErrorCodes.INVALID_PIN -> {
                val left = parsedError?.attemptsLeft
                if (left != null) {
                    "PIN salah. Sisa $left percobaan."
                } else {
                    "PIN salah. Silakan coba lagi."
                }
            }
            normalizedCode == ApiErrorCodes.PIN_MAX_ATTEMPTS_EXCEEDED ->
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Terlalu banyak percobaan PIN salah. Silakan login ulang."
            normalizedCode == "TOO_MANY_ATTEMPTS" -> {
                if (waitDuration != null) {
                    "Terlalu banyak percobaan gagal. Coba lagi dalam $waitDuration."
                } else {
                    "Terlalu banyak percobaan gagal. Tunggu sebentar lalu coba lagi."
                }
            }
            normalizedCode == ApiErrorCodes.MANAGER_APPROVER_LOCKED -> {
                if (waitDuration != null) {
                    "Terlalu banyak PIN manager salah. Persetujuan akun ini dikunci sementara. Coba lagi dalam $waitDuration."
                } else {
                    "Terlalu banyak PIN manager salah. Persetujuan akun ini dikunci sementara. Coba lagi nanti."
                }
            }
            normalizedCode == ApiErrorCodes.PIN_LOCKED || resolvedStatus == 423 -> {
                if (waitDuration != null) {
                    "PIN terkunci sementara. Coba lagi dalam $waitDuration."
                } else {
                    "PIN terkunci sementara. Tunggu sebentar lalu coba lagi."
                }
            }
            normalizedCode == ApiErrorCodes.RATE_LIMITED || normalizedCode == "TOO_MANY_REQUESTS" || resolvedStatus == 429 -> {
                if (waitDuration != null) {
                    "Terlalu banyak percobaan. Tunggu $waitDuration lalu coba lagi."
                } else {
                    "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
                }
            }
            normalizedCode == ApiErrorCodes.TERMINAL_CODE_TAKEN ->
                "Kode terminal sudah digunakan oleh perangkat lain. Pilih kode lain."
            normalizedCode == ApiErrorCodes.TERMINAL_DEVICE_ALREADY_REGISTERED ->
                "Perangkat ini sudah terdaftar aktif pada kode terminal lain."
            normalizedCode == ApiErrorCodes.TERMINAL_NOT_FOUND ->
                "Kode terminal tidak ditemukan di server."
            normalizedCode == ApiErrorCodes.TERMINAL_NOT_REGISTERED ->
                "Perangkat belum terdaftar ke kode terminal. Daftarkan di Pengaturan Perangkat."
            normalizedCode == ApiErrorCodes.TERMINAL_DEVICE_MISMATCH ->
                "Kode terminal tidak cocok dengan perangkat ini di server."
            normalizedCode == ApiErrorCodes.RECEIPT_DATE_MISMATCH ->
                "Tanggal nomor nota tidak sesuai dengan waktu server."
            normalizedCode == ApiErrorCodes.RECEIPT_NUMBER_CONFLICT ->
                "Nomor nota sudah terpakai di server."
            normalizedCode == ApiErrorCodes.INVALID_TERMINAL_CODE ->
                "Kode terminal harus 2 digit angka antara 01 dan 99."
            normalizedCode == ApiErrorCodes.INVALID_RECEIPT_NUMBER_FORMAT ->
                "Format nomor nota tidak valid."
            normalizedCode == ApiErrorCodes.DEVICE_ID_REQUIRED ->
                "ID perangkat wajib diisi."
            normalizedCode == ApiErrorCodes.RECEIPT_ISSUED_AT_REQUIRED || normalizedCode == ApiErrorCodes.INVALID_RECEIPT_ISSUED_AT ->
                "Waktu penerbitan nomor nota tidak valid."
            resolvedStatus == 400 || resolvedStatus == 422 -> {
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Input tidak valid. Periksa kembali data yang diisi."
            }
            resolvedStatus == 401 -> {
                backendMessage?.takeIf(String::isNotBlank)
                    ?: "Sesi Anda telah habis. Silakan login kembali."
            }
            resolvedStatus == 403 -> "Anda tidak memiliki akses ke fitur ini."
            resolvedStatus == 404 -> "Data yang diminta tidak ditemukan."
            resolvedStatus == 409 -> "Data berubah atau sedang diproses. Muat ulang lalu coba lagi."
            resolvedStatus != null && resolvedStatus >= 500 ->
                "Server sedang mengalami gangguan. Silakan coba beberapa saat lagi."
            !backendMessage.isNullOrBlank() -> backendMessage
            else -> "Permintaan belum dapat diproses. Silakan coba lagi."
        }
    }

    private fun formatPlanLimitMessage(parsed: ParsedApiError?, backendMessage: String?): String {
        val resource = parsed?.planLimitResource
        val current = parsed?.planLimitCurrent
        val max = parsed?.planLimitMax
        if (resource != null && current != null && max != null) {
            return "Batas paket untuk $resource telah tercapai ($current/$max). Upgrade paket usaha untuk menambah kapasitas."
        }
        if (resource != null && max != null) {
            return "Batas paket untuk $resource (maksimal $max) telah tercapai. Upgrade paket usaha untuk menambah kapasitas."
        }
        return backendMessage?.takeIf(String::isNotBlank)
            ?: "Batas kuota paket langganan usaha telah tercapai. Upgrade paket untuk melanjutkan."
    }

    fun isNetworkErrorCode(code: String?): Boolean {
        val normalized = code?.trim()?.uppercase(Locale.ROOT) ?: return false
        return normalized in NETWORK_ERROR_CODES
    }

    @Deprecated("Legacy 11b/11c UI bridge; Fase 11a code must use isNetworkErrorCode(code)")
    fun isNetworkOrServerMessage(message: String?): Boolean {
        if (message.isNullOrBlank()) return false
        val lower = message.trim().lowercase(Locale.ROOT)
        return lower.contains("koneksi") ||
            lower.contains("internet") ||
            lower.contains("server sedang") ||
            lower.contains("server tidak") ||
            lower.contains("request terlalu lama") ||
            lower.contains("timeout") ||
            lower.contains("jaringan")
    }

    internal fun formatRetryWaitDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(1L)
        if (safe < 60L) {
            return "$safe detik"
        }
        val minutes = safe / 60L
        val remainingSeconds = safe % 60L
        return if (remainingSeconds == 0L) {
            "$minutes menit"
        } else {
            "$minutes menit $remainingSeconds detik"
        }
    }

    private val INVALID_RESPONSE_CODES = setOf(
        ApiErrorCodes.INVALID_RESPONSE,
        ApiErrorCodes.EMPTY_BODY,
    )

    private val NETWORK_ERROR_CODES = setOf(
        ApiErrorCodes.NETWORK_TIMEOUT,
        ApiErrorCodes.NETWORK_UNAVAILABLE,
        ApiErrorCodes.CONNECTION_FAILED,
        ApiErrorCodes.CONNECT_TIMEOUT,
        ApiErrorCodes.CONNECTION_INTERRUPTED,
        "HTTP_502",
        "HTTP_503",
        "HTTP_504",
        ApiErrorCodes.SERVICE_UNAVAILABLE,
    )

    private val KNOWN_NETWORK_AND_SERVER_MESSAGES = setOf(
        "Request terlalu lama. Periksa koneksi lalu coba lagi.",
        "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler.",
        "Server tidak merespons. Pastikan server aktif atau coba lagi nanti.",
        "Koneksi bermasalah. Periksa jaringan dan status server.",
        "Server sedang mengalami gangguan. Silakan coba beberapa saat lagi.",
    )
}
