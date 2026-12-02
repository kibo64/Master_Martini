package com.example.master_martini.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CertificadoLocal(
    val id: String,
    val categoriaNombre: String,
    val nombreAlumno: String,
    val codigoVerificacion: String,
    val fechaEmision: String
)

data class CotizacionLocal(
    val id: String,
    val recetaTitulo: String,
    val factorEscala: Double,
    val telefonoContacto: String,
    val rutEmpresa: String,
    val comentario: String,
    val cantidadInsumos: Int,
    val fecha: String,
    val estado: String = "PENDIENTE",
    val solicitanteNombre: String = "",
    val solicitanteCorreo: String = "",
    val solicitanteUserKey: String = "",
    val montoEstimado: String = "",
    val respuestaAdmin: String = "",
    val fechaRespuesta: String = ""
)

object ProgresoLocalMartini {
    private const val PREFS_NAME = "martini_progreso_local"
    private const val KEY_COMPLETADAS = "recetas_completadas_ids"
    private const val KEY_CERTIFICADOS = "certificados_locales"
    private const val KEY_COTIZACIONES = "cotizaciones_locales"
    private const val KEY_COTIZACIONES_GLOBALES = "cotizaciones_globales_admin"
    private val _cotizacionesGlobales = MutableStateFlow<List<CotizacionLocal>>(emptyList())
    val cotizacionesGlobales: StateFlow<List<CotizacionLocal>> = _cotizacionesGlobales.asStateFlow()

    private var usuarioActualKey: String? = null

    private val _completadasLocales = MutableStateFlow<Set<Long>>(emptySet())
    val completadasLocales: StateFlow<Set<Long>> = _completadasLocales.asStateFlow()

    private val _certificadosLocales = MutableStateFlow<List<CertificadoLocal>>(emptyList())
    val certificadosLocales: StateFlow<List<CertificadoLocal>> = _certificadosLocales.asStateFlow()

    private val _cotizacionesLocales = MutableStateFlow<List<CotizacionLocal>>(emptyList())
    val cotizacionesLocales: StateFlow<List<CotizacionLocal>> = _cotizacionesLocales.asStateFlow()

    private fun keyConUsuario(base: String, userKey: String) = "${base}_$userKey"

    fun cambiarUsuario(context: Context, usuarioKey: String?) {
        val limpio = usuarioKey?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (limpio == null) {
            limpiarSesion()
            return
        }
        if (limpio == usuarioActualKey) return
        usuarioActualKey = limpio
        cargarParaUsuario(context, limpio)
        cargarCotizacionesGlobales(context)
    }

    fun limpiarSesion() {
        usuarioActualKey = null
        _completadasLocales.value = emptySet()
        _certificadosLocales.value = emptyList()
        _cotizacionesLocales.value = emptyList()
    }

    fun cargar(context: Context) {
        val key = usuarioActualKey ?: return
        cargarParaUsuario(context, key)
    }

    private fun cargarParaUsuario(context: Context, userKey: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val ids = prefs.getStringSet(keyConUsuario(KEY_COMPLETADAS, userKey), emptySet())
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()
        _completadasLocales.value = ids

        val rawCerts = prefs.getStringSet(keyConUsuario(KEY_CERTIFICADOS, userKey), emptySet()).orEmpty()
        val certs = rawCerts.mapNotNull { linea ->
            val partes = linea.split("|")
            if (partes.size >= 5) {
                CertificadoLocal(
                    id = partes[0],
                    categoriaNombre = partes[1],
                    nombreAlumno = partes[2],
                    codigoVerificacion = partes[3],
                    fechaEmision = partes[4]
                )
            } else null
        }.sortedByDescending { it.fechaEmision }
        _certificadosLocales.value = certs

        val rawCots = prefs.getStringSet(keyConUsuario(KEY_COTIZACIONES, userKey), emptySet()).orEmpty()
        val cots = rawCots.mapNotNull { linea ->
            val partes = linea.split("|")
            if (partes.size >= 9) {
                CotizacionLocal(
                    id = partes[0],
                    recetaTitulo = partes[1],
                    factorEscala = partes[2].toDoubleOrNull() ?: 1.0,
                    telefonoContacto = partes[3],
                    rutEmpresa = partes[4],
                    comentario = partes[5],
                    cantidadInsumos = partes[6].toIntOrNull() ?: 0,
                    fecha = partes[7],
                    estado = partes[8]
                )
            } else null
        }.sortedByDescending { it.fecha }
        _cotizacionesLocales.value = cots
    }

    fun marcarCompletada(context: Context, recetaLocalId: Long) {
        val userKey = usuarioActualKey ?: return
        val nuevoSet = _completadasLocales.value + recetaLocalId
        _completadasLocales.value = nuevoSet
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(keyConUsuario(KEY_COMPLETADAS, userKey), nuevoSet.map { it.toString() }.toSet())
            .apply()
    }

    fun emitirCertificadoLocal(
        context: Context,
        categoriaNombre: String,
        nombreAlumno: String
    ): CertificadoLocal {
        val userKey = usuarioActualKey ?: "invitado"
        val existente = _certificadosLocales.value.find {
            it.categoriaNombre.equals(categoriaNombre, ignoreCase = true)
        }
        if (existente != null) return existente

        val fecha = SimpleDateFormat("dd/MM/yyyy", Locale("es", "CL")).format(Date())
        val sufijo = UUID.randomUUID().toString().take(6).uppercase()
        val nuevo = CertificadoLocal(
            id = "local_$sufijo",
            categoriaNombre = categoriaNombre,
            nombreAlumno = nombreAlumno.trim(),
            codigoVerificacion = "MM-2026-$sufijo",
            fechaEmision = fecha
        )

        val listaActualizada = listOf(nuevo) + _certificadosLocales.value
        _certificadosLocales.value = listaActualizada

        val serializados = listaActualizada.map { c ->
            listOf(
                c.id,
                c.categoriaNombre.replace("|", " "),
                c.nombreAlumno.replace("|", " "),
                c.codigoVerificacion,
                c.fechaEmision
            ).joinToString("|")
        }.toSet()

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(keyConUsuario(KEY_CERTIFICADOS, userKey), serializados)
            .apply()

        return nuevo
    }

    private fun serializarCotizaciones(lista: List<CotizacionLocal>): Set<String> {
        val limpiar: (String) -> String = { it.replace("|", " ").replace("\n", " ") }
        return lista.map { c ->
            listOf(
                c.id,
                limpiar(c.recetaTitulo),
                c.factorEscala.toString(),
                limpiar(c.telefonoContacto),
                limpiar(c.rutEmpresa),
                limpiar(c.comentario),
                c.cantidadInsumos.toString(),
                limpiar(c.fecha),
                limpiar(c.estado),
                limpiar(c.solicitanteNombre),
                limpiar(c.solicitanteCorreo),
                limpiar(c.solicitanteUserKey),
                limpiar(c.montoEstimado),
                limpiar(c.respuestaAdmin),
                limpiar(c.fechaRespuesta)
            ).joinToString("|")
        }.toSet()
    }

    private fun deserializarCotizaciones(rawSet: Set<String>): List<CotizacionLocal> {
        return rawSet.mapNotNull { linea ->
            val partes = linea.split("|")
            if (partes.size >= 9) {
                CotizacionLocal(
                    id = partes[0],
                    recetaTitulo = partes[1],
                    factorEscala = partes[2].toDoubleOrNull() ?: 1.0,
                    telefonoContacto = partes[3],
                    rutEmpresa = partes[4],
                    comentario = partes[5],
                    cantidadInsumos = partes[6].toIntOrNull() ?: 0,
                    fecha = partes[7],
                    estado = partes[8],
                    solicitanteNombre = partes.getOrElse(9) { "" },
                    solicitanteCorreo = partes.getOrElse(10) { "" },
                    solicitanteUserKey = partes.getOrElse(11) { "" },
                    montoEstimado = partes.getOrElse(12) { "" },
                    respuestaAdmin = partes.getOrElse(13) { "" },
                    fechaRespuesta = partes.getOrElse(14) { "" }
                )
            } else null
        }.sortedByDescending { it.fecha }
    }

    fun cargarCotizacionesGlobales(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getStringSet(KEY_COTIZACIONES_GLOBALES, emptySet()).orEmpty()
        _cotizacionesGlobales.value = deserializarCotizaciones(raw)
    }

    fun contarCertificadosGlobales(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var total = 0
        for ((k, v) in prefs.all) {
            if (k.startsWith("${KEY_CERTIFICADOS}_") && v is Set<*>) {
                total += v.size
            }
        }
        return total
    }

    fun crearCotizacionLocal(
        context: Context,
        recetaTitulo: String,
        factorEscala: Double,
        telefonoContacto: String,
        rutEmpresa: String,
        comentario: String,
        cantidadInsumos: Int,
        solicitanteNombre: String = "",
        solicitanteCorreo: String = ""
    ): CotizacionLocal {
        val userKey = usuarioActualKey ?: "invitado"
        cargarCotizacionesGlobales(context)

        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "CL")).format(Date())
        val sufijo = UUID.randomUUID().toString().take(6).uppercase()
        val nueva = CotizacionLocal(
            id = "cot_$sufijo",
            recetaTitulo = recetaTitulo.trim(),
            factorEscala = factorEscala,
            telefonoContacto = telefonoContacto.trim(),
            rutEmpresa = rutEmpresa.trim(),
            comentario = comentario.trim(),
            cantidadInsumos = cantidadInsumos,
            fecha = fecha,
            estado = "PENDIENTE",
            solicitanteNombre = solicitanteNombre.trim(),
            solicitanteCorreo = solicitanteCorreo.trim().lowercase(),
            solicitanteUserKey = userKey
        )

        val listaUsuario = listOf(nueva) + _cotizacionesLocales.value
        _cotizacionesLocales.value = listaUsuario

        val listaGlobal = listOf(nueva) + _cotizacionesGlobales.value.filterNot { it.id == nueva.id }
        _cotizacionesGlobales.value = listaGlobal

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putStringSet(keyConUsuario(KEY_COTIZACIONES, userKey), serializarCotizaciones(listaUsuario))
            .putStringSet(KEY_COTIZACIONES_GLOBALES, serializarCotizaciones(listaGlobal))
            .apply()

        return nueva
    }

    fun responderCotizacionAdmin(
        context: Context,
        cotizacionId: String,
        nuevoEstado: String,
        montoEstimado: String,
        respuestaAdmin: String
    ) {
        cargarCotizacionesGlobales(context)
        val fechaResp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "CL")).format(Date())

        val actualizadaGlobal = _cotizacionesGlobales.value.map { item ->
            if (item.id == cotizacionId) {
                item.copy(
                    estado = nuevoEstado.uppercase(),
                    montoEstimado = montoEstimado.trim(),
                    respuestaAdmin = respuestaAdmin.trim(),
                    fechaRespuesta = fechaResp
                )
            } else item
        }
        _cotizacionesGlobales.value = actualizadaGlobal

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        editor.putStringSet(KEY_COTIZACIONES_GLOBALES, serializarCotizaciones(actualizadaGlobal))

        val itemActualizado = actualizadaGlobal.find { it.id == cotizacionId }
        if (itemActualizado != null) {
            val targetKey = itemActualizado.solicitanteUserKey.ifBlank {
                itemActualizado.solicitanteCorreo.trim().lowercase()
            }
            if (targetKey.isNotBlank()) {
                val kUser = keyConUsuario(KEY_COTIZACIONES, targetKey)
                val actualesUser = deserializarCotizaciones(prefs.getStringSet(kUser, emptySet()).orEmpty())
                val nuevaListaUser = if (actualesUser.any { it.id == cotizacionId }) {
                    actualesUser.map { if (it.id == cotizacionId) itemActualizado else it }
                } else {
                    listOf(itemActualizado) + actualesUser
                }
                editor.putStringSet(kUser, serializarCotizaciones(nuevaListaUser))
                if (usuarioActualKey == targetKey) {
                    _cotizacionesLocales.value = nuevaListaUser
                }
            }
        }
        editor.apply()
    }

    fun eliminarCotizacionAdmin(context: Context, cotizacionId: String) {
        cargarCotizacionesGlobales(context)
        val target = _cotizacionesGlobales.value.find { it.id == cotizacionId }
        val nuevaGlobal = _cotizacionesGlobales.value.filterNot { it.id == cotizacionId }
        _cotizacionesGlobales.value = nuevaGlobal

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        editor.putStringSet(KEY_COTIZACIONES_GLOBALES, serializarCotizaciones(nuevaGlobal))

        val targetKey = target?.solicitanteUserKey?.ifBlank { target.solicitanteCorreo.trim().lowercase() }.orEmpty()
        if (targetKey.isNotBlank()) {
            val kUser = keyConUsuario(KEY_COTIZACIONES, targetKey)
            val nuevaUser = deserializarCotizaciones(prefs.getStringSet(kUser, emptySet()).orEmpty())
                .filterNot { it.id == cotizacionId }
            editor.putStringSet(kUser, serializarCotizaciones(nuevaUser))
            if (usuarioActualKey == targetKey) {
                _cotizacionesLocales.value = nuevaUser
            }
        }
        editor.apply()
    }

    fun buscarCertificadoPorCodigo(context: Context, codigo: String): CertificadoLocal? {
        val limpio = codigo.trim()
        if (limpio.isBlank()) return null
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        for ((k, v) in prefs.all) {
            if (k.startsWith("${KEY_CERTIFICADOS}_") && v is Set<*>) {
                for (item in v) {
                    val linea = item as? String ?: continue
                    val partes = linea.split("|")
                    if (partes.size >= 5 && partes[3].equals(limpio, ignoreCase = true)) {
                        return CertificadoLocal(
                            id = partes[0],
                            categoriaNombre = partes[1],
                            nombreAlumno = partes[2],
                            codigoVerificacion = partes[3],
                            fechaEmision = partes[4]
                        )
                    }
                }
            }
        }
        return null
    }
}

data class ResultadoPdf(
    val exito: Boolean,
    val mensaje: String,
    val uri: Uri? = null
)

object CertificadoPdfGenerator {

    fun generarYGuardarPdf(
        context: Context,
        nombreAlumno: String,
        especialidad: String,
        codigoVerificacion: String,
        fechaEmision: String?,
        talleresCompletados: List<String> = emptyList()
    ): ResultadoPdf {
        val document = PdfDocument()
        try {
            val width = 842
            val height = 595
            val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val colorCream = Color.parseColor("#FAF7F0")
            val colorDarkGreen = Color.parseColor("#18372B")
            val colorGreen = Color.parseColor("#244D3B")
            val colorGold = Color.parseColor("#D9AD50")
            val colorText = Color.parseColor("#302D28")
            val colorGray = Color.parseColor("#6B6966")

            val bgPaint = Paint().apply { color = colorCream; style = Paint.Style.FILL }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val outerBorderPaint = Paint().apply {
                color = colorDarkGreen
                style = Paint.Style.STROKE
                strokeWidth = 14f
            }
            canvas.drawRect(24f, 24f, width - 24f, height - 24f, outerBorderPaint)

            val goldBorderPaint = Paint().apply {
                color = colorGold
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRect(40f, 40f, width - 40f, height - 40f, goldBorderPaint)

            val headerPaint = Paint().apply { color = colorDarkGreen; style = Paint.Style.FILL }
            canvas.drawRect(42f, 42f, width - 42f, 138f, headerPaint)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorGold
                textSize = 24f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.12f
            }
            canvas.drawText("ACADEMIA MASTER MARTINI", width / 2f, 90f, brandPaint)

            val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.16f
            }
            canvas.drawText("CERTIFICADO DE FINALIZACIÓN TÉCNICA", width / 2f, 118f, subBrandPaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorGray
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("SE OTORGA EL PRESENTE CERTIFICADO A", width / 2f, 195f, labelPaint)

            val nombrePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorDarkGreen
                textSize = 36f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(nombreAlumno.ifBlank { "Estudiante Academia" }, width / 2f, 250f, nombrePaint)

            val linePaint = Paint().apply {
                color = colorGold
                strokeWidth = 2.5f
            }
            canvas.drawLine(width / 2f - 210f, 266f, width / 2f + 210f, 266f, linePaint)

            canvas.drawText(
                "Por haber completado satisfactoriamente los talleres prácticos de la especialidad:",
                width / 2f,
                308f,
                labelPaint
            )

            val espPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorGreen
                textSize = 26f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(especialidad.uppercase(), width / 2f, 352f, espPaint)

            if (talleresCompletados.isNotEmpty()) {
                val tallerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorText
                    textSize = 12f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    textAlign = Paint.Align.CENTER
                }
                val resumen = "Talleres aprobados: " + talleresCompletados.take(3).joinToString("  •  ")
                val textoRecortado = if (resumen.length > 105) resumen.take(102) + "..." else resumen
                canvas.drawText(textoRecortado, width / 2f, 386f, tallerPaint)
            }

            val badgeRect = RectF(width / 2f - 135f, 412f, width / 2f + 135f, 446f)
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorDarkGreen }
            canvas.drawRoundRect(badgeRect, 10f, 10f, badgeBg)

            val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorGold
                textSize = 14f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("CÓDIGO: $codigoVerificacion", width / 2f, 434f, codePaint)

            val footerLinePaint = Paint().apply { color = colorGray; strokeWidth = 1.2f }
            val fechaTexto = fechaEmision?.takeIf { it.isNotBlank() }
                ?: SimpleDateFormat("dd/MM/yyyy", Locale("es", "CL")).format(Date())

            canvas.drawLine(95f, 505f, 290f, 505f, footerLinePaint)
            val footerValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorDarkGreen
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(fechaTexto, 192.5f, 496f, footerValuePaint)
            canvas.drawText("Fecha de emisión", 192.5f, 524f, labelPaint.apply { textSize = 11.5f })

            canvas.drawLine(width - 290f, 505f, width - 95f, 505f, footerLinePaint)
            canvas.drawText("Dirección Técnica", width - 192.5f, 496f, footerValuePaint)
            canvas.drawText("Academia Master Martini", width - 192.5f, 524f, labelPaint)

            document.finishPage(page)

            val nombreArchivo = "Certificado_Martini_${especialidad.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_$codigoVerificacion.pdf"

            val savedUri = guardarEnDescargas(context, document, nombreArchivo)
            return if (savedUri != null) {
                ResultadoPdf(
                    exito = true,
                    mensaje = "Certificado guardado en Descargas: $nombreArchivo",
                    uri = savedUri
                )
            } else {
                ResultadoPdf(false, "No se pudo guardar el archivo del certificado.")
            }
        } catch (e: Exception) {
            return ResultadoPdf(false, "Error al generar certificado: ${e.localizedMessage ?: "intenta nuevamente"}")
        } finally {
            document.close()
        }
    }

    private fun guardarEnDescargas(
        context: Context,
        document: PdfDocument,
        fileName: String
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                document.writeTo(out)
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
            Uri.fromFile(file)
        }
    }

    fun abrirPdf(context: Context, uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}