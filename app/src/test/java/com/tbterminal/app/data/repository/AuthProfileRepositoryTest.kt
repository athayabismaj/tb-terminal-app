package com.tbterminal.app.data.repository

import com.tbterminal.app.data.remote.ApiEnvelope
import com.tbterminal.app.data.remote.ApiResponse
import com.tbterminal.app.data.remote.AuthApi
import com.tbterminal.app.data.remote.PaginatedResponse
import com.tbterminal.app.data.remote.RoleResponseDto
import com.tbterminal.app.data.remote.UserApi
import com.tbterminal.app.data.remote.UserCreateRequest
import com.tbterminal.app.data.remote.UserResponseDto
import com.tbterminal.app.data.remote.UserUpdateRequest
import com.tbterminal.app.data.remote.dto.AuthMembershipDto
import com.tbterminal.app.data.remote.dto.AuthTenantDto
import com.tbterminal.app.data.remote.dto.AuthUserDto
import com.tbterminal.app.data.remote.dto.ChangePasswordRequestDto
import com.tbterminal.app.data.remote.dto.ChangePinRequestDto
import com.tbterminal.app.data.remote.dto.MeDataDto
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import com.tbterminal.app.data.session.SessionEvent
import com.tbterminal.app.data.session.SessionManager
import com.tbterminal.app.data.session.SessionUser
import com.tbterminal.app.data.session.TokenStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class AuthProfileRepositoryTest {
    @Test
    fun profileUsesAuthoritativeServerDataAndRefreshesSession() = runBlocking {
        val api = FakeProfileAuthApi()
        val store = ProfileTokenStore().apply {
            saveTokens("access", "refresh")
            saveSessionUser(
                SessionUser(
                    name = "Siti Aminah",
                    role = "kasir",
                    isActive = true,
                    joinedAt = "2026-01-02T10:00:00+07:00",
                    lastLoginAt = null,
                    userId = "user-1"
                )
            )
        }
        val repository = RemoteAuthRepository(api, SessionManager(store))

        val result = repository.getProfile() as RepositoryResult.Success

        assertEquals("siti", result.data.username)
        assertEquals("KASIR", result.data.role)
        assertEquals("Siti Aminah", result.data.name)
        assertEquals("Siti Aminah", store.readSessionUser()?.name)
    }

    @Test
    fun selfCredentialChangesUseDedicatedEndpoints() = runBlocking {
        val api = FakeProfileAuthApi()
        val repository = RemoteAuthRepository(api, SessionManager(ProfileTokenStore()))

        assertTrue(repository.changeMyPassword("old-pass", "new-pass") is RepositoryResult.Success)
        assertEquals(ChangePasswordRequestDto("old-pass", "new-pass"), api.passwordRequest)
        assertTrue(repository.changeMyPin("1234", "5678") is RepositoryResult.Success)
        assertEquals(ChangePinRequestDto("1234", "5678"), api.pinRequest)
    }

    @Test
    fun changeMyPasswordSuccessClearsSessionAndEmitsPasswordChangedWhileFailureKeepsSession() = runTest {
        val store = ProfileTokenStore().apply {
            saveTokens("access-1", "refresh-1")
            saveSessionUser(SessionUser("Siti", "KASIR", true, "2026-01-02", null, "usr-1"))
        }
        val sessionManager = SessionManager(store)
        val failingApi = FakeProfileAuthApi(
            passwordResponse = Response.error(
                400,
                """{"success":false,"code":"INVALID_PASSWORD","message":"Kata sandi saat ini salah"}"""
                    .toResponseBody("application/json".toMediaType())
            )
        )
        val failingRepo = RemoteAuthRepository(failingApi, sessionManager)

        assertTrue(failingRepo.changeMyPassword("wrong-pass", "new-pass-8") is RepositoryResult.Error)
        assertTrue(sessionManager.hasAccessToken())
        assertEquals("access-1", store.readAccessToken())

        val events = mutableListOf<SessionEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            events.add(sessionManager.events.first())
        }
        val successRepo = RemoteAuthRepository(FakeProfileAuthApi(), sessionManager)
        assertTrue(successRepo.changeMyPassword("old-pass", "new-pass-8") is RepositoryResult.Success)
        job.join()

        assertFalse(sessionManager.hasAccessToken())
        assertNull(store.readAccessToken())
        assertNull(store.readRefreshToken())
        assertNull(store.readSessionUser())
        assertEquals(listOf(SessionEvent.PasswordChanged), events)
    }

    @Test
    fun updateProfilePersistsNameUsernameEmailToServerAndSession() = runBlocking {
        val authApi = FakeProfileAuthApi()
        val userApi = FakeProfileUserApi()
        val store = ProfileTokenStore().apply {
            saveTokens("access", "refresh")
            saveSessionUser(
                SessionUser(
                    name = "Pemilik Toko",
                    role = "OWNER",
                    isActive = true,
                    joinedAt = "2026-01-02T10:00:00+07:00",
                    lastLoginAt = null,
                    userId = "usr-owner-1",
                    username = "owner",
                    email = "owner@gmail.com"
                )
            )
        }
        val repository = RemoteAuthRepository(authApi, SessionManager(store), userApiProvider = { userApi })

        val res = repository.updateProfile(
            name = "Haji Ahmad",
            username = "ahmad.owner",
            email = "ahmad@barokah.id"
        ) as RepositoryResult.Success

        assertEquals("usr-owner-1", userApi.updatedUserId)
        assertEquals("Haji Ahmad", userApi.lastUpdateRequest?.name)
        assertEquals("ahmad.owner", userApi.lastUpdateRequest?.username)
        assertEquals("ahmad@barokah.id", userApi.lastUpdateRequest?.email)
        assertEquals("role-owner", userApi.lastUpdateRequest?.roleId)

        assertEquals("Haji Ahmad", res.data.name)
        assertEquals("ahmad.owner", res.data.username)
        assertEquals("ahmad@barokah.id", res.data.email)
        assertEquals("Haji Ahmad", store.readSessionUser()?.name)
        assertEquals("ahmad.owner", store.readSessionUser()?.username)
        assertEquals("ahmad@barokah.id", store.readSessionUser()?.email)
    }
}

private class FakeProfileUserApi : UserApi {
    var updatedUserId: String? = null
    var lastUpdateRequest: UserUpdateRequest? = null

    override suspend fun getUsers(page: Int, limit: Int): Response<ApiResponse<PaginatedResponse<UserResponseDto>>> =
        Response.success(
            ApiResponse(
                success = true,
                data = PaginatedResponse(
                    data = listOf(
                        UserResponseDto(
                            id = "usr-owner-1",
                            roleId = "role-owner",
                            roleName = "OWNER",
                            name = "Pemilik Toko",
                            username = "owner",
                            email = "owner@gmail.com",
                            isActive = true,
                            lastLogin = null,
                            createdAt = "2026-01-02T10:00:00+07:00"
                        )
                    ),
                    total = 1,
                    page = 1,
                    limit = 200,
                    totalPages = 1
                )
            )
        )

    override suspend fun getRoles(): Response<ApiResponse<List<RoleResponseDto>>> = error("not used")
    override suspend fun createUser(request: UserCreateRequest): Response<ApiResponse<UserResponseDto>> = error("not used")
    override suspend fun updateUser(id: String, request: UserUpdateRequest): Response<ApiResponse<UserResponseDto>> {
        updatedUserId = id
        lastUpdateRequest = request
        return Response.success(
            ApiResponse(
                success = true,
                data = UserResponseDto(
                    id = id,
                    roleId = request.roleId,
                    roleName = "OWNER",
                    name = request.name,
                    username = request.username,
                    email = request.email,
                    isActive = request.isActive,
                    lastLogin = null,
                    createdAt = "2026-01-02T10:00:00+07:00"
                )
            )
        )
    }
    override suspend fun deactivateUser(id: String): Response<ApiResponse<Unit>> = error("not used")
}

private class FakeProfileAuthApi(
    private val passwordResponse: Response<ApiEnvelope<JsonElement>> = Response.success(ApiEnvelope(data = JsonObject(emptyMap())))
) : AuthApi {
    var passwordRequest: ChangePasswordRequestDto? = null
    var pinRequest: ChangePinRequestDto? = null

    override suspend fun ownerLogin(request: com.tbterminal.app.data.remote.dto.OwnerLoginRequestDto): Response<ApiEnvelope<com.tbterminal.app.data.remote.dto.AuthDataDto>> = error("not used")
    override suspend fun cashierLogin(request: com.tbterminal.app.data.remote.dto.CashierLoginRequestDto): Response<ApiEnvelope<com.tbterminal.app.data.remote.dto.AuthDataDto>> = error("not used")
    override suspend fun getOwnerTenants(): Response<ApiEnvelope<JsonElement>> = error("not used")
    override suspend fun switchTenant(request: com.tbterminal.app.data.remote.dto.SwitchTenantRequestDto): Response<ApiEnvelope<com.tbterminal.app.data.remote.dto.AuthDataDto>> = error("not used")
    override suspend fun logout(request: com.tbterminal.app.data.remote.dto.LogoutRequestDto): Response<ApiEnvelope<JsonObject>> = error("not used")
    override suspend fun logoutAll(): Response<ApiEnvelope<JsonObject>> = error("not used")
    override suspend fun unlock(request: com.tbterminal.app.data.remote.dto.UnlockRequestDto): Response<ApiEnvelope<com.tbterminal.app.data.remote.dto.UnlockDataDto>> = error("not used")
    override suspend fun resetOwnerPin(request: com.tbterminal.app.data.remote.dto.ResetOwnerPinRequestDto): Response<ApiEnvelope<JsonObject>> = error("not used")
    override suspend fun forgotPassword(request: com.tbterminal.app.data.remote.dto.ForgotPasswordRequestDto): Response<ApiEnvelope<com.tbterminal.app.data.remote.dto.ForgotPasswordDataDto>> = error("not used")
    override suspend fun resetPasswordWithOtp(request: com.tbterminal.app.data.remote.dto.ResetPasswordOtpRequestDto): Response<ApiEnvelope<JsonObject>> = error("not used")
    override suspend fun getSessions(): Response<ApiEnvelope<com.tbterminal.app.data.remote.dto.DeviceSessionListDataDto>> = error("not used")
    override suspend fun revokeSession(familyId: String): Response<ApiEnvelope<JsonObject>> = error("not used")

    override suspend fun getMe(): Response<ApiEnvelope<MeDataDto>> = Response.success(
        ApiEnvelope(data = profileResponse())
    )
    override suspend fun changeMyPassword(request: ChangePasswordRequestDto): Response<ApiEnvelope<JsonElement>> {
        passwordRequest = request
        return passwordResponse
    }
    override suspend fun changeMyPin(request: ChangePinRequestDto): Response<ApiEnvelope<JsonObject>> {
        pinRequest = request
        return Response.success(ApiEnvelope(data = JsonObject(emptyMap())))
    }

    private fun profileResponse() = MeDataDto(
        user = AuthUserDto(id = "user-1", name = "Siti Aminah", isActive = true),
        membership = AuthMembershipDto(id = "m-1", role = "KASIR", username = "siti"),
        tenant = AuthTenantDto(id = "t-1", code = "demo", name = "Demo Store"),
    )
}

private class ProfileTokenStore : TokenStore {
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
