package com.blorex.appcappucare

import com.blorex.appcappucare.utils.ValidadorUsuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorUsuarioTest {

    private fun validar(
        username: String = "usuario_prueba",
        password: String = "Prueba1234",
        nombre: String = "Usuario de Prueba",
        email: String = "prueba@example.com",
        rol: String = "Vendedor",
        categoria: String = "Ventas y Mostrador",
        telefono: String = "+56 9 1234 5678",
        direccion: String = "Av. Principal 100",
        bodega: String = "Bodega Central",
        usuarioDuplicado: Boolean = false,
        conservarPassword: Boolean = false
    ): String? {
        return ValidadorUsuario.validar(
            username = username,
            password = password,
            nombre = nombre,
            email = email,
            rol = rol,
            categoria = categoria,
            telefono = telefono,
            direccion = direccion,
            bodega = bodega,
            usuarioDuplicado = usuarioDuplicado,
            conservarPassword = conservarPassword
        )
    }

    @Test
    fun usuarioValido() {
        assertNull(validar())
    }

    @Test
    fun usuarioValidoConParametrosPredeterminados() {
        assertNull(
            ValidadorUsuario.validar(
                username = "usuario_prueba",
                password = "Prueba1234",
                nombre = "Usuario de Prueba",
                email = "prueba@example.com",
                rol = "Vendedor",
                categoria = "Ventas y Mostrador",
                telefono = "+56 9 1234 5678",
                direccion = "Av. Principal 100",
                bodega = "Bodega Central"
            )
        )
    }

    @Test
    fun usernameVacio() {
        assertEquals(
            "El nombre de usuario es obligatorio.",
            validar(username = "")
        )
    }

    @Test
    fun usernameConEspacios() {
        assertEquals(
            "El nombre de usuario es obligatorio.",
            validar(username = "   ")
        )
    }

    @Test
    fun usernameDemasiadoCorto() {
        assertEquals(
            "El usuario debe tener entre 3 y 30 caracteres válidos.",
            validar(username = "ab")
        )
    }

    @Test
    fun usernameDemasiadoLargo() {
        assertEquals(
            "El usuario debe tener entre 3 y 30 caracteres válidos.",
            validar(username = "a".repeat(31))
        )
    }

    @Test
    fun usernameConCaracteresInvalidos() {
        assertEquals(
            "El usuario debe tener entre 3 y 30 caracteres válidos.",
            validar(username = "usuario@prueba")
        )
    }

    @Test
    fun usernameLongitudMinima() {
        assertNull(validar(username = "abc"))
    }

    @Test
    fun usernameLongitudMaxima() {
        assertNull(validar(username = "a".repeat(30)))
    }

    @Test
    fun usernameConCaracteresPermitidos() {
        assertNull(validar(username = "usuario.prueba_01-test"))
    }

    @Test
    fun usuarioDuplicado() {
        assertEquals(
            "Ya existe un usuario con ese nombre.",
            validar(usuarioDuplicado = true)
        )
    }

    @Test
    fun passwordVacia() {
        assertEquals(
            "La contraseña es obligatoria.",
            validar(password = "")
        )
    }

    @Test
    fun passwordConEspacios() {
        assertEquals(
            "La contraseña es obligatoria.",
            validar(password = "        ")
        )
    }

    @Test
    fun passwordDemasiadoCorta() {
        assertEquals(
            "La contraseña debe tener al menos 8 caracteres.",
            validar(password = "1234567")
        )
    }

    @Test
    fun passwordLongitudMinima() {
        assertNull(validar(password = "12345678"))
    }

    @Test
    fun conservarPasswordExistente() {
        assertNull(
            validar(
                password = "",
                conservarPassword = true
            )
        )
    }

    @Test
    fun nombreVacio() {
        assertEquals(
            "El nombre completo es obligatorio.",
            validar(nombre = "")
        )
    }

    @Test
    fun emailVacio() {
        assertEquals(
            "El correo electrónico es obligatorio.",
            validar(email = "")
        )
    }

    @Test
    fun emailSinArroba() {
        assertEquals(
            "Ingrese un correo electrónico válido.",
            validar(email = "prueba.example.com")
        )
    }

    @Test
    fun emailSinDominioValido() {
        assertEquals(
            "Ingrese un correo electrónico válido.",
            validar(email = "prueba@example")
        )
    }

    @Test
    fun emailValidoConEspaciosExternos() {
        assertNull(validar(email = " prueba@example.com "))
    }

    @Test
    fun rolInvalido() {
        assertEquals(
            "Seleccione un rol válido.",
            validar(rol = "Invitado")
        )
    }

    @Test
    fun rolesPermitidos() {
        val roles = listOf(
            "TI",
            "Administrador",
            "Gerente de Tienda",
            "Vendedor"
        )

        roles.forEach { rol ->
            assertNull(validar(rol = rol))
        }
    }

    @Test
    fun categoriaInvalida() {
        assertEquals(
            "Seleccione una categoría de cargo válida.",
            validar(categoria = "Sin categoría")
        )
    }

    @Test
    fun categoriasPermitidas() {
        val categorias = listOf(
            "Sistemas / TI",
            "Administración General",
            "Gerencia de Tienda",
            "Ventas y Mostrador"
        )

        categorias.forEach { categoria ->
            assertNull(validar(categoria = categoria))
        }
    }

    @Test
    fun telefonoVacio() {
        assertEquals(
            "El teléfono es obligatorio.",
            validar(telefono = "")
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
    fun direccionVacia() {
        assertEquals(
            "La dirección es obligatoria.",
            validar(direccion = "")
        )
    }

    @Test
    fun bodegaVacia() {
        assertEquals(
            "La ubicación de bodega es obligatoria.",
            validar(bodega = "")
        )
    }
}