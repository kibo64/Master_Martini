package com.example.master_martini

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.master_martini.network.RetrofitClient
import com.example.master_martini.ui.screens.AdminScreen
import com.example.master_martini.ui.screens.BibliotecaScreen
import com.example.master_martini.ui.screens.CertificadosScreen
import com.example.master_martini.ui.screens.CrearRecetaScreen
import com.example.master_martini.ui.screens.FavoritosScreen
import com.example.master_martini.ui.screens.HomeScreen
import com.example.master_martini.ui.screens.LoginScreen
import com.example.master_martini.ui.screens.PerfilScreen
import com.example.master_martini.ui.screens.ProgresoLocalMartini
import com.example.master_martini.ui.screens.RecetaDetalleScreen
import com.example.master_martini.ui.screens.RegistroScreen
import com.example.master_martini.ui.screens.SplashScreen
import com.example.master_martini.ui.theme.Master_MartiniTheme
import com.example.master_martini.viewmodel.AcademiaViewModel
import com.example.master_martini.viewmodel.RegistroViewModel
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton


class MainActivity : ComponentActivity() {
    private val registroViewModel: RegistroViewModel by viewModels()
    private val academiaViewModel: AcademiaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RetrofitClient.initialize(applicationContext)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        registroViewModel.restaurarSesion(this)

        setContent {
            Master_MartiniTheme {
                var mostrarSplash by remember { mutableStateOf(true) }

                val context = LocalContext.current
                val view = LocalView.current

                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val rutaActual = navBackStackEntry?.destination?.route
                val uiState by registroViewModel.uiState.collectAsState()

                LaunchedEffect(Unit) {
                    ProgresoLocalMartini.cargarCotizacionesGlobales(context)
                    academiaViewModel.cargarHome()
                    academiaViewModel.cargarRecetas()
                }

                val claveUsuarioLocal = remember(uiState.sesionActiva, uiState.usuarioId, uiState.correo) {
                    if (!uiState.sesionActiva) null
                    else uiState.usuarioId?.let { "id_$it" }
                        ?: uiState.correo.trim().lowercase().takeIf { it.isNotBlank() }
                }

                LaunchedEffect(claveUsuarioLocal) {
                    if (claveUsuarioLocal != null) {
                        ProgresoLocalMartini.cambiarUsuario(context, claveUsuarioLocal)
                        academiaViewModel.cargarDatosUsuario()
                    } else {
                        ProgresoLocalMartini.limpiarSesion()
                        academiaViewModel.limpiarDatosUsuario()
                    }
                }

                val esTopOscuro = mostrarSplash ||
                        rutaActual?.startsWith("biblioteca") == true ||
                        rutaActual == "favoritos" ||
                        rutaActual == "certificados" ||
                        rutaActual == "admin" ||
                        rutaActual == "crear_receta" ||
                        rutaActual?.startsWith("receta") == true

                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (context as Activity).window
                        val insetsController = WindowCompat.getInsetsController(window, view)
                        insetsController.isAppearanceLightStatusBars = !esTopOscuro
                        insetsController.isAppearanceLightNavigationBars = !mostrarSplash
                    }
                }

                if (mostrarSplash) {
                    SplashScreen(onTimeout = { mostrarSplash = false })
                } else {
                    val esChef = uiState.sesionActiva && uiState.rol.trim().uppercase().let {
                        it == "CHEF" || it == "ROLE_CHEF"
                    }

                    Scaffold(
                        containerColor = Color(0xFFFAF7F0),
                        floatingActionButton = {
                            if (esChef && (rutaActual == "home" || rutaActual?.startsWith("biblioteca") == true)) {
                                ExtendedFloatingActionButton(
                                    onClick = { navController.navigate("crear_receta") },
                                    containerColor = Color(0xFF18372B),
                                    contentColor = Color.White,
                                    icon = { Icon(Icons.Rounded.Add, contentDescription = "Crear taller") },
                                    text = { Text("Crear taller") }
                                )
                            }
                        },
                        bottomBar = {
                            // ... tu bottomBar queda igual
                            if (rutaActual != "registro" &&
                                rutaActual != "login" &&
                                rutaActual != "certificados" &&
                                rutaActual != "admin" &&
                                rutaActual != "crear_receta"
                            ) {
                                NavigationBar(
                                    containerColor = Color.White,
                                    modifier = Modifier.shadow(16.dp)
                                ) {
                                    val colores = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF18372B),
                                        selectedTextColor = Color(0xFF18372B),
                                        indicatorColor = Color(0xFFD9AD50).copy(alpha = 0.3f),
                                        unselectedIconColor = Color(0xFF6B6966),
                                        unselectedTextColor = Color(0xFF6B6966)
                                    )
                                    NavigationBarItem(
                                        selected = rutaActual == "home",
                                        onClick = {
                                            navController.navigate("home") {
                                                popUpTo("home") { inclusive = false }
                                                launchSingleTop = true
                                            }
                                        },
                                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Inicio") },
                                        label = { Text("Inicio") },
                                        colors = colores
                                    )
                                    NavigationBarItem(
                                        selected = rutaActual?.startsWith("biblioteca") == true,
                                        onClick = {
                                            navController.navigate("biblioteca/-1") { launchSingleTop = true }
                                        },
                                        icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = "Biblioteca") },
                                        label = { Text("Biblioteca") },
                                        colors = colores
                                    )
                                    NavigationBarItem(
                                        selected = rutaActual == "favoritos",
                                        onClick = {
                                            navController.navigate("favoritos") { launchSingleTop = true }
                                        },
                                        icon = { Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Favoritos") },
                                        label = { Text("Favoritos") },
                                        colors = colores
                                    )
                                    NavigationBarItem(
                                        selected = rutaActual == "perfil",
                                        onClick = {
                                            navController.navigate("perfil") { launchSingleTop = true }
                                        },
                                        icon = { Icon(Icons.Rounded.Person, contentDescription = "Perfil") },
                                        label = { Text("Perfil") },
                                        colors = colores
                                    )
                                }
                            }
                        }
                    ) { paddingGlobal ->
                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = paddingGlobal.calculateBottomPadding()),
                            enterTransition = { EnterTransition.None },
                            exitTransition = { ExitTransition.None }
                        ) {
                            composable("home") {
                                HomeScreen(
                                    nombreUsuario = if (uiState.sesionActiva) {
                                        uiState.nombre.ifBlank { "Emprendedor" }
                                    } else {
                                        "Emprendedor"
                                    },
                                    sesionActiva = uiState.sesionActiva,
                                    academiaViewModel = academiaViewModel,
                                    onRecetaClick = { recetaId ->
                                        navController.navigate("receta/$recetaId")
                                    },
                                    onBibliotecaClick = { categoriaId ->
                                        navController.navigate("biblioteca/$categoriaId")
                                    },
                                    onFavoritosClick = { navController.navigate("favoritos") },
                                    onCertificadosClick = { navController.navigate("certificados") },
                                    onRegistroClick = { navController.navigate("registro") },
                                    onPerfilClick = { navController.navigate("perfil") }
                                )
                            }

                            composable("registro") {
                                RegistroScreen(
                                    viewModel = registroViewModel,
                                    onRegistroExitoso = {
                                        navController.navigate("perfil") {
                                            popUpTo("registro") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onVolverClick = { navController.popBackStack() }
                                )
                            }

                            composable("login") {
                                LoginScreen(
                                    onVolverClick = { navController.popBackStack() },
                                    onCrearCuentaClick = { navController.navigate("registro") },
                                    onIniciarSesion = { correo, contrasena, resultado ->
                                        registroViewModel.iniciarSesion(
                                            context = context,
                                            correoIngresado = correo,
                                            contrasena = contrasena
                                        ) { exito, mensaje ->
                                            resultado(exito, mensaje)
                                            if (exito) {
                                                navController.navigate("perfil") {
                                                    popUpTo("login") { inclusive = true }
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    }
                                )
                            }

                            composable("perfil") {
                                PerfilScreen(
                                    viewModel = registroViewModel,
                                    academiaViewModel = academiaViewModel,
                                    onVolverClick = {
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    },
                                    onIrARegistroClick = { navController.navigate("registro") },
                                    onIrALoginClick = { navController.navigate("login") },
                                    onIrACertificadosClick = { navController.navigate("certificados") },
                                    onIrAAdminClick = { navController.navigate("admin") },
                                    onIrACrearRecetaClick = { navController.navigate("crear_receta") }
                                )
                            }

                            composable("admin") {
                                val esAdmin = uiState.rol.trim().uppercase().let {
                                    it == "ADMIN" || it == "ADMINISTRADOR" || it == "ROLE_ADMIN"
                                } || uiState.correo.trim().lowercase().startsWith("admin@")
                                AdminScreen(
                                    esAdmin = esAdmin,
                                    nombreAdmin = uiState.nombre,
                                    onVolverClick = { navController.popBackStack() }
                                )
                            }

                            composable("crear_receta") {
                                if (esChef) {
                                    CrearRecetaScreen(
                                        academiaViewModel = academiaViewModel,
                                        onVolverClick = { navController.popBackStack() },
                                        onRecetaCreada = { nuevaRecetaId ->
                                            navController.navigate("receta/$nuevaRecetaId") {
                                                popUpTo("crear_receta") { inclusive = true }
                                            }
                                        }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }

                            composable("certificados") {
                                CertificadosScreen(
                                    nombreUsuarioInicial = uiState.nombre,
                                    academiaViewModel = academiaViewModel,
                                    onVolverClick = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = "biblioteca/{categoriaId}",
                                arguments = listOf(navArgument("categoriaId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val categoriaId = backStackEntry.arguments?.getLong("categoriaId") ?: -1L
                                BibliotecaScreen(
                                    categoriaInicialId = categoriaId,
                                    academiaViewModel = academiaViewModel,
                                    sesionActiva = uiState.sesionActiva,
                                    onVolverClick = {
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    },
                                    onFavoritosClick = { navController.navigate("favoritos") },
                                    onRecetaClick = { recetaId ->
                                        navController.navigate("receta/$recetaId")
                                    },
                                    onNecesitaSesion = { navController.navigate("login") }
                                )
                            }

                            composable(
                                route = "receta/{recetaId}",
                                arguments = listOf(navArgument("recetaId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val recetaId = backStackEntry.arguments?.getLong("recetaId") ?: -1L
                                RecetaDetalleScreen(
                                    recetaId = recetaId,
                                    academiaViewModel = academiaViewModel,
                                    sesionActiva = uiState.sesionActiva,
                                    nombreUsuario = uiState.nombre,
                                    correoUsuario = uiState.correo,
                                    onVolverClick = { navController.popBackStack() },
                                    onNecesitaSesion = { navController.navigate("login") }
                                )
                            }

                            composable("favoritos") {
                                FavoritosScreen(
                                    academiaViewModel = academiaViewModel,
                                    sesionActiva = uiState.sesionActiva,
                                    onVolverClick = {
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    },
                                    onExplorarClick = { navController.navigate("biblioteca/-1") },
                                    onRecetaClick = { recetaId ->
                                        navController.navigate("receta/$recetaId")
                                    },
                                    onNecesitaSesion = { navController.navigate("login") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}