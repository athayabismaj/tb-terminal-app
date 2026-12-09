package com.tbterminal.app.ui.settings

import com.tbterminal.app.data.auth.PinUnlockService
import com.tbterminal.app.data.local.dao.AppSettingDao
import com.tbterminal.app.data.local.database.LocalAppSettingsDataSource
import com.tbterminal.app.data.local.entity.AppSettingEntity
import com.tbterminal.app.data.model.AuditLogPage
import com.tbterminal.app.data.model.AuthenticatedSession
import com.tbterminal.app.data.model.PosTerminalDto
import com.tbterminal.app.data.model.ReassignTerminalRequestDto
import com.tbterminal.app.data.model.ReassignTerminalResponseDto
import com.tbterminal.app.data.model.RegisterTerminalRequestDto
import com.tbterminal.app.data.model.StoreSettings
import com.tbterminal.app.data.model.UpdateStoreSettingsCommand
import com.tbterminal.app.data.model.UpdateTerminalRequestDto
import com.tbterminal.app.data.model.UserProfile
import com.tbterminal.app.data.network.SystemApi
import com.tbterminal.app.data.remote.ApiResponse
import com.tbterminal.app.data.remote.AuthApi
import com.tbterminal.app.data.remote.ChangePasswordRequestDto
import com.tbterminal.app.data.remote.ChangePinRequestDto
import com.tbterminal.app.data.remote.CurrentUserDto
import com.tbterminal.app.data.remote.LoginRequest
import com.tbterminal.app.data.remote.LoginResponse
import com.tbterminal.app.data.remote.PinUnlockResponse
import com.tbterminal.app.data.remote.ResetPinRequestDto
import com.tbterminal.app.data.remote.UnlockRequest
import com.tbterminal.app.data.remote.UserDto
import com.tbterminal.app.data.repository.AuthRepository
import com.tbterminal.app.data.repository.PinUnlockResult
import com.tbterminal.app.data.repository.RemoteAuthRepository
import com.tbterminal.app.data.repository.RepositoryResult
import com.tbterminal.app.data.repository.SystemRepository
import com.tbterminal.app.data.session.IdleLockTracker
import com.tbterminal.app.data.session.SessionManager
import com.tbterminal.app.data.session.SessionUser
import com.tbterminal.app.data.session.TokenStore
import com.tbterminal.app.navigation.AppRoute
import com.tbterminal.app.navigation.resolveStartDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class PinLockPolicySettingsAndOnDemandSetupTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun enablingScreenLockFromMatiPromptsPinSetupWhenUnconfirmed_andCancelRevertsToMati() = runTest(testDispatcher) {
        val dao = FakePolicySettingDao()
        val dataSource = LocalAppSettingsDataSource(dao)
        var pinConfirmed = false
        var markedConfirmed = false
        val fakeAuthRepo = FakeSettingsAuthRepository(
            resetPinResult = RepositoryResult.Success(Unit),
        )
        val idleLockTracker = IdleLockTracker(
            localAppSettingsDataSource = dataSource,
            elapsedRealtimeMillis = { 25_000L },
            bootCountProvider = { 1L },
            ioDispatcher = testDispatcher,
        )
        val viewModel = SettingsViewModel(
            systemRepository = SystemRepository(FakePolicySystemApi()),
            localAppSettingsDataSource = dataSource,
            loadRemoteSettings = false,
            userRole = "OWNER",
            authRepository = fakeAuthRepo,
            idleLockTracker = idleLockTracker,
            isPinConfirmedProvider = { pinConfirmed },
            markPinConfirmedAction = {
                pinConfirmed = true
                markedConfirmed = true
            },
        )
        advanceUntilIdle()
        assertEquals("0", viewModel.uiState.value.autoLockMinutes)

        // Change Mati -> 5 menit and save -> must open PIN setup dialog
        viewModel.onAutoLockMinutesChanged("5")
        viewModel.saveLocalPreferences()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showPinSetupDialog)
        assertEquals(0, dataSource.getEffectiveAutoLockMinutes("OWNER"))

        // Cancel reverts selection back to Mati ("0")
        viewModel.dismissPinSetupDialog()
        assertFalse(viewModel.uiState.value.showPinSetupDialog)
        assertEquals("0", viewModel.uiState.value.autoLockMinutes)

        // Re-try and create PIN -> confirms PIN and saves 5 minutes
        viewModel.onAutoLockMinutesChanged("5")
        viewModel.saveLocalPreferences()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showPinSetupDialog)

        viewModel.submitCreatePinForScreenLock("password123", "123456", "123456")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showPinSetupDialog)
        assertTrue(markedConfirmed)
        assertEquals(5, dataSource.getEffectiveAutoLockMinutes("OWNER"))
        assertEquals(25_000L, dataSource.getIdleActivitySnapshot()?.elapsedMillis)
    }

    @Test
    fun verifyExistingPinConfirmsAndSaves_andAlreadyConfirmedSkipsPrompt() = runTest(testDispatcher) {
        val dao = FakePolicySettingDao()
        val dataSource = LocalAppSettingsDataSource(dao)
        var pinConfirmed = false
        val fakePinService = object : PinUnlockService {
            override suspend fun unlock(pin: String): RepositoryResult<PinUnlockResult> =
                if (pin == "654321") RepositoryResult.Success(PinUnlockResult.Unlocked)
                else RepositoryResult.Success(PinUnlockResult.Failed("PIN salah", attemptsLeft = 4))
            override suspend fun recordOnlineVerifiedPin(pin: String) = Unit
            override suspend fun readActiveLockout(): PinUnlockResult.Failed? = null
            override fun clearOfflineState() = Unit
        }
        val viewModel = SettingsViewModel(
            systemRepository = SystemRepository(FakePolicySystemApi()),
            localAppSettingsDataSource = dataSource,
            loadRemoteSettings = false,
            userRole = "OWNER",
            pinUnlockService = fakePinService,
            isPinConfirmedProvider = { pinConfirmed },
            markPinConfirmedAction = { pinConfirmed = true },
        )
        advanceUntilIdle()

        viewModel.onAutoLockMinutesChanged("15")
        viewModel.saveLocalPreferences()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showPinSetupDialog)

        viewModel.submitVerifyExistingPinForScreenLock("654321")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showPinSetupDialog)
        assertTrue(pinConfirmed)
        assertEquals(15, dataSource.getEffectiveAutoLockMinutes("OWNER"))

        // Subsequent change from Mati after already confirmed saves directly without prompt
        viewModel.onAutoLockMinutesChanged("0")
        viewModel.saveLocalPreferences()
        advanceUntilIdle()
        viewModel.onAutoLockMinutesChanged("1")
        viewModel.saveLocalPreferences()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showPinSetupDialog)
        assertEquals(1, dataSource.getEffectiveAutoLockMinutes("OWNER"))
    }

    @Test
    fun firstLoginDoesNotForcePinSetup_andLandsOnDashboard() = runTest(testDispatcher) {
        val tokenStore = FakePolicyTokenStore()
        val sessionManager = SessionManager(tokenStore)
        val repository = RemoteAuthRepository(
            sessionManager = sessionManager,
            authApiProvider = { FakeLoginAuthApi() },
            ioDispatcher = testDispatcher,
        )

        val loginResult = repository.login("owner01", "secret123")
        assertTrue(loginResult is RepositoryResult.Success)
        assertFalse(sessionManager.requiresPinUnlock())
        assertEquals(AppRoute.Dashboard.route, sessionManager.resolveStartDestination())
    }
}

private class FakePolicySettingDao : AppSettingDao {
    private val values = linkedMapOf<String, AppSettingEntity>()
    private val flow = MutableStateFlow<List<AppSettingEntity>>(emptyList())

    override fun observeSettings(): Flow<List<AppSettingEntity>> = flow
    override suspend fun get(key: String): AppSettingEntity? = values[key]
    override suspend fun getValue(key: String): String? = values[key]?.value
    override suspend fun upsert(setting: AppSettingEntity) {
        values[setting.key] = setting
        flow.value = values.values.toList()
    }
    override suspend fun upsertAll(settings: List<AppSettingEntity>) {
        settings.forEach { values[it.key] = it }
        flow.value = values.values.toList()
    }
    override suspend fun deleteByKeys(keys: List<String>): Int {
        var removed = 0
        keys.forEach { if (values.remove(it) != null) removed += 1 }
        flow.value = values.values.toList()
        return removed
    }
    override suspend fun deleteByKeyPrefix(prefix: String): Int {
        val matching = values.keys.filter { it.startsWith(prefix) }
        matching.forEach { values.remove(it) }
        flow.value = values.values.toList()
        return matching.size
    }
}

private class FakeSettingsAuthRepository(
    private val resetPinResult: RepositoryResult<Unit>,
) : AuthRepository {
    override suspend fun login(username: String, password: String): RepositoryResult<AuthenticatedSession> =
        RepositoryResult.Error("UNUSED", "unused")
    override suspend fun unlock(pin: String): RepositoryResult<PinUnlockResult> =
        RepositoryResult.Success(PinUnlockResult.Unlocked)
    override suspend fun resetPinWithPassword(currentPassword: String, newPin: String): RepositoryResult<Unit> =
        resetPinResult
    override suspend fun getProfile(): RepositoryResult<UserProfile> =
        RepositoryResult.Error("UNUSED", "unused")
    override suspend fun changeMyPassword(oldPassword: String, newPassword: String): RepositoryResult<Unit> =
        RepositoryResult.Success(Unit)
    override suspend fun changeMyPin(oldPin: String, newPin: String): RepositoryResult<Unit> =
        RepositoryResult.Success(Unit)
}

private class FakePolicySystemApi : SystemApi {
    override suspend fun getAuditLogs(page: Int, limit: Int, action: String?, range: String?): Response<ApiResponse<AuditLogPage>> =
        Response.success(ApiResponse(success = false, message = "unused"))
    override suspend fun getStoreSettings(): Response<ApiResponse<StoreSettings>> =
        Response.success(ApiResponse(success = false, message = "unused"))
    override suspend fun updateStoreSettings(command: UpdateStoreSettingsCommand): Response<ApiResponse<StoreSettings>> =
        Response.success(ApiResponse(success = false, message = "unused"))
    override suspend fun getTerminals(): Response<ApiResponse<List<PosTerminalDto>>> =
        Response.success(ApiResponse(success = true, data = emptyList()))
    override suspend fun getMyTerminal(deviceId: String, headerDeviceId: String): Response<ApiResponse<PosTerminalDto?>> =
        Response.success(ApiResponse(success = true, data = null))
    override suspend fun registerTerminal(request: RegisterTerminalRequestDto): Response<ApiResponse<PosTerminalDto>> =
        Response.success(ApiResponse(success = false, message = "unused"))
    override suspend fun updateTerminal(terminalCode: String, request: UpdateTerminalRequestDto): Response<ApiResponse<PosTerminalDto>> =
        Response.success(ApiResponse(success = false, message = "unused"))
    override suspend fun reassignTerminal(terminalCode: String, request: ReassignTerminalRequestDto): Response<ApiResponse<ReassignTerminalResponseDto>> =
        Response.success(ApiResponse(success = false, message = "unused"))
}

private class FakePolicyTokenStore : TokenStore {
    private var access: String? = null
    private var refresh: String? = null
    private var user: SessionUser? = null

    override fun readAccessToken(): String? = access
    override fun readRefreshToken(): String? = refresh
    override fun saveAccessToken(token: String) { access = token }
    override fun saveTokens(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
    }
    override fun readSessionUser(): SessionUser? = user
    override fun saveSessionUser(user: SessionUser) { this.user = user }
    override fun clearAccessToken() {
        access = null
        refresh = null
        user = null
    }
}

private class FakeLoginAuthApi : AuthApi {
    override suspend fun login(request: LoginRequest): Response<ApiResponse<LoginResponse>> =
        Response.success(
            ApiResponse(
                success = true,
                data = LoginResponse(
                    token = "access-first-login",
                    refreshToken = "refresh-first-login",
                    user = UserDto(
                        id = "owner-1",
                        username = "owner01",
                        name = "Pemilik Toko",
                        role = "OWNER",
                        isActive = true,
                        joinedAt = "2026-12-04T00:00:00Z",
                    ),
                ),
            )
        )
    override suspend fun unlock(request: UnlockRequest): Response<ApiResponse<PinUnlockResponse>> =
        Response.success(ApiResponse(success = true, data = PinUnlockResponse(valid = true, attemptsLeft = 5)))
    override suspend fun resetPinWithPassword(request: ResetPinRequestDto): Response<ApiResponse<Unit>> =
        Response.success(ApiResponse(success = true, data = Unit))
    override suspend fun getMe(): Response<ApiResponse<CurrentUserDto>> =
        Response.success(ApiResponse(success = true, data = CurrentUserDto(username = "owner01", role = "OWNER")))
    override suspend fun changeMyPassword(request: ChangePasswordRequestDto): Response<ApiResponse<Unit>> =
        Response.success(ApiResponse(success = true, data = Unit))
    override suspend fun changeMyPin(request: ChangePinRequestDto): Response<ApiResponse<Unit>> =
        Response.success(ApiResponse(success = true, data = Unit))
}
