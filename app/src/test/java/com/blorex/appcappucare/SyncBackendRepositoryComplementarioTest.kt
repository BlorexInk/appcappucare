package com.blorex.appcappucare

import android.app.Application
import android.content.Context
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.repository.sync.SyncBackendRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.mockito.Mockito

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SyncBackendRepositoryComplementarioTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var server: MockWebServer
    private lateinit var context: Context
    private lateinit var urlAnterior: String
    private var mensajeAnterior: String? = null
    private lateinit var productos: MutableList<com.blorex.appcappucare.model.Producto>
    private lateinit var respaldo: List<com.blorex.appcappucare.model.Producto>

    @Before fun preparar() {
        Dispatchers.setMain(dispatcher)
        context = RuntimeEnvironment.getApplication()
        productos = ProductosRepository.getProductosFicticios() as MutableList<com.blorex.appcappucare.model.Producto>
        respaldo = productos.toList()
        productos.clear()
        context.getSharedPreferences("cappucare_sincronizacion", Context.MODE_PRIVATE).edit().clear().commit()
        server = MockWebServer()
        server.start()
        urlAnterior = SyncBackendRepository.servidorUrlInput
        mensajeAnterior = SyncBackendRepository.ultimoMensajeSincronizacion
        SyncBackendRepository.servidorUrlInput = server.url("/").toString().trimEnd('/')
    }

    @After fun limpiar() {
        SyncBackendRepository.servidorUrlInput = urlAnterior
        SyncBackendRepository.ultimoMensajeSincronizacion = mensajeAnterior
        productos.clear()
        productos.addAll(respaldo)
        server.shutdown()
        Dispatchers.resetMain()
    }

    @Test fun esperaOperacionExclusiva() = runTest(dispatcher) {
        val liberar = CompletableDeferred<Unit>()
        val bloqueo = launch { ProductosRepository.ejecutarOperacionExclusiva { liberar.await() } }
        runCurrent()
        server.enqueue(MockResponse().setBody("{}"))
        SyncBackendRepository.sincronizarConServidorBackend(context, this)
        runCurrent()
        try {
            assertTrue(SyncBackendRepository.estaSincronizando)
            assertEquals("Esperando operaciones pendientes...", SyncBackendRepository.ultimoMensajeSincronizacion)
            assertEquals(0, server.requestCount)
        } finally { liberar.complete(Unit); bloqueo.join() }
        coroutineContext[Job]!!.children.toList().forEach { it.join() }
        assertFalse(SyncBackendRepository.estaSincronizando)
        assertEquals(1, server.requestCount)
    }

    @Test fun cancelarMientrasEsperaNoEnviaPeticion() = runTest(dispatcher) {
        val liberar = CompletableDeferred<Unit>()
        val bloqueo = launch { ProductosRepository.ejecutarOperacionExclusiva { liberar.await() } }
        runCurrent()
        val job = SupervisorJob(coroutineContext[Job])
        try {
            SyncBackendRepository.sincronizarConServidorBackend(context, CoroutineScope(dispatcher + job))
            runCurrent()
            assertTrue(SyncBackendRepository.estaSincronizando)
            job.cancelAndJoin()
            assertEquals(0, server.requestCount)
            assertFalse(SyncBackendRepository.estaSincronizando)
        } finally { job.cancel(); liberar.complete(Unit); bloqueo.join() }
    }

    @Test fun permiteSincronizarDespuesDeCancelar() = runTest(dispatcher) {
        val liberar = CompletableDeferred<Unit>()
        val bloqueo = launch { ProductosRepository.ejecutarOperacionExclusiva { liberar.await() } }
        runCurrent()
        val job = SupervisorJob(coroutineContext[Job])
        try {
            SyncBackendRepository.sincronizarConServidorBackend(context, CoroutineScope(dispatcher + job))
            runCurrent()
            job.cancelAndJoin()
        } finally { job.cancel(); liberar.complete(Unit); bloqueo.join() }
        server.enqueue(MockResponse().setBody("{}"))
        SyncBackendRepository.sincronizarConServidorBackend(context, this)
        coroutineContext[Job]!!.children.toList().forEach { it.join() }
        assertEquals(1, server.requestCount)
        assertFalse(SyncBackendRepository.estaSincronizando)
    }

    @Test fun permiteReintentarDespuesDeErrorHttp() = runTest(dispatcher) {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(MockResponse().setBody("{}"))
        SyncBackendRepository.sincronizarConServidorBackend(context, this)
        coroutineContext[Job]!!.children.toList().forEach { it.join() }
        assertFalse(SyncBackendRepository.estaSincronizando)
        assertTrue(SyncBackendRepository.ultimoMensajeSincronizacion.orEmpty().contains("500"))
        SyncBackendRepository.sincronizarConServidorBackend(context, this)
        coroutineContext[Job]!!.children.toList().forEach { it.join() }
        assertEquals(2, server.requestCount)
        assertFalse(SyncBackendRepository.estaSincronizando)
        assertTrue(SyncBackendRepository.ultimoMensajeSincronizacion.orEmpty().contains("exitosa"))
    }

    @Test fun excepcionInesperadaLiberaIndicador() = runTest(dispatcher) {
        val contextoFallido = Mockito.mock(Context::class.java)
        Mockito.`when`(contextoFallido.applicationContext).thenThrow(IllegalStateException("fallo simulado"))
        SyncBackendRepository.sincronizarConServidorBackend(contextoFallido, this)
        coroutineContext[Job]!!.children.toList().forEach { it.join() }
        assertTrue(SyncBackendRepository.ultimoMensajeSincronizacion.orEmpty().contains("fallo simulado"))
        assertFalse(SyncBackendRepository.estaSincronizando)
        assertEquals(0, server.requestCount)
    }
}
