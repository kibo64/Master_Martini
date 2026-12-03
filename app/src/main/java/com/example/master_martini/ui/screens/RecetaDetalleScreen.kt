package com.example.master_martini.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.master_martini.network.dto.IngredienteItemResponse
import com.example.master_martini.viewmodel.AcademiaViewModel
import com.example.master_martini.viewmodel.formatearDuracion

private val MartiniGreen = Color(0xFF244D3B)
private val MartiniDarkGreen = Color(0xFF18372B)
private val MartiniGold = Color(0xFFD9AD50)
private val MartiniCream = Color(0xFFFAF7F0)
private val MartiniText = Color(0xFF302D28)

private val EscalasDisponibles = listOf(0.5, 1.0, 2.0, 3.0)

private data class IngredienteUiItem(
    val id: Long,
    val texto: String,
    val subtitulo: String? = null
)

private data class PasoUiItem(
    val id: Long,
    val numeroPaso: Int,
    val instruccion: String,
    val tiempoEstimadoMin: Int? = null
)

private data class RecetaDetalleUi(
    val id: Long,
    val titulo: String,
    val descripcion: String?,
    val videoUrl: String?,
    val thumbnailUrl: String?,
    val duracionTexto: String,
    val rendimientoBase: String?,
    val categoriaNombre: String?,
    val ingredientes: List<IngredienteUiItem>,
    val pasos: List<PasoUiItem>
)

private fun escalarTextoIngredienteLocal(texto: String, escala: Double): String {
    if (escala == 1.0) return texto
    val regex = Regex("^(\\d+(?:[.,]\\d+)?)\\s+(.*)$")
    val match = regex.find(texto.trim()) ?: return texto
    val numeroBase = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: return texto
    val resto = match.groupValues[2]
    val escalado = formatearCantidad(numeroBase * escala)
    return "$escalado $resto"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecetaDetalleScreen(
    recetaId: Long,
    academiaViewModel: AcademiaViewModel,
    sesionActiva: Boolean,
    nombreUsuario: String = "",
    correoUsuario: String = "",
    onVolverClick: () -> Unit,
    onNecesitaSesion: () -> Unit
) {
    val context = LocalContext.current
    val state by academiaViewModel.uiState.collectAsState()
    val completadasLocales by ProgresoLocalMartini.completadasLocales.collectAsState()
    var escalaSeleccionada by remember(recetaId) { mutableDoubleStateOf(1.0) }

    val esRecetaLocal = recetaId < 0L
    val videoLocal = remember(recetaId) {
        if (esRecetaLocal) videosMartini.getOrNull((-recetaId - 1L).toInt()) else null
    }

    LaunchedEffect(recetaId, escalaSeleccionada) {
        ProgresoLocalMartini.cargar(context)
        if (!esRecetaLocal) {
            academiaViewModel.cargarDetalleReceta(recetaId, escalaSeleccionada)
        }
    }

    val recetaBackend = if (!esRecetaLocal) {
        state.recetaDetalle?.takeIf { it.id == recetaId }
            ?: state.recetas.find { it.id == recetaId }
    } else null

    val recetaUi: RecetaDetalleUi? = remember(
        recetaBackend,
        videoLocal,
        escalaSeleccionada,
        state.videoUrlResuelta
    ) {
        when {
            videoLocal != null -> RecetaDetalleUi(
                id = recetaId,
                titulo = videoLocal.titulo,
                descripcion = videoLocal.descripcion,
                videoUrl = videoLocal.videoUrl,
                thumbnailUrl = videoLocal.thumbnailUrl,
                duracionTexto = "${videoLocal.duracion} min",
                rendimientoBase = videoLocal.rendimiento,
                categoriaNombre = videoLocal.categoria,
                ingredientes = videoLocal.ingredientes.mapIndexed { idx, ing ->
                    IngredienteUiItem(
                        id = idx.toLong(),
                        texto = escalarTextoIngredienteLocal(ing, escalaSeleccionada)
                    )
                },
                pasos = videoLocal.pasos.mapIndexed { idx, paso ->
                    PasoUiItem(
                        id = idx.toLong(),
                        numeroPaso = idx + 1,
                        instruccion = paso
                    )
                }
            )
            recetaBackend != null -> RecetaDetalleUi(
                id = recetaBackend.id,
                titulo = recetaBackend.titulo,
                descripcion = recetaBackend.descripcion,
                videoUrl = state.videoUrlResuelta,
                thumbnailUrl = recetaBackend.thumbnailUrl,
                duracionTexto = formatearDuracion(recetaBackend.duracionSeg),
                rendimientoBase = recetaBackend.rendimientoBase,
                categoriaNombre = recetaBackend.categoriaNombre,
                ingredientes = recetaBackend.ingredientes
                    .sortedBy { it.orden ?: Int.MAX_VALUE }
                    .map { item ->
                        IngredienteUiItem(
                            id = item.id,
                            texto = formatearTextoIngrediente(item),
                            subtitulo = listOfNotNull(
                                item.productoLineaMarca?.takeIf { it.isNotBlank() },
                                item.productoSku?.takeIf { it.isNotBlank() }?.let { "SKU: $it" }
                            ).joinToString(" • ").takeIf { it.isNotBlank() }
                        )
                    },
                pasos = recetaBackend.pasos
                    .sortedBy { it.numeroPaso }
                    .map { paso ->
                        PasoUiItem(
                            id = paso.id,
                            numeroPaso = paso.numeroPaso,
                            instruccion = paso.instruccion,
                            tiempoEstimadoMin = paso.tiempoEstimadoMin
                        )
                    }
            )
            else -> null
        }
    }

    val esFav = !esRecetaLocal && recetaId in state.favoritosIds
    val yaCompletada = remember(state.progresos, completadasLocales, recetaId, esRecetaLocal) {
        if (esRecetaLocal) {
            recetaId in completadasLocales
        } else {
            state.progresos.any { it.recetaId == recetaId && it.completada }
        }
    }

    var tabSeleccionada by remember { mutableIntStateOf(0) }
    val ingredientesMarcados = remember(recetaId) { mutableStateMapOf<Long, Boolean>() }
    var pantallaCompleta by remember { mutableStateOf(false) }
    var modoTallerActivo by remember { mutableStateOf(false) }
    var mostrarDialogoCotizacion by remember { mutableStateOf(false) }
    var feedbackMensaje by remember { mutableStateOf<String?>(null) }

    val density = LocalDensity.current
    val maxVideoHeight = 215.dp
    val minVideoHeight = 105.dp
    val maxCollapsePx = with(density) { (maxVideoHeight - minVideoHeight).toPx() }
    var videoCollapseOffsetPx by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f && videoCollapseOffsetPx > -maxCollapsePx) {
                    val newOffset = (videoCollapseOffsetPx + delta).coerceIn(-maxCollapsePx, 0f)
                    val consumed = newOffset - videoCollapseOffsetPx
                    videoCollapseOffsetPx = newOffset
                    return Offset(0f, consumed)
                }
                if (delta > 0f &&
                    videoCollapseOffsetPx < 0f &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                ) {
                    val newOffset = (videoCollapseOffsetPx + delta).coerceIn(-maxCollapsePx, 0f)
                    val consumed = newOffset - videoCollapseOffsetPx
                    videoCollapseOffsetPx = newOffset
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }
        }
    }

    val currentVideoHeight = with(density) {
        (maxVideoHeight.toPx() + videoCollapseOffsetPx).toDp()
    }
    val mostrarControlesNativos = currentVideoHeight > 145.dp

    val videoUrl = recetaUi?.videoUrl
    val exoPlayer = remember(videoUrl) {
        if (!videoUrl.isNullOrBlank()) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(videoUrl))
                prepare()
                playWhenReady = true
            }
        } else null
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }

    BackHandler(enabled = pantallaCompleta || modoTallerActivo) {
        if (pantallaCompleta) pantallaCompleta = false
        else if (modoTallerActivo) modoTallerActivo = false
    }

    if (recetaUi == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MartiniCream),
            contentAlignment = Alignment.Center
        ) {
            if (state.cargandoDetalle) {
                CircularProgressIndicator(color = MartiniGreen)
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(state.error ?: "No se pudo cargar la receta", color = MartiniText)
                    Button(
                        onClick = { academiaViewModel.cargarDetalleReceta(recetaId, escalaSeleccionada) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MartiniGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Reintentar", color = Color.White)
                    }
                    TextButton(onClick = onVolverClick) {
                        Text("Volver", color = MartiniGreen)
                    }
                }
            }
        }
        return
    }

    val completarTallerActual: () -> Unit = {
        if (!sesionActiva) {
            onNecesitaSesion()
        } else if (esRecetaLocal) {
            ProgresoLocalMartini.marcarCompletada(context, recetaId)
            val cat = recetaUi.categoriaNombre ?: "esta especialidad"
            feedbackMensaje = "¡Taller completado! Revisa tu progreso en Certificados para desbloquear el certificado de $cat."
        } else {
            academiaViewModel.registrarProgreso(
                recetaId = recetaUi.id,
                porcentajeVisto = 100,
                marcarCompletada = true
            ) { _, msg ->
                feedbackMensaje = msg
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MartiniCream)
            .nestedScroll(nestedScrollConnection)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(currentVideoHeight)
                .background(Color.Black)
        ) {
            if (exoPlayer != null && !pantallaCompleta) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = mostrarControlesNativos
                        }
                    },
                    update = { playerView ->
                        playerView.player = exoPlayer
                        playerView.useController = mostrarControlesNativos
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (pantallaCompleta) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Reproduciendo en pantalla completa...", color = Color.White, fontSize = 13.sp)
                }
            } else if (state.cargandoVideoUrl) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MartiniGold)
                }
            } else {
                if (!recetaUi.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = recetaUi.thumbnailUrl,
                        contentDescription = recetaUi.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Video no disponible", color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            IconButton(
                onClick = onVolverClick,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(8.dp)
                    .size(36.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = Color.White, modifier = Modifier.size(19.dp))
            }

            if (exoPlayer != null) {
                IconButton(
                    onClick = { pantallaCompleta = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp)
                        .size(36.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Fullscreen, "Pantalla completa", tint = Color.White, modifier = Modifier.size(21.dp))
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MartiniGold.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = (recetaUi.categoriaNombre ?: "ACADEMIA").uppercase(),
                                color = MartiniDarkGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (yaCompletada) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF2E7D32).copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "COMPLETADO",
                                        color = Color(0xFF2E7D32),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (recetaUi.duracionTexto.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Rounded.Schedule, null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(recetaUi.duracionTexto, color = Color.Gray, fontSize = 12.sp)
                        }
                        if (!recetaUi.rendimientoBase.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(Icons.Rounded.Restaurant, null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(recetaUi.rendimientoBase, color = Color.Gray, fontSize = 12.sp)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = recetaUi.titulo,
                            color = MartiniText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (!esRecetaLocal) {
                            IconButton(
                                onClick = {
                                    if (!sesionActiva) onNecesitaSesion()
                                    else academiaViewModel.toggleFavorito(recetaUi.id)
                                }
                            ) {
                                Icon(
                                    imageVector = if (esFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorito",
                                    tint = if (esFav) Color(0xFFD94848) else MartiniGreen
                                )
                            }
                        }
                    }

                    if (!recetaUi.descripcion.isNullOrBlank()) {
                        Text(
                            text = recetaUi.descripcion,
                            color = Color.Gray,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Escalador de gramajes (Rendimiento ${formatearCantidad(escalaSeleccionada)}x)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MartiniDarkGreen
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EscalasDisponibles.forEach { factor ->
                                FilterChip(
                                    selected = escalaSeleccionada == factor,
                                    onClick = { escalaSeleccionada = factor },
                                    label = {
                                        Text(
                                            text = "${formatearCantidad(factor)}x",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MartiniDarkGreen,
                                        selectedLabelColor = MartiniGold
                                    )
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            exoPlayer?.pause()
                            modoTallerActivo = true
                        },
                        enabled = recetaUi.pasos.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MartiniDarkGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MartiniGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (yaCompletada) "Repasar en Modo Taller" else "Iniciar Modo Taller (Paso a paso)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (!sesionActiva) onNecesitaSesion()
                            else mostrarDialogoCotizacion = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, MartiniGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MartiniGreen)
                    ) {
                        Icon(Icons.Rounded.RequestQuote, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cotizar insumos (${formatearCantidad(escalaSeleccionada)}x)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    if (!yaCompletada) {
                        Text(
                            text = "Completa todos los pasos en el Modo Taller para acreditar esta receta hacia tu certificado.",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }

                    feedbackMensaje?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MartiniGold.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = MartiniDarkGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            stickyHeader {
                TabRow(
                    selectedTabIndex = tabSeleccionada,
                    containerColor = Color.White,
                    contentColor = MartiniDarkGreen,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[tabSeleccionada]),
                            color = MartiniGold,
                            height = 3.dp
                        )
                    }
                ) {
                    Tab(
                        selected = tabSeleccionada == 0,
                        onClick = { tabSeleccionada = 0 },
                        text = {
                            Text(
                                "Ingredientes (${recetaUi.ingredientes.size})",
                                color = MartiniDarkGreen,
                                fontWeight = if (tabSeleccionada == 0) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                    Tab(
                        selected = tabSeleccionada == 1,
                        onClick = { tabSeleccionada = 1 },
                        text = {
                            Text(
                                "Preparación (${recetaUi.pasos.size})",
                                color = MartiniDarkGreen,
                                fontWeight = if (tabSeleccionada == 1) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (tabSeleccionada == 0) {
                itemsIndexed(recetaUi.ingredientes, key = { _, item -> item.id }) { _, ingrediente ->
                    val marcado = ingredientesMarcados[ingrediente.id] == true

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .clickable { ingredientesMarcados[ingrediente.id] = !marcado },
                        shape = RoundedCornerShape(12.dp),
                        color = if (marcado) Color.White.copy(alpha = 0.6f) else Color.White,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = marcado,
                                onCheckedChange = { ingredientesMarcados[ingrediente.id] = it },
                                colors = CheckboxDefaults.colors(checkedColor = MartiniGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ingrediente.texto,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (marcado) Color.Gray else MartiniText,
                                    textDecoration = if (marcado) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (!ingrediente.subtitulo.isNullOrBlank()) {
                                    Text(
                                        text = ingrediente.subtitulo,
                                        fontSize = 11.sp,
                                        color = MartiniGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(recetaUi.pasos, key = { _, item -> item.id }) { index, paso ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MartiniDarkGreen,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${if (paso.numeroPaso > 0) paso.numeroPaso else index + 1}",
                                        color = MartiniGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = paso.instruccion,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = MartiniText
                                )
                                if (paso.tiempoEstimadoMin != null && paso.tiempoEstimadoMin > 0) {
                                    Text(
                                        text = "Tiempo estimado: ${paso.tiempoEstimadoMin} min",
                                        fontSize = 11.sp,
                                        color = MartiniGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pantallaCompleta && exoPlayer != null) {
        Dialog(
            onDismissRequest = { pantallaCompleta = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .align(Alignment.Center)
                )

                IconButton(
                    onClick = { pantallaCompleta = false },
                    modifier = Modifier
                        .padding(top = 48.dp, start = 16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(Icons.Rounded.FullscreenExit, "Salir de pantalla completa", tint = Color.White)
                }
            }
        }
    }

    if (modoTallerActivo && recetaUi.pasos.isNotEmpty()) {
        ModoTallerDialog(
            receta = recetaUi,
            escalaActual = escalaSeleccionada,
            onCerrar = { modoTallerActivo = false },
            onFinalizar = {
                modoTallerActivo = false
                completarTallerActual()
            }
        )
    }

    if (mostrarDialogoCotizacion) {
        CotizacionDialog(
            recetaTitulo = recetaUi.titulo,
            factorEscala = escalaSeleccionada,
            onDismiss = { mostrarDialogoCotizacion = false },
            onEnviar = { rut, telefono, comentario ->
                if (esRecetaLocal) {
                    ProgresoLocalMartini.crearCotizacionLocal(
                        context = context,
                        recetaTitulo = recetaUi.titulo,
                        factorEscala = escalaSeleccionada,
                        telefonoContacto = telefono,
                        rutEmpresa = rut,
                        comentario = comentario,
                        cantidadInsumos = recetaUi.ingredientes.size,
                        solicitanteNombre = nombreUsuario,
                        solicitanteCorreo = correoUsuario
                    )
                    mostrarDialogoCotizacion = false
                    feedbackMensaje = "Solicitud de cotización registrada. Puedes revisarla en Perfil > Mis Cotizaciones."
                } else {
                    academiaViewModel.crearCotizacion(
                        recetaId = recetaUi.id,
                        telefonoContacto = telefono,
                        rutEmpresa = rut.ifBlank { null },
                        factorEscala = escalaSeleccionada,
                        comentario = comentario.ifBlank { null }
                    ) { ok, msg ->
                        feedbackMensaje = msg
                        if (ok) mostrarDialogoCotizacion = false
                    }
                }
            }
        )
    }
}

private fun formatearTextoIngrediente(item: IngredienteItemResponse): String {
    val cant = formatearCantidad(item.cantidadEscalada ?: item.cantidadBase)
    val unidad = item.unidad.orEmpty()
    val prefijo = listOf(cant, unidad).filter { it.isNotBlank() }.joinToString(" ")
    return if (prefijo.isNotBlank()) "$prefijo de ${item.nombreIngrediente}" else item.nombreIngrediente
}

@Composable
private fun CotizacionDialog(
    recetaTitulo: String,
    factorEscala: Double,
    onDismiss: () -> Unit,
    onEnviar: (rut: String, telefono: String, comentario: String) -> Unit
) {
    var rutEmpresa by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var comentario by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }

    val campoColores = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MartiniText,
        unfocusedTextColor = MartiniText,
        cursorColor = MartiniGreen,
        focusedBorderColor = MartiniGreen,
        unfocusedBorderColor = Color(0xFFBDB6A8),
        focusedLabelColor = MartiniGreen,
        unfocusedLabelColor = Color(0xFF5A5751),
        focusedPlaceholderColor = Color(0xFF8C8881),
        unfocusedPlaceholderColor = Color(0xFF8C8881),
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text("Cotizar insumos Martini", fontWeight = FontWeight.Bold, color = MartiniDarkGreen)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$recetaTitulo • Escala ${formatearCantidad(factorEscala)}x",
                    fontSize = 13.sp,
                    color = MartiniGreen,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = rutEmpresa,
                    onValueChange = { rutEmpresa = it },
                    label = { Text("RUT Empresa (opcional)") },
                    singleLine = true,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telefono,
                    onValueChange = {
                        telefono = it
                        errorLocal = null
                    },
                    label = { Text("Teléfono de contacto *") },
                    placeholder = { Text("+56 9 ...") },
                    singleLine = true,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comentario,
                    onValueChange = { comentario = it },
                    label = { Text("Comentario o fecha estimada") },
                    maxLines = 3,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )
                errorLocal?.let {
                    Text(it, color = Color(0xFFD32F2F), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (telefono.isBlank()) {
                        errorLocal = "Ingresa un teléfono de contacto."
                    } else {
                        onEnviar(rutEmpresa.trim(), telefono.trim(), comentario.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MartiniGreen,
                    contentColor = Color.White
                )
            ) {
                Text("Enviar solicitud", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Color.Gray) }
        }
    )
}

@Composable
private fun ModoTallerDialog(
    receta: RecetaDetalleUi,
    escalaActual: Double,
    onCerrar: () -> Unit,
    onFinalizar: () -> Unit
) {
    val view = LocalView.current
    var pasoActual by remember { mutableIntStateOf(0) }
    var verIngredientesRapido by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MartiniDarkGreen)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MODO TALLER • ESCALA ${formatearCantidad(escalaActual)}X",
                        color = MartiniGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = receta.titulo,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onCerrar,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.12f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Close, "Salir del Modo Taller", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { (pasoActual + 1).toFloat() / receta.pasos.size.coerceAtLeast(1).toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MartiniGold,
                trackColor = Color.White.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MartiniCream)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MartiniDarkGreen
                        ) {
                            Text(
                                text = "PASO ${pasoActual + 1} DE ${receta.pasos.size}",
                                color = MartiniGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        TextButton(onClick = { verIngredientesRapido = !verIngredientesRapido }) {
                            Icon(
                                imageVector = if (verIngredientesRapido) Icons.Rounded.MenuBook else Icons.Rounded.Kitchen,
                                contentDescription = null,
                                tint = MartiniGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (verIngredientesRapido) "Ver paso" else "Ingredientes",
                                color = MartiniGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (verIngredientesRapido) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Ingredientes (${formatearCantidad(escalaActual)}x)",
                                    color = MartiniDarkGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                receta.ingredientes.forEach { ing ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Text("•", color = MartiniGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = ing.texto, color = MartiniText, fontSize = 15.sp, lineHeight = 22.sp)
                                    }
                                }
                            }
                        } else {
                            AnimatedContent(
                                targetState = pasoActual,
                                label = "paso_taller"
                            ) { idx ->
                                val paso = receta.pasos[idx]
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = paso.instruccion,
                                        color = MartiniText,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 30.sp
                                    )
                                    if (paso.tiempoEstimadoMin != null && paso.tiempoEstimadoMin > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MartiniGold.copy(alpha = 0.22f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Icon(Icons.Rounded.Timer, null, tint = MartiniDarkGreen, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Tiempo estimado: ${paso.tiempoEstimadoMin} min",
                                                    color = MartiniDarkGreen,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pasoActual > 0) {
                            OutlinedButton(
                                onClick = { pasoActual-- },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, MartiniGreen),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MartiniGreen)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Anterior", fontWeight = FontWeight.Bold)
                            }
                        }

                        val esUltimoPaso = pasoActual >= receta.pasos.lastIndex
                        Button(
                            onClick = {
                                if (esUltimoPaso) onFinalizar()
                                else pasoActual++
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (esUltimoPaso) MartiniGold else MartiniDarkGreen,
                                contentColor = if (esUltimoPaso) MartiniDarkGreen else Color.White
                            )
                        ) {
                            Text(
                                text = if (esUltimoPaso) "Finalizar taller" else "Siguiente",
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (esUltimoPaso) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}