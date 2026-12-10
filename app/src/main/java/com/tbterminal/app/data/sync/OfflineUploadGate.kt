package com.tbterminal.app.data.sync

/**
 * Fase 11b-1: upload antrean offline (transaksi, sesi kas, pengeluaran) ke endpoint lama
 * dinonaktifkan sampai sinkron `/api/v1/sync` dikerjakan di Fase 11b-2. Antrean TETAP disimpan.
 */
object OfflineUploadGate {
    const val ENABLED = false
    const val DISABLED_CODE = "OFFLINE_UPLOAD_DISABLED"
    const val DISABLED_REASON =
        "Upload offline dinonaktifkan sementara (Fase 11b-1). Antrean tetap tersimpan dan dikirim setelah Fase 11b-2."
}
