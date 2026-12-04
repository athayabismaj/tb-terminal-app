package com.tbterminal.app.ui.payables

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tbterminal.app.data.model.SupplierPayable
import com.tbterminal.app.data.repository.PurchasingRepository
import com.tbterminal.app.ui.components.AppDatePickerDialog
import com.tbterminal.app.ui.dashboard.owner.OwnerPenyesuaianHutangRoute
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

private val Brand50 = Color(0xFFF0F7F5)
private val Brand100 = Color(0xFFE1EFEA)
private val Brand200 = Color(0xFFC4DFD6)
private val Brand600 = Color(0xFF256B57)
private val Brand700 = Color(0xFF1D5344)
private val Slate50 = Color(0xFFF8FAFC)
private val Slate100 = Color(0xFFF1F5F9)
private val Slate200 = Color(0xFFE2E8F0)
private val Slate300 = Color(0xFFCBD5E1)
private val Slate400 = Color(0xFF94A3B8)
private val Slate500 = Color(0xFF64748B)
private val Slate600 = Color(0xFF475569)
private val Slate700 = Color(0xFF334155)
private val Slate800 = Color(0xFF1E293B)
private val Slate900 = Color(0xFF0F172A)

private fun formatRupiah(amount: BigDecimal): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"))
    return formatter.format(amount).replace("Rp", "Rp ")
}

private fun formatIndoDate(dateStr: String): String {
    return try {
        val date = LocalDate.parse(dateStr)
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        String.format("%02d %s %d", date.dayOfMonth, months[date.monthValue - 1], date.year)
    } catch (e: Exception) {
        dateStr
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAdjustmentSupplierDebtScreen(
    name: String,
    role: String,
    supplierId: String? = null,
    viewModel: SupplierDebtViewModel,
    purchasingRepository: PurchasingRepository,
    onDashboardClick: () -> Unit,
    onProductsClick: () -> Unit,
    onAddProductClick: () -> Unit = onProductsClick,
    onProductCategoriesClick: () -> Unit = onProductsClick,
    onProductUnitsClick: () -> Unit = onProductsClick,
    onStockOpnameClick: () -> Unit = {},
    onStockOpnameFormClick: () -> Unit = onStockOpnameClick,
    onIncomingGoodsClick: () -> Unit = {},
    onIncomingGoodsFormClick: () -> Unit = onIncomingGoodsClick,
    onSupplierDebtsClick: () -> Unit = {},
    onReceivablesClick: () -> Unit = {},
    onCustomersClick: () -> Unit = {},
    onAddSupplierClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onOperationalAuditClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onBackToSupplierDebts: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 840

    LaunchedEffect(supplierId) {
        viewModel.initAdjustmentForSupplier(supplierId)
    }

    LaunchedEffect(uiState.isAdjustmentSaved) {
        if (uiState.isAdjustmentSaved) {
            viewModel.resetAdjustmentSaved()
            onBackToSupplierDebts()
        }
    }

    val selectedSupplier = uiState.suppliers.firstOrNull { it.id == uiState.adjustmentSupplierId }
    val currentRemaining = remember(uiState.payables, uiState.supplierActiveDebts, uiState.adjustmentSupplierId) {
        val fromActiveDebts = uiState.supplierActiveDebts.sumOf { it.remainingAmount }
        if (fromActiveDebts > BigDecimal.ZERO) {
            fromActiveDebts
        } else {
            uiState.payables
                .filter { it.supplierId == uiState.adjustmentSupplierId }
                .sumOf { it.remainingAmount }
        }
    }

    val debtDate = uiState.adjustmentDebtDateInput
    val dueDate = uiState.adjustmentDueDateInput
    val tenorDays = remember(debtDate, dueDate) {
        try {
            val start = LocalDate.parse(debtDate)
            val end = LocalDate.parse(dueDate)
            ChronoUnit.DAYS.between(start, end).coerceAtLeast(0)
        } catch (e: Exception) {
            30L
        }
    }

    var showDebtDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showSupplierPickerDialog by remember { mutableStateOf(false) }

    if (showDebtDatePicker) {
        AppDatePickerDialog(
            initialDate = debtDate,
            title = "Pilih Tanggal Penyesuaian",
            subtitle = "Tentukan tanggal pencatatan penyesuaian hutang supplier",
            onDismiss = { showDebtDatePicker = false },
            onConfirm = { picked ->
                viewModel.onAdjustmentDebtDateChanged(picked)
                showDebtDatePicker = false
            }
        )
    }

    if (showDueDatePicker) {
        AppDatePickerDialog(
            initialDate = dueDate,
            title = "Pilih Tanggal Jatuh Tempo",
            subtitle = "Tentukan batas waktu jatuh tempo",
            onDismiss = { showDueDatePicker = false },
            onConfirm = { picked ->
                viewModel.onAdjustmentDueDateChanged(picked)
                showDueDatePicker = false
            }
        )
    }

    if (showSupplierPickerDialog) {
        SupplierSelectionDialog(
            purchasingRepository = purchasingRepository,
            selectedSupplierId = uiState.adjustmentSupplierId,
            onSupplierSelected = { supplier ->
                viewModel.onAdjustmentSupplierSelected(supplier)
                showSupplierPickerDialog = false
            },
            onAddSupplierClick = {
                showSupplierPickerDialog = false
                onAddSupplierClick()
            },
            onDismiss = { showSupplierPickerDialog = false }
        )
    }

    var showDebtPickerDialog by remember { mutableStateOf(false) }

    if (showDebtPickerDialog && selectedSupplier != null) {
        ActiveDebtSelectionDialog(
            supplierName = selectedSupplier.name,
            debts = uiState.supplierActiveDebts,
            selectedReference = uiState.adjustmentReferenceInput,
            onSelectDebt = viewModel::onSelectDebtForAdjustment,
            onDismiss = { showDebtPickerDialog = false }
        )
    }

    OwnerPenyesuaianHutangRoute(
        uiState = uiState,
        onOpenSupplierPicker = { showSupplierPickerDialog = true },
        onOpenDebtPicker = { showDebtPickerDialog = true },
        onClearSelectedDebt = { viewModel.onAdjustmentReferenceChanged("") },
        onAmountChanged = viewModel::onAdjustmentAmountChanged,
        onReferenceChanged = viewModel::onAdjustmentReferenceChanged,
        onReasonChanged = viewModel::onAdjustmentReasonChanged,
        onPickDebtDate = { showDebtDatePicker = true },
        onPickDueDate = { showDueDatePicker = true },
        onSubmit = viewModel::submitAdjustment,
        onDismissError = viewModel::clearMessage,
        onBack = onBackToSupplierDebts,
        onDashboardClick = onDashboardClick,
        onSupplierDebtsClick = onSupplierDebtsClick
    )
}


@Composable
private fun ActiveDebtSelectionDialog(
    supplierName: String,
    debts: List<SupplierPayable>,
    selectedReference: String,
    onSelectDebt: (SupplierPayable) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .fillMaxHeight(0.75f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Slate200),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pilih Faktur Hutang Aktif",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Text(
                                text = "Daftar tagihan berjalan supplier $supplierName",
                                fontSize = 12.sp,
                                color = Slate500
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Slate100)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Slate500, modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Slate100)
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(debts, key = { it.id }) { debt ->
                            val debtRef = debt.purchaseId.takeIf(String::isNotBlank)
                                ?: "FAKTUR-${debt.id.takeLast(6).uppercase()}"
                            val isSelected = selectedReference == debtRef

                            Surface(
                                onClick = {
                                    onSelectDebt(debt)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = if (isSelected) {
                                    BorderStroke(1.5.dp, Brand600)
                                } else {
                                    BorderStroke(1.dp, Slate200)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .background(if (isSelected) Brand50 else Slate100, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.AutoMirrored.Outlined.ReceiptLong,
                                                contentDescription = null,
                                                tint = if (isSelected) Brand600 else Slate500,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = debtRef,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Brand700 else Slate900
                                                )
                                                if (isSelected) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Brand50,
                                                        border = BorderStroke(0.5.dp, Brand200)
                                                    ) {
                                                        Text(
                                                            text = "Dipilih",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Brand600,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = "Tgl: ${formatIndoDate(debt.createdAt)} • Jth Tempo: ${formatIndoDate(debt.dueDate)}",
                                                fontSize = 11.5.sp,
                                                color = Slate500
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = formatRupiah(debt.remainingAmount),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Brand600 else Slate900
                                        )
                                        Text(
                                            text = "Sisa Hutang",
                                            fontSize = 10.5.sp,
                                            color = Slate400
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
