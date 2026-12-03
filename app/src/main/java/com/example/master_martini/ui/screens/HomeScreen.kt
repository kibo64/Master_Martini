package com.example.master_martini.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.master_martini.network.dto.CategoriaResponse
import com.example.master_martini.network.dto.RecetaResponse
import com.example.master_martini.viewmodel.AcademiaViewModel
import com.example.master_martini.viewmodel.formatearDuracion
import java.text.Normalizer
import java.util.Locale

private val HomeGreen = Color(0xFF244D3B)
private val HomeDarkGreen = Color(0xFF18372B)
private val HomeGold = Color(0xFFD9AD50)
private val HomeCream = Color(0xFFFAF7F0)
private val HomeText = Color(0xFF302D28)
private val HomeBorder = Color(0xFFE6E0D4)

internal fun formatearCantidad(valor: Double?): String {
    if (valor == null) return ""
    return if (valor % 1.0 == 0.0) {
        valor.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", valor).trimEnd('0').trimEnd('.')
    }
}

private data class TallerSugeridoUi(
    val especialidad: String,
    val titulo: String,
    val subtitulo: String,
    val categoriaId: Long
)

@Composable
fun HomeScreen(
    nombreUsuario: String,
    sesionActiva: Boolean,
    academiaViewModel: AcademiaViewModel,
    onRecetaClick: (Long) -> Unit,
    onBibliotecaClick: (Long) -> Unit,
    onFavoritosClick: () -> Unit,
    onCertificadosClick: () -> Unit,
    onRegistroClick: () -> Unit,
    onPerfilClick: () -> Unit
) {
    val context = LocalContext.current
    val state by academiaViewModel.uiState.collectAsState()
    val completadasLocales by ProgresoLocalMartini.completadasLocales.collectAsState()
    val certificadosLocales by ProgresoLocalMartini.certificadosLocales.collectAsState()

    LaunchedEffect(Unit) {
        ProgresoLocalMartini.cargar(context)
        academiaViewModel.cargarRecetas(null)
    }

    val categoriasActivas = remember(state.categorias) {
        state.categorias
            .filter { cat ->
                val nombreNorm = cat.nombre.trim().lowercase(Locale.getDefault())
                cat.activa != false && !nombreNorm.contains("food service")
            }
            .sortedBy { it.orden ?: Int.MAX_VALUE }
    }

    val completadasCount = remember(state.progresos, completadasLocales) {
        state.progresos.count { it.completada } + completadasLocales.size
    }
    val certificadosCount = remember(state.certificados, certificadosLocales) {
        state.certificados.size + certificadosLocales.size
    }

    val talleresSugeridos = remember(categoriasActivas) {
        fun idDe(palabra: String): Long =
            categoriasActivas.firstOrNull {
                Normalizer.normalize(it.nombre.lowercase(), Normalizer.Form.NFD)
                    .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                    .contains(palabra)
            }?.id ?: -1L

        listOf(
            TallerSugeridoUi(
                especialidad = "Chocolatería",
                titulo = "Templado y coberturas Ariba",
                subtitulo = "Técnica profesional • Insumos cotizables",
                categoriaId = idDe("chocolat")
            ),
            TallerSugeridoUi(
                especialidad = "Pastelería",
                titulo = "Cremas, rellenos y glaseados",
                subtitulo = "Estabilidad y rendimiento • Nivel técnico",
                categoriaId = idDe("pasteler")
            ),
            TallerSugeridoUi(
                especialidad = "Panadería",
                titulo = "Masas laminadas y horneado",
                subtitulo = "Escala para producción • Margarinas Martini",
                categoriaId = idDe("panader")
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeCream)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ACADEMIA MASTER MARTINI",
                        color = HomeGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Hola, $nombreUsuario",
                        color = HomeDarkGreen,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onFavoritosClick,
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Favoritos", tint = HomeGreen)
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onPerfilClick,
                    modifier = Modifier
                        .size(42.dp)
                        .background(HomeDarkGreen, CircleShape)
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = "Perfil", tint = HomeGold)
                }
            }
        }


        item {
            val destacada = state.recetaDestacada
            if (destacada != null) {
                RecetaDestacadaCard(
                    receta = destacada,
                    onClick = { onRecetaClick(destacada.id) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            } else {
                HeroAcademiaCard(
                    onExplorarClick = { onBibliotecaClick(-1L) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }


        item {
            if (sesionActiva) {
                val textoRecetas = if (completadasCount == 1) "receta completada" else "recetas completadas"
                val textoCerts = if (certificadosCount == 1) "certificado" else "certificados"

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onCertificadosClick() },
                    shape = RoundedCornerShape(18.dp),
                    color = HomeDarkGreen
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = HomeGold.copy(alpha = 0.2f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.WorkspacePremium, null, tint = HomeGold)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tu avance técnico",
                                color = HomeGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$completadasCount $textoRecetas • $certificadosCount $textoCerts",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = HomeGold)
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, HomeBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Certifica tus talleres",
                                color = HomeDarkGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Guarda favoritos, cotiza insumos y obtén certificados oficiales.",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onRegistroClick,
                            colors = ButtonDefaults.buttonColors(containerColor = HomeGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Unirme", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }


        if (categoriasActivas.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Especialidades",
                            color = HomeDarkGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ver todas",
                            color = HomeGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onBibliotecaClick(-1L) }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        categoriasActivas.take(3).forEach { cat ->
                            CategoriaChipCard(
                                categoria = cat,
                                onClick = { onBibliotecaClick(cat.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (state.recetas.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Talleres recientes",
                        color = HomeDarkGreen,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ir a biblioteca",
                        color = HomeGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onBibliotecaClick(-1L) }
                    )
                }
            }

            items(state.recetas.take(5), key = { "api_${it.id}" }) { receta ->
                RecetaMiniRow(
                    receta = receta,
                    onClick = { onRecetaClick(receta.id) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Empieza a practicar",
                    color = HomeDarkGreen,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (state.recetas.isEmpty()) {
                    Text(
                        text = "Ir a biblioteca",
                        color = HomeGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onBibliotecaClick(-1L) }
                    )
                }
            }
        }

        items(talleresSugeridos, key = { it.especialidad }) { sugerido ->
            TallerSugeridoRow(
                item = sugerido,
                onClick = { onBibliotecaClick(sugerido.categoriaId) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }


        item {
            BannerCotizacionB2B(
                onCotizarClick = { onBibliotecaClick(-1L) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }


        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onCertificadosClick() },
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, HomeBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HomeCream,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Verified, null, tint = HomeGreen)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Certificación oficial verificable",
                            color = HomeDarkGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Completa los talleres de una especialidad y descarga tu diploma PDF con código único.",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun HeroAcademiaCard(
    onExplorarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val drawableHero = remember { buscarDrawableCategoria(context, "Chocolatería") }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(195.dp)
            .clickable(onClick = onExplorarClick),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeDarkGreen)
        ) {
            if (drawableHero != 0) {
                Image(
                    painter = painterResource(id = drawableHero),
                    contentDescription = "Talleres Master Martini",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                HomeDarkGreen.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HomeGold
                ) {
                    Text(
                        text = "FORMACIÓN TÉCNICA B2B",
                        color = HomeDarkGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Domina las recetas y escala tu producción",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 23.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Explorar talleres",
                            color = HomeGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = HomeGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TallerSugeridoRow(
    item: TallerSugeridoUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val drawableId = remember(item.especialidad) {
        buscarDrawableCategoria(context, item.especialidad)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, HomeBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HomeDarkGreen),
                contentAlignment = Alignment.Center
            ) {
                if (drawableId != 0) {
                    Image(
                        painter = painterResource(id = drawableId),
                        contentDescription = item.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.PlayCircle, null, tint = HomeGold, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.especialidad.uppercase(),
                    color = HomeGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.titulo,
                    color = HomeText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitulo,
                    color = Color.Gray,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Color.Gray)
        }
    }
}

@Composable
private fun BannerCotizacionB2B(
    onCotizarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF3ECDD),
        border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = HomeDarkGreen,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.RequestQuote,
                            contentDescription = null,
                            tint = HomeGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "COTIZA INSUMOS PARA TU NEGOCIO",
                        color = HomeGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Calcula y pide directo a Master Martini",
                        color = HomeDarkGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "Abre cualquier receta, ajusta la escala (1x, 2x, 5x) y envía tu lista de insumos a un ejecutivo comercial para recibir precio mayorista.",
                color = HomeText,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
            Button(
                onClick = onCotizarClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HomeGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Elegir receta para cotizar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RecetaDestacadaCard(
    receta: RecetaResponse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(HomeDarkGreen)) {
            if (!receta.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = receta.thumbnailUrl,
                    contentDescription = receta.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.82f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HomeGold
                ) {
                    Text(
                        text = "DESTACADA • ${(receta.categoriaNombre ?: "ACADEMIA").uppercase()}",
                        color = HomeDarkGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = receta.titulo,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val duracionTexto = formatearDuracion(receta.duracionSeg)
                        if (duracionTexto.isNotBlank()) {
                            Icon(Icons.Rounded.Schedule, null, tint = HomeGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(duracionTexto, color = Color.White, fontSize = 12.sp)
                        }
                        if (!receta.nivel.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(Icons.Rounded.School, null, tint = HomeGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(receta.nivel, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun buscarDrawableCategoria(context: Context, nombreCategoria: String): Int {
    val limpio = Normalizer.normalize(nombreCategoria.trim().lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')

    val candidatos = listOf(
        limpio,
        "cat_$limpio",
        "img_$limpio",
        "categoria_$limpio"
    )
    for (nombre in candidatos) {
        val id = context.resources.getIdentifier(nombre, "drawable", context.packageName)
        if (id != 0) return id
    }
    return 0
}

@Composable
private fun CategoriaChipCard(
    categoria: CategoriaResponse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val drawableLocalId = remember(categoria.nombre) {
        buscarDrawableCategoria(context, categoria.nombre)
    }

    Surface(
        modifier = modifier
            .height(100.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = HomeDarkGreen,
        border = BorderStroke(1.dp, HomeBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                drawableLocalId != 0 -> {
                    Image(
                        painter = painterResource(id = drawableLocalId),
                        contentDescription = categoria.nombre,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                !categoria.imagenUrl.isNullOrBlank() && categoria.imagenUrl.startsWith("http") -> {
                    AsyncImage(
                        model = categoria.imagenUrl,
                        contentDescription = categoria.nombre,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
            Text(
                text = categoria.nombre,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun RecetaMiniRow(
    receta: RecetaResponse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, HomeBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HomeDarkGreen),
                contentAlignment = Alignment.Center
            ) {
                if (!receta.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = receta.thumbnailUrl,
                        contentDescription = receta.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.PlayCircle, null, tint = HomeGold, modifier = Modifier.size(30.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = (receta.categoriaNombre ?: "Taller").uppercase(),
                    color = HomeGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = receta.titulo,
                    color = HomeText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = listOf(formatearDuracion(receta.duracionSeg), receta.nivel ?: "Técnico")
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                Text(
                    text = sub,
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Color.Gray)
        }
    }
}