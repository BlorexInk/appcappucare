package com.blorex.appcappucare

import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.repository.AuthRepository
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryTest {

    private val usuarioPrueba = Usuario(
        username = "test_auth",
        password = "Prueba1234",
        nombreCompleto = "Usuario de Prueba",
        rol = "Vendedor",
        categoriaCargo = "Ventas y Mostrador",
        email = "test_auth@example.com"
    )

    @Before
    fun prepararPrueba() {
        limpiarUsuarios()
        AuthRepository.guardarOActualizarUsuario(usuarioPrueba)
    }

    @After
    fun finalizarPrueba() {
        limpiarUsuarios()
    }

    private fun limpiarUsuarios() {
        AuthRepository.obtenerUsuarios()
            .map { it.username }
            .forEach { username ->
                AuthRepository.eliminarUsuario(username)
            }
    }

    @Test
    fun autenticarConCredencialesCorrectas() {
        val resultado = AuthRepository.autenticar(
            "test_auth",
            "Prueba1234"
        )

        assertNotNull(resultado)
        assertEquals("test_auth", resultado?.username)
    }

    @Test
    fun autenticarConPasswordIncorrecta() {
        assertNull(
            AuthRepository.autenticar(
                "test_auth",
                "Incorrecta123"
            )
        )
    }

    @Test
    fun autenticarUsuarioInexistente() {
        assertNull(
            AuthRepository.autenticar(
                "usuario_inexistente",
                "Prueba1234"
            )
        )
    }

    @Test
    fun autenticarConUsernameEnMayusculas() {
        assertNotNull(
            AuthRepository.autenticar(
                "TEST_AUTH",
                "Prueba1234"
            )
        )
    }

    @Test
    fun autenticarConEspaciosEnUsername() {
        assertNotNull(
            AuthRepository.autenticar(
                "  test_auth  ",
                "Prueba1234"
            )
        )
    }

    @Test
    fun autenticarConPasswordVacia() {
        assertNull(
            AuthRepository.autenticar(
                "test_auth",
                ""
            )
        )
    }

    @Test
    fun autenticarConEspaciosEnPassword() {
        assertNull(
            AuthRepository.autenticar(
                "test_auth",
                " Prueba1234 "
            )
        )
    }

    @Test
    fun autenticacionActualizaHoraInicioSesion() {
        val resultado = AuthRepository.autenticar(
            "test_auth",
            "Prueba1234"
        )

        assertNotNull(resultado)

        val hora = resultado!!.horaInicioSesion

        assertTrue(
            hora.matches(
                Regex("\\d{2}:\\d{2} hrs - \\d{2}/\\d{2}/\\d{4}")
            )
        )

        assertEquals(
            hora,
            AuthRepository.buscarPorUsernameOEmail(
                "test_auth"
            )?.horaInicioSesion
        )
    }

    @Test
    fun buscarPorUsername() {
        val resultado =
            AuthRepository.buscarPorUsernameOEmail("test_auth")

        assertEquals(usuarioPrueba, resultado)
    }

    @Test
    fun buscarPorEmail() {
        val resultado =
            AuthRepository.buscarPorUsernameOEmail(
                "test_auth@example.com"
            )

        assertEquals(usuarioPrueba, resultado)
    }

    @Test
    fun buscarSinDistinguirMayusculas() {
        val resultado =
            AuthRepository.buscarPorUsernameOEmail(
                "TEST_AUTH@EXAMPLE.COM"
            )

        assertEquals(usuarioPrueba, resultado)
    }

    @Test
    fun buscarConEspaciosExternos() {
        val resultado =
            AuthRepository.buscarPorUsernameOEmail(
                "  test_auth  "
            )

        assertEquals(usuarioPrueba, resultado)
    }

    @Test
    fun buscarUsuarioInexistente() {
        assertNull(
            AuthRepository.buscarPorUsernameOEmail(
                "no_existe"
            )
        )
    }

    @Test
    fun registrarNuevoUsuario() {
        val nuevoUsuario = usuarioPrueba.copy(
            username = "test_nuevo",
            email = "test_nuevo@example.com"
        )

        assertTrue(
            AuthRepository.guardarOActualizarUsuario(
                nuevoUsuario
            )
        )

        assertEquals(
            nuevoUsuario,
            AuthRepository.buscarPorUsernameOEmail(
                "test_nuevo"
            )
        )

        assertEquals(
            2,
            AuthRepository.obtenerUsuarios().size
        )
    }

    @Test
    fun actualizarUsuarioExistente() {
        val actualizado = usuarioPrueba.copy(
            nombreCompleto = "Nombre Actualizado"
        )

        assertTrue(
            AuthRepository.guardarOActualizarUsuario(
                actualizado
            )
        )

        assertEquals(
            "Nombre Actualizado",
            AuthRepository.buscarPorUsernameOEmail(
                "test_auth"
            )?.nombreCompleto
        )

        assertEquals(
            1,
            AuthRepository.obtenerUsuarios().size
        )
    }

    @Test
    fun actualizarPasswordDeUsuario() {
        val actualizado = usuarioPrueba.copy(
            password = "NuevaPassword2026"
        )

        AuthRepository.guardarOActualizarUsuario(
            actualizado
        )

        assertNull(
            AuthRepository.autenticar(
                "test_auth",
                "Prueba1234"
            )
        )

        assertNotNull(
            AuthRepository.autenticar(
                "test_auth",
                "NuevaPassword2026"
            )
        )
    }

    @Test
    fun actualizarUsuarioSinDuplicarPorMayusculas() {
        val actualizado = usuarioPrueba.copy(
            username = "TEST_AUTH"
        )

        AuthRepository.guardarOActualizarUsuario(
            actualizado
        )

        assertEquals(
            1,
            AuthRepository.obtenerUsuarios().size
        )

        assertEquals(
            actualizado,
            AuthRepository.buscarPorUsernameOEmail(
                "test_auth"
            )
        )
    }

    @Test
    fun eliminarUsuarioConEspacios() {
        assertTrue(
            AuthRepository.eliminarUsuario("  test_auth  ")
        )

        assertNull(
            AuthRepository.buscarPorUsernameOEmail("test_auth")
        )
    }

    @Test
    fun eliminarUsuarioVacio() {
        assertFalse(
            AuthRepository.eliminarUsuario("")
        )

        assertEquals(
            usuarioPrueba,
            AuthRepository.buscarPorUsernameOEmail("test_auth")
        )
    }

    @Test
    fun eliminarUsuarioRepetidamente() {
        assertTrue(
            AuthRepository.eliminarUsuario("test_auth")
        )

        assertFalse(
            AuthRepository.eliminarUsuario("test_auth")
        )

        assertNull(
            AuthRepository.buscarPorUsernameOEmail("test_auth")
        )
    }

    @Test
    fun eliminarUsuarioExistente() {
        assertTrue(
            AuthRepository.eliminarUsuario("test_auth")
        )

        assertNull(
            AuthRepository.buscarPorUsernameOEmail(
                "test_auth"
            )
        )

        assertNull(
            AuthRepository.autenticar(
                "test_auth",
                "Prueba1234"
            )
        )
    }

    @Test
    fun eliminarUsuarioInexistente() {
        assertFalse(
            AuthRepository.eliminarUsuario(
                "no_existe"
            )
        )

        assertEquals(
            1,
            AuthRepository.obtenerUsuarios().size
        )
    }

    @Test
    fun eliminarUsuarioSinDistinguirMayusculas() {
        assertTrue(
            AuthRepository.eliminarUsuario("TEST_AUTH")
        )

        assertTrue(
            AuthRepository.obtenerUsuarios().isEmpty()
        )
    }
}