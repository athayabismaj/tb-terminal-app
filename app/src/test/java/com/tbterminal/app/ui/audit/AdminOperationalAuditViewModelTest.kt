package com.tbterminal.app.ui.audit

import com.tbterminal.app.data.model.AuditLogItem
import com.tbterminal.app.data.model.AuditLogPage
import com.tbterminal.app.data.model.PosTerminalDto
import com.tbterminal.app.data.model.ReassignTerminalRequestDto
import com.tbterminal.app.data.model.ReassignTerminalResponseDto
import com.tbterminal.app.data.model.RegisterTerminalRequestDto
import com.tbterminal.app.data.model.StoreSettings
import com.tbterminal.app.data.model.UpdateStoreSettingsCommand
import com.tbterminal.app.data.model.UpdateTerminalRequestDto
import com.tbterminal.app.data.network.SystemApi
import com.tbterminal.app.data.remote.ApiResponse
import com.tbterminal.app.data.repository.SystemRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AdminOperationalAuditViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val wibZone = ZoneId.of("Asia/Jakarta")

    private class FakeAuditSystemApi : SystemApi {
        val calls = mutableListOf<Quadruple<Int, Int, String?, String?>>()
        var handler: (page: Int, limit: Int, action: String?, range: String?) -> Response<ApiResponse<AuditLogPage>> =
            { page, limit, _, _ ->
                Response.success(
                    ApiResponse(
                        success = true,
                        data = AuditLogPage(
                            data = emptyList(),
                            total = 0L,
                            page = page,
                            limit = limit,
                            totalPages = 1
                        )
                    )
                )
            }

        override suspend fun getAuditLogs(
            page: Int,
            limit: Int,
            action: String?,
            range: String?
        ): Response<ApiResponse<AuditLogPage>> {
            calls += Quadruple(page, limit, action, range)
            return handler(page, limit, action, range)
        }

        override suspend fun getStoreSettings(): Response<ApiResponse<StoreSettings>> = error("unused")
        override suspend fun updateStoreSettings(command: UpdateStoreSettingsCommand): Response<ApiResponse<StoreSettings>> = error("unused")
        override suspend fun getTerminals(): Response<ApiResponse<List<PosTerminalDto>>> = error("unused")
        override suspend fun getMyTerminal(deviceId: String, headerDeviceId: String): Response<ApiResponse<PosTerminalDto?>> = error("unused")
        override suspend fun registerTerminal(request: RegisterTerminalRequestDto): Response<ApiResponse<PosTerminalDto>> = error("unused")
        override suspend fun updateTerminal(terminalCode: String, request: UpdateTerminalRequestDto): Response<ApiResponse<PosTerminalDto>> = error("unused")
        override suspend fun reassignTerminal(terminalCode: String, request: ReassignTerminalRequestDto): Response<ApiResponse<ReassignTerminalResponseDto>> = error("unused")
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial load filters operational logs and records totalLogs`() = runTest {
        val api = FakeAuditSystemApi().apply {
            handler = { page, limit, _, _ ->
                Response.success(
                    ApiResponse(
                        success = true,
                        data = AuditLogPage(
                            data = listOf(
                                sampleLog("op-1", "inventory", "products", "INSERT"),
                                sampleLog("sec-1", "auth", "login_attempts", "INSERT")
                            ),
                            total = 12L,
                            page = page,
                            limit = limit,
                            totalPages = 2
                        )
                    )
                )
            }
        }
        val viewModel = AdminOperationalAuditViewModel(SystemRepository(api))
        awaitIdle(viewModel)

        val state = viewModel.uiState.value
        assertEquals(listOf("op-1"), state.logs.map { it.id })
        assertEquals(12L, state.totalLogs)
        assertEquals(2, state.totalPages)
        assertEquals("Hari ini", state.selectedPreset)
        assertEquals("today", api.calls.single().fourth)
    }

    @Test
    fun `loadNextPage appends logs and recovers after loadMoreError`() = runTest {
        var failPage2 = true
        val api = FakeAuditSystemApi().apply {
            handler = { page, limit, _, _ ->
                if (page == 2 && failPage2) {
                    Response.error(
                        500,
                        "{\"message\":\"Server error\"}".toResponseBody("application/json".toMediaType())
                    )
                } else {
                    Response.success(
                        ApiResponse(
                            success = true,
                            data = AuditLogPage(
                                data = listOf(sampleLog("op-$page", "inventory", "products", "INSERT")),
                                total = 2L,
                                page = page,
                                limit = limit,
                                totalPages = 2
                            )
                        )
                    )
                }
            }
        }
        val viewModel = AdminOperationalAuditViewModel(SystemRepository(api))
        awaitIdle(viewModel)

        viewModel.loadNextPage()
        awaitIdle(viewModel)
        assertEquals(listOf("op-1"), viewModel.uiState.value.logs.map { it.id })
        assertEquals(
            "Server sedang mengalami gangguan. Silakan coba beberapa saat lagi.",
            viewModel.uiState.value.loadMoreError
        )
        assertNull(viewModel.uiState.value.error)

        failPage2 = false
        viewModel.retryLoadMore(2)
        awaitIdle(viewModel)
        assertEquals(listOf("op-1", "op-2"), viewModel.uiState.value.logs.map { it.id })
        assertNull(viewModel.uiState.value.loadMoreError)
        assertEquals(2, viewModel.uiState.value.currentPage)
    }

    @Test
    fun `applyFilter updates preset action and date range queries`() = runTest {
        val api = FakeAuditSystemApi()
        val viewModel = AdminOperationalAuditViewModel(SystemRepository(api))
        awaitIdle(viewModel)

        val today = LocalDate.now(wibZone)
        viewModel.applyFilter(
            action = "UPDATE",
            startDate = today.minusDays(6).toString(),
            endDate = today.toString(),
            preset = "7 hari"
        )
        awaitIdle(viewModel)

        assertEquals("UPDATE", viewModel.uiState.value.selectedAction)
        assertEquals("7 hari", viewModel.uiState.value.selectedPreset)
        assertEquals("7d", api.calls.last().fourth)
        assertEquals("UPDATE", api.calls.last().third)

        viewModel.applyFilter(
            action = null,
            startDate = null,
            endDate = null,
            preset = "Semua"
        )
        awaitIdle(viewModel)

        assertNull(api.calls.last().fourth)
        assertNull(api.calls.last().third)
        assertEquals("Semua periode", viewModel.uiState.value.dateRangeLabel())
    }

    @Test
    fun `setSearchQuery updates uiState without re-fetching`() = runTest {
        val api = FakeAuditSystemApi()
        val viewModel = AdminOperationalAuditViewModel(SystemRepository(api))
        awaitIdle(viewModel)
        val initialCallCount = api.calls.size

        viewModel.setSearchQuery("Semen")
        assertEquals("Semen", viewModel.uiState.value.searchQuery)
        assertEquals(initialCallCount, api.calls.size)
    }

    private fun kotlinx.coroutines.test.TestScope.awaitIdle(viewModel: AdminOperationalAuditViewModel) {
        repeat(100) {
            advanceUntilIdle()
            val s = viewModel.uiState.value
            if (!s.isLoading && !s.isLoadingMore) return
            Thread.sleep(10)
        }
        advanceUntilIdle()
    }

    private fun sampleLog(id: String, schema: String, table: String, action: String) = AuditLogItem(
        id = id,
        actorUserId = "owner-1",
        actorName = "Pemilik Toko",
        actorRole = "OWNER",
        action = action,
        schemaName = schema,
        tableName = table,
        recordId = "rec-$id",
        ipAddress = null,
        oldData = null,
        newData = "{\"name\":\"Item $id\"}",
        activityLabel = "Aktivitas $id",
        createdAt = LocalDate.now(wibZone).toString() + "T09:00:00+07:00"
    )
}
