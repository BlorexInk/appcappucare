package com.blorex.appcappucare

import com.blorex.appcappucare.utils.ValidadorPerfil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorPerfilTest {

    private fun validar(
        nombre: String = "Usuario de Prueba",
        telefono: String = "+56 9 1234 5678",
        direccion: String = "Av. Principal 100",
        bodega: String = "Bodega Central"
    ): String? {
        return ValidadorPerfil.validar(
            nombre = nombre,
            telefono = telefono,
            direccion = direccion,
            bodega = bodega
        )
    }

    @Test
    fun perfilValido() {
        assertNull(validar())
    }

    @Test
    fun nombreVacio() {
        assertEquals(
            "El nombre completo es obligatorio.",
            validar(nombre = "")
        )
    }

    @Test
    fun nombreConEspacios() {
        assertEquals(
            "El nombre completo es obligatorio.",
            validar(nombre = "   ")
        )
    }

    @Test
    fun telefonoVacio() {
        assertEquals(
            "El teléfono es obligatorio.",
            validar(telefono = "")
        )
    }

    @Test
    fun telefonoConEspacios() {
        assertEquals(
            "El teléfono es obligatorio.",
            validar(telefono = "   ")
        )
    }

    @Test
    fun telefonoConLetras() {
        assertEquals(
            "Ingrese un número de teléfono válido.",
            validar(telefono = "telefono123")
        )
    }

    @Test
    fun telefonoConPocosDigitos() {
        assertEquals(
            "Ingrese un número de teléfono válido.",
            validar(telefono = "123 456 7")
        )
    }

    @Test
    fun telefonoConDemasiadosDigitos() {
        assertEquals(
            "Ingrese un número de teléfono válido.",
            validar(telefono = "1234567890123456")
        )
    }

    @Test
    fun telefonoLongitudMinima() {
        assertNull(validar(telefono = "12345678"))
    }

    @Test
    fun telefonoLongitudMaxima() {
        assertNull(validar(telefono = "123456789012345"))
    }

    @Test
    fun telefonoConFormatoPermitido() {
        assertNull(
            validar(telefono = "+56 (9) 1234-5678")
        )
    }

    @Test
    fun telefonoConEspaciosExternos() {
        assertNull(
            validar(telefono = " +56 9 1234 5678 ")
        )
    }

    @Test
    fun direccionVacia() {
        assertEquals(
            "La dirección es obligatoria.",
            validar(direccion = "")
        )
    }

    @Test
    fun direccionConEspacios() {
        assertEquals(
            "La dirección es obligatoria.",
            validar(direccion = "   ")
        )
    }

    @Test
    fun bodegaVacia() {
        assertEquals(
            "La ubicación de bodega es obligatoria.",
            validar(bodega = "")
        )
    }

    @Test
    fun bodegaConEspacios() {
        assertEquals(
            "La ubicación de bodega es obligatoria.",
            validar(bodega = "   ")
        )
    }
}