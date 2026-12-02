package com.example.master_martini.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AdminGreen = Color(0xFF244D3B)
private val AdminDarkGreen = Color(0xFF18372B)
private val AdminGold = Color(0xFFD9AD50)
private val AdminCream = Color(0xFFFAF7F0)
private val AdminText = Color(0xFF302D28)
private val AdminBorder = Color(0xFFE6E0D4)

@Composable
fun AdminScreen(
    esAdmin: Boolean,
    nombreAdmin: String,
    onVolverClick: () -> Unit
) {
    val context = LocalContext.current
    val cotizacionesGlobales by ProgresoLocalMartini.cotizacionesGlobales.collectAsState()
    var filtroEstado by remember { mutableStateOf("TODAS") }
    var cotizacionSeleccionada by remember { mutableStateOf<CotizacionLocal?>(null) }
    var cotizacionAEliminar by remember { mutableStateOf<CotizacionLocal?>(null) }
    var totalCertificadosEmitidos by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        ProgresoLocalMartini.cargarCotizacionesGlobales(context)
        totalCertificadosEmitidos = ProgresoLocalMartini.contarCertificadosGlobales(context)
    }

    if (!esAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminCream)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = AdminDarkGreen, modifier = Modifier.size(48.dp))
                Text("Acceso exclusivo para Administradores", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AdminDarkGreen)
                Button(
                    onClick = onVolverClick,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminGreen, contentColor = Color.White)
                ) {
                    Text("Volver")
                }
            }
        }
        return
    }

    val pendientesCount = remember(cotizacionesGlobales) {
        cotizacionesGlobales.count { it.estado.equals("PENDIENTE", ignoreCase = true) }
    }
    val cotizadasCount = remember(cotizacionesGlobales) {
        cotizacionesGlobales.count { it.estado.equals("COTIZADA", ignoreCase = true) }
    }

    val listaFiltrada = remember(cotizacionesGlobales, filtroEstado) {
        if (filtroEstado == "TODAS") cotizacionesGlobales
        else cotizacionesGlobales.filter { it.estado.equals(filtroEstado, ignoreCase = true) }
    }

    fun contactarClienteWhatsApp(cot: CotizacionLocal) {
        val digitos = cot.telefonoContacto.filter { it.isDigit() }
        val numeroWa = when {
            digitos.startsWith("56") && digitos.length >= 11 -> digitos
            digitos.length == 9 && digitos.startsWith("9") -> "56$digitos"
            else -> digitos
        }
        val mensaje = buildString {
            appendLine("Hola ${cot.solicitanteNombre.ifBlank { "Cliente" }}, te escribimos de Master Martini respecto a tu cotización:")
            appendLine("• Receta: ${cot.recetaTitulo} (${formatearCantidad(cot.factorEscala)}x)")
            if (cot.montoEstimado.isNotBlank()) appendLine("• Total estimado: ${cot.montoEstimado}")
            if (cot.respuestaAdmin.isNotBlank()) appendLine("• Detalle: ${cot.respuestaAdmin}")
        }
        val uri = if (numeroWa.isNotBlank()) {
            Uri.parse("https://wa.me/$numeroWa?text=${Uri.encode(mensaje)}")
        } else {
            Uri.parse("https://wa.me/?text=${Uri.encode(mensaje)}")
        }
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminCream)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AdminDarkGreen)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onVolverClick) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PANEL EJECUTIVO B2B",
                        color = AdminGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "Gestión de Cotizaciones",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AdminGold.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = nombreAdmin.ifBlank { "Admin" },
                        color = AdminGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminKpiCard(
                    valor = pendientesCount.toString(),
                    etiqueta = "Pendientes",
                    destacado = pendientesCount > 0,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    valor = cotizadasCount.toString(),
                    etiqueta = "Cotizadas",
                    destacado = false,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    valor = totalCertificadosEmitidos.toString(),
                    etiqueta = "Certificados",
                    destacado = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }


        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filtros = listOf(
                "TODAS" to "Todas (${cotizacionesGlobales.size})",
                "PENDIENTE" to "Pendientes ($pendientesCount)",
                "COTIZADA" to "Cotizadas ($cotizadasCount)",
                "CERRADA" to "Cerradas"
            )
            filtros.forEach { (clave, label) ->
                FilterChip(
                    selected = filtroEstado == clave,
                    onClick = { filtroEstado = clave },
                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AdminDarkGreen,
                        selectedLabelColor = AdminGold
                    )
                )
            }
        }

        if (listaFiltrada.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Inbox, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("Sin solicitudes en esta bandeja", fontWeight = FontWeight.Bold, color = AdminDarkGreen)
                    Text(
                        text = "Cuando un usuario solicite cotizar insumos desde una receta, aparecerá aquí para que puedas responderle.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(listaFiltrada, key = { it.id }) { cot ->
                    CotizacionAdminCard(
                        cot = cot,
                        onResponderClick = { cotizacionSeleccionada = cot },
                        onWhatsAppClick = { contactarClienteWhatsApp(cot) },
                        onEliminarClick = { cotizacionAEliminar = cot }
                    )
                }
            }
        }
    }


    cotizacionSeleccionada?.let { target ->
        ResponderCotizacionDialog(
            cotizacion = target,
            onDismiss = { cotizacionSeleccionada = null },
            onGuardar = { nuevoEstado, monto, respuesta ->
                ProgresoLocalMartini.responderCotizacionAdmin(
                    context = context,
                    cotizacionId = target.id,
                    nuevoEstado = nuevoEstado,
                    montoEstimado = monto,
                    respuestaAdmin = respuesta
                )
                cotizacionSeleccionada = null
            }
        )
    }


    cotizacionAEliminar?.let { target ->
        AlertDialog(
            onDismissRequest = { cotizacionAEliminar = null },
            containerColor = Color.White,
            title = { Text("Eliminar solicitud", fontWeight = FontWeight.Bold, color = AdminDarkGreen) },
            text = { Text("¿Eliminar la solicitud de ${target.recetaTitulo}?", color = AdminText) },
            confirmButton = {
                Button(
                    onClick = {
                        ProgresoLocalMartini.eliminarCotizacionAdmin(context, target.id)
                        cotizacionAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F), contentColor = Color.White)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { cotizacionAEliminar = null }) {
                    Text("Cancelar", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    valor: String,
    etiqueta: String,
    destacado: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (destacado) AdminGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
        border = if (destacado) BorderStroke(1.dp, AdminGold) else null
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = valor,
                color = AdminGold,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = etiqueta,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun CotizacionAdminCard(
    cot: CotizacionLocal,
    onResponderClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onEliminarClick: () -> Unit
) {
    val estadoUpper = cot.estado.uppercase()
    val badgeBg = when (estadoUpper) {
        "COTIZADA" -> AdminGreen.copy(alpha = 0.15f)
        "CERRADA" -> Color(0xFF455A64).copy(alpha = 0.15f)
        "RECHAZADA" -> Color(0xFFD32F2F).copy(alpha = 0.15f)
        else -> AdminGold.copy(alpha = 0.28f)
    }
    val badgeColor = when (estadoUpper) {
        "COTIZADA" -> AdminGreen
        "CERRADA" -> Color(0xFF37474F)
        "RECHAZADA" -> Color(0xFFC62828)
        else -> AdminDarkGreen
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(
            1.dp,
            if (estadoUpper == "PENDIENTE") AdminGold else AdminBorder
        ),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cot.recetaTitulo,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminDarkGreen,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Escala ${formatearCantidad(cot.factorEscala)}x • ${cot.cantidadInsumos} insumos • ${cot.fecha}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = estadoUpper,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = AdminBorder)


            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val clienteLabel = listOf(cot.solicitanteNombre, cot.solicitanteCorreo)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { "Cliente registrado" }

                Text(
                    text = "Solicitante: $clienteLabel",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AdminText
                )
                Text(
                    text = buildString {
                        append("Teléfono: ${cot.telefonoContacto}")
                        if (cot.rutEmpresa.isNotBlank()) append("  |  RUT: ${cot.rutEmpresa}")
                    },
                    fontSize = 12.5.sp,
                    color = AdminGreen,
                    fontWeight = FontWeight.Medium
                )
                if (cot.comentario.isNotBlank()) {
                    Text(
                        text = "Comentario cliente: \"${cot.comentario}\"",
                        fontSize = 12.5.sp,
                        color = Color.Gray
                    )
                }
            }


            if (cot.montoEstimado.isNotBlank() || cot.respuestaAdmin.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminCream,
                    border = BorderStroke(1.dp, AdminGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "COTIZACIÓN ENVIADA AL USUARIO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminGreen
                        )
                        if (cot.montoEstimado.isNotBlank()) {
                            Text(
                                text = "Valor total: ${cot.montoEstimado}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AdminDarkGreen
                            )
                        }
                        if (cot.respuestaAdmin.isNotBlank()) {
                            Text(
                                text = cot.respuestaAdmin,
                                fontSize = 12.5.sp,
                                color = AdminText
                            )
                        }
                    }
                }
            }


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onResponderClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminDarkGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, tint = AdminGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (estadoUpper == "PENDIENTE") "Cotizar y avisar" else "Editar respuesta",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onWhatsAppClick,
                    border = BorderStroke(1.dp, AdminGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminGreen),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = onEliminarClick,
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color(0xFFFFEBEE), CircleShape)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = Color(0xFFD32F2F), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ResponderCotizacionDialog(
    cotizacion: CotizacionLocal,
    onDismiss: () -> Unit,
    onGuardar: (estado: String, monto: String, respuesta: String) -> Unit
) {
    var estadoSel by remember(cotizacion.id) {
        mutableStateOf(if (cotizacion.estado == "PENDIENTE") "COTIZADA" else cotizacion.estado)
    }
    var montoInput by remember(cotizacion.id) { mutableStateOf(cotizacion.montoEstimado) }
    var respuestaInput by remember(cotizacion.id) { mutableStateOf(cotizacion.respuestaAdmin) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val campoColores = OutlinedTextFieldDefaults.colors(
        focusedTextColor = AdminText,
        unfocusedTextColor = AdminText,
        cursorColor = AdminGreen,
        focusedBorderColor = AdminGreen,
        unfocusedBorderColor = Color(0xFFBDB6A8),
        focusedLabelColor = AdminGreen,
        unfocusedLabelColor = Color(0xFF5A5751),
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Column {
                Text("Responder cotización", fontWeight = FontWeight.Bold, color = AdminDarkGreen, fontSize = 18.sp)
                Text(
                    text = "${cotizacion.recetaTitulo} (${formatearCantidad(cotizacion.factorEscala)}x)",
                    fontSize = 12.sp,
                    color = AdminGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("COTIZADA", "CERRADA", "RECHAZADA").forEach { est ->
                        FilterChip(
                            selected = estadoSel == est,
                            onClick = { estadoSel = est },
                            label = { Text(est, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminDarkGreen,
                                selectedLabelColor = AdminGold
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = montoInput,
                    onValueChange = {
                        montoInput = it
                        errorMsg = null
                    },
                    label = { Text("Monto total estimado (CLP)") },
                    placeholder = { Text("Ej: $48.900 + IVA") },
                    singleLine = true,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = respuestaInput,
                    onValueChange = {
                        respuestaInput = it
                        errorMsg = null
                    },
                    label = { Text("Mensaje para el cliente *") },
                    placeholder = { Text("Stock disponible, despacho en 24h...") },
                    maxLines = 3,
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )


                TextButton(
                    onClick = {
                        if (montoInput.isBlank()) montoInput = "$54.900"
                        respuestaInput = "Insumos Master Martini disponibles en bodega. Despacho en 24 hrs hábiles."
                        errorMsg = null
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AdminGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rellenar respuesta rápida", fontSize = 12.sp, color = AdminGreen, fontWeight = FontWeight.Bold)
                }

                errorMsg?.let {
                    Text(it, color = Color(0xFFD32F2F), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (respuestaInput.isBlank() && montoInput.isBlank()) {
                        errorMsg = "Ingresa al menos el monto o un mensaje para el cliente."
                    } else {
                        onGuardar(estadoSel, montoInput, respuestaInput)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminGreen, contentColor = Color.White)
            ) {
                Text("Enviar al cliente", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Gray)
            }
        }
    )
}