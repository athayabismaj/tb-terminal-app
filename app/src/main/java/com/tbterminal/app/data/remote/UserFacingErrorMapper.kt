package com.tbterminal.app.data.remote

/** One source of truth for transport errors shown to users. Business error codes stay available to ViewModels. */
internal object UserFacingErrorMapper {
    fun message(
        httpStatus: Int? = null,
        code: String? = null,
        backendMessage: String? = null,
        retryAfterSeconds: Long? = null,
    ): String {
        val normalizedCode = code?.trim()?.uppercase().orEmpty()
        val resolvedStatus = httpStatus ?: normalizedCode
            .removePrefix("HTTP_")
            .toIntOrNull()
        val waitDuration = retryAfterSeconds?.takeIf { it > 0L }?.let(::formatRetryWaitDuration)

        return when {
            normalizedCode == "NETWORK_TIMEOUT" -> "Request terlalu lama. Periksa koneksi lalu coba lagi."
            normalizedCode == "NETWORK_UNAVAILABLE" -> "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler."
            normalizedCode == "CONNECTION_FAILED" || normalizedCode == "CONNECT_TIMEOUT" ->
                "Server tidak merespons. Pastikan server aktif atau coba lagi nanti."
            normalizedCode in NETWORK_CODES -> "Koneksi bermasalah. Periksa jaringan dan status server."
            normalizedCode in INVALID_RESPONSE_CODES -> "Respons server tidak dapat diproses. Silakan coba lagi."
            normalizedCode == "TOO_MANY_ATTEMPTS" -> {
                if (waitDuration != null) {
                    "Terlalu banyak percobaan gagal. Coba lagi dalam $waitDuration."
                } else {
                    "Terlalu banyak percobaan gagal. Tunggu sebentar lalu coba lagi."
                }
            }
            normalizedCode == "MANAGER_APPROVER_LOCKED" -> {
                if (waitDuration != null) {
                    "Terlalu banyak PIN manager salah. Persetujuan akun ini dikunci sementara. Coba lagi dalam $waitDuration."
                } else {
                    "Terlalu banyak PIN manager salah. Persetujuan akun ini dikunci sementara. Coba lagi nanti."
                }
            }
            normalizedCode == "PIN_LOCKED" || resolvedStatus == 423 -> {
                if (waitDuration != null) {
                    "PIN terkunci sementara. Coba lagi dalam $waitDuration."
                } else {
                    "PIN terkunci sementara. Tunggu sebentar lalu coba lagi."
                }
            }
            normalizedCode == "RATE_LIMITED" || normalizedCode == "TOO_MANY_REQUESTS" || resolvedStatus == 429 -> {
                if (waitDuration != null) {
                    "Terlalu banyak percobaan. Tunggu $waitDuration lalu coba lagi."
                } else {
                    "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
                }
            }
            normalizedCode == "TERMINAL_CODE_TAKEN" -> "Kode terminal sudah digunakan oleh perangkat lain. Pilih kode lain."
            normalizedCode == "TERMINAL_DEVICE_ALREADY_REGISTERED" -> "Perangkat ini sudah terdaftar aktif pada kode terminal lain."
            normalizedCode == "TERMINAL_NOT_FOUND" -> "Kode terminal tidak ditemukan di server."
            normalizedCode == "TERMINAL_NOT_REGISTERED" -> "Perangkat belum terdaftar ke kode terminal. Daftarkan di Pengaturan Perangkat."
            normalizedCode == "TERMINAL_DEVICE_MISMATCH" -> "Kode terminal tidak cocok dengan perangkat ini di server."
            normalizedCode == "RECEIPT_DATE_MISMATCH" -> "Tanggal nomor nota tidak sesuai dengan waktu server."
            normalizedCode == "RECEIPT_NUMBER_CONFLICT" -> "Nomor nota sudah terpakai di server."
            normalizedCode == "INVALID_TERMINAL_CODE" -> "Kode terminal harus 2 digit angka antara 01 dan 99."
            normalizedCode == "INVALID_RECEIPT_NUMBER_FORMAT" -> "Format nomor nota tidak valid."
            normalizedCode == "DEVICE_ID_REQUIRED" -> "ID perangkat wajib diisi."
            normalizedCode == "RECEIPT_ISSUED_AT_REQUIRED" || normalizedCode == "INVALID_RECEIPT_ISSUED_AT" -> {
                "Waktu penerbitan nomor nota tidak valid."
            }
            resolvedStatus == 400 -> {
                if (!backendMessage.isNullOrBlank() &&
                    !backendMessage.startsWith("Format error") &&
                    !backendMessage.startsWith("Server menolak")
                ) {
                    backendMessage
                } else {
                    "Input tidak valid. Periksa kembali data yang diisi."
                }
            }
            resolvedStatus == 401 -> {
                if (!backendMessage.isNullOrBlank() &&
                    !backendMessage.startsWith("Format error") &&
                    !backendMessage.startsWith("Server menolak")
                ) {
                    backendMessage
                } else {
                    "Sesi Anda telah habis. Silakan login kembali."
                }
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

    fun isNetworkOrServerMessage(message: String?): Boolean {
        if (message.isNullOrBlank()) return false
        val lower = message.lowercase()
        return NETWORK_OR_SERVER_KEYWORDS.any { it in lower }
    }

    private val NETWORK_CODES = setOf(
        "CONNECTION_INTERRUPTED",
    )
    private val INVALID_RESPONSE_CODES = setOf("INVALID_RESPONSE", "EMPTY_BODY")
    private val NETWORK_OR_SERVER_KEYWORDS = listOf(
        "koneksi",
        "jaringan",
        "internet",
        "terhubung",
        "terputus",
        "tersambung",
        "timeout",
        "terlalu lama",
        "network",
        "offline",
        "server",
        "gangguan",
        "tidak merespons",
    )
}
