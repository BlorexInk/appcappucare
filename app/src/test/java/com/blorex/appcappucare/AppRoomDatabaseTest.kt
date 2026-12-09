package com.blorex.appcappucare

import android.app.Application
import com.blorex.appcappucare.room.entities.VentaEntity
import com.blorex.appcappucare.room.entities.VentaItemEntity
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.ConfiguracionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AppRoomDatabaseTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val nombre = "appcappucare_room.db"
    private val campo = AppRoomDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
    private var anterior: AppRoomDatabase? = null
    private lateinit var db: AppRoomDatabase

    private fun enIO(accion: () -> Unit) {
        runBlocking { withContext(Dispatchers.IO) { accion() } }
    }

    @Before fun preparar() {
        anterior = campo.get(null) as AppRoomDatabase?
        campo.set(null, null)
        context.deleteDatabase(nombre)
        db = AppRoomDatabase.getDatabase(context)
        enIO {
            db.openHelper.writableDatabase
            val limite = System.nanoTime() + 10_000_000_000L
            while (db.solicitudDao().obtenerTodasSolicitudes().isEmpty() && System.nanoTime() < limite) {
                Thread.sleep(20)
            }
            assertEquals("La precarga debe finalizar", 1, db.solicitudDao().obtenerTodasSolicitudes().size)
        }
    }

    @After fun limpiar() {
        if (::db.isInitialized) db.close()
        campo.set(null, anterior)
        context.deleteDatabase(nombre)
    }

    @Test fun instanciaSingleton() { assertSame(db, AppRoomDatabase.getDatabase(context)) }
    @Test fun baseAbierta() { assertTrue(db.isOpen) }
    @Test fun seisDaoDisponibles() {
        assertNotNull(db.productoDao()); assertNotNull(db.favoritoDao())
        assertNotNull(db.usuarioDao()); assertNotNull(db.solicitudDao()); assertNotNull(db.configuracionDao()); assertNotNull(db.ventaDao())
    }
    @Test fun veinteProductosIniciales() = enIO { assertEquals(20, db.productoDao().obtenerTodos().size) }
    @Test fun codigosUnicos() = enIO { assertEquals(20, db.productoDao().obtenerTodos().map { it.codigo }.toSet().size) }
    @Test fun favoritosIniciales() = enIO { assertEquals(setOf("MK95-01", "TERM-DIG-01"), db.favoritoDao().obtenerFavoritosCodigos().toSet()) }
    @Test fun usuariosIniciales() = enIO { assertEquals(setOf("blorex", "admin", "gerente", "vendedor"), db.usuarioDao().obtenerTodosUsuarios().map { it.username }.toSet()) }
    @Test fun solicitudInicial() = enIO { assertEquals("vendedor", db.solicitudDao().obtenerTodasSolicitudes().single().usernameEmpleado) }
    @Test fun configuracionInicialVacia() = enIO { assertTrue(db.configuracionDao().obtenerConfiguracion().isEmpty()) }
    @Test fun persistenciaAlReabrir() = enIO {
        db.configuracionDao().guardarConfiguracion(ConfiguracionEntity("gamaColor", "ROJO_PALIDO"))
        db.close()
        campo.set(null, null)
        db = AppRoomDatabase.getDatabase(context)
        assertEquals("ROJO_PALIDO", db.configuracionDao().obtenerConfiguracion().single().valor)
        assertEquals(20, db.productoDao().obtenerTodos().size)
        assertEquals(1, db.solicitudDao().obtenerTodasSolicitudes().size)
    }

    private fun ventaPrueba() = VentaEntity(
        folio = "TEST-MIG-001", fecha = "09/12/2026 10:00",
        cliente = "Cliente prueba", totalItems = 2, montoTotal = 6400.0,
        vendedorUsername = "vendedor", vendedorNombre = "Luis Gómez",
        tipoComprobante = "Boleta", metodoPago = "Efectivo",
        emailCliente = "", telefonoCliente = "", direccionCliente = "",
        regionCliente = "", comunaCliente = ""
    )

    private fun itemPrueba() = VentaItemEntity(
        ventaFolio = "TEST-MIG-001", productoCodigo = "ALC-70-1L",
        productoNombre = "Alcohol", productoDescripcion = "Prueba",
        precioUnitario = 3200.0, cantidadVendida = 2,
        unidadMedida = "frasco", cantidadDisponible = 25,
        nivelMinimo = 10, estadoStock = "DISPONIBLE", imagenesJson = "[]"
    )

    @Test fun ventasPersistenAlReabrir() = enIO {
        val venta = ventaPrueba()
        db.ventaDao().guardarVentaCompleta(venta, listOf(itemPrueba()))
        db.close()
        campo.set(null, null)
        db = AppRoomDatabase.getDatabase(context)
        assertEquals(venta, db.ventaDao().obtenerTodas().single())
        val item = db.ventaDao().obtenerItemsPorVenta(venta.folio).single()
        assertEquals(itemPrueba(), item.copy(id = 0))
    }

    @Test fun migracionUnoADosConservaDatos() = enIO {
        val productos = db.productoDao().obtenerTodos().map { it.codigo }.toSet()
        val usuarios = db.usuarioDao().obtenerTodosUsuarios().map { it.username }.toSet()
        val favoritos = db.favoritoDao().obtenerFavoritosCodigos().toSet()
        db.configuracionDao().guardarConfiguracion(ConfiguracionEntity("gamaColor", "ROJO_PALIDO"))
        // Reconstruir el esquema anterior: las cinco tablas originales no cambian.
        val sqlite = db.openHelper.writableDatabase
        sqlite.execSQL("DROP TABLE venta_items")
        sqlite.execSQL("DROP TABLE ventas")
        sqlite.execSQL("DROP TABLE IF EXISTS room_master_table")
        sqlite.version = 1
        db.close()
        campo.set(null, null)
        db = AppRoomDatabase.getDatabase(context)
        assertEquals(2, db.openHelper.writableDatabase.version)
        assertEquals(productos, db.productoDao().obtenerTodos().map { it.codigo }.toSet())
        assertEquals(usuarios, db.usuarioDao().obtenerTodosUsuarios().map { it.username }.toSet())
        assertEquals(favoritos, db.favoritoDao().obtenerFavoritosCodigos().toSet())
        assertEquals(1, db.solicitudDao().obtenerTodasSolicitudes().size)
        assertEquals("ROJO_PALIDO", db.configuracionDao().obtenerConfiguracion().single().valor)
        assertEquals(0, db.ventaDao().contarVentas())
        db.ventaDao().guardarVentaCompleta(ventaPrueba(), listOf(itemPrueba()))
        assertEquals(1, db.ventaDao().contarVentas())
        assertEquals(2, db.ventaDao().obtenerItemsPorVenta("TEST-MIG-001").single().cantidadVendida)
    }
}
