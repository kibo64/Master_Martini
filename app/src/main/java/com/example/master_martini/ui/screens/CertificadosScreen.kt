package com.example.master_martini.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.master_martini.viewmodel.AcademiaViewModel

private val CertGreen = Color(0xFF244D3B)
private val CertDarkGreen = Color(0xFF18372B)
private val CertGold = Color(0xFFD9AD50)
private val CertCream = Color(0xFFFAF7F0)
private val CertText = Color(0xFF302D28)
private val CertBorder = Color(0xFFE6E0D4)

private data class EspecialidadProgresoUi(
    val key: String,
    val categoriaBackendId: Long?,
    val nombre: String,
    val talleres: List<Pair<String, Boolean>>,
    val yaEmitido: Boolean
)

private data class CertificadoTarjetaUi(
    val id: String,
    val especialidad: String,
    val nombreAlumno: String,
    val codigoVerificacion: String,
    val fechaEmision: String?,
    val talleres: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificadosScreen(
    nombreUsuarioInicial: String,
    academiaViewModel: AcademiaViewModel,
    onVolverClick: () -> Unit
) {
    val context = LocalContext.current
    val state by academiaViewModel.uiState.collectAsState()
    val completadasLocales by ProgresoLocalMartini.completadasLocales.collectAsState()
    val certificadosLocales by ProgresoLocalMartini.certificadosLocales.collectAsState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        ProgresoLocalMartini.cargar(context)
        academiaViewModel.cargarRecetas(null)
    }

    var tabIndex by remember { mutableIntStateOf(0) }
    var codigoBuscar by remember { mutableStateOf("") }
    var mensajeLocal by remember { mutableStateOf<String?>(null) }
    var certificadoVerificado by remember { mutableStateOf<CertificadoTarjetaUi?>(null) }
    var errorVerificacion by remember { mutableStateOf<String?>(null) }

    var especialidadParaEmitir by remember { mutableStateOf<EspecialidadProgresoUi?>(null) }
    var nombreConfirmado by remember(nombreUsuarioInicial) {
        mutableStateOf(nombreUsuarioInicial.ifBlank { "" })
    }

    val especialidades: List<EspecialidadProgresoUi> = remember(
        state.recetas,
        state.categorias,
        state.progresos,
        state.certificados,
        completadasLocales,
        certificadosLocales
    ) {
        val completadasIds = state.progresos.filter { it.completada }.map { it.recetaId }.toSet()
        val emitidosIds = state.certificados.map { it.categoriaId }.toSet()
        val emitidosLocales = certificadosLocales.map { it.categoriaNombre.lowercase() }.toSet()

        if (state.categorias.isNotEmpty()) {
            state.categorias
                .filter { it.activa != false }
                .sortedBy { it.orden ?: Int.MAX_VALUE }
                .map { cat ->
                    val recetasBackend = state.recetas
                        .filter { it.categoriaId == cat.id }
                        .map { r -> r.titulo to (r.id in completadasIds) }

                    val recetasLocales = videosMartini.mapIndexedNotNull { index, video ->
                        val catVideo = java.text.Normalizer.normalize(video.categoria.trim().lowercase(), java.text.Normalizer.Form.NFD)
                            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                        val catActual = java.text.Normalizer.normalize(cat.nombre.trim().lowercase(), java.text.Normalizer.Form.NFD)
                            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                        if (catVideo == catActual) {
                            val idLocal = -(index + 1L)
                            video.titulo to (idLocal in completadasLocales)
                        } else null
                    }

                    EspecialidadProgresoUi(
                        key = "cat_${cat.id}",
                        categoriaBackendId = cat.id,
                        nombre = cat.nombre,
                        talleres = recetasBackend + recetasLocales,
                        yaEmitido = (cat.id in emitidosIds) || (cat.nombre.lowercase() in emitidosLocales)
                    )
                }
        } else {
            videosMartini.mapIndexed { index, video ->
                Triple(-(index + 1L), video.categoria, video.titulo)
            }.groupBy { it.second }.map { (categoriaNombre, items) ->
                EspecialidadProgresoUi(
                    key = "local_$categoriaNombre",
                    categoriaBackendId = null,
                    nombre = categoriaNombre,
                    talleres = items.map { (idLocal, _, titulo) -> titulo to (idLocal in completadasLocales) },
                    yaEmitido = categoriaNombre.lowercase() in emitidosLocales
                )
            }
        }
    }

    val todosLosCertificados: List<CertificadoTarjetaUi> = remember(state.certificados, certificadosLocales) {
        val deBackend = state.certificados.map { c ->
            CertificadoTarjetaUi(
                id = "b_${c.id}",
                especialidad = c.categoriaNombre ?: "Especialidad #${c.categoriaId}",
                nombreAlumno = c.nombreAlumno,
                codigoVerificacion = c.codigoVerificacion,
                fechaEmision = c.fechaEmision
            )
        }
        val deLocal = certificadosLocales.map { c ->
            val talleresCat = videosMartini
                .filter { it.categoria.equals(c.categoriaNombre, ignoreCase = true) }
                .map { it.titulo }
            CertificadoTarjetaUi(
                id = c.id,
                especialidad = c.categoriaNombre,
                nombreAlumno = c.nombreAlumno,
                codigoVerificacion = c.codigoVerificacion,
                fechaEmision = c.fechaEmision,
                talleres = talleresCat
            )
        }
        deBackend + deLocal
    }

    val descargarYAbrirPdf: (CertificadoTarjetaUi) -> Unit = { cert ->
        val res = CertificadoPdfGenerator.generarYGuardarPdf(
            context = context,
            nombreAlumno = cert.nombreAlumno,
            especialidad = cert.especialidad,
            codigoVerificacion = cert.codigoVerificacion,
            fechaEmision = cert.fechaEmision,
            talleresCompletados = cert.talleres
        )
        mensajeLocal = res.mensaje
        if (res.exito && res.uri != null) {
            CertificadoPdfGenerator.abrirPdf(context, res.uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CertCream)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CertDarkGreen)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolverClick) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = Color.White)
            }
            Text(
                text = "Certificados Martini",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        TabRow(
            selectedTabIndex = tabIndex,
            containerColor = Color.White,
            contentColor = CertDarkGreen,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[tabIndex]),
                    color = CertGold,
                    height = 3.dp
                )
            }
        ) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text("Mis Certificados", fontWeight = FontWeight.Bold, color = CertDarkGreen) }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text("Verificar Código", fontWeight = FontWeight.Bold, color = CertDarkGreen) }
            )
        }

        if (tabIndex == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                mensajeLocal?.let { msg ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CertGold.copy(alpha = 0.22f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = CertDarkGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (todosLosCertificados.isNotEmpty()) {
                    item {
                        Text(
                            text = "Certificados obtenidos",
                            color = CertDarkGreen,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(todosLosCertificados, key = { it.id }) { cert ->
                        CertificadoCard(
                            cert = cert,
                            onCopiarCodigo = {
                                clipboard.setText(AnnotatedString(cert.codigoVerificacion))
                                mensajeLocal = "Código ${cert.codigoVerificacion} copiado."
                            },
                            onDescargarPdf = { descargarYAbrirPdf(cert) }
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Talleres por especialidad",
                            color = CertDarkGreen,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Completa los talleres de una especialidad para desbloquear y descargar tu certificado.",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }

                items(especialidades, key = { it.key }) { esp ->
                    ProgresoEspecialidadCard(
                        especialidad = esp,
                        onObtenerClick = {
                            nombreConfirmado = nombreUsuarioInicial.ifBlank { "" }
                            especialidadParaEmitir = esp
                        }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CertBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Validar autenticidad",
                            fontWeight = FontWeight.Bold,
                            color = CertDarkGreen,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Ingresa el código impreso en el certificado para confirmar que fue emitido oficialmente.",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = codigoBuscar,
                            onValueChange = {
                                codigoBuscar = it.uppercase()
                                errorVerificacion = null
                            },
                            label = { Text("Código de verificación") },
                            placeholder = { Text("Ej: MM-2026-XXXX") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CertText,
                                unfocusedTextColor = CertText,
                                focusedBorderColor = CertGreen,
                                unfocusedBorderColor = CertBorder,
                                focusedLabelColor = CertGreen
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val limpio = codigoBuscar.trim()
                                if (limpio.isBlank()) {
                                    certificadoVerificado = null
                                    errorVerificacion = "Ingresa un código para verificar."
                                    return@Button
                                }

                                val matchLocal = ProgresoLocalMartini.buscarCertificadoPorCodigo(context, limpio)
                                if (matchLocal != null) {
                                    val talleresCat = videosMartini
                                        .filter { it.categoria.equals(matchLocal.categoriaNombre, ignoreCase = true) }
                                        .map { it.titulo }
                                    errorVerificacion = null
                                    certificadoVerificado = CertificadoTarjetaUi(
                                        id = "v_${matchLocal.id}",
                                        especialidad = matchLocal.categoriaNombre,
                                        nombreAlumno = matchLocal.nombreAlumno,
                                        codigoVerificacion = matchLocal.codigoVerificacion,
                                        fechaEmision = matchLocal.fechaEmision,
                                        talleres = talleresCat
                                    )
                                } else {
                                    academiaViewModel.verificarCertificado(limpio) { ok, cert, msg ->
                                        if (ok && cert != null) {
                                            certificadoVerificado = CertificadoTarjetaUi(
                                                id = "v_${cert.id}",
                                                especialidad = cert.categoriaNombre ?: "Especialidad #${cert.categoriaId}",
                                                nombreAlumno = cert.nombreAlumno,
                                                codigoVerificacion = cert.codigoVerificacion,
                                                fechaEmision = cert.fechaEmision
                                            )
                                            errorVerificacion = null
                                        } else {
                                            certificadoVerificado = null
                                            errorVerificacion = msg.ifBlank { "No se encontró un certificado con ese código." }
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CertGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, null, tint = CertGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verificar", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                certificadoVerificado?.let { cardUi ->
                    CertificadoCard(
                        cert = cardUi,
                        esVerificado = true,
                        onCopiarCodigo = {
                            clipboard.setText(AnnotatedString(cardUi.codigoVerificacion))
                        },
                        onDescargarPdf = { descargarYAbrirPdf(cardUi) }
                    )
                }

                errorVerificacion?.let { err ->
                    Text(err, color = Color(0xFFD32F2F), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    especialidadParaEmitir?.let { esp ->
        AlertDialog(
            onDismissRequest = { especialidadParaEmitir = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Emitir certificado",
                    fontWeight = FontWeight.Bold,
                    color = CertDarkGreen
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Completaste los talleres de ${esp.nombre}. Confirma el nombre que aparecerá en tu certificado:",
                        color = CertText,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = nombreConfirmado,
                        onValueChange = { nombreConfirmado = it },
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CertText,
                            unfocusedTextColor = CertText,
                            focusedBorderColor = CertGreen,
                            unfocusedBorderColor = CertBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nombreFinal = nombreConfirmado.trim()
                        if (nombreFinal.isBlank()) return@Button
                        especialidadParaEmitir = null

                        if (esp.categoriaBackendId != null) {
                            academiaViewModel.emitirCertificado(esp.categoriaBackendId, nombreFinal) { ok, msg ->
                                if (ok) {
                                    val nuevo = academiaViewModel.uiState.value.certificados
                                        .firstOrNull { it.categoriaId == esp.categoriaBackendId }
                                    if (nuevo != null) {
                                        descargarYAbrirPdf(
                                            CertificadoTarjetaUi(
                                                id = "b_${nuevo.id}",
                                                especialidad = nuevo.categoriaNombre ?: esp.nombre,
                                                nombreAlumno = nuevo.nombreAlumno,
                                                codigoVerificacion = nuevo.codigoVerificacion,
                                                fechaEmision = nuevo.fechaEmision,
                                                talleres = esp.talleres.map { it.first }
                                            )
                                        )
                                    } else {
                                        mensajeLocal = msg
                                    }
                                } else {
                                    mensajeLocal = msg
                                }
                            }
                        } else {
                            val emitido = ProgresoLocalMartini.emitirCertificadoLocal(
                                context = context,
                                categoriaNombre = esp.nombre,
                                nombreAlumno = nombreFinal
                            )
                            descargarYAbrirPdf(
                                CertificadoTarjetaUi(
                                    id = emitido.id,
                                    especialidad = emitido.categoriaNombre,
                                    nombreAlumno = emitido.nombreAlumno,
                                    codigoVerificacion = emitido.codigoVerificacion,
                                    fechaEmision = emitido.fechaEmision,
                                    talleres = esp.talleres.map { it.first }
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CertGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("Emitir y descargar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { especialidadParaEmitir = null }) {
                    Text("Cancelar", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
private fun ProgresoEspecialidadCard(
    especialidad: EspecialidadProgresoUi,
    onObtenerClick: () -> Unit
) {
    val total = especialidad.talleres.size
    val completadas = especialidad.talleres.count { it.second }
    val listaParaEmitir = !especialidad.yaEmitido && total > 0 && completadas >= total
    val progreso = if (total > 0) (completadas.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, if (listaParaEmitir) CertGold else CertBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = especialidad.nombre,
                    color = CertDarkGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        especialidad.yaEmitido -> Color(0xFF2E7D32).copy(alpha = 0.14f)
                        listaParaEmitir -> CertGold.copy(alpha = 0.25f)
                        else -> CertCream
                    }
                ) {
                    Text(
                        text = when {
                            especialidad.yaEmitido -> "CERTIFICADO"
                            listaParaEmitir -> "DISPONIBLE"
                            total > 0 -> "$completadas / $total"
                            else -> "SIN TALLERES"
                        },
                        color = if (especialidad.yaEmitido) Color(0xFF2E7D32) else CertDarkGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { if (especialidad.yaEmitido) 1f else progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp),
                color = if (especialidad.yaEmitido) Color(0xFF2E7D32) else CertGold,
                trackColor = CertBorder,
                strokeCap = StrokeCap.Round
            )

            if (especialidad.talleres.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    especialidad.talleres.forEach { (titulo, hecha) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hecha) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (hecha) Color(0xFF2E7D32) else Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = titulo,
                                fontSize = 12.sp,
                                color = if (hecha) CertDarkGreen else Color.Gray,
                                fontWeight = if (hecha) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            when {
                especialidad.yaEmitido -> {
                    Text(
                        text = "Certificado emitido. Puedes verlo y descargarlo arriba cuando quieras.",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
                listaParaEmitir -> {
                    Button(
                        onClick = onObtenerClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CertGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = CertGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Obtener certificado", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                total > 0 -> {
                    val faltan = (total - completadas).coerceAtLeast(0)
                    Text(
                        text = "Completa $faltan ${if (faltan == 1) "receta más" else "recetas más"} en la Biblioteca para desbloquear el certificado.",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CertificadoCard(
    cert: CertificadoTarjetaUi,
    esVerificado: Boolean = false,
    onCopiarCodigo: () -> Unit,
    onDescargarPdf: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CertDarkGreen,
        border = BorderStroke(1.5.dp, CertGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (esVerificado) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = CertGold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (esVerificado) "CERTIFICADO VÁLIDO" else "CERTIFICADO OFICIAL",
                    color = CertGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }
            Text(
                text = cert.especialidad,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Otorgado a: ${cert.nombreAlumno}",
                color = CertCream,
                fontSize = 14.sp
            )
            if (!cert.fechaEmision.isNullOrBlank()) {
                Text(
                    text = "Emitido: ${cert.fechaEmision}",
                    color = CertCream.copy(alpha = 0.75f),
                    fontSize = 12.sp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = cert.codigoVerificacion,
                        color = CertGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                TextButton(onClick = onCopiarCodigo) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copiar", color = Color.White)
                }
            }
            Button(
                onClick = onDescargarPdf,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CertGold,
                    contentColor = CertDarkGreen
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(Icons.Rounded.Download, null, tint = CertDarkGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Descargar certificado", color = CertDarkGreen, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}