package com.example.master_martini.viewmodel

import android.content.Context
import android.content.SharedPreferences
import com.example.master_martini.network.ApiResponse
import com.example.master_martini.network.AuthApi
import com.example.master_martini.network.dto.AuthResponse
import com.example.master_martini.network.dto.UsuarioResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelApiTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)
    private val authApi = mockk<AuthApi>()
    private lateinit var viewModel: RegistroViewModel
    private lateinit var context: Context
    private lateinit var preferences: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor

    @Before
    fun preparar() {
        configurarContexto()

        viewModel = RegistroViewModel(authApi)
    }

    private fun configurarContexto() {
        context = mockk(relaxed = true)
        preferences = mockk(relaxed = true)
        editor = mockk(relaxed = true)

        every { context.applicationContext } returns context

        every {
            context.getSharedPreferences(
                "master_martini_session",
                Context.MODE_PRIVATE
            )
        } returns preferences

        every { preferences.edit() } returns editor

        every {
            editor.putString(any(), any())
        } returns editor

        every { editor.apply() } just Runs
    }

    private fun usuarioPrueba() = UsuarioResponse(
        id = 1L,
        nombre = "Nicolas",
        correo = "nico@gmail.com",
        telefono = null,
        rutEmpresa = null,
        fotoUrl = null,
        rol = "ROLE_CLIENTE"
    )

    private fun respuestaAutenticacion() = AuthResponse(
        accessToken = "access-token-prueba",
        refreshToken = "refresh-token-prueba",
        usuario = usuarioPrueba()
    )

    @Test
    fun iniciarSesion_debeIniciarSesionCorrectamente() = runTest {
        coEvery {
            authApi.login(any())
        } returns Response.success(
            ApiResponse(
                success = true,
                message = "Inicio correcto",
                data = respuestaAutenticacion(),
                error = null
            )
        )

        var resultado = false
        var mensaje = ""

        viewModel.iniciarSesion(
            context = context,
            correoIngresado = "NICO@GMAIL.COM",
            contrasena = "12345678"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertTrue(resultado)
        assertEquals("Sesión iniciada correctamente.", mensaje)
        assertTrue(viewModel.uiState.value.sesionActiva)
        assertEquals(1L, viewModel.uiState.value.usuarioId)
        assertEquals("Nicolas", viewModel.uiState.value.nombre)

        coVerify(exactly = 1) {
            authApi.login(
                match { it.correo == "nico@gmail.com" }
            )
        }
    }

    @Test
    fun iniciarSesion_debeRechazarCredencialesIncorrectas() = runTest {
        coEvery {
            authApi.login(any())
        } returns Response.error(
            401,
            """{"message":"Credenciales incorrectas"}"""
                .toResponseBody("application/json".toMediaType())
        )

        var resultado = true
        var mensaje = ""

        viewModel.iniciarSesion(
            context = context,
            correoIngresado = "nico@gmail.com",
            contrasena = "incorrecta"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertFalse(resultado)
        assertEquals("Credenciales inválidas.", mensaje)
        assertFalse(viewModel.uiState.value.sesionActiva)

        coVerify(exactly = 1) {
            authApi.login(any())
        }
    }

    @Test
    fun iniciarSesion_debeManejarErrorDeConexion() = runTest {
        coEvery {
            authApi.login(any())
        } throws java.io.IOException("Servidor no disponible")

        var resultado = true
        var mensaje = ""

        viewModel.iniciarSesion(
            context = context,
            correoIngresado = "nico@gmail.com",
            contrasena = "12345678"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertFalse(resultado)
        assertTrue(mensaje.contains("Error de conexión"))
        assertFalse(viewModel.uiState.value.sesionActiva)

        coVerify(exactly = 1) {
            authApi.login(any())
        }
    }

    @Test
    fun registrarCuenta_debeRegistrarUsuarioCorrectamente() = runTest {
        coEvery {
            authApi.register(any())
        } returns Response.success(
            ApiResponse(
                success = true,
                message = "Registro correcto",
                data = respuestaAutenticacion(),
                error = null
            )
        )

        viewModel.onNombreChange("Nicolas")
        viewModel.onCorreoChange("NICO@GMAIL.COM")

        var resultado = false
        var mensaje = ""

        viewModel.registrarCuenta(
            context = context,
            contrasena = "12345678",
            confirmarContrasena = "12345678"
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertTrue(resultado)
        assertEquals("Cuenta creada correctamente.", mensaje)
        assertTrue(viewModel.uiState.value.sesionActiva)
        assertEquals("Nicolas", viewModel.uiState.value.nombre)

        coVerify(exactly = 1) {
            authApi.register(
                match {
                    it.nombre == "Nicolas" &&
                            it.correo == "nico@gmail.com"
                }
            )
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val testDispatcher: TestDispatcher
) : org.junit.rules.TestWatcher() {

    override fun starting(description: org.junit.runner.Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: org.junit.runner.Description) {
        Dispatchers.resetMain()
    }
}
