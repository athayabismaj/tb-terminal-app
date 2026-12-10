package com.tbterminal.app.data.repository.v1

import com.tbterminal.app.data.local.cashexpense.CashMovementType
import com.tbterminal.app.data.local.database.PendingSubmissionRecord
import com.tbterminal.app.data.local.database.PendingSubmissionStore
import com.tbterminal.app.data.model.CashSession
import com.tbterminal.app.data.remote.ApiEnvelope
import com.tbterminal.app.data.remote.v1.CashExpenseDto
import com.tbterminal.app.data.remote.v1.CashSessionDto
import com.tbterminal.app.data.remote.v1.CashSessionSummaryDto
import com.tbterminal.app.data.remote.v1.CashSessionV1Api
import com.tbterminal.app.data.remote.v1.CloseCashSessionRequestDto
import com.tbterminal.app.data.remote.v1.CreateCashExpenseRequestDto
import com.tbterminal.app.data.remote.v1.OpenCashSessionRequestDto
import com.tbterminal.app.data.repository.CashReconciliationRepository
import com.tbterminal.app.data.repository.RepositoryResult
import java.lang.reflect.Proxy
import java.math.BigDecimal
import java.net.SocketTimeoutException
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class V1CashReconciliationRepositoryTest {

    private class MemoryStore : PendingSubmissionStore {
        val records = mutableMapOf<String, PendingSubmissionRecord>()
        override suspend fun load(scope: String) = records[scope]
        override suspend fun save(record: PendingSubmissionRecord): Boolean { records[record.scope] = record; return true }
        override suspend fun clear(scope: String) { records.remove(scope) }
        override suspend fun purgeExpired() = Unit
    }

    private fun session(
        id: String = "s-1",
        terminalCode: String = "01",
        cashier: String = "kasir-1",
        status: String = "OPEN",
    ) = CashSessionDto(
        id = id,
        sessionNumber = "SHF-09122026-01-001",
        terminalCode = terminalCode,
        cashierUserId = cashier,
        cashierName = "Kasir Satu",
        status = status,
        openedAt = "2026-12-09T01:00:00Z",
        openingCash = 200_000,
        expectedCash = 200_000,
    )

    private class FakeApi : CashSessionV1Api {
        var active: CashSessionDto? = null
        val openRequests = mutableListOf<OpenCashSessionRequestDto>()
        val closeRequests = mutableListOf<Pair<String, CloseCashSessionRequestDto>>()
        val expenseRequests = mutableListOf<Pair<String, CreateCashExpenseRequestDto>>()
        val openResponses = ArrayDeque<() -> Response<ApiEnvelope<CashSessionDto>>>()
        val closeResponses = ArrayDeque<() -> Response<ApiEnvelope<CashSessionDto>>>()
        var summaryExpected = 350_000L

        override suspend fun getActive(): Response<ApiEnvelope<CashSessionDto?>> = Response.success(ApiEnvelope(active))
        override suspend fun open(request: OpenCashSessionRequestDto, deviceId: String): Response<ApiEnvelope<CashSessionDto>> {
            openRequests += request
            return openResponses.removeFirst().invoke()
        }
        override suspend fun get(id: String) = Response.success(ApiEnvelope(active!!))
        override suspend fun summary(id: String) = Response.success(
            ApiEnvelope(CashSessionSummaryDto(sessionId = id, sessionNumber = "SHF-09122026-01-001", expectedCash = summaryExpected, totalExpenses = 25_000))
        )
        override suspend fun close(id: String, request: CloseCashSessionRequestDto, deviceId: String): Response<ApiEnvelope<CashSessionDto>> {
            closeRequests += id to request
            return closeResponses.removeFirst().invoke()
        }
        override suspend fun createExpense(id: String, request: CreateCashExpenseRequestDto, deviceId: String): Response<ApiEnvelope<CashExpenseDto>> {
            expenseRequests += id to request
            return Response.success(ApiEnvelope(CashExpenseDto(id = "e-1", cashSessionId = id, amount = request.amount, category = request.category, description = request.description)))
        }
        override suspend fun listExpenses(id: String) = Response.success(ApiEnvelope(emptyList<CashExpenseDto>()))
    }

    private val unusedLegacy = Proxy.newProxyInstance(
        CashReconciliationRepository::class.java.classLoader,
        arrayOf(CashReconciliationRepository::class.java),
    ) { _, method, _ -> error("legacy ${method.name} tidak boleh dipanggil") } as CashReconciliationRepository

    private fun errorResponse(status: Int, code: String, details: String = "{}"): Response<ApiEnvelope<CashSessionDto>> =
        Response.error(
            status,
            """{"error":{"code":"$code","message":"x","details":$details}}""".toResponseBody("application/json".toMediaType()),
        )

    private fun repo(api: FakeApi, store: MemoryStore, localTerminal: String? = "01", keys: Iterator<String> = generateSequence(1) { it + 1 }.map { "key-$it" }.iterator()) =
        V1CashReconciliationRepository(
            apiProvider = { api },
            legacy = unusedLegacy,
            keyLedger = IdempotencyKeyLedger(store, newKey = { keys.next() }),
            deviceIdProvider = { "android-test" },
            currentUserIdProvider = { "kasir-1" },
            localTerminalCodeProvider = { localTerminal },
        )

    @Test
    fun openTimeout_retryReusesSameKey_successReleasesKey() = runBlocking {
        val api = FakeApi()
        val store = MemoryStore()
        val repository = repo(api, store)
        api.openResponses += { throw SocketTimeoutException("timeout") }
        api.openResponses += { Response.success(ApiEnvelope(session())) }
        api.openResponses += { Response.success(ApiEnvelope(session(id = "s-2"))) }

        val first = repository.openSession(BigDecimal("200000"))
        assertTrue(first is RepositoryResult.Error)
        val second = repository.openSession(BigDecimal("200000"))
        assertEquals("SHF-09122026-01-001", (second as RepositoryResult.Success).data.sessionNumber)
        assertEquals(api.openRequests[0].idempotencyKey, api.openRequests[1].idempotencyKey)
        assertTrue(store.records.isEmpty())

        repository.openSession(BigDecimal("200000"))
        assertNotEquals(api.openRequests[1].idempotencyKey, api.openRequests[2].idempotencyKey)
    }

    @Test
    fun openRejectedDefinitively_releasesKey() = runBlocking {
        val api = FakeApi()
        val store = MemoryStore()
        api.openResponses += { errorResponse(422, "VALIDATION_ERROR") }
        val result = repo(api, store).openSession(BigDecimal("1000"))
        assertEquals("VALIDATION_ERROR", (result as RepositoryResult.Error).code)
        assertTrue(store.records.isEmpty())
    }

    @Test
    fun activeSessionExists_sameTerminal_resumesSession() = runBlocking {
        val api = FakeApi()
        api.active = session()
        api.openResponses += { errorResponse(409, "ACTIVE_CASH_SESSION_EXISTS", """{"sessionId":"s-1"}""") }
        val result = repo(api, MemoryStore()).openSession(BigDecimal("50000"))
        val resumed = (result as RepositoryResult.Success<CashSession>).data
        assertEquals("s-1", resumed.id)
        assertEquals(BigDecimal.valueOf(350_000), resumed.systemCash)
    }

    @Test
    fun activeSessionExists_otherTerminal_returnsSpecificError() = runBlocking {
        val api = FakeApi()
        api.active = session(terminalCode = "02")
        api.openResponses += { errorResponse(409, "ACTIVE_CASH_SESSION_EXISTS") }
        val result = repo(api, MemoryStore(), localTerminal = "01").openSession(BigDecimal("50000"))
        val error = result as RepositoryResult.Error
        assertEquals("ACTIVE_CASH_SESSION_EXISTS", error.code)
        assertEquals(V1CashReconciliationRepository.sessionOnOtherTerminalMessage("SHF-09122026-01-001", "02"), error.message)
    }

    @Test
    fun close_usesActiveSession_andReusesKeyAfterGatewayError() = runBlocking {
        val api = FakeApi()
        api.active = session()
        api.closeResponses += { errorResponse(503, "SERVICE_UNAVAILABLE") }
        api.closeResponses += { Response.success(ApiEnvelope(session(status = "CLOSED"))) }
        val repository = repo(api, MemoryStore())
        repository.closeSession(BigDecimal("350000"), "  ")
        val closed = repository.closeSession(BigDecimal("350000"), null)
        assertEquals("CLOSED", (closed as RepositoryResult.Success).data.status)
        assertEquals(listOf("s-1", "s-1"), api.closeRequests.map { it.first })
        assertEquals(api.closeRequests[0].second.idempotencyKey, api.closeRequests[1].second.idempotencyKey)
        assertEquals(350_000L, api.closeRequests[1].second.closingCash)
        assertEquals(null, api.closeRequests[1].second.note)
    }

    @Test
    fun close_withoutActiveSession_isSessionNotOpen() = runBlocking {
        val result = repo(FakeApi(), MemoryStore()).closeSession(BigDecimal("1"), null)
        assertEquals("SESSION_NOT_OPEN", (result as RepositoryResult.Error).code)
    }

    @Test
    fun cashIn_isBlockedOnline_cashOutSendsCategory() = runBlocking {
        val api = FakeApi()
        api.active = session()
        val repository = repo(api, MemoryStore())
        val cashIn = CashMovementPolicy.submitOnline(repository, CashMovementType.CASH_IN, BigDecimal("10000"), "Modal", "tambah")
        assertEquals(CashMovementPolicy.CASH_IN_NOT_SUPPORTED, (cashIn as RepositoryResult.Error).code)
        assertTrue(api.expenseRequests.isEmpty())

        val cashOut = CashMovementPolicy.submitOnline(repository, CashMovementType.CASH_OUT, BigDecimal("25000"), "", "Bensin")
        assertTrue(cashOut is RepositoryResult.Success)
        val sent = api.expenseRequests.single()
        assertEquals("s-1", sent.first)
        assertEquals(CashMovementPolicy.DEFAULT_CATEGORY, sent.second.category)
        assertEquals("Bensin", sent.second.description)
        assertEquals(25_000L, sent.second.amount)
    }

    @Test
    fun fractionalRupiah_isRejectedLocally() = runBlocking {
        val result = repo(FakeApi(), MemoryStore()).openSession(BigDecimal("100.50"))
        assertEquals("VALIDATION_ERROR", (result as RepositoryResult.Error).code)
    }
}
