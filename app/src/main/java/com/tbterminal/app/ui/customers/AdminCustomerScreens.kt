package com.tbterminal.app.ui.customers

import com.tbterminal.app.ui.common.sanitizeWholeRupiahInput

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.data.model.Customer
import com.tbterminal.app.data.repository.CustomerRepository
import com.tbterminal.app.ui.dashboard.admin.AdminDashboardShell
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.cashier.CashierDestination
import com.tbterminal.app.ui.dashboard.cashier.CashierOwnerScreenHost
import com.tbterminal.app.ui.dashboard.isOwnerPersona
import com.tbterminal.app.ui.dashboard.owner.CustomerSortOrder
import com.tbterminal.app.ui.dashboard.owner.OwnerDetailPelangganRoute
import com.tbterminal.app.ui.dashboard.owner.OwnerPelangganRoute
import com.tbterminal.app.ui.dashboard.owner.OwnerTambahPelangganRoute
import com.tbterminal.app.ui.dashboard.owner.ownerTextStyle
import com.tbterminal.app.ui.theme.Brand
import com.tbterminal.app.ui.theme.Ink
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OnBrand
import com.tbterminal.app.ui.components.RefreshableContent
import com.tbterminal.app.ui.components.AppConfirmationSpec
import com.tbterminal.app.ui.components.AppConfirmDialog
import com.tbterminal.app.ui.components.AppEmptyState
import com.tbterminal.app.ui.components.AppErrorState
import com.tbterminal.app.ui.components.AppSnackbar
import com.tbterminal.app.ui.components.SkeletonBox
import com.tbterminal.app.ui.components.TbMobileControlSheet
import com.tbterminal.app.ui.components.TbMobileFilterButton
import com.tbterminal.app.ui.components.TbMobileSheetDoneButton
import com.tbterminal.app.ui.components.TbPagination
import com.tbterminal.app.ui.components.TopFloatingCapsule
import com.tbterminal.app.navigation.AppAccessPolicy
import com.tbterminal.app.navigation.AppCapability
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable

fun AdminCustomerListScreen(
    name: String,
    role: String,
    customerRepository: CustomerRepository,
    onDashboardClick: () -> Unit,
    onProductsClick: () -> Unit,
    onAddProductClick: () -> Unit,
    onProductCategoriesClick: () -> Unit,
    onProductUnitsClick: () -> Unit,
    onCashReconciliationClick: () -> Unit = {},
    onSalesTransactionsClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onPriceManagementClick: () -> Unit = {},
    onStockOpnameClick: () -> Unit,
    onStockOpnameFormClick: () -> Unit,
    onIncomingGoodsClick: () -> Unit,
    onIncomingGoodsFormClick: () -> Unit,
    onSupplierDebtsClick: () -> Unit,
    onReceivablesClick: () -> Unit = {},
    onCustomersClick: () -> Unit,
    onOperationalAuditClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onAddCustomerClick: () -> Unit,
    onEditCustomerClick: (String) -> Unit,
    onCustomerDetailClick: (String) -> Unit,
    onBackToPrevious: (() -> Unit)? = null,
    onLogout: () -> Unit,
    viewModel: CustomerListViewModel = viewModel(
        factory = CustomerListViewModel.factory(customerRepository)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var customerToDeactivate by remember { mutableStateOf<Customer?>(null) }
    var wasDisplayed by rememberSaveable { mutableStateOf(false) }
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var showFilterPopup by rememberSaveable { mutableStateOf(false) }
    var showSummaryPopup by rememberSaveable { mutableStateOf(false) }
    val canManage = AppAccessPolicy.can(role, AppCapability.MANAGE_CUSTOMERS)
    val isFiltered = uiState.categoryFilter != CustomerCategoryFilter.ALL || uiState.statusFilter != CustomerStatusFilter.ALL

    LaunchedEffect(viewModel) {
        // Navigation reuses the list entry; refresh edits/deactivations made in a child page on return.
        if (wasDisplayed) viewModel.refresh()
        wasDisplayed = true
    }

    var sortOrder by rememberSaveable { mutableStateOf(CustomerSortOrder.NAME_ASC) }
    val renderCustomers: @Composable () -> Unit = {
        OwnerPelangganRoute(
            uiState = uiState,
            canManage = canManage,
            isSearchExpanded = isSearchExpanded,
            sortOrder = sortOrder,
            onOpenSearch = { isSearchExpanded = true },
            onCloseSearch = {
                isSearchExpanded = false
                if (uiState.searchQuery.isNotEmpty()) {
                    viewModel.onSearchChanged("")
                }
            },
            onSearchChanged = viewModel::onSearchChanged,
            onOpenFilter = { showFilterPopup = true },
            onAddCustomerClick = onAddCustomerClick,
            onCustomerDetailClick = onCustomerDetailClick,
            onRefresh = viewModel::refresh,
            onLoadNextPage = viewModel::nextPage,
            onRetryLoadMore = { page -> viewModel.loadCustomers(page) },
            onBack = onBackToPrevious ?: onDashboardClick,
            onDashboardClick = onDashboardClick,
            onDismissMessage = viewModel::clearMessage,
            loadingContent = { isTablet ->
                CustomerListLoading(compact = !isTablet)
            },
            errorContent = {
                CustomerCenteredError(
                    message = uiState.errorMessage ?: "Pelanggan gagal dimuat. Silakan periksa koneksi atau coba lagi.",
                    onRetry = viewModel::refresh
                )
            }
        )
        if (showFilterPopup) {
            CustomerFilterBottomSheet(
                uiState = uiState,
                onDismiss = { showFilterPopup = false },
                onApply = viewModel::onFilterApplied,
                sortOrder = sortOrder,
                onSortApply = { sortOrder = it }
            )
        }
    }

    if (isOwnerPersona(role)) {
        renderCustomers()
        return
    }

    CashierOwnerScreenHost(
        userName = name,
        role = role,
        activeDestination = CashierDestination.Customers,
        showPhoneBottomBar = true,
        onBack = onBackToPrevious ?: onDashboardClick,
        onLogout = onLogout,
        onDashboardClick = onDashboardClick,
        onReceivablesClick = onReceivablesClick,
        onCustomersClick = {},
    ) {
        renderCustomers()
    }
}

@Composable
fun AdminCustomerFormScreen(
    name: String,
    role: String,
    customerRepository: CustomerRepository,
    customerId: String?,
    onDashboardClick: () -> Unit,
    onProductsClick: () -> Unit,
    onAddProductClick: () -> Unit,
    onProductCategoriesClick: () -> Unit,
    onProductUnitsClick: () -> Unit,
    onCashReconciliationClick: () -> Unit = {},
    onSalesTransactionsClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onPriceManagementClick: () -> Unit = {},
    onStockOpnameClick: () -> Unit,
    onStockOpnameFormClick: () -> Unit,
    onIncomingGoodsClick: () -> Unit,
    onIncomingGoodsFormClick: () -> Unit,
    onSupplierDebtsClick: () -> Unit,
    onReceivablesClick: () -> Unit = {},
    onCustomersClick: () -> Unit,
    onOperationalAuditClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onBackToCustomers: () -> Unit,
    onLogout: () -> Unit,
    viewModel: CustomerFormViewModel = viewModel(
        factory = CustomerFormViewModel.factory(customerRepository, customerId)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val renderCustomerForm: @Composable () -> Unit = {
        OwnerTambahPelangganRoute(
            uiState = uiState,
            onInputChanged = viewModel::onInputChanged,
            onSave = viewModel::save,
            onSavedReset = viewModel::resetSavedState,
            onBack = onBackToCustomers,
            onDashboardClick = onDashboardClick
        )
    }

    if (isOwnerPersona(role)) {
        renderCustomerForm()
        return
    }

    CashierOwnerScreenHost(
        userName = name,
        role = role,
        activeDestination = CashierDestination.Customers,
        showPhoneBottomBar = false,
        onBack = onBackToCustomers,
        onLogout = onLogout,
        onDashboardClick = onDashboardClick,
        onReceivablesClick = onReceivablesClick,
        onCustomersClick = onCustomersClick,
    ) {
        renderCustomerForm()
    }
}

@Composable
fun AdminCustomerDetailScreen(
    name: String,
    role: String,
    customerRepository: CustomerRepository,
    customerId: String,
    onDashboardClick: () -> Unit,
    onProductsClick: () -> Unit,
    onAddProductClick: () -> Unit,
    onProductCategoriesClick: () -> Unit,
    onProductUnitsClick: () -> Unit,
    onCashReconciliationClick: () -> Unit = {},
    onSalesTransactionsClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onPriceManagementClick: () -> Unit = {},
    onStockOpnameClick: () -> Unit,
    onStockOpnameFormClick: () -> Unit,
    onIncomingGoodsClick: () -> Unit,
    onIncomingGoodsFormClick: () -> Unit,
    onSupplierDebtsClick: () -> Unit,
    onReceivablesClick: () -> Unit = {},
    onCustomersClick: () -> Unit,
    onOperationalAuditClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onEditCustomerClick: (String) -> Unit,
    onLogout: () -> Unit,
    viewModel: CustomerDetailViewModel = viewModel(
        factory = CustomerDetailViewModel.factory(customerRepository, customerId)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val canManage = AppAccessPolicy.can(role, AppCapability.MANAGE_CUSTOMERS)
    var wasDisplayed by rememberSaveable(customerId) { mutableStateOf(false) }

    LaunchedEffect(viewModel, customerId) {
        if (wasDisplayed) viewModel.loadDetail()
        wasDisplayed = true
    }

    val renderCustomerDetail: @Composable () -> Unit = {
        OwnerDetailPelangganRoute(
            uiState = uiState,
            canManage = canManage,
            onBack = onCustomersClick,
            onRetry = viewModel::loadDetail,
            onEditCustomerClick = onEditCustomerClick,
            onDeactivateConfirm = viewModel::deactivate,
            onClearActionError = viewModel::clearActionError,
            onDeactivatedReset = viewModel::resetDeactivatedState,
            onDashboardClick = onDashboardClick,
            onActivateClick = viewModel::activate,
            onUndoActivateClick = viewModel::undoActivate,
            onReactivatedReset = viewModel::resetReactivatedState
        )
    }

    if (isOwnerPersona(role)) {
        renderCustomerDetail()
        return
    }

    CashierOwnerScreenHost(
        userName = name,
        role = role,
        activeDestination = CashierDestination.Customers,
        showPhoneBottomBar = false,
        onBack = onCustomersClick,
        onLogout = onLogout,
        onDashboardClick = onDashboardClick,
        onReceivablesClick = onReceivablesClick,
        onCustomersClick = onCustomersClick,
    ) {
        renderCustomerDetail()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomerFilterBottomSheet(
    uiState: CustomerListUiState,
    onDismiss: () -> Unit,
    onApply: (CustomerCategoryFilter, CustomerStatusFilter) -> Unit,
    sortOrder: CustomerSortOrder? = null,
    onSortApply: ((CustomerSortOrder) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember(uiState.categoryFilter) { mutableStateOf(uiState.categoryFilter) }
    var selectedStatus by remember(uiState.statusFilter) { mutableStateOf(uiState.statusFilter) }
    var selectedSort by remember(sortOrder) { mutableStateOf(sortOrder ?: CustomerSortOrder.NAME_ASC) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .background(Color(0xFFCBD5E1), RoundedCornerShape(2.dp))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Filter Pelanggan",
                        style = ownerTextStyle(
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                    )
                    Text(
                        text = "Atur tipe dan status pelanggan",
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Normal,
                            color = Muted
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1F5F9))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup filter",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Section 1: TIPE PELANGGAN
            Text(
                text = "Tipe pelanggan",
                style = ownerTextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomerFilterOptionCard(
                    label = "Semua Tipe",
                    isSelected = selectedCategory == CustomerCategoryFilter.ALL,
                    onClick = { selectedCategory = CustomerCategoryFilter.ALL },
                    modifier = Modifier.weight(1f)
                )
                CustomerFilterOptionCard(
                    label = "Umum",
                    isSelected = selectedCategory == CustomerCategoryFilter.GENERAL,
                    onClick = { selectedCategory = CustomerCategoryFilter.GENERAL },
                    modifier = Modifier.weight(1f)
                )
                CustomerFilterOptionCard(
                    label = "Kontraktor",
                    isSelected = selectedCategory == CustomerCategoryFilter.CONTRACTOR,
                    onClick = { selectedCategory = CustomerCategoryFilter.CONTRACTOR },
                    modifier = Modifier.weight(1f)
                )
            }

            // Section 2: STATUS PELANGGAN
            Text(
                text = "Status pelanggan",
                style = ownerTextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomerFilterOptionCard(
                    label = CustomerStatusFilter.ALL.chipLabel,
                    isSelected = selectedStatus == CustomerStatusFilter.ALL,
                    onClick = { selectedStatus = CustomerStatusFilter.ALL },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer-filter-status-all")
                )
                CustomerFilterOptionCard(
                    label = CustomerStatusFilter.ACTIVE.chipLabel,
                    isSelected = selectedStatus == CustomerStatusFilter.ACTIVE,
                    onClick = { selectedStatus = CustomerStatusFilter.ACTIVE },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer-filter-status-active")
                )
                CustomerFilterOptionCard(
                    label = CustomerStatusFilter.INACTIVE.chipLabel,
                    isSelected = selectedStatus == CustomerStatusFilter.INACTIVE,
                    onClick = { selectedStatus = CustomerStatusFilter.INACTIVE },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer-filter-status-inactive")
                )
            }

            if (sortOrder != null && onSortApply != null) {
                Text(
                    text = "Urutan",
                    style = ownerTextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomerSortOrder.entries.forEach { order ->
                        CustomerFilterOptionCard(
                            label = order.label,
                            isSelected = selectedSort == order,
                            onClick = { selectedSort = order },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Footer Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        selectedCategory = CustomerCategoryFilter.ALL
                        selectedStatus = CustomerStatusFilter.ALL
                        selectedSort = CustomerSortOrder.NAME_ASC
                        onApply(CustomerCategoryFilter.ALL, CustomerStatusFilter.ALL)
                        onSortApply?.invoke(CustomerSortOrder.NAME_ASC)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("customer-filter-reset"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF256B57)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF256B57))
                ) {
                    Text(
                        text = "Reset",
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Brand
                        )
                    )
                }

                Button(
                    onClick = {
                        onApply(selectedCategory, selectedStatus)
                        onSortApply?.invoke(selectedSort)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("customer-filter-apply"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF256B57),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text(
                        text = "Terapkan",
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
    }
}

@Composable
internal fun CustomerFilterOptionCard(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(44.dp)
            .semantics { selected = isSelected },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) Color(0xFFEAF3EF) else Color.White,
        border = BorderStroke(
            1.dp,
            if (isSelected) Color(0xFF256B57) else Color(0xFFE2E8F0)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = ownerTextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) Brand else Ink
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isSelected) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color(0xFF256B57),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomerListLoading(compact: Boolean) {
    if (compact) {
        Column(
            modifier = Modifier.fillMaxWidth().testTag("customer-card-skeleton-list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(4) { CustomerCardSkeleton() }
        }
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth().testTag("customer-table-skeleton"),
            color = CustomerSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CustomerLine.copy(alpha = 0.8f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                SkeletonBox(Modifier.fillMaxWidth(0.32f).height(14.dp))
                Spacer(Modifier.height(14.dp))
                repeat(5) { index ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonBox(Modifier.weight(2.5f).height(16.dp))
                        SkeletonBox(Modifier.weight(1.5f).height(14.dp))
                        SkeletonBox(Modifier.weight(1.3f).height(28.dp))
                        SkeletonBox(Modifier.weight(1.6f).height(14.dp))
                        SkeletonBox(Modifier.weight(1f).height(14.dp))
                    }
                    if (index < 4) HorizontalDivider(color = CustomerLine.copy(alpha = 0.45f))
                }
            }
        }
    }
}

@Composable
private fun CustomerCardSkeleton() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CustomerSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CustomerLine.copy(alpha = 0.85f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SkeletonBox(Modifier.size(44.dp))
                SkeletonBox(Modifier.weight(1f).height(15.dp))
                SkeletonBox(Modifier.width(70.dp).height(24.dp))
                SkeletonBox(Modifier.size(40.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { index ->
                    Column(modifier = Modifier.weight(1f).heightIn(min = 64.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SkeletonBox(Modifier.size(30.dp))
                            SkeletonBox(Modifier.fillMaxWidth(0.48f).height(9.dp))
                        }
                        SkeletonBox(
                            Modifier
                                .padding(start = 38.dp, top = 5.dp)
                                .fillMaxWidth(if (index == 0) 0.72f else 1f)
                                .height(12.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = CustomerLine.copy(alpha = 0.45f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                SkeletonBox(Modifier.weight(1f).height(28.dp))
                SkeletonBox(Modifier.weight(1f).height(28.dp))
            }
        }
    }
}

@Composable
private fun CustomerCenteredError(message: String, onRetry: () -> Unit) {
    AppErrorState(message = message, onRetry = onRetry, modifier = Modifier.height(220.dp))
}
