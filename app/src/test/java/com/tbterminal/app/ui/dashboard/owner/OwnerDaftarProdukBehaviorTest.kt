package com.tbterminal.app.ui.dashboard.owner

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.tbterminal.app.data.model.ProductCategory
import com.tbterminal.app.data.model.ProductCsvPreview
import com.tbterminal.app.data.model.ProductCsvRowPreview
import com.tbterminal.app.data.model.ProductStock
import com.tbterminal.app.ui.products.ALL_PRODUCT_CATEGORIES
import com.tbterminal.app.ui.products.ProductListUiState
import com.tbterminal.app.ui.theme.TbterminalappTheme
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class OwnerDaftarProdukBehaviorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun productFilterAndSummaryHelpersComputeAccurateCountsAndOrder() {
        val sample = sampleReferenceOwnerProducts()

        val summary = computeOwnerProductSummary(
            displayedProducts = sample,
            totalLoadedSourceCount = sample.size,
            totalProductsFromServer = 128L,
            categoryCount = 12
        )
        assertEquals(128L, summary.totalProducts)
        assertEquals(5, summary.activeCount)
        assertEquals(2, summary.lowStockCount) // p2 (4 <= 15) and p4 (2 <= 12)
        assertEquals(12, summary.categoryCount)

        val lowStockOnly = filterAndSortOwnerProducts(
            products = sample,
            searchQuery = "",
            category = ALL_PRODUCT_CATEGORIES,
            statusFilter = ProductStatusFilter.ALL,
            stockFilter = ProductStockFilter.LOW_STOCK,
            sortOrder = ProductSortOrder.STOCK_ASC
        )
        assertEquals(listOf("p6", "p4", "p2"), lowStockOnly.map { it.productId })

        val activePriceDesc = filterAndSortOwnerProducts(
            products = sample,
            searchQuery = "",
            category = ALL_PRODUCT_CATEGORIES,
            statusFilter = ProductStatusFilter.ACTIVE,
            stockFilter = ProductStockFilter.ALL,
            sortOrder = ProductSortOrder.PRICE_DESC
        )
        assertEquals(listOf("p3", "p2", "p4", "p1", "p5"), activePriceDesc.map { it.productId })

        val filteredSummary = computeOwnerProductSummary(
            displayedProducts = lowStockOnly,
            totalLoadedSourceCount = sample.size,
            totalProductsFromServer = 128L,
            categoryCount = 12
        )
        assertEquals(3L, filteredSummary.totalProducts)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-mdpi")
    fun phoneDataScreenMatchesOwnerLayoutAndTriggersHeaderAndRowCallbacks() {
        val sample = sampleReferenceOwnerProducts()
        var backClicks = 0
        var searchClicks = 0
        var filterClicks = 0
        var addClicks = 0
        var batchPrintClicks = 0
        var importClicks = 0
        val clickedProductIds = mutableListOf<String>()

        composeRule.setContent {
            TbterminalappTheme {
                OwnerDaftarProdukRoute(
                    uiState = ProductListUiState(
                        products = sample,
                        categories = sampleProductCategories(),
                        totalProducts = 128L,
                        page = 1,
                        totalPages = 1,
                        isLoading = false
                    ),
                    isSearchExpanded = false,
                    showFilterPopup = false,
                    onOpenSearch = { searchClicks++ },
                    onCloseSearch = {},
                    onSearchChanged = {},
                    onOpenFilter = { filterClicks++ },
                    onDismissFilter = {},
                    onCategorySelected = {},
                    onAddProductClick = { addClicks++ },
                    onImportProductClick = { importClicks++ },
                    onBatchPrintClick = { batchPrintClicks++ },
                    onProductDetailClick = { clickedProductIds.add(it) },
                    onRefresh = {},
                    onLoadNextPage = {},
                    onRetryLoadMore = {},
                    onBack = { backClicks++ },
                    onStockClick = {},
                    onDashboardClick = {},
                    onDismissMessage = {},
                    autoFocusSearch = false
                )
            }
        }

        // Secondary page hides bottom nav on phone
        composeRule.onNodeWithTag("nav-HOME").assertDoesNotExist()
        composeRule.onNodeWithTag("nav-STOCK").assertDoesNotExist()

        composeRule.onNodeWithText("Daftar produk").assertIsDisplayed()
        composeRule.onNodeWithText("Total produk").assertIsDisplayed()
        composeRule.onNodeWithTag("product-total-count").assertTextEquals("128")
        composeRule.onNodeWithText("produk").assertIsDisplayed()
        composeRule.onNodeWithText("5 item").assertIsDisplayed()
        composeRule.onNodeWithText("2 item").assertIsDisplayed()
        composeRule.onNodeWithText("6 jenis").assertIsDisplayed()

        composeRule.onNodeWithTag("product-add").assertIsDisplayed()
        composeRule.onNodeWithTag("product-batch-print").assertIsDisplayed()
        composeRule.onNodeWithTag("product-import").assertIsDisplayed()
        composeRule.onNodeWithText("Semua produk").assertIsDisplayed()
        composeRule.onNodeWithTag("product-sort-label").assertTextEquals("Urut: Nama A\u2013Z")

        composeRule.onNodeWithTag("owner-product-lazy-list").assertIsDisplayed()
        composeRule.onNodeWithText("Besi Beton Ulir 10mm").assertIsDisplayed()
        composeRule.onNodeWithText("Rp 85.000").assertIsDisplayed()
        composeRule.onNodeWithText("4 Btg").assertIsDisplayed()
        composeRule.onNodeWithText("Restok · BSI-10 · Besi & Baja").assertIsDisplayed()
        composeRule.onNodeWithText("Beli Rp 72.000", substring = true).assertDoesNotExist()

        // Legacy button pagination must be absent
        composeRule.onNodeWithText("Sebelumnya").assertDoesNotExist()
        composeRule.onNodeWithText("Berikutnya").assertDoesNotExist()

        // Thumbnail matches industry-standard 48dp square-rounded container & header 48dp touch target
        val thumbBounds = composeRule.onNodeWithTag("product-thumbnail-p2", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(48.dp, thumbBounds.right - thumbBounds.left)
        assertEquals(48.dp, thumbBounds.bottom - thumbBounds.top)

        val backBounds = composeRule.onNodeWithTag("product-back-btn").getBoundsInRoot()
        assertEquals(48.dp, backBounds.right - backBounds.left)
        assertEquals(48.dp, backBounds.bottom - backBounds.top)

        composeRule.onNodeWithTag("product-back-btn").performClick()
        composeRule.onNodeWithTag("product-toggle-search").performClick()
        composeRule.onNodeWithTag("product-open-filters").performClick()
        composeRule.onNodeWithTag("product-add").performClick()
        composeRule.onNodeWithTag("product-batch-print").performClick()
        composeRule.onNodeWithTag("product-import").performClick()
        composeRule.onNodeWithTag("product-row-p2").performClick()

        assertEquals(1, backClicks)
        assertEquals(1, searchClicks)
        assertEquals(1, filterClicks)
        assertEquals(1, addClicks)
        assertEquals(1, batchPrintClicks)
        assertEquals(1, importClicks)
        assertEquals(listOf("p2"), clickedProductIds)
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-mdpi")
    fun tabletDataScreenShowsNavRailWithStockActiveAndInfiniteList() {
        val sample = sampleReferenceOwnerProducts()
        composeRule.setContent {
            TbterminalappTheme {
                OwnerDaftarProdukRoute(
                    uiState = ProductListUiState(
                        products = sample,
                        categories = sampleProductCategories(),
                        totalProducts = 128L,
                        page = 1,
                        totalPages = 1,
                        isLoading = false
                    ),
                    isSearchExpanded = false,
                    showFilterPopup = false,
                    onOpenSearch = {},
                    onCloseSearch = {},
                    onSearchChanged = {},
                    onOpenFilter = {},
                    onDismissFilter = {},
                    onCategorySelected = {},
                    onAddProductClick = {},
                    onImportProductClick = {},
                    onBatchPrintClick = {},
                    onProductDetailClick = {},
                    onRefresh = {},
                    onLoadNextPage = {},
                    onRetryLoadMore = {},
                    onBack = {},
                    onStockClick = {},
                    onDashboardClick = {},
                    onDismissMessage = {},
                    autoFocusSearch = false
                )
            }
        }

        composeRule.onNodeWithTag("nav-HOME").assertIsDisplayed()
        composeRule.onNodeWithTag("nav-STOCK").assertIsDisplayed()
        composeRule.onNodeWithTag("nav-MENU").assertIsDisplayed()
        composeRule.onNodeWithTag("owner-product-lazy-list").assertIsDisplayed()
        composeRule.onNodeWithTag("product-row-p1").assertIsDisplayed()
        composeRule.onNodeWithTag("product-row-p2").assertIsDisplayed()
        composeRule.onNodeWithTag("owner-product-lazy-list").performScrollToIndex(sample.size + 1)
        composeRule.onNodeWithText("Semua produk sudah ditampilkan").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-mdpi")
    fun lazyLoadingAccumulatesPagesOnScrollAndSupportsRetryOnLoadMoreError() {
        val page1 = (1..10).map { i ->
            ProductStock(
                productId = "p$i",
                sku = "SKU-%03d".format(i),
                productName = "Barang %03d".format(i),
                categoryName = "Semen & Perekat",
                unitName = "Sak",
                quantity = BigDecimal("20"),
                minStock = BigDecimal("5"),
                priceBuy = BigDecimal("50000"),
                priceRetail = BigDecimal("60000"),
                priceContractor = BigDecimal("58000"),
                discount = BigDecimal.ZERO,
                isActive = true
            )
        }
        val page2 = listOf(
            ProductStock(
                productId = "p11",
                sku = "SKU-011",
                productName = "Barang 011",
                categoryName = "Besi & Baja",
                unitName = "Btg",
                quantity = BigDecimal("3"),
                minStock = BigDecimal("10"),
                priceBuy = BigDecimal("70000"),
                priceRetail = BigDecimal("85000"),
                priceContractor = BigDecimal("82000"),
                discount = BigDecimal.ZERO,
                isActive = true
            )
        )

        var state by mutableStateOf(
            ProductListUiState(
                products = page1,
                categories = sampleProductCategories(),
                page = 1,
                totalPages = 2,
                totalProducts = 11L,
                isLoading = false
            )
        )
        var loadNextCount = 0
        val retryPages = mutableListOf<Int>()

        composeRule.setContent {
            TbterminalappTheme {
                OwnerDaftarProdukRoute(
                    uiState = state,
                    isSearchExpanded = false,
                    showFilterPopup = false,
                    onOpenSearch = {},
                    onCloseSearch = {},
                    onSearchChanged = {},
                    onOpenFilter = {},
                    onDismissFilter = {},
                    onCategorySelected = {},
                    onAddProductClick = {},
                    onImportProductClick = {},
                    onBatchPrintClick = {},
                    onProductDetailClick = {},
                    onRefresh = {},
                    onLoadNextPage = { loadNextCount++ },
                    onRetryLoadMore = { retryPages.add(it) },
                    onBack = {},
                    onStockClick = {},
                    onDashboardClick = {},
                    onDismissMessage = {},
                    autoFocusSearch = false
                )
            }
        }

        composeRule.onNodeWithTag("owner-product-lazy-list").performScrollToIndex(9)
        composeRule.waitForIdle()
        assertEquals(1, loadNextCount)

        // Simulate page 2 load failure -> keeps page 1 rows visible & displays retry footer
        state = state.copy(isLoading = false, errorMessage = "Koneksi terputus")
        composeRule.onNodeWithTag("owner-product-lazy-list").performScrollToIndex(10)
        composeRule.onNodeWithTag("product-footer-retry").assertIsDisplayed().performClick()
        assertEquals(listOf(2), retryPages)

        // Simulate page 2 loading indicator -> displays loading spinner footer
        state = state.copy(isLoading = true, errorMessage = null)
        composeRule.onNodeWithTag("owner-product-lazy-list").performScrollToIndex(10)
        composeRule.onNodeWithText("Memuat produk lainnya\u2026").assertIsDisplayed()

        // Simulate page 2 success -> both pages accumulated & end-of-list shown
        state = state.copy(products = page2, page = 2, isLoading = false, errorMessage = null)
        composeRule.onNodeWithTag("owner-product-lazy-list").performScrollToIndex(11)
        composeRule.onNodeWithTag("product-row-p11").assertIsDisplayed()
        composeRule.onNodeWithText("Semua produk sudah ditampilkan").assertIsDisplayed()
        composeRule.onNodeWithTag("owner-product-lazy-list").performScrollToIndex(0)
        composeRule.onNode(hasTestTag("product-row-p1")).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-mdpi")
    fun filterModalAppliesStatusStockCategoryAndSortThenUpdatesList() {
        val sample = sampleReferenceOwnerProducts()
        var state by mutableStateOf(
            ProductListUiState(
                products = sample,
                categories = sampleProductCategories(),
                totalProducts = 6L,
                page = 1,
                totalPages = 1,
                isLoading = false
            )
        )
        var showFilter by mutableStateOf(true)

        composeRule.setContent {
            TbterminalappTheme {
                OwnerDaftarProdukRoute(
                    uiState = state,
                    isSearchExpanded = false,
                    showFilterPopup = showFilter,
                    onOpenSearch = {},
                    onCloseSearch = {},
                    onSearchChanged = {},
                    onOpenFilter = { showFilter = true },
                    onDismissFilter = { showFilter = false },
                    onCategorySelected = { cat -> state = state.copy(selectedCategory = cat) },
                    onAddProductClick = {},
                    onImportProductClick = {},
                    onBatchPrintClick = {},
                    onProductDetailClick = {},
                    onRefresh = {},
                    onLoadNextPage = {},
                    onRetryLoadMore = {},
                    onBack = {},
                    onStockClick = {},
                    onDashboardClick = {},
                    onDismissMessage = {},
                    autoFocusSearch = false
                )
            }
        }

        composeRule.onNodeWithTag("product-filter-modal").assertIsDisplayed()
        val filterBounds = composeRule.onNodeWithTag("product-filter-modal").getBoundsInRoot()
        assertTrue(filterBounds.bottom - filterBounds.top <= 564.dp)
        assertTrue(filterBounds.bottom >= 843.dp)
        composeRule.onNodeWithTag("product-filter-status-active").performClick()
        composeRule.onNodeWithTag("product-filter-stock-low_stock").performClick()
        composeRule.onNodeWithTag("filter-sheet-scroll").performTouchInput { swipeUp() }
        composeRule.onNodeWithTag("product-filter-sort-stock_asc").performClick()
        composeRule.onNodeWithTag("product-filter-apply").performClick()

        composeRule.onNodeWithTag("product-filter-modal").assertDoesNotExist()
        // "Perlu restok" appears once as the hero stat label and once as the filtered panel title
        composeRule.onAllNodesWithText("Perlu restok").assertCountEquals(2)
        composeRule.onAllNodesWithText("Perlu restok")[1].assertIsDisplayed()
        composeRule.onNodeWithTag("product-sort-label").assertTextEquals("Urut: Stok terendah")
        composeRule.onNodeWithTag("product-row-p2").assertIsDisplayed()
        composeRule.onNodeWithTag("product-row-p4").assertIsDisplayed()
        composeRule.onNodeWithTag("product-row-p1").assertDoesNotExist()
        composeRule.onNodeWithTag("product-row-p6").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    fun narrow360AndLargeFontKeepHeaderSingleLineAndInactiveRowReadable() {
        val edgeProducts = listOf(
            ProductStock(
                productId = "e1",
                sku = "BSI-ULIR-SNI-12MM-PANJANG",
                productName = "Besi Beton Ulir SNI 12mm Panjang 12 Meter Grade Konstruksi Proyek Besar",
                categoryName = "Besi & Baja",
                unitName = "Batang",
                quantity = BigDecimal("2.5"),
                minStock = BigDecimal("10"),
                priceBuy = BigDecimal("95000"),
                priceRetail = BigDecimal("1250000"),
                priceContractor = BigDecimal("1200000"),
                discount = BigDecimal.ZERO,
                isActive = true
            ),
            ProductStock(
                productId = "e2",
                sku = "CAT-N",
                productName = "Cat Nonaktif",
                categoryName = "Cat & Pelapis",
                unitName = "Galon",
                quantity = BigDecimal("0"),
                minStock = BigDecimal("5"),
                priceBuy = BigDecimal("100000"),
                priceRetail = BigDecimal("150000"),
                priceContractor = BigDecimal("140000"),
                discount = BigDecimal.ZERO,
                isActive = false
            )
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.4f)
            ) {
                TbterminalappTheme {
                    OwnerDaftarProdukDataScreen(
                        summary = OwnerProductSummaryUiState(
                            totalProducts = 2L,
                            activeCount = 1,
                            lowStockCount = 1,
                            categoryCount = 2
                        ),
                        products = edgeProducts,
                        panelTitle = "Semua produk",
                        sortLabel = "Urut: Nama A\u2013Z",
                        footerStatus = PelangganFooterStatus.END_OF_LIST,
                        hasMorePages = false,
                        isSearchExpanded = false,
                        searchQuery = "",
                        isFiltered = false,
                        onBack = {},
                        onOpenSearch = {},
                        onCloseSearch = {},
                        onSearchChanged = {},
                        onOpenFilter = {},
                        onAddProductClick = {},
                        onImportProductClick = {},
                        onBatchPrintClick = {},
                        onProductClick = {},
                        onLoadMore = {},
                        onRetryLoadMore = {},
                        onNavSelect = {},
                        autoFocusSearch = false
                    )
                }
            }
        }

        val titleBounds = composeRule.onNodeWithText("Daftar produk").getBoundsInRoot()
        assertTrue(titleBounds.top >= 56.dp)
        assertTrue((titleBounds.bottom - titleBounds.top) < 42.dp)

        composeRule.onNodeWithText("Rp 1.250.000").assertIsDisplayed()
        composeRule.onNodeWithText("2.5 Batang").assertIsDisplayed()
        composeRule.onAllNodesWithText(",00", substring = true).assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Perlu restok", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Nonaktif", useUnmergedTree = true).assertExists()
    }

    @Test
    fun csvImportPreviewDialogDisplaysSummaryErrorsAndConfirmState() {
        var confirmed = 0
        var dismissed = 0
        var previewState by mutableStateOf(
            ProductCsvPreview(
                totalRows = 2,
                validRows = 1,
                invalidRows = 1,
                rows = listOf(
                    ProductCsvRowPreview(1, "SMN-50", "Semen Gresik", "Semen", "Zak", emptyList()),
                    ProductCsvRowPreview(2, "BSI-10", "Besi 10mm", "Besi", "Btg", listOf("Harga invalid"))
                )
            )
        )

        composeRule.setContent {
            TbterminalappTheme {
                OwnerCsvImportPreviewDialog(
                    preview = previewState,
                    isImporting = false,
                    onConfirm = { confirmed++ },
                    onDismiss = { dismissed++ }
                )
            }
        }

        composeRule.onNodeWithTag("owner-csv-import-dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Preview Impor Produk").assertIsDisplayed()
        composeRule.onNodeWithText("Total 2 baris \u2022 1 valid \u2022 1 gagal").assertIsDisplayed()
        composeRule.onNodeWithText("Baris 2 (BSI-10): Harga invalid").assertIsDisplayed()
        composeRule.onNodeWithTag("owner-csv-import-confirm").assertIsNotEnabled()

        composeRule.runOnIdle {
            previewState = ProductCsvPreview(
                totalRows = 1,
                validRows = 1,
                invalidRows = 0,
                rows = listOf(ProductCsvRowPreview(1, "SMN-50", "Semen Gresik", "Semen", "Zak", emptyList()))
            )
        }

        composeRule.onNodeWithTag("owner-csv-import-confirm").assertIsEnabled().performClick()
        assertEquals(1, confirmed)
        composeRule.onNodeWithTag("owner-csv-import-cancel").performClick()
        assertEquals(1, dismissed)
    }

    private fun sampleProductCategories(): List<ProductCategory> = listOf(
        ProductCategory("k1", "Semen & Perekat", "2026-11-18T10:00:00Z"),
        ProductCategory("k2", "Besi & Baja", "2026-11-18T10:00:00Z"),
        ProductCategory("k3", "Cat & Pelapis", "2026-11-18T10:00:00Z"),
        ProductCategory("k4", "Pipa & Sanitasi", "2026-11-18T10:00:00Z"),
        ProductCategory("k5", "Keramik & Granit", "2026-11-18T10:00:00Z"),
        ProductCategory("k6", "Kayu & Triplex", "2026-11-18T10:00:00Z")
    )
}
