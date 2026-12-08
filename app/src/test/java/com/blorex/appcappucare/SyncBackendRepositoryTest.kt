package com.blorex.appcappucare

import android.content.Context
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.repository.sync.ModoConexion
import com.blorex.appcappucare.repository.sync.SyncBackendRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncBackendRepositoryTest {

    private lateinit var servidor: MockWebServer
    private lateinit var baseUrl: String
    private lateinit var contexto: Context

    private lateinit var modoAnterior: ModoConexion
    private lateinit var urlAnterior: String
    private var mensajeAnterior: String? = null

    private lateinit var productos: MutableList<Producto>
    private lateinit var respaldoProductos: List<Producto>

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun prepararPrueba() {
        Dispatchers.setMain(dispatcher)

        contexto = RuntimeEnvironment.getApplication()

        servidor = MockWebServer()
        servidor.start()

        baseUrl = servidor.url("/")
            .toString()
            .trimEnd('/')

        modoAnterior = SyncBackendRepository.modoConexion
        urlAnterior = SyncBackendRepository.servidorUrlInput

        mensajeAnterior =
            SyncBackendRepository.ultimoMensajeSincronizacion

        SyncBackendRepository.modoConexion =
            ModoConexion.OFFLINE_ROOM

        SyncBackendRepository.servidorUrlInput = baseUrl

        SyncBackendRepository.ultimoMensajeSincronizacion =
            null

        productos =
            ProductosRepository.getProductosFicticios()
                    as MutableList<Producto>

        respaldoProductos = productos.toList()

        productos.clear()

        contexto.getSharedPreferences(
            "cappucare_sincronizacion",
            Context.MODE_PRIVATE
        ).edit().clear().commit()
    }

    @After
    fun finalizarPrueba() {
        productos.clear()
        productos.addAll(respaldoProductos)

        SyncBackendRepository.modoConexion =
            modoAnterior

        SyncBackendRepository.servidorUrlInput =
            urlAnterior

        SyncBackendRepository.ultimoMensajeSincronizacion =
            mensajeAnterior

        contexto.getSharedPreferences(
            "cappucare_sincronizacion",
            Context.MODE_PRIVATE
        ).edit().clear().commit()

        servidor.shutdown()

        Dispatchers.resetMain()
    }

    private fun prepararRespuesta(
        codigo: Int = 200,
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

    // Modos de conexión

    @Test
    fun seleccionarModoOffline() {
        SyncBackendRepository.modoConexion =
            ModoConexion.OFFLINE_ROOM

        assertEquals(
            ModoConexion.OFFLINE_ROOM,
            SyncBackendRepository.modoConexion
        )
    }

    @Test
    fun seleccionarModoOnline() {
        SyncBackendRepository.modoConexion =
            ModoConexion.ONLINE_BACKEND

        assertEquals(
            ModoConexion.ONLINE_BACKEND,
            SyncBackendRepository.modoConexion
        )
    }

    @Test
    fun cambiarUrlDelServidor() {
        SyncBackendRepository.servidorUrlInput =
            "http://192.168.1.100:3000"

        assertEquals(
            "http://192.168.1.100:3000",
            SyncBackendRepository.servidorUrlInput
        )
    }

    // Coordinación de sincronización

    @Test
    fun sincronizacionActivaIndicadorDeProceso() =
        runTest(dispatcher) {

            prepararRespuesta()

            SyncBackendRepository
                .sincronizarConServidorBackend(
                    contexto,
                    this
                )

            assertTrue(
                SyncBackendRepository.estaSincronizando
            )
        }

    @Test
    fun sincronizacionExitosaActualizaMensaje() =
        runTest(dispatcher) {

            prepararRespuesta(
                200,
                """
                {
                    "totalProductos":20,
                    "totalUsuarios":4
                }
                """.trimIndent()
            )

            SyncBackendRepository
                .sincronizarConServidorBackend(
                    contexto,
                    this
                )

            runCurrent()

            val trabajo = coroutineContext[
                kotlinx.coroutines.Job
            ]!!

            trabajo.children.toList().forEach {
                it.join()
            }

            assertTrue(
                SyncBackendRepository
                    .ultimoMensajeSincronizacion
                    ?.contains("Sincronización exitosa")
                        == true
            )

            assertTrue(
                SyncBackendRepository
                    .ultimoMensajeSincronizacion
                    ?.contains("20 productos y 4 usuarios")
                        == true
            )

            assertFalse(
                SyncBackendRepository.estaSincronizando
            )
        }

    @Test
    fun sincronizacionEvitaEjecucionesDuplicadas() =
        runTest(dispatcher) {

            prepararRespuesta()

            SyncBackendRepository
                .sincronizarConServidorBackend(
                    contexto,
                    this
                )

            SyncBackendRepository
                .sincronizarConServidorBackend(
                    contexto,
                    this
                )

            runCurrent()

            val trabajo = coroutineContext[
                kotlinx.coroutines.Job
            ]!!

            trabajo.children.toList().forEach {
                it.join()
            }

            assertEquals(1, servidor.requestCount)

            assertFalse(
                SyncBackendRepository.estaSincronizando
            )
        }

    @Test
    fun sincronizacionNormalizaUrlDelServidor() =
        runTest(dispatcher) {

            prepararRespuesta()

            SyncBackendRepository.servidorUrlInput =
                "  $baseUrl///  "

            SyncBackendRepository
                .sincronizarConServidorBackend(
                    contexto,
                    this
                )

            runCurrent()

            val trabajo = coroutineContext[
                kotlinx.coroutines.Job
            ]!!

            trabajo.children.toList().forEach {
                it.join()
            }

            val peticion = requireNotNull(
                servidor.takeRequest(
                    5,
                    TimeUnit.SECONDS
                )
            )

            assertEquals("POST", peticion.method)
            assertEquals("/api/sync", peticion.path)
        }

    // Manejo de errores

    @Test
    fun sincronizacionFallidaActualizaMensaje() =
        runTest(dispatcher) {

            prepararRespuesta(500)

            SyncBackendRepository
                .sincronizarConServidorBackend(
                    contexto,
                    this
                )

            runCurrent()

            val trabajo = coroutineContext[
                kotlinx.coroutines.Job
            ]!!

            trabajo.children.toList().forEach {
                it.join()
            }

            assertTrue(
                SyncBackendRepository
                    .ultimoMensajeSincronizacion
                    ?.contains("Código HTTP 500")
                        == true
            )

            assertFalse(
                SyncBackendRepository.estaSincronizando
            )
        }

    @Test
    fun sincronizacionConUrlInvalidaLiberaIndicador() =
        runTest(dispatcher) {

            SyncBackendRepository.servidorUrlInput =
                "url-invalida"

            SyncBackendRepository
                .sincronizarConServidorBackend(
                    contexto,
                    this
                )

            runCurrent()

            val trabajo = coroutineContext[
                kotlinx.coroutines.Job
            ]!!

            trabajo.children.toList().forEach {
                it.join()
            }

            assertTrue(
                SyncBackendRepository
                    .ultimoMensajeSincronizacion
                    ?.contains(
                        "No se pudo conectar con Spring Boot"
                    )
                        == true
            )

            assertFalse(
                SyncBackendRepository.estaSincronizando
            )
        }
}