package com.tbterminal.app.data.remote

import com.tbterminal.app.data.remote.dto.ReadinessDataDto
import retrofit2.Response
import retrofit2.http.GET

interface HealthApi {
    @GET("/api/v1/readiness")
    suspend fun getReadiness(): Response<ApiEnvelope<ReadinessDataDto>>
}
