package com.example.master_martini.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.master_martini.network.dto.RecetaResponse
import com.example.master_martini.viewmodel.AcademiaViewModel
import com.example.master_martini.viewmodel.formatearDuracion

private val BibGreen = Color(0xFF244D3B)
private val BibDarkGreen = Color(0xFF18372B)
private val BibGold = Color(0xFFD9AD50)
private val BibCream = Color(0xFFFAF7F0)
private val BibText = Color(0xFF302D28)
private val BibBorder = Color(0xFFE6E0D4)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibliotecaScreen(
    categoriaInicialId: Long = -1L,
    academiaViewModel: AcademiaViewModel,
    sesionActiva: Boolean,
    onVolverClick: () -> Unit,
    onFavoritosClick: () -> Unit,
    onRecetaClick: (Long) -> Unit,
    onNecesitaSesion: () -> Unit
) {
    val state by academiaViewModel.uiState.collectAsState()
    var categoriaSeleccionadaId by remember(categoriaInicialId) {
        mutableStateOf(if (categoriaInicialId > 0L) categoriaInicialId else null)
    }
    var busqueda by remember { mutableStateOf("") }

    LaunchedEffect(categoriaSeleccionadaId) {
        academiaViewModel.cargarRecetas(categoriaSeleccionadaId)
    }

    val completadasIds = remember(state.progresos) {
        state.progresos.filter { it.completada }.map { it.recetaId }.toSet()
    }
    val categoriasActivas = remember(state.categorias) {
        state.categorias.filter { it.activa != false }.sortedBy { it.orden ?: Int.MAX_VALUE }
    }

    val recetasFiltradas = remember(state.recetas, busqueda, categoriaSeleccionadaId) {
        val q = busqueda.trim().lowercase()
        state.recetas.filter { r ->
            val coincideCat = categoriaSeleccionadaId == null || r.categoriaId == categoriaSeleccionadaId
            val coincideTexto = q.isEmpty() ||
                    r.titulo.lowercase().contains(q) ||
                    (r.descripcion?.lowercase()?.contains(q) == true) ||
                    (r.categoriaNombre?.lowercase()?.contains(q) == true)
            coincideCat && coincideTexto
        }
    }

    val nombreCatSeleccionada = remember(categoriaSeleccionadaId, categoriasActivas) {
        categoriasActivas.find { it.id == categoriaSeleccionadaId }?.nombre
    }

    val usarRespaldoLocal = !state.cargandoRecetas && state.recetas.isEmpty()

    val videosLocalesFiltrados = remember(busqueda, nombreCatSeleccionada) {
        val q = busqueda.trim().lowercase()
        videosMartini.filter { v ->
            val coincideCat = nombreCatSeleccionada == null ||
                    normalizarTexto(v.categoria) == normalizarTexto(nombreCatSeleccionada)
            val coincideTexto = q.isEmpty() ||
                    v.titulo.lowercase().contains(q) ||
                    v.descripcion.lowercase().contains(q) ||
                    v.categoria.lowercase().contains(q)
            coincideCat && coincideTexto
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BibCream)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BibDarkGreen)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onVolverClick) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = Color.White)
                }
                Text(
                    text = "Biblioteca Técnica",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onFavoritosClick) {
                    Icon(Icons.Rounded.Favorite, "Favoritos", tint = BibGold)
                }
            }

            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                placeholder = { Text("Buscar recetas, técnicas o categorías...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = BibGreen) },
                trailingIcon = {
                    if (busqueda.isNotEmpty()) {
                        IconButton(onClick = { busqueda = "" }) {
                            Icon(Icons.Rounded.Close, "Limpiar", tint = Color.Gray)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = BibGold,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = categoriaSeleccionadaId == null,
                    onClick = { categoriaSeleccionadaId = null },
                    label = { Text("Todas", fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BibDarkGreen,
                        selectedLabelColor = BibGold
                    )
                )
            }
            items(categoriasActivas, key = { it.id }) { cat ->
                FilterChip(
                    selected = categoriaSeleccionadaId == cat.id,
                    onClick = { categoriaSeleccionadaId = cat.id },
                    label = { Text(cat.nombre, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BibDarkGreen,
                        selectedLabelColor = BibGold
                    )
                )
            }
        }

        if (state.cargandoRecetas && state.recetas.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BibGreen)
            }
        } else if (usarRespaldoLocal) {
            if (videosLocalesFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No se encontraron talleres en esta categoría.", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(videosLocalesFiltrados, key = { it.url }) { video ->
                        val indexOriginal = videosMartini.indexOf(video)
                        VideoLocalCard(
                            video = video,
                            onClick = { onRecetaClick(-(indexOriginal + 1L)) }
                        )
                    }
                }
            }
        } else if (recetasFiltradas.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.VideoLibrary, null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("No se encontraron talleres", fontWeight = FontWeight.Bold, color = BibDarkGreen)
                    Text("Prueba cambiando de categoría o limpiando la búsqueda.", color = Color.Gray, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(recetasFiltradas, key = { it.id }) { receta ->
                    RecetaCatalogoCard(
                        receta = receta,
                        esFavorito = receta.id in state.favoritosIds,
                        estaCompletada = receta.id in completadasIds,
                        onClick = { onRecetaClick(receta.id) },
                        onToggleFavorito = {
                            if (!sesionActiva) onNecesitaSesion()
                            else academiaViewModel.toggleFavorito(receta.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun RecetaCatalogoCard(
    receta: RecetaResponse,
    esFavorito: Boolean,
    estaCompletada: Boolean,
    onClick: () -> Unit,
    onToggleFavorito: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BibBorder),
        shadowElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .background(BibDarkGreen)
            ) {
                if (!receta.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = receta.thumbnailUrl,
                        contentDescription = receta.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = BibGold,
                        modifier = Modifier.size(46.dp).align(Alignment.Center)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BibDarkGreen.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        text = (receta.categoriaNombre ?: "Academia").uppercase(),
                        color = BibGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onToggleFavorito,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .background(Color.White.copy(alpha = 0.92f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (esFavorito) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = if (esFavorito) Color(0xFFD94848) else BibGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (estaCompletada) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF2E7D32),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Completada", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = receta.titulo,
                    color = BibText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!receta.descripcion.isNullOrBlank()) {
                    Text(
                        text = receta.descripcion,
                        color = Color.Gray,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val duracionTexto = formatearDuracion(receta.duracionSeg)
                    if (duracionTexto.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, null, tint = BibGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(duracionTexto, fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    if (!receta.nivel.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.School, null, tint = BibGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(receta.nivel, fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    if (!receta.rendimientoBase.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Restaurant, null, tint = BibGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(receta.rendimientoBase, fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun normalizarTexto(texto: String): String =
    java.text.Normalizer.normalize(texto.trim().lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")

@Composable
private fun VideoLocalCard(
    video: VideoMartini,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BibBorder),
        shadowElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .background(BibDarkGreen)
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BibDarkGreen.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        text = video.categoria.uppercase(),
                        color = BibGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = video.titulo,
                    color = BibText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = video.descripcion,
                    color = Color.Gray,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, tint = BibGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(video.duracion, fontSize = 12.sp, color = Color.Gray)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.School, null, tint = BibGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(video.nivel, fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}