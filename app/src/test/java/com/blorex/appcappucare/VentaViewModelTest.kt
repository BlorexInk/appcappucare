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
class VentaViewModelTest {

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

    private val datosPrueba = DatosCheckout(
        nombreComprador = "Cliente de Prueba",
        telefono = "+56 9 1234 5678",
        email = "cliente@example.com",
        tipoComprobante = "Boleta",
        metodoPago = "Efectivo"
    )

    private lateinit var viewModel: VentaViewModel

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
        viewModel = VentaViewModel()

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

    // Estados iniciales

    @Test
    fun carritoInicialmenteVacio() {
        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun clienteInicialEsVentaMostrador() {
        assertEquals(
            "Venta Mostrador",
            viewModel.cliente.value
        )
    }

    @Test
    fun inicialmenteNoHayDatosCheckout() {
        assertNull(viewModel.datosCheckout.value)
    }

    @Test
    fun inicialmenteNoHayConfirmacionDePago() {
        assertNull(
            viewModel.mensajeConfirmacionPago.value
        )
    }

    @Test
    fun inicialmenteNoHayAdvertenciaStock() {
        assertNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    @Test
    fun inicialmenteNoProcesaPago() {
        assertFalse(viewModel.procesandoPago)
    }

    // Consulta de stock

    @Test
    fun obtenerStockDeProductoDisponible() {
        assertEquals(
            10,
            viewModel.obtenerStockActual("MED-001")
        )
    }

    @Test
    fun obtenerStockDeProductoAgotado() {
        assertEquals(
            0,
            viewModel.obtenerStockActual("MED-003")
        )
    }

    @Test
    fun obtenerStockDeProductoInexistente() {
        assertEquals(
            0,
            viewModel.obtenerStockActual("NO-EXISTE")
        )
    }

    @Test
    fun obtenerStockIgnoraMayusculas() {
        assertEquals(
            10,
            viewModel.obtenerStockActual("med-001")
        )
    }

    @Test
    fun obtenerStockReflejaCambiosDelInventario() {
        inventario[0] = producto1.copy(
            cantidadDisponible = 7
        )

        assertEquals(
            7,
            viewModel.obtenerStockActual("MED-001")
        )
    }

    // Agregar productos

    @Test
    fun agregarProductoAlCarrito() {
        assertTrue(
            viewModel.agregarAlCarrito(producto1)
        )

        assertEquals(1, viewModel.carrito.value.size)

        assertEquals(
            producto1,
            viewModel.carrito.value.first().producto
        )
    }

    @Test
    fun agregarProductoConCantidadPredeterminada() {
        viewModel.agregarAlCarrito(producto1)

        assertEquals(
            1,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    @Test
    fun agregarProductoConCantidadPersonalizada() {
        assertTrue(
            viewModel.agregarAlCarrito(producto1, 4)
        )

        assertEquals(
            4,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    @Test
    fun agregarProductosDiferentes() {
        viewModel.agregarAlCarrito(producto1)
        viewModel.agregarAlCarrito(producto2)

        assertEquals(
            2,
            viewModel.carrito.value.size
        )
    }

    @Test
    fun agregarMismoProductoAcumulaCantidad() {
        viewModel.agregarAlCarrito(producto1, 2)
        viewModel.agregarAlCarrito(producto1, 3)

        assertEquals(1, viewModel.carrito.value.size)

        assertEquals(
            5,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    @Test
    fun agregarMismoCodigoIgnoraMayusculas() {
        viewModel.agregarAlCarrito(producto1)

        viewModel.agregarAlCarrito(
            producto1.copy(codigo = "med-001")
        )

        assertEquals(1, viewModel.carrito.value.size)

        assertEquals(
            2,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    @Test
    fun agregarCantidadIgualAlStockDisponible() {
        assertTrue(
            viewModel.agregarAlCarrito(producto1, 10)
        )

        assertEquals(
            10,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    @Test
    fun agregarProductoAgotadoEsRechazado() {
        assertFalse(
            viewModel.agregarAlCarrito(productoAgotado)
        )

        assertTrue(viewModel.carrito.value.isEmpty())

        assertTrue(
            viewModel.mensajeAdvertenciaStock.value
                ?.contains("agotado") == true
        )
    }

    @Test
    fun agregarProductoInexistenteEsRechazado() {
        val inexistente = producto1.copy(
            codigo = "NO-EXISTE"
        )

        assertFalse(
            viewModel.agregarAlCarrito(inexistente)
        )

        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun agregarCantidadSuperiorAlStockEsRechazado() {
        assertFalse(
            viewModel.agregarAlCarrito(producto1, 11)
        )

        assertTrue(viewModel.carrito.value.isEmpty())

        assertTrue(
            viewModel.mensajeAdvertenciaStock.value
                ?.contains("Máximo disponible: 10") == true
        )
    }

    @Test
    fun agregarCantidadAcumuladaSuperiorAlStock() {
        viewModel.agregarAlCarrito(producto1, 8)

        assertFalse(
            viewModel.agregarAlCarrito(producto1, 5)
        )

        assertEquals(
            10,
            viewModel.carrito.value.first().cantidadVendida
        )

        assertNotNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    @Test
    fun agregarProductoValidoLimpiaAdvertencia() {
        viewModel.agregarAlCarrito(productoAgotado)

        assertNotNull(
            viewModel.mensajeAdvertenciaStock.value
        )

        viewModel.agregarAlCarrito(producto1)

        assertNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    // Incrementar cantidades

    @Test
    fun incrementarCantidadDeProducto() {
        viewModel.agregarAlCarrito(producto1, 2)

        viewModel.incrementarCantidad(producto1)

        assertEquals(
            3,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    @Test
    fun incrementarCantidadHastaLimiteDeStock() {
        viewModel.agregarAlCarrito(producto1, 9)

        viewModel.incrementarCantidad(producto1)

        assertEquals(
            10,
            viewModel.carrito.value.first().cantidadVendida
        )

        assertNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    @Test
    fun incrementarCantidadSobreLimiteDeStock() {
        viewModel.agregarAlCarrito(producto1, 10)

        viewModel.incrementarCantidad(producto1)

        assertEquals(
            10,
            viewModel.carrito.value.first().cantidadVendida
        )

        assertNotNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    @Test
    fun incrementarProductoQueNoEstaEnCarrito() {
        viewModel.incrementarCantidad(producto1)

        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun incrementarRespetaStockActualizado() {
        viewModel.agregarAlCarrito(producto1, 5)

        inventario[0] = producto1.copy(
            cantidadDisponible = 5
        )

        viewModel.incrementarCantidad(producto1)

        assertEquals(
            5,
            viewModel.carrito.value.first().cantidadVendida
        )

        assertNotNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    // Decrementar cantidades

    @Test
    fun decrementarCantidadDeProducto() {
        viewModel.agregarAlCarrito(producto1, 5)

        viewModel.decrementarCantidad(producto1)

        assertEquals(
            4,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    @Test
    fun decrementarUltimaUnidadEliminaProducto() {
        viewModel.agregarAlCarrito(producto1)

        viewModel.decrementarCantidad(producto1)

        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun decrementarProductoQueNoEstaEnCarrito() {
        viewModel.decrementarCantidad(producto1)

        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun decrementarCantidadLimpiaAdvertencia() {
        viewModel.agregarAlCarrito(producto1, 10)

        viewModel.incrementarCantidad(producto1)

        assertNotNull(
            viewModel.mensajeAdvertenciaStock.value
        )

        viewModel.decrementarCantidad(producto1)

        assertNull(
            viewModel.mensajeAdvertenciaStock.value
        )

        assertEquals(
            9,
            viewModel.carrito.value.first().cantidadVendida
        )
    }

    // Eliminar productos

    @Test
    fun eliminarProductoDelCarrito() {
        viewModel.agregarAlCarrito(producto1)

        viewModel.eliminarDelCarrito(producto1)

        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun eliminarProductoConservaLosDemas() {
        viewModel.agregarAlCarrito(producto1)
        viewModel.agregarAlCarrito(producto2)

        viewModel.eliminarDelCarrito(producto1)

        assertEquals(1, viewModel.carrito.value.size)

        assertEquals(
            producto2,
            viewModel.carrito.value.first().producto
        )
    }

    @Test
    fun eliminarProductoInexistenteNoModificaCarrito() {
        viewModel.agregarAlCarrito(producto1)

        viewModel.eliminarDelCarrito(producto2)

        assertEquals(1, viewModel.carrito.value.size)
    }

    @Test
    fun eliminarProductoIgnoraMayusculas() {
        viewModel.agregarAlCarrito(producto1)

        viewModel.eliminarDelCarrito(
            producto1.copy(codigo = "med-001")
        )

        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun eliminarProductoLimpiaAdvertencia() {
        viewModel.agregarAlCarrito(producto1, 10)
        viewModel.incrementarCantidad(producto1)

        viewModel.eliminarDelCarrito(producto1)

        assertNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    // Limpieza de mensajes

    @Test
    fun limpiarMensajeDeConfirmacion() {
        viewModel.mensajeConfirmacionPago.value =
            "Pago exitoso"

        viewModel.limpiarMensaje()

        assertNull(
            viewModel.mensajeConfirmacionPago.value
        )
    }

    @Test
    fun limpiarAdvertenciaDeStock() {
        viewModel.mensajeAdvertenciaStock.value =
            "Stock insuficiente"

        viewModel.limpiarAdvertenciaStock()

        assertNull(
            viewModel.mensajeAdvertenciaStock.value
        )
    }

    // Integridad del inventario

    @Test
    fun agregarAlCarritoNoDescuentaInventario() {
        viewModel.agregarAlCarrito(producto1, 5)

        assertEquals(
            10,
            viewModel.obtenerStockActual("MED-001")
        )
    }

    @Test
    fun eliminarDelCarritoNoModificaInventario() {
        viewModel.agregarAlCarrito(producto1, 5)
        viewModel.eliminarDelCarrito(producto1)

        assertEquals(
            10,
            viewModel.obtenerStockActual("MED-001")
        )
    }
    // Procesamiento de ventas

    @Test
    fun pagarConCarritoVacioRetornaNull() = runTest {
        val venta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertNull(venta)
        assertTrue(historialVentas.isEmpty())
    }

    @Test
    fun pagarProductoCorrectamente() = runTest {
        viewModel.agregarAlCarrito(producto1, 2)

        val venta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertNotNull(venta)
        assertEquals("Cliente de Prueba", venta?.cliente)
        assertEquals(2, venta?.totalItems)
    }

    @Test
    fun pagarProductoCalculaMontoTotal() = runTest {
        viewModel.agregarAlCarrito(producto1, 3)

        val venta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertNotNull(venta)
        assertEquals(7500.0, venta!!.montoTotal, 0.01)
    }

    @Test
    fun pagarVariosProductosCalculaMontoTotal() = runTest {
        viewModel.agregarAlCarrito(producto1, 2)
        viewModel.agregarAlCarrito(producto2, 3)

        val venta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertNotNull(venta)
        assertEquals(15500.0, venta!!.montoTotal, 0.01)
        assertEquals(5, venta.totalItems)
        assertEquals(2, venta.items.size)
    }

    @Test
    fun pagoExitosoLimpiaCarrito() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCheckout(datosPrueba)

        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun pagoExitosoGeneraConfirmacion() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCheckout(datosPrueba)

        assertTrue(
            viewModel.mensajeConfirmacionPago.value
                ?.contains("Pago procesado con éxito") == true
        )
    }

    @Test
    fun pagoExitosoRegistraVentaEnHistorial() = runTest {
        viewModel.agregarAlCarrito(producto1, 2)

        val venta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertEquals(1, historialVentas.size)
        assertEquals(venta, historialVentas.first())
        assertEquals(1, dbPrueba.ventaDao().contarVentas())
        assertEquals(2, dbPrueba.ventaDao().obtenerItemsPorVenta(venta!!.folio).single().cantidadVendida)
        assertEquals(8, dbPrueba.productoDao().obtenerTodos().first { it.codigo == "MED-001" }.cantidadDisponible)
    }

    @Test
    fun pagarDosVecesConCarritoVacioNoDuplicaVenta() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCheckout(datosPrueba)

        val segundaVenta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertNull(segundaVenta)
        assertEquals(1, historialVentas.size)
    }

    // Descuento de inventario

    @Test
    fun pagoDescuentaStockDelProducto() = runTest {
        viewModel.agregarAlCarrito(producto1, 3)

        viewModel.pagarProductosConCheckout(datosPrueba)

        assertEquals(
            7,
            viewModel.obtenerStockActual("MED-001")
        )
    }

    @Test
    fun pagoDescuentaStockDeVariosProductos() = runTest {
        viewModel.agregarAlCarrito(producto1, 2)
        viewModel.agregarAlCarrito(producto2, 1)

        viewModel.pagarProductosConCheckout(datosPrueba)

        assertEquals(
            8,
            viewModel.obtenerStockActual("MED-001")
        )

        assertEquals(
            2,
            viewModel.obtenerStockActual("MED-002")
        )
    }

    @Test
    fun venderTodoElStockDejaProductoAgotado() = runTest {
        viewModel.agregarAlCarrito(producto1, 10)

        viewModel.pagarProductosConCheckout(datosPrueba)

        val producto = inventario.first {
            it.codigo == "MED-001"
        }

        assertEquals(0, producto.cantidadDisponible)
        assertEquals(
            EstadoStock.AGOTADO,
            producto.estadoStock
        )
    }

    @Test
    fun ventaActualizaEstadoAStockBajo() = runTest {
        viewModel.agregarAlCarrito(producto1, 6)

        viewModel.pagarProductosConCheckout(datosPrueba)

        val producto = inventario.first {
            it.codigo == "MED-001"
        }

        assertEquals(4, producto.cantidadDisponible)
        assertEquals(
            EstadoStock.STOCK_BAJO,
            producto.estadoStock
        )
    }

    @Test
    fun ventaConservaPrecioDelProducto() = runTest {
        viewModel.agregarAlCarrito(producto1, 2)

        viewModel.pagarProductosConCheckout(datosPrueba)

        val producto = inventario.first {
            it.codigo == "MED-001"
        }

        assertEquals(2500.0, producto.valor, 0.01)
    }

    // Datos del checkout

    @Test
    fun ventaConservaDatosDelComprador() = runTest {
        viewModel.agregarAlCarrito(producto1)

        val venta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertNotNull(venta)

        assertEquals(
            datosPrueba.nombreComprador,
            venta?.cliente
        )

        assertEquals(
            datosPrueba.email,
            venta?.emailCliente
        )

        assertEquals(
            datosPrueba.telefono,
            venta?.telefonoCliente
        )
    }

    @Test
    fun ventaUtilizaClientePredeterminadoSiNombreVacio() = runTest {
        viewModel.cliente.value = "Cliente Mostrador"
        viewModel.agregarAlCarrito(producto1)

        val venta = viewModel.pagarProductosConCheckout(
            datosPrueba.copy(nombreComprador = "")
        )

        assertEquals("Cliente Mostrador", venta?.cliente)
    }

    @Test
    fun ventaRegistraTipoComprobante() = runTest {
        viewModel.agregarAlCarrito(producto1)

        val venta = viewModel.pagarProductosConCheckout(
            datosPrueba.copy(
                tipoComprobante = "Factura"
            )
        )

        assertEquals("Factura", venta?.tipoComprobante)
    }

    @Test
    fun ventaRegistraMetodoDePago() = runTest {
        viewModel.agregarAlCarrito(producto1)

        val venta = viewModel.pagarProductosConCheckout(
            datosPrueba.copy(
                metodoPago = "Transferencia Bancaria"
            )
        )

        assertEquals(
            "Transferencia Bancaria",
            venta?.metodoPago
        )
    }

    @Test
    fun ventaRegistraDatosDeDespacho() = runTest {
        viewModel.agregarAlCarrito(producto1)

        val datosEnvio = datosPrueba.copy(
            esEnvioDomicilio = true,
            regionChile = "Región Metropolitana de Santiago",
            comunaChile = "San Bernardo",
            direccionEnvio = "Av. Principal 100"
        )

        val venta =
            viewModel.pagarProductosConCheckout(datosEnvio)

        assertEquals(
            datosEnvio.regionChile,
            venta?.regionCliente
        )

        assertEquals(
            datosEnvio.comunaChile,
            venta?.comunaCliente
        )

        assertEquals(
            datosEnvio.direccionEnvio,
            venta?.direccionCliente
        )
    }

    @Test
    fun confirmacionIncluyeDespachoADomicilio() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCheckout(
            datosPrueba.copy(
                esEnvioDomicilio = true,
                regionChile = "Región Metropolitana de Santiago",
                comunaChile = "San Bernardo"
            )
        )

        assertTrue(
            viewModel.mensajeConfirmacionPago.value
                ?.contains("Despacho a San Bernardo") == true
        )
    }

    @Test
    fun confirmacionIncluyeRetiroEnMostrador() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCheckout(datosPrueba)

        assertTrue(
            viewModel.mensajeConfirmacionPago.value
                ?.contains("Retiro en Mostrador/Bodega") == true
        )
    }

    // Identificación del vendedor

    @Test
    fun ventaRegistraVendedorPredeterminado() = runTest {
        viewModel.agregarAlCarrito(producto1)

        val venta =
            viewModel.pagarProductosConCheckout(datosPrueba)

        assertEquals("vendedor", venta?.vendedorUsername)
        assertEquals("Luis Gómez", venta?.vendedorNombre)
    }

    @Test
    fun ventaRegistraVendedorAutenticado() = runTest {
        val vendedor = Usuario(
            username = "vendedor_test",
            password = "Prueba1234",
            nombreCompleto = "Vendedor de Prueba",
            rol = "Vendedor",
            email = "vendedor@example.com"
        )

        viewModel.agregarAlCarrito(producto1)

        val venta = viewModel.pagarProductosConCheckout(
            datosPrueba,
            vendedor
        )

        assertEquals(
            vendedor.username,
            venta?.vendedorUsername
        )

        assertEquals(
            vendedor.nombreCompleto,
            venta?.vendedorNombre
        )
    }

    // Procesamiento asíncrono

    @Test
    fun pagoConCargaYCarritoVacioNoIniciaProceso() =
        runTest {

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()

            assertFalse(viewModel.procesandoPago)
            assertTrue(historialVentas.isEmpty())
        }

    @Test
    fun pagoConCargaRechazaProductoAgotado() =
        runTest {

            viewModel.agregarAlCarrito(producto1, 2)

            inventario[0] = producto1.copy(
                cantidadDisponible = 0
            )

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()

            assertFalse(viewModel.procesandoPago)
            assertTrue(historialVentas.isEmpty())

            assertTrue(
                viewModel.mensajeAdvertenciaStock.value
                    ?.contains("agotado") == true
            )
        }

    @Test
    fun pagoConCargaRechazaStockInsuficiente() =
        runTest {

            viewModel.agregarAlCarrito(producto1, 5)

            inventario[0] = producto1.copy(
                cantidadDisponible = 2
            )

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()

            assertFalse(viewModel.procesandoPago)
            assertTrue(historialVentas.isEmpty())

            assertTrue(
                viewModel.mensajeAdvertenciaStock.value
                    ?.contains("excede el stock") == true
            )
        }

    @Test
    fun pagoConCargaActivaIndicadorDeProcesamiento() =
        runTest {

            viewModel.agregarAlCarrito(producto1)

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            runCurrent()

            assertTrue(viewModel.procesandoPago)

            advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()

            assertFalse(viewModel.procesandoPago)
        }

    @Test
    fun pagoConCargaFinalizaDespuesDeLaEspera() =
        runTest {

            viewModel.agregarAlCarrito(producto1, 2)

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            runCurrent()

            advanceTimeBy(3999)
            runCurrent()

            assertTrue(viewModel.procesandoPago)
            assertTrue(historialVentas.isEmpty())

            advanceTimeBy(1)
            runCurrent()
            coroutineContext.job.children.toList().joinAll()

            assertFalse(viewModel.procesandoPago)
            assertEquals(1, historialVentas.size)
        }

    @Test
    fun pagoConCargaGuardaDatosCheckout() =
        runTest {

            viewModel.agregarAlCarrito(producto1)

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()

            assertEquals(
                datosPrueba,
                viewModel.datosCheckout.value
            )
        }

    @Test
    fun pagoConCargaEvitaDuplicadosMientrasProcesa() =
        runTest {

            viewModel.agregarAlCarrito(producto1)

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            runCurrent()

            viewModel.pagarProductosConCarga(
                this,
                datosPrueba
            )

            advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()

            assertEquals(1, historialVentas.size)
        }

    // Finalización de ventas

    @Test
    fun finalizarVentaConCarritoVacio() = runTest {
        val venta = viewModel.finalizarVenta()

        assertTrue(venta.items.isEmpty())
        assertEquals(0.0, venta.montoTotal, 0.01)
        assertTrue(historialVentas.isEmpty())
    }

    @Test
    fun finalizarVentaUtilizaDatosPredeterminados() = runTest {
        viewModel.cliente.value = "Cliente de Mostrador"
        viewModel.agregarAlCarrito(producto1)

        val venta = viewModel.finalizarVenta()

        assertEquals("Cliente de Mostrador", venta.cliente)
        assertEquals("Boleta", venta.tipoComprobante)
        assertEquals(2500.0, venta.montoTotal, 0.01)
    }

    @Test
    fun finalizarVentaUtilizaCheckoutGuardado() = runTest {
        viewModel.datosCheckout.value = datosPrueba
        viewModel.agregarAlCarrito(producto1)

        val venta = viewModel.finalizarVenta()

        assertEquals(datosPrueba.nombreComprador, venta.cliente)
        assertEquals(datosPrueba.metodoPago, venta.metodoPago)
    }

    // Protecciones durante el procesamiento del pago

    @Test
    fun agregarCantidadCeroEsRechazado() {
        assertFalse(viewModel.agregarAlCarrito(producto1, 0))
        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun agregarCantidadNegativaEsRechazado() {
        assertFalse(viewModel.agregarAlCarrito(producto1, -2))
        assertTrue(viewModel.carrito.value.isEmpty())
    }

    @Test
    fun noPermiteAgregarDuranteElPago() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCarga(this, datosPrueba)
        runCurrent()

        assertTrue(viewModel.procesandoPago)
        assertFalse(viewModel.agregarAlCarrito(producto2))
        assertEquals(1, viewModel.carrito.value.size)

        advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()
    }

    @Test
    fun noPermiteEliminarDuranteElPago() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCarga(this, datosPrueba)
        runCurrent()

        viewModel.eliminarDelCarrito(producto1)

        assertEquals(1, viewModel.carrito.value.size)

        advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()
    }

    @Test
    fun noPermiteIncrementarDuranteElPago() = runTest {
        viewModel.agregarAlCarrito(producto1)

        viewModel.pagarProductosConCarga(this, datosPrueba)
        runCurrent()

        viewModel.incrementarCantidad(producto1)

        assertEquals(1, viewModel.carrito.value.first().cantidadVendida)

        advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()
    }

    @Test
    fun noPermiteDecrementarDuranteElPago() = runTest {
        viewModel.agregarAlCarrito(producto1, 3)

        viewModel.pagarProductosConCarga(this, datosPrueba)
        runCurrent()

        viewModel.decrementarCantidad(producto1)

        assertEquals(3, viewModel.carrito.value.first().cantidadVendida)

        advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()
    }

    @Test
    fun rechazaVentaSiStockCambiaDuranteLaEspera() = runTest {
        viewModel.agregarAlCarrito(producto1, 5)

        viewModel.pagarProductosConCarga(this, datosPrueba)
        runCurrent()

        assertTrue(viewModel.procesandoPago)

        inventario[0] = producto1.copy(cantidadDisponible = 2)

        advanceUntilIdle()
            coroutineContext.job.children.toList().joinAll()

        assertTrue(historialVentas.isEmpty())
        assertEquals(2, viewModel.obtenerStockActual("MED-001"))
        assertNotNull(viewModel.mensajeAdvertenciaStock.value)
        assertFalse(viewModel.procesandoPago)
    }
}