package com.tbterminal.app.data.remote

import com.tbterminal.app.data.remote.dto.AppConfigDataDto
import retrofit2.Response
import retrofit2.http.GET

interface AppConfigApi {
    @GET("/api/v1/app-config")
    suspend fun getAppConfig(): Response<ApiEnvelope<AppConfigDataDto>>
}
