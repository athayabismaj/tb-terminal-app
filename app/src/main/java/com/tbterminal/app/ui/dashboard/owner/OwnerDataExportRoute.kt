package com.tbterminal.app.ui.dashboard.owner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.data.repository.AnalyticsRepository
import com.tbterminal.app.data.repository.ReportCsvType
import com.tbterminal.app.ui.dashboard.LocalBackofficePageNavigation
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import com.tbterminal.app.ui.export.DataExportViewModel

@Composable
internal fun OwnerDataExportRoute(
    analyticsRepository: AnalyticsRepository,
    onDashboardClick: () -> Unit,
    onSalesTransactionsClick: () -> Unit,
    onFinanceClick: () -> Unit,
    onStockClick: () -> Unit,
    onBackToPrevious: (() -> Unit)? = null,
) {
    val viewModel: DataExportViewModel = viewModel(
        factory = DataExportViewModel.factory(analyticsRepository = analyticsRepository),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val destinationNavigator = LocalAdminDestinationNavigator.current
    val pageNavigation = LocalBackofficePageNavigation.current

    var pendingExport by remember { mutableStateOf<ReportCsvType?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val type = pendingExport
        pendingExport = null
        if (uri != null && type != null) {
            val output = runCatching { context.contentResolver.openOutputStream(uri) }.getOrNull()
            if (output != null) {
                viewModel.exportCsv(type, output)
            } else {
                viewModel.notifyExportOpenFailed()
            }
        }
    }

    val navigateBack: () -> Unit = onBackToPrevious ?: pageNavigation.onBack ?: {
        destinationNavigator?.invoke(AdminDestination.MoreHub) ?: onDashboardClick()
    }

    val handleNavSelect: (DashboardNavDestination) -> Unit = { nav ->
        when (nav) {
            DashboardNavDestination.BERANDA ->
                destinationNavigator?.invoke(AdminDestination.Dashboard) ?: onDashboardClick()
            DashboardNavDestination.TRANSAKSI ->
                destinationNavigator?.invoke(AdminDestination.TransactionsHub) ?: onSalesTransactionsClick()
            DashboardNavDestination.KEUANGAN ->
                destinationNavigator?.invoke(AdminDestination.FinanceHub) ?: onFinanceClick()
            DashboardNavDestination.STOK ->
                destinationNavigator?.invoke(AdminDestination.StockHub) ?: onStockClick()
            DashboardNavDestination.MENU -> navigateBack()
        }
    }

    OwnerDataExportScreen(
        uiState = uiState,
        onDateRangeChanged = viewModel::setDateRange,
        onExportCsv = { type ->
            if (!uiState.isExporting) {
                pendingExport = type
                exportLauncher.launch("${type.path}-${uiState.startDate}-${uiState.endDate}.csv")
            }
        },
        onDismissFeedback = viewModel::clearFeedback,
        onBack = navigateBack,
        onNavSelect = handleNavSelect,
    )
}
