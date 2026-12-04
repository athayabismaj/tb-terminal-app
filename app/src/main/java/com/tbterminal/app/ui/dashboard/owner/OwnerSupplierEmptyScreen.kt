package com.tbterminal.app.ui.dashboard.owner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tbterminal.app.ui.components.RefreshableContent
import com.tbterminal.app.ui.components.TopFloatingCapsule
import com.tbterminal.app.ui.dashboard.LocalBackofficePageNavigation
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import com.tbterminal.app.ui.suppliers.SupplierStatusFilter
import com.tbterminal.app.ui.suppliers.SupplierUiState
import com.tbterminal.app.ui.theme.Brand
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OnBrand
import com.tbterminal.app.ui.theme.OwnerGreenInk
import com.tbterminal.app.ui.theme.OwnerQuickActionSurface
import com.tbterminal.app.ui.theme.OwnerTextMuted
import com.tbterminal.app.ui.theme.SurfaceWhite
import com.tbterminal.app.ui.theme.TbterminalappTheme

@Immutable
internal data class SupplierEmptySummaryUiState(
    val totalSuppliers: Long = 0L,
    val activeCount: Int = 0,
    val inactiveCount: Int = 0
)

@Immutable
internal data class SupplierEmptySpec(
    val icon: ImageVector,
    val iconContainerColor: Color,
    val iconTint: Color,
    val title: String,
    val description: String
)

internal fun SupplierUiState.toSupplierEmptySummary(): SupplierEmptySummaryUiState {
    return SupplierEmptySummaryUiState(
        totalSuppliers = totalSuppliers,
        activeCount = suppliers.count { it.isActive },
        inactiveCount = suppliers.count { !it.isActive }
    )
}

internal fun supplierEmptyStateSpecFor(
    searchQuery: String,
    isFiltered: Boolean
): SupplierEmptySpec {
    val trimmedQuery = searchQuery.trim()
    return when {
        trimmedQuery.isNotEmpty() -> SupplierEmptySpec(
            icon = OwnerIcons.Search,
            iconContainerColor = OwnerQuickActionSurface,
            iconTint = OwnerTextMuted,
            title = "\"$trimmedQuery\" tidak ditemukan",
            description = "Periksa ejaan atau cari dengan nomor HP."
        )
        isFiltered -> SupplierEmptySpec(
            icon = OwnerIcons.Search,
            iconContainerColor = OwnerQuickActionSurface,
            iconTint = OwnerTextMuted,
            title = "Supplier tidak ditemukan",
            description = "Ubah pilihan filter atau tambahkan supplier baru."
        )
        else -> SupplierEmptySpec(
            icon = OwnerIcons.Truck,
            iconContainerColor = SurfaceWhite,
            iconTint = OwnerGreenInk,
            title = "Belum ada supplier",
            description = "Tambahkan supplier untuk pencatatan transaksi pembelian, termin bayar, dan restok barang."
        )
    }
}

internal fun isSupplierErrorMessage(message: String?): Boolean {
    return message?.let {
        it.contains("gagal", ignoreCase = true) ||
            it.contains("tidak", ignoreCase = true) ||
            it.contains("kosong", ignoreCase = true)
    } == true
}

@Composable
internal fun OwnerSupplierEmptyRoute(
    uiState: SupplierUiState,
    canManage: Boolean,
    isSearchExpanded: Boolean,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onOpenFilter: () -> Unit,
    onAddSupplierClick: () -> Unit,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)?,
    onDashboardClick: () -> Unit,
    onDismissMessage: () -> Unit,
    loadingContent: @Composable (isTablet: Boolean) -> Unit
) {
    val destinationNavigator = LocalAdminDestinationNavigator.current
    val pageBack = LocalBackofficePageNavigation.current.onBack
    val navigateBack: () -> Unit = onBack ?: pageBack ?: {
        destinationNavigator?.invoke(AdminDestination.MoreHub) ?: onDashboardClick()
    }

    BackHandler(enabled = isSearchExpanded) {
        onCloseSearch()
    }
    BackHandler(enabled = !isSearchExpanded) {
        navigateBack()
    }

    fun handleNavSelect(destination: DashboardNavDestination) {
        when (destination) {
            DashboardNavDestination.BERANDA ->
                destinationNavigator?.invoke(AdminDestination.Dashboard) ?: onDashboardClick()
            DashboardNavDestination.TRANSAKSI ->
                destinationNavigator?.invoke(AdminDestination.TransactionsHub)
            DashboardNavDestination.KEUANGAN ->
                destinationNavigator?.invoke(AdminDestination.FinanceHub)
            DashboardNavDestination.STOK ->
                destinationNavigator?.invoke(AdminDestination.StockHub)
            DashboardNavDestination.MENU -> navigateBack()
        }
    }

    val isFiltered = uiState.statusFilter != SupplierStatusFilter.ALL
    val summary = uiState.toSupplierEmptySummary()
    val hasError = isSupplierErrorMessage(uiState.message)
    val isInitialLoading = uiState.isLoading && uiState.suppliers.isEmpty()
    val isInitialError = hasError && uiState.suppliers.isEmpty() && !uiState.isLoading
    val emptySpec = supplierEmptyStateSpecFor(
        searchQuery = uiState.searchQuery,
        isFiltered = isFiltered
    )

    Box(modifier = Modifier.fillMaxSize()) {
        RefreshableContent(
            isRefreshing = uiState.isLoading && uiState.suppliers.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            OwnerSupplierEmptyScreen(
                summary = summary,
                isSearchExpanded = isSearchExpanded,
                searchQuery = uiState.searchQuery,
                isFiltered = isFiltered,
                onBack = navigateBack,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onSearchChanged = onSearchChanged,
                onOpenFilter = onOpenFilter,
                onNavSelect = ::handleNavSelect,
                centerPanelContent = !isInitialLoading,
                panelContent = { isTablet ->
                    when {
                        isInitialLoading -> loadingContent(isTablet)
                        isInitialError -> SupplierEmptyCenteredError(
                            message = uiState.message ?: "Supplier gagal dimuat.",
                            onRetry = onRefresh
                        )
                        else -> EmptyState(
                            icon = emptySpec.icon,
                            iconContainerColor = emptySpec.iconContainerColor,
                            iconTint = emptySpec.iconTint,
                            title = emptySpec.title,
                            description = emptySpec.description,
                            showAddButton = canManage,
                            onAddCustomerClick = onAddSupplierClick,
                            buttonTestTag = "supplier-add",
                            buttonLabel = "Tambah supplier",
                            modifier = if (isTablet) Modifier.widthIn(max = 360.dp) else Modifier
                        )
                    }
                }
            )
        }

        TopFloatingCapsule(
            message = if (!hasError) uiState.message else null,
            error = if (hasError && !isInitialError) uiState.message else null,
            onDismiss = onDismissMessage,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp, start = 20.dp, end = 20.dp)
        )
    }
}

@Composable
internal fun OwnerSupplierEmptyScreen(
    summary: SupplierEmptySummaryUiState,
    isSearchExpanded: Boolean,
    searchQuery: String,
    isFiltered: Boolean,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onOpenFilter: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit,
    panelContent: @Composable (isTablet: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    autoFocusSearch: Boolean = true,
    centerPanelContent: Boolean = true,
    initialPhoneHeaderCollapsed: Boolean = false
) {
    OwnerSecondaryEmptyScaffold(
        title = "Supplier",
        topBar = {
            SupplierTopBar(
                isSearchExpanded = isSearchExpanded,
                searchQuery = searchQuery,
                isFiltered = isFiltered,
                showCollapsedAddCta = false,
                onBack = onBack,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onSearchChanged = onSearchChanged,
                onOpenFilter = onOpenFilter,
                onAddSupplierClick = {},
                autoFocusSearch = autoFocusSearch
            )
        },
        summaryContent = { isTablet ->
            SupplierSummaryStats(summary = summary, isTablet = isTablet)
        },
        statsContent = { isTablet ->
            SupplierBreakdownCard(summary = summary, isTablet = isTablet)
        },
        onNavSelect = onNavSelect,
        centerPanelContent = centerPanelContent,
        initialPhoneHeaderCollapsed = initialPhoneHeaderCollapsed,
        panelContent = panelContent,
        modifier = modifier
    )
}

@Composable
internal fun SupplierTopBar(
    isSearchExpanded: Boolean,
    searchQuery: String,
    isFiltered: Boolean,
    showCollapsedAddCta: Boolean,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onOpenFilter: () -> Unit,
    onAddSupplierClick: () -> Unit,
    autoFocusSearch: Boolean,
    modifier: Modifier = Modifier
) {
    OwnerSecondaryTopBar(
        title = "Supplier",
        isSearchExpanded = isSearchExpanded,
        searchQuery = searchQuery,
        isFiltered = isFiltered,
        showCollapsedAddCta = showCollapsedAddCta,
        onBack = onBack,
        onOpenSearch = onOpenSearch,
        onCloseSearch = onCloseSearch,
        onSearchChanged = onSearchChanged,
        onOpenFilter = onOpenFilter,
        onAddClick = onAddSupplierClick,
        autoFocusSearch = autoFocusSearch,
        backTestTag = "supplier-back-btn",
        searchTestTag = "supplier-toggle-search",
        filterTestTag = "supplier-open-filter",
        searchBackTestTag = "supplier-search-back",
        searchInputTestTag = "supplier-search-input",
        searchClearTestTag = "supplier-search-clear",
        searchPlaceholder = "Cari nama atau nomor HP...",
        searchContentDescription = "Cari supplier",
        filterContentDescription = "Filter supplier",
        collapsedAddTestTag = "supplier-collapsed-cta",
        collapsedAddContentDescription = "Tambah supplier",
        modifier = modifier
    )
}

@Composable
internal fun SupplierSummaryStats(
    summary: SupplierEmptySummaryUiState,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    OwnerSecondaryHeroSummary(
        label = "Total supplier",
        totalCount = summary.totalSuppliers,
        unitLabel = "supplier",
        totalCountTestTag = "supplier-total-count",
        activePillLabel = if (summary.totalSuppliers > 0L) "${summary.activeCount} aktif" else null,
        activePillTestTag = "supplier-active-pill",
        isTablet = isTablet,
        modifier = modifier
    )
}

@Composable
internal fun SupplierBreakdownCard(
    summary: SupplierEmptySummaryUiState,
    modifier: Modifier = Modifier,
    isTablet: Boolean = false
) {
    val statsItems = remember(summary.activeCount, summary.inactiveCount) {
        listOf(
            GreenHeaderStatSpec(
                label = "Aktif",
                value = summary.activeCount.toString(),
                testTag = "supplier-stat-active"
            ),
            GreenHeaderStatSpec(
                label = "Nonaktif",
                value = summary.inactiveCount.toString(),
                testTag = "supplier-stat-inactive"
            )
        )
    }

    GreenHeaderStatsCard(
        items = statsItems,
        modifier = modifier,
        verticalPadding = if (isTablet) 14.dp else 16.dp,
        columnHorizontalPadding = 16.dp
    )
}

@Composable
private fun SupplierEmptyCenteredError(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = message,
            style = ownerTextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Muted
            ),
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = OnBrand)
        ) {
            Text(
                text = "Muat ulang",
                style = ownerTextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnBrand
                )
            )
        }
    }
}

@Preview(
    name = "OwnerSupplierEmptyPhone",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
internal fun OwnerSupplierEmptyPhonePreview() {
    TbterminalappTheme {
        val spec = supplierEmptyStateSpecFor(searchQuery = "", isFiltered = false)
        OwnerSupplierEmptyScreen(
            summary = SupplierEmptySummaryUiState(),
            isSearchExpanded = false,
            searchQuery = "",
            isFiltered = false,
            onBack = {},
            onOpenSearch = {},
            onCloseSearch = {},
            onSearchChanged = {},
            onOpenFilter = {},
            onNavSelect = {},
            panelContent = { isTablet ->
                EmptyState(
                    icon = spec.icon,
                    iconContainerColor = spec.iconContainerColor,
                    iconTint = spec.iconTint,
                    title = spec.title,
                    description = spec.description,
                    showAddButton = true,
                    onAddCustomerClick = {},
                    buttonTestTag = "supplier-add",
                    buttonLabel = "Tambah supplier",
                    modifier = if (isTablet) Modifier.widthIn(max = 360.dp) else Modifier
                )
            }
        )
    }
}

@Preview(
    name = "OwnerSupplierEmptyTablet",
    showBackground = true,
    widthDp = 1024,
    heightDp = 768
)
@Composable
internal fun OwnerSupplierEmptyTabletPreview() {
    TbterminalappTheme {
        val spec = supplierEmptyStateSpecFor(searchQuery = "", isFiltered = false)
        OwnerSupplierEmptyScreen(
            summary = SupplierEmptySummaryUiState(),
            isSearchExpanded = false,
            searchQuery = "",
            isFiltered = false,
            onBack = {},
            onOpenSearch = {},
            onCloseSearch = {},
            onSearchChanged = {},
            onOpenFilter = {},
            onNavSelect = {},
            panelContent = { isTablet ->
                EmptyState(
                    icon = spec.icon,
                    iconContainerColor = spec.iconContainerColor,
                    iconTint = spec.iconTint,
                    title = spec.title,
                    description = spec.description,
                    showAddButton = true,
                    onAddCustomerClick = {},
                    buttonTestTag = "supplier-add",
                    buttonLabel = "Tambah supplier",
                    modifier = if (isTablet) Modifier.widthIn(max = 360.dp) else Modifier
                )
            }
        )
    }
}

@Preview(
    name = "OwnerSupplierSearchNotFoundPhone",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
internal fun OwnerSupplierSearchNotFoundPhonePreview() {
    TbterminalappTheme {
        val query = "PT Maju"
        val spec = supplierEmptyStateSpecFor(searchQuery = query, isFiltered = false)
        OwnerSupplierEmptyScreen(
            summary = SupplierEmptySummaryUiState(),
            isSearchExpanded = true,
            searchQuery = query,
            isFiltered = false,
            onBack = {},
            onOpenSearch = {},
            onCloseSearch = {},
            onSearchChanged = {},
            onOpenFilter = {},
            onNavSelect = {},
            autoFocusSearch = false,
            panelContent = { isTablet ->
                EmptyState(
                    icon = spec.icon,
                    iconContainerColor = spec.iconContainerColor,
                    iconTint = spec.iconTint,
                    title = spec.title,
                    description = spec.description,
                    showAddButton = true,
                    onAddCustomerClick = {},
                    buttonTestTag = "supplier-add",
                    buttonLabel = "Tambah supplier",
                    modifier = if (isTablet) Modifier.widthIn(max = 360.dp) else Modifier
                )
            }
        )
    }
}
