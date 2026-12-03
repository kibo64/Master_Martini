package com.example.master_martini.viewmodel

import com.example.master_martini.network.AcademiaApi
import com.example.master_martini.network.ApiResponse
import com.example.master_martini.network.dto.*
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class AcademiaViewModelApiTest {

    private val api = mockk<AcademiaApi>()
    private lateinit var viewModel: AcademiaViewModel

    @get:Rule
    val mainDispatcherRule = AcademiaMainDispatcherRule()

    @Before
    fun setup() {
        viewModel = AcademiaViewModel(api)
    }

    @Test
    fun cargarRecetas_debeGuardarRecetasCuandoRespuestaEsExitosa() = runTest {
        val receta = crearReceta()

        coEvery {
            api.listarRecetas(null)
        } returns respuestaExitosa(listOf(receta))

        viewModel.cargarRecetas()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.recetas.size)
        assertEquals(1L, viewModel.uiState.value.recetas[0].id)
        assertFalse(viewModel.uiState.value.cargandoRecetas)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun cargarRecetas_debeMostrarErrorCuandoRespuestaFalla() = runTest {
        coEvery {
            api.listarRecetas(null)
        } returns Response.success(
            ApiResponse<List<RecetaResponse>>(
                success = false,
                message = "Error al obtener recetas",
                data = null,
                error = null
            )
        )

        viewModel.cargarRecetas()
        advanceUntilIdle()

        assertEquals(
            "Error al obtener recetas",
            viewModel.uiState.value.error
        )
        assertFalse(viewModel.uiState.value.cargandoRecetas)
    }

    @Test
    fun cargarHome_debeGuardarCategoriasYRecetaDestacada() = runTest {
        val categoria = CategoriaResponse(
            id = 1,
            nombre = "Clásicos",
            imagenUrl = null,
            orden = 1,
            activa = true
        )

        val receta = crearReceta()

        coEvery {
            api.listarCategorias()
        } returns respuestaExitosa(listOf(categoria))

        coEvery {
            api.obtenerDestacada()
        } returns respuestaExitosa(receta)

        viewModel.cargarHome()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.categorias.size)
        assertEquals("Clásicos", viewModel.uiState.value.categorias[0].nombre)
        assertEquals(1L, viewModel.uiState.value.recetaDestacada?.id)
        assertFalse(viewModel.uiState.value.cargandoHome)
    }

    @Test
    fun cargarDetalleReceta_debeGuardarDetalleYEscala() = runTest {
        val receta = crearReceta().copy(
            factorEscalaAplicado = 2.0
        )

        coEvery {
            api.obtenerDetalleReceta(1L, 2.0)
        } returns respuestaExitosa(receta)

        viewModel.cargarDetalleReceta(1L, 2.0)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.recetaDetalle)
        assertEquals(1L, viewModel.uiState.value.recetaDetalle?.id)
        assertEquals(2.0, viewModel.uiState.value.escalaActual, 0.001)
        assertFalse(viewModel.uiState.value.cargandoDetalle)
    }

    @Test
    fun cargarFavoritos_debeGuardarListaEIds() = runTest {
        val receta = crearReceta()

        coEvery {
            api.misFavoritos()
        } returns respuestaExitosa(listOf(receta))

        viewModel.cargarFavoritos()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.favoritos.size)
        assertTrue(viewModel.uiState.value.favoritosIds.contains(1L))
        assertFalse(viewModel.uiState.value.cargandoFavoritos)
    }

    @Test
    fun toggleFavorito_debeAgregarRecetaAFavoritos() = runTest {
        val receta = crearReceta()
        var resultado = false
        var mensaje = ""

        coEvery {
            api.toggleFavorito(1L)
        } returns respuestaExitosa(FavoritoToggleResponse(true))

        coEvery {
            api.misFavoritos()
        } returns respuestaExitosa(listOf(receta))

        viewModel.toggleFavorito(1L) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertTrue(resultado)
        assertEquals("Agregado a favoritos.", mensaje)
        assertTrue(viewModel.uiState.value.favoritosIds.contains(1L))
    }

    @Test
    fun registrarProgreso_debeGuardarProgresoCorrectamente() = runTest {
        val progreso = ProgresoResponse(
            recetaId = 1L,
            recetaTitulo = "Martini clásico",
            porcentajeVisto = 100,
            completada = true,
            fechaCompletado = "2026-12-01"
        )

        var resultado = false
        var mensaje = ""

        coEvery {
            api.actualizarProgreso(
                1L,
                ProgresoRequest(100, true)
            )
        } returns respuestaExitosa(progreso)

        viewModel.registrarProgreso(1L) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertTrue(resultado)
        assertEquals("¡Receta completada!", mensaje)
        assertEquals(1, viewModel.uiState.value.progresos.size)
        assertTrue(viewModel.uiState.value.progresos[0].completada)
    }

    @Test
    fun crearCotizacion_debeRechazarTelefonoVacio() = runTest {
        var resultado = true
        var mensaje = ""

        viewModel.crearCotizacion(
            recetaId = 1L,
            telefonoContacto = " ",
            rutEmpresa = null,
            factorEscala = 1.0,
            comentario = null
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertFalse(resultado)
        assertEquals("Ingresa un teléfono de contacto.", mensaje)
    }

    @Test
    fun emitirCertificado_debeGuardarCertificado() = runTest {
        val certificado = crearCertificado()
        var resultado = false
        var mensaje = ""

        coEvery {
            api.emitirCertificado(
                CertificadoRequest(1L, "Alumno Prueba")
            )
        } returns respuestaExitosa(certificado)

        viewModel.emitirCertificado(
            categoriaId = 1L,
            nombreAlumno = " Alumno Prueba "
        ) { exito, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertTrue(resultado)
        assertTrue(mensaje.contains("COD123"))
        assertEquals(1, viewModel.uiState.value.certificados.size)
    }

    @Test
    fun verificarCertificado_debeValidarCodigoCorrectamente() = runTest {
        val certificado = crearCertificado()
        var resultado = false
        var certificadoObtenido: CertificadoResponse? = null
        var mensaje = ""

        coEvery {
            api.verificarCertificado("COD123")
        } returns respuestaExitosa(certificado)

        viewModel.verificarCertificado(" COD123 ") { exito, dato, texto ->
            resultado = exito
            certificadoObtenido = dato
            mensaje = texto
        }

        advanceUntilIdle()

        assertTrue(resultado)
        assertNotNull(certificadoObtenido)
        assertEquals("Certificado válido.", mensaje)
    }

    @Test
    fun verificarCertificado_debeRechazarCodigoVacio() = runTest {
        var resultado = true
        var mensaje = "Inicial"

        viewModel.verificarCertificado("   ") { exito, _, texto ->
            resultado = exito
            mensaje = texto
        }

        advanceUntilIdle()

        assertFalse(resultado)
        assertEquals("Ingresa un código de verificación.", mensaje)
    }

    @Test
    fun cargarProductos_debeGuardarProductosRecibidos() = runTest {
        val producto = ProductoMartiniResponse(
            id = 1L,
            sku = "MART-001",
            nombre = "Vermouth",
            lineaMarca = "Martini",
            formatoVenta = "750 ml",
            fichaTecnicaUrl = null,
            activo = true
        )

        coEvery {
            api.listarProductos()
        } returns respuestaExitosa(listOf(producto))

        viewModel.cargarProductos()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.productos.size)
        assertEquals("Vermouth", viewModel.uiState.value.productos[0].nombre)
    }

    private fun crearReceta() = RecetaResponse(
        id = 1L,
        chefId = 1L,
        categoriaId = 1L,
        categoriaNombre = "Clásicos",
        titulo = "Martini clásico",
        descripcion = "Receta de prueba",
        duracionSeg = 120,
        nivel = "Fácil",
        rendimientoBase = "1 vaso",
        factorEscalaAplicado = 1.0,
        videoUrl = null,
        thumbnailUrl = null,
        estado = "PUBLICADA",
        esDestacada = true,
        creadoEn = null
    )

    private fun crearCertificado() = CertificadoResponse(
        id = 1L,
        usuarioId = 1L,
        categoriaId = 1L,
        categoriaNombre = "Clásicos",
        codigoVerificacion = "COD123",
        nombreAlumno = "Alumno Prueba",
        fechaEmision = "2026-12-01"
    )

    private fun <T> respuestaExitosa(data: T): Response<ApiResponse<T>> {
        return Response.success(
            ApiResponse(
                success = true,
                message = "Operación exitosa",
                data = data,
                error = null
            )
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AcademiaMainDispatcherRule : TestWatcher() {

    private val dispatcher = StandardTestDispatcher()

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
