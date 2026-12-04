package com.tbterminal.app.ui.dashboard.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tbterminal.app.data.repository.ReportCsvType
import com.tbterminal.app.ui.theme.Brand
import com.tbterminal.app.ui.theme.BrandTint
import com.tbterminal.app.ui.theme.Ink
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OwnerBorder
import com.tbterminal.app.ui.theme.OwnerDivider
import com.tbterminal.app.ui.theme.OwnerLine
import com.tbterminal.app.ui.theme.OwnerPageBg
import com.tbterminal.app.ui.theme.OwnerTextMuted
import com.tbterminal.app.ui.theme.OwnerTextPrimary
import com.tbterminal.app.ui.theme.SurfaceWhite
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val LaporanSheetHandleColor = Color(0xFFD5DCD9)

@Composable
internal fun OwnerLaporanFilterModal(
    startDate: String,
    endDate: String,
    isTablet: Boolean,
    onSelectDateRange: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val activePreset = remember(startDate, endDate, today) {
        detectLaporanPreset(startDate, endDate, today)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    LaporanAdaptiveModal(
        title = "Periode laporan",
        subtitle = "Aktif: ${formatLaporanRangeText(startDate, endDate)}",
        isTablet = isTablet,
        onDismiss = onDismiss,
        scrimTag = "reports-filter-scrim",
        sheetTag = "reports-control-sheet"
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LaporanPeriodPreset.entries.forEach { preset ->
                val isSelected = activePreset == preset
                val description = if (preset == LaporanPeriodPreset.KUSTOM && activePreset == LaporanPeriodPreset.KUSTOM) {
                    formatLaporanRangeText(startDate, endDate)
                } else {
                    preset.description
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) BrandTint else SurfaceWhite)
                        .border(
                            1.dp,
                            if (isSelected) Brand.copy(alpha = 0.40f) else OwnerBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(role = Role.RadioButton) {
                            when (preset) {
                                LaporanPeriodPreset.HARI_INI -> {
                                    onSelectDateRange(today, today)
                                    onDismiss()
                                }
                                LaporanPeriodPreset.TUJUH_HARI -> {
                                    onSelectDateRange(today.minusDays(6), today)
                                    onDismiss()
                                }
                                LaporanPeriodPreset.TIGA_PULUH_HARI -> {
                                    onSelectDateRange(today.minusDays(29), today)
                                    onDismiss()
                                }
                                LaporanPeriodPreset.BULAN_INI -> {
                                    onSelectDateRange(today.withDayOfMonth(1), today)
                                    onDismiss()
                                }
                                LaporanPeriodPreset.KUSTOM -> {
                                    showDatePicker = true
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("reports-preset-${preset.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = preset.label,
                            style = ownerTextStyle(
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Brand else Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = description,
                            style = ownerTextStyle(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isSelected) Brand.copy(alpha = 0.85f) else Muted
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (preset == LaporanPeriodPreset.KUSTOM) {
                        OwnerVectorIcon(
                            imageVector = OwnerIcons.CalendarRange,
                            tint = if (isSelected) Brand else Muted,
                            size = 18.dp
                        )
                    } else if (isSelected) {
                        OwnerVectorIcon(
                            imageVector = OwnerIcons.CheckCircle,
                            tint = Brand,
                            size = 20.dp
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        OwnerLaporanDateRangeDialog(
            initialStartDate = startDate,
            initialEndDate = endDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { pickedStart, pickedEnd ->
                showDatePicker = false
                onSelectDateRange(pickedStart, pickedEnd)
                onDismiss()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OwnerLaporanDateRangeDialog(
    initialStartDate: String,
    initialEndDate: String,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit
) {
    val initialStartMillis = remember(initialStartDate) {
        parseIsoLocalDateOrNull(initialStartDate)
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
    }
    val initialEndMillis = remember(initialEndDate) {
        parseIsoLocalDateOrNull(initialEndDate)
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
    }
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartMillis,
        initialSelectedEndDateMillis = initialEndMillis
    )
    val startMillis = pickerState.selectedStartDateMillis
    val endMillis = pickerState.selectedEndDateMillis ?: startMillis
    val canConfirm = startMillis != null

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = SurfaceWhite),
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = {
                    if (startMillis != null && endMillis != null) {
                        val s = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
                        val e = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()
                        if (e.isBefore(s)) onConfirm(e, s) else onConfirm(s, e)
                    }
                },
                modifier = Modifier.testTag("reports-custom-range-apply")
            ) {
                Text(
                    text = "Terapkan",
                    color = if (canConfirm) Brand else Ink.copy(alpha = 0.38f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Batal", color = Ink)
            }
        },
        modifier = Modifier.testTag("reports-custom-range-dialog")
    ) {
        DateRangePicker(
            state = pickerState,
            title = {
                Text(
                    text = "Pilih rentang tanggal",
                    style = ownerTextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Muted
                    ),
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
                )
            },
            headline = {
                val preview = if (startMillis != null && endMillis != null) {
                    val s = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    val e = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    formatLaporanRangeText(s.toString(), e.toString())
                } else {
                    "Pilih tanggal mulai"
                }
                Text(
                    text = preview,
                    style = ownerTextStyle(
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        tabularNumbers = true
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                )
            },
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                containerColor = SurfaceWhite,
                selectedDayContainerColor = Brand,
                todayDateBorderColor = Brand,
                dayInSelectionRangeContainerColor = BrandTint
            )
        )
    }
}

@Composable
internal fun OwnerLaporanExportModal(
    startDate: String,
    endDate: String,
    isExporting: Boolean,
    isTablet: Boolean,
    onExport: (ReportCsvType) -> Unit,
    onDismiss: () -> Unit
) {
    LaporanAdaptiveModal(
        title = "Ekspor CSV",
        subtitle = "Periode ${formatLaporanRangeText(startDate, endDate)}",
        isTablet = isTablet,
        onDismiss = onDismiss,
        scrimTag = "reports-export-scrim",
        sheetTag = "reports-export-sheet"
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            if (isExporting) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BrandTint)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Brand
                    )
                    Text(
                        text = "Menyiapkan berkas CSV...",
                        style = ownerTextStyle(
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = Brand
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            ReportCsvType.entries.forEachIndexed { index, type ->
                if (index > 0) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(OwnerDivider))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable(enabled = !isExporting, role = Role.Button) {
                            onExport(type)
                            onDismiss()
                        }
                        .padding(horizontal = 4.dp, vertical = 12.dp)
                        .testTag("reports-export-${type.path}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceWhite)
                            .border(1.dp, OwnerBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        OwnerVectorIcon(
                            imageVector = OwnerIcons.Download,
                            tint = Brand,
                            size = 18.dp
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = type.label,
                            style = ownerTextStyle(
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = csvTypeDescription(type),
                            style = ownerTextStyle(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OwnerVectorIcon(
                        imageVector = OwnerIcons.ChevronRight,
                        tint = Muted,
                        size = 18.dp
                    )
                }
            }
        }
    }
}

internal fun csvTypeDescription(type: ReportCsvType): String = when (type) {
    ReportCsvType.TRANSACTIONS -> "Ringkasan nota penjualan pada periode terpilih"
    ReportCsvType.SALES_DETAILS -> "Rincian barang terjual, jumlah, dan margin"
    ReportCsvType.STOCK -> "Posisi stok dan nilai persediaan saat ini"
    ReportCsvType.STOCK_CARD -> "Riwayat keluar masuk stok pada periode terpilih"
    ReportCsvType.RECEIVABLES -> "Daftar tagihan piutang pelanggan"
    ReportCsvType.PAYMENTS -> "Riwayat pembayaran dan pelunasan masuk"
}

@Composable
internal fun OwnerLaporanMetricInfoModal(
    isTablet: Boolean,
    onDismiss: () -> Unit,
) {
    LaporanAdaptiveModal(
        title = "Cara hitung laporan",
        subtitle = "Ringkasan definisi angka utama pada periode terpilih",
        isTablet = isTablet,
        onDismiss = onDismiss,
        scrimTag = "reports-metric-info-scrim",
        sheetTag = "reports-metric-info-sheet",
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            listOf(
                "Penjualan bersih" to "Total penjualan kotor dikurangi potongan/diskon dan retur/refund pada periode terpilih.",
                "Laba kotor" to "Selisih penjualan terhadap harga pokok (HPP), sebelum biaya operasional seperti listrik, gaji, atau sewa.",
                "Diterima" to "Total pembayaran yang sudah masuk (tunai, QRIS, transfer, dan uang muka/pelunasan).",
                "Piutang" to "Sisa tagihan penjualan pada periode terpilih yang belum dilunasi.",
            ).forEach { (term, description) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OwnerPageBg)
                        .border(1.dp, OwnerLine, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = term,
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OwnerTextPrimary,
                        ),
                    )
                    Text(
                        text = description,
                        style = ownerTextStyle(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal,
                            color = OwnerTextMuted,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LaporanAdaptiveModal(
    title: String,
    subtitle: String,
    isTablet: Boolean,
    onDismiss: () -> Unit,
    scrimTag: String,
    sheetTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(FilterModalScrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onDismiss
                    )
                    .testTag(scrimTag)
            )

            val containerModifier = if (isTablet) {
                Modifier
                    .align(Alignment.Center)
                    .width(440.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceWhite)
                    .border(1.dp, OwnerBorder, RoundedCornerShape(24.dp))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(24.dp)
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SurfaceWhite)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp)
            }

            Column(modifier = containerModifier.testTag(sheetTag)) {
                if (!isTablet) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(LaporanSheetHandleColor)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = ownerTextStyle(
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        )
                        Text(
                            text = subtitle,
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted,
                                tabularNumbers = true
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        OwnerVectorIcon(
                            imageVector = OwnerIcons.CloseX,
                            tint = Muted,
                            size = 18.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                content()
            }
        }
    }
}
