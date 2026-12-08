package com.blorex.appcappucare

import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.repository.ProductosRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.repository.sync.ModoConexion
import com.blorex.appcappucare.repository.sync.SyncBackendRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.Before
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ProductosRepositoryTest {

    private var modoAnterior = ModoConexion.OFFLINE_ROOM

    @Before
    fun prepararEntorno() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        modoAnterior = SyncBackendRepository.modoConexion
        SyncBackendRepository.modoConexion =
            ModoConexion.OFFLINE_ROOM
    }

    @After
    fun finalizarEntorno() {
        SyncBackendRepository.modoConexion = modoAnterior
        Dispatchers.resetMain()
    }

    private fun crearProducto(
        codigo: String,
        nombre: String = "Producto de Prueba",
        cantidad: Int = 20,
        minimo: Int = 5
    ): Producto {
        return Producto(
            codigo = codigo,
            nombre = nombre,
            valor = 2500.0,
            cantidadDisponible = cantidad,
            unidadMedida = "Unidad",
            nivelMinimo = minimo,
            estadoStock = EstadoStock.DISPONIBLE
        )
    }

    // Pruebas de estados de stock

    @Test
    fun stockDisponible() {
        assertEquals(
            EstadoStock.DISPONIBLE,
            ProductosRepository.calcularEstadoStock(20, 5)
        )
    }

    @Test
    fun stockBajo() {
        assertEquals(
            EstadoStock.STOCK_BAJO,
            ProductosRepository.calcularEstadoStock(3, 5)
        )
    }

    @Test
    fun stockIgualAlNivelMinimo() {
        assertEquals(
            EstadoStock.STOCK_BAJO,
            ProductosRepository.calcularEstadoStock(5, 5)
        )
    }

    @Test
    fun stockAgotado() {
        assertEquals(
            EstadoStock.AGOTADO,
            ProductosRepository.calcularEstadoStock(0, 5)
        )
    }

    @Test
    fun stockNegativo() {
        assertEquals(
            EstadoStock.AGOTADO,
            ProductosRepository.calcularEstadoStock(-5, 5)
        )
    }

    @Test
    fun stockSuperiorAlMinimoPorUnaUnidad() {
        assertEquals(
            EstadoStock.DISPONIBLE,
            ProductosRepository.calcularEstadoStock(6, 5)
        )
    }

    @Test
    fun stockPositivoConNivelMinimoCero() {
        assertEquals(
            EstadoStock.DISPONIBLE,
            ProductosRepository.calcularEstadoStock(1, 0)
        )
    }

    @Test
    fun stockCeroConNivelMinimoCero() {
        assertEquals(
            EstadoStock.AGOTADO,
            ProductosRepository.calcularEstadoStock(0, 0)
        )
    }

    // Pruebas de generación de códigos

    @Test
    fun generarCodigoDeUnaPalabra() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "Paracetamol"
            )

        assertTrue(
            codigo.matches(Regex("PAR-[0-9]{3,4}"))
        )
    }

    @Test
    fun generarCodigoDeDosPalabras() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "Guantes Nitrilo"
            )

        assertTrue(
            codigo.matches(Regex("GUA-NIT-[0-9]{3,4}"))
        )
    }

    @Test
    fun generarCodigoDeTresPalabras() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "Jeringa Desechable Esteril"
            )

        assertTrue(
            codigo.matches(Regex("JER-DES-EST-[0-9]{3,4}"))
        )
    }

    @Test
    fun generarCodigoConMasDeTresPalabras() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "Jeringa Desechable Esteril Grande"
            )

        assertTrue(
            codigo.matches(Regex("JER-DES-EST-[0-9]{3,4}"))
        )
    }

    @Test
    fun generarCodigoConNombreVacio() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido("")

        assertTrue(
            codigo.matches(Regex("PROD-[1-9][0-9]{2}"))
        )
    }

    @Test
    fun generarCodigoConEspacios() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido("   ")

        assertTrue(
            codigo.matches(Regex("PROD-[1-9][0-9]{2}"))
        )
    }

    @Test
    fun generarCodigoConCaracteresEspeciales() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "Alcohol@#"
            )

        assertTrue(
            codigo.matches(Regex("ALC-[0-9]{3,4}"))
        )
    }

    @Test
    fun generarCodigoConPalabrasCortas() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "PH 7"
            )

        assertTrue(
            codigo.matches(Regex("PH-7-[0-9]{3,4}"))
        )
    }

    @Test
    fun generarCodigoConEspaciosExternos() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "  guantes  "
            )

        assertTrue(
            codigo.matches(Regex("GUA-[0-9]{3,4}"))
        )
    }

    @Test
    fun generarCodigoSoloConCaracteresEspeciales() {
        val codigo =
            ProductosRepository.generarCodigoPredefinido(
                "@#$%"
            )

        assertTrue(
            codigo.matches(Regex("PROD-[1-9][0-9]{2}"))
        )
    }
    @Test
    fun agregarProductoCorrectamente() {
        val producto = crearProducto("TEST-CRUD-001")

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        val encontrado = ProductosRepository
            .getProductosFicticios()
            .find { it.codigo == producto.codigo }

        assertEquals(producto, encontrado)
    }

    @Test
    fun rechazarCodigoDuplicado() {
        val producto = crearProducto("TEST-CRUD-002")

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        assertFalse(
            ProductosRepository.agregarProducto(producto)
        )
    }

    @Test
    fun rechazarDuplicadoConMayusculas() {
        val producto = crearProducto("TEST-CRUD-003")

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        assertFalse(
            ProductosRepository.agregarProducto(
                producto.copy(codigo = "test-crud-003")
            )
        )
    }

    @Test
    fun actualizarProductoExistente() {
        val producto = crearProducto("TEST-CRUD-004")

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        val actualizado = producto.copy(
            nombre = "Producto Actualizado",
            valor = 3500.0
        )

        assertTrue(
            ProductosRepository.actualizarProducto(
                actualizado,
                sincronizarRemoto = false
            )
        )

        val encontrado = ProductosRepository
            .getProductosFicticios()
            .find { it.codigo == producto.codigo }

        assertEquals("Producto Actualizado", encontrado?.nombre)
        assertEquals(3500.0, encontrado!!.valor, 0.001)
    }

    @Test
    fun rechazarActualizacionDeProductoInexistente() {
        val producto = crearProducto("TEST-NO-EXISTE")

        assertFalse(
            ProductosRepository.actualizarProducto(
                producto,
                sincronizarRemoto = false
            )
        )
    }

    @Test
    fun recalcularStockAlAgregarProducto() {
        val producto = crearProducto(
            codigo = "TEST-CRUD-005",
            cantidad = 0
        )

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        val encontrado = ProductosRepository
            .getProductosFicticios()
            .find { it.codigo == producto.codigo }

        assertEquals(
            EstadoStock.AGOTADO,
            encontrado?.estadoStock
        )
    }

    @Test
    fun recalcularStockAlActualizarProducto() {
        val producto = crearProducto("TEST-CRUD-006")

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        assertTrue(
            ProductosRepository.actualizarProducto(
                producto.copy(cantidadDisponible = 3),
                sincronizarRemoto = false
            )
        )

        val encontrado = ProductosRepository
            .getProductosFicticios()
            .find { it.codigo == producto.codigo }

        assertEquals(
            EstadoStock.STOCK_BAJO,
            encontrado?.estadoStock
        )
    }

    @Test
    fun conservarCodigoOriginalAlActualizar() {
        val producto = crearProducto("TEST-CRUD-007")

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        assertTrue(
            ProductosRepository.actualizarProducto(
                producto.copy(codigo = "test-crud-007"),
                sincronizarRemoto = false
            )
        )

        val encontrado = ProductosRepository
            .getProductosFicticios()
            .find {
                it.codigo.equals(
                    producto.codigo,
                    ignoreCase = true
                )
            }

        assertEquals("TEST-CRUD-007", encontrado?.codigo)
    }

    @Test
    fun rechazarEliminacionSinBaseDeDatos() {
        val producto = crearProducto("TEST-CRUD-008")

        assertTrue(
            ProductosRepository.agregarProducto(producto)
        )

        assertFalse(
            ProductosRepository.eliminarProducto(
                producto.codigo
            )
        )

        assertTrue(
            ProductosRepository.getProductosFicticios()
                .any { it.codigo == producto.codigo }
        )
    }
}