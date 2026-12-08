package com.blorex.appcappucare

import android.content.Context
import android.net.Uri
import java.io.File
import org.json.JSONObject
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.MockResponse
import java.util.concurrent.TimeUnit
import androidx.room.Room
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.repository.sync.EliminacionesPendientesRepository
import com.blorex.appcappucare.repository.sync.ModoConexion
import com.blorex.appcappucare.repository.sync.SyncBackendRepository
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.ProductoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductosRepositoryPersistenciaTest {

    private lateinit var context: Context
    private lateinit var db: AppRoomDatabase

    private val repository = ProductosRepository

    private var modoAnterior = ModoConexion.OFFLINE_ROOM

    private var dbAnterior: Any? = null
    private var contextAnterior: Any? = null

    private var productosAnteriores = emptyList<Producto>()

    private val campoDb =
        ProductosRepository::class.java
            .getDeclaredField("roomDatabase")
            .apply { isAccessible = true }

    private val campoContext =
        ProductosRepository::class.java
            .getDeclaredField("appContext")
            .apply { isAccessible = true }

    @Suppress("UNCHECKED_CAST")
    private fun listaProductos(): MutableList<Producto> {
        return repository.getProductosFicticios()
                as MutableList<Producto>
    }

    private fun esperarOperaciones() {
        runBlocking {
            withTimeout(10000L) {
                repository.ejecutarOperacionExclusiva {
                    Unit
                }
            }
        }
    }

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        context = RuntimeEnvironment.getApplication()

        modoAnterior = SyncBackendRepository.modoConexion
        dbAnterior = campoDb.get(repository)
        contextAnterior = campoContext.get(repository)
        productosAnteriores = listaProductos().toList()

        SyncBackendRepository.modoConexion =
            ModoConexion.OFFLINE_ROOM

        db = Room.inMemoryDatabaseBuilder(
            context,
            AppRoomDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()

        campoDb.set(repository, db)
        campoContext.set(repository, context)

        listaProductos().clear()

        context.getSharedPreferences(
            "cappucare_inventario",
            Context.MODE_PRIVATE
        ).edit().clear().commit()

        context.getSharedPreferences(
            "cappucare_sincronizacion",
            Context.MODE_PRIVATE
        ).edit().clear().commit()
    }

    @After
    fun finalizar() {
        try {
            esperarOperaciones()
        } finally {
            listaProductos().clear()
            listaProductos().addAll(productosAnteriores)

            campoDb.set(repository, dbAnterior)
            campoContext.set(repository, contextAnterior)

            SyncBackendRepository.modoConexion = modoAnterior

            if (::db.isInitialized) {
                db.close()
            }

            Dispatchers.resetMain()
        }
    }

    private fun crearProducto(
        codigo: String = "PERSIST-001",
        cantidad: Int = 20
    ): Producto {
        return Producto(
            codigo = codigo,
            nombre = "Producto de prueba",
            descripcion = "Prueba de persistencia",
            valor = 2500.50,
            cantidadDisponible = cantidad,
            unidadMedida = "Caja",
            nivelMinimo = 5,
            estadoStock = EstadoStock.DISPONIBLE,
            imagenes = listOf("foto.jpg")
        )
    }

    private fun marcarInventarioInicializado() {
        context.getSharedPreferences(
            "cappucare_inventario",
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean("inventario_inicializado", true)
            .commit()
    }

    // Inicializacion y carga

    @Test
    fun primeraCargaGeneraInventarioInicial() {
        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        assertEquals(20, listaProductos().size)
        assertEquals(20, db.productoDao().obtenerTodos().size)
    }

    @Test
    fun primeraCargaRegistraInicializacion() {
        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        val inicializado = context.getSharedPreferences(
            "cappucare_inventario",
            Context.MODE_PRIVATE
        ).getBoolean("inventario_inicializado", false)

        assertTrue(inicializado)
    }

    @Test
    fun segundaCargaNoDuplicaInventario() {
        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        assertEquals(20, listaProductos().size)
        assertEquals(20, db.productoDao().obtenerTodos().size)
    }

    @Test
    fun cargarInventarioExistenteNoAgregaProductosIniciales() {
        val producto = crearProducto()

        db.productoDao().guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        assertEquals(listOf(producto), listaProductos())
    }

    @Test
    fun inventarioInicializadoVacioPermaneceVacio() {
        marcarInventarioInicializado()

        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        assertTrue(listaProductos().isEmpty())
        assertTrue(db.productoDao().obtenerTodos().isEmpty())
    }

    @Test
    fun eliminacionesPendientesEvitanPrecargaInicial() {
        assertTrue(
            EliminacionesPendientesRepository.registrar(
                context,
                "PERSIST-ELIMINADO"
            )
        )

        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        assertTrue(listaProductos().isEmpty())
        assertTrue(db.productoDao().obtenerTodos().isEmpty())
    }

    @Test
    fun cargarSinBaseDeDatosNoModificaInventario() {
        campoDb.set(repository, null)

        repository.cargarDesdeBaseDeDatos()

        assertTrue(listaProductos().isEmpty())
    }

    @Test
    fun cargarSinContextoNoModificaInventario() {
        campoContext.set(repository, null)

        repository.cargarDesdeBaseDeDatos()

        assertTrue(listaProductos().isEmpty())
    }

    // Creacion y actualizacion

    @Test
    fun agregarProductoPersisteEnRoom() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        val guardados = db.productoDao().obtenerTodos()

        assertEquals(1, guardados.size)
        assertEquals(producto, guardados.first().toDomainModel())
    }

    @Test
    fun agregarProductoAgotadoPersisteEstadoCorrecto() {
        val producto = crearProducto(cantidad = 0)

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        val guardado = db.productoDao()
            .obtenerTodos()
            .first()
            .toDomainModel()

        assertEquals(EstadoStock.AGOTADO, guardado.estadoStock)
    }

    @Test
    fun agregarDuplicadoNoModificaRoom() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        assertFalse(
            repository.agregarProducto(
                producto.copy(nombre = "Duplicado")
            )
        )

        esperarOperaciones()

        assertEquals(1, db.productoDao().obtenerTodos().size)

        assertEquals(
            producto.nombre,
            db.productoDao().obtenerTodos().first().nombre
        )
    }

    @Test
    fun actualizarProductoPersisteCambios() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        val actualizado = producto.copy(
            nombre = "Nombre actualizado",
            valor = 4500.75,
            cantidadDisponible = 30
        )

        assertTrue(repository.actualizarProducto(actualizado))
        esperarOperaciones()

        assertEquals(
            actualizado,
            db.productoDao()
                .obtenerTodos()
                .first()
                .toDomainModel()
        )
    }

    @Test
    fun actualizarStockPersisteEstadoBajo() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        assertTrue(
            repository.actualizarProducto(
                producto.copy(cantidadDisponible = 2)
            )
        )

        esperarOperaciones()

        val guardado = db.productoDao()
            .obtenerTodos()
            .first()
            .toDomainModel()

        assertEquals(2, guardado.cantidadDisponible)
        assertEquals(EstadoStock.STOCK_BAJO, guardado.estadoStock)
    }

    @Test
    fun actualizarSinSincronizacionPersisteLocalmente() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        assertTrue(
            repository.actualizarProducto(
                producto.copy(valor = 9999.50),
                sincronizarRemoto = false
            )
        )

        esperarOperaciones()

        assertEquals(
            9999.50,
            db.productoDao().obtenerTodos().first().valor,
            0.001
        )
    }

    @Test
    fun recargarRecuperaProductoPersistido() {
        marcarInventarioInicializado()

        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        listaProductos().clear()

        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        assertEquals(listOf(producto), listaProductos())
    }

    // Eliminaciones

    @Test
    fun eliminarProductoBorraRegistroDeRoom() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        assertTrue(repository.eliminarProducto(producto.codigo))
        esperarOperaciones()

        assertTrue(listaProductos().isEmpty())
        assertTrue(db.productoDao().obtenerTodos().isEmpty())
    }

    @Test
    fun eliminarOfflineRegistraPendiente() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        assertTrue(repository.eliminarProducto(producto.codigo))
        esperarOperaciones()

        assertTrue(
            EliminacionesPendientesRepository
                .obtenerPendientes(context)
                .contains(producto.codigo)
        )
    }

    @Test
    fun eliminarConMinusculasUtilizaCodigoOriginal() {
        val producto = crearProducto("PERSIST-ABC")

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        assertTrue(repository.eliminarProducto("persist-abc"))
        esperarOperaciones()

        assertTrue(db.productoDao().obtenerTodos().isEmpty())

        assertEquals(
            setOf("PERSIST-ABC"),
            EliminacionesPendientesRepository
                .obtenerPendientes(context)
        )
    }

    @Test
    fun eliminarInexistenteNoRegistraPendiente() {
        assertFalse(repository.eliminarProducto("NO-EXISTE"))

        assertTrue(
            EliminacionesPendientesRepository
                .obtenerPendientes(context)
                .isEmpty()
        )
    }

    @Test
    fun eliminarSinContextoDevuelveFalse() {
        campoContext.set(repository, null)

        assertFalse(repository.eliminarProducto("PERSIST-001"))
    }

    @Test
    fun eliminarSinBaseDeDatosDevuelveFalse() {
        campoDb.set(repository, null)

        assertFalse(repository.eliminarProducto("PERSIST-001"))
    }


    private fun conServidorSimulado(
        prueba: (MockWebServer) -> Unit
    ) {
        val urlAnterior =
            SyncBackendRepository.servidorUrlInput

        val servidor = MockWebServer()
        servidor.start()

        try {
            SyncBackendRepository.servidorUrlInput =
                servidor.url("/").toString()

            SyncBackendRepository.modoConexion =
                ModoConexion.ONLINE_BACKEND

            prueba(servidor)

        } finally {
            esperarOperaciones()

            SyncBackendRepository.servidorUrlInput =
                urlAnterior

            SyncBackendRepository.modoConexion =
                ModoConexion.OFFLINE_ROOM

            servidor.shutdown()
        }
    }

    @Test
    fun agregarOnlineEnviaProductoAlServidor() {
        conServidorSimulado { servidor ->

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(201)
                    .setBody("{}")
            )

            val producto = crearProducto()

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            val peticion = servidor.takeRequest(
                2, TimeUnit.SECONDS
            )

            assertNotNull(peticion)
            assertEquals("POST", peticion!!.method)
            assertEquals("/api/productos", peticion.path)

            assertTrue(
                peticion.body.readUtf8()
                    .contains(producto.codigo)
            )

            assertEquals(
                1,
                db.productoDao().obtenerTodos().size
            )
        }
    }

    @Test
    fun actualizarOnlineEnviaPeticionPut() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        conServidorSimulado { servidor ->

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("{}")
            )

            assertTrue(
                repository.actualizarProducto(
                    producto.copy(valor = 4500.0)
                )
            )

            esperarOperaciones()

            val peticion = servidor.takeRequest(
                2, TimeUnit.SECONDS
            )

            assertNotNull(peticion)
            assertEquals("PUT", peticion!!.method)

            assertEquals(
                "/api/productos/${producto.codigo}",
                peticion.path
            )

            assertEquals(
                4500.0,
                db.productoDao().obtenerTodos().first().valor,
                0.001
            )
        }
    }

    @Test
    fun errorServidorConservaProductoLocal() {
        conServidorSimulado { servidor ->

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(500)
                    .setBody("{}")
            )

            val producto = crearProducto()

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            assertNotNull(
                servidor.takeRequest(2, TimeUnit.SECONDS)
            )

            assertEquals(
                producto,
                db.productoDao()
                    .obtenerTodos()
                    .first()
                    .toDomainModel()
            )
        }
    }

    @Test
    fun eliminarOnlineQuitaPendienteSiServidorResponde() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        conServidorSimulado { servidor ->

            servidor.enqueue(
                MockResponse().setResponseCode(204)
            )

            assertTrue(
                repository.eliminarProducto(producto.codigo)
            )

            esperarOperaciones()

            val peticion = servidor.takeRequest(
                2, TimeUnit.SECONDS
            )

            assertNotNull(peticion)
            assertEquals("DELETE", peticion!!.method)

            assertEquals(
                "/api/productos/${producto.codigo}",
                peticion.path
            )

            assertTrue(
                db.productoDao().obtenerTodos().isEmpty()
            )

            assertTrue(
                EliminacionesPendientesRepository
                    .obtenerPendientes(context)
                    .isEmpty()
            )
        }
    }

    @Test
    fun eliminarOnlineConErrorConservaPendiente() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        conServidorSimulado { servidor ->

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(500)
                    .setBody("{}")
            )

            assertTrue(
                repository.eliminarProducto(producto.codigo)
            )

            esperarOperaciones()

            assertNotNull(
                servidor.takeRequest(2, TimeUnit.SECONDS)
            )

            assertTrue(
                db.productoDao().obtenerTodos().isEmpty()
            )

            assertTrue(
                EliminacionesPendientesRepository
                    .obtenerPendientes(context)
                    .contains(producto.codigo)
            )
        }
    }

    @Test
    fun actualizarSinSincronizacionNoContactaServidor() {
        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        conServidorSimulado { servidor ->

            assertTrue(
                repository.actualizarProducto(
                    producto.copy(valor = 8000.0),
                    sincronizarRemoto = false
                )
            )

            esperarOperaciones()

            assertEquals(0, servidor.requestCount)

            assertEquals(
                8000.0,
                db.productoDao().obtenerTodos().first().valor,
                0.001
            )
        }
    }


    private fun crearFotoTemporal(): String {
        val archivo = File.createTempFile(
            "foto_prueba_",
            ".jpg",
            context.cacheDir
        )

        archivo.writeBytes(
            byteArrayOf(10, 20, 30, 40, 50)
        )

        return Uri.fromFile(archivo).toString()
    }

    @Test
    fun agregarOnlineSubeFotografiaLocal() {
        conServidorSimulado { servidor ->

            val fotoLocal = crearFotoTemporal()
            val fotoRemota =
                servidor.url("/uploads/foto.jpg").toString()

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        JSONObject()
                            .put("url", fotoRemota)
                            .toString()
                    )
            )

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(201)
                    .setBody("{}")
            )

            val producto = crearProducto().copy(
                imagenes = listOf(fotoLocal)
            )

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            val subida = servidor.takeRequest(
                2, TimeUnit.SECONDS
            )

            val guardado = servidor.takeRequest(
                2, TimeUnit.SECONDS
            )

            assertNotNull(subida)
            assertNotNull(guardado)

            assertEquals("POST", subida!!.method)
            assertEquals("/api/upload", subida.path)

            assertTrue(
                subida.getHeader("Content-Type")
                    ?.startsWith("multipart/form-data") == true
            )

            assertEquals("POST", guardado!!.method)
            assertEquals("/api/productos", guardado.path)

            val json = JSONObject(
                guardado.body.readUtf8()
            )

            assertEquals(
                fotoRemota,
                json.getJSONArray("imagenes").getString(0)
            )
        }
    }

    @Test
    fun sincronizarFotografiaConservaUriLocalEnRoom() {
        conServidorSimulado { servidor ->

            val fotoLocal = crearFotoTemporal()
            val fotoRemota =
                servidor.url("/uploads/foto.jpg").toString()

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        JSONObject()
                            .put("url", fotoRemota)
                            .toString()
                    )
            )

            servidor.enqueue(
                MockResponse().setResponseCode(201)
            )

            val producto = crearProducto().copy(
                imagenes = listOf(fotoLocal)
            )

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            assertEquals(2, servidor.requestCount)

            val guardado = db.productoDao()
                .obtenerTodos()
                .first()
                .toDomainModel()

            assertEquals(
                listOf(fotoLocal),
                guardado.imagenes
            )

            assertEquals(
                listOf(fotoLocal),
                listaProductos().first().imagenes
            )
        }
    }

    @Test
    fun errorAlSubirFotoConservaProductoLocal() {
        conServidorSimulado { servidor ->

            val fotoLocal = crearFotoTemporal()

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(500)
                    .setBody("{}")
            )

            val producto = crearProducto().copy(
                imagenes = listOf(fotoLocal)
            )

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            assertEquals(1, servidor.requestCount)

            val peticion = servidor.takeRequest(
                2, TimeUnit.SECONDS
            )

            assertNotNull(peticion)
            assertEquals("/api/upload", peticion!!.path)

            assertEquals(
                producto,
                db.productoDao()
                    .obtenerTodos()
                    .first()
                    .toDomainModel()
            )
        }
    }

    @Test
    fun urlDeFotografiaInvalidaImpideEnvioRemoto() {
        conServidorSimulado { servidor ->

            val fotoLocal = crearFotoTemporal()

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        """{"url":"ruta_invalida.jpg"}"""
                    )
            )

            val producto = crearProducto().copy(
                imagenes = listOf(fotoLocal)
            )

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            assertEquals(1, servidor.requestCount)

            assertEquals(
                listOf(fotoLocal),
                db.productoDao()
                    .obtenerTodos()
                    .first()
                    .toDomainModel()
                    .imagenes
            )
        }
    }

    @Test
    fun fotografiaInexistenteConservaDatosLocales() {
        conServidorSimulado { servidor ->

            val archivo = File(
                context.cacheDir,
                "fotografia_inexistente.jpg"
            )

            archivo.delete()

            val fotoLocal =
                Uri.fromFile(archivo).toString()

            val producto = crearProducto().copy(
                imagenes = listOf(fotoLocal)
            )

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            assertEquals(0, servidor.requestCount)

            assertEquals(
                producto,
                db.productoDao()
                    .obtenerTodos()
                    .first()
                    .toDomainModel()
            )
        }
    }

    @Test
    fun reutilizarFotografiaEvitaSubidaDuplicada() {
        conServidorSimulado { servidor ->

            val fotoLocal = crearFotoTemporal()
            val fotoRemota =
                servidor.url("/uploads/foto.jpg").toString()

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        JSONObject()
                            .put("url", fotoRemota)
                            .toString()
                    )
            )

            servidor.enqueue(
                MockResponse().setResponseCode(201)
            )

            val producto = crearProducto().copy(
                imagenes = listOf(fotoLocal)
            )

            assertTrue(repository.agregarProducto(producto))
            esperarOperaciones()

            // Comprobacion de fotografia existente
            servidor.enqueue(
                MockResponse().setResponseCode(200)
            )

            // Actualizacion del producto
            servidor.enqueue(
                MockResponse().setResponseCode(200)
            )

            assertTrue(
                repository.actualizarProducto(
                    producto.copy(valor = 3500.0)
                )
            )

            esperarOperaciones()

            assertEquals(4, servidor.requestCount)

            val peticiones = (1..4).map {
                servidor.takeRequest(
                    2, TimeUnit.SECONDS
                ) ?: throw AssertionError(
                    "Falta una peticion HTTP"
                )
            }

            assertEquals(
                listOf("POST", "POST", "GET", "PUT"),
                peticiones.map { it.method }
            )

            assertEquals(
                1,
                peticiones.count {
                    it.path == "/api/upload"
                }
            )

            val json = JSONObject(
                peticiones.last().body.readUtf8()
            )

            assertEquals(
                fotoRemota,
                json.getJSONArray("imagenes").getString(0)
            )

            assertEquals(
                3500.0,
                db.productoDao().obtenerTodos().first().valor,
                0.001
            )
        }
    }

    @Test
    fun recargarNoRecuperaProductoEliminado() {
        marcarInventarioInicializado()

        val producto = crearProducto()

        assertTrue(repository.agregarProducto(producto))
        esperarOperaciones()

        assertTrue(repository.eliminarProducto(producto.codigo))
        esperarOperaciones()

        repository.cargarDesdeBaseDeDatos()
        esperarOperaciones()

        assertTrue(listaProductos().isEmpty())
        assertTrue(db.productoDao().obtenerTodos().isEmpty())
    }
}
