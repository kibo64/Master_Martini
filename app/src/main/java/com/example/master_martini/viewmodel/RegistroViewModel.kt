package com.example.master_martini.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.master_martini.network.AuthApi
import com.example.master_martini.network.RetrofitClient
import com.example.master_martini.network.SessionManager
import com.example.master_martini.network.dto.LoginRequest
import com.example.master_martini.network.dto.RefreshTokenRequest
import com.example.master_martini.network.dto.RegisterRequest
import com.example.master_martini.network.dto.UsuarioResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream

data class RegistroUiState(
    val usuarioId: Long? = null,
    val nombre: String = "",
    val correo: String = "",
    val telefono: String = "",
    val rutEmpresa: String = "",
    val rol: String = "",
    val fotoUri: Uri? = null,
    val contrasena: String = "",
    val confirmarContrasena: String = "",
    val errorNombre: Boolean = false,
    val errorCorreo: Boolean = false,
    val mensajeError: String = "",
    val sesionActiva: Boolean = false,
    val cargando: Boolean = false
)

class RegistroViewModel(
    private val authApi: AuthApi = RetrofitClient.authApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    private fun correoValido(correo: String): Boolean {
        val regex = Regex(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        )

        return regex.matches(correo) &&
                correo.count { it == '@' } == 1
    }

    private fun extraerMensajeError(
        response: Response<*>,
        fallback: String
    ): String {
        return try {
            val raw = response.errorBody()?.string()

            if (!raw.isNullOrBlank()) {
                JSONObject(raw).optString("message").ifBlank { fallback }
            } else {
                fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun aplicarUsuario(usuario: UsuarioResponse) {
        _uiState.update {
            it.copy(
                usuarioId = usuario.id,
                nombre = usuario.nombre,
                correo = usuario.correo,
                telefono = usuario.telefono.orEmpty(),
                rutEmpresa = usuario.rutEmpresa.orEmpty(),
                rol = usuario.rol,
                fotoUri = usuario.fotoUrl
                    ?.takeIf { url -> url.isNotBlank() }
                    ?.let(Uri::parse),
                contrasena = "",
                confirmarContrasena = "",
                sesionActiva = true,
                mensajeError = "",
                cargando = false
            )
        }
    }

    fun restaurarSesion(
        context: Context,
        onSesionRestaurada: (Boolean) -> Unit = {}
    ) {
        val session = SessionManager(context.applicationContext)

        if (!session.isLoggedIn()) {
            _uiState.update { RegistroUiState() }
            onSesionRestaurada(false)
            return
        }

        viewModelScope.launch {
            try {
                val response = authApi.obtenerPerfil()
                val body = response.body()

                if (
                    response.isSuccessful &&
                    body != null &&
                    body.success &&
                    body.data != null
                ) {
                    aplicarUsuario(body.data)
                    onSesionRestaurada(true)
                } else {
                    if (response.code() == 401 || response.code() == 403) {
                        session.clearSession()
                    }

                    _uiState.update { RegistroUiState() }
                    onSesionRestaurada(false)
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(cargando = false) }
                onSesionRestaurada(false)
            }
        }
    }

    fun registrarCuenta(
        context: Context,
        contrasena: String,
        confirmarContrasena: String,
        onResultado: (Boolean, String) -> Unit
    ) {
        val estado = _uiState.value
        val nombre = estado.nombre.trim()
        val correo = estado.correo.trim().lowercase()

        when {
            nombre.isBlank() -> {
                onResultado(false, "Ingresa tu nombre.")
                return
            }

            !correoValido(correo) -> {
                onResultado(false, "Ingresa un correo electrónico válido.")
                return
            }

            contrasena.length < 8 -> {
                onResultado(false, "Usa al menos 8 caracteres en tu contraseña.")
                return
            }

            contrasena != confirmarContrasena -> {
                onResultado(false, "Las contraseñas no coinciden.")
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true) }

            try {
                val response = authApi.register(
                    RegisterRequest(
                        nombre = nombre,
                        correo = correo,
                        contrasena = contrasena,
                        telefono = null,
                        rutEmpresa = null,
                        fotoUrl = null
                    )
                )

                val body = response.body()

                if (
                    !response.isSuccessful ||
                    body == null ||
                    !body.success ||
                    body.data == null
                ) {
                    _uiState.update { it.copy(cargando = false) }

                    onResultado(
                        false,
                        body?.message
                            ?: extraerMensajeError(
                                response,
                                "No se pudo crear la cuenta."
                            )
                    )

                    return@launch
                }

                val auth = body.data

                SessionManager(context.applicationContext).saveTokens(
                    auth.accessToken,
                    auth.refreshToken
                )

                aplicarUsuario(auth.usuario)
                onResultado(true, "Cuenta creada correctamente.")

            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false) }

                onResultado(
                    false,
                    "Error de conexión con el servidor: ${
                        e.localizedMessage ?: "intenta nuevamente"
                    }"
                )
            }
        }
    }

    fun iniciarSesion(
        context: Context,
        correoIngresado: String,
        contrasena: String,
        onResultado: (Boolean, String) -> Unit
    ) {
        val correo = correoIngresado.trim().lowercase()

        if (!correoValido(correo)) {
            onResultado(false, "Ingresa un correo electrónico válido.")
            return
        }

        if (contrasena.isBlank()) {
            onResultado(false, "Ingresa tu contraseña.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true) }

            try {
                val response = authApi.login(
                    LoginRequest(
                        correo = correo,
                        contrasena = contrasena
                    )
                )

                val body = response.body()

                if (
                    !response.isSuccessful ||
                    body == null ||
                    !body.success ||
                    body.data == null
                ) {
                    _uiState.update { it.copy(cargando = false) }

                    onResultado(
                        false,
                        body?.message
                            ?: extraerMensajeError(
                                response,
                                "Credenciales inválidas."
                            )
                    )

                    return@launch
                }

                val auth = body.data

                SessionManager(context.applicationContext).saveTokens(
                    auth.accessToken,
                    auth.refreshToken
                )

                aplicarUsuario(auth.usuario)
                onResultado(true, "Sesión iniciada correctamente.")

            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false) }

                onResultado(
                    false,
                    "Error de conexión con el servidor: ${
                        e.localizedMessage ?: "intenta nuevamente"
                    }"
                )
            }
        }
    }

    fun cerrarSesion(
        context: Context,
        onFinalizado: () -> Unit = {}
    ) {
        val session = SessionManager(context.applicationContext)
        val refreshToken = session.getRefreshToken()

        viewModelScope.launch {
            try {
                if (!refreshToken.isNullOrBlank()) {
                    authApi.logout(RefreshTokenRequest(refreshToken))
                }
            } catch (_: Exception) {
            } finally {
                session.clearSession()
                _uiState.update { RegistroUiState() }
                onFinalizado()
            }
        }
    }

    fun onNombreChange(nuevoNombre: String) {
        _uiState.update {
            it.copy(
                nombre = nuevoNombre,
                errorNombre = false,
                mensajeError = ""
            )
        }
    }

    fun onCorreoChange(nuevoCorreo: String) {
        _uiState.update {
            it.copy(
                correo = nuevoCorreo,
                errorCorreo = false,
                mensajeError = ""
            )
        }
    }

    fun onContrasenaChange(valor: String) {
        _uiState.update {
            it.copy(
                contrasena = valor,
                mensajeError = ""
            )
        }
    }

    fun onConfirmarContrasenaChange(valor: String) {
        _uiState.update {
            it.copy(
                confirmarContrasena = valor,
                mensajeError = ""
            )
        }
    }

    fun procesarYGuardarFoto(context: Context, uri: Uri?) {
        if (uri == null) return

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val archivo = File(
                    context.filesDir,
                    "foto_perfil_master.jpg"
                )

                FileOutputStream(archivo).use { output ->
                    input.copyTo(output)
                }

                _uiState.update {
                    it.copy(fotoUri = Uri.fromFile(archivo))
                }
            }
        } catch (_: Exception) {
            _uiState.update {
                it.copy(mensajeError = "No se pudo guardar la foto.")
            }
        }
    }
}
