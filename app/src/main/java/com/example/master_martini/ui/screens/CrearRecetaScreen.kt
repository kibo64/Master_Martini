package com.example.master_martini.ui.screens

import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.master_martini.network.dto.CrearIngredienteRequest
import com.example.master_martini.network.dto.CrearPasoRequest
import com.example.master_martini.network.dto.CrearRecetaRequest
import com.example.master_martini.network.dto.ProductoMartiniResponse
import com.example.master_martini.viewmodel.AcademiaViewModel

private val CrearGreen = Color(0xFF244D3B)
private val CrearDarkGreen = Color(0xFF18372B)
private val CrearGold = Color(0xFFD9AD50)
private val CrearCream = Color(0xFFFAF7F0)
private val CrearBorder = Color(0xFFE6E0D4)
private val CrearText = Color(0xFF302D28)

private val NivelesDisponibles = listOf("BASICO", "INTERMEDIO", "AVANZADO")

private data class IngredienteForm(
    val idLocal: Int,
    val nombre: String = "",
    val cantidad: String = "",
    val unidad: String = "g",
    val lineaMarca: String = "",
    val sku: String = ""
)

private data class PasoForm(
    val idLocal: Int,
    val instruccion: String = "",
    val tiempoMin: String = ""
)
@Composable
fun CrearRecetaScreen(
    academiaViewModel: AcademiaViewModel,
    rolUsuario: String = "CHEF",
    onVolverClick: () -> Unit,
    onRecetaCreada: (Long) -> Unit
) {
    val context = LocalContext.current
    val state by academiaViewModel.uiState.collectAsState()

    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var categoriaIdSeleccionada by remember { mutableStateOf<Long?>(null) }
    var nivelSeleccionado by remember { mutableStateOf("BASICO") }
    var duracionMinTexto by remember { mutableStateOf("") }
    var rendimientoBase by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoNombre by remember { mutableStateOf<String?>(null) }
    var videoMime by remember { mutableStateOf<String?>(null) }
    var duracionDetectadaSeg by remember { mutableStateOf<Int?>(null) }

    var nextIngId by remember { mutableIntStateOf(2) }
    var nextPasoId by remember { mutableIntStateOf(2) }

    val ingredientes = remember { mutableStateListOf(IngredienteForm(idLocal = 1)) }
    val pasos = remember { mutableStateListOf(PasoForm(idLocal = 1)) }

    var indiceIngredienteParaProducto by remember { mutableStateOf<Int?>(null) }
    var mensajeError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (state.categorias.isEmpty()) academiaViewModel.cargarHome()
        if (state.productos.isEmpty()) academiaViewModel.cargarProductos()
    }

    LaunchedEffect(state.categorias) {
        if (categoriaIdSeleccionada == null && state.categorias.isNotEmpty()) {
            categoriaIdSeleccionada = state.categorias.first().id
        }
    }

    val selectorVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            videoUri = uri
            videoMime = context.contentResolver.getType(uri) ?: "video/mp4"
            videoNombre = try {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
            } catch (_: Exception) {
                null
            } ?: "video_seleccionado.mp4"

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                if (ms != null && ms > 0L) {
                    val seg = (ms / 1000L).toInt()
                    duracionDetectadaSeg = seg
                    if (duracionMinTexto.isBlank()) {
                        duracionMinTexto = ((seg + 59) / 60).coerceAtLeast(1).toString()
                    }
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    val campoColores = OutlinedTextFieldDefaults.colors(
        focusedTextColor = CrearText,
        unfocusedTextColor = CrearText,
        cursorColor = CrearGreen,
        focusedBorderColor = CrearGreen,
        unfocusedBorderColor = Color(0xFFC9C2B5),
        focusedLabelColor = CrearGreen,
        unfocusedLabelColor = Color(0xFF5A5751),
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CrearCream)
    ) {

        Surface(
            color = CrearDarkGreen,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onVolverClick,
                    enabled = !state.subiendoReceta
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ACADEMIA MASTER MARTINI",
                        color = CrearGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Publicar nueva receta",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            SeccionCard(titulo = "Video del taller (S3)") {
                if (videoUri == null) {
                    OutlinedButton(
                        onClick = { selectorVideoLauncher.launch("video/*") },
                        enabled = !state.subiendoReceta,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, CrearGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrearGreen)
                    ) {
                        Icon(Icons.Rounded.VideoCall, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Seleccionar video desde el dispositivo", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrearGreen.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, CrearGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = CrearDarkGreen,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Movie,
                                        contentDescription = null,
                                        tint = CrearGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = videoNombre ?: "Video seleccionado",
                                    color = CrearDarkGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(videoMime ?: "video/mp4")
                                        duracionDetectadaSeg?.let { seg ->
                                            append(" • ${seg / 60}m ${seg % 60}s")
                                        }
                                    },
                                    color = Color.Gray,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    videoUri = null
                                    videoNombre = null
                                    videoMime = null
                                    duracionDetectadaSeg = null
                                },
                                enabled = !state.subiendoReceta
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Quitar video", tint = Color(0xFFD32F2F))
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = thumbnailUrl,
                    onValueChange = { thumbnailUrl = it },
                    label = { Text("URL de portada / miniatura (opcional)") },
                    singleLine = true,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )
            }


            SeccionCard(titulo = "Información general") {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = {
                        titulo = it
                        mensajeError = null
                    },
                    label = { Text("Título de la receta *") },
                    singleLine = true,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción") },
                    minLines = 2,
                    maxLines = 4,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Categoría *",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrearDarkGreen
                )

                if (state.categorias.isEmpty()) {
                    Text(
                        text = "Cargando categorías...",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.categorias, key = { it.id }) { cat ->
                            FilterChip(
                                selected = categoriaIdSeleccionada == cat.id,
                                onClick = { categoriaIdSeleccionada = cat.id },
                                label = { Text(cat.nombre, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrearDarkGreen,
                                    selectedLabelColor = CrearGold
                                )
                            )
                        }
                    }
                }

                Text(
                    text = "Nivel *",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrearDarkGreen
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NivelesDisponibles.forEach { nivel ->
                        FilterChip(
                            selected = nivelSeleccionado == nivel,
                            onClick = { nivelSeleccionado = nivel },
                            label = { Text(nivel, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrearDarkGreen,
                                selectedLabelColor = CrearGold
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = duracionMinTexto,
                        onValueChange = { duracionMinTexto = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duración (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = campoColores,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rendimientoBase,
                        onValueChange = { rendimientoBase = it },
                        label = { Text("Rendimiento") },
                        placeholder = { Text("Ej: 12 porciones") },
                        singleLine = true,
                        colors = campoColores,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }


            SeccionCard(titulo = "Ingredientes (${ingredientes.size})") {
                ingredientes.forEachIndexed { index, ing ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrearCream,
                        border = BorderStroke(1.dp, CrearBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Ingrediente #${index + 1}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CrearDarkGreen
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (state.productos.isNotEmpty()) {
                                        TextButton(
                                            onClick = { indiceIngredienteParaProducto = index },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text(
                                                "Usar producto Martini",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CrearGreen
                                            )
                                        }
                                    }
                                    if (ingredientes.size > 1) {
                                        IconButton(
                                            onClick = { ingredientes.removeAt(index) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Eliminar ingrediente",
                                                tint = Color(0xFFD32F2F),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = ing.nombre,
                                onValueChange = { ingredientes[index] = ing.copy(nombre = it) },
                                label = { Text("Nombre del ingrediente *") },
                                singleLine = true,
                                colors = campoColores,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = ing.cantidad,
                                    onValueChange = { ingredientes[index] = ing.copy(cantidad = it) },
                                    label = { Text("Cantidad *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = campoColores,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = ing.unidad,
                                    onValueChange = { ingredientes[index] = ing.copy(unidad = it) },
                                    label = { Text("Unidad *") },
                                    placeholder = { Text("g, ml, un") },
                                    singleLine = true,
                                    colors = campoColores,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = ing.lineaMarca,
                                    onValueChange = { ingredientes[index] = ing.copy(lineaMarca = it) },
                                    label = { Text("Línea marca (opc)") },
                                    singleLine = true,
                                    colors = campoColores,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = ing.sku,
                                    onValueChange = { ingredientes[index] = ing.copy(sku = it) },
                                    label = { Text("SKU (opc)") },
                                    singleLine = true,
                                    colors = campoColores,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        ingredientes.add(IngredienteForm(idLocal = nextIngId++))
                    },
                    enabled = !state.subiendoReceta,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrearGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrearGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Agregar ingrediente", fontWeight = FontWeight.Bold)
                }
            }


            SeccionCard(titulo = "Pasos de preparación (${pasos.size})") {
                pasos.forEachIndexed { index, paso ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrearCream,
                        border = BorderStroke(1.dp, CrearBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Paso ${index + 1}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CrearDarkGreen
                                )
                                if (pasos.size > 1) {
                                    IconButton(
                                        onClick = { pasos.removeAt(index) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar paso",
                                            tint = Color(0xFFD32F2F),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = paso.instruccion,
                                onValueChange = { pasos[index] = paso.copy(instruccion = it) },
                                label = { Text("Instrucción *") },
                                minLines = 2,
                                maxLines = 4,
                                colors = campoColores,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = paso.tiempoMin,
                                onValueChange = {
                                    pasos[index] = paso.copy(tiempoMin = it.filter { ch -> ch.isDigit() })
                                },
                                label = { Text("Tiempo estimado en minutos (opcional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = campoColores,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { pasos.add(PasoForm(idLocal = nextPasoId++)) },
                    enabled = !state.subiendoReceta,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrearGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrearGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Agregar paso", fontWeight = FontWeight.Bold)
                }
            }

            mensajeError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFD32F2F).copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, Color(0xFFD32F2F).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = Color(0xFFB71C1C),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (state.subiendoReceta && !state.estadoSubida.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrearGold.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = CrearDarkGreen,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = state.estadoSubida.orEmpty(),
                            color = CrearDarkGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val catId = categoriaIdSeleccionada
                    if (titulo.isBlank()) {
                        mensajeError = "Ingresa el título de la receta."
                        return@Button
                    }
                    if (catId == null) {
                        mensajeError = "Selecciona una categoría."
                        return@Button
                    }

                    val ingredientesReq = ingredientes.mapIndexedNotNull { idx, ing ->
                        val cant = ing.cantidad.replace(",", ".").toDoubleOrNull()
                        if (ing.nombre.isBlank() || cant == null || cant <= 0.0 || ing.unidad.isBlank()) {
                            null
                        } else {
                            CrearIngredienteRequest(
                                nombreIngrediente = ing.nombre.trim(),
                                cantidadBase = cant,
                                unidad = ing.unidad.trim(),
                                productoLineaMarca = ing.lineaMarca.trim().takeIf { it.isNotBlank() },
                                productoSku = ing.sku.trim().takeIf { it.isNotBlank() },
                                orden = idx + 1
                            )
                        }
                    }

                    if (ingredientesReq.isEmpty()) {
                        mensajeError = "Agrega al menos un ingrediente válido (nombre, cantidad > 0 y unidad)."
                        return@Button
                    }

                    val pasosReq = pasos.mapIndexedNotNull { idx, paso ->
                        if (paso.instruccion.isBlank()) null
                        else CrearPasoRequest(
                            numeroPaso = idx + 1,
                            instruccion = paso.instruccion.trim(),
                            tiempoEstimadoMin = paso.tiempoMin.toIntOrNull()
                        )
                    }

                    if (pasosReq.isEmpty()) {
                        mensajeError = "Agrega al menos un paso de preparación."
                        return@Button
                    }

                    val duracionSegFinal = duracionMinTexto.toIntOrNull()?.let { it * 60 }
                        ?: duracionDetectadaSeg

                    mensajeError = null
                    val request = CrearRecetaRequest(
                        titulo = titulo.trim(),
                        descripcion = descripcion.trim().takeIf { it.isNotBlank() },
                        categoriaId = catId,
                        nivel = nivelSeleccionado,
                        duracionSeg = duracionSegFinal,
                        rendimientoBase = rendimientoBase.trim().takeIf { it.isNotBlank() },
                        videoUrl = null,
                        thumbnailUrl = thumbnailUrl.trim().takeIf { it.isNotBlank() },
                        ingredientes = ingredientesReq,
                        pasos = pasosReq
                    )

                    academiaViewModel.subirVideoYCrearReceta(
                        context = context,
                        videoUri = videoUri,
                        videoNombreArchivo = videoNombre,
                        videoContentType = videoMime,
                        requestBase = request,
                        rolUsuario = rolUsuario
                    ) { ok, creada, msg ->
                        if (ok && creada != null) {
                            onRecetaCreada(creada.id)
                        } else {
                            mensajeError = msg
                        }
                    }
                },
                enabled = !state.subiendoReceta,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrearDarkGreen,
                    contentColor = Color.White
                )
            ) {
                if (state.subiendoReceta) {
                    CircularProgressIndicator(
                        color = CrearGold,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Publicando...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = CrearGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publicar receta", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    indiceIngredienteParaProducto?.let { idx ->
        SelectorProductoDialog(
            productos = state.productos,
            onDismiss = { indiceIngredienteParaProducto = null },
            onSeleccionar = { prod ->
                if (idx in ingredientes.indices) {
                    val actual = ingredientes[idx]
                    ingredientes[idx] = actual.copy(
                        nombre = prod.nombre,
                        lineaMarca = prod.lineaMarca.orEmpty(),
                        sku = prod.sku
                    )
                }
                indiceIngredienteParaProducto = null
            }
        )
    }
}

@Composable
private fun SeccionCard(
    titulo: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CrearBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = titulo,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = CrearDarkGreen
            )
            content()
        }
    }
}

@Composable
private fun SelectorProductoDialog(
    productos: List<ProductoMartiniResponse>,
    onDismiss: () -> Unit,
    onSeleccionar: (ProductoMartiniResponse) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text("Productos Master Martini", fontWeight = FontWeight.Bold, color = CrearDarkGreen)
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(productos, key = { it.id }) { prod ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CrearCream,
                        border = BorderStroke(1.dp, CrearBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSeleccionar(prod) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = prod.nombre,
                                fontWeight = FontWeight.Bold,
                                color = CrearDarkGreen,
                                fontSize = 14.sp
                            )
                            Text(
                                text = listOfNotNull(
                                    prod.lineaMarca?.takeIf { it.isNotBlank() },
                                    "SKU: ${prod.sku}"
                                ).joinToString(" • "),
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = CrearGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}