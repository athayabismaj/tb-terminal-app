package com.tbterminal.app.ui.auth

import com.tbterminal.app.data.model.AuthenticatedSession
import com.tbterminal.app.data.model.AuthenticatedUser
import com.tbterminal.app.data.model.UserProfile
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
import com.tbterminal.app.data.session.SessionManager
import com.tbterminal.app.data.session.SessionUser
import com.tbterminal.app.data.session.TokenStore
import com.tbterminal.app.navigation.AppAccessPolicy
import com.tbterminal.app.navigation.AppRoute
import com.tbterminal.app.navigation.resolveStartDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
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
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class AuthAdminRoleRejectionTest {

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
    fun `remote repository rejects deprecated admin login without persisting session`() = runBlocking {
        listOf("admin", "ADMIN", " admin ").forEach { role ->
            val store = InMemoryTokenStore()
            val sessionManager = SessionManager(store)
            val repo = RemoteAuthRepository(StubLoginAuthApi(role), sessionManager)

            val result = repo.login("andi.admin", "secret123")

            assertTrue(result is RepositoryResult.Error)
            val err = result as RepositoryResult.Error
            assertEquals("ROLE_DEPRECATED", err.code)
            assertEquals(AppAccessPolicy.DEPRECATED_ADMIN_LOGIN_MESSAGE, err.message)
            assertNull(store.readAccessToken())
            assertNull(store.readRefreshToken())
            assertNull(store.readSessionUser())
            assertFalse(sessionManager.hasAccessToken())
        }
    }

    @Test
    fun `remote repository allows owner and kasir login`() = runBlocking {
        listOf("OWNER", "KASIR").forEach { role ->
            val store = InMemoryTokenStore()
            val sessionManager = SessionManager(store)
            val repo = RemoteAuthRepository(StubLoginAuthApi(role), sessionManager)

            val result = repo.login("user", "secret123")

            assertTrue(result is RepositoryResult.Success)
            assertEquals("access-token", store.readAccessToken())
            assertEquals(role, store.readSessionUser()?.role)
        }
    }

    @Test
    fun `auth viewModel emits exact message when repository returns ROLE_DEPRECATED`() = runTest {
        val repo = FakeAuthRepository {
            RepositoryResult.Error("ROLE_DEPRECATED", AppAccessPolicy.DEPRECATED_ADMIN_LOGIN_MESSAGE)
        }
        val viewModel = AuthViewModel(repo)

        viewModel.login("andi.admin", "secret123")
        advanceUntilIdle()

        val state = viewModel.authState.value
        assertTrue(state is AuthState.Error)
        assertEquals(AppAccessPolicy.DEPRECATED_ADMIN_LOGIN_MESSAGE, (state as AuthState.Error).message)
    }

    @Test
    fun `auth viewModel blocks admin role even if upstream repository returned Success`() = runTest {
        val repo = FakeAuthRepository {
            RepositoryResult.Success(
                AuthenticatedSession(
                    token = "access-token",
                    user = AuthenticatedUser(name = "Andi Admin", role = "admin", userId = "u1"),
                ),
            )
        }
        val viewModel = AuthViewModel(repo)

        viewModel.login("andi.admin", "secret123")
        advanceUntilIdle()

        val state = viewModel.authState.value
        assertTrue(state is AuthState.Error)
        assertEquals(AppAccessPolicy.DEPRECATED_ADMIN_LOGIN_MESSAGE, (state as AuthState.Error).message)
    }

    @Test
    fun `auth viewModel emits Success for owner and kasir`() = runTest {
        listOf("OWNER", "KASIR").forEach { role ->
            val repo = FakeAuthRepository {
                RepositoryResult.Success(
                    AuthenticatedSession(
                        token = "access-token",
                        user = AuthenticatedUser(name = "User $role", role = role, userId = "u1"),
                    ),
                )
            }
            val viewModel = AuthViewModel(repo)

            viewModel.login("user", "secret123")
            advanceUntilIdle()

            val state = viewModel.authState.value
            assertTrue(state is AuthState.Success)
            assertEquals(role, (state as AuthState.Success).role)
        }
    }

    @Test
    fun `resolveStartDestination clears legacy stored admin session and returns Login`() {
        val store = InMemoryTokenStore().apply {
            saveTokens("old-access", "old-refresh")
            saveSessionUser(SessionUser("Legacy Admin", "ADMIN", true, "2026-01-01", null, "u-legacy"))
        }
        val sessionManager = SessionManager(store)

        val destination = sessionManager.resolveStartDestination()

        assertEquals(AppRoute.Login.route, destination)
        assertNull(store.readAccessToken())
        assertNull(store.readSessionUser())
    }

    private class StubLoginAuthApi(private val role: String) : AuthApi {
        override suspend fun login(request: LoginRequest): Response<ApiResponse<LoginResponse>> =
            Response.success(
                ApiResponse(
                    success = true,
                    data = LoginResponse(
                        token = "access-token",
                        refreshToken = "refresh-token",
                        user = UserDto(
                            id = "u-1",
                            username = request.username,
                            name = "Pengguna Test",
                            role = role,
                            isActive = true,
                            joinedAt = "2026-01-01T00:00:00Z",
                        ),
                    ),
                ),
            )

        override suspend fun unlock(request: UnlockRequest): Response<ApiResponse<PinUnlockResponse>> = error("unused")
        override suspend fun resetPinWithPassword(request: ResetPinRequestDto): Response<ApiResponse<Unit>> = error("unused")
        override suspend fun getMe(): Response<ApiResponse<CurrentUserDto>> = error("unused")
        override suspend fun changeMyPassword(request: ChangePasswordRequestDto): Response<ApiResponse<Unit>> = error("unused")
        override suspend fun changeMyPin(request: ChangePinRequestDto): Response<ApiResponse<Unit>> = error("unused")
    }

    private class FakeAuthRepository(
        private val onLogin: () -> RepositoryResult<AuthenticatedSession>,
    ) : AuthRepository {
        override suspend fun login(username: String, password: String): RepositoryResult<AuthenticatedSession> = onLogin()
        override suspend fun unlock(pin: String): RepositoryResult<PinUnlockResult> = error("unused")
        override suspend fun resetPinWithPassword(currentPassword: String, newPin: String): RepositoryResult<Unit> = error("unused")
        override suspend fun getProfile(): RepositoryResult<UserProfile> = error("unused")
        override suspend fun changeMyPassword(oldPassword: String, newPassword: String): RepositoryResult<Unit> = error("unused")
        override suspend fun changeMyPin(oldPin: String, newPin: String): RepositoryResult<Unit> = error("unused")
    }

    private class InMemoryTokenStore : TokenStore {
        private var accessToken: String? = null
        private var refreshToken: String? = null
        private var user: SessionUser? = null

        override fun readAccessToken(): String? = accessToken
        override fun readRefreshToken(): String? = refreshToken
        override fun saveAccessToken(token: String) { accessToken = token }
        override fun saveTokens(accessToken: String, refreshToken: String) {
            this.accessToken = accessToken
            this.refreshToken = refreshToken
        }
        override fun readSessionUser(): SessionUser? = user
        override fun saveSessionUser(user: SessionUser) { this.user = user }
        override fun clearAccessToken() {
            accessToken = null
            refreshToken = null
            user = null
        }
    }
}
