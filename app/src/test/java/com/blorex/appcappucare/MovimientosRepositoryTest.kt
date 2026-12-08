package com.blorex.appcappucare

import com.blorex.appcappucare.model.Movimiento
import com.blorex.appcappucare.repository.MovimientosRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MovimientosRepositoryTest {

    private fun crearMovimiento(
        tipo: String = "ENTRADA",
        cantidad: Int = 10
    ): Movimiento {
        return Movimiento(
            codigoProducto = "TEST-MOV-001",
            nombreProducto = "Producto de Prueba",
            tipo = tipo,
            cantidad = cantidad,
            motivo = "Movimiento de prueba unitaria"
        )
    }

    @Test
    fun registrarUnMovimiento() {
        val cantidadAnterior =
            MovimientosRepository.getMovimientos().size

        val movimiento = crearMovimiento()

        MovimientosRepository.registrarMovimiento(movimiento)

        assertEquals(
            cantidadAnterior + 1,
            MovimientosRepository.getMovimientos().size
        )

        assertTrue(
            MovimientosRepository.getMovimientos()
                .contains(movimiento)
        )
    }

    @Test
    fun registrarMultiplesMovimientos() {
        val cantidadAnterior =
            MovimientosRepository.getMovimientos().size

        repeat(3) {
            MovimientosRepository.registrarMovimiento(
                crearMovimiento()
            )
        }

        assertEquals(
            cantidadAnterior + 3,
            MovimientosRepository.getMovimientos().size
        )
    }

    @Test
    fun registrarEntradaDeInventario() {
        val movimiento = crearMovimiento(
            tipo = "ENTRADA",
            cantidad = 20
        )

        MovimientosRepository.registrarMovimiento(movimiento)

        val resultado =
            MovimientosRepository.getMovimientos().first()

        assertEquals("ENTRADA", resultado.tipo)
        assertEquals(20, resultado.cantidad)
    }

    @Test
    fun registrarSalidaDeInventario() {
        val movimiento = crearMovimiento(
            tipo = "SALIDA",
            cantidad = 5
        )

        MovimientosRepository.registrarMovimiento(movimiento)

        val resultado =
            MovimientosRepository.getMovimientos().first()

        assertEquals("SALIDA", resultado.tipo)
        assertEquals(5, resultado.cantidad)
    }

    @Test
    fun ultimoMovimientoRegistradoAparecePrimero() {
        val primero = crearMovimiento(cantidad = 10)
        val segundo = crearMovimiento(cantidad = 15)

        MovimientosRepository.registrarMovimiento(primero)
        MovimientosRepository.registrarMovimiento(segundo)

        assertEquals(
            segundo,
            MovimientosRepository.getMovimientos().first()
        )
    }

    @Test
    fun historialOrdenadoDeFormaInversaAlRegistro() {
        val primero = crearMovimiento(cantidad = 10)
        val segundo = crearMovimiento(cantidad = 20)
        val tercero = crearMovimiento(cantidad = 30)

        MovimientosRepository.registrarMovimiento(primero)
        MovimientosRepository.registrarMovimiento(segundo)
        MovimientosRepository.registrarMovimiento(tercero)

        assertEquals(
            listOf(tercero, segundo, primero),
            MovimientosRepository.getMovimientos().take(3)
        )
    }

    @Test
    fun movimientoConservaTodosSusDatos() {
        val movimiento = crearMovimiento(
            tipo = "SALIDA",
            cantidad = 8
        ).copy(
            cliente = "Cliente de Prueba"
        )

        MovimientosRepository.registrarMovimiento(movimiento)

        assertEquals(
            movimiento,
            MovimientosRepository.getMovimientos().first()
        )
    }
}