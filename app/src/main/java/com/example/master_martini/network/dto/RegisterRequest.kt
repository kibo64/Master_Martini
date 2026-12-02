package com.example.master_martini.network.dto

data class RegisterRequest(
    val nombre: String,
    val correo: String,
    val contrasena: String,
    val telefono: String? = null,
    val rutEmpresa: String? = null,
    val fotoUrl: String? = null
)