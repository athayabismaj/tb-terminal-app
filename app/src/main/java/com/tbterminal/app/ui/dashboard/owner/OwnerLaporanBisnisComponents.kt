package com.tbterminal.app.ui.dashboard.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tbterminal.app.data.model.CashTransaction
import com.tbterminal.app.data.remote.CashierSalesSummaryDto
import com.tbterminal.app.data.remote.DailySalesSummaryDto
import com.tbterminal.app.data.remote.DashboardMetricsDto
import com.tbterminal.app.data.remote.PaymentMethodSummaryDto
import com.tbterminal.app.data.remote.SalesReceivableSummaryDto
import com.tbterminal.app.data.remote.SalesReportResponseDto
import com.tbterminal.app.data.remote.TopProductSalesDto
import com.tbterminal.app.data.remote.TransactionStatusSummaryDto
import com.tbterminal.app.data.remote.VoidedSalesSummaryDto
import com.tbterminal.app.ui.components.SkeletonBox
import com.tbterminal.app.ui.theme.Brand
import com.tbterminal.app.ui.theme.BrandTint
import com.tbterminal.app.ui.theme.ChipBg
import com.tbterminal.app.ui.theme.FieldErrorColor
import com.tbterminal.app.ui.theme.Ink
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OnBrand
import com.tbterminal.app.ui.theme.OwnerAmberInk
import com.tbterminal.app.ui.theme.OwnerBorder
import com.tbterminal.app.ui.theme.OwnerDivider
import com.tbterminal.app.ui.theme.SurfaceWhite
import java.math.BigDecimal

private val LaporanErrorBg = Color(0xFFFDF0F3)
private val LaporanErrorBorder = Color(0xFFF5C6D3)
private val LaporanVoidGray = Color(0xFF94A3B8)

@Composable
internal fun OwnerLaporanSegmentedTabs(
    selectedTab: LaporanBisnisTab,
    transactionTotal: Long,
    onSelectTab: (LaporanBisnisTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val salesLabel = if (transactionTotal > 0L) {
        "Penjualan (${formatLaporanNumber(transactionTotal)})"
    } else {
        "Penjualan"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ChipBg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(
            Triple(LaporanBisnisTab.RINGKASAN, LaporanBisnisTab.RINGKASAN.label, "reports-tab-ringkasan"),
            Triple(LaporanBisnisTab.PENJUALAN, salesLabel, "reports-tab-penjualan")
        ).forEach { (tab, text, tag) ->
            val isSelected = selectedTab == tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) SurfaceWhite else Color.Transparent)
                    .then(
                        if (isSelected) Modifier.border(1.dp, OwnerBorder, RoundedCornerShape(10.dp))
                        else Modifier
                    )
                    .semantics {
                        selected = isSelected
                        contentDescription = text
                    }
                    .clickable(role = Role.Tab, onClick = { onSelectTab(tab) })
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag(tag),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = ownerTextStyle(
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) Ink else Muted,
                        tabularNumbers = true
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun LaporanSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    trailingColor: Color = Muted
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = ownerTextStyle(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .cssLineBoxHeight(20.dp)
                .semantics { heading() }
        )

        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = trailingText,
                style = ownerTextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = trailingColor,
                    tabularNumbers = true
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.cssLineBoxHeight(18.dp)
            )
        }
    }
}

@Composable
internal fun LaporanFinancialSummarySection(
    report: SalesReportResponseDto,
    startDate: String,
    endDate: String,
    modifier: Modifier = Modifier
) {
    val totals = report.totals
    val revenueBase = if (totals.netRevenue.signum() > 0) totals.netRevenue else totals.grossRevenue
    val aov = remember(revenueBase, totals.transactionCount) {
        computeLaporanAverageOrderValue(revenueBase, totals.transactionCount)
    }
    val marginPct = remember(totals.grossProfit, revenueBase) {
        formatLaporanPercent(totals.grossProfit, revenueBase)
    }
    val hasDeductions = totals.discountAmount.signum() > 0 || totals.refundAmount.signum() > 0

    Column(modifier = modifier.fillMaxWidth()) {
        LaporanSectionHeader(
            title = "Ringkasan keuangan",
            trailingText = formatLaporanRangeText(startDate, endDate)
        )

        Spacer(modifier = Modifier.height(4.dp))

        LaporanSummaryRow(
            label = "Total transaksi",
            value = formatLaporanCount(totals.transactionCount, "transaksi"),
            valueWeight = FontWeight.Medium
        )
        LaporanRowDivider()
        LaporanSummaryRow(
            label = "Penjualan kotor",
            value = formatRupiahWhole(totals.grossRevenue)
        )
        if (totals.discountAmount.signum() > 0) {
            LaporanRowDivider()
            LaporanSummaryRow(
                label = "Potongan / diskon",
                value = "-${formatRupiahWhole(totals.discountAmount)}",
                valueColor = OwnerAmberInk
            )
        }
        if (totals.refundAmount.signum() > 0) {
            LaporanRowDivider()
            LaporanSummaryRow(
                label = "Retur / refund",
                value = "-${formatRupiahWhole(totals.refundAmount)}",
                valueColor = FieldErrorColor
            )
        }
        if (hasDeductions) {
            LaporanRowDivider()
            LaporanSummaryRow(
                label = "Penjualan bersih",
                value = formatRupiahWhole(totals.netRevenue),
                labelWeight = FontWeight.Medium,
                labelColor = Ink,
                valueWeight = FontWeight.SemiBold,
                rowModifier = Modifier.testTag("reports-net-revenue-row")
            )
        }
        LaporanRowDivider()
        LaporanSummaryRow(
            label = "Rata-rata transaksi",
            value = formatRupiahWhole(aov),
            rowModifier = Modifier.testTag("reports-kpi-aov")
        )
        LaporanRowDivider()
        LaporanSummaryRow(
            label = "Pembayaran diterima",
            value = formatRupiahWhole(totals.paidAmount),
            valueColor = Brand
        )
        LaporanRowDivider()
        LaporanSummaryRow(
            label = "Belum terbayar",
            value = formatRupiahWhole(totals.outstandingAmount),
            valueColor = if (totals.outstandingAmount.signum() > 0) FieldErrorColor else Ink
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(OwnerBorder)
        )

        LaporanSummaryRow(
            label = if (revenueBase.signum() > 0) "Laba kotor ($marginPct)" else "Laba kotor",
            value = formatRupiahWhole(totals.grossProfit),
            labelWeight = FontWeight.SemiBold,
            labelColor = Ink,
            valueColor = Brand,
            valueWeight = FontWeight.Bold,
            valueSize = 16.sp,
            rowModifier = Modifier.testTag("reports-kpi-profit")
        )
    }
}

@Composable
internal fun LaporanDailySalesSection(
    startDate: String,
    endDate: String,
    dailySales: List<DailySalesSummaryDto>,
    modifier: Modifier = Modifier
) {
    var showAllDays by rememberSaveable(startDate, endDate) { mutableStateOf(false) }
    val sortedDesc = remember(dailySales) { dailySales.sortedByDescending { it.date } }
    val visibleDays = if (showAllDays) sortedDesc else sortedDesc.take(7)

    Column(modifier = modifier.fillMaxWidth()) {
        LaporanSectionHeader(
            title = "Rekap penjualan harian",
            trailingText = if (dailySales.isNotEmpty()) "${dailySales.size} hari" else null
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (dailySales.isEmpty()) {
            LaporanEmptyInlineText("Belum ada penjualan pada rentang tanggal ini.")
        } else {
            visibleDays.forEachIndexed { index, sale ->
                if (index > 0) {
                    LaporanIndentedDivider()
                }
                val hasVoid = sale.voidedTransactionCount > 0L
                val subtitleText = buildString {
                    append(formatLaporanCount(sale.transactionCount, "transaksi"))
                    if (hasVoid) {
                        append(" \u00B7 ${sale.voidedTransactionCount} batal")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LaporanRoundedIconBadge(
                        icon = OwnerIcons.CalendarRange,
                        iconTint = if (hasVoid) OwnerAmberInk else Brand,
                        dotColor = if (hasVoid) OwnerHistoryAmberDotColor else null
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatLaporanWeekdayShortDate(sale.date),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (hasVoid) OwnerAmberInk else Muted,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatRupiahWhole(sale.totalRevenue),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (sale.totalDp.signum() > 0) {
                            Text(
                                text = "DP ${formatRupiahWhole(sale.totalDp)}",
                                style = ownerTextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Muted,
                                    tabularNumbers = true
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (sortedDesc.size > 7) {
                LaporanExpandTextButton(
                    expanded = showAllDays,
                    collapsedLabel = "Lihat semua (${sortedDesc.size} hari)",
                    expandedLabel = "Tampilkan lebih sedikit",
                    onToggle = { showAllDays = !showAllDays },
                    testTag = "reports-daily-expand-btn"
                )
            }
        }
    }
}

@Composable
internal fun LaporanPaymentMethodsSection(
    paymentMethods: List<PaymentMethodSummaryDto>,
    modifier: Modifier = Modifier
) {
    val sorted = remember(paymentMethods) { paymentMethods.sortedByDescending { it.amount } }
    val total = remember(sorted) {
        sorted.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.amount) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LaporanSectionHeader(
            title = "Metode pembayaran",
            trailingText = if (total.signum() > 0) formatRupiahWhole(total) else null
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (sorted.isEmpty()) {
            LaporanEmptyInlineText("Belum ada pembayaran pada rentang tanggal ini.")
        } else {
            sorted.forEachIndexed { index, item ->
                if (index > 0) {
                    LaporanIndentedDivider()
                }
                val shareText = formatLaporanPercent(item.amount, total)
                val icon = if (item.method.equals("cash", ignoreCase = true) ||
                    item.method.equals("tunai", ignoreCase = true)
                ) {
                    OwnerIcons.Banknote
                } else {
                    OwnerIcons.CreditCard
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LaporanRoundedIconBadge(
                        icon = icon,
                        iconTint = Brand
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = toLaporanPaymentMethodLabel(item.method),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatLaporanCount(item.paymentCount, "pembayaran")}",
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatRupiahWhole(item.amount),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = shareText,
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (index == 0) Brand else Muted,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LaporanTopProductsSection(
    products: List<TopProductSalesDto>,
    modifier: Modifier = Modifier
) {
    var showAllProducts by rememberSaveable(products.size) { mutableStateOf(false) }
    val visibleProducts = if (showAllProducts) products else products.take(5)

    Column(modifier = modifier.fillMaxWidth()) {
        LaporanSectionHeader(
            title = "Produk terlaris",
            trailingText = if (products.isEmpty()) null else "Top ${visibleProducts.size}"
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (products.isEmpty()) {
            LaporanEmptyInlineText("Belum ada produk terjual pada rentang tanggal ini.")
        } else {
            visibleProducts.forEachIndexed { index, product ->
                if (index > 0) {
                    LaporanIndentedDivider()
                }
                val isFirst = index == 0
                val marginPct = formatLaporanPercent(product.grossProfit, product.revenue)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isFirst) BrandTint else SurfaceWhite)
                            .border(
                                1.dp,
                                if (isFirst) Brand.copy(alpha = 0.25f) else OwnerBorder,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = ownerTextStyle(
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFirst) Brand else Ink,
                                tabularNumbers = true
                            )
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = product.productName,
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detailText = if (product.grossProfit.signum() != 0) {
                            "${product.qtySold.stripTrailingZeros().toPlainString()} terjual \u00B7 Laba ${formatLaporanShortCurrency(product.grossProfit)}"
                        } else {
                            "${product.qtySold.stripTrailingZeros().toPlainString()} terjual"
                        }
                        Text(
                            text = detailText,
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatRupiahWhole(product.revenue),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (product.grossProfit.signum() != 0) {
                            Text(
                                text = "$marginPct margin",
                                style = ownerTextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Brand,
                                    tabularNumbers = true
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (products.size > 5) {
                LaporanExpandTextButton(
                    expanded = showAllProducts,
                    collapsedLabel = "Lihat semua (${products.size} produk)",
                    expandedLabel = "Tampilkan top 5",
                    onToggle = { showAllProducts = !showAllProducts },
                    testTag = "reports-products-expand-btn"
                )
            }
        }
    }
}

@Composable
internal fun LaporanCashierPerformanceSection(
    cashiers: List<CashierSalesSummaryDto>,
    modifier: Modifier = Modifier
) {
    val sortedCashiers = remember(cashiers) { cashiers.sortedByDescending { it.revenue } }
    val totalCashierRevenue = remember(sortedCashiers) {
        sortedCashiers.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.revenue) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LaporanSectionHeader(
            title = "Performa kasir",
            trailingText = if (sortedCashiers.isNotEmpty()) "${sortedCashiers.size} kasir" else null
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (sortedCashiers.isEmpty()) {
            LaporanEmptyInlineText("Belum ada transaksi kasir pada rentang tanggal ini.")
        } else {
            sortedCashiers.forEachIndexed { index, cashier ->
                if (index > 0) {
                    LaporanIndentedDivider()
                }
                val initials = remember(cashier.cashierName) {
                    cashier.cashierName.trim()
                        .split(Regex("\\s+"))
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "-" }
                }
                val sharePct = remember(cashier.revenue, totalCashierRevenue) {
                    formatLaporanPercent(cashier.revenue, totalCashierRevenue)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                            .border(1.dp, OwnerBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Brand
                            )
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = cashier.cashierName,
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleText = if (cashier.transactionCount > 0L) {
                            "${formatLaporanCount(cashier.transactionCount, "transaksi")} \u00B7 $sharePct"
                        } else {
                            "0 transaksi"
                        }
                        Text(
                            text = subtitleText,
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatRupiahWhole(cashier.revenue),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (cashier.grossProfit.signum() > 0) {
                            Text(
                                text = "Laba ${formatLaporanShortCurrency(cashier.grossProfit)}",
                                style = ownerTextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Brand,
                                    tabularNumbers = true
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LaporanStatusAndReceivablesSection(
    statuses: List<TransactionStatusSummaryDto>,
    receivables: SalesReceivableSummaryDto,
    voided: VoidedSalesSummaryDto,
    modifier: Modifier = Modifier
) {
    val totalCount = remember(statuses, voided) {
        statuses.sumOf { it.transactionCount } + voided.transactionCount
    }
    val totalCountBd = remember(totalCount) { BigDecimal.valueOf(totalCount.coerceAtLeast(1L)) }

    Column(modifier = modifier.fillMaxWidth()) {
        LaporanSectionHeader(
            title = "Status & piutang periode",
            trailingText = if (totalCount > 0L) formatLaporanCount(totalCount, "transaksi") else null
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (statuses.isEmpty() && receivables.receivableCount == 0L && voided.transactionCount == 0L) {
            LaporanEmptyInlineText("Belum ada ringkasan status transaksi.")
        } else {
            statuses.forEachIndexed { index, item ->
                if (index > 0) {
                    LaporanIndentedDivider()
                }
                val dotColor = statusIndicatorColor(item.status)
                val iconTint = statusIconColor(item.status)
                val sharePct = formatLaporanPercent(BigDecimal.valueOf(item.transactionCount), totalCountBd)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LaporanRoundedIconBadge(
                        icon = OwnerIcons.Receipt,
                        iconTint = iconTint,
                        dotColor = dotColor
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = toLaporanStatusLabel(item.status),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatLaporanCount(item.transactionCount, "transaksi")} \u00B7 $sharePct",
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatRupiahWhole(item.revenue),
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (item.paidAmount.signum() > 0 && item.paidAmount < item.revenue) {
                            Text(
                                text = "Diterima ${formatLaporanShortCurrency(item.paidAmount)}",
                                style = ownerTextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Brand,
                                    tabularNumbers = true
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (voided.transactionCount > 0L) {
                if (statuses.isNotEmpty()) {
                    LaporanIndentedDivider()
                }
                val voidSharePct = formatLaporanPercent(BigDecimal.valueOf(voided.transactionCount), totalCountBd)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LaporanRoundedIconBadge(
                        icon = OwnerIcons.Receipt,
                        iconTint = Muted,
                        dotColor = LaporanVoidGray
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Dibatalkan",
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Muted
                            )
                        )
                        Text(
                            text = "${formatLaporanCount(voided.transactionCount, "transaksi")} \u00B7 $voidSharePct",
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted,
                                tabularNumbers = true
                            )
                        )
                    }

                    Text(
                        text = formatRupiahWhole(voided.amount),
                        style = ownerTextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FieldErrorColor,
                            tabularNumbers = true
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (receivables.receivableCount > 0L || receivables.createdReceivableAmount.signum() > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                LaporanRowDivider()
                LaporanSummaryRow(
                    label = "Piutang terbentuk (${formatLaporanCount(receivables.receivableCount, "nota")})",
                    value = formatRupiahWhole(receivables.createdReceivableAmount)
                )
                LaporanRowDivider()
                LaporanSummaryRow(
                    label = "Piutang terbayar",
                    value = formatRupiahWhole(receivables.paidAmount),
                    valueColor = Brand
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(OwnerBorder)
                )
                LaporanSummaryRow(
                    label = "Sisa piutang periode",
                    value = formatRupiahWhole(receivables.remainingAmount),
                    labelWeight = FontWeight.SemiBold,
                    labelColor = Ink,
                    valueColor = if (receivables.remainingAmount.signum() > 0) FieldErrorColor else Brand,
                    valueWeight = FontWeight.Bold,
                    valueSize = 16.sp
                )
            }
        }
    }
}

@Composable
internal fun LaporanStoreHealthSection(
    metrics: DashboardMetricsDto?,
    modifier: Modifier = Modifier
) {
    if (metrics == null) return

    Column(modifier = modifier.fillMaxWidth()) {
        LaporanSectionHeader(
            title = "Kondisi toko saat ini",
            trailingText = "Data terkini"
        )

        Spacer(modifier = Modifier.height(4.dp))

        LaporanSummaryRow(
            label = "Omzet hari ini",
            value = formatRupiahWhole(metrics.totalRevenueToday)
        )
        LaporanRowDivider()
        LaporanSummaryRow(
            label = "Omzet bulan ini",
            value = formatRupiahWhole(metrics.totalRevenueThisMonth),
            valueColor = Brand
        )
        LaporanRowDivider()
        LaporanSummaryRow(
            label = "Total piutang aktif (${formatLaporanCount(metrics.activeReceivableCount, "nota")})",
            value = formatRupiahWhole(metrics.totalActiveReceivables),
            valueColor = if (metrics.totalActiveReceivables.signum() > 0) FieldErrorColor else Ink
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (metrics.lowStockItems.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LaporanRoundedIconBadge(
                    icon = OwnerIcons.CheckCircle,
                    iconTint = Brand,
                    dotColor = OwnerHistoryLunasDotColor
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Stok semua produk aman",
                        style = ownerTextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = Ink
                        )
                    )
                    Text(
                        text = "Tidak ada produk di bawah batas minimum",
                        style = ownerTextStyle(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal,
                            color = Muted
                        )
                    )
                }
            }
        } else {
            Text(
                text = "Perhatian stok menipis (${formatLaporanNumber(metrics.lowStockCount)})",
                style = ownerTextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OwnerAmberInk,
                    tabularNumbers = true
                ),
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
            )

            metrics.lowStockItems.forEachIndexed { index, item ->
                if (index > 0) {
                    LaporanIndentedDivider()
                }
                val isOutOfStock = item.quantity.signum() <= 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LaporanRoundedIconBadge(
                        icon = OwnerIcons.Box,
                        iconTint = if (isOutOfStock) FieldErrorColor else OwnerAmberInk,
                        dotColor = if (isOutOfStock) FieldErrorColor else OwnerHistoryAmberDotColor
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.productName,
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.sku.isNotBlank()) {
                            Text(
                                text = item.sku,
                                style = ownerTextStyle(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Muted
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Sisa ${item.quantity.stripTrailingZeros().toPlainString()}",
                            style = ownerTextStyle(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOutOfStock) FieldErrorColor else OwnerAmberInk,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "Min ${item.minStock.stripTrailingZeros().toPlainString()}",
                            style = ownerTextStyle(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = Muted,
                                tabularNumbers = true
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LaporanSalesTransactionRow(
    transaction: CashTransaction,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val remaining = transaction.remainingAmount
        ?: transaction.total.subtract(transaction.paidAmount).coerceAtLeast(BigDecimal.ZERO)
    val isVoided = transaction.status.equals("voided", ignoreCase = true) ||
        transaction.status.equals("void", ignoreCase = true) ||
        transaction.status.equals("cancelled", ignoreCase = true) ||
        transaction.status.equals("canceled", ignoreCase = true)
    val displayStatus = if (!isVoided && remaining.signum() == 0) {
        "Lunas"
    } else {
        toLaporanStatusLabel(transaction.status)
    }
    val dotColor = when {
        isVoided -> LaporanVoidGray
        remaining.signum() > 0 -> OwnerHistoryAmberDotColor
        else -> OwnerHistoryLunasDotColor
    }
    val statusIconTint = when {
        isVoided -> Muted
        remaining.signum() > 0 -> OwnerAmberInk
        else -> Brand
    }
    val customerLabel = transaction.customerName?.takeIf { it.isNotBlank() } ?: "Pelanggan umum"
    val timeLabel = formatLaporanTimestamp(transaction.createdAt)
    val methodLabel = transaction.paymentMethods
        .firstOrNull()
        ?.takeIf { it.isNotBlank() }
        ?.let { toLaporanPaymentMethodLabel(it) }
    val cashierLabel = transaction.cashierName?.takeIf { it.isNotBlank() }
    val metaLine = listOfNotNull(timeLabel, methodLabel, cashierLabel).joinToString(" \u00B7 ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 14.dp)
            .testTag("reports-tx-row-${transaction.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LaporanRoundedIconBadge(
            icon = OwnerIcons.Receipt,
            iconTint = statusIconTint,
            dotColor = dotColor,
            statusDescription = displayStatus
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = customerLabel,
                style = ownerTextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isVoided) Muted else Ink
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = transaction.receiptId,
                style = ownerTextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = Muted,
                    tabularNumbers = true
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metaLine,
                style = ownerTextStyle(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = Muted,
                    tabularNumbers = true
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = formatRupiahWhole(transaction.total),
                style = ownerTextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isVoided) Muted else Ink,
                    tabularNumbers = true
                ),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = if (!isVoided && remaining.signum() > 0) {
                    "Sisa ${formatLaporanShortCurrency(remaining)}"
                } else {
                    displayStatus
                },
                style = ownerTextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        isVoided -> Muted
                        remaining.signum() > 0 -> FieldErrorColor
                        else -> Brand
                    },
                    tabularNumbers = true
                ),
                maxLines = 1,
                softWrap = false
            )
        }

        if (onClick != null) {
            OwnerVectorIcon(
                imageVector = OwnerIcons.ChevronRight,
                tint = Muted,
                size = 20.dp
            )
        }
    }
}

@Composable
internal fun LaporanEmptyCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(ChipBg),
            contentAlignment = Alignment.Center
        ) {
            OwnerVectorIcon(
                imageVector = OwnerIcons.DocumentReport,
                tint = Muted,
                size = 28.dp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = ownerTextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            ),
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = ownerTextStyle(
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
                color = Muted
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun LaporanErrorCard(
    message: String,
    onRetry: () -> Unit,
    retryTag: String = "reports-retry-btn",
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(LaporanErrorBg)
            .border(1.dp, LaporanErrorBorder, shape)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OwnerVectorIcon(
            imageVector = OwnerIcons.AlertCircle,
            tint = FieldErrorColor,
            size = 24.dp
        )
        Text(
            text = message,
            style = ownerTextStyle(
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = FieldErrorColor
            ),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brand)
                .clickable(role = Role.Button, onClick = onRetry)
                .padding(horizontal = 20.dp)
                .testTag(retryTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Coba lagi",
                style = ownerTextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnBrand
                )
            )
        }
    }
}

@Composable
internal fun LaporanLoadingSkeletons(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(15.dp))
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.35f).height(13.dp))
                }
                SkeletonBox(modifier = Modifier.width(80.dp).height(15.dp))
            }
        }
    }
}

@Composable
private fun LaporanRoundedIconBadge(
    icon: ImageVector,
    iconTint: Color,
    dotColor: Color? = null,
    statusDescription: String? = null
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .let {
                if (statusDescription != null) {
                    it.semantics { contentDescription = statusDescription }
                } else {
                    it
                }
            }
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
                imageVector = icon,
                tint = iconTint,
                size = 20.dp
            )
        }
        if (dotColor != null) {
            OwnerHistoryStatusDot(
                color = dotColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 1.dp, y = 1.dp)
            )
        }
    }
}

@Composable
private fun LaporanExpandTextButton(
    expanded: Boolean,
    collapsedLabel: String,
    expandedLabel: String,
    onToggle: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onToggle
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (expanded) expandedLabel else collapsedLabel,
            style = ownerTextStyle(
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Brand,
                tabularNumbers = true
            )
        )
    }
}

@Composable
private fun LaporanRowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(OwnerDivider)
    )
}

@Composable
private fun LaporanIndentedDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp)
            .height(1.dp)
            .background(OwnerDivider)
    )
}

@Composable
private fun LaporanSummaryRow(
    label: String,
    value: String,
    labelWeight: FontWeight = FontWeight.Normal,
    labelColor: Color = Muted,
    valueColor: Color = Ink,
    valueWeight: FontWeight = FontWeight.Medium,
    valueSize: TextUnit = 15.sp,
    verticalPadding: Dp = 12.dp,
    rowModifier: Modifier = Modifier
) {
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = ownerTextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = labelWeight,
                color = labelColor,
                tabularNumbers = true
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .cssLineBoxHeight(20.dp)
        )
        Text(
            text = value,
            style = ownerTextStyle(
                fontSize = valueSize,
                lineHeight = 20.sp,
                fontWeight = valueWeight,
                color = valueColor,
                tabularNumbers = true
            ),
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun LaporanEmptyInlineText(message: String) {
    Text(
        text = message,
        style = ownerTextStyle(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
            color = Muted
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
    )
}

private fun statusIndicatorColor(status: String): Color = when (status.lowercase()) {
    "paid", "lunas", "completed", "success" -> OwnerHistoryLunasDotColor
    "dp", "partial" -> OwnerHistoryAmberDotColor
    "debt", "hutang", "unpaid" -> FieldErrorColor
    else -> LaporanVoidGray
}

private fun statusIconColor(status: String): Color = when (status.lowercase()) {
    "paid", "lunas", "completed", "success" -> Brand
    "dp", "partial" -> OwnerAmberInk
    "debt", "hutang", "unpaid" -> FieldErrorColor
    else -> Muted
}
