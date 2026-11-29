package com.tbterminal.app.ui.offlinereports

import com.tbterminal.app.data.local.dao.OfflineCashReportDao
import com.tbterminal.app.data.local.dao.OfflineCashReportRow
import com.tbterminal.app.data.local.dao.OfflineExpenseReportDao
import com.tbterminal.app.data.local.dao.OfflineExpenseReportRow
import com.tbterminal.app.data.local.dao.OfflineReceivableReportDao
import com.tbterminal.app.data.local.dao.OfflineReceivableReportRow
import com.tbterminal.app.data.local.dao.OfflineSalesReportDao
import com.tbterminal.app.data.local.dao.OfflineSalesReportRow
import com.tbterminal.app.data.local.dao.OfflineSalesReportSummary
import com.tbterminal.app.data.local.database.decorateOfflineHistoryLabelForRange
import com.tbterminal.app.data.repository.OfflineReportRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineReportAndHistoryRangeRetentionTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fixedToday = LocalDate.of(2026, 11, 29)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun offlineReportViewModel_rejectsCustomRangeOlderThan30DaysAndAllowsBoundary() = runTest(testDispatcher) {
        val repository = OfflineReportRepository(
            salesReportDao = object : OfflineSalesReportDao {
                override fun observeSummary(startAt: Long, endAt: Long): Flow<OfflineSalesReportSummary> =
                    flowOf(OfflineSalesReportSummary())

                override fun observeTransactions(startAt: Long, endAt: Long, limit: Int): Flow<List<OfflineSalesReportRow>> =
                    flowOf(emptyList())
            },
            cashReportDao = object : OfflineCashReportDao {
                override fun observeCashSessions(startAt: Long, endAt: Long, limit: Int): Flow<List<OfflineCashReportRow>> =
                    flowOf(emptyList())
            },
            receivableReportDao = object : OfflineReceivableReportDao {
                override fun observeReceivables(startAt: Long, endAt: Long, limit: Int): Flow<List<OfflineReceivableReportRow>> =
                    flowOf(emptyList())
            },
            expenseReportDao = object : OfflineExpenseReportDao {
                override fun observeExpenses(startAt: Long, endAt: Long, limit: Int): Flow<List<OfflineExpenseReportRow>> =
                    flowOf(emptyList())
            },
        )
        val viewModel = OfflineReportViewModel(
            repository = repository,
            todayProvider = { fixedToday },
        )
        advanceUntilIdle()

        // 31 days before fixedToday -> rejected
        val tooOld = fixedToday.minusDays(31).toString()
        viewModel.updateCustomStart(tooOld)
        viewModel.updateCustomEnd(fixedToday.toString())
        viewModel.applyCustomRange()
        advanceUntilIdle()

        val rejectedState = viewModel.uiState.value
        assertEquals(OfflineReportPreset.Today, rejectedState.selectedPreset)
        assertEquals(fixedToday, rejectedState.startDate)
        assertTrue(rejectedState.errorMessage?.contains("30 hari terakhir") == true)

        // Exactly 30 days before fixedToday -> accepted
        val boundary = fixedToday.minusDays(30)
        viewModel.updateCustomStart(boundary.toString())
        viewModel.updateCustomEnd(fixedToday.toString())
        viewModel.applyCustomRange()
        advanceUntilIdle()

        val acceptedState = viewModel.uiState.value
        assertEquals(OfflineReportPreset.Custom, acceptedState.selectedPreset)
        assertEquals(boundary, acceptedState.startDate)
        assertNull(acceptedState.errorMessage)
    }

    @Test
    fun decorateOfflineHistoryLabelForRange_appends30DayNoteOnlyForWideRanges() {
        val nowMillis = fixedToday.atStartOfDay(ZoneId.of("Asia/Jakarta")).toInstant().toEpochMilli()
        val base = "Data offline per 29 Nov 10:00"

        assertEquals(
            base,
            decorateOfflineHistoryLabelForRange(
                baseLabel = base,
                selectedPreset = "Hari ini",
                startDate = fixedToday.toString(),
                nowMillis = nowMillis,
            )
        )
        assertEquals(
            "$base · Maks. 30 hari terakhir",
            decorateOfflineHistoryLabelForRange(
                baseLabel = base,
                selectedPreset = "Semua",
                startDate = null,
                nowMillis = nowMillis,
            )
        )
        assertEquals(
            "$base · Maks. 30 hari terakhir",
            decorateOfflineHistoryLabelForRange(
                baseLabel = base,
                selectedPreset = "Custom",
                startDate = fixedToday.minusDays(40).toString(),
                nowMillis = nowMillis,
            )
        )
        assertNull(
            decorateOfflineHistoryLabelForRange(
                baseLabel = null,
                selectedPreset = "Semua",
                startDate = null,
                nowMillis = nowMillis,
            )
        )
    }
}
