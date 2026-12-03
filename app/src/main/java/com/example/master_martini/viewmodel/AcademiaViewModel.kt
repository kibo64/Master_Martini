package com.example.master_martini.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.master_martini.network.RetrofitClient
import com.example.master_martini.network.AcademiaApi
import com.example.master_martini.network.dto.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.Response

data class AcademiaUiState(
    val categorias: List<CategoriaResponse> = emptyList(),
    val recetaDestacada: RecetaResponse? = null,
    val recetas: List<RecetaResponse> = emptyList(),
    val recetaDetalle: RecetaResponse? = null,
    val escalaActual: Double = 1.0,
    val favoritos: List<RecetaResponse> = emptyList(),
    val favoritosIds: Set<Long> = emptySet(),
    val progresos: List<ProgresoResponse> = emptyList(),
    val cotizaciones: List<CotizacionResponse> = emptyList(),
    val certificados: List<CertificadoResponse> = emptyList(),
    val productos: List<ProductoMartiniResponse> = emptyList(),
    val cargandoHome: Boolean = false,
    val cargandoRecetas: Boolean = false,
    val cargandoDetalle: Boolean = false,
    val cargandoFavoritos: Boolean = false,
    val cargandoExtras: Boolean = false,
    val error: String? = null
)

class AcademiaViewModel(
    private val academiaApi: AcademiaApi = RetrofitClient.academiaApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcademiaUiState())
    val uiState: StateFlow<AcademiaUiState> = _uiState.asStateFlow()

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
    fun cargarHome() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(cargandoHome = true, error = null)
            }
            try {
                coroutineScope {
                    val catDeferred = async {
                        runCatching {
                            academiaApi.listarCategorias()
                        }.getOrNull()
                    }

                    val destDeferred = async {
                        runCatching {
                            academiaApi.obtenerDestacada()
                        }.getOrNull()
                    }

                    val catResp = catDeferred.await()
                    val destResp = destDeferred.await()

                    val categorias =
                        if (catResp?.isSuccessful == true &&
                            catResp.body()?.success == true
                        ) {
                            catResp.body()?.data.orEmpty()
                        } else {
                            _uiState.value.categorias
                        }

                    val destacada =
                        if (destResp?.isSuccessful == true &&
                            destResp.body()?.success == true
                        ) {
                            destResp.body()?.data
                        } else {
                            _uiState.value.recetaDestacada
                        }

                    _uiState.update {
                        it.copy(
                            categorias = categorias,
                            recetaDestacada = destacada,
                            cargandoHome = false,
                            error = if (catResp == null && destResp == null)
                                "Sin conexión con Academia."
                            else null
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargandoHome = false, error = "Error al cargar inicio: ${e.localizedMessage ?: "intenta nuevamente"}")
                }
            }
        }
    }

    fun cargarRecetas(categoriaId: Long? = null) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(cargandoRecetas = true, error = null)
            }
            try {
                val response = academiaApi.listarRecetas(categoriaId)
                val body = response.body()

                if (response.isSuccessful && body != null && body.success) {
                    _uiState.update {
                        it.copy(recetas = body.data.orEmpty(), cargandoRecetas = false)
                    }
                } else {
                    _uiState.update {
                        it.copy(cargandoRecetas = false, error = body?.message ?: extraerMensajeError(response, "No se pudieron cargar las recetas."))
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargandoRecetas = false, error = "Error de conexión: ${e.localizedMessage ?: "revisa tu internet"}")
                }
            }
        }
    }

    fun cargarDetalleReceta(
        recetaId: Long,
        escala: Double = 1.0
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    cargandoDetalle = true,
                    escalaActual = escala,
                    error = null
                )
            }

            try {
                val response = academiaApi.obtenerDetalleReceta(
                    recetaId,
                    escala
                )

                val body = response.body()

                if (
                    response.isSuccessful &&
                    body != null &&
                    body.success &&
                    body.data != null
                ) {
                    _uiState.update {
                        it.copy(recetaDetalle = body.data, escalaActual = body.data.factorEscalaAplicado ?: escala, cargandoDetalle = false)
                    }
                } else {
                    _uiState.update {
                        it.copy(cargandoDetalle = false, error = body?.message ?: extraerMensajeError(response, "No se encontró la receta."))
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargandoDetalle = false, error = "Error al cargar receta: ${e.localizedMessage ?: "intenta nuevamente"}")
                }
            }
        }
    }

    fun cargarDatosUsuario() {
        cargarFavoritos()
        cargarProgreso()
        cargarMisCotizaciones()
        cargarMisCertificados()
    }

    fun limpiarDatosUsuario() {
        _uiState.update {
            it.copy(
                favoritos = emptyList(),
                favoritosIds = emptySet(),
                progresos = emptyList(),
                cotizaciones = emptyList(),
                certificados = emptyList()
            )
        }
    }

    fun cargarFavoritos() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(cargandoFavoritos = true)
            }

            try {
                val response = academiaApi.misFavoritos()
                val body = response.body()

                if (response.isSuccessful && body != null && body.success) {
                    val lista = body.data.orEmpty()

                    _uiState.update {
                        it.copy(favoritos = lista, favoritosIds = lista.map { receta -> receta.id }.toSet(), cargandoFavoritos = false)
                    }
                } else {
                    _uiState.update {
                        it.copy(cargandoFavoritos = false)
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(cargandoFavoritos = false)
                }
            }
        }
    }

    fun toggleFavorito(
        recetaId: Long,
        onResultado: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val yaEraFav = _uiState.value.favoritosIds.contains(recetaId)

        val nuevosIdsOptimistas =
            if (yaEraFav) {
                _uiState.value.favoritosIds - recetaId
            } else {
                _uiState.value.favoritosIds + recetaId
            }

        _uiState.update {
            it.copy(favoritosIds = nuevosIdsOptimistas)
        }

        viewModelScope.launch {
            try {
                val response = academiaApi.toggleFavorito(recetaId)
                val body = response.body()

                if (
                    response.isSuccessful &&
                    body != null &&
                    body.success &&
                    body.data != null
                ) {
                    val esFav = body.data.favorito

                    _uiState.update { estado ->
                        val ids =
                            if (esFav) estado.favoritosIds + recetaId
                            else estado.favoritosIds - recetaId

                        val lista =
                            if (!esFav) {
                                estado.favoritos.filterNot {
                                    it.id == recetaId
                                }
                            } else {
                                estado.favoritos
                            }
                        estado.copy(favoritosIds = ids, favoritos = lista)
                    }

                    if (esFav) cargarFavoritos()
                    onResultado(true, if (esFav) "Agregado a favoritos." else "Eliminado de favoritos.")
                } else {
                    _uiState.update {
                        val revert =
                            if (yaEraFav) it.favoritosIds + recetaId
                            else it.favoritosIds - recetaId
                        it.copy(favoritosIds = revert)
                    }

                    onResultado(false, body?.message ?: extraerMensajeError(response, "No se pudo actualizar favoritos."))
                }
            } catch (e: Exception) {
                _uiState.update {
                    val revert =
                        if (yaEraFav) it.favoritosIds + recetaId
                        else it.favoritosIds - recetaId
                    it.copy(favoritosIds = revert)
                }
                onResultado(false, "Error de conexión: ${e.localizedMessage ?: "intenta nuevamente"}")
            }
        }
    }

    fun cargarProgreso() {
        viewModelScope.launch {
            try {
                val response = academiaApi.miProgreso()
                val body = response.body()

                if (response.isSuccessful && body != null && body.success) {
                    _uiState.update {
                        it.copy(progresos = body.data.orEmpty())
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun registrarProgreso(
        recetaId: Long,
        porcentajeVisto: Int = 100,
        marcarCompletada: Boolean = true,
        onResultado: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val response = academiaApi.actualizarProgreso(
                    recetaId = recetaId,
                    request = ProgresoRequest(
                        porcentajeVisto = porcentajeVisto,
                        marcarCompletada = marcarCompletada
                    )
                )

                val body = response.body()
                if (
                    response.isSuccessful &&
                    body != null &&
                    body.success &&
                    body.data != null
                ) {
                    val actualizado = body.data
                    _uiState.update { estado ->
                        val otros = estado.progresos.filterNot {
                            it.recetaId == recetaId
                        }
                        estado.copy(progresos = otros + actualizado)
                    }
                    onResultado(
                        true,
                        if (actualizado.completada)
                            "¡Receta completada!"
                        else
                            "Progreso guardado."
                    )
                } else {
                    onResultado(false, body?.message ?: extraerMensajeError(response, "No se pudo guardar el progreso."))
                }
            } catch (e: Exception) {
                onResultado(false, "Error al guardar progreso: ${e.localizedMessage ?: "intenta nuevamente"}")
            }
        }
    }

    fun cargarMisCotizaciones() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(cargandoExtras = true)
            }
            try {
                val response = academiaApi.misCotizaciones()
                val body = response.body()

                if (response.isSuccessful && body != null && body.success) {
                    _uiState.update {
                        it.copy(cotizaciones = body.data.orEmpty(), cargandoExtras = false)
                    }
                } else {
                    _uiState.update {
                        it.copy(cargandoExtras = false)
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(cargandoExtras = false)
                }
            }
        }
    }
    fun crearCotizacion(
        recetaId: Long,
        telefonoContacto: String,
        rutEmpresa: String?,
        factorEscala: Double,
        comentario: String?,
        onResultado: (Boolean, String) -> Unit
    ) {
        if (telefonoContacto.isBlank()) {
            onResultado(false, "Ingresa un teléfono de contacto.")
            return
        }
        viewModelScope.launch {
            try {
                val response = academiaApi.crearCotizacion(
                    CotizacionRequest(
                        recetaId = recetaId,
                        rutEmpresa = rutEmpresa
                            ?.trim()
                            ?.takeIf { it.isNotBlank() },
                        telefonoContacto = telefonoContacto.trim(),
                        factorEscala = factorEscala,
                        comentario = comentario
                            ?.trim()
                            ?.takeIf { it.isNotBlank() }
                    )
                )
                val body = response.body()

                if (
                    response.isSuccessful &&
                    body != null &&
                    body.success &&
                    body.data != null
                ) {
                    _uiState.update {
                        it.copy(cotizaciones = listOf(body.data) + it.cotizaciones)
                    }

                    onResultado(true, "Cotización enviada correctamente.")
                } else {
                    onResultado(false, body?.message ?: extraerMensajeError(response, "No se pudo enviar la cotización."))
                }
            } catch (e: Exception) {
                onResultado(false, "Error de conexión: ${e.localizedMessage ?: "intenta nuevamente"}")
            }
        }
    }
    fun cargarMisCertificados() {
        viewModelScope.launch {
            try {
                val response = academiaApi.misCertificados()
                val body = response.body()
                if (response.isSuccessful && body != null && body.success) {
                    _uiState.update {
                        it.copy(certificados = body.data.orEmpty())
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun emitirCertificado(
        categoriaId: Long,
        nombreAlumno: String,
        onResultado: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val response = academiaApi.emitirCertificado(
                    CertificadoRequest(
                        categoriaId = categoriaId,
                        nombreAlumno = nombreAlumno.trim()
                    )
                )
                val body = response.body()

                if (
                    response.isSuccessful &&
                    body != null &&
                    body.success &&
                    body.data != null
                ) {
                    _uiState.update {
                        it.copy(certificados = listOf(body.data) + it.certificados)
                    }
                    onResultado(true, "Certificado emitido: ${body.data.codigoVerificacion}")
                } else {
                    onResultado(false, body?.message ?: extraerMensajeError(response, "Aún no cumples los requisitos para este certificado."))
                }
            } catch (e: Exception) {
                onResultado(false, "Error de conexión: ${e.localizedMessage ?: "intenta nuevamente"}")
            }
        }
    }

    fun verificarCertificado(
        codigo: String,
        onResultado: (Boolean, CertificadoResponse?, String) -> Unit
    ) {
        val limpio = codigo.trim()

        if (limpio.isBlank()) {
            onResultado(false, null, "Ingresa un código de verificación.")
            return
        }

        viewModelScope.launch {
            try {
                val response = academiaApi.verificarCertificado(limpio)
                val body = response.body()

                if (
                    response.isSuccessful &&
                    body != null &&
                    body.success &&
                    body.data != null
                ) {
                    onResultado(true, body.data, "Certificado válido.")
                } else {
                    onResultado(false, null, body?.message ?: extraerMensajeError(response, "Certificado no encontrado."))
                }
            } catch (e: Exception) {
                onResultado(false, null, "Error de conexión: ${e.localizedMessage ?: "intenta nuevamente"}"
                )
            }
        }
    }
    fun cargarProductos() {
        viewModelScope.launch {
            try {
                val response = academiaApi.listarProductos()
                val body = response.body()

                if (response.isSuccessful && body != null && body.success) {
                    _uiState.update {
                        it.copy(productos = body.data.orEmpty())
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
}
fun extraerYoutubeId(videoUrl: String?): String {
    if (videoUrl.isNullOrBlank()) return ""

    val url = videoUrl.trim()

    val regex = Regex(
        "(?:youtube\\.com/(?:watch\\?v=|embed/|shorts/)|youtu\\.be/)([A-Za-z0-9_-]{11})"
    )

    return regex.find(url)?.groupValues?.getOrNull(1) ?: url
}
fun formatearDuracion(duracionSeg: Int?): String {
    if (duracionSeg == null || duracionSeg <= 0) return ""

    val min = duracionSeg / 60
    val seg = duracionSeg % 60

    return if (seg == 0) {
        "$min min"
    } else {
        "%d:%02d min".format(min, seg)
    }
}
