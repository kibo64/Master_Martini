package com.example.master_martini.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.master_martini.data.AppDatabase
import com.example.master_martini.data.UsuarioEntity
import com.example.master_martini.network.RetrofitClient
import com.example.master_martini.network.SessionManager
import com.example.master_martini.network.dto.LoginRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class RegistroUiState(
    val usuarioId: Int? = null,
    val nombre: String = "",
    val correo: String = "",
    val fotoUri: Uri? = null,
    val contrasena: String = "",
    val confirmarContrasena: String = "",
    val errorNombre: Boolean = false,
    val errorCorreo: Boolean = false,
    val mensajeError: String = "",
    val sesionActiva: Boolean = false,
    val recetasCompletadas: List<String> = emptyList()
)

class RegistroViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    private fun crearSalt(): ByteArray =
        ByteArray(16).also { SecureRandom().nextBytes(it) }

    private fun bytesHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun hexBytes(hex: String): ByteArray =
        hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun generarHash(
        contrasena: String,
        salt: ByteArray
    ): String {
        val spec = PBEKeySpec(
            contrasena.toCharArray(),
            salt,
            120_000,
            256
        )

        return try {
            val factory = try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            } catch (e: Exception) {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            }

            factory
                .generateSecret(spec)
                .encoded
                .let(::bytesHex)

        } finally {
            spec.clearPassword()
        }
    }

    private fun correoValido(correo: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(correo).matches() &&
                correo.count { it == '@' } == 1 &&
                correo.endsWith("@gmail.com", ignoreCase = true)
    }

    private fun claveProgreso(usuarioId: Int?): String =
        "completadas_${usuarioId ?: 0}"

    private fun leerProgreso(
        context: Context,
        usuarioId: Int?
    ): List<String> {
        val prefs = context.getSharedPreferences(
            "master_martini_progreso",
            Context.MODE_PRIVATE
        )

        val guardado = prefs.getString(
            claveProgreso(usuarioId),
            ""
        ) ?: ""

        return if (guardado.isBlank()) {
            emptyList()
        } else {
            guardado.split(";;;").filter { it.isNotBlank() }
        }
    }

    private fun guardarProgreso(
        context: Context,
        usuarioId: Int?,
        lista: List<String>
    ) {
        val prefs = context.getSharedPreferences(
            "master_martini_progreso",
            Context.MODE_PRIVATE
        )

        prefs.edit()
            .putString(claveProgreso(usuarioId), lista.joinToString(";;;"))
            .apply()
    }

    fun registrarRecetaCompletada(
        context: Context,
        tituloReceta: String
    ) {
        val usuarioActual = _uiState.value.usuarioId
        val actuales = _uiState.value.recetasCompletadas

        val actualizadas = if (actuales.contains(tituloReceta)) {
            actuales
        } else {
            actuales + tituloReceta
        }

        guardarProgreso(context, usuarioActual, actualizadas)

        _uiState.update {
            it.copy(recetasCompletadas = actualizadas)
        }
    }

    fun cargarDatosLocales(context: Context) {
        val progresoInvitado = leerProgreso(context, null)

        _uiState.update {
            RegistroUiState(
                recetasCompletadas = progresoInvitado
            )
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
                onResultado(false, "Ingresa un correo Gmail válido.")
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
            try {
                val response = RetrofitClient.authApi.register(
                    com.example.master_martini.network.dto.RegisterRequest(
                        nombre = nombre,
                        correo = correo,
                        contrasena = contrasena,
                        telefono = null,
                        rutEmpresa = null,
                        fotoUrl = null
                    )
                )

                val body = response.body()

                if (!response.isSuccessful || body == null || !body.success) {
                    onResultado(
                        false,
                        body?.message ?: "No se pudo crear la cuenta."
                    )
                    return@launch
                }

                val auth = body.data

                if (auth == null) {
                    onResultado(
                        false,
                        "El servidor no devolvió los datos de la cuenta."
                    )
                    return@launch
                }

                // Guardar los tokens JWT
                SessionManager(context.applicationContext).saveTokens(
                    auth.accessToken,
                    auth.refreshToken
                )

                val usuario = auth.usuario
                val usuarioId = usuario.id.toInt()

                val progresoUsuario = leerProgreso(context, usuarioId)

                _uiState.update {
                    it.copy(
                        usuarioId = usuarioId,
                        nombre = usuario.nombre,
                        correo = usuario.correo,
                        fotoUri = usuario.fotoUrl
                            ?.takeIf { url -> url.isNotBlank() }
                            ?.let(Uri::parse),
                        contrasena = "",
                        confirmarContrasena = "",
                        sesionActiva = true,
                        mensajeError = "",
                        recetasCompletadas = progresoUsuario
                    )
                }

                onResultado(true, "Cuenta creada correctamente.")

            } catch (e: Exception) {
                onResultado(
                    false,
                    "Error de conexión con el servidor: ${e.localizedMessage ?: "intenta nuevamente"}"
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
            onResultado(false, "Ingresa un correo Gmail válido.")
            return
        }

        if (contrasena.isBlank()) {
            onResultado(false, "Ingresa tu contraseña.")
            return
        }

        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.login(
                    LoginRequest(
                        correo = correo,
                        contrasena = contrasena
                    )
                )

                val body = response.body()

                if (!response.isSuccessful || body == null || !body.success) {
                    onResultado(
                        false,
                        body?.message
                            ?: "No se pudo iniciar sesión. Verifica tus datos."
                    )
                    return@launch
                }

                val auth = body.data

                if (auth == null) {
                    onResultado(
                        false,
                        "El servidor no devolvió los datos del usuario."
                    )
                    return@launch
                }

                SessionManager(context.applicationContext).saveTokens(
                    auth.accessToken,
                    auth.refreshToken
                )

                val usuario = auth.usuario
                val usuarioId = usuario.id.toInt()

                val progresoUsuario = leerProgreso(context, usuarioId)

                _uiState.update {
                    it.copy(
                        usuarioId = usuarioId,
                        nombre = usuario.nombre,
                        correo = usuario.correo,
                        fotoUri = usuario.fotoUrl
                            ?.takeIf { url -> url.isNotBlank() }
                            ?.let(Uri::parse),
                        contrasena = "",
                        confirmarContrasena = "",
                        sesionActiva = true,
                        mensajeError = "",
                        recetasCompletadas = progresoUsuario
                    )
                }

                onResultado(
                    true,
                    "Sesión iniciada correctamente."
                )

            } catch (e: Exception) {
                onResultado(
                    false,
                    "Error de conexión con el servidor: ${e.localizedMessage ?: "intenta nuevamente"}"
                )
            }
        }
    }

    fun cerrarSesion() {
        _uiState.update {
            RegistroUiState()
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

    fun procesarYGuardarFoto(
        context: Context,
        uri: Uri?
    ) {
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

        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    mensajeError = "No se pudo guardar la foto."
                )
            }
        }
    }
}
