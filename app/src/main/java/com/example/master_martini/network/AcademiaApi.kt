package com.example.master_martini.network

import com.example.master_martini.network.dto.*
import retrofit2.Response
import retrofit2.http.*

interface AcademiaApi {

    // Categorías
    @GET("api/categorias")
    suspend fun listarCategorias(): Response<ApiResponse<List<CategoriaResponse>>>

    // Recetas
    @GET("api/recetas")
    suspend fun listarRecetas(
        @Query("categoriaId") categoriaId: Long? = null
    ): Response<ApiResponse<List<RecetaResponse>>>

    @GET("api/recetas/destacada")
    suspend fun obtenerDestacada(): Response<ApiResponse<RecetaResponse>>

    @GET("api/recetas/{id}")
    suspend fun obtenerDetalleReceta(
        @Path("id") id: Long,
        @Query("escala") escala: Double = 1.0
    ): Response<ApiResponse<RecetaResponse>>

    // Favoritos
    @GET("api/favoritos")
    suspend fun misFavoritos(): Response<ApiResponse<List<RecetaResponse>>>

    @POST("api/favoritos/{recetaId}")
    suspend fun toggleFavorito(
        @Path("recetaId") recetaId: Long
    ): Response<ApiResponse<FavoritoToggleResponse>>

    // Progreso
    @GET("api/progreso")
    suspend fun miProgreso(): Response<ApiResponse<List<ProgresoResponse>>>

    @POST("api/progreso/{recetaId}")
    suspend fun actualizarProgreso(
        @Path("recetaId") recetaId: Long,
        @Body request: ProgresoRequest
    ): Response<ApiResponse<ProgresoResponse>>

    // Cotizaciones
    @POST("api/cotizaciones")
    suspend fun crearCotizacion(
        @Body request: CotizacionRequest
    ): Response<ApiResponse<CotizacionResponse>>

    @GET("api/cotizaciones/mias")
    suspend fun misCotizaciones(): Response<ApiResponse<List<CotizacionResponse>>>

    // Certificados
    @POST("api/certificados")
    suspend fun emitirCertificado(
        @Body request: CertificadoRequest
    ): Response<ApiResponse<CertificadoResponse>>

    @GET("api/certificados/mios")
    suspend fun misCertificados(): Response<ApiResponse<List<CertificadoResponse>>>

    @GET("api/certificados/verificar/{codigo}")
    suspend fun verificarCertificado(
        @Path("codigo") codigo: String
    ): Response<ApiResponse<CertificadoResponse>>

    // Productos
    @GET("api/productos")
    suspend fun listarProductos(): Response<ApiResponse<List<ProductoMartiniResponse>>>

    @GET("api/s3/presigned-url")
    suspend fun obtenerUrlSubida(
        @Query("fileName") fileName: String,
        @Query("contentType") contentType: String = "video/mp4"
    ): Response<ApiResponse<PresignedUploadResponse>>

    @GET("api/s3/view-url")
    suspend fun obtenerUrlLectura(
        @Query("fileName") fileName: String
    ): Response<ApiResponse<PresignedViewResponse>>

    @POST("api/recetas")
    suspend fun crearReceta(
        @Body request: CrearRecetaRequest
    ): Response<ApiResponse<RecetaResponse>>
}