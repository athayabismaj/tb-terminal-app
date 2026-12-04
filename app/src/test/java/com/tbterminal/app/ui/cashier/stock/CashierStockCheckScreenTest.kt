package com.tbterminal.app.ui.cashier.stock

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.tbterminal.app.data.model.CreateProductCommand
import com.tbterminal.app.data.model.Product
import com.tbterminal.app.data.model.ProductCategory
import com.tbterminal.app.data.model.ProductCategoryPage
import com.tbterminal.app.data.model.ProductCsvImportResult
import com.tbterminal.app.data.model.ProductCsvPreview
import com.tbterminal.app.data.model.ProductDetail
import com.tbterminal.app.data.model.ProductPage
import com.tbterminal.app.data.model.ProductStock
import com.tbterminal.app.data.model.ProductStockPage
import com.tbterminal.app.data.model.ProductUnit
import com.tbterminal.app.data.model.ProductUnitPage
import com.tbterminal.app.data.model.StockAdjustmentPage
import com.tbterminal.app.data.model.StockCard
import com.tbterminal.app.data.model.UpdateProductCommand
import com.tbterminal.app.data.repository.InventoryRepository
import com.tbterminal.app.data.repository.RepositoryResult
import com.tbterminal.app.ui.theme.TbterminalappTheme
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class CashierStockCheckScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w412dp-h915dp-mdpi")
    fun phoneCashierStockCheckIsReadOnlyAndBackWorks() {
        var backClicks = 0
        composeRule.setContent {
            TbterminalappTheme {
                CashierStockCheckScreen(
                    name = "Kasir Andi",
                    role = "kasir",
                    inventoryRepository = sampleInventoryRepository(),
                    onDashboardClick = {},
                    onPosClick = {},
                    onBackClick = { backClicks++ },
                    onLogout = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cek Stok").assertIsDisplayed()
        composeRule.onNodeWithText("Semen Tiga Roda 50kg").assertIsDisplayed()

        // Pastikan tidak ada kontrol ubah stok / opname / penyesuaian
        composeRule.onNodeWithText("Opname", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Sesuaikan", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Tambah Produk", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Edit", substring = true).assertDoesNotExist()

        composeRule.onNodeWithTag("topbar-back-button").performClick()
        assertEquals(1, backClicks)
    }

    private fun sampleInventoryRepository(): InventoryRepository = object : InventoryRepository {
        override suspend fun getProductStocks(
            page: Int,
            limit: Int,
            search: String?,
        ): RepositoryResult<ProductStockPage> = RepositoryResult.Success(
            ProductStockPage(
                data = listOf(
                    ProductStock(
                        productId = "prod-1",
                        sku = "SMN-50",
                        productName = "Semen Tiga Roda 50kg",
                        categoryName = "Semen",
                        unitName = "Sak",
                        quantity = BigDecimal("42"),
                        minStock = BigDecimal("10"),
                        priceBuy = BigDecimal("58000"),
                        priceRetail = BigDecimal("65000"),
                        priceContractor = BigDecimal("63000"),
                        discount = BigDecimal.ZERO,
                        isActive = true,
                    ),
                ),
                total = 1L,
                page = page,
                limit = limit,
                totalPages = 1,
            ),
        )

        override suspend fun getStockAdjustments(page: Int, limit: Int, search: String?, type: String?): RepositoryResult<StockAdjustmentPage> = error("unused")
        override suspend fun getStockCard(page: Int, limit: Int, productId: String?, search: String?, type: String?, startDate: String?, endDate: String?): RepositoryResult<StockCard> = error("unused")
        override suspend fun getProduct(id: String): RepositoryResult<Product> = error("unused")
        override suspend fun getProductDetail(id: String): RepositoryResult<ProductDetail> = error("unused")
        override suspend fun getProductsPage(page: Int, limit: Int, search: String?): RepositoryResult<ProductPage> = error("unused")
        override suspend fun createProduct(command: CreateProductCommand): RepositoryResult<Product> = error("unused")
        override suspend fun updateProduct(id: String, command: UpdateProductCommand): RepositoryResult<Product> = error("unused")
        override suspend fun deleteProduct(id: String): RepositoryResult<Unit> = error("unused")
        override suspend fun activateProduct(id: String): RepositoryResult<Product> = error("unused")
        override suspend fun executeStockOpname(productId: String, adjustmentType: String, actualQty: BigDecimal, notes: String?): RepositoryResult<Unit> = error("unused")
        override suspend fun previewProductCsv(csv: String): RepositoryResult<ProductCsvPreview> = error("unused")
        override suspend fun commitProductCsv(csv: String): RepositoryResult<ProductCsvImportResult> = error("unused")
        override suspend fun createOpeningStock(productId: String, date: String, quantity: BigDecimal, note: String): RepositoryResult<Unit> = error("unused")
        override suspend fun getCategories(): RepositoryResult<List<ProductCategory>> = error("unused")
        override suspend fun getCategoryPage(page: Int, limit: Int, search: String?): RepositoryResult<ProductCategoryPage> = error("unused")
        override suspend fun createCategory(name: String): RepositoryResult<ProductCategory> = error("unused")
        override suspend fun updateCategory(id: String, name: String): RepositoryResult<ProductCategory> = error("unused")
        override suspend fun deleteCategory(id: String): RepositoryResult<Unit> = error("unused")
        override suspend fun getUnits(): RepositoryResult<List<ProductUnit>> = error("unused")
        override suspend fun getUnitPage(page: Int, limit: Int, search: String?): RepositoryResult<ProductUnitPage> = error("unused")
        override suspend fun createUnit(name: String, symbol: String): RepositoryResult<ProductUnit> = error("unused")
        override suspend fun updateUnit(id: String, name: String, symbol: String): RepositoryResult<ProductUnit> = error("unused")
        override suspend fun deleteUnit(id: String): RepositoryResult<Unit> = error("unused")
    }
}
