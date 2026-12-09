# CappuCare

**CappuCare** es una aplicación móvil Android orientada a la gestión y consulta de un catálogo de insumos médicos. Integra funciones de inventario, carrito de compras, administración de usuarios y un asistente de inteligencia artificial que permite encontrar productos y obtener recomendaciones a partir del catálogo.

El proyecto utiliza dos servicios independientes desarrollados con Java 17 y Spring Boot, cada uno con su propia base de datos SQLite, y Room como sistema de persistencia local en Android.

## Funcionalidades

- Consulta y administración de productos del inventario.
- Creación, edición y eliminación de productos.
- Validación de formularios y datos ingresados.
- Persistencia local mediante Room y SQLite.
- Sincronización automática de productos con el servidor.
- Sincronización manual de productos, usuarios y configuración.
- Modos de funcionamiento online y offline.
- Registro de eliminaciones pendientes de productos y usuarios cuando no existe conexión.
- Sincronización de eliminaciones de usuarios y prevención de su reaparición mediante registros persistentes en el servidor.
- Conservación de productos locales ante fallos de conexión.
- Captura y selección de fotografías mediante cámara y galería.
- Almacenamiento local de fotografías para su consulta sin conexión.
- Subida automática de fotografías de productos al servidor.
- Reutilización de imágenes remotas para evitar cargas duplicadas.
- Bloqueo de acciones del inventario durante la sincronización.
- Inicio de sesión y control de acceso según roles.
- Administración de usuarios por parte del personal de TI.
- Restablecimiento administrativo de contraseñas.
- Gestión y actualización de perfiles.
- Registro de solicitudes de modificación de datos dirigidas a TI.
- Persistencia local de fotografías de perfil.
- Actualización de fotografías en el menú lateral.
- Carrito de compras y favoritos.
- Validación del checkout, control de cantidades y stock antes de registrar ventas simuladas.
- Historial y reportes de ventas persistentes mediante Room.
- Registro transaccional local de ventas, detalles y descuento de stock.
- Migración de Room de la versión 1 a la 2 sin recurrir a una migración destructiva.
- Lectura de códigos QR.
- Asistente de compras con inteligencia artificial integrado con Gemini.
- Recomendaciones basadas en el catálogo de productos.
- Consulta externa de medicamentos mediante openFDA y Retrofit.
- Uso del menú nativo de Android para compartir información de productos.

## Tecnologías

| Componente | Tecnología |
|---|---|
| Aplicación móvil | Android, Kotlin |
| Interfaz | Jetpack Compose / Material 3 |
| Arquitectura móvil | MVVM |
| Persistencia local | Room / SQLite |
| Servicios backend | Java 17, Spring Boot 3.3.13 (puertos 3000 y 3001) |
| Bases de datos del servidor | SQLite independiente por servicio |
| Comunicación con el servidor | API REST |
| Documentación de API | Swagger / OpenAPI |
| Inteligencia artificial | Google Gemini |
| Consulta externa de medicamentos | openFDA / Retrofit / Gson |
| Compilación Android | Gradle |
| Compilación backend | Maven |
| Control de versiones | Git y GitHub |
| Planificación | Trello |

## Estructura del repositorio

```
app/        Aplicación móvil Android
backend/    Servicio principal Spring Boot (3000)
  usuarios-service/  Servicio independiente de usuarios (3001)
gradle/     Configuración de Gradle
README.md   Documentación del proyecto
```

## Arquitectura general

La aplicación móvil utiliza una arquitectura MVVM, separando la interfaz de usuario, la lógica de presentación y el acceso a los datos.

Los repositorios administran las operaciones relacionadas con productos, ventas, usuarios, solicitudes y configuración de la aplicación.

El servicio principal Spring Boot (3000) administra inventario, medicamentos, imágenes e integración con Gemini. El servicio de usuarios (3001) administra usuarios, configuración y registros de eliminación. Ambos disponen de persistencia SQLite independiente. El servicio principal delega las operaciones de usuarios y configuración mediante RestClient; Android mantiene una única dirección de servidor (puerto 3000).

La aplicación utiliza Room para conservar información localmente y permitir el funcionamiento sin conexión.

Las validaciones de formularios se encuentran separadas de los componentes visuales, facilitando su mantenimiento, reutilización y evaluación mediante pruebas unitarias.

La integración con Gemini se realiza desde el backend, evitando almacenar la clave de la API directamente en la aplicación móvil.

La consulta de openFDA se realiza directamente desde Android mediante Retrofit, con separación entre cliente de red, repositorio, ViewModel e interfaz Compose. No requiere un servicio backend adicional para esta consulta.

Los dos servicios se compilan y ejecutan de manera independiente mediante Maven. No se utiliza Node.js. Si el servicio de usuarios no está disponible, las consultas delegadas pueden responder HTTP 503, mientras que las consultas de inventario del servicio principal pueden seguir funcionando. No se implementan transacciones distribuidas entre las bases de datos.

## Requisitos

- Android Studio.
- Emulador Android o dispositivo físico compatible.
- JDK 17 para el backend.
- Maven 3.9 o superior.
- Conexión a internet para descargar dependencias.
- Conexión a internet para utilizar Gemini y openFDA.
- Clave válida de la API de Gemini.

## Ejecutar los servicios backend

Desde la raíz del repositorio, abrir dos terminales PowerShell independientes.

### Terminal 1: servicio de usuarios

```powershell
cd .\backend\usuarios-service
mvn spring-boot:run
```

El servicio se ejecuta en el puerto 3001 y utiliza su propia base de datos SQLite. Esperar a que termine de iniciar.

### Terminal 2: servicio principal

```powershell
cd .\backend
$env:GEMINI_API_KEY = "TU_CLAVE_DE_GEMINI"
mvn spring-boot:run
```

El servicio principal se ejecuta en el puerto 3000. La dirección interna del servicio de usuarios se configura mediante `CAPPUCARE_USUARIOS_URL`, cuyo valor predeterminado es `http://localhost:3001`.

Las variables de entorno configuradas mediante PowerShell permanecen disponibles durante la sesión actual de la terminal. Mantener ambas terminales abiertas mientras se utiliza el modo online.

### Comprobar los servicios

| Recurso | Dirección |
|---|---|
| Swagger principal | http://localhost:3000/swagger-ui/index.html |
| Swagger usuarios | http://localhost:3001/swagger-ui/index.html |
| Inventario | http://localhost:3000/api/productos |
| Usuarios mediante servicio principal | http://localhost:3000/api/usuarios |
| Usuarios mediante servicio independiente | http://localhost:3001/api/usuarios |
| Configuración mediante servicio independiente | http://localhost:3001/api/configuracion |

Comprobar la configuración del asistente:

```powershell
Invoke-RestMethod -Uri "http://localhost:3000/api/ia/estado"
```

La respuesta `configurado: true` indica que el backend detecta la clave de Gemini, pero no garantiza la disponibilidad del servicio externo.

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

```
http://10.0.2.2:3000
```

Para acceder desde el computador:

```
http://localhost:3000
```

En un dispositivo físico se debe configurar una dirección IP accesible desde la red local. Las referencias de imágenes generadas por el backend también deben ser accesibles desde el dispositivo.

La configuración actual ha sido comprobada principalmente mediante el emulador Android.

## Modos de funcionamiento

### Modo offline

Permite trabajar con los datos almacenados localmente mediante Room, sin depender de una conexión permanente con el servidor.

En este modo es posible crear, editar, consultar y eliminar productos. Las modificaciones se conservan localmente y las eliminaciones pendientes se registran para su posterior sincronización.

Las fotografías almacenadas localmente también pueden visualizarse sin conexión.

### Modo online

Permite trabajar con el backend Spring Boot mediante una API REST.

Las operaciones de creación, edición y eliminación de productos se envían automáticamente al servidor, manteniendo una copia local mediante Room.

Las fotografías nuevas de productos se cargan automáticamente al backend. El sistema conserva las imágenes locales y reutiliza las referencias remotas disponibles para evitar cargas duplicadas.

Si una operación no puede completarse en el servidor debido a un fallo de conexión, el usuario puede realizar posteriormente una sincronización manual.

### Sincronización manual

Permite enviar al servidor los productos, usuarios y configuraciones almacenados localmente, además de procesar las eliminaciones pendientes de productos y usuarios. Las eliminaciones pendientes de usuarios se envían antes de sincronizar los registros locales. El servicio de usuarios conserva los nombres eliminados en `usuarios_eliminados` y los devuelve mediante `usuariosEliminados` en la respuesta de sincronización. Android aplica estas eliminaciones en Room y en su lista local sin generar una nueva eliminación pendiente.

Si se produce un fallo de conexión, los datos locales se conservan y el usuario puede intentar nuevamente la sincronización.

Durante la sincronización se bloquean temporalmente las acciones de creación, edición y eliminación desde la pantalla de inventario.

La sincronización actual está orientada principalmente al envío de productos locales al servidor y no constituye un sistema completo de resolución de conflictos entre múltiples dispositivos.

## Autenticación y gestión de usuarios

La aplicación dispone de un sistema de inicio de sesión basado en usuarios almacenados localmente.

Se contemplan cuatro roles:

| Rol | Descripción |
|---|---|
| TI | Administración de usuarios, configuración y solicitudes de trabajadores. |
| Administrador | Acceso al inventario y reportes de ventas. |
| Gerente de Tienda | Acceso al inventario y reportes de ventas. |
| Vendedor | Acceso al catálogo, carrito y funciones de venta. |

El acceso a determinadas pantallas y opciones del menú se controla según el rol del usuario.

### Inicio de sesión

El formulario verifica que el nombre de usuario y la contraseña hayan sido ingresados correctamente.

La autenticación utiliza los registros disponibles en el repositorio de usuarios, evitando aceptar contraseñas anteriores mediante credenciales predeterminadas después de una modificación.

Los cambios de contraseña se conservan mediante Room.

### Recuperación de contraseña

La aplicación proporciona instrucciones para solicitar el restablecimiento de contraseña al personal autorizado.

El restablecimiento se realiza mediante el módulo de Gestión de Usuarios, previa verificación de la identidad del trabajador por parte del personal responsable.

Actualmente no existe un servicio automático de envío de correos electrónicos para recuperar contraseñas.

### Gestión de usuarios

El personal de TI puede:

- Crear usuarios.
- Consultar usuarios registrados.
- Editar información personal y laboral.
- Asignar roles y categorías de cargo.
- Restablecer contraseñas.
- Asignar fotografías de perfil.
- Eliminar usuarios.

La cuenta principal de TI dispone de restricciones que impiden su eliminación y modificación de rol desde el formulario de gestión.

Al editar un usuario, dejar el campo de contraseña vacío permite conservar su contraseña actual.

Las eliminaciones locales de usuarios se registran para su posterior sincronización. El servicio de usuarios impide que una copia antigua vuelva a crear un usuario eliminado y rechaza la eliminación de la cuenta principal `blorex` con HTTP 403. Los nombres eliminados no se pueden reutilizar mediante la sincronización ordinaria; no existe un mecanismo de restauración de estos registros. La protección de eliminación no equivale a autorización general de la API.

## Validación de formularios

Las reglas de validación se encuentran organizadas en componentes independientes dentro del paquete `utils`.

### ValidadorProducto

Verifica:

- Nombre obligatorio.
- Código obligatorio.
- Código no duplicado.
- Precio numérico, finito y no negativo.
- Cantidad de stock entera y no negativa.
- Unidad de medida obligatoria.
- Nivel mínimo de stock entero y no negativo.

### ValidadorUsuario

Verifica:

- Nombre de usuario obligatorio.
- Nombre de usuario de entre 3 y 30 caracteres permitidos.
- Nombre de usuario no duplicado.
- Contraseña obligatoria para nuevos usuarios.
- Longitud mínima de 8 caracteres para contraseñas nuevas.
- Nombre completo obligatorio.
- Formato válido de correo electrónico.
- Rol y categoría de cargo válidos.
- Formato válido de teléfono.
- Dirección obligatoria.
- Ubicación de bodega obligatoria.

### ValidadorPerfil

Verifica:

- Nombre completo obligatorio.
- Teléfono obligatorio y con formato válido.
- Dirección obligatoria.
- Ubicación de bodega obligatoria.

### ValidadorSolicitud

Verifica:

- Asunto obligatorio.
- Longitud del asunto entre 5 y 100 caracteres.
- Detalle obligatorio.
- Longitud del detalle entre 10 y 1000 caracteres.

### ValidadorCheckout

Verifica el nombre del comprador, teléfono, correo electrónico, tipo de comprobante y método de pago. Para facturas exige razón social y RUT con dígito verificador válido mediante módulo 11. Para envíos a domicilio exige región, comuna y dirección.

La validación del RUT es matemática y no verifica registros del SII. Los datos de despacho se validan como campos obligatorios, sin verificar domicilios reales.

Los formularios muestran mensajes de validación cuando los datos ingresados no cumplen las condiciones establecidas.

## Carrito y registro de ventas

El carrito rechaza cantidades menores o iguales a cero y comprueba el stock disponible. Durante el procesamiento de una venta se bloquean las modificaciones del carrito y se vuelve a verificar el stock antes de registrar la operación. El indicador de procesamiento se restablece al finalizar, incluso ante errores o cancelación de la corrutina iniciada.

El checkout valida los datos del comprador, comprobante, despacho y método de pago. Las ventas actualizan el inventario y el historial local. Los métodos de pago son simulados: no existe una integración real con Webpay.

### Persistencia y consistencia de ventas

La base de datos Room utiliza la versión 2. La migración `MIGRATION_1_2` incorpora las tablas `ventas` y `venta_items`, conservando las tablas existentes. `VentaEntity`, `VentaItemEntity` y `VentaDao` permiten almacenar la cabecera y los detalles de cada venta. Los detalles conservan una copia de los datos del producto y su precio al momento de la operación.

El registro de la venta, sus detalles y el descuento de stock se realizan dentro de una transacción local de Room. Si falla el guardado, se revierte el descuento de stock. Se comprueba la disponibilidad de productos y se rechazan cantidades inválidas, ventas vacías y operaciones con stock insuficiente. El historial se recupera al iniciar la aplicación y conserva los datos después de reiniciar.

En modo offline se conserva la venta y el stock actualizado localmente. En modo online se envía el stock actualizado al servicio principal. La sincronización remota no forma parte de la transacción local; ante un fallo de conexión puede ser necesaria una sincronización manual posterior.

El historial de ventas permanece en el dispositivo y no se sincroniza entre dispositivos. Las ventas perdidas antes de incorporar la persistencia no se recuperan automáticamente. Los registros iniciales de ejemplo y los pagos simulados no representan transacciones comerciales reales.

## Gestión de perfiles

Los usuarios pueden consultar su información personal y laboral desde el apartado Mi Perfil.

El personal de TI puede modificar directamente los datos permitidos y actualizar fotografías de perfil.

Los demás trabajadores pueden solicitar modificaciones mediante el sistema interno de solicitudes.

Las modificaciones de perfil se conservan localmente mediante Room.

## Solicitudes de trabajadores

La aplicación incorpora un sistema de solicitudes dirigido al personal de TI.

Los trabajadores pueden registrar solicitudes indicando un asunto y una descripción de la modificación requerida.

Las solicitudes se almacenan localmente mediante Room y pueden ser consultadas desde el buzón de TI.

Los estados disponibles son:

- PENDIENTE.
- ATENDIDO.

El sistema muestra un contador de solicitudes pendientes y permite marcarlas como atendidas.

Las solicitudes y sus estados se conservan después de reiniciar la aplicación.

Actualmente las solicitudes funcionan de manera local y no se transmiten automáticamente entre dispositivos ni mediante correo electrónico.

## Gestión de fotografías

### Fotografías de productos

La aplicación permite incorporar fotografías a los productos mediante la cámara y la galería del dispositivo.

Las fotografías seleccionadas desde la galería se almacenan en el almacenamiento interno de la aplicación, permitiendo conservarlas después de reiniciar la aplicación.

En el modo online, las fotografías de productos se envían al backend y se generan referencias para su consulta mediante HTTP.

Las fotografías remotas descargadas correctamente se almacenan localmente para permitir su visualización sin conexión.

El sistema registra las referencias de imágenes previamente sincronizadas y comprueba su disponibilidad antes de volver a cargarlas al servidor.

### Fotografías de perfil

El personal de TI puede asignar y actualizar fotografías de perfil mediante la galería del dispositivo.

Las imágenes se copian al almacenamiento interno de la aplicación para conservar su disponibilidad después de reiniciar.

Las fotografías se visualizan en los formularios correspondientes, el perfil del usuario y el menú lateral.

El encabezado del menú lateral utiliza el siguiente orden de prioridad:

1. Fotografía personal del usuario.
2. Logotipo de CappuCare.
3. Iniciales del nombre de usuario.

La fotografía del menú lateral se actualiza durante la sesión activa cuando se modifica el perfil.

La persistencia de fotografías de perfil es local. Su transferencia entre dispositivos y la limpieza automática de imágenes antiguas no forman parte de la implementación actual.

## Endpoints principales (puerto 3000)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/productos` | Consultar productos del inventario. |
| POST | `/api/productos` | Crear un producto. |
| PUT | `/api/productos/{codigo}` | Actualizar un producto existente. |
| DELETE | `/api/productos/{codigo}` | Eliminar un producto. |
| GET | `/api/usuarios` | Consultar usuarios mediante el servicio de usuarios. |
| DELETE | `/api/usuarios/{username}` | Delegar la eliminación de un usuario. |
| POST | `/api/sync` | Sincronizar productos, usuarios y configuración. |
| GET | `/api/configuracion` | Consultar configuración. |
| POST | `/api/configuracion` | Guardar configuración. |
| POST | `/api/upload` | Cargar imágenes. |
| GET | `/api/ia/estado` | Consultar la configuración del asistente. |
| POST | `/api/ia/chat` | Procesar consultas mediante Gemini. |

El backend también conserva endpoints asociados al módulo de medicamentos. El inventario principal utiliza `/api/productos`.

### Servicio de usuarios (puerto 3001)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/usuarios` | Consultar usuarios. |
| DELETE | `/api/usuarios/{username}` | Eliminar un usuario y conservar el registro de eliminación. |
| GET | `/api/configuracion` | Consultar configuración. |
| POST | `/api/configuracion` | Guardar configuración. |
| POST | `/api/sync` | Sincronizar usuarios y configuración; devolver usuarios eliminados. |

La documentación de los endpoints disponibles puede consultarse mediante Swagger en ambos servicios.

## Asistente de inteligencia artificial

El asistente utiliza Google Gemini para procesar consultas y generar recomendaciones relacionadas con el catálogo de insumos médicos.

La comunicación se realiza mediante el backend Spring Boot.

El servicio externo puede presentar restricciones de cuota o indisponibilidad temporal debido a una alta demanda. El backend incorpora reintentos y un modelo alternativo para gestionar estos escenarios.

## Consulta externa de medicamentos (openFDA)

Desde el menú lateral se puede acceder a **Consulta de medicamentos** y buscar por nombre comercial o genérico. La aplicación consulta `https://api.fda.gov/drug/label.json` mediante Retrofit y presenta hasta cinco resultados con nombre comercial, nombre genérico, fabricante y tipo de producto, cuando están disponibles. La búsqueda de paracetamol se convierte a acetaminophen.

La implementación se organiza en `ApiOpenFDA.kt`, `OpenFDARepository.kt`, `OpenFDAViewModel.kt` y `OpenFDADialog.kt`. Incluye validación de entradas, indicador de carga y manejo de errores de conexión, ausencia de resultados y respuestas HTTP. No modifica el inventario ni requiere que Spring Boot esté ejecutándose para realizar la consulta.

La información corresponde a registros de Estados Unidos, principalmente en inglés, y es exclusivamente referencial. No permite verificar autorizaciones sanitarias en Chile ni tomar decisiones médicas. El servicio requiere Internet y está sujeto a disponibilidad y límites de consultas.

## Recursos nativos

Se comprobó en el emulador la captura de una fotografía mediante la cámara simulada, su conservación en un producto, la selección de imágenes desde la galería y la apertura del menú nativo para compartir productos. La recepción efectiva en otra aplicación no se ha verificado. La lectura QR completa en un dispositivo físico sigue pendiente de comprobación.

## Pruebas

### Backend

Desde la raíz del repositorio, ejecutar:

```powershell
cd .\backend
mvn clean compile
```

Para ejecutar las pruebas unitarias del servicio principal:

```powershell
mvn test
```

Desde la raíz del repositorio, ejecutar las pruebas del servicio de usuarios en una terminal independiente:

```powershell
cd .\backend\usuarios-service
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

#### Inventario y sincronización

- Inicio de la aplicación.
- Conexión con Spring Boot.
- Consulta de endpoints mediante Swagger.
- Persistencia local de productos mediante Room.
- Creación, consulta, edición y eliminación de productos.
- Validación de campos obligatorios.
- Detección de códigos duplicados.
- Validación de precios y cantidades de stock.
- Conservación de precios decimales.
- Sincronización automática de productos.
- Sincronización manual con el servidor.
- Persistencia de productos después de reiniciar la aplicación.
- Conservación de datos ante fallos de conexión.
- Procesamiento de eliminaciones pendientes.
- Subida automática de fotografías.
- Actualización de fotografías de productos.
- Visualización de fotografías sin conexión.
- Reutilización de imágenes previamente sincronizadas.

#### Ventas y persistencia local

- Registro de una venta offline de dos unidades y conservación del historial al reiniciar.
- Sincronización manual del stock actualizado (18 unidades).
- Registro de una venta online de tres unidades y comprobación de 15 unidades tanto en Android como en Swagger.
- Conservación de cuatro ventas, 23 unidades vendidas y $88.300 de recaudación simulada tras reiniciar.
- Conservación de los productos existentes durante la actualización de la base de datos.

#### Autenticación y usuarios

- Inicio de sesión con credenciales válidas.
- Rechazo de credenciales incorrectas.
- Validación de campos obligatorios.
- Consulta de instrucciones de recuperación de contraseña.
- Creación y edición de usuarios.
- Detección de nombres de usuario duplicados.
- Validación de contraseñas, correos y teléfonos.
- Conservación de contraseña durante la edición.
- Restablecimiento administrativo de contraseña.
- Rechazo de la contraseña anterior después del restablecimiento.
- Persistencia de cambios después de reiniciar.
- Restricción de acceso al módulo de Gestión de Usuarios.
- Protección de la cuenta principal de TI.
- Eliminación de usuarios.
- Sincronización de creación, edición y eliminación de usuarios entre Android y los servicios.
- Comprobación de que los usuarios eliminados no reaparecen al sincronizar.
- Rechazo HTTP 403 al intentar eliminar la cuenta principal de TI.
- Comprobación de indisponibilidad del servicio de usuarios y recuperación de las consultas al reiniciarlo.

#### Perfiles y solicitudes

- Validación de campos del perfil.
- Modificación de información personal.
- Cancelación de modificaciones.
- Persistencia de información después de reiniciar.
- Validación del asunto y detalle de solicitudes.
- Registro local de solicitudes.
- Consulta de solicitudes desde el buzón de TI.
- Actualización del estado de solicitudes.
- Actualización del contador de solicitudes pendientes.
- Persistencia de solicitudes y estados después de reiniciar.

#### Fotografías de perfil

- Selección de fotografías desde la galería.
- Asignación de fotografías durante la creación de usuarios.
- Modificación de fotografías existentes.
- Persistencia de fotografías después de reiniciar.
- Visualización de fotografías en el perfil.
- Visualización de fotografías en el menú lateral.
- Actualización de fotografías durante una sesión activa.
- Visualización del logotipo cuando el usuario no tiene fotografía.

#### Servicios externos

- Comunicación con el asistente Gemini.

#### openFDA

Se realizaron diez comprobaciones funcionales en el emulador, con resultados satisfactorios informados durante las pruebas:

1. Búsqueda de paracetamol.
2. Búsqueda de ibuprofen.
3. Búsqueda de aspirin.
4. Validación de campo vacío.
5. Rechazo de caracteres inválidos.
6. Búsqueda sin coincidencias.
7. Limpieza de búsqueda y resultados.
8. Manejo de falta de Internet.
9. Recuperación de consultas al restablecer Internet.
10. Cierre y reapertura de la ventana.


### Cobertura de pruebas unitarias

Durante el desarrollo del proyecto se implementaron pruebas unitarias para comprobar el funcionamiento de la aplicación Android y del backend Spring Boot.

Las pruebas utilizan JUnit, Mockito, Robolectric y MockWebServer, según los requerimientos de cada componente. La medición de cobertura se realiza mediante JaCoCo.

#### Resultados generales

| Componente | Pruebas ejecutadas | Aprobadas | Fallos | Errores |
|---|---:|---:|---:|---:|
| Aplicación Android | 852 | 852 | 0 | 0 |
| SyncController | 87 | 87 | 0 | 0 |
| MedicamentoController | 15 | 15 | 0 | 0 |
| IaController | 39 | 39 | 0 | 0 |
| UsuariosController | 32 | 32 | 0 | 0 |
| Total | 1025 | 1025 | 0 | 0 |

Los resultados corresponden a ejecuciones independientes de las pruebas de Android y Spring Boot. No se registraron pruebas omitidas.

#### Cobertura del servicio principal

| Indicador | Cobertura |
|---|---:|
| Instrucciones | 93% |
| Ramas | 85% |
| Líneas de código | 94,59% |
| MedicamentoController - instrucciones | 100% |
| MedicamentoController - ramas | 100% |
| SyncController - instrucciones | 100% |
| SyncController - ramas | 98% |

Las pruebas del backend comprueban las operaciones CRUD, validaciones de datos, sincronización, configuración, carga de imágenes y procesamiento de consultas mediante el asistente de inteligencia artificial.

Las pruebas de integración con Gemini utilizan respuestas simuladas, evitando depender de una conexión real con el servicio externo durante su ejecución.

#### Cobertura del servicio de usuarios

| Indicador | Cobertura |
|---|---:|
| Instrucciones | 98% |
| Ramas | 96% |
| Líneas de código | 96,30% |
| UsuariosController - instrucciones | 100% |
| UsuariosController - ramas | 96% |
| UsuariosController - líneas | 100% |

Las 32 pruebas del servicio de usuarios comprueban consultas, configuración, sincronización y eliminación de usuarios. Las pruebas de controladores con Mockito no sustituyen las comprobaciones funcionales con las bases de datos y los servicios en ejecución.

#### Pruebas de la aplicación Android

Las pruebas unitarias de Android abarcan los siguientes componentes:

- Validadores de productos, usuarios, perfiles, solicitudes y checkout.
- Repositorios de datos, persistencia Room, entidades y DAO.
- ViewModels.
- Modelos de datos.
- Autenticación y gestión de usuarios.
- Gestión de inventario y stock.
- Carrito de compras y ventas.
- Persistencia de ventas y detalles, rechazo de stock insuficiente, acumulación de cantidades repetidas, conservación de datos históricos y reversión de stock ante fallos de guardado.
- Favoritos y configuración.
- Solicitudes de modificación de datos.
- Eliminaciones pendientes.
- Comunicación HTTP y sincronización.
- Procesamiento y almacenamiento de imágenes.
- Funciones para compartir productos.
- Comunicación con el asistente de inteligencia artificial.
- Consulta de openFDA: pruebas del repositorio, ViewModel y clientes Retrofit mediante respuestas simuladas, incluyendo validaciones, resultados y errores HTTP y de conexión.

#### Cobertura de Android

Se configuró JaCoCo para registrar también clases sin información de ubicación cargadas durante las pruebas con Robolectric. La última ejecución completa de pruebas unitarias de Android finalizó con 852 pruebas aprobadas, sin fallos, errores ni omisiones (14 pruebas adicionales respecto a la ejecución anterior).

Resultados del 9 de diciembre de 2026, calculados a partir de los contadores del informe XML de JaCoCo:

| Métrica | Cubiertas (lógica seleccionada) | Total seleccionado | Cobertura seleccionada | Cobertura global Android |
|---|---:|---:|---:|---:|
| Instrucciones | 15893 | 17164 | 92,59% | 24,23% |
| Líneas | 2967 | 3221 | 92,11% | 34,82% |
| Ramas | 776 | 899 | 86,32% | 40,40% |
| Métodos | 548 | 579 | 94,65% | 37,74% |
| Clases | 133 | 140 | 95,00% | 56,20% |

| Paquete | Cobertura de instrucciones |
|---|---:|
| `model` | 96,78% |
| `network` | 95,90% |
| `repository` | 87,93% |
| `repository.api` | 93,29% |
| `repository.sync` | 91,27% |
| `room` | 89,87% |
| `room.dao` | 98,51% |
| `room.entities` | 99,70% |
| `utils` | 94,68% |
| `viewmodel` | 96,57% |

El cálculo seleccionado suma los contadores de los diez paquetes indicados, bajo `com.blorex.appcappucare`. No corresponde a un promedio simple de porcentajes. Se excluyen los paquetes `ui` y el paquete principal, sin eliminar sus datos del informe global.

La cobertura seleccionada supera el objetivo del 80% en instrucciones, líneas y ramas. Los cinco validadores mantienen el 100% de cobertura en estas métricas. Algunas decisiones funcionales permanecen en la interfaz y el paquete principal; por tanto, la cobertura seleccionada no equivale a la cobertura de toda la aplicación ni garantiza por sí sola el cumplimiento del criterio del docente.

#### Generar informe de cobertura del backend

Desde la raíz del repositorio:

```powershell
cd .\backend
mvn clean verify
Invoke-Item .\target\site\jacoco\index.html
```

#### Generar informe de cobertura del servicio de usuarios

Desde la raíz del repositorio, en otra terminal:

```powershell
cd .\backend\usuarios-service
mvn clean verify
Invoke-Item .\target\site\jacoco\index.html
```

#### Generar informe de cobertura de Android

Desde la raíz del repositorio:

```powershell
.\gradlew.bat :app:createDebugUnitTestCoverageReport --no-configuration-cache --no-build-cache --rerun-tasks
Invoke-Item .\app\build\reports\coverage\test\debug\index.html
```

Los informes de cobertura se generan localmente y no se incluyen en el repositorio GitHub.


### Comprobación funcional final

El 8 de diciembre de 2026 se completaron satisfactoriamente nueve comprobaciones de regresión informadas por el equipo: inicio de sesión, CRUD de productos, persistencia tras reinicio, sincronización con Spring Boot, carrito y stock, venta simulada e historial, usuarios y perfiles, Gemini y openFDA. La consulta de ibuprofen devolvió cinco resultados; ibuprofeno en español no obtuvo coincidencias.

El 9 de diciembre se comprobaron adicionalmente la comunicación entre servicios, la sincronización de usuarios y la prevención de reaparición de usuarios eliminados. También se comprobó la persistencia del historial de ventas y la actualización del stock en los modos offline y online. Estas comprobaciones manuales son independientes de las 1025 pruebas automatizadas, que corresponden a las últimas ejecuciones registradas de cada componente. La lectura QR completa en un dispositivo físico sigue pendiente. La generación y comprobación del APK firmado se documentan en la sección siguiente.

## APK firmado para el EFT

El 9 de diciembre de 2026 se generó el APK de la variante `release` mediante Android Studio, utilizando un nuevo almacén de claves propio del proyecto. La compilación finalizó correctamente y produjo el archivo `app/release/app-release.apk`, de 26.290 KB según el Explorador de archivos de Windows.

### Generación y verificación de la firma

1. En Android Studio, seleccionar **Build > Generate Signed App Bundle or APK**.
2. Seleccionar **APK** y utilizar el almacén de claves autorizado del proyecto.
3. Seleccionar la variante `release` y generar el archivo.
4. Desde la raíz del repositorio, verificar el APK mediante las herramientas del SDK de Android:

```powershell
$apksigner = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" -Recurse -Filter apksigner.bat | Sort-Object FullName -Descending | Select-Object -First 1
& $apksigner.FullName verify --verbose --print-certs ".\app\release\app-release.apk"
```

| Comprobación | Resultado |
|---|---|
| Verificación mediante apksigner | Correcta (`Verifies`) |
| Esquema de firma APK V2 | Válido |
| Número de firmantes | 1 |
| Algoritmo y tamaño de clave | RSA, 2048 bits |
| Organización del certificado | Equipo de Desarrollo CappuCare |
| Unidad organizacional | Ingeniería en Informática - Duoc UC |

El certificado es propio del proyecto académico y no constituye una certificación oficial de Duoc UC ni del cliente. El almacén de claves se conserva fuera del repositorio. La nueva firma no permite actualizar directamente instalaciones firmadas con una clave diferente.

### Instalación y comprobaciones funcionales de release

Se creó un segundo emulador denominado `CappuCare Release Test`, con perfil Medium Phone, Android 15 (API 35) y una imagen Google Play x86_64. Se instaló directamente el APK firmado mediante ADB, sin reemplazar la aplicación de desarrollo del emulador original.

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install ".\app\release\app-release.apk"
```

| Comprobación | Resultado |
|---|---|
| Compilación release | Correcta |
| Firma digital | Verificada |
| Instalación mediante ADB | `Success` |
| Inicio de la aplicación | Correcto |
| Inicio de sesión | Correcto |
| Visualización del inventario | Correcta |
| Conexión y sincronización con Spring Boot | Correcta con ambos servicios iniciados |
| Manejo de indisponibilidad de Gemini | Mensaje de espera agotada, sin cierre inesperado |
| Consulta de Gemini | Respuesta a la sugerencia Kit de curación básico |
| Consulta de openFDA | Cinco resultados para `ibuprofen` |

Durante las primeras consultas a Gemini, el backend registró HTTP 503 por alta demanda, realizó reintentos y utilizó el modelo alternativo. Posteriormente, el asistente respondió con recomendaciones del catálogo. La disponibilidad y los tiempos de respuesta dependen del proveedor externo; no se confirmó un agotamiento de cuota.

La sincronización se realizó desde una instalación nueva. Debido al modelo de sincronización actual, los datos iniciales de ese dispositivo pudieron sobrescribir valores del servidor; no se verificó posteriormente el estado de todos los registros remotos.

Estas comprobaciones manuales de release complementan las pruebas automatizadas anteriores y no incrementan su recuento. La lectura QR completa en un dispositivo físico no fue verificada en esta etapa.

### Respaldo para la entrega

Se conservó una copia del APK con el nombre `CappuCare_EFT.apk` en una carpeta de entrega fuera del repositorio. El archivo firmado se prepara para la entrega académica junto con las evidencias de compilación, verificación e instalación. No se deben publicar el almacén de claves, sus contraseñas ni la clave de Gemini.

## Preparación para la presentación

- Ejecutar ambos servicios Spring Boot y la aplicación Android.
- Explicar la arquitectura, las responsabilidades de cada servicio y sus bases de datos independientes.
- Demostrar las operaciones CRUD.
- Explicar la persistencia local y remota.
- Demostrar los modos online y offline.
- Demostrar el registro de ventas, la persistencia del historial tras reiniciar y la sincronización del stock.
- Explicar el funcionamiento de la sincronización.
- Demostrar las validaciones de formularios.
- Explicar el control de acceso según roles.
- Demostrar la gestión de usuarios y perfiles.
- Demostrar la integración con servicios externos.
- Ejecutar y explicar las pruebas unitarias.
- Demostrar los recursos nativos implementados.
- Mostrar los commits de GitHub y la planificación de Trello.
- Presentar el APK firmado generado y verificado, junto con las evidencias de instalación y funcionamiento.

## Seguridad y configuración local

No se deben publicar archivos que contengan información privada o credenciales.

Antes de realizar un commit, verificar que se excluyan:

- Archivos `.env` con credenciales.
- Claves de la API de Gemini.
- Archivos `local.properties`.
- Bases de datos locales con información privada.
- Archivos de firma `.jks` y `.keystore`, incluidos los almacenes de claves sin extensión, y sus contraseñas.
- Fotografías almacenadas durante las pruebas.
- Directorios de compilación generados automáticamente.

Las claves y configuraciones sensibles deben mantenerse fuera del repositorio público.

### Limitaciones de seguridad

CappuCare corresponde a un proyecto académico y no está preparado para un entorno de producción.

La implementación actual conserva contraseñas en texto plano y la sincronización de usuarios puede transmitir estas credenciales al servidor.

El control de acceso implementado en la aplicación móvil no sustituye un sistema de autenticación y autorización en el backend.

Antes de utilizar la aplicación en un entorno real, se requiere implementar:

- Almacenamiento seguro de contraseñas mediante hashing.
- Autenticación y autorización en el servidor.
- Comunicación cifrada mediante HTTPS.
- Protección de endpoints y datos personales.
- Un mecanismo seguro de recuperación de contraseñas.

No se deben utilizar datos personales reales ni exponer públicamente el servidor mientras estas medidas no estén implementadas.

---

**Proyecto académico — CappuCare**
