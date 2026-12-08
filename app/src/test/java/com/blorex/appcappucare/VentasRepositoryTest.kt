package com.blorex.appcappucare

import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.model.Venta
import com.blorex.appcappucare.model.VentaItem
import com.blorex.appcappucare.repository.VentasRepository
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VentasRepositoryTest {

    private lateinit var historialOriginal: List<Venta>

    private val productoA = Producto(
        codigo = "TEST-A",
        nombre = "Producto A",
        valor = 2500.0,
        cantidadDisponible = 100,
        unidadMedida = "Unidad",
        nivelMinimo = 5,
        estadoStock = EstadoStock.DISPONIBLE
    )

    private val productoB = productoA.copy(
        codigo = "TEST-B",
        nombre = "Producto B",
        valor = 3500.0
    )

    @Suppress("UNCHECKED_CAST")
    private fun historialMutable(): MutableList<Venta> {
        return VentasRepository.obtenerHistorialVentas()
                as MutableList<Venta>
    }

    @Before
    fun prepararPrueba() {
        historialOriginal = historialMutable().toList()
        historialMutable().clear()
    }

    @After
    fun finalizarPrueba() {
        historialMutable().clear()
        historialMutable().addAll(historialOriginal)
    }

    private fun crearVenta(
        folio: String,
        vararg items: VentaItem
    ): Venta {
        return Venta(
            folio = folio,
            cliente = "Cliente de Prueba",
            items = items.toList()
        )
    }

    @Test
    fun historialVacio() {
        assertTrue(
            VentasRepository.obtenerHistorialVentas().isEmpty()
        )
    }

    @Test
    fun historialContieneVentasRegistradas() {
        val venta = crearVenta(
            "TEST-001",
            VentaItem(productoA, 2)
        )

        VentasRepository.registrarVenta(venta)

        assertTrue(
            VentasRepository.obtenerHistorialVentas()
                .contains(venta)
        )
    }

    @Test
    fun registrarUnaVenta() {
        val venta = crearVenta(
            "TEST-002",
            VentaItem(productoA, 3)
        )

        VentasRepository.registrarVenta(venta)

        assertEquals(
            1,
            VentasRepository.obtenerHistorialVentas().size
        )

        assertEquals(
            venta,
            VentasRepository.obtenerHistorialVentas().first()
        )
    }

    @Test
    fun registrarMultiplesVentas() {
        VentasRepository.registrarVenta(
            crearVenta("TEST-003", VentaItem(productoA, 2))
        )

        VentasRepository.registrarVenta(
            crearVenta("TEST-004", VentaItem(productoB, 4))
        )

        assertEquals(
            2,
            VentasRepository.obtenerHistorialVentas().size
        )
    }

    @Test
    fun ventaMasRecienteAparecePrimero() {
        val primera = crearVenta(
            "TEST-005",
            VentaItem(productoA, 1)
        )

        val segunda = crearVenta(
            "TEST-006",
            VentaItem(productoB, 1)
        )

        VentasRepository.registrarVenta(primera)
        VentasRepository.registrarVenta(segunda)

        assertEquals(
            segunda,
            VentasRepository.obtenerHistorialVentas().first()
        )

        assertEquals(
            primera,
            VentasRepository.obtenerHistorialVentas().last()
        )
    }

    @Test
    fun montoAcumuladoSinVentas() {
        assertEquals(
            0.0,
            VentasRepository.calcularMontoTotalAcumulado(),
            0.001
        )
    }

    @Test
    fun calcularMontoAcumuladoDeVariasVentas() {
        VentasRepository.registrarVenta(
            crearVenta("TEST-007", VentaItem(productoA, 2))
        )

        VentasRepository.registrarVenta(
            crearVenta("TEST-008", VentaItem(productoB, 3))
        )

        assertEquals(
            15500.0,
            VentasRepository.calcularMontoTotalAcumulado(),
            0.001
        )
    }

    @Test
    fun unidadesVendidasSinVentas() {
        assertEquals(
            0,
            VentasRepository.calcularTotalUnidadesVendidas()
        )
    }

    @Test
    fun calcularUnidadesVendidasAcumuladas() {
        VentasRepository.registrarVenta(
            crearVenta(
                "TEST-009",
                VentaItem(productoA, 3),
                VentaItem(productoB, 5)
            )
        )

        VentasRepository.registrarVenta(
            crearVenta("TEST-010", VentaItem(productoA, 2))
        )

        assertEquals(
            10,
            VentasRepository.calcularTotalUnidadesVendidas()
        )
    }

    @Test
    fun productoMasVendidoSinVentas() {
        assertEquals(
            "Jeringa 10ml",
            VentasRepository.obtenerProductoMasVendido()
        )
    }

    @Test
    fun obtenerProductoMasVendido() {
        VentasRepository.registrarVenta(
            crearVenta(
                "TEST-011",
                VentaItem(productoA, 8),
                VentaItem(productoB, 3)
            )
        )

        assertEquals(
            "Producto A",
            VentasRepository.obtenerProductoMasVendido()
        )
    }

    @Test
    fun productoMasVendidoAcumulaDiferentesVentas() {
        VentasRepository.registrarVenta(
            crearVenta(
                "TEST-012",
                VentaItem(productoA, 4),
                VentaItem(productoB, 7)
            )
        )

        VentasRepository.registrarVenta(
            crearVenta(
                "TEST-013",
                VentaItem(productoA, 5)
            )
        )

        assertEquals(
            "Producto A",
            VentasRepository.obtenerProductoMasVendido()
        )
    }
}