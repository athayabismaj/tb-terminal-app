package com.tbterminal.app.ui.dashboard.owner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tbterminal.app.data.media.ImageSize
import com.tbterminal.app.data.model.Product
import com.tbterminal.app.data.model.ProductDetail
import com.tbterminal.app.data.model.ProductPriceTier
import com.tbterminal.app.data.model.ProductStock
import com.tbterminal.app.data.printer.ThermalPrinterManager
import com.tbterminal.app.ui.auth.DotsPattern
import com.tbterminal.app.ui.auth.RingsPattern
import com.tbterminal.app.ui.components.SkeletonBox
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.admin.LocalAdminDestinationNavigator
import com.tbterminal.app.ui.products.ProductDetailUiState
import com.tbterminal.app.ui.products.components.ProductPhotoThumbnail
import com.tbterminal.app.ui.theme.Brand
import com.tbterminal.app.ui.theme.BrandSoftText
import com.tbterminal.app.ui.theme.ChipBg
import com.tbterminal.app.ui.theme.FieldErrorColor
import com.tbterminal.app.ui.theme.Ink
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OnBrand
import com.tbterminal.app.ui.theme.OwnerAmberInk
import com.tbterminal.app.ui.theme.OwnerBorder
import com.tbterminal.app.ui.theme.OwnerDivider
import com.tbterminal.app.ui.theme.SurfaceWhite
import com.tbterminal.app.ui.theme.TbterminalappTheme
import java.math.BigDecimal

private val OWNER_DETAIL_PRODUK_TABLET_BREAKPOINT = 840.dp
private val ProductActiveDotColor = Color(0xFF1F9D63)
private val ProductLowStockDotColor = Color(0xFFF2C14E)
private val ProductInactiveDotColor = Color(0xFFE11D48)

@Composable
internal fun OwnerDetailProdukRoute(
    uiState: ProductDetailUiState,
    thermalPrinterManager: ThermalPrinterManager?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEditProductClick: (String) -> Unit,
    onStockClick: () -> Unit,
    onDashboardClick: () -> Unit
) {
    val destinationNavigator = LocalAdminDestinationNavigator.current
    var showPriceTagDialog by remember { mutableStateOf(false) }
    var showFullPhoto by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    fun handleNavSelect(destination: DashboardNavDestination) {
        when (destination) {
            DashboardNavDestination.BERANDA ->
                destinationNavigator?.invoke(AdminDestination.Dashboard) ?: onDashboardClick()
            DashboardNavDestination.TRANSAKSI ->
                destinationNavigator?.invoke(AdminDestination.TransactionsHub)
            DashboardNavDestination.KEUANGAN ->
                destinationNavigator?.invoke(AdminDestination.FinanceHub)
            DashboardNavDestination.STOK ->
                destinationNavigator?.invoke(AdminDestination.StockHub) ?: onStockClick()
            DashboardNavDestination.MENU ->
                destinationNavigator?.invoke(AdminDestination.MoreHub) ?: Unit
        }
    }

    OwnerDetailProdukScreen(
        uiState = uiState,
        onBack = onBack,
        onRetry = onRetry,
        onEditClick = { uiState.detail?.product?.id?.let(onEditProductClick) },
        onPrintTagClick = { showPriceTagDialog = true },
        onPhotoClick = {
            if (!uiState.detail?.product?.photoUrl.isNullOrBlank()) {
                showFullPhoto = true
            }
        },
        onNavSelect = ::handleNavSelect
    )

    if (showPriceTagDialog && uiState.detail != null) {
        val product = uiState.detail.product
        val stock = uiState.detail.stock
        OwnerCetakLabelModal(
            productName = product.name,
            sku = product.sku,
            barcode = product.sku,
            price = stock?.priceRetail ?: product.priceRetail,
            unitName = stock?.unitName?.takeIf { it.isNotBlank() } ?: "Pcs",
            thermalPrinterManager = thermalPrinterManager,
            onDismissRequest = { showPriceTagDialog = false }
        )
    }

    if (showFullPhoto && !uiState.detail?.product?.photoUrl.isNullOrBlank()) {
        val photoUrl = uiState.detail?.product?.photoUrl
        val productName = uiState.detail?.product?.name.orEmpty()
        Dialog(
            onDismissRequest = { showFullPhoto = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showFullPhoto = false }
                    .testTag("product-detail-photo-zoom"),
                contentAlignment = Alignment.Center
            ) {
                ProductPhotoThumbnail(
                    photoUrl = photoUrl,
                    imageSize = ImageSize.FULL,
                    contentDescription = productName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    fallback = {
                        OwnerVectorIcon(
                            imageVector = OwnerIcons.Box,
                            tint = Color.White.copy(alpha = 0.7f),
                            size = 64.dp
                        )
                    }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(role = Role.Button, onClick = { showFullPhoto = false })
                        .semantics { contentDescription = "Tutup foto" },
                    contentAlignment = Alignment.Center
                ) {
                    OwnerVectorIcon(
                        imageVector = OwnerIcons.CloseX,
                        tint = Color.White,
                        size = 24.dp
                    )
                }
            }
        }
    }
}

@Composable
internal fun OwnerDetailProdukScreen(
    uiState: ProductDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEditClick: () -> Unit,
    onPrintTagClick: () -> Unit,
    onPhotoClick: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .testTag("product-detail-screen")
    ) {
        val isTablet = maxWidth >= OWNER_DETAIL_PRODUK_TABLET_BREAKPOINT
        if (isTablet) {
            TabletDetailProdukLayout(
                uiState = uiState,
                onBack = onBack,
                onRetry = onRetry,
                onEditClick = onEditClick,
                onPrintTagClick = onPrintTagClick,
                onPhotoClick = onPhotoClick,
                onNavSelect = onNavSelect
            )
        } else {
            PhoneDetailProdukLayout(
                uiState = uiState,
                onBack = onBack,
                onRetry = onRetry,
                onEditClick = onEditClick,
                onPrintTagClick = onPrintTagClick,
                onPhotoClick = onPhotoClick
            )
        }
    }
}

@Composable
private fun PhoneDetailProdukLayout(
    uiState: ProductDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEditClick: () -> Unit,
    onPrintTagClick: () -> Unit,
    onPhotoClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brand)
                .clipToBounds()
        ) {
            Box(modifier = Modifier.matchParentSize()) {
                RingsPattern(
                    radii = listOf(50.dp, 95.dp, 140.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .wrapContentSize(align = Alignment.TopEnd, unbounded = true)
                        .offset(x = 90.dp, y = (-90).dp)
                        .size(300.dp)
                )

                DotsPattern(
                    dotRadius = 1.5.dp,
                    step = 20.dp,
                    maskAtBottomRight = true,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(width = 190.dp, height = 110.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 56.dp, end = 20.dp, bottom = 44.dp)
            ) {
                ProductDetailTopBar(
                    canEdit = uiState.detail != null,
                    onBack = onBack,
                    onEditClick = onEditClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                ProductIdentityHero(
                    detail = uiState.detail,
                    isLoading = uiState.isLoading,
                    onPhotoClick = onPhotoClick
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val overlapPx = 28.dp.roundToPx()
                    layout(placeable.width, (placeable.height - overlapPx).coerceAtLeast(0)) {
                        placeable.placeRelative(0, -overlapPx)
                    }
                }
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(SurfaceWhite)
                .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 24.dp)
        ) {
            DetailProdukSheetContent(
                uiState = uiState,
                onRetry = onRetry,
                onPrintTagClick = onPrintTagClick
            )
        }
    }
}

@Composable
private fun TabletDetailProdukLayout(
    uiState: ProductDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEditClick: () -> Unit,
    onPrintTagClick: () -> Unit,
    onPhotoClick: () -> Unit,
    onNavSelect: (DashboardNavDestination) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
    ) {
        OwnerTabletNavRail(
            activeDestination = DashboardNavDestination.STOK,
            onNavSelect = onNavSelect
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(432.dp)
                    .fillMaxHeight()
                    .background(Brand)
                    .clipToBounds()
            ) {
                RingsPattern(
                    radii = listOf(50.dp, 95.dp, 140.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .wrapContentSize(align = Alignment.TopEnd, unbounded = true)
                        .offset(x = 90.dp, y = (-90).dp)
                        .size(300.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, top = 40.dp, end = 56.dp, bottom = 40.dp)
                ) {
                    ProductDetailTopBar(
                        canEdit = uiState.detail != null,
                        onBack = onBack,
                        onEditClick = onEditClick
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        ProductIdentityHero(
                            detail = uiState.detail,
                            isLoading = uiState.isLoading,
                            onPhotoClick = onPhotoClick
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(start = 400.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp))
                    .background(SurfaceWhite)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 64.dp, top = 40.dp, end = 32.dp, bottom = 40.dp)
            ) {
                DetailProdukSheetContent(
                    uiState = uiState,
                    onRetry = onRetry,
                    onPrintTagClick = onPrintTagClick
                )
            }
        }
    }
}

@Composable
private fun ProductDetailTopBar(
    canEdit: Boolean,
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(width = 36.dp, height = 48.dp)) {
            Box(
                modifier = Modifier
                    .wrapContentSize(align = Alignment.CenterEnd, unbounded = true)
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onBack
                    )
                    .semantics { contentDescription = "Kembali" }
                    .testTag("product-detail-back-btn"),
                contentAlignment = Alignment.Center
            ) {
                OwnerVectorIcon(
                    imageVector = OwnerIcons.ChevronLeft,
                    tint = OnBrand,
                    size = 24.dp
                )
            }
        }

        Text(
            text = "Detail produk",
            style = ownerTextStyle(
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnBrand,
                letterSpacing = (-0.01).em
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .cssLineBoxHeight(22.dp)
                .semantics { heading() }
        )

        if (canEdit) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onEditClick
                    )
                    .semantics { contentDescription = "Edit produk" }
                    .testTag("product-detail-edit"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OwnerVectorIcon(
                        imageVector = OwnerIcons.EditPencil,
                        tint = OnBrand,
                        size = 15.dp
                    )
                    Text(
                        text = "Edit",
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnBrand
                        ),
                        maxLines = 1,
                        modifier = Modifier.cssLineBoxHeight(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductIdentityHero(
    detail: ProductDetail?,
    isLoading: Boolean,
    onPhotoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (detail == null) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                OwnerVectorIcon(
                    imageVector = OwnerIcons.Box,
                    tint = OnBrand,
                    size = 28.dp
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isLoading) "Memuat produk..." else "Data tidak tersedia",
                    style = ownerTextStyle(
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnBrand
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isLoading) "Mengambil info harga & stok" else "Silakan muat ulang halaman",
                    style = ownerTextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal,
                        color = BrandSoftText
                    )
                )
            }
        }
        return
    }

    val product = detail.product
    val stock = detail.stock
    val hasPhoto = !product.photoUrl.isNullOrBlank()
    val isLowStock = stock != null && product.isActive && stock.quantity <= stock.minStock
    val dotColor = when {
        !product.isActive -> ProductInactiveDotColor
        isLowStock -> ProductLowStockDotColor
        else -> ProductActiveDotColor
    }
    val categoryName = stock?.categoryName?.trim()?.takeIf { it.isNotEmpty() }
    val subtitleText = listOfNotNull(
        product.sku.trim().takeIf { it.isNotEmpty() },
        categoryName
    ).joinToString(" \u00B7 ")

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(64.dp)) {
            val photoShape = RoundedCornerShape(16.dp)
            ProductPhotoThumbnail(
                photoUrl = product.photoUrl,
                imageSize = ImageSize.FULL,
                contentDescription = "Foto ${product.name}",
                modifier = Modifier
                    .size(64.dp)
                    .clip(photoShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), photoShape)
                    .clickable(enabled = hasPhoto, onClick = onPhotoClick)
                    .testTag("product-detail-photo"),
                fallback = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        OwnerVectorIcon(
                            imageVector = OwnerIcons.Box,
                            tint = OnBrand,
                            size = 28.dp
                        )
                    }
                }
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(width = 2.dp, color = Brand, shape = CircleShape)
                    .testTag("detail-produk-status-dot")
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name,
                style = ownerTextStyle(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnBrand,
                    letterSpacing = (-0.01).em
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 26.dp)
                    .testTag("product-detail-name")
            )

            if (subtitleText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleText,
                    style = ownerTextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal,
                        color = BrandSoftText,
                        tabularNumbers = true
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("product-detail-subtitle")
                )
            }

            if (!product.isActive || isLowStock) {
                Spacer(modifier = Modifier.height(8.dp))
                if (!product.isActive) {
                    ProductHeroPill(
                        label = "Nonaktif",
                        containerColor = Color(0x3D14201B),
                        testTag = "product-detail-status-pill"
                    )
                } else {
                    ProductHeroPill(
                        label = "Perlu restok",
                        textColor = ProductLowStockDotColor,
                        containerColor = Color(0x33000000),
                        testTag = "product-detail-status-pill"
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductHeroPill(
    label: String,
    textColor: Color = OnBrand,
    containerColor: Color = Color.White.copy(alpha = 0.16f),
    testTag: String? = null
) {
    Box(
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp)
            .semantics(mergeDescendants = true) {}
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = ownerTextStyle(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                tabularNumbers = true
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.cssLineBoxHeight(16.dp)
        )
    }
}

@Composable
private fun DetailProdukSheetContent(
    uiState: ProductDetailUiState,
    onRetry: () -> Unit,
    onPrintTagClick: () -> Unit
) {
    when {
        uiState.isLoading && uiState.detail == null -> DetailProdukSkeleton()
        uiState.errorMessage != null && uiState.detail == null -> DetailProdukErrorBlock(
            message = uiState.errorMessage,
            onRetry = onRetry
        )
        uiState.detail != null -> DetailProdukBody(
            detail = uiState.detail,
            onPrintTagClick = onPrintTagClick
        )
    }
}

@Composable
private fun DetailProdukBody(
    detail: ProductDetail,
    onPrintTagClick: () -> Unit
) {
    val product = detail.product
    val stock = detail.stock
    val unitLabel = stock?.unitName?.trim()?.takeIf { it.isNotEmpty() } ?: "Pcs"
    val categoryLabel = stock?.categoryName?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val minStockVal = stock?.minStock ?: product.minStock
    val needsRestock = stock != null && product.isActive && stock.quantity <= stock.minStock
    val secondaryUnitName = stock?.secondaryUnitName?.trim()?.takeIf { it.isNotEmpty() }
    val secondaryFactor = stock?.secondaryUnitFactor ?: product.secondaryUnitFactor

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Harga",
            style = ownerTextStyle(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            ),
            modifier = Modifier
                .padding(bottom = 12.dp)
                .cssLineBoxHeight(20.dp)
                .semantics { heading() }
        )

        InfoRow(
            label = "Harga retail",
            value = "${formatRupiahWhole(product.priceRetail)} / $unitLabel",
            valueColor = Brand,
            tabularValue = true,
            valueTestTag = "detail-produk-price-retail"
        )

        SectionRowDivider()

        InfoRow(
            label = "Harga beli",
            value = formatRupiahWhole(product.priceBuy),
            tabularValue = true,
            valueTestTag = "detail-produk-price-buy"
        )

        SectionRowDivider()

        InfoRow(
            label = "Harga kontraktor",
            value = formatRupiahWhole(product.priceContractor),
            tabularValue = true,
            valueTestTag = "detail-produk-price-contractor"
        )

        if (product.discount > BigDecimal.ZERO) {
            SectionRowDivider()
            InfoRow(
                label = "Diskon",
                value = "-${formatRupiahWhole(product.discount)}",
                valueColor = FieldErrorColor,
                tabularValue = true,
                valueTestTag = "detail-produk-discount"
            )
        }

        if (product.priceTiers.isNotEmpty()) {
            product.priceTiers.forEachIndexed { index, tier: ProductPriceTier ->
                SectionRowDivider()
                InfoRow(
                    label = "Grosir \u2265 ${formatProductQtyDisplay(tier.minQty)} $unitLabel",
                    value = formatRupiahWhole(tier.unitPrice),
                    tabularValue = true,
                    valueTestTag = "detail-produk-tier-$index"
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Stok & satuan",
            style = ownerTextStyle(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            ),
            modifier = Modifier
                .padding(bottom = 12.dp)
                .cssLineBoxHeight(20.dp)
                .semantics { heading() }
        )

        if (stock != null) {
            InfoRow(
                label = "Stok tersedia",
                value = "${formatProductQtyDisplay(stock.quantity)} $unitLabel",
                valueColor = if (needsRestock) OwnerAmberInk else Ink,
                tabularValue = true,
                valueTestTag = "detail-produk-stock-qty"
            )
            SectionRowDivider()
        }

        InfoRow(
            label = "Stok minimum",
            value = "${formatProductQtyDisplay(minStockVal)} $unitLabel",
            tabularValue = true,
            valueTestTag = "detail-produk-min-stock"
        )

        SectionRowDivider()

        InfoRow(
            label = "Kategori",
            value = categoryLabel,
            tabularValue = false,
            valueTestTag = "detail-produk-category"
        )

        SectionRowDivider()

        InfoRow(
            label = if (secondaryUnitName != null && secondaryFactor != null) "Satuan dasar" else "Satuan",
            value = unitLabel,
            tabularValue = false,
            valueTestTag = "detail-produk-unit"
        )

        if (secondaryUnitName != null && secondaryFactor != null) {
            SectionRowDivider()
            InfoRow(
                label = "Satuan grosir",
                value = "1 $secondaryUnitName = ${formatProductQtyDisplay(secondaryFactor)} $unitLabel",
                tabularValue = true,
                valueTestTag = "detail-produk-secondary-unit"
            )
        }

        SectionRowDivider()

        InfoRow(
            label = "Status",
            value = if (product.isActive) "Aktif" else "Nonaktif",
            valueColor = if (product.isActive) Ink else FieldErrorColor,
            tabularValue = false,
            valueTestTag = "detail-produk-status"
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceWhite)
                .border(1.dp, OwnerBorder, RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onPrintTagClick
                )
                .testTag("product-detail-print-tag"),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OwnerVectorIcon(
                imageVector = OwnerIcons.Printer,
                tint = Brand,
                size = 20.dp
            )
            Text(
                text = "Cetak label",
                style = ownerTextStyle(
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink
                ),
                maxLines = 1,
                modifier = Modifier.cssLineBoxHeight(20.dp)
            )
        }
    }
}

@Composable
private fun SectionRowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(OwnerDivider)
    )
}

@Composable
private fun DetailProdukSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detail-produk-loading-skeleton"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SkeletonBox(modifier = Modifier.width(130.dp).height(18.dp), shape = RoundedCornerShape(6.dp))
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(modifier = Modifier.width(100.dp).height(14.dp), shape = RoundedCornerShape(6.dp))
                SkeletonBox(modifier = Modifier.width(140.dp).height(16.dp), shape = RoundedCornerShape(6.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SkeletonBox(modifier = Modifier.width(120.dp).height(18.dp), shape = RoundedCornerShape(6.dp))
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(modifier = Modifier.width(110.dp).height(14.dp), shape = RoundedCornerShape(6.dp))
                SkeletonBox(modifier = Modifier.width(120.dp).height(16.dp), shape = RoundedCornerShape(6.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        SkeletonBox(modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp))
    }
}

@Composable
private fun DetailProdukErrorBlock(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp)
            .testTag("detail-produk-error-block"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(ChipBg),
            contentAlignment = Alignment.Center
        ) {
            OwnerVectorIcon(
                imageVector = OwnerIcons.ErrorCircle,
                tint = FieldErrorColor,
                size = 28.dp
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Gagal memuat detail produk",
            style = ownerTextStyle(
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = ownerTextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                color = Muted
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brand)
                .clickable(role = Role.Button, onClick = onRetry)
                .padding(horizontal = 24.dp)
                .testTag("detail-produk-retry-btn"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Coba lagi",
                style = ownerTextStyle(
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnBrand
                )
            )
        }
    }
}

internal fun sampleReferenceOwnerProductDetail(): ProductDetail = ProductDetail(
    product = Product(
        id = "p2",
        categoryId = "k2",
        baseUnitId = "u2",
        sku = "BSI-10",
        name = "Besi Beton Ulir 10mm",
        priceBuy = BigDecimal("72000"),
        priceRetail = BigDecimal("85000"),
        priceContractor = BigDecimal("81000"),
        discount = BigDecimal.ZERO,
        minStock = BigDecimal("15"),
        photoUrl = null,
        isActive = true,
        secondaryUnitId = "u5",
        secondaryUnitFactor = BigDecimal("10"),
        priceTiers = listOf(ProductPriceTier(id = "t1", minQty = BigDecimal("20"), unitPrice = BigDecimal("79000")))
    ),
    stock = ProductStock(
        productId = "p2",
        sku = "BSI-10",
        productName = "Besi Beton Ulir 10mm",
        categoryName = "Besi & Baja",
        unitName = "Btg",
        quantity = BigDecimal("4"),
        minStock = BigDecimal("15"),
        priceBuy = BigDecimal("72000"),
        priceRetail = BigDecimal("85000"),
        priceContractor = BigDecimal("81000"),
        discount = BigDecimal.ZERO,
        isActive = true,
        secondaryUnitId = "u5",
        secondaryUnitName = "Ikat",
        secondaryUnitFactor = BigDecimal("10")
    )
)

@Preview(name = "Detail Produk - Ponsel (390x844)", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun OwnerDetailProdukPhonePreview() {
    TbterminalappTheme {
        OwnerDetailProdukScreen(
            uiState = ProductDetailUiState(detail = sampleReferenceOwnerProductDetail(), isLoading = false),
            onBack = {},
            onRetry = {},
            onEditClick = {},
            onPrintTagClick = {},
            onPhotoClick = {},
            onNavSelect = {}
        )
    }
}

@Preview(name = "Detail Produk - Tablet (1024x768)", widthDp = 1024, heightDp = 768, showBackground = true)
@Composable
internal fun OwnerDetailProdukTabletPreview() {
    TbterminalappTheme {
        OwnerDetailProdukScreen(
            uiState = ProductDetailUiState(detail = sampleReferenceOwnerProductDetail(), isLoading = false),
            onBack = {},
            onRetry = {},
            onEditClick = {},
            onPrintTagClick = {},
            onPhotoClick = {},
            onNavSelect = {}
        )
    }
}
