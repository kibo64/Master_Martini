# Master_Martini

## Integrantes
* Camilo Covarrubias
* Nicolás Chauca
* Gabriel Yañez

---

## Contexto del Caso

**Master Martini Chile SPA** comercializa insumos alimenticios y busca fortalecer el vínculo con sus clientes mediante formación y recursos técnicos asociados a su catálogo.

Esta aplicación Android está pensada para emprendedores y profesionales del rubro gastronómico (panaderías, pastelerías, chocolaterías, restaurantes y casinos). Centraliza recetas detalladas, material de consulta, talleres especializados (chocolatería, pastelería de vitrina, heladería, panadería y bollería) y la descarga de certificados.

---

## Tecnologías y Arquitectura

La solución fue construida en **Kotlin** con **Jetpack Compose** para las vistas, implementando el patrón **MVVM (Model-View-ViewModel)** para separar la lógica de negocio de la interfaz y facilitar las pruebas.

### Organización del Código (`com.example.master_martini`)
* **`ui/screens` y `ui/theme`:** Vistas desacopladas (`HomeScreen`, `BibliotecaScreen`, `RecetaDetalleScreen`, `CertificadosScreen`, `AdminScreen`, entre otras) junto con los estilos y colores corporativos.
* **`viewmodel`:** Manejo reactivo de estados y validaciones (`AcademiaViewModel`, `RegistroViewModel`).
* **`data` y `model`:** Almacenamiento local con **Room (SQLite)** (`AppDatabase`, `UsuarioDao`, `FavoritoDao`).
* **`network`:** Comunicación con servicios REST vía **Retrofit**, control de sesión (`SessionManager`) e interceptores para autorización y renovación automática de credenciales (`AuthInterceptor`, `TokenAuthenticator`).
* **`test` y `androidTest`:** Batería de pruebas unitarias y de instrumentación sobre ViewModels y llamadas a red (`AcademiaViewModelApiTest`, `RegistroViewModelTest`, entre otras).

---

## Funcionalidades Implementadas

### 1. Interfaz Visual, Accesibilidad y Usabilidad
* **Identidad de Marca:** Uso de la paleta cromática, tipografías y logotipos oficiales de Master Martini.
* **Accesibilidad:** Tamaños de fuente y contrastes ajustados para facilitar la lectura a personas mayores de 50 años o con baja visión.
* **Navegación Fluida:** Transiciones animadas entre secciones (`SplashScreen`, `Home`, `Biblioteca`, `Favoritos`, `Certificados`, `Perfil`, `Admin`) con indicadores visuales de carga y respuesta táctil.

### 2. Gestión de Usuarios y Autenticación
* **Acceso y Registro (`LoginScreen`, `RegistroScreen`):** Formulario para datos de contacto y empresa (nombre, correo, teléfono, dirección, RUT comercial e intereses).
* **Validación en Tiempo Real:** Reglas centralizadas en los `ViewModel`, entregando alertas e íconos descriptivos ante errores en cada campo.
* **Seguridad de Sesión:** Autenticación basada en tokens JWT con refresco transparente mediante `TokenAuthenticator`.

### 3. Catálogo Gastronómico y Certificación
* **Exploración y Detalle (`HomeScreen`, `BibliotecaScreen`, `RecetaDetalleScreen`):** Filtrado de talleres y recetas por especialidad (Chocolatería, Pastelería, Panadería, Gelatería) con ingredientes, preparación y fichas técnicas.
* **Emisión de Certificados (`CertificadosScreen`, `CertificadoPdfGenerator`):** Consulta de cursos aprobados y generación directa de diplomas en formato **PDF**.
* **Panel de Administración (`AdminScreen`, `CrearRecetaScreen`, `CrearTallerScreen`):** Módulo dedicado para que perfiles administradores publiquen nuevas recetas, creen talleres y gestionen usuarios desde el dispositivo.

### 4. Persistencia Local y Sincronización Remota
* **Caché y Favoritos:** Uso de **Room** para conservar datos del perfil y recetas guardadas en `FavoritosScreen`.
* **Integración Backend:** Consumo de endpoints externos (`AcademiaApi`, `AuthApi`) mediante Retrofit y modelos DTO.

---

## Requisitos Previos y Configuración

* **Entorno:** Android Studio (versión actualizada con soporte para Kotlin y Jetpack Compose) y JDK 17 o superior.
* **Red:** Se requiere conexión a internet para autenticar usuarios y descargar el catálogo desde el servidor. La dirección base del servicio se define en `app/src/main/java/com/example/master_martini/network/RetrofitClient.kt`.

---

## Instalación y Ejecución

### Opción 1: Clonar el repositorio
1. Descarga el proyecto mediante Git:
   ```bash
   git clone https://github.com
   ```
2. Abre la carpeta raíz en **Android Studio**.
3. Espera a que **Gradle** resuelva y sincronice las dependencias.
4. Inicia la aplicación en un emulador (**API 24 / Android 7.0 o superior**) o en un teléfono conectado.

### Opción 2: Desde archivo comprimido (.zip)
1. Extrae el contenido del archivo `.zip`.
2. Abre el directorio `Master_Martini-main` desde **Android Studio**.
3. Aguarda la sincronización completa de Gradle.
4. Ejecuta el proyecto en un emulador (**API 24+**) o dispositivo físico.

### Opción 3: Instalación directa (APK)
Si deseas evaluar la aplicación compilada sin abrir el entorno de desarrollo:
1. Localiza el instalador en `app/release/master-martini.apk`.
2. Cópialo a tu dispositivo Android (o arrástralo hacia la ventana de un emulador activo).
3. Autoriza la instalación desde fuentes externas si el sistema lo solicita e instala la app.

> **Nota de contingencia:** Ante cualquier fallo de compilación inicial en Android Studio, ejecuta **Build > Clean Project** y luego **Build > Rebuild Project**.

---

## Pruebas (Testing)

El repositorio contiene pruebas unitarias en `app/src/test/java/com/example/master_martini/viewmodel/` para comprobar validaciones de registro y respuestas de red. Para correrlas en Android Studio, haz clic derecho sobre la carpeta `test` y elige **Run 'Tests in ...'**.
