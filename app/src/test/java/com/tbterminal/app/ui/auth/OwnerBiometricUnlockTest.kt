package com.tbterminal.app.ui.auth

import android.os.Build
import com.tbterminal.app.data.auth.DefaultPinUnlockService
import com.tbterminal.app.data.auth.InMemoryOfflinePinVerifierStore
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
import com.tbterminal.app.data.repository.PinUnlockResult
import com.tbterminal.app.data.repository.RemoteAuthRepository
import com.tbterminal.app.data.repository.RepositoryResult
import com.tbterminal.app.data.session.SessionManager
import com.tbterminal.app.data.session.SessionUser
import com.tbterminal.app.data.session.TokenStore
import com.tbterminal.app.data.sync.BackendStatus
import com.tbterminal.app.data.sync.observeAutoSyncTriggers
import java.net.ConnectException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
class OwnerBiometricUnlockTest {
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
    fun resolveBiometricPromptMode_handlesApi30AndPreApi30() {
        assertEquals(
            BiometricPromptMode.STRONG_OR_DEVICE_CREDENTIAL,
            resolveBiometricPromptMode(
                sdkInt = Build.VERSION_CODES.R,
                canAuthenticateStrongOrCredential = true,
                canAuthenticateStrong = false,
                isDeviceSecure = false,
            )
        )
        assertEquals(
            BiometricPromptMode.UNAVAILABLE,
            resolveBiometricPromptMode(
                sdkInt = Build.VERSION_CODES.R,
                canAuthenticateStrongOrCredential = false,
                canAuthenticateStrong = true,
                isDeviceSecure = true,
            )
        )
        assertEquals(
            BiometricPromptMode.STRONG_ONLY,
            resolveBiometricPromptMode(
                sdkInt = Build.VERSION_CODES.Q,
                canAuthenticateStrongOrCredential = false,
                canAuthenticateStrong = true,
                isDeviceSecure = true,
            )
        )
        assertEquals(
            BiometricPromptMode.DEVICE_CREDENTIAL_KEYGUARD,
            resolveBiometricPromptMode(
                sdkInt = Build.VERSION_CODES.P,
                canAuthenticateStrongOrCredential = false,
                canAuthenticateStrong = false,
                isDeviceSecure = true,
            )
        )
        assertEquals(
            BiometricPromptMode.UNAVAILABLE,
            resolveBiometricPromptMode(
                sdkInt = Build.VERSION_CODES.P,
                canAuthenticateStrongOrCredential = false,
                canAuthenticateStrong = false,
                isDeviceSecure = false,
            )
        )
    }

    @Test
    fun ownerBiometricUnlock_clearsPinUnlockTriggersAutoSync_andPinFallbackStillWorks() = runTest(testDispatcher) {
        val sessionManager = buildLockedSessionManager(role = "OWNER")
        val pinUnlockService = DefaultPinUnlockService(
            authApiProvider = { FakeBiometricAuthApi(unlockOk = true) },
            sessionManager = sessionManager,
            deviceIdProvider = { "dev-owner" },
            verifierStore = InMemoryOfflinePinVerifierStore(),
            ioDispatcher = testDispatcher,
            cryptoDispatcher = testDispatcher,
        )
        val repository = RemoteAuthRepository(
            sessionManager = sessionManager,
            authApiProvider = { FakeBiometricAuthApi(unlockOk = true) },
            deviceIdProvider = { "dev-owner" },
            ioDispatcher = testDispatcher,
            pinUnlockService = pinUnlockService,
        )
        val viewModel = AuthViewModel(
            authRepository = repository,
        )

        val syncTriggers = AtomicInteger(0)
        val onlineFlow = MutableStateFlow(true)
        val backendFlow = MutableStateFlow(BackendStatus.CONNECTED)
        val syncJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            observeAutoSyncTriggers(
                onlineFlow = onlineFlow,
                backendStatusFlow = backendFlow,
                pinUnlockRequiredFlow = sessionManager.pinUnlockRequiredFlow,
                logger = {},
            ) {
                syncTriggers.incrementAndGet()
            }
        }
        advanceUntilIdle()
        assertTrue(sessionManager.requiresPinUnlock())
        assertEquals(0, syncTriggers.get())

        viewModel.unlockWithOwnerBiometric(isOwnerRole = true, isBiometricEnabled = true)
        advanceUntilIdle()

        assertEquals(UnlockState.Success, viewModel.unlockState.value)
        assertFalse(sessionManager.requiresPinUnlock())
        assertEquals(1, syncTriggers.get())

        // Re-lock and verify PIN fallback still unlocks normally
        sessionManager.lockForResume()
        viewModel.forceClearUnlockState()
        assertTrue(sessionManager.requiresPinUnlock())
        viewModel.unlock("123456")
        advanceUntilIdle()
        assertEquals(UnlockState.Success, viewModel.unlockState.value)
        assertFalse(sessionManager.requiresPinUnlock())

        syncJob.cancel()
    }

    @Test
    fun cashierBlockedFromBiometricUnlock_inRepositoryAndViewModel() = runTest(testDispatcher) {
        val sessionManager = buildLockedSessionManager(role = "KASIR")
        val pinUnlockService = DefaultPinUnlockService(
            authApiProvider = { FakeBiometricAuthApi(unlockOk = true) },
            sessionManager = sessionManager,
            deviceIdProvider = { "dev-kasir" },
            verifierStore = InMemoryOfflinePinVerifierStore(),
            ioDispatcher = testDispatcher,
            cryptoDispatcher = testDispatcher,
        )
        val repository = RemoteAuthRepository(
            sessionManager = sessionManager,
            authApiProvider = { FakeBiometricAuthApi(unlockOk = true) },
            deviceIdProvider = { "dev-kasir" },
            ioDispatcher = testDispatcher,
            pinUnlockService = pinUnlockService,
        )
        val repoResult = repository.unlockWithOwnerBiometric()
        assertTrue(repoResult is RepositoryResult.Error)
        assertTrue(sessionManager.requiresPinUnlock())

        val viewModel = AuthViewModel(authRepository = repository)
        viewModel.unlockWithOwnerBiometric(isOwnerRole = false, isBiometricEnabled = true)
        advanceUntilIdle()
        assertEquals(UnlockState.Idle, viewModel.unlockState.value)
        assertTrue(sessionManager.requiresPinUnlock())
    }

    @Test
    fun activeLockoutBlocksOwnerBiometricUnlock() = runTest(testDispatcher) {
        val sessionManager = buildLockedSessionManager(role = "OWNER")
        val verifierStore = InMemoryOfflinePinVerifierStore(pbkdf2Iterations = 1_000)
        val elapsedProvider = { 1_000L + testScheduler.currentTime }
        var throwOffline = false
        val api = FakeBiometricAuthApi(unlockOk = true, throwOfflineProvider = { throwOffline })
        val pinUnlockService = DefaultPinUnlockService(
            authApiProvider = { api },
            sessionManager = sessionManager,
            deviceIdProvider = { "dev-owner" },
            verifierStore = verifierStore,
            ioDispatcher = testDispatcher,
            elapsedRealtimeMillis = elapsedProvider,
            bootCountProvider = { 1L },
            cryptoDispatcher = testDispatcher,
        )
        pinUnlockService.recordOnlineVerifiedPin("123456")
        throwOffline = true
        // Trigger deterministic local monotonic PIN lockout (5 wrong attempts offline)
        repeat(5) {
            pinUnlockService.unlock("999999")
        }
        val activeLockout = pinUnlockService.readActiveLockout()
        assertTrue(activeLockout?.isLocked == true)

        val repository = RemoteAuthRepository(
            sessionManager = sessionManager,
            authApiProvider = { api },
            deviceIdProvider = { "dev-owner" },
            ioDispatcher = testDispatcher,
            pinUnlockService = pinUnlockService,
        )
        val repoRes = repository.unlockWithOwnerBiometric()
        assertTrue(repoRes is RepositoryResult.Success && (repoRes.data as? PinUnlockResult.Failed)?.isLocked == true)
        assertTrue(sessionManager.requiresPinUnlock())

        val viewModel = AuthViewModel(
            authRepository = repository,
            elapsedRealtimeMillis = elapsedProvider,
        )
        viewModel.unlockWithOwnerBiometric(isOwnerRole = true, isBiometricEnabled = true)
        runCurrent()
        assertTrue(viewModel.unlockState.value is UnlockState.LockedOut)
        assertTrue(sessionManager.requiresPinUnlock())
        viewModel.forceClearUnlockState()
    }

    private fun buildLockedSessionManager(role: String): SessionManager {
        val store = FakeBiometricTokenStore(role)
        return SessionManager(store).apply { lockForResume() }
    }
}

private class FakeBiometricTokenStore(role: String) : TokenStore {
    private var access: String? = "token-123"
    private var refresh: String? = "refresh-123"
    private var user: SessionUser? = SessionUser(
        name = if (role == "OWNER") "Pemilik Toko" else "Kasir 1",
        role = role,
        isActive = true,
        joinedAt = "2026-01-01T00:00:00Z",
        lastLoginAt = null,
        userId = "uid-$role",
        username = role.lowercase(),
    )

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

private class FakeBiometricAuthApi(
    private val unlockOk: Boolean,
    private val throwOfflineProvider: () -> Boolean = { false },
) : AuthApi {
    override suspend fun login(request: LoginRequest): Response<ApiResponse<LoginResponse>> =
        Response.success(ApiResponse(success = false, message = "unused"))

    override suspend fun unlock(request: UnlockRequest): Response<ApiResponse<PinUnlockResponse>> {
        if (throwOfflineProvider()) {
            throw ConnectException("offline")
        }
        return if (unlockOk) {
            Response.success(
                ApiResponse(
                    success = true,
                    data = PinUnlockResponse(
                        valid = true,
                        attemptsLeft = 5,
                        lockedUntil = null,
                    )
                )
            )
        } else {
            Response.success(
                ApiResponse(
                    success = false,
                    message = "PIN salah",
                    data = PinUnlockResponse(
                        valid = false,
                        attemptsLeft = 0,
                        lockedUntil = "2026-12-04T22:00:00Z",
                    )
                )
            )
        }
    }

    override suspend fun resetPinWithPassword(request: ResetPinRequestDto): Response<ApiResponse<Unit>> =
        Response.success(ApiResponse(success = true, data = Unit))

    override suspend fun getMe(): Response<ApiResponse<CurrentUserDto>> =
        Response.success(ApiResponse(success = false, message = "unused"))

    override suspend fun changeMyPassword(request: ChangePasswordRequestDto): Response<ApiResponse<Unit>> =
        Response.success(ApiResponse(success = true, data = Unit))

    override suspend fun changeMyPin(request: ChangePinRequestDto): Response<ApiResponse<Unit>> =
        Response.success(ApiResponse(success = true, data = Unit))
}
