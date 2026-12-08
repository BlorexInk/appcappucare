package com.blorex.appcappucare

import com.blorex.appcappucare.utils.ValidadorSolicitud
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorSolicitudTest {

    private fun validar(
        asunto: String = "Actualización de datos",
        detalle: String = "Solicito actualizar mi dirección de contacto."
    ): String? {
        return ValidadorSolicitud.validar(
            asunto = asunto,
            detalle = detalle
        )
    }

    @Test
    fun solicitudValida() {
        assertNull(validar())
    }

    @Test
    fun asuntoVacio() {
        assertEquals(
            "El asunto es obligatorio.",
            validar(asunto = "")
        )
    }

    @Test
    fun asuntoConEspacios() {
        assertEquals(
            "El asunto es obligatorio.",
            validar(asunto = "     ")
        )
    }

    @Test
    fun asuntoDemasiadoCorto() {
        assertEquals(
            "El asunto debe tener al menos 5 caracteres.",
            validar(asunto = "Hola")
        )
    }

    @Test
    fun asuntoDemasiadoLargo() {
        assertEquals(
            "El asunto no puede superar los 100 caracteres.",
            validar(asunto = "a".repeat(101))
        )
    }

    @Test
    fun asuntoLongitudMinima() {
        assertNull(validar(asunto = "a".repeat(5)))
    }

    @Test
    fun asuntoLongitudMaxima() {
        assertNull(validar(asunto = "a".repeat(100)))
    }

    @Test
    fun asuntoCortoConEspaciosExternos() {
        assertEquals(
            "El asunto debe tener al menos 5 caracteres.",
            validar(asunto = "  Hola  ")
        )
    }

    @Test
    fun detalleVacio() {
        assertEquals(
            "El detalle de la solicitud es obligatorio.",
            validar(detalle = "")
        )
    }

    @Test
    fun detalleConEspacios() {
        assertEquals(
            "El detalle de la solicitud es obligatorio.",
            validar(detalle = "          ")
        )
    }

    @Test
    fun detalleDemasiadoCorto() {
        assertEquals(
            "El detalle debe tener al menos 10 caracteres.",
            validar(detalle = "a".repeat(9))
        )
    }

    @Test
    fun detalleDemasiadoLargo() {
        assertEquals(
            "El detalle no puede superar los 1000 caracteres.",
            validar(detalle = "a".repeat(1001))
        )
    }

    @Test
    fun detalleLongitudMinima() {
        assertNull(validar(detalle = "a".repeat(10)))
    }

    @Test
    fun detalleLongitudMaxima() {
        assertNull(validar(detalle = "a".repeat(1000)))
    }

    @Test
    fun solicitudValidaConEspaciosExternos() {
        assertNull(
            validar(
                asunto = "  ${"a".repeat(100)}  ",
                detalle = "  ${"a".repeat(1000)}  "
            )
        )
    }
}