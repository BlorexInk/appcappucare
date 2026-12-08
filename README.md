# CappuCare

**CappuCare** es una aplicación móvil Android orientada a la gestión y consulta de un catálogo de
insumos médicos. Integra funciones de inventario, carrito de compras y un asistente de inteligencia
artificial que permite encontrar productos y obtener recomendaciones a partir del catálogo.

El proyecto utiliza Spring Boot como único backend y Room como sistema de persistencia local.

## Funcionalidades

- Consulta y administración de productos del inventario.
- Creación, edición y eliminación de productos.
- Persistencia local mediante Room y SQLite.
- Sincronización automática de productos con el servidor.
- Sincronización manual de productos, usuarios y configuración.
- Modos de funcionamiento online y offline.
- Registro de eliminaciones pendientes cuando no existe conexión.
- Conservación de productos locales ante fallos de conexión.
- Captura y selección de fotografías mediante cámara y galería.
- Almacenamiento local de fotografías para su consulta sin conexión.
- Subida automática de fotografías al servidor.
- Reutilización de imágenes remotas para evitar cargas duplicadas.
- Bloqueo de acciones del inventario durante la sincronización.
- Carrito de compras.
- Asistente de compras con inteligencia artificial integrado con Gemini.
- Recomendaciones basadas en el catálogo de productos.

El proyecto también incorpora módulos de usuarios, favoritos, ventas, solicitudes y lectura de
códigos QR.

## Tecnologías

| Componente                   | Tecnología                   |
|------------------------------|------------------------------|
| Aplicación móvil             | Android, Kotlin              |
| Interfaz                     | Jetpack Compose / Material 3 |
| Arquitectura móvil           | MVVM                         |
| Persistencia local           | Room / SQLite                |
| Backend                      | Java 17, Spring Boot 3.3.13  |
| Base de datos del servidor   | SQLite                       |
| Comunicación con el servidor | API REST                     |
| Documentación de API         | Swagger / OpenAPI            |
| Inteligencia artificial      | Google Gemini                |
| Compilación Android          | Gradle                       |
| Compilación backend          | Maven                        |
| Control de versiones         | Git y GitHub                 |
| Planificación                | Trello                       |

## Estructura del repositorio

```text
app/        Aplicación móvil Android
backend/    Backend Spring Boot
gradle/     Configuración de Gradle
README.md   Documentación del proyecto
```

## Arquitectura general

La aplicación móvil utiliza una arquitectura MVVM, separando la interfaz de usuario, la lógica de
presentación y el acceso a los datos.

Spring Boot centraliza las operaciones del servidor mediante endpoints REST y utiliza SQLite para
almacenar información de manera persistente.

La aplicación utiliza Room para conservar los productos localmente y permitir el funcionamiento sin
conexión.

La integración con Gemini se realiza desde el backend, evitando almacenar la clave de la API
directamente en la aplicación móvil.

## Requisitos

- Android Studio.
- Emulador Android o dispositivo físico compatible.
- JDK 17 para el backend.
- Maven disponible en la terminal.
- Conexión a internet para utilizar Gemini.
- Clave válida de la API de Gemini.

## Ejecutar el backend

Desde la raíz del repositorio, abrir PowerShell y ejecutar:

```powershell
cd .\backend
$env:GEMINI_API_KEY = "TU_CLAVE_DE_GEMINI"
mvn spring-boot:run
```

El servidor se ejecuta en el puerto 3000.

Las variables de entorno configuradas mediante PowerShell permanecen disponibles durante la sesión
actual de la terminal.

### Comprobar el servidor

Consultar los productos almacenados:

```text
http://localhost:3000/api/productos
```

Acceder a la documentación Swagger:

```text
http://localhost:3000/swagger-ui/index.html
```

Comprobar la configuración del asistente:

```powershell
Invoke-RestMethod -Uri "http://localhost:3000/api/ia/estado"
```

La respuesta `configurado: true` indica que el backend detecta la clave de Gemini, pero no garantiza
la disponibilidad del servicio externo.

## Ejecutar la aplicación Android

1. Abrir la carpeta raíz del repositorio en Android Studio.
2. Esperar la sincronización de Gradle.
3. Iniciar un emulador Android.
4. Ejecutar la configuración `app`.
5. Iniciar sesión en la aplicación.
6. Acceder a la configuración del servidor.
7. Seleccionar el modo de funcionamiento deseado.

### Dirección del servidor

Para acceder al backend desde el emulador Android:

```text
http://10.0.2.2:3000
```

Para acceder desde el computador:

```text
http://localhost:3000
```

En un dispositivo físico se debe configurar una dirección IP accesible desde la red local. Las
referencias de imágenes generadas por el backend también deben ser accesibles desde el dispositivo.

## Modos de funcionamiento

### Modo offline

Permite trabajar con los datos almacenados localmente mediante Room, sin depender de una conexión
permanente con el servidor.

En este modo es posible crear, editar, consultar y eliminar productos. Las modificaciones se
conservan localmente y las eliminaciones pendientes se registran para su posterior sincronización.

Las fotografías almacenadas localmente también pueden visualizarse sin conexión.

### Modo online

Permite trabajar con el backend Spring Boot mediante una API REST.

Las operaciones de creación, edición y eliminación de productos se envían automáticamente al
servidor, manteniendo una copia local mediante Room.

Las fotografías nuevas se cargan automáticamente al backend. El sistema conserva las imágenes
locales y reutiliza las referencias remotas disponibles para evitar cargas duplicadas.

Si una operación no puede completarse en el servidor debido a un fallo de conexión, el usuario puede
realizar posteriormente una sincronización manual.

### Sincronización manual

Permite enviar al servidor los productos, usuarios y configuraciones almacenados localmente, además
de procesar las eliminaciones pendientes.

Si se produce un fallo de conexión, los datos locales se conservan y el usuario puede intentar
nuevamente la sincronización.

Durante la sincronización se bloquean temporalmente las acciones de creación, edición y eliminación
desde la pantalla de inventario.

## Gestión de fotografías

La aplicación permite incorporar fotografías a los productos mediante la cámara y la galería del
dispositivo.

Las fotografías seleccionadas desde la galería se almacenan en el almacenamiento interno de la
aplicación, permitiendo conservarlas después de reiniciar la aplicación.

En el modo online, las fotografías se envían al backend y se generan referencias para su consulta
mediante HTTP.

Las fotografías remotas descargadas correctamente se almacenan localmente para permitir su
visualización sin conexión.

El sistema registra las referencias de imágenes previamente sincronizadas y comprueba su
disponibilidad antes de volver a cargarlas al servidor.

## Endpoints principales

| Método | Ruta                      | Descripción                                      |
|--------|---------------------------|--------------------------------------------------|
| GET    | `/api/productos`          | Consultar productos del inventario.              |
| POST   | `/api/productos`          | Crear un producto.                               |
| PUT    | `/api/productos/{codigo}` | Actualizar un producto existente.                |
| DELETE | `/api/productos/{codigo}` | Eliminar un producto.                            |
| GET    | `/api/usuarios`           | Consultar usuarios.                              |
| POST   | `/api/sync`               | Sincronizar productos, usuarios y configuración. |
| GET    | `/api/configuracion`      | Consultar configuración.                         |
| POST   | `/api/configuracion`      | Guardar configuración.                           |
| POST   | `/api/upload`             | Cargar imágenes.                                 |
| GET    | `/api/ia/estado`          | Consultar la configuración del asistente.        |
| POST   | `/api/ia/chat`            | Procesar consultas mediante Gemini.              |

La documentación de los endpoints disponibles puede consultarse mediante Swagger.

## Asistente de inteligencia artificial

El asistente utiliza Google Gemini para procesar consultas y generar recomendaciones relacionadas
con el catálogo de insumos médicos.

La comunicación se realiza mediante el backend Spring Boot.

El servicio externo puede presentar restricciones de cuota o indisponibilidad temporal debido a una
alta demanda. El backend incorpora reintentos y un modelo alternativo para gestionar estos
escenarios.

## Pruebas

### Backend

Desde la raíz del repositorio, ejecutar:

```powershell
cd .\backend
mvn clean compile
```

Para ejecutar las pruebas unitarias del backend:

```powershell
mvn test
```

### Aplicación Android

Para compilar la aplicación, ejecutar desde la raíz del repositorio:

```powershell
.\gradlew.bat assembleDebug
```

Para ejecutar las pruebas unitarias de Android:

```powershell
.\gradlew.bat testDebugUnitTest
```

### Pruebas funcionales realizadas

- Inicio de la aplicación.
- Conexión con Spring Boot.
- Consulta de endpoints mediante Swagger.
- Persistencia local de productos mediante Room.
- Creación, consulta, edición y eliminación de productos.
- Sincronización automática de productos.
- Sincronización manual con el servidor.
- Persistencia de productos después de reiniciar la aplicación.
- Conservación de datos ante fallos de conexión.
- Procesamiento de eliminaciones pendientes.
- Subida automática de fotografías.
- Actualización de fotografías de productos.
- Visualización de fotografías sin conexión.
- Reutilización de imágenes previamente sincronizadas.
- Comunicación con el asistente Gemini.

## Preparación para la presentación

- Ejecutar el backend y la aplicación Android.
- Explicar la arquitectura y estructura del proyecto.
- Demostrar las operaciones CRUD.
- Explicar la persistencia local y remota.
- Demostrar los modos online y offline.
- Explicar el funcionamiento de la sincronización.
- Demostrar la integración con servicios externos.
- Ejecutar y explicar las pruebas unitarias.
- Demostrar los recursos nativos implementados.
- Mostrar los commits de GitHub y la planificación de Trello.
- Generar y presentar el APK firmado.

## Seguridad y configuración local

No se deben publicar archivos que contengan información privada o credenciales.

Antes de realizar un commit, verificar que se excluyan:

- Archivos `.env` con credenciales.
- Claves de la API de Gemini.
- Archivos `local.properties`.
- Bases de datos locales con información privada.
- Archivos de firma `.jks` y `.keystore`.
- Fotografías almacenadas durante las pruebas.
- Directorios de compilación generados automáticamente.

Las claves y configuraciones sensibles deben mantenerse fuera del repositorio público.

---

**Proyecto académico — CappuCare**

Desarrollo de Aplicaciones Móviles — DSY1105

Duoc UC