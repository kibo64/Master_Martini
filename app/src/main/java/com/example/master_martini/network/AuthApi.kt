package com.example.master_martini.network

import com.example.master_martini.network.dto.AuthResponse
import com.example.master_martini.network.dto.LoginRequest
import com.example.master_martini.network.dto.RegisterRequest
import com.example.master_martini.network.dto.RefreshTokenRequest
import com.example.master_martini.network.dto.UsuarioResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {

    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<ApiResponse<AuthResponse>>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<ApiResponse<AuthResponse>>

    @POST("api/auth/refresh")
    suspend fun refresh(
        @Body request: RefreshTokenRequest
    ): Response<ApiResponse<AuthResponse>>

    @POST("api/auth/logout")
    suspend fun logout(
        @Body request: RefreshTokenRequest
    ): Response<ApiResponse<Void>>

    @GET("api/auth/me")
    suspend fun obtenerPerfil(): Response<ApiResponse<UsuarioResponse>>
}
