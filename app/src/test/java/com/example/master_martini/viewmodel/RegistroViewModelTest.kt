package com.example.master_martini.viewmodel

import com.example.master_martini.network.AuthApi
import io.mockk.mockk
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RegistroViewModelTest {

    private fun crearViewModel(): RegistroViewModel {
        val authApi = mockk<AuthApi>(relaxed = true)
        return RegistroViewModel(authApi)
    }

    private fun contextoPrueba(): Context = mockk(relaxed = true)
    @Test
    fun onNombreChange_debeActualizarNombre() {
        val viewModel = crearViewModel()

        viewModel.onNombreChange("Nicolas")

        assertEquals("Nicolas", viewModel.uiState.value.nombre)
    }

    @Test
    fun onCorreoChange_debeActualizarCorreo() {
        val viewModel = crearViewModel()

        viewModel.onCorreoChange("correo@gmail.com")

        assertEquals("correo@gmail.com", viewModel.uiState.value.correo)
    }

    @Test
    fun registrarCuenta_debeRechazarNombreVacio() {
        val viewModel = crearViewModel()
        var resultado = true
        var mensaje = ""

        viewModel.registrarCuenta(
            context = contextoPrueba(),
            contrasena = "12345678",
            confirmarContrasena = "12345678"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        assertFalse(resultado)
        assertEquals("Ingresa tu nombre.", mensaje)
    }

    @Test
    fun registrarCuenta_debeRechazarCorreoInvalido() {
        val viewModel = crearViewModel()
        viewModel.onNombreChange("Nicolas")
        viewModel.onCorreoChange("correo-invalido")

        var resultado = true
        var mensaje = ""

        viewModel.registrarCuenta(
            context = contextoPrueba(),
            contrasena = "12345678",
            confirmarContrasena = "12345678"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        assertFalse(resultado)
        assertEquals("Ingresa un correo electrónico válido.", mensaje)
    }

    @Test
    fun registrarCuenta_debeRechazarContrasenaCorta() {
        val viewModel = crearViewModel()
        viewModel.onNombreChange("Nicolas")
        viewModel.onCorreoChange("nico@gmail.com")

        var resultado = true
        var mensaje = ""

        viewModel.registrarCuenta(
            context = contextoPrueba(),
            contrasena = "123",
            confirmarContrasena = "123"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        assertFalse(resultado)
        assertEquals(
            "Usa al menos 8 caracteres en tu contraseña.",
            mensaje
        )
    }

    @Test
    fun registrarCuenta_debeRechazarContrasenasDiferentes() {
        val viewModel = crearViewModel()
        viewModel.onNombreChange("Nicolas")
        viewModel.onCorreoChange("nico@gmail.com")

        var resultado = true
        var mensaje = ""

        viewModel.registrarCuenta(
            context = contextoPrueba(),
            contrasena = "12345678",
            confirmarContrasena = "87654321"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        assertFalse(resultado)
        assertEquals("Las contraseñas no coinciden.", mensaje)
    }

    @Test
    fun iniciarSesion_debeRechazarCorreoInvalido() {
        val viewModel = crearViewModel()
        var resultado = true
        var mensaje = ""

        viewModel.iniciarSesion(
            context = contextoPrueba(),
            correoIngresado = "correo-invalido",
            contrasena = "12345678"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        assertFalse(resultado)
        assertEquals("Ingresa un correo electrónico válido.", mensaje)
    }

    @Test
    fun iniciarSesion_debeRechazarContrasenaVacia() {
        val viewModel = crearViewModel()
        var resultado = true
        var mensaje = ""

        viewModel.iniciarSesion(
            context = contextoPrueba(),
            correoIngresado = "nico@gmail.com",
            contrasena = ""
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        assertFalse(resultado)
        assertEquals("Ingresa tu contraseña.", mensaje)
    }
}
