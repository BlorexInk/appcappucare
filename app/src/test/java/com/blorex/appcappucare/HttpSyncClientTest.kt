package com.blorex.appcappucare

import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.repository.sync.HttpSyncClient
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit
import android.content.Context
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.repository.ConfiguracionAppRepository
import com.blorex.appcappucare.repository.GamaColorApp
import com.blorex.appcappucare.repository.sync.EliminacionesPendientesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.robolectric.RuntimeEnvironment
import android.net.Uri
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HttpSyncClientTest {

    private lateinit var servidor: MockWebServer
    private lateinit var baseUrl: String

    private val producto = Producto(
        codigo = "PROD-001",
        nombre = "Paracetamol",
        descripcion = "Producto de prueba",
        valor = 2500.50,
        cantidadDisponible = 20,
        unidadMedida = "Unidad",
        nivelMinimo = 5,
        estadoStock = EstadoStock.DISPONIBLE,
        imagenes = listOf(
            "https://example.com/producto.jpg"
        )
    )

    @Before
    fun prepararPrueba() {
        servidor = MockWebServer()
        servidor.start()

        baseUrl = servidor.url("/")
            .toString()
            .trimEnd('/')
    }

    @After
    fun finalizarPrueba() {
        servidor.shutdown()
    }

    private fun prepararRespuesta(
        codigo: Int,
        cuerpo: String = "{}"
    ) {
        servidor.enqueue(
            MockResponse()
                .setResponseCode(codigo)
                .setHeader(
                    "Content-Type",
                    "application/json"
                )
                .setBody(cuerpo)
        )
    }

    // Creación de productos

    @Test
    fun crearProductoCorrectamente() = runBlocking {
        prepararRespuesta(201)

        val resultado =
            HttpSyncClient.guardarProductoServidor(
                baseUrl,
                producto,
                false
            )

        assertTrue(resultado)

        val peticion = requireNotNull(
            servidor.takeRequest(5, TimeUnit.SECONDS)
        )

        assertEquals("POST", peticion.method)
        assertEquals("/api/productos", peticion.path)
    }

    @Test
    fun crearProductoEnviaTodosLosCampos() = runBlocking {
        prepararRespuesta(201)

        assertTrue(
            HttpSyncClient.guardarProductoServidor(
                baseUrl,
                producto,
                false
            )
        )

        val peticion = requireNotNull(
            servidor.takeRequest(5, TimeUnit.SECONDS)
        )

        val json = JSONObject(
            peticion.body.readUtf8()
        )

        assertEquals(
            producto.codigo,
            json.getString("codigo")
        )

        assertEquals(
            producto.nombre,
            json.getString("nombre")
        )

        assertEquals(
            producto.descripcion,
            json.getString("descripcion")
        )

        assertEquals(
            producto.valor,
            json.getDouble("valor"),
            0.001
        )

        assertEquals(
            producto.cantidadDisponible,
            json.getInt("cantidadDisponible")
        )

        assertEquals(
            producto.unidadMedida,
            json.getString("unidadMedida")
        )

        assertEquals(
            producto.nivelMinimo,
            json.getInt("nivelMinimo")
        )

        assertEquals(
            producto.estadoStock.name,
            json.getString("estadoStock")
        )

        val imagenes = json.getJSONArray("imagenes")

        assertEquals(1, imagenes.length())

        assertEquals(
            producto.imagenes.first(),
            imagenes.getString(0)
        )
    }

    @Test
    fun crearProductoSinImagenes() = runBlocking {
        prepararRespuesta(201)

        val productoSinImagenes = producto.copy(
            imagenes = emptyList()
        )

        assertTrue(
            HttpSyncClient.guardarProductoServidor(
                baseUrl,
                productoSinImagenes,
                false
            )
        )

        val peticion = requireNotNull(
            servidor.takeRequest(5, TimeUnit.SECONDS)
        )

        val json = JSONObject(
            peticion.body.readUtf8()
        )

        assertEquals(
            0,
            json.getJSONArray("imagenes").length()
        )
    }

    @Test
    fun crearProductoDuplicadoRetornaFalse() = runBlocking {
        prepararRespuesta(
            409,
            """{"error":"Producto duplicado"}"""
        )

        assertFalse(
            HttpSyncClient.guardarProductoServidor(
                baseUrl,
                producto,
                false
            )
        )
    }

    @Test
    fun crearProductoInvalidoRetornaFalse() = runBlocking {
        prepararRespuesta(400)

        assertFalse(
            HttpSyncClient.guardarProductoServidor(
                baseUrl,
                producto,
                false
            )
        )
    }

    // Edición de productos

    @Test
    fun editarProductoCorrectamente() = runBlocking {
        prepararRespuesta(200)

        val productoEditado = producto.copy(
            nombre = "Paracetamol actualizado",
            valor = 3000.0
        )

        assertTrue(
            HttpSyncClient.guardarProductoServidor(
                baseUrl,
                productoEditado,
                true
            )
        )

        val peticion = requireNotNull(
            servidor.takeRequest(5, TimeUnit.SECONDS)
        )

        assertEquals("PUT", peticion.method)

        assertEquals(
            "/api/productos/PROD-001",
            peticion.path
        )

        val json = JSONObject(
            peticion.body.readUtf8()
        )

        assertEquals(
            "Paracetamol actualizado",
            json.getString("nombre")
        )

        assertEquals(
            3000.0,
            json.getDouble("valor"),
            0.001
        )
    }

    @Test
    fun editarProductoCodificaCaracteresEspeciales() =
        runBlocking {

            prepararRespuesta(200)

            val productoEspecial = producto.copy(
                codigo = "PROD 001/A"
            )

            assertTrue(
                HttpSyncClient.guardarProductoServidor(
                    baseUrl,
                    productoEspecial,
                    true
                )
            )

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            assertEquals(
                "/api/productos/PROD%20001%2FA",
                peticion.path
            )
        }

    @Test
    fun editarProductoInexistenteRetornaFalse() =
        runBlocking {

            prepararRespuesta(404)

            assertFalse(
                HttpSyncClient.guardarProductoServidor(
                    baseUrl,
                    producto,
                    true
                )
            )
        }

    // Normalización de URL y excepciones

    @Test
    fun guardarProductoNormalizaUrlBase() = runBlocking {
        prepararRespuesta(201)

        assertTrue(
            HttpSyncClient.guardarProductoServidor(
                "  $baseUrl///  ",
                producto,
                false
            )
        )

        val peticion = requireNotNull(
            servidor.takeRequest(5, TimeUnit.SECONDS)
        )

        assertEquals(
            "/api/productos",
            peticion.path
        )
    }

    @Test
    fun guardarProductoConUrlInvalidaRetornaFalse() =
        runBlocking {

            assertFalse(
                HttpSyncClient.guardarProductoServidor(
                    "url-invalida",
                    producto,
                    false
                )
            )
        }
    // Eliminación de productos

    @Test
    fun eliminarProductoCorrectamente() = runBlocking {
        prepararRespuesta(200)

        assertTrue(
            HttpSyncClient.eliminarProductoServidor(
                baseUrl,
                "PROD-001"
            )
        )

        val peticion = requireNotNull(
            servidor.takeRequest(5, TimeUnit.SECONDS)
        )

        assertEquals("DELETE", peticion.method)

        assertEquals(
            "/api/productos/PROD-001",
            peticion.path
        )
    }

    @Test
    fun eliminarProductoConRespuesta204() = runBlocking {
        prepararRespuesta(204, "")

        assertTrue(
            HttpSyncClient.eliminarProductoServidor(
                baseUrl,
                "PROD-001"
            )
        )
    }

    @Test
    fun eliminarProductoInexistenteRetornaTrue() =
        runBlocking {

            prepararRespuesta(404)

            assertTrue(
                HttpSyncClient.eliminarProductoServidor(
                    baseUrl,
                    "NO-EXISTE"
                )
            )
        }

    @Test
    fun eliminarProductoConError400RetornaFalse() =
        runBlocking {

            prepararRespuesta(400)

            assertFalse(
                HttpSyncClient.eliminarProductoServidor(
                    baseUrl,
                    "PROD-001"
                )
            )
        }

    @Test
    fun eliminarProductoConError500RetornaFalse() =
        runBlocking {

            prepararRespuesta(500)

            assertFalse(
                HttpSyncClient.eliminarProductoServidor(
                    baseUrl,
                    "PROD-001"
                )
            )
        }

    @Test
    fun eliminarProductoCodificaCaracteresEspeciales() =
        runBlocking {

            prepararRespuesta(200)

            assertTrue(
                HttpSyncClient.eliminarProductoServidor(
                    "  $baseUrl///  ",
                    "PROD 001/A"
                )
            )

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            assertEquals("DELETE", peticion.method)

            assertEquals(
                "/api/productos/PROD%20001%2FA",
                peticion.path
            )
        }

    @Test
    fun eliminarProductoConUrlInvalidaRetornaFalse() =
        runBlocking {

            assertFalse(
                HttpSyncClient.eliminarProductoServidor(
                    "url-invalida",
                    "PROD-001"
                )
            )
        }
    // Sincronización completa

    private suspend fun conEntornoSync(
        prueba: suspend (Context) -> Unit
    ) {
        val contexto = RuntimeEnvironment.getApplication()

        val preferencias = contexto.getSharedPreferences(
            "cappucare_sincronizacion",
            Context.MODE_PRIVATE
        )

        val productos =
            ProductosRepository.getProductosFicticios()
                    as MutableList<Producto>

        val respaldoProductos = productos.toList()

        val logoAnterior =
            ConfiguracionAppRepository.logoAppUri

        val gamaAnterior =
            ConfiguracionAppRepository.gamaColorSeleccionada

        Dispatchers.setMain(UnconfinedTestDispatcher())

        try {
            preferencias.edit().clear().commit()

            productos.clear()
            productos.add(producto)

            ConfiguracionAppRepository.logoAppUri =
                "asset://logo_prueba.png"

            ConfiguracionAppRepository.gamaColorSeleccionada =
                GamaColorApp.VERDE_SALUD

            prueba(contexto)

        } finally {
            productos.clear()
            productos.addAll(respaldoProductos)

            ConfiguracionAppRepository.logoAppUri =
                logoAnterior

            ConfiguracionAppRepository.gamaColorSeleccionada =
                gamaAnterior

            preferencias.edit().clear().commit()

            Dispatchers.resetMain()
        }
    }

    @Test
    fun sincronizacionCompletaExitosa() = runBlocking {
        conEntornoSync { contexto ->

            prepararRespuesta(
                200,
                """{"totalProductos":1,"totalUsuarios":0}"""
            )

            val resultado =
                HttpSyncClient.procesarSincronizacionCompleta(
                    contexto,
                    baseUrl
                )

            assertTrue(resultado.exitoso)

            assertTrue(
                resultado.mensaje.contains(
                    "Sincronización exitosa"
                )
            )

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            assertEquals("POST", peticion.method)
            assertEquals("/api/sync", peticion.path)
        }
    }

    @Test
    fun sincronizacionCalculaTotalDeElementos() =
        runBlocking {

            conEntornoSync { contexto ->

                prepararRespuesta(
                    200,
                    """
                    {
                        "totalProductos":20,
                        "totalUsuarios":4
                    }
                    """.trimIndent()
                )

                val resultado =
                    HttpSyncClient.procesarSincronizacionCompleta(
                        contexto,
                        baseUrl
                    )

                assertTrue(resultado.exitoso)
                assertEquals(24, resultado.totalSincronizados)
            }
        }

    @Test
    fun sincronizacionEnviaInventarioCorrectamente() =
        runBlocking {

            conEntornoSync { contexto ->

                prepararRespuesta(200)

                val resultado =
                    HttpSyncClient.procesarSincronizacionCompleta(
                        contexto,
                        baseUrl
                    )

                assertTrue(resultado.exitoso)

                val peticion = requireNotNull(
                    servidor.takeRequest(5, TimeUnit.SECONDS)
                )

                val json = JSONObject(
                    peticion.body.readUtf8()
                )

                val productos = json.getJSONArray("productos")

                assertEquals(1, productos.length())

                val enviado = productos.getJSONObject(0)

                assertEquals(
                    producto.codigo,
                    enviado.getString("codigo")
                )

                assertEquals(
                    producto.nombre,
                    enviado.getString("nombre")
                )

                assertEquals(
                    producto.valor,
                    enviado.getDouble("valor"),
                    0.001
                )

                assertEquals(
                    producto.cantidadDisponible,
                    enviado.getInt("cantidadDisponible")
                )

                assertEquals(
                    producto.imagenes.first(),
                    enviado.getJSONArray("imagenes")
                        .getString(0)
                )

                assertTrue(json.has("usuarios"))
            }
        }

    @Test
    fun sincronizacionEnviaConfiguracionCorrectamente() =
        runBlocking {

            conEntornoSync { contexto ->

                prepararRespuesta(200)

                assertTrue(
                    HttpSyncClient.procesarSincronizacionCompleta(
                        contexto,
                        baseUrl
                    ).exitoso
                )

                val peticion = requireNotNull(
                    servidor.takeRequest(5, TimeUnit.SECONDS)
                )

                val json = JSONObject(
                    peticion.body.readUtf8()
                )

                val configuracion =
                    json.getJSONObject("configuracion")

                assertEquals(
                    "asset://logo_prueba.png",
                    configuracion.getString("logoAppUri")
                )

                assertEquals(
                    "VERDE_SALUD",
                    configuracion.getString("gamaColor")
                )
            }
        }

    @Test
    fun sincronizacionProcesaEliminacionesPendientes() =
        runBlocking {

            conEntornoSync { contexto ->

                EliminacionesPendientesRepository.registrar(
                    contexto,
                    "PROD-ELIMINADO"
                )

                prepararRespuesta(204, "")
                prepararRespuesta(200)

                val resultado =
                    HttpSyncClient.procesarSincronizacionCompleta(
                        contexto,
                        baseUrl
                    )

                assertTrue(resultado.exitoso)

                val primeraPeticion = requireNotNull(
                    servidor.takeRequest(5, TimeUnit.SECONDS)
                )

                val segundaPeticion = requireNotNull(
                    servidor.takeRequest(5, TimeUnit.SECONDS)
                )

                assertEquals(
                    "DELETE",
                    primeraPeticion.method
                )

                assertEquals(
                    "/api/productos/PROD-ELIMINADO",
                    primeraPeticion.path
                )

                assertEquals(
                    "/api/sync",
                    segundaPeticion.path
                )

                assertTrue(
                    EliminacionesPendientesRepository
                        .obtenerPendientes(contexto)
                        .isEmpty()
                )
            }
        }

    @Test
    fun sincronizacionSeInterrumpeSiFallaEliminacion() =
        runBlocking {

            conEntornoSync { contexto ->

                EliminacionesPendientesRepository.registrar(
                    contexto,
                    "PROD-ELIMINADO"
                )

                prepararRespuesta(500)

                val resultado =
                    HttpSyncClient.procesarSincronizacionCompleta(
                        contexto,
                        baseUrl
                    )

                assertFalse(resultado.exitoso)

                assertTrue(
                    resultado.mensaje.contains(
                        "No se pudo completar la eliminación pendiente"
                    )
                )

                assertTrue(
                    EliminacionesPendientesRepository
                        .obtenerPendientes(contexto)
                        .contains("PROD-ELIMINADO")
                )

                assertEquals(1, servidor.requestCount)
            }
        }

    @Test
    fun sincronizacionManejaErrorDelServidor() =
        runBlocking {

            conEntornoSync { contexto ->

                prepararRespuesta(500)

                val resultado =
                    HttpSyncClient.procesarSincronizacionCompleta(
                        contexto,
                        baseUrl
                    )

                assertFalse(resultado.exitoso)

                assertTrue(
                    resultado.mensaje.contains(
                        "Código HTTP 500"
                    )
                )

                assertEquals(0, resultado.totalSincronizados)
            }
        }

    @Test
    fun sincronizacionManejaRespuestaJsonInvalida() =
        runBlocking {

            conEntornoSync { contexto ->

                prepararRespuesta(
                    200,
                    "Respuesta inválida"
                )

                val resultado =
                    HttpSyncClient.procesarSincronizacionCompleta(
                        contexto,
                        baseUrl
                    )

                assertFalse(resultado.exitoso)

                assertTrue(
                    resultado.mensaje.contains(
                        "No se pudo conectar con Spring Boot"
                    )
                )
            }
        }
    // Subida y reutilización de fotografías

    private fun conImagenLocal(
        prueba: (Context, String) -> Unit
    ) {
        val contexto = RuntimeEnvironment.getApplication()

        val preferencias = contexto.getSharedPreferences(
            "cappucare_imagenes_sincronizadas",
            Context.MODE_PRIVATE
        )

        val archivo = File.createTempFile(
            "foto_prueba_",
            ".jpg",
            contexto.cacheDir
        )

        archivo.writeBytes(
            byteArrayOf(1, 2, 3, 4, 5)
        )

        val uri = Uri.fromFile(archivo).toString()

        try {
            preferencias.edit().clear().commit()

            prueba(contexto, uri)

        } finally {
            archivo.delete()
            preferencias.edit().clear().commit()
        }
    }

    @Test
    fun subirFotografiaCorrectamente() {
        conImagenLocal { contexto, uri ->

            val urlRemota =
                "$baseUrl/uploads/foto_prueba.jpg"

            prepararRespuesta(
                200,
                """{"url":"$urlRemota"}"""
            )

            val resultado =
                HttpSyncClient.subirImagenBinariaServidor(
                    contexto,
                    baseUrl,
                    uri
                )

            assertEquals(urlRemota, resultado)

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            assertEquals("POST", peticion.method)
            assertEquals("/api/upload", peticion.path)

            assertTrue(
                peticion.getHeader("Content-Type")
                    ?.startsWith("multipart/form-data")
                        == true
            )

            val cuerpo = peticion.body.readUtf8()

            assertTrue(
                cuerpo.contains("name=\"imagen\"")
            )

            assertTrue(
                cuerpo.contains("foto_galeria.jpg")
            )

            assertTrue(
                cuerpo.contains("Content-Type: image/jpeg")
            )
        }
    }

    @Test
    fun subirFotografiaGuardaUrlEnPreferencias() {
        conImagenLocal { contexto, uri ->

            val urlRemota =
                "$baseUrl/uploads/foto_prueba.jpg"

            prepararRespuesta(
                200,
                """{"url":"$urlRemota"}"""
            )

            HttpSyncClient.subirImagenBinariaServidor(
                contexto,
                baseUrl,
                uri
            )

            val preferencias =
                contexto.getSharedPreferences(
                    "cappucare_imagenes_sincronizadas",
                    Context.MODE_PRIVATE
                )

            assertEquals(
                urlRemota,
                preferencias.getString(
                    "$baseUrl|$uri",
                    null
                )
            )
        }
    }

    @Test
    fun reutilizarFotografiaPreviamenteSubida() {
        conImagenLocal { contexto, uri ->

            val urlRemota =
                "$baseUrl/uploads/foto_existente.jpg"

            contexto.getSharedPreferences(
                "cappucare_imagenes_sincronizadas",
                Context.MODE_PRIVATE
            ).edit()
                .putString("$baseUrl|$uri", urlRemota)
                .commit()

            prepararRespuesta(200)

            val resultado =
                HttpSyncClient.subirImagenBinariaServidor(
                    contexto,
                    baseUrl,
                    uri
                )

            assertEquals(urlRemota, resultado)

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            assertEquals("GET", peticion.method)

            assertEquals(
                "/uploads/foto_existente.jpg",
                peticion.path
            )

            assertEquals(1, servidor.requestCount)
        }
    }

    @Test
    fun volverASubirFotografiaSiYaNoExisteEnServidor() {
        conImagenLocal { contexto, uri ->

            val urlAnterior =
                "$baseUrl/uploads/foto_antigua.jpg"

            val urlNueva =
                "$baseUrl/uploads/foto_nueva.jpg"

            contexto.getSharedPreferences(
                "cappucare_imagenes_sincronizadas",
                Context.MODE_PRIVATE
            ).edit()
                .putString("$baseUrl|$uri", urlAnterior)
                .commit()

            prepararRespuesta(404)

            prepararRespuesta(
                200,
                """{"url":"$urlNueva"}"""
            )

            val resultado =
                HttpSyncClient.subirImagenBinariaServidor(
                    contexto,
                    baseUrl,
                    uri
                )

            assertEquals(urlNueva, resultado)

            val primeraPeticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            val segundaPeticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            assertEquals("GET", primeraPeticion.method)
            assertEquals("POST", segundaPeticion.method)
            assertEquals("/api/upload", segundaPeticion.path)
            assertEquals(2, servidor.requestCount)
        }
    }

    @Test
    fun subirFotografiaConErrorHttpRetornaNull() {
        conImagenLocal { contexto, uri ->

            prepararRespuesta(500)

            val resultado =
                HttpSyncClient.subirImagenBinariaServidor(
                    contexto,
                    baseUrl,
                    uri
                )

            assertNull(resultado)
        }
    }

    @Test
    fun subirFotografiaConRespuestaJsonInvalida() {
        conImagenLocal { contexto, uri ->

            prepararRespuesta(
                200,
                "Respuesta inválida"
            )

            val resultado =
                HttpSyncClient.subirImagenBinariaServidor(
                    contexto,
                    baseUrl,
                    uri
                )

            assertNull(resultado)
        }
    }

    @Test
    fun subirFotografiaRechazaUrlRemotaInvalida() {
        conImagenLocal { contexto, uri ->

            prepararRespuesta(
                200,
                """{"url":"ruta-invalida.jpg"}"""
            )

            val resultado =
                HttpSyncClient.subirImagenBinariaServidor(
                    contexto,
                    baseUrl,
                    uri
                )

            assertNull(resultado)
        }
    }

    @Test
    fun subirFotografiaLocalInexistenteRetornaNull() {
        conImagenLocal { contexto, uri ->

            val archivo = File(
                requireNotNull(Uri.parse(uri).path)
            )

            archivo.delete()

            val resultado =
                HttpSyncClient.subirImagenBinariaServidor(
                    contexto,
                    baseUrl,
                    uri
                )

            assertNull(resultado)
            assertEquals(0, servidor.requestCount)
        }
    }
    // Envío de configuración al servidor

    @Test
    fun enviarConfiguracionCorrectamente() = runBlocking {
        conEntornoSync { _ ->

            prepararRespuesta(200)

            assertTrue(
                HttpSyncClient.enviarConfiguracionAlServidor(
                    baseUrl
                )
            )

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            assertEquals("POST", peticion.method)

            assertEquals(
                "/api/configuracion",
                peticion.path
            )
        }
    }

    @Test
    fun enviarConfiguracionIncluyeLogoYGama() = runBlocking {
        conEntornoSync { _ ->

            ConfiguracionAppRepository.logoAppUri =
                "asset://logo_prueba.png"

            ConfiguracionAppRepository.gamaColorSeleccionada =
                GamaColorApp.AZUL_CORPORATIVO

            prepararRespuesta(200)

            assertTrue(
                HttpSyncClient.enviarConfiguracionAlServidor(
                    baseUrl
                )
            )

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            val json = JSONObject(
                peticion.body.readUtf8()
            )

            assertEquals(
                "asset://logo_prueba.png",
                json.getString("logoAppUri")
            )

            assertEquals(
                "AZUL_CORPORATIVO",
                json.getString("gamaColor")
            )
        }
    }

    @Test
    fun enviarConfiguracionSinLogo() = runBlocking {
        conEntornoSync { _ ->

            ConfiguracionAppRepository.logoAppUri = ""

            prepararRespuesta(200)

            assertTrue(
                HttpSyncClient.enviarConfiguracionAlServidor(
                    baseUrl
                )
            )

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            val json = JSONObject(
                peticion.body.readUtf8()
            )

            assertEquals(
                "",
                json.getString("logoAppUri")
            )
        }
    }

    @Test
    fun enviarConfiguracionConError400() = runBlocking {
        conEntornoSync { _ ->

            prepararRespuesta(400)

            assertFalse(
                HttpSyncClient.enviarConfiguracionAlServidor(
                    baseUrl
                )
            )
        }
    }

    @Test
    fun enviarConfiguracionConError500() = runBlocking {
        conEntornoSync { _ ->

            prepararRespuesta(500)

            assertFalse(
                HttpSyncClient.enviarConfiguracionAlServidor(
                    baseUrl
                )
            )
        }
    }

    @Test
    fun enviarConfiguracionConUrlInvalida() = runBlocking {
        assertFalse(
            HttpSyncClient.enviarConfiguracionAlServidor(
                "url-invalida"
            )
        )
    }

    // Eliminación remota de usuarios
    @Test
    fun eliminarUsuarioRemotoCorrectamente() = runBlocking {
        prepararRespuesta(200)
        assertTrue(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "usuario_test"))
        val peticion = requireNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("DELETE", peticion.method)
        assertEquals("/api/usuarios/usuario_test", peticion.path)
    }

    @Test
    fun eliminarUsuarioRemoto204() = runBlocking {
        prepararRespuesta(204, "")
        assertTrue(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "usuario_test"))
    }

    @Test
    fun eliminarUsuarioNormalizaUrlYNombre() = runBlocking {
        prepararRespuesta(200)
        assertTrue(HttpSyncClient.eliminarUsuarioServidor("  $baseUrl///  ", "  usuario_test  "))
        assertEquals("/api/usuarios/usuario_test", requireNotNull(servidor.takeRequest(5, TimeUnit.SECONDS)).path)
    }

    @Test
    fun eliminarUsuarioCodificaNombre() = runBlocking {
        prepararRespuesta(200)
        assertTrue(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "usuario prueba"))
        assertEquals("/api/usuarios/usuario%20prueba", requireNotNull(servidor.takeRequest(5, TimeUnit.SECONDS)).path)
    }

    @Test
    fun eliminarUsuarioVacioNoEnviaPeticion() = runBlocking {
        assertFalse(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "   "))
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun eliminarUsuarioPrincipalNoEnviaPeticion() = runBlocking {
        assertFalse(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "  BLOREX  "))
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun eliminarUsuarioError403() = runBlocking {
        prepararRespuesta(403)
        assertFalse(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "usuario_test"))
    }

    @Test
    fun eliminarUsuarioError404() = runBlocking {
        prepararRespuesta(404)
        assertFalse(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "usuario_test"))
    }

    @Test
    fun eliminarUsuarioError503() = runBlocking {
        prepararRespuesta(503)
        assertFalse(HttpSyncClient.eliminarUsuarioServidor(baseUrl, "usuario_test"))
    }

    @Test
    fun eliminarUsuarioUrlInvalida() = runBlocking {
        assertFalse(HttpSyncClient.eliminarUsuarioServidor("url-invalida", "usuario_test"))
    }

    @Test
    fun sincronizacionProcesaUsuariosPendientes() = runBlocking {
        conEntornoSync { contexto ->
            assertTrue(EliminacionesPendientesRepository.registrarUsuario(contexto, "usuario_test"))
            prepararRespuesta(200)
            prepararRespuesta(200)
            assertTrue(HttpSyncClient.procesarSincronizacionCompleta(contexto, baseUrl).exitoso)
            val primera = requireNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
            val segunda = requireNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
            assertEquals("DELETE", primera.method)
            assertEquals("/api/usuarios/usuario_test", primera.path)
            assertEquals("POST", segunda.method)
            assertEquals("/api/sync", segunda.path)
            assertTrue(EliminacionesPendientesRepository.obtenerUsuariosPendientes(contexto).isEmpty())
        }
    }

    @Test
    fun sincronizacionConservaUsuarioPendienteSiFallaServidor() = runBlocking {
        conEntornoSync { contexto ->
            assertTrue(EliminacionesPendientesRepository.registrarUsuario(contexto, "usuario_test"))
            prepararRespuesta(503)
            assertFalse(HttpSyncClient.procesarSincronizacionCompleta(contexto, baseUrl).exitoso)
            assertTrue(EliminacionesPendientesRepository.obtenerUsuariosPendientes(contexto).contains("usuario_test"))
            assertEquals(1, servidor.requestCount)
        }
    }
}
