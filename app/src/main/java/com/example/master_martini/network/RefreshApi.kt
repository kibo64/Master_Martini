package com.example.master_martini.network

import com.example.master_martini.network.dto.RefreshTokenRequest
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

interface RefreshApi {

    @POST("api/auth/refresh")
    fun refresh(
        @Body request: RefreshTokenRequest
    ): Call<ApiResponse<com.example.master_martini.network.dto.AuthResponse>>
}
