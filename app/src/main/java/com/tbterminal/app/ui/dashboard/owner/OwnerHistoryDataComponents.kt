package com.tbterminal.app.ui.dashboard.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tbterminal.app.ui.theme.ChipBg
import com.tbterminal.app.ui.theme.Ink
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OwnerBorder
import com.tbterminal.app.ui.theme.OwnerDivider
import com.tbterminal.app.ui.theme.SurfaceWhite
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

private val OWNER_HISTORY_DATA_TABLET_BREAKPOINT = 840.dp
private val HISTORY_WIB_ZONE = ZoneId.of("Asia/Jakarta")

internal val OwnerHistoryLunasDotColor = Color(0xFF1F9D63)
internal val OwnerHistoryAmberDotColor = Color(0xFFD49A00)
internal val OwnerHistoryVoidedDotColor = Color(0xFF94A3B8)

/**
 * Tata letak adaptif daftar riwayat transaksi Owner (Penjualan / Pembelian) untuk ponsel dan tablet,
 * lengkap dengan infinite scroll, cap putih bertumpuk 28dp di ponsel, panel kiri hijau + panel daftar
 * di tablet, serta footer pagination otomatis.
 */
@Composable
internal fun <T> OwnerHistoryDataLayout(
    items: List<T>,
    itemKey: (T) -> Any,
    title: String,
    panelTitle: String,
    sortLabel: String,
    sortLabelTestTag: String,
    searchPlaceholder: String,
    backTestTag: String,
    searchTestTag: String,
    filterTestTag: String,
    searchBackTestTag: String,
    searchInputTestTag: String,
    searchClearTestTag: String,
    searchContentDescription: String,
    filterContentDescription: String,
    listTestTag: String,
    headerCapKey: String,
    topControlsKey: String,
    footerKey: String,
    loadingText: String,
    endText: String,
    footerTestTag: String,
    retryTestTag: String,
    footerStatus: PelangganFooterStatus,
    hasMorePages: Boolean,
    isSearchExpanded: Boolean,
    searchQuery: String,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onOpenFilter: () -> Unit,
    onLoadMore: () -> Unit,
    onRetryLoadMore: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit,
    heroSummary: @Composable (isTablet: Boolean) -> Unit,
    itemContent: @Composable (T) -> Unit,
    modifier: Modifier = Modifier,
    autoFocusSearch: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    offlineDataLabel: String? = null,
    topNoticeContent: (@Composable () -> Unit)? = null,
    activeNavDestination: DashboardNavDestination = DashboardNavDestination.TRANSAKSI,
    isFiltered: Boolean = false,
    topActionContent: (@Composable () -> Unit)? = null
) {
    LaunchedEffect(listState, items.size, hasMorePages, footerStatus) {
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val totalItems = listState.layoutInfo.totalItemsCount
            lastVisible >= (totalItems - 3).coerceAtLeast(0) && totalItems > 1
        }.collect { nearBottom ->
            if (nearBottom && hasMorePages && footerStatus == PelangganFooterStatus.NONE) {
                onLoadMore()
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceWhite)
    ) {
        val isTablet = maxWidth >= OWNER_HISTORY_DATA_TABLET_BREAKPOINT
        if (isTablet) {
            TabletOwnerHistoryDataLayout(
                items = items,
                itemKey = itemKey,
                title = title,
                panelTitle = panelTitle,
                sortLabel = sortLabel,
                sortLabelTestTag = sortLabelTestTag,
                searchPlaceholder = searchPlaceholder,
                backTestTag = backTestTag,
                searchTestTag = searchTestTag,
                filterTestTag = filterTestTag,
                searchBackTestTag = searchBackTestTag,
                searchInputTestTag = searchInputTestTag,
                searchClearTestTag = searchClearTestTag,
                searchContentDescription = searchContentDescription,
                filterContentDescription = filterContentDescription,
                listTestTag = listTestTag,
                topControlsKey = topControlsKey,
                footerKey = footerKey,
                loadingText = loadingText,
                endText = endText,
                footerTestTag = footerTestTag,
                retryTestTag = retryTestTag,
                footerStatus = footerStatus,
                isSearchExpanded = isSearchExpanded,
                searchQuery = searchQuery,
                listState = listState,
                onBack = onBack,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onSearchChanged = onSearchChanged,
                onOpenFilter = onOpenFilter,
                onRetryLoadMore = onRetryLoadMore,
                onNavSelect = onNavSelect,
                autoFocusSearch = autoFocusSearch,
                heroSummary = { heroSummary(true) },
                itemContent = itemContent,
                offlineDataLabel = offlineDataLabel,
                topNoticeContent = topNoticeContent,
                activeNavDestination = activeNavDestination,
                isFiltered = isFiltered,
                topActionContent = topActionContent
            )
        } else {
            PhoneOwnerHistoryDataLayout(
                items = items,
                itemKey = itemKey,
                title = title,
                panelTitle = panelTitle,
                sortLabel = sortLabel,
                sortLabelTestTag = sortLabelTestTag,
                searchPlaceholder = searchPlaceholder,
                backTestTag = backTestTag,
                searchTestTag = searchTestTag,
                filterTestTag = filterTestTag,
                searchBackTestTag = searchBackTestTag,
                searchInputTestTag = searchInputTestTag,
                searchClearTestTag = searchClearTestTag,
                searchContentDescription = searchContentDescription,
                filterContentDescription = filterContentDescription,
                listTestTag = listTestTag,
                headerCapKey = headerCapKey,
                footerKey = footerKey,
                loadingText = loadingText,
                endText = endText,
                footerTestTag = footerTestTag,
                retryTestTag = retryTestTag,
                footerStatus = footerStatus,
                isSearchExpanded = isSearchExpanded,
                searchQuery = searchQuery,
                listState = listState,
                onBack = onBack,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onSearchChanged = onSearchChanged,
                onOpenFilter = onOpenFilter,
                onRetryLoadMore = onRetryLoadMore,
                autoFocusSearch = autoFocusSearch,
                heroSummary = { heroSummary(false) },
                itemContent = itemContent,
                offlineDataLabel = offlineDataLabel,
                topNoticeContent = topNoticeContent,
                isFiltered = isFiltered,
                topActionContent = topActionContent
            )
        }
    }
}

@Composable
private fun <T> PhoneOwnerHistoryDataLayout(
    items: List<T>,
    itemKey: (T) -> Any,
    title: String,
    panelTitle: String,
    sortLabel: String,
    sortLabelTestTag: String,
    searchPlaceholder: String,
    backTestTag: String,
    searchTestTag: String,
    filterTestTag: String,
    searchBackTestTag: String,
    searchInputTestTag: String,
    searchClearTestTag: String,
    searchContentDescription: String,
    filterContentDescription: String,
    listTestTag: String,
    headerCapKey: String,
    footerKey: String,
    loadingText: String,
    endText: String,
    footerTestTag: String,
    retryTestTag: String,
    footerStatus: PelangganFooterStatus,
    isSearchExpanded: Boolean,
    searchQuery: String,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onOpenFilter: () -> Unit,
    onRetryLoadMore: () -> Unit,
    autoFocusSearch: Boolean,
    heroSummary: @Composable () -> Unit,
    itemContent: @Composable (T) -> Unit,
    offlineDataLabel: String?,
    topNoticeContent: (@Composable () -> Unit)?,
    isFiltered: Boolean,
    topActionContent: (@Composable () -> Unit)?
) {
    val overlapPx = with(LocalDensity.current) { 28.dp.roundToPx() }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .testTag(listTestTag)
    ) {
        item(key = headerCapKey) {
            Layout(
                content = {
                    HistoryPhoneGreenHeader(
                        title = title,
                        searchPlaceholder = searchPlaceholder,
                        backTestTag = backTestTag,
                        searchTestTag = searchTestTag,
                        filterTestTag = filterTestTag,
                        searchBackTestTag = searchBackTestTag,
                        searchInputTestTag = searchInputTestTag,
                        searchClearTestTag = searchClearTestTag,
                        searchContentDescription = searchContentDescription,
                        filterContentDescription = filterContentDescription,
                        isSearchExpanded = isSearchExpanded,
                        searchQuery = searchQuery,
                        onBack = onBack,
                        onOpenSearch = onOpenSearch,
                        onCloseSearch = onCloseSearch,
                        onSearchChanged = onSearchChanged,
                        onOpenFilter = onOpenFilter,
                        autoFocusSearch = autoFocusSearch,
                        heroSummary = heroSummary,
                        isFiltered = isFiltered
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                            .background(SurfaceWhite)
                            .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 4.dp)
                    ) {
                        topActionContent?.invoke()
                        HistoryPanelHeaderRow(
                            panelTitle = panelTitle,
                            sortLabel = sortLabel,
                            sortLabelTestTag = sortLabelTestTag
                        )
                        if (!offlineDataLabel.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = offlineDataLabel,
                                style = ownerTextStyle(
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Muted
                                ),
                                modifier = Modifier.testTag("sales-history-offline-label")
                            )
                        }
                    }
                }
            ) { measurables, constraints ->
                val headerPlaceable = measurables[0].measure(
                    constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                )
                val capPlaceable = measurables[1].measure(
                    constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                )
                val totalHeight = (headerPlaceable.height - overlapPx + capPlaceable.height)
                    .coerceAtLeast(headerPlaceable.height)
                layout(constraints.maxWidth, totalHeight) {
                    headerPlaceable.placeRelative(0, 0)
                    capPlaceable.placeRelative(0, headerPlaceable.height - overlapPx)
                }
            }
        }

        if (topNoticeContent != null) {
            item(key = "$headerCapKey-notice") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite)
                        .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 4.dp)
                ) {
                    topNoticeContent()
                }
            }
        }

        itemsIndexed(
            items = items,
            key = { _, item -> itemKey(item) }
        ) { index, item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .padding(horizontal = 20.dp)
            ) {
                itemContent(item)
                if (index < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 52.dp)
                            .height(1.dp)
                            .background(OwnerDivider)
                    )
                }
            }
        }

        item(key = footerKey) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 32.dp)
            ) {
                ListFooterState(
                    status = footerStatus,
                    onRetry = onRetryLoadMore,
                    loadingText = loadingText,
                    endText = endText,
                    footerTestTag = footerTestTag,
                    retryTestTag = retryTestTag
                )
            }
        }
    }
}

@Composable
private fun <T> TabletOwnerHistoryDataLayout(
    items: List<T>,
    itemKey: (T) -> Any,
    title: String,
    panelTitle: String,
    sortLabel: String,
    sortLabelTestTag: String,
    searchPlaceholder: String,
    backTestTag: String,
    searchTestTag: String,
    filterTestTag: String,
    searchBackTestTag: String,
    searchInputTestTag: String,
    searchClearTestTag: String,
    searchContentDescription: String,
    filterContentDescription: String,
    listTestTag: String,
    topControlsKey: String,
    footerKey: String,
    loadingText: String,
    endText: String,
    footerTestTag: String,
    retryTestTag: String,
    footerStatus: PelangganFooterStatus,
    isSearchExpanded: Boolean,
    searchQuery: String,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onOpenFilter: () -> Unit,
    onRetryLoadMore: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit,
    autoFocusSearch: Boolean,
    heroSummary: @Composable () -> Unit,
    itemContent: @Composable (T) -> Unit,
    offlineDataLabel: String?,
    topNoticeContent: (@Composable () -> Unit)?,
    activeNavDestination: DashboardNavDestination,
    isFiltered: Boolean,
    topActionContent: (@Composable () -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
    ) {
        OwnerTabletNavRail(
            activeDestination = activeNavDestination,
            onNavSelect = onNavSelect
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            HistoryTabletGreenPanel(
                title = title,
                searchPlaceholder = searchPlaceholder,
                backTestTag = backTestTag,
                searchTestTag = searchTestTag,
                filterTestTag = filterTestTag,
                searchBackTestTag = searchBackTestTag,
                searchInputTestTag = searchInputTestTag,
                searchClearTestTag = searchClearTestTag,
                searchContentDescription = searchContentDescription,
                filterContentDescription = filterContentDescription,
                isSearchExpanded = isSearchExpanded,
                searchQuery = searchQuery,
                onBack = onBack,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onSearchChanged = onSearchChanged,
                onOpenFilter = onOpenFilter,
                autoFocusSearch = autoFocusSearch,
                heroSummary = heroSummary,
                isFiltered = isFiltered
            )

            Box(
                modifier = Modifier
                    .padding(start = 400.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp))
                    .background(SurfaceWhite)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(listTestTag),
                    contentPadding = PaddingValues(start = 64.dp, top = 40.dp, end = 32.dp, bottom = 40.dp)
                ) {
                    item(key = topControlsKey) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                        ) {
                            topActionContent?.invoke()
                            HistoryPanelHeaderRow(
                                panelTitle = panelTitle,
                                sortLabel = sortLabel,
                                sortLabelTestTag = sortLabelTestTag
                            )
                            if (!offlineDataLabel.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = offlineDataLabel,
                                    style = ownerTextStyle(
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Muted
                                    ),
                                    modifier = Modifier.testTag("sales-history-offline-label")
                                )
                            }
                        }
                    }

                    if (topNoticeContent != null) {
                        item(key = "$topControlsKey-notice") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 8.dp)
                            ) {
                                topNoticeContent()
                            }
                        }
                    }

                    itemsIndexed(
                        items = items,
                        key = { _, item -> itemKey(item) }
                    ) { index, item ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            itemContent(item)
                            if (index < items.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 52.dp)
                                        .height(1.dp)
                                        .background(OwnerDivider)
                                )
                            }
                        }
                    }

                    item(key = footerKey) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            ListFooterState(
                                status = footerStatus,
                                onRetry = onRetryLoadMore,
                                loadingText = loadingText,
                                endText = endText,
                                footerTestTag = footerTestTag,
                                retryTestTag = retryTestTag
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Baris daftar transaksi riwayat Owner (Penjualan / Pembelian): avatar lingkaran 40dp + titik status 12dp,
 * judul & subjudul `kode · status` satu baris adaptif, nominal & waktu rata kanan, serta chevron 20dp.
 */
@Composable
internal fun OwnerHistoryTransactionRow(
    title: String,
    codeLabel: String,
    statusLabel: String,
    statusTextColor: Color,
    statusDotColor: Color,
    icon: ImageVector,
    iconTint: Color,
    iconSize: Dp,
    totalLabel: String,
    dateLabel: String,
    rowTestTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = Ink
) {
    val subtitleAnnotated = remember(codeLabel, statusLabel, statusTextColor) {
        buildAnnotatedString {
            append(codeLabel)
            append(" \u00B7 ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = statusTextColor)) {
                append(statusLabel)
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var leftColWidthPx by remember { mutableIntStateOf(0) }
    val subtitleSize = remember(subtitleAnnotated, leftColWidthPx, density.fontScale) {
        if (leftColWidthPx <= 0) {
            13.sp
        } else {
            val candidates = listOf(13f, 12f, 11f, 10f)
            candidates.firstOrNull { sizeSp ->
                textMeasurer.measure(
                    text = subtitleAnnotated,
                    style = ownerTextStyle(
                        fontSize = sizeSp.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal,
                        color = Muted,
                        tabularNumbers = true
                    ),
                    maxLines = 1,
                    softWrap = false
                ).size.width <= leftColWidthPx
            }?.sp ?: 10.sp
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 16.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title, $codeLabel, $statusLabel, $totalLabel, $dateLabel"
            }
            .testTag(rowTestTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OwnerHistoryStatusAvatar(
            icon = icon,
            iconTint = iconTint,
            iconSize = iconSize,
            dotColor = statusDotColor,
            statusDescription = statusLabel
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .onSizeChanged { leftColWidthPx = it.width }
        ) {
            Text(
                text = title,
                style = ownerTextStyle(
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = titleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.cssLineBoxHeight(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleAnnotated,
                style = ownerTextStyle(
                    fontSize = subtitleSize,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = Muted,
                    tabularNumbers = true
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                modifier = Modifier.cssLineBoxHeight(18.dp)
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = totalLabel,
                style = ownerTextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    tabularNumbers = true
                ),
                maxLines = 1,
                modifier = Modifier.cssLineBoxHeight(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dateLabel,
                style = ownerTextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = Muted,
                    tabularNumbers = true
                ),
                maxLines = 1,
                modifier = Modifier.cssLineBoxHeight(18.dp)
            )
        }

        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center
        ) {
            OwnerVectorIcon(
                imageVector = OwnerIcons.ChevronRight,
                tint = Muted,
                size = 20.dp
            )
        }
    }
}

@Composable
private fun OwnerHistoryStatusAvatar(
    icon: ImageVector,
    iconTint: Color,
    iconSize: Dp,
    dotColor: Color,
    statusDescription: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .semantics { contentDescription = statusDescription }
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SurfaceWhite)
                .border(1.dp, OwnerBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            OwnerVectorIcon(
                imageVector = icon,
                tint = iconTint,
                size = iconSize
            )
        }

        OwnerHistoryStatusDot(
            color = dotColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 1.dp, y = 1.dp)
        )
    }
}

@Composable
internal fun OwnerHistoryStatusDot(
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
            .border(2.dp, SurfaceWhite, CircleShape)
    )
}

@Composable
internal fun OwnerHistoryLoadingSkeleton(
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val count = if (compact) 4 else 6
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(count) { index ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp)
                        .height(1.dp)
                        .background(OwnerDivider)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ChipBg)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ChipBg)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.4f)
                            .height(13.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ChipBg)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(15.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ChipBg)
                    )
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ChipBg)
                    )
                }
            }
        }
    }
}

internal fun formatHistoryShortDateTime(
    raw: String,
    currentYear: Int = LocalDate.now(HISTORY_WIB_ZONE).year
): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val zoned: ZonedDateTime? = runCatching {
        OffsetDateTime.parse(trimmed).atZoneSameInstant(HISTORY_WIB_ZONE)
    }.getOrNull()
        ?: runCatching { Instant.parse(trimmed).atZone(HISTORY_WIB_ZONE) }.getOrNull()
        ?: runCatching { LocalDateTime.parse(trimmed).atZone(HISTORY_WIB_ZONE) }.getOrNull()

    if (zoned != null) {
        val localDate = zoned.toLocalDate()
        val dateText = if (localDate.year == currentYear) {
            "${localDate.dayOfMonth} ${indonesianShortMonth(localDate.monthValue)}"
        } else {
            formatIndonesianDateShort(localDate)
        }
        val timeText = String.format(Locale.ROOT, "%02d:%02d", zoned.hour, zoned.minute)
        return "$dateText, $timeText"
    }

    runCatching {
        val date = LocalDate.parse(trimmed.take(10))
        return if (date.year == currentYear) {
            "${date.dayOfMonth} ${indonesianShortMonth(date.monthValue)}"
        } else {
            formatIndonesianDateShort(date)
        }
    }
    return trimmed.take(16)
}
