package com.example.master_martini.network

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
object RetrofitClient {

    private const val AUTH_BASE_URL = "http://54.208.118.171:8081/"
    private const val ACADEMIA_BASE_URL = "http://54.208.118.171:8082/"

    private lateinit var sessionManager: SessionManager

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    fun initialize(context: Context) {
        if (!::sessionManager.isInitialized) {
            sessionManager = SessionManager(context.applicationContext)
        }
    }



    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .authenticator(TokenAuthenticator(sessionManager))
            .addInterceptor(loggingInterceptor)
            .build()
    }
    val authRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(AUTH_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val academiaRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(ACADEMIA_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApi: AuthApi by lazy {
        authRetrofit.create(AuthApi::class.java)
    }

    val academiaApi: AcademiaApi by lazy {
        academiaRetrofit.create(AcademiaApi::class.java)
    }

}

