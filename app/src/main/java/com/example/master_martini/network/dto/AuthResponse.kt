package com.example.master_martini.network.dto

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val usuario: UsuarioResponse
)