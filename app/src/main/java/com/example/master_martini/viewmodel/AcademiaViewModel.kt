package com.example.master_martini.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.master_martini.network.AcademiaApi
import com.example.master_martini.network.RetrofitClient
import com.example.master_martini.network.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okio.BufferedSink
import okio.source
import org.json.JSONObject
import retrofit2.Response
import java.io.File
import java.util.concurrent.TimeUnit

data class AcademiaUiState(
    val categorias: List<CategoriaResponse> = emptyList(),
    val recetaDestacada: RecetaResponse? = null,
    val recetas: List<RecetaResponse> = emptyList(),
    val recetaDetalle: RecetaResponse? = null,
    val videoUrlResuelta: String? = null,
    val cargandoVideoUrl: Boolean = false,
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
    val subiendoReceta: Boolean = false,
    val estadoSubida: String? = null,
    val error: String? = null
)

class AcademiaViewModel(
    private val academiaApi: AcademiaApi = RetrofitClient.academiaApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcademiaUiState())
    val uiState: StateFlow<AcademiaUiState> = _uiState.asStateFlow()


    private val s3HttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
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

    private fun esUrlDirecta(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val limpia = url.trim()
        return limpia.startsWith("http://", ignoreCase = true) ||
                limpia.startsWith("https://", ignoreCase = true)
    }

    private suspend fun resolverUrlVideoInterna(rawUrl: String?): String? {
        val limpia = rawUrl?.trim()
        if (limpia.isNullOrBlank()) return null
        if (esUrlDirecta(limpia)) return limpia

        return runCatching {
            val resp = academiaApi.obtenerUrlLectura(limpia)
            val body = resp.body()
            if (resp.isSuccessful && body != null && body.success) {
                body.data?.viewUrl
            } else {
                null
            }
        }.getOrNull()
    }

    fun cargarHome() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(cargandoHome = true, error = null)
            }
            try {
                coroutineScope {
                    val catDeferred = async {
                        runCatching { academiaApi.listarCategorias() }.getOrNull()
                    }
                    val destDeferred = async {
                        runCatching { academiaApi.obtenerDestacada() }.getOrNull()
                    }

                    val catResp = catDeferred.await()
                    val destResp = destDeferred.await()

                    val categorias =
                        if (catResp?.isSuccessful == true && catResp.body()?.success == true) {
                            catResp.body()?.data.orEmpty()
                        } else {
                            _uiState.value.categorias
                        }

                    val destacada =
                        if (destResp?.isSuccessful == true && destResp.body()?.success == true) {
                            destResp.body()?.data
                        } else {
                            _uiState.value.recetaDestacada
                        }

                    _uiState.update {
                        it.copy(
                            categorias = categorias,
                            recetaDestacada = destacada,
                            cargandoHome = false,
                            error = if (catResp == null && destResp == null) {
                                "Sin conexión con Academia."
                            } else null
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargandoHome = false,
                        error = "Error al cargar inicio: ${e.localizedMessage ?: "intenta nuevamente"}"
                    )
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
                        it.copy(
                            cargandoRecetas = false,
                            error = body?.message ?: extraerMensajeError(
                                response,
                                "No se pudieron cargar las recetas."
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargandoRecetas = false,
                        error = "Error de conexión: ${e.localizedMessage ?: "revisa tu internet"}"
                    )
                }
            }
        }
    }

    fun cargarDetalleReceta(
        recetaId: Long,
        escala: Double = 1.0
    ) {
        viewModelScope.launch {
            val mismaReceta = _uiState.value.recetaDetalle?.id == recetaId

            _uiState.update {
                it.copy(
                    cargandoDetalle = true,
                    escalaActual = escala,
                    videoUrlResuelta = if (mismaReceta) it.videoUrlResuelta else null,
                    cargandoVideoUrl = if (mismaReceta && !it.videoUrlResuelta.isNullOrBlank()) false else it.cargandoVideoUrl,
                    error = null
                )
            }

            try {
                val response = academiaApi.obtenerDetalleReceta(recetaId, escala)
                val body = response.body()

                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    val receta = body.data
                    val rawVideo = receta.videoUrl?.trim()
                    val yaResueltaParaMisma = mismaReceta &&
                            !_uiState.value.videoUrlResuelta.isNullOrBlank() &&
                            _uiState.value.recetaDetalle?.videoUrl?.trim() == rawVideo
                    val directa = esUrlDirecta(rawVideo)
                    val requiereFirmar = !yaResueltaParaMisma && !directa && !rawVideo.isNullOrBlank()

                    _uiState.update {
                        it.copy(
                            recetaDetalle = receta,
                            escalaActual = receta.factorEscalaAplicado ?: escala,
                            cargandoDetalle = false,
                            videoUrlResuelta = when {
                                yaResueltaParaMisma -> it.videoUrlResuelta
                                directa -> rawVideo
                                else -> null
                            },
                            cargandoVideoUrl = requiereFirmar
                        )
                    }

                    if (requiereFirmar) {
                        val urlFirmada = resolverUrlVideoInterna(rawVideo)
                        _uiState.update {
                            if (it.recetaDetalle?.id == recetaId) {
                                it.copy(
                                    videoUrlResuelta = urlFirmada,
                                    cargandoVideoUrl = false
                                )
                            } else {
                                it.copy(cargandoVideoUrl = false)
                            }
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            cargandoDetalle = false,
                            cargandoVideoUrl = false,
                            error = body?.message ?: extraerMensajeError(
                                response,
                                "No se encontró la receta."
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargandoDetalle = false,
                        cargandoVideoUrl = false,
                        error = "Error al cargar receta: ${e.localizedMessage ?: "intenta nuevamente"}"
                    )
                }
            }
        }
    }

    fun obtenerUrlLecturaVideo(
        fileName: String,
        onResultado: (Boolean, String?, String) -> Unit
    ) {
        viewModelScope.launch {
            if (esUrlDirecta(fileName)) {
                onResultado(true, fileName.trim(), "OK")
                return@launch
            }
            try {
                val response = academiaApi.obtenerUrlLectura(fileName.trim())
                val body = response.body()
                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    onResultado(true, body.data.viewUrl, "URL obtenida.")
                } else {
                    onResultado(
                        false,
                        null,
                        body?.message ?: extraerMensajeError(response, "No se pudo obtener el video.")
                    )
                }
            } catch (e: Exception) {
                onResultado(false, null, "Error de conexión: ${e.localizedMessage ?: "intenta nuevamente"}")
            }
        }
    }

    fun subirVideoYCrearReceta(
        rolUsuario: String?,
        context: Context,
        videoUri: Uri?,
        videoNombreArchivo: String?,
        videoContentType: String?,
        requestBase: CrearRecetaRequest,
        onResultado: (Boolean, RecetaResponse?, String) -> Unit
    ) {
        if (!rolUsuario.equals("chef", ignoreCase = true)) {
            onResultado(false, null, "Solo los usuarios con rol Chef pueden crear talleres.")
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    subiendoReceta = true,
                    estadoSubida = if (videoUri != null) "Preparando subida de video..." else "Publicando receta..."
                )
            }

            try {
                var videoKeyParaGuardar: String? = requestBase.videoUrl?.trim()?.takeIf { it.isNotBlank() }

                if (videoUri != null) {
                    val mime = videoContentType?.takeIf { it.isNotBlank() }
                        ?: context.contentResolver.getType(videoUri)
                        ?: "video/mp4"
                    val nombreLimpio = sanitizarNombreArchivo(
                        videoNombreArchivo ?: obtenerNombreArchivo(context, videoUri) ?: "video_receta.mp4"
                    )

                    _uiState.update { it.copy(estadoSubida = "Solicitando enlace seguro S3...") }
                    val presignedResp = academiaApi.obtenerUrlSubida(
                        fileName = nombreLimpio,
                        contentType = mime
                    )
                    val presignedBody = presignedResp.body()

                    if (!presignedResp.isSuccessful || presignedBody == null || !presignedBody.success || presignedBody.data == null) {
                        val msg = presignedBody?.message ?: extraerMensajeError(
                            presignedResp,
                            "No se pudo obtener la URL de subida a S3."
                        )
                        _uiState.update { it.copy(subiendoReceta = false, estadoSubida = null) }
                        onResultado(false, null, msg)
                        return@launch
                    }

                    val uploadData = presignedBody.data
                    _uiState.update { it.copy(estadoSubida = "Subiendo video a S3...") }

                    val subidoOk = subirArchivoAS3(
                        context = context,
                        uri = videoUri,
                        uploadUrl = uploadData.uploadUrl,
                        contentType = mime
                    )

                    if (!subidoOk) {
                        _uiState.update { it.copy(subiendoReceta = false, estadoSubida = null) }
                        onResultado(false, null, "Falló la subida del video a S3. Intenta nuevamente.")
                        return@launch
                    }

                    videoKeyParaGuardar = uploadData.fileName
                }

                _uiState.update { it.copy(estadoSubida = "Guardando receta en Academia...") }

                val requestFinal = requestBase.copy(videoUrl = videoKeyParaGuardar)
                val response = academiaApi.crearReceta(requestFinal)
                val body = response.body()

                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    val nuevaReceta = body.data
                    _uiState.update { estado ->
                        val sinDuplicado = estado.recetas.filterNot { it.id == nuevaReceta.id }
                        estado.copy(
                            recetas = listOf(nuevaReceta) + sinDuplicado,
                            subiendoReceta = false,
                            estadoSubida = null
                        )
                    }
                    onResultado(true, nuevaReceta, "Receta publicada correctamente.")
                } else {
                    val msg = body?.message ?: extraerMensajeError(
                        response,
                        "No se pudo guardar la receta."
                    )
                    _uiState.update { it.copy(subiendoReceta = false, estadoSubida = null) }
                    onResultado(false, null, msg)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(subiendoReceta = false, estadoSubida = null) }
                onResultado(
                    false,
                    null,
                    "Error al publicar receta: ${e.localizedMessage ?: "intenta nuevamente"}"
                )
            }
        }
    }

    private suspend fun subirArchivoAS3(
        context: Context,
        uri: Uri,
        uploadUrl: String,
        contentType: String
    ): Boolean = withContext(Dispatchers.IO) {
        var tempFile: File? = null
        try {
            val contentResolver = context.contentResolver
            val mediaType = contentType.toMediaType()
            val fileSize = obtenerTamanoArchivo(context, uri)

            val requestBody: RequestBody = if (fileSize > 0L) {
                object : RequestBody() {
                    override fun contentType() = mediaType
                    override fun contentLength(): Long = fileSize
                    override fun writeTo(sink: BufferedSink) {
                        contentResolver.openInputStream(uri)?.use { input ->
                            sink.writeAll(input.source())
                        } ?: throw IllegalStateException("No se pudo leer el archivo de video.")
                    }
                }
            } else {

                val cacheFile = File.createTempFile("upload_s3_", ".tmp", context.cacheDir)
                tempFile = cacheFile
                contentResolver.openInputStream(uri)?.use { input ->
                    cacheFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext false
                cacheFile.asRequestBody(mediaType)
            }

            val request = Request.Builder()
                .url(uploadUrl)
                .put(requestBody)
                .header("Content-Type", contentType)
                .build()

            s3HttpClient.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        } catch (_: Exception) {
            false
        } finally {
            tempFile?.delete()
        }
    }

    private fun obtenerNombreArchivo(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun obtenerTamanoArchivo(context: Context, uri: Uri): Long {
        return try {
            val porQuery = context.contentResolver
                .query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
                    } else -1L
                } ?: -1L

            if (porQuery > 0L) {
                porQuery
            } else {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            }
        } catch (_: Exception) {
            -1L
        }
    }

    private fun sanitizarNombreArchivo(nombre: String): String {
        val limpio = nombre.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (limpio.isBlank()) "receta_${System.currentTimeMillis()}.mp4" else limpio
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
                        it.copy(
                            favoritos = lista,
                            favoritosIds = lista.map { receta -> receta.id }.toSet(),
                            cargandoFavoritos = false
                        )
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

                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    val esFav = body.data.favorito

                    _uiState.update { estado ->
                        val ids =
                            if (esFav) estado.favoritosIds + recetaId
                            else estado.favoritosIds - recetaId

                        val lista =
                            if (!esFav) {
                                estado.favoritos.filterNot { it.id == recetaId }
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

                    onResultado(
                        false,
                        body?.message ?: extraerMensajeError(response, "No se pudo actualizar favoritos.")
                    )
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
                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    val actualizado = body.data
                    _uiState.update { estado ->
                        val otros = estado.progresos.filterNot { it.recetaId == recetaId }
                        estado.copy(progresos = otros + actualizado)
                    }
                    onResultado(
                        true,
                        if (actualizado.completada) "¡Receta completada!" else "Progreso guardado."
                    )
                } else {
                    onResultado(
                        false,
                        body?.message ?: extraerMensajeError(response, "No se pudo guardar el progreso.")
                    )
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
                        rutEmpresa = rutEmpresa?.trim()?.takeIf { it.isNotBlank() },
                        telefonoContacto = telefonoContacto.trim(),
                        factorEscala = factorEscala,
                        comentario = comentario?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
                val body = response.body()

                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    _uiState.update {
                        it.copy(cotizaciones = listOf(body.data) + it.cotizaciones)
                    }

                    onResultado(true, "Cotización enviada correctamente.")
                } else {
                    onResultado(
                        false,
                        body?.message ?: extraerMensajeError(response, "No se pudo enviar la cotización.")
                    )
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

                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    _uiState.update {
                        it.copy(certificados = listOf(body.data) + it.certificados)
                    }
                    onResultado(true, "Certificado emitido: ${body.data.codigoVerificacion}")
                } else {
                    onResultado(
                        false,
                        body?.message ?: extraerMensajeError(
                            response,
                            "Aún no cumples los requisitos para este certificado."
                        )
                    )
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

                if (response.isSuccessful && body != null && body.success && body.data != null) {
                    onResultado(true, body.data, "Certificado válido.")
                } else {
                    onResultado(
                        false,
                        null,
                        body?.message ?: extraerMensajeError(response, "Certificado no encontrado.")
                    )
                }
            } catch (e: Exception) {
                onResultado(false, null, "Error de conexión: ${e.localizedMessage ?: "intenta nuevamente"}")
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