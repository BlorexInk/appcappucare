package com.blorex.appcappucare

import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.viewmodel.VentaViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Test
import android.app.Application
import androidx.compose.runtime.MutableState
import androidx.room.Room
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.ProductoEntity
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.model.Venta
import com.blorex.appcappucare.model.VentaItem
import com.blorex.appcappucare.model.Movimiento
import com.blorex.appcappucare.repository.VentasRepository
import com.blorex.appcappucare.repository.MovimientosRepository
import com.blorex.appcappucare.repository.sync.ModoConexion
import com.blorex.appcappucare.repository.sync.SyncBackendRepository
import com.blorex.appcappucare.ui.carrito.DatosCheckout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.advanceTimeBy

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class VentasRepositoryPersistenciaTest {

    private lateinit var dbPrueba: AppRoomDatabase
    private val campoDbProductos = ProductosRepository::class.java
        .getDeclaredField("roomDatabase").apply { isAccessible = true }
    private val campoDbVentas = VentasRepository::class.java
        .getDeclaredField("roomDatabase").apply { isAccessible = true }
    private val campoCargaVentas = VentasRepository::class.java
        .getDeclaredField("ventasCargadas\$delegate").apply { isAccessible = true }
    @Suppress("UNCHECKED_CAST")
    private fun estadoCargaVentas(): MutableState<Boolean> =
        campoCargaVentas.get(VentasRepository) as MutableState<Boolean>
    private var dbProductosAnterior: Any? = null
    private var dbVentasAnterior: Any? = null
    private var cargaAnterior = false

    private var modoAnterior = ModoConexion.OFFLINE_ROOM

    private lateinit var historialVentas: MutableList<Venta>
    private lateinit var respaldoVentas: List<Venta>

    private lateinit var inventario: MutableList<Producto>
    private lateinit var respaldoInventario: List<Producto>

    private val producto1 = Producto(
        codigo = "MED-001",
        nombre = "Paracetamol",
        valor = 2500.0,
        cantidadDisponible = 10,
        unidadMedida = "Caja",
        nivelMinimo = 5,
        estadoStock = EstadoStock.DISPONIBLE
    )

    private val producto2 = Producto(
        codigo = "MED-002",
        nombre = "Ibuprofeno",
        valor = 3500.0,
        cantidadDisponible = 3,
        unidadMedida = "Caja",
        nivelMinimo = 5,
        estadoStock = EstadoStock.STOCK_BAJO
    )

    private val productoAgotado = Producto(
        codigo = "MED-003",
        nombre = "Aspirina",
        valor = 1500.0,
        cantidadDisponible = 0,
        unidadMedida = "Caja",
        nivelMinimo = 5,
        estadoStock = EstadoStock.AGOTADO
    )

    @Before
    fun prepararPrueba() {

        Dispatchers.setMain(UnconfinedTestDispatcher())

        modoAnterior = SyncBackendRepository.modoConexion

        SyncBackendRepository.modoConexion =
            ModoConexion.OFFLINE_ROOM

        historialVentas =
            VentasRepository.obtenerHistorialVentas()
                    as MutableList<Venta>

        respaldoVentas = historialVentas.toList()
        historialVentas.clear()

        inventario =
            ProductosRepository.getProductosFicticios()
                    as MutableList<Producto>

        respaldoInventario = inventario.toList()

        inventario.clear()

        inventario.addAll(
            listOf(
                producto1,
                producto2,
                productoAgotado
            )
        )

        dbPrueba = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(), AppRoomDatabase::class.java
        ).allowMainThreadQueries().build()
        dbPrueba.productoDao().guardarTodos(
            inventario.map { ProductoEntity.fromDomainModel(it) }
        )
        dbProductosAnterior = campoDbProductos.get(ProductosRepository)
        dbVentasAnterior = campoDbVentas.get(VentasRepository)
        cargaAnterior = estadoCargaVentas().value
        campoDbProductos.set(ProductosRepository, dbPrueba)
        campoDbVentas.set(VentasRepository, dbPrueba)
        estadoCargaVentas().value = true
    }

    @After
    fun finalizarPrueba() {
        try {
            inventario.clear()
            inventario.addAll(respaldoInventario)

            historialVentas.clear()
            historialVentas.addAll(respaldoVentas)

            SyncBackendRepository.modoConexion =
                modoAnterior
        } finally {
            campoDbProductos.set(ProductosRepository, dbProductosAnterior)
            campoDbVentas.set(VentasRepository, dbVentasAnterior)
            estadoCargaVentas().value = cargaAnterior
            if (::dbPrueba.isInitialized) dbPrueba.close()
            Dispatchers.resetMain()
        }
    }

    private fun venta(folio: String = "TEST-VTA", cantidad: Int = 2) = Venta(
        folio = folio, cliente = "Cliente prueba", items = listOf(VentaItem(producto1, cantidad))
    )

    private fun stock() = dbPrueba.productoDao().obtenerTodos()
        .single { it.codigo == producto1.codigo }.cantidadDisponible

    @Test fun guardaVentaYDetalle() = runTest {
        val v = venta()
        assertTrue(VentasRepository.registrarVentaPersistente(v))
        assertEquals(v.folio, dbPrueba.ventaDao().obtenerTodas().single().folio)
        assertEquals(5000.0, dbPrueba.ventaDao().obtenerTodas().single().montoTotal, 0.001)
        val item = dbPrueba.ventaDao().obtenerItemsPorVenta(v.folio).single()
        assertEquals(2, item.cantidadVendida)
        assertEquals(producto1.codigo, item.productoCodigo)
        assertEquals(8, stock())
        assertEquals(8, inventario.single { it.codigo == producto1.codigo }.cantidadDisponible)
    }

    @Test fun stockInsuficienteNoModificaDatos() = runTest {
        assertFalse(VentasRepository.registrarVentaPersistente(venta(cantidad = 11)))
        assertEquals(10, stock())
        assertEquals(0, dbPrueba.ventaDao().contarVentas())
        assertTrue(historialVentas.isEmpty())
    }

    @Test fun folioDuplicadoRevierteDescuento() = runTest {
        assertTrue(VentasRepository.registrarVentaPersistente(venta()))
        assertFalse(VentasRepository.registrarVentaPersistente(venta(cantidad = 3)))
        assertEquals(8, stock())
        assertEquals(1, dbPrueba.ventaDao().contarVentas())
        assertEquals(1, historialVentas.size)
        assertEquals(2, dbPrueba.ventaDao().obtenerItemsPorVenta("TEST-VTA").single().cantidadVendida)
    }

    @Test fun falloDuranteGuardadoRevierteStock() = runTest {
        assertFalse(ProductosRepository.guardarVentaYDescontarStock(venta()) {
            error("Fallo simulado de almacenamiento")
        })
        assertEquals(10, stock())
        assertEquals(10, inventario.single { it.codigo == producto1.codigo }.cantidadDisponible)
        assertEquals(0, dbPrueba.ventaDao().contarVentas())
    }

    @Test fun cantidadCeroRechazada() = runTest {
        assertFalse(VentasRepository.registrarVentaPersistente(venta(cantidad = 0)))
        assertEquals(10, stock())
        assertEquals(0, dbPrueba.ventaDao().contarVentas())
    }

    @Test fun ventaVaciaRechazada() = runTest {
        assertFalse(VentasRepository.registrarVentaPersistente(Venta(cliente = "Prueba", items = emptyList())))
        assertEquals(10, stock())
        assertEquals(0, dbPrueba.ventaDao().contarVentas())
    }

    @Test fun cantidadesRepetidasSeAcumulan() = runTest {
        val v = Venta(cliente = "Prueba", items = listOf(VentaItem(producto1, 4), VentaItem(producto1, 6)))
        assertTrue(VentasRepository.registrarVentaPersistente(v))
        assertEquals(0, stock())
        assertEquals(EstadoStock.AGOTADO, inventario.single { it.codigo == producto1.codigo }.estadoStock)
        assertEquals(2, dbPrueba.ventaDao().obtenerItemsPorVenta(v.folio).size)
    }

    @Test fun cantidadesRepetidasSuperanStock() = runTest {
        val v = Venta(cliente = "Prueba", items = listOf(VentaItem(producto1, 6), VentaItem(producto1, 5)))
        assertFalse(VentasRepository.registrarVentaPersistente(v))
        assertEquals(10, stock())
        assertEquals(0, dbPrueba.ventaDao().contarVentas())
    }

    @Test fun productoInexistenteRechazado() = runTest {
        val v = Venta(cliente = "Prueba", items = listOf(VentaItem(producto1.copy(codigo = "NO-EXISTE"), 1)))
        assertFalse(VentasRepository.registrarVentaPersistente(v))
        assertEquals(10, stock())
        assertEquals(0, dbPrueba.ventaDao().contarVentas())
    }

    @Test fun historialNoCargadoRechazaVenta() = runTest {
        estadoCargaVentas().value = false
        assertFalse(VentasRepository.registrarVentaPersistente(venta()))
        assertEquals(10, stock())
        assertEquals(0, dbPrueba.ventaDao().contarVentas())
    }

    @Test fun conservaDatosHistoricosAlModificarInventario() = runTest {
        val v = venta()
        assertTrue(VentasRepository.registrarVentaPersistente(v))
        dbPrueba.productoDao().guardarOActualizar(ProductoEntity.fromDomainModel(producto1.copy(valor = 9999.0)))
        assertEquals(2500.0, dbPrueba.ventaDao().obtenerItemsPorVenta(v.folio).single().precioUnitario, 0.001)
    }

    @Test fun ventasOrdenadasPorRegistro() = runTest {
        assertTrue(VentasRepository.registrarVentaPersistente(venta("A")))
        assertTrue(VentasRepository.registrarVentaPersistente(venta("B")))
        assertEquals(listOf("B", "A"), dbPrueba.ventaDao().obtenerTodas().map { it.folio })
        assertEquals(6, stock())
    }
}
