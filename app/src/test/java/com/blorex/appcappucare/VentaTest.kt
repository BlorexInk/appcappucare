package com.blorex.appcappucare

import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.model.Venta
import com.blorex.appcappucare.model.VentaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class VentaTest {

    private fun crearProducto(
        codigo: String = "PROD-001",
        nombre: String = "Paracetamol",
        valor: Double = 2500.0
    ): Producto {
        return Producto(
            codigo = codigo,
            nombre = nombre,
            valor = valor,
            cantidadDisponible = 100,
            unidadMedida = "Unidad",
            nivelMinimo = 5,
            estadoStock = EstadoStock.DISPONIBLE
        )
    }

    @Test
    fun ventaConUnProducto() {
        val producto = crearProducto()

        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = listOf(VentaItem(producto, 1))
        )

        assertEquals(1, venta.totalItems)
        assertEquals(2500.0, venta.montoTotal, 0.001)
    }

    @Test
    fun ventaConVariasUnidades() {
        val producto = crearProducto()

        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = listOf(VentaItem(producto, 4))
        )

        assertEquals(4, venta.totalItems)
        assertEquals(10000.0, venta.montoTotal, 0.001)
    }

    @Test
    fun ventaConDistintosProductos() {
        val producto1 = crearProducto(
            codigo = "PROD-001",
            valor = 2500.0
        )

        val producto2 = crearProducto(
            codigo = "PROD-002",
            nombre = "Ibuprofeno",
            valor = 3500.0
        )

        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = listOf(
                VentaItem(producto1, 2),
                VentaItem(producto2, 3)
            )
        )

        assertEquals(5, venta.totalItems)
        assertEquals(15500.0, venta.montoTotal, 0.001)
    }

    @Test
    fun ventaConPrecioDecimal() {
        val producto = crearProducto(valor = 1250.50)

        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = listOf(VentaItem(producto, 3))
        )

        assertEquals(3, venta.totalItems)
        assertEquals(3751.50, venta.montoTotal, 0.001)
    }

    @Test
    fun calculoConListaVacia() {
        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = emptyList()
        )

        assertEquals(0, venta.totalItems)
        assertEquals(0.0, venta.montoTotal, 0.001)
    }

    @Test
    fun calculoConProductoDePrecioCero() {
        val producto = crearProducto(valor = 0.0)

        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = listOf(VentaItem(producto, 5))
        )

        assertEquals(5, venta.totalItems)
        assertEquals(0.0, venta.montoTotal, 0.001)
    }

    @Test
    fun folioGeneradoConFormatoCorrecto() {
        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = emptyList()
        )

        assertTrue(
            venta.folio.matches(
                Regex("VTA-[1-9][0-9]{3}")
            )
        )
    }

    @Test
    fun fechaGeneradaConFormatoCorrecto() {
        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = emptyList()
        )

        val formato = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale.getDefault()
        )

        formato.isLenient = false

        val fecha = formato.parse(venta.fecha)

        assertTrue(fecha != null)
        assertEquals(venta.fecha, formato.format(fecha!!))
    }

    @Test
    fun cantidadModificadaAntesDeCrearVenta() {
        val producto = crearProducto()
        val item = VentaItem(producto, 1)

        item.cantidadVendida = 5

        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = listOf(item)
        )

        assertEquals(5, venta.totalItems)
        assertEquals(12500.0, venta.montoTotal, 0.001)
    }

    @Test
    fun ventaConComprobanteYMetodoPersonalizados() {
        val venta = Venta(
            cliente = "Cliente de Prueba",
            items = listOf(
                VentaItem(crearProducto(), 2)
            ),
            tipoComprobante = "Factura",
            metodoPago = "Transferencia"
        )

        assertEquals("Factura", venta.tipoComprobante)
        assertEquals("Transferencia", venta.metodoPago)
        assertEquals(5000.0, venta.montoTotal, 0.001)
    }
}