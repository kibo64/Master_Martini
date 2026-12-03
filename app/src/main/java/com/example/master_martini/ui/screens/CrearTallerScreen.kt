package com.example.master_martini.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.master_martini.network.dto.CrearIngredienteRequest
import com.example.master_martini.network.dto.CrearPasoRequest
import com.example.master_martini.network.dto.CrearRecetaRequest
import com.example.master_martini.viewmodel.AcademiaViewModel

@Composable
fun CrearTallerScreen(
    rolUsuario: String?,
    academiaViewModel: AcademiaViewModel,
    onTallerCreado: () -> Unit
) {

    if (!rolUsuario.equals("chef", ignoreCase = true)) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Text("Acceso solo para usuarios con rol Chef.")
        }
        return
    }

    val context = LocalContext.current
    val uiState by academiaViewModel.uiState.collectAsState()

    var titulo by remember { mutableStateOf("") }
    var videoUri by remember { mutableStateOf<Uri?>(null) }


    var ingNombre by remember { mutableStateOf("") }
    var ingCantidad by remember { mutableStateOf("") }
    var ingUnidad by remember { mutableStateOf("g") }
    val ingredientes = remember { mutableStateListOf<CrearIngredienteRequest>() }


    var pasoTexto by remember { mutableStateOf("") }
    val pasos = remember { mutableStateListOf<String>() }


    LaunchedEffect(Unit) {
        if (uiState.categorias.isEmpty()) academiaViewModel.cargarHome()
    }
    val categoriaId = uiState.categorias.firstOrNull()?.id ?: 1L


    val selectorVideo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> videoUri = uri }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Crear Taller", style = MaterialTheme.typography.headlineSmall)


        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it },
            label = { Text("Nombre del taller") },
            modifier = Modifier.fillMaxWidth()
        )


        Button(
            onClick = { selectorVideo.launch("video/*") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (videoUri == null) "Seleccionar video" else "Video seleccionado ✓ (Cambiar)")
        }

        HorizontalDivider()


        Text("Ingredientes", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ingNombre,
                onValueChange = { ingNombre = it },
                label = { Text("Ingrediente") },
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = ingCantidad,
                onValueChange = { ingCantidad = it },
                label = { Text("Cant.") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ingUnidad,
                onValueChange = { ingUnidad = it },
                label = { Text("Unid.") },
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedButton(onClick = {
            val cant = ingCantidad.replace(",", ".").toDoubleOrNull()
            if (ingNombre.isNotBlank() && cant != null) {
                ingredientes.add(
                    CrearIngredienteRequest(
                        nombreIngrediente = ingNombre.trim(),
                        cantidadBase = cant,
                        unidad = ingUnidad.trim().ifBlank { "u" },
                        orden = ingredientes.size + 1
                    )
                )
                ingNombre = ""
                ingCantidad = ""
            }
        }) {
            Text("+ Agregar ingrediente")
        }
        ingredientes.forEachIndexed { index, item ->
            Text("• ${item.nombreIngrediente}: ${item.cantidadBase} ${item.unidad}")
        }

        HorizontalDivider()


        Text("Instrucciones", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = pasoTexto,
            onValueChange = { pasoTexto = it },
            label = { Text("Escribe un paso") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = {
            if (pasoTexto.isNotBlank()) {
                pasos.add(pasoTexto.trim())
                pasoTexto = ""
            }
        }) {
            Text("+ Agregar paso")
        }
        pasos.forEachIndexed { index, texto ->
            Text("${index + 1}. $texto")
        }

        HorizontalDivider()


        if (uiState.subiendoReceta) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(uiState.estadoSubida ?: "Subiendo taller...")
        }

        Button(
            enabled = !uiState.subiendoReceta &&
                    titulo.isNotBlank() &&
                    videoUri != null &&
                    ingredientes.isNotEmpty() &&
                    pasos.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val request = CrearRecetaRequest(
                    titulo = titulo.trim(),
                    descripcion = null,
                    categoriaId = categoriaId,
                    nivel = "General",
                    duracionSeg = null,
                    rendimientoBase = null,
                    videoUrl = null,
                    ingredientes = ingredientes.mapIndexed { i, ing -> ing.copy(orden = i + 1) },
                    pasos = pasos.mapIndexed { i, texto ->
                        CrearPasoRequest(numeroPaso = i + 1, instruccion = texto)
                    }
                )

                academiaViewModel.subirVideoYCrearReceta(
                    rolUsuario = rolUsuario,
                    context = context,
                    videoUri = videoUri,
                    videoNombreArchivo = null,
                    videoContentType = null,
                    requestBase = request
                ) { ok, _, mensaje ->
                    Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                    if (ok) onTallerCreado()
                }
            }
        ) {
            Text("Crear Taller")
        }
    }
}