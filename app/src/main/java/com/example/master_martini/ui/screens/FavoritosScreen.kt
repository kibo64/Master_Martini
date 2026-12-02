package com.example.master_martini.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.master_martini.viewmodel.AcademiaViewModel

private val FavGreen = Color(0xFF244D3B)
private val FavDarkGreen = Color(0xFF18372B)
private val FavGold = Color(0xFFD9AD50)
private val FavCream = Color(0xFFFAF7F0)
private val FavBorder = Color(0xFFE6E0D4)

@Composable
fun FavoritosScreen(
    academiaViewModel: AcademiaViewModel,
    sesionActiva: Boolean,
    onVolverClick: () -> Unit,
    onExplorarClick: () -> Unit,
    onRecetaClick: (Long) -> Unit,
    onNecesitaSesion: () -> Unit
) {
    val state by academiaViewModel.uiState.collectAsState()
    val completadasIds = remember(state.progresos) {
        state.progresos.filter { it.completada }.map { it.recetaId }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FavCream)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FavDarkGreen)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolverClick) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = Color.White)
            }
            Column {
                Text(
                    text = "Mis Favoritos",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (sesionActiva) {
                    Text(
                        text = "${state.favoritos.size} recetas guardadas",
                        color = FavGold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        when {
            !sesionActiva -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, FavBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, null, tint = FavGold, modifier = Modifier.size(44.dp))
                            Text(
                                text = "Inicia sesión para guardar favoritos",
                                color = FavDarkGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Tus recetas favoritas se sincronizan con tu cuenta en cualquier dispositivo.",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onNecesitaSesion,
                                colors = ButtonDefaults.buttonColors(containerColor = FavGreen,contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Iniciar sesión", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            state.cargandoFavoritos && state.favoritos.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FavGreen)
                }
            }

            state.favoritos.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.FavoriteBorder, null, tint = FavGold, modifier = Modifier.size(56.dp))
                        Text(
                            text = "Aún no tienes favoritos",
                            color = FavDarkGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Explora la biblioteca y guarda tus preparaciones favoritas para acceder rápido.",
                            color = Color.Gray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onExplorarClick,
                            colors = ButtonDefaults.buttonColors(containerColor = FavGreen,
                                contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Explorar Biblioteca", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.favoritos, key = { it.id }) { receta ->
                        RecetaCatalogoCard(
                            receta = receta,
                            esFavorito = true,
                            estaCompletada = receta.id in completadasIds,
                            onClick = { onRecetaClick(receta.id) },
                            onToggleFavorito = { academiaViewModel.toggleFavorito(receta.id) }
                        )
                    }
                }
            }
        }
    }
}