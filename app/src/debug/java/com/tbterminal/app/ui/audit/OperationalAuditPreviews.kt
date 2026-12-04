package com.tbterminal.app.ui.audit

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.tbterminal.app.ui.dashboard.owner.OwnerAuditSummaryUiState
import com.tbterminal.app.ui.dashboard.owner.OwnerRiwayatAktivitasScreen
import com.tbterminal.app.ui.dashboard.owner.PelangganFooterStatus
import com.tbterminal.app.ui.dashboard.owner.computeOwnerAuditSummary
import com.tbterminal.app.ui.dashboard.owner.sampleReferenceAuditLogs
import com.tbterminal.app.ui.theme.TbterminalappTheme

@Preview(name = "Riwayat Aktivitas - Phone", widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Riwayat Aktivitas - Phone Landscape", widthDp = 844, heightDp = 390, showBackground = true)
@Preview(name = "Riwayat Aktivitas - Font Besar", widthDp = 390, heightDp = 844, fontScale = 1.3f, showBackground = true)
@Preview(name = "Riwayat Aktivitas - Tablet Portrait", widthDp = 800, heightDp = 1280, showBackground = true)
@Preview(name = "Riwayat Aktivitas - Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Composable
private fun OperationalAuditPreview() {
    val logs = sampleReferenceAuditLogs()
    val summary = computeOwnerAuditSummary(
        displayedLogs = logs,
        totalLoadedSourceCount = logs.size,
        totalFromServer = logs.size.toLong()
    )
    TbterminalappTheme {
        OwnerRiwayatAktivitasScreen(
            summary = summary,
            periodPillLabel = "Hari ini",
            logs = logs,
            panelTitle = "Hari ini",
            sortLabel = "Urut: Terbaru",
            footerStatus = PelangganFooterStatus.END_OF_LIST,
            hasMorePages = false,
            isLoading = false,
            errorMessage = null,
            isSearchExpanded = false,
            searchQuery = "",
            isFiltered = false,
            isShowingAllPeriod = false,
            onBack = {},
            onOpenSearch = {},
            onCloseSearch = {},
            onSearchChanged = {},
            onOpenFilter = {},
            onEmptyActionClick = {},
            onRetry = {},
            onLogClick = {},
            onLoadMore = {},
            onRetryLoadMore = {},
            onNavSelect = {},
            autoFocusSearch = false
        )
    }
}

@Preview(name = "Riwayat Aktivitas - Kosong Phone", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun OperationalAuditEmptyPreview() {
    TbterminalappTheme {
        OwnerRiwayatAktivitasScreen(
            summary = OwnerAuditSummaryUiState(),
            periodPillLabel = "Hari ini",
            logs = emptyList(),
            panelTitle = "Hari ini",
            sortLabel = "Urut: Terbaru",
            footerStatus = PelangganFooterStatus.NONE,
            hasMorePages = false,
            isLoading = false,
            errorMessage = null,
            isSearchExpanded = false,
            searchQuery = "",
            isFiltered = false,
            isShowingAllPeriod = false,
            onBack = {},
            onOpenSearch = {},
            onCloseSearch = {},
            onSearchChanged = {},
            onOpenFilter = {},
            onEmptyActionClick = {},
            onRetry = {},
            onLogClick = {},
            onLoadMore = {},
            onRetryLoadMore = {},
            onNavSelect = {},
            autoFocusSearch = false
        )
    }
}
