package com.example.master_martini.network.dto

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val rutEmpresa: String?,
    val fotoUrl: String?,
    val rol: String
)