package com.tbterminal.app.data.repository.v1

import com.tbterminal.app.data.local.dao.ProductDao
import com.tbterminal.app.data.local.entity.LocalProductEntity
import com.tbterminal.app.data.local.mapper.decodePriceTiers
import com.tbterminal.app.data.local.model.ScaledDecimal2
import com.tbterminal.app.data.model.ProductPriceTier
import com.tbterminal.app.data.model.ProductStock
import com.tbterminal.app.data.model.ProductStockPage
import com.tbterminal.app.data.remote.ServerUnavailabilityClassifier
import com.tbterminal.app.data.remote.safeApiCall
import com.tbterminal.app.data.remote.v1.CatalogV1Api
import com.tbterminal.app.data.remote.v1.StockLevelCashierDto
import com.tbterminal.app.data.repository.InventoryRepository
import com.tbterminal.app.data.repository.RepositoryResult
import com.tbterminal.app.data.repository.toRepositoryResult
import com.tbterminal.app.data.sync.runSuspendCatching
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Daftar produk + stok kasir (Fase 11b-1): `GET /api/v1/inventory/stock` (stok & harga dasar terbaru)
 * diperkaya katalog Room hasil delta sync (tier, diskon katalog, satuan sekunder, foto).
 * Stok terbaru ikut disimpan ke Room untuk estimasi offline. Bila server tidak terjangkau,
 * daftar diambil dari Room. Fitur inventori owner lain tetap lewat [legacy] sampai fasenya.
 */
class V1InventoryRepository(
    private val catalogApiProvider: () -> CatalogV1Api,
    private val legacy: InventoryRepository,
    private val productDao: ProductDao,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : InventoryRepository by legacy {

    override suspend fun getProductStocks(page: Int, limit: Int, search: String?): RepositoryResult<ProductStockPage> {
        val query = search?.trim()?.takeIf(String::isNotEmpty)
        val remote = safeApiCall { catalogApiProvider().listStock(page, limit, query, isActive = true) }
            .toRepositoryResult { envelope ->
                val meta = envelope.paginationMeta()
                val rows = envelope.data.orEmpty()
                val now = clockMillis()
                val items = rows.map { dto ->
                    val local = runSuspendCatching { productDao.getByServerId(dto.productId) }.getOrNull()
                    if (local != null) storeStockBestEffort(local, dto.quantity, now)
                    dto.toProductStock(local)
                }
                RepositoryResult.Success(
                    ProductStockPage(
                        data = items,
                        total = meta?.total ?: items.size.toLong(),
                        page = meta?.page ?: page,
                        limit = meta?.limit ?: limit,
                        totalPages = meta?.totalPages?.coerceAtLeast(1) ?: 1,
                    )
                )
            }
        if (remote is RepositoryResult.Success || !ServerUnavailabilityClassifier.isServerUnavailable(remote)) return remote
        return runSuspendCatching { localPage(page, limit, query) }.getOrNull() ?: remote
    }

    private suspend fun storeStockBestEffort(local: LocalProductEntity, quantity: BigDecimal, now: Long) {
        val scaled = runCatching { ScaledDecimal2.ofExact(quantity.setScale(2, RoundingMode.HALF_UP)) }.getOrNull() ?: return
        if (scaled == local.stock) return
        runSuspendCatching { productDao.upsert(local.copy(stock = scaled, updatedAt = now)) }
    }

    private suspend fun localPage(page: Int, limit: Int, query: String?): RepositoryResult<ProductStockPage> {
        val safePage = page.coerceAtLeast(1)
        val safeLimit = limit.coerceAtLeast(1)
        val total = productDao.countCachedProducts(query)
        val rows = productDao.getCachedProducts(query = query, limit = safeLimit, offset = (safePage - 1) * safeLimit)
        val items = rows.filter { it.isActive && it.serverId != null }.map { it.toProductStock() }
        val totalPages = ((total + safeLimit - 1) / safeLimit).toInt().coerceAtLeast(1)
        return RepositoryResult.Success(ProductStockPage(items, total.toLong(), safePage, safeLimit, totalPages))
    }
}

/** Diskon katalog per satuan dasar untuk estimasi tampilan keranjang (server tetap penentu). */
internal fun catalogUnitDiscount(type: String?, value: BigDecimal?, priceRetail: BigDecimal): BigDecimal {
    if (value == null || value.signum() <= 0) return BigDecimal.ZERO
    return when (type) {
        "FIXED_AMOUNT" -> value.min(priceRetail)
        "PERCENTAGE" -> priceRetail.multiply(value).divide(BigDecimal(100), 0, RoundingMode.HALF_UP)
        else -> BigDecimal.ZERO
    }
}

private fun LocalProductEntity?.tiers(): List<ProductPriceTier> =
    decodePriceTiers(this?.priceTiersJson).map { ProductPriceTier(minQty = BigDecimal(it.minQty), unitPrice = BigDecimal.valueOf(it.unitPrice)) }

internal fun StockLevelCashierDto.toProductStock(local: LocalProductEntity?): ProductStock {
    val retail = BigDecimal.valueOf(priceRetail)
    return ProductStock(
        productId = productId,
        sku = sku,
        productName = productName,
        categoryName = categoryName,
        unitName = baseUnitName.ifBlank { baseUnitSymbol },
        quantity = quantity,
        minStock = minStock,
        priceBuy = BigDecimal.ZERO,
        priceRetail = retail,
        priceContractor = BigDecimal.valueOf(priceContractor),
        discount = catalogUnitDiscount(local?.catalogDiscountType, local?.catalogDiscountValue, retail),
        isActive = isActive,
        secondaryUnitId = local?.secondaryUnitServerId,
        secondaryUnitName = local?.secondaryUnitName,
        secondaryUnitFactor = local?.secondaryUnitFactor,
        priceTiers = local.tiers(),
        photoUrl = local?.photoUrl,
        baseUnitId = baseUnitId.ifBlank { null },
        catalogDiscountType = local?.catalogDiscountType,
        catalogDiscountValue = local?.catalogDiscountValue,
    )
}

internal fun LocalProductEntity.toProductStock(): ProductStock {
    val retail = priceRetail.toBigDecimal()
    return ProductStock(
        productId = serverId.orEmpty(),
        sku = sku.orEmpty(),
        productName = name,
        categoryName = categoryName.orEmpty(),
        unitName = unitName ?: baseUnitSymbol.orEmpty(),
        quantity = stock.toBigDecimal(),
        minStock = minimumStock.toBigDecimal(),
        priceBuy = BigDecimal.ZERO,
        priceRetail = retail,
        priceContractor = priceContractor.toBigDecimal(),
        discount = catalogUnitDiscount(catalogDiscountType, catalogDiscountValue, retail),
        isActive = isActive,
        secondaryUnitId = secondaryUnitServerId,
        secondaryUnitName = secondaryUnitName,
        secondaryUnitFactor = secondaryUnitFactor,
        priceTiers = tiers(),
        photoUrl = photoUrl,
        baseUnitId = unitServerId,
        catalogDiscountType = catalogDiscountType,
        catalogDiscountValue = catalogDiscountValue,
    )
}
