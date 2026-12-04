package com.tbterminal.app.ui.export

import com.tbterminal.app.data.remote.DailySalesSummaryDto
import com.tbterminal.app.data.remote.DashboardMetricsDto
import com.tbterminal.app.data.remote.SalesReportResponseDto
import com.tbterminal.app.data.repository.AnalyticsFilter
import com.tbterminal.app.data.repository.AnalyticsRepository
import com.tbterminal.app.data.repository.ReportCsvType
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DataExportViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateDefaultsToThirtyDayRange() {
        val vm = DataExportViewModel(FakeAnalyticsRepository())
        val today = LocalDate.now()
        val expectedStart = today.minusDays(29).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val expectedEnd = today.format(DateTimeFormatter.ISO_LOCAL_DATE)

        assertEquals(expectedStart, vm.uiState.value.startDate)
        assertEquals(expectedEnd, vm.uiState.value.endDate)
        assertFalse(vm.uiState.value.isExporting)
        assertNull(vm.uiState.value.exportMessage)
    }

    @Test
    fun setDateRangeNormalizesInvertedDatesAndClearsFeedback() = runTest(dispatcher) {
        val vm = DataExportViewModel(FakeAnalyticsRepository())
        vm.notifyExportOpenFailed()
        assertTrue(vm.uiState.value.isError)

        vm.setDateRange(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 1))

        assertEquals("2026-11-01", vm.uiState.value.startDate)
        assertEquals("2026-11-20", vm.uiState.value.endDate)
        assertNull(vm.uiState.value.exportMessage)
        assertFalse(vm.uiState.value.isError)
    }

    @Test
    fun exportCsvSuccessUpdatesMessageLastExportedTypeAndFilter() = runTest(dispatcher) {
        val repo = FakeAnalyticsRepository()
        val vm = DataExportViewModel(repo)
        vm.setDateRange(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 25))
        val out = TrackingByteArrayOutputStream()

        vm.exportCsv(ReportCsvType.SALES_DETAILS, out)
        advanceUntilIdle()

        assertEquals(ReportCsvType.SALES_DETAILS, repo.lastExportType)
        assertEquals("2026-11-10", repo.lastFilter?.startDate)
        assertEquals("2026-11-25", repo.lastFilter?.endDate)
        assertFalse(vm.uiState.value.isExporting)
        assertFalse(vm.uiState.value.isError)
        assertEquals(ReportCsvType.SALES_DETAILS, vm.uiState.value.lastExportedType)
        assertEquals("Ekspor Detail penjualan berhasil disimpan", vm.uiState.value.exportMessage)
        assertEquals("ok", out.toString(Charsets.UTF_8))
    }

    @Test
    fun exportCsvFailureSetsErrorAndClosesOutputStream() = runTest(dispatcher) {
        val repo = FakeAnalyticsRepository(errorMessage = "Server sibuk")
        val vm = DataExportViewModel(repo)
        val out = TrackingByteArrayOutputStream()

        vm.exportCsv(ReportCsvType.RECEIVABLES, out)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isExporting)
        assertTrue(vm.uiState.value.isError)
        assertEquals("Server sibuk", vm.uiState.value.exportMessage)
        assertTrue(out.closed)

        vm.clearFeedback()
        assertNull(vm.uiState.value.exportMessage)
        assertFalse(vm.uiState.value.isError)
    }

    private class TrackingByteArrayOutputStream : ByteArrayOutputStream() {
        var closed = false
            private set

        override fun close() {
            closed = true
            super.close()
        }
    }

    private class FakeAnalyticsRepository(
        private val errorMessage: String? = null,
    ) : AnalyticsRepository {
        var lastExportType: ReportCsvType? = null
        var lastFilter: AnalyticsFilter? = null

        override suspend fun getDashboardMetrics(): DashboardMetricsDto = error("unused")
        override suspend fun getDailySales(startDate: String?, endDate: String?): List<DailySalesSummaryDto> =
            error("unused")

        override suspend fun getSalesReport(
            startDate: String?,
            endDate: String?,
            cashierId: String?,
            sessionId: String?,
            customerId: String?,
            productId: String?,
            categoryId: String?,
            paymentMethod: String?,
            status: String?,
            topProductsLimit: Int,
        ): SalesReportResponseDto = error("unused")

        override suspend fun exportCsv(type: ReportCsvType, filter: AnalyticsFilter, output: OutputStream) {
            lastExportType = type
            lastFilter = filter
            if (errorMessage != null) {
                throw IllegalStateException(errorMessage)
            }
            output.use { it.write("ok".toByteArray(Charsets.UTF_8)) }
        }
    }
}
