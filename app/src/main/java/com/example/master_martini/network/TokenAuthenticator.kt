package com.example.master_martini.network

import com.example.master_martini.network.dto.RefreshTokenRequest
import okhttp3.Authenticator
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

class TokenAuthenticator(
    private val sessionManager: SessionManager
) : Authenticator {

    private val refreshClient by lazy {
        OkHttpClient.Builder().build()
    }

    private val refreshApi by lazy {
        Retrofit.Builder()
            .baseUrl("http://54.208.118.171:8081/")
            .client(refreshClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RefreshApi::class.java)
    }

    override fun authenticate(
        route: Route?,
        response: Response
    ): Request? {

        if (response.request.header("Authorization") == null) {
            return null
        }

        if (responseCount(response) >= 2) {
            return null
        }

        synchronized(this) {

            val currentToken = sessionManager.getAccessToken()
            val refreshToken = sessionManager.getRefreshToken()

            if (refreshToken.isNullOrEmpty()) {
                sessionManager.clearSession()
                return null
            }

            if (!currentToken.isNullOrEmpty() &&
                response.request.header("Authorization") != "Bearer $currentToken"
            ) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            return try {

                val refreshResponse = refreshApi.refresh(
                    RefreshTokenRequest(refreshToken)
                ).execute()

                if (!refreshResponse.isSuccessful) {
                    sessionManager.clearSession()
                    return null
                }

                val body = refreshResponse.body()

                if (body == null || !body.success || body.data == null) {
                    sessionManager.clearSession()
                    return null
                }

                val newAuth = body.data

                sessionManager.saveTokens(
                    newAuth.accessToken,
                    newAuth.refreshToken
                )

                response.request.newBuilder()
                    .header("Authorization", "Bearer ${newAuth.accessToken}")
                    .build()

            } catch (e: IOException) {
                null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse

        while (prior != null) {
            count++
            prior = prior.priorResponse
        }

        return count
    }
}
