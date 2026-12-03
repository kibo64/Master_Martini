package com.example.master_martini.network.dto

data class CategoriaResponse(
    val id: Long,
    val nombre: String,
    val imagenUrl: String?,
    val orden: Int?,
    val activa: Boolean?
)


data class RecetaResponse(
    val id: Long,
    val chefId: Long?,
    val categoriaId: Long,
    val categoriaNombre: String?,
    val titulo: String,
    val descripcion: String?,
    val duracionSeg: Int?,
    val nivel: String?,
    val rendimientoBase: String?,
    val factorEscalaAplicado: Double?,
    val videoUrl: String?,
    val thumbnailUrl: String?,
    val estado: String?,
    val esDestacada: Boolean?,
    val creadoEn: String?,
    val ingredientes: List<IngredienteItemResponse> = emptyList(),
    val pasos: List<PasoItemResponse> = emptyList()
)

data class IngredienteItemResponse(
    val id: Long,
    val productoMartiniId: Long?,
    val productoSku: String?,
    val productoLineaMarca: String?,
    val nombreIngrediente: String,
    val cantidadBase: Double?,
    val cantidadEscalada: Double?,
    val unidad: String?,
    val esEscalable: Boolean?,
    val orden: Int?
)

data class PasoItemResponse(
    val id: Long,
    val numeroPaso: Int,
    val instruccion: String,
    val tiempoEstimadoMin: Int?
)

data class FavoritoToggleResponse(
    val favorito: Boolean
)

data class ProgresoRequest(
    val porcentajeVisto: Int,
    val marcarCompletada: Boolean? = null
)

data class ProgresoResponse(
    val recetaId: Long,
    val recetaTitulo: String?,
    val porcentajeVisto: Int,
    val completada: Boolean,
    val fechaCompletado: String?
)

data class CotizacionRequest(
    val recetaId: Long,
    val rutEmpresa: String?,
    val telefonoContacto: String,
    val factorEscala: Double,
    val comentario: String?
)

data class CotizacionResponse(
    val id: Long,
    val usuarioId: Long,
    val recetaId: Long,
    val recetaTitulo: String?,
    val rutEmpresa: String?,
    val telefonoContacto: String?,
    val factorEscala: Double?,
    val comentario: String?,
    val estado: String?,
    val creadoEn: String?,
    val detalles: List<DetalleItemResponse> = emptyList()
)

data class DetalleItemResponse(
    val productoId: Long?,
    val sku: String?,
    val productoNombre: String?,
    val lineaMarca: String?,
    val cantidadEstimada: Double?,
    val unidad: String?
)

// --- Certificados ---
data class CertificadoRequest(
    val categoriaId: Long,
    val nombreAlumno: String
)

data class CertificadoResponse(
    val id: Long,
    val usuarioId: Long,
    val categoriaId: Long,
    val categoriaNombre: String?,
    val codigoVerificacion: String,
    val nombreAlumno: String,
    val fechaEmision: String?
)

data class ProductoMartiniResponse(
    val id: Long,
    val sku: String,
    val nombre: String,
    val lineaMarca: String?,
    val formatoVenta: String?,
    val fichaTecnicaUrl: String?,
    val activo: Boolean?
)

data class PresignedUploadResponse(
    val fileName: String,
    val uploadUrl: String
)

data class PresignedViewResponse(
    val fileName: String,
    val viewUrl: String
)

data class CrearIngredienteRequest(
    val nombreIngrediente: String,
    val cantidadBase: Double,
    val unidad: String,
    val productoLineaMarca: String? = null,
    val productoSku: String? = null,
    val orden: Int
)

data class CrearPasoRequest(
    val numeroPaso: Int,
    val instruccion: String,
    val tiempoEstimadoMin: Int? = null
)

data class CrearRecetaRequest(
    val titulo: String,
    val descripcion: String?,
    val categoriaId: Long,
    val nivel: String,
    val duracionSeg: Int?,
    val rendimientoBase: String?,
    val videoUrl: String?,
    val thumbnailUrl: String? = null,
    val ingredientes: List<CrearIngredienteRequest>,
    val pasos: List<CrearPasoRequest>
)