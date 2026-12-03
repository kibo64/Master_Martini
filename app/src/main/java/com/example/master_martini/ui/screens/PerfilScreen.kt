package com.example.master_martini.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.master_martini.viewmodel.AcademiaViewModel
import com.example.master_martini.viewmodel.RegistroViewModel

private val PerfilGreen = Color(0xFF244D3B)
private val PerfilDarkGreen = Color(0xFF18372B)
private val PerfilGold = Color(0xFFD9AD50)
private val PerfilCream = Color(0xFFFAF7F0)
private val PerfilBorder = Color(0xFFE6E0D4)

private data class CotizacionUiItem(
    val id: String,
    val tituloReceta: String,
    val estado: String,
    val factorEscala: Double?,
    val telefono: String?,
    val cantidadInsumos: Int,
    val fecha: String? = null,
    val montoEstimado: String? = null,
    val respuestaAdmin: String? = null
)

@Composable
fun PerfilScreen(
    viewModel: RegistroViewModel,
    academiaViewModel: AcademiaViewModel,
    onVolverClick: () -> Unit = {},
    onIrARegistroClick: () -> Unit = {},
    onIrALoginClick: () -> Unit = {},
    onIrACertificadosClick: () -> Unit = {},
    onIrAAdminClick: () -> Unit = {},
    onIrACrearRecetaClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val academiaState by academiaViewModel.uiState.collectAsState()
    val completadasLocales by ProgresoLocalMartini.completadasLocales.collectAsState()
    val certificadosLocales by ProgresoLocalMartini.certificadosLocales.collectAsState()
    val cotizacionesLocales by ProgresoLocalMartini.cotizacionesLocales.collectAsState()
    val cotizacionesGlobales by ProgresoLocalMartini.cotizacionesGlobales.collectAsState()
    val context = LocalContext.current
    var mostrarCotizaciones by remember { mutableStateOf(false) }

    val esAdmin = remember(uiState.rol, uiState.correo) {
        val r = uiState.rol.trim().uppercase()
        r == "ADMIN" || r == "ADMINISTRADOR" || r == "ROLE_ADMIN" ||
                uiState.correo.trim().lowercase().startsWith("admin@")
    }
    val pendientesAdmin = remember(cotizacionesGlobales) {
        cotizacionesGlobales.count { it.estado.equals("PENDIENTE", ignoreCase = true) }
    }

    LaunchedEffect(Unit) {
        ProgresoLocalMartini.cargar(context)
        ProgresoLocalMartini.cargarCotizacionesGlobales(context)
        academiaViewModel.cargarRecetas(null)
    }

    val titulosCompletadas = remember(academiaState.progresos, completadasLocales) {
        val deBackend = academiaState.progresos
            .filter { it.completada }
            .map { it.recetaTitulo ?: "Receta #${it.recetaId}" }
        val deLocal = completadasLocales
            .sortedByDescending { it }
            .mapNotNull { idLocal ->
                val idx = (-idLocal - 1L).toInt()
                videosMartini.getOrNull(idx)?.titulo
            }
        (deBackend + deLocal).distinct()
    }

    val totalCompletadas = titulosCompletadas.size
    val totalCatalogo = remember(academiaState.recetas, totalCompletadas) {
        val base = academiaState.recetas.size + videosMartini.size
        base.coerceAtLeast(totalCompletadas.coerceAtLeast(1))
    }

    val totalCertificados = academiaState.certificados.size + certificadosLocales.size

    val todasLasCotizaciones = remember(academiaState.cotizaciones, cotizacionesLocales) {
        val deBackend = academiaState.cotizaciones.map { cot ->
            CotizacionUiItem(
                id = "b_${cot.id}",
                tituloReceta = cot.recetaTitulo ?: "Receta #${cot.recetaId}",
                estado = (cot.estado ?: "PENDIENTE").uppercase(),
                factorEscala = cot.factorEscala,
                telefono = cot.telefonoContacto,
                cantidadInsumos = cot.detalles.size
            )
        }
        val deLocal = cotizacionesLocales.map { cot ->
            CotizacionUiItem(
                id = cot.id,
                tituloReceta = cot.recetaTitulo,
                estado = cot.estado.uppercase(),
                factorEscala = cot.factorEscala,
                telefono = cot.telefonoContacto,
                cantidadInsumos = cot.cantidadInsumos,
                fecha = cot.fecha,
                montoEstimado = cot.montoEstimado.takeIf { it.isNotBlank() },
                respuestaAdmin = cot.respuestaAdmin.takeIf { it.isNotBlank() }
            )
        }
        deBackend + deLocal
    }

    val rangoTecnico = when {
        totalCompletadas >= 6 -> "Maestro Artesano Martini"
        totalCompletadas >= 3 -> "Especialista Técnico"
        totalCompletadas >= 1 -> "Pastelero en Formación"
        else -> "Emprendedor Asociado"
    }

    val bitmap = remember(uiState.fotoUri) {
        uiState.fotoUri?.let { uri ->
            try {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)?.asImageBitmap()
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PerfilCream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Mi Perfil",
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = PerfilGreen
        )

        if (!uiState.sesionActiva) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, PerfilBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PerfilGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, PerfilGold.copy(alpha = 0.45f)),
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = PerfilGold,
                                modifier = Modifier.size(52.dp)
                            )
                        }
                    }

                    Text(
                        text = "Bienvenido a Master Martini",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = PerfilDarkGreen,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Inicia sesión o crea una cuenta para registrar tu progreso técnico, cotizaciones y certificados.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onIrALoginClick,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PerfilGreen),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Iniciar sesión", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onIrARegistroClick,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        border = BorderStroke(1.5.dp, PerfilGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PerfilGreen),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Crear cuenta", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PerfilBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF4F5F0))
                            .border(2.dp, PerfilGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = "Foto de perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = PerfilGreen,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.nombre,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = PerfilDarkGreen
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.correo,
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PerfilGold.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = rangoTecnico.uppercase(),
                                color = PerfilDarkGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (esAdmin) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = PerfilDarkGreen,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, PerfilGold),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onIrAAdminClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PerfilGold.copy(alpha = 0.22f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = PerfilGold)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PANEL DE ADMINISTRACIÓN",
                                    color = PerfilGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = if (pendientesAdmin > 0) {
                                        "Gestionar cotizaciones ($pendientesAdmin pendientes)"
                                    } else {
                                        "Gestionar cotizaciones (${cotizacionesGlobales.size})"
                                    },
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = PerfilGold)
                        }
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, PerfilGreen),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onIrACrearRecetaClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PerfilGreen.copy(alpha = 0.12f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = PerfilGreen)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CATÁLOGO DE ACADEMIA",
                                    color = PerfilGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Crear nueva receta y subir video",
                                    color = PerfilDarkGreen,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = PerfilGreen)
                        }
                    }
                }
            }

            Surface(
                color = PerfilDarkGreen,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = PerfilGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Academia Técnica Martini",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "$totalCompletadas / $totalCatalogo",
                                    color = PerfilGold,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Talleres finalizados",
                                    color = PerfilCream.copy(alpha = 0.85f),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "${academiaState.favoritos.size}",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Recetas guardadas",
                                    color = PerfilCream.copy(alpha = 0.85f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (totalCompletadas.toFloat() / totalCatalogo.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = PerfilGold,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        strokeCap = StrokeCap.Round
                    )

                    if (titulosCompletadas.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Preparaciones completadas:",
                                color = PerfilGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            titulosCompletadas.take(5).forEach { titulo ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = PerfilGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = titulo,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Completa una preparación desde el Modo Taller para sumar certificaciones a tu perfil.",
                            color = PerfilCream.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Mi Academia",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    modifier = Modifier.padding(start = 4.dp)
                )
                MenuOptionRow(
                    icon = Icons.Rounded.WorkspacePremium,
                    title = "Certificados ($totalCertificados)",
                    iconColor = PerfilGold,
                    textColor = PerfilDarkGreen,
                    onClick = onIrACertificadosClick
                )
                MenuOptionRow(
                    icon = Icons.Rounded.RequestQuote,
                    title = "Mis Cotizaciones (${todasLasCotizaciones.size})",
                    iconColor = PerfilGreen,
                    textColor = PerfilDarkGreen,
                    onClick = { mostrarCotizaciones = true }
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ajustes y soporte",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    modifier = Modifier.padding(start = 4.dp)
                )
                MenuOptionRow(
                    icon = Icons.Rounded.Call,
                    title = "Hablar con un asesor",
                    iconColor = PerfilGreen,
                    textColor = PerfilDarkGreen,
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:+56912345678")
                        }
                        context.startActivity(intent)
                    }
                )
                MenuOptionRow(
                    icon = Icons.AutoMirrored.Rounded.ExitToApp,
                    title = "Cerrar sesión",
                    iconColor = Color(0xFFD32F2F),
                    textColor = Color(0xFFD32F2F),
                    showArrow = false,
                    onClick = {
                        viewModel.cerrarSesion(context) {
                            ProgresoLocalMartini.limpiarSesion()
                            academiaViewModel.limpiarDatosUsuario()
                            onVolverClick()
                        }
                    }
                )
            }
        }
    }

    if (mostrarCotizaciones) {
        MisCotizacionesDialog(
            cotizaciones = todasLasCotizaciones,
            onDismiss = { mostrarCotizaciones = false }
        )
    }
}

@Composable
private fun MisCotizacionesDialog(
    cotizaciones: List<CotizacionUiItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text("Mis Cotizaciones", fontWeight = FontWeight.Bold, color = PerfilDarkGreen)
        },
        text = {
            if (cotizaciones.isEmpty()) {
                Text(
                    text = "Todavía no has solicitado cotizaciones. Puedes pedir una entrando a cualquier receta y presionando el botón Cotizar.",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(cotizaciones, key = { it.id }) { cot ->
                        val tieneRespuesta = !cot.montoEstimado.isNullOrBlank() || !cot.respuestaAdmin.isNullOrBlank()

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PerfilCream,
                            border = BorderStroke(1.dp, if (tieneRespuesta) PerfilGold else PerfilBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cot.tituloReceta,
                                        fontWeight = FontWeight.Bold,
                                        color = PerfilDarkGreen,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (cot.estado == "COTIZADA") {
                                            PerfilGreen.copy(alpha = 0.16f)
                                        } else {
                                            PerfilGold.copy(alpha = 0.25f)
                                        }
                                    ) {
                                        Text(
                                            text = cot.estado,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (cot.estado == "COTIZADA") PerfilGreen else PerfilDarkGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Escala: ${formatearCantidad(cot.factorEscala)}x • Tel: ${cot.telefono ?: "-"}",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                                if (cot.cantidadInsumos > 0) {
                                    Text(
                                        text = "${cot.cantidadInsumos} insumos calculados",
                                        fontSize = 12.sp,
                                        color = PerfilGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (!cot.fecha.isNullOrBlank()) {
                                    Text(
                                        text = "Solicitada: ${cot.fecha}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }

                                if (tieneRespuesta) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, PerfilGold.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "RESPUESTA EJECUTIVO MASTER MARTINI",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = PerfilGreen
                                            )
                                            if (!cot.montoEstimado.isNullOrBlank()) {
                                                Text(
                                                    text = "Total estimado: ${cot.montoEstimado}",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = PerfilDarkGreen
                                                )
                                            }
                                            if (!cot.respuestaAdmin.isNullOrBlank()) {
                                                Text(
                                                    text = cot.respuestaAdmin,
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF302D28)
                                                )
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val texto = "Hola Master Martini, acepto mi cotización de ${cot.tituloReceta} (${formatearCantidad(cot.factorEscala)}x) por ${cot.montoEstimado.orEmpty()}."
                                            val uri = Uri.parse("https://wa.me/56912345678?text=${Uri.encode(texto)}")
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        },
                                        border = BorderStroke(1.dp, PerfilGreen),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PerfilGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Confirmar pedido por WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = PerfilGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun MenuOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    iconColor: Color,
    textColor: Color,
    showArrow: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PerfilBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = iconColor.copy(alpha = 0.1f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(icon, contentDescription = title, tint = iconColor, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                modifier = Modifier.weight(1f)
            )
            if (showArrow) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Ir",
                    tint = Color.LightGray,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}