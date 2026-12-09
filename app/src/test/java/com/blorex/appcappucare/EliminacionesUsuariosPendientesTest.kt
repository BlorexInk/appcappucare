package com.blorex.appcappucare

import android.content.Context
import com.blorex.appcappucare.repository.sync.EliminacionesPendientesRepository
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EliminacionesUsuariosPendientesTest {

    private lateinit var contexto: Context

    private val repo = EliminacionesPendientesRepository

    @Before
    fun prepararPrueba() {
        contexto = RuntimeEnvironment.getApplication()

        contexto.getSharedPreferences(
            "cappucare_sincronizacion",
            Context.MODE_PRIVATE
        ).edit().clear().commit()
    }

    @Test
    fun registrarUsuarioPendiente() {
        assertTrue(repo.registrarUsuario(contexto, "usuario_test"))

        assertEquals(
            setOf("usuario_test"),
            repo.obtenerUsuariosPendientes(contexto)
        )
    }

    @Test
    fun registrarMultiplesUsuarios() {
        repo.registrarUsuario(contexto, "usuario1")
        repo.registrarUsuario(contexto, "usuario2")

        assertEquals(
            setOf("usuario1", "usuario2"),
            repo.obtenerUsuariosPendientes(contexto)
        )
    }

    @Test
    fun registrarUsuarioDuplicado() {
        repeat(3) {
            repo.registrarUsuario(contexto, "usuario_test")
        }

        assertEquals(
            1,
            repo.obtenerUsuariosPendientes(contexto).size
        )
    }

    @Test
    fun registrarDuplicadoConMayusculas() {
        repo.registrarUsuario(contexto, "usuario_test")
        repo.registrarUsuario(contexto, "USUARIO_TEST")

        assertEquals(
            1,
            repo.obtenerUsuariosPendientes(contexto).size
        )
    }

    @Test
    fun registrarUsuarioConEspacios() {
        assertTrue(
            repo.registrarUsuario(contexto, "  usuario_test  ")
        )

        assertEquals(
            setOf("usuario_test"),
            repo.obtenerUsuariosPendientes(contexto)
        )
    }

    @Test
    fun rechazarUsuarioVacio() {
        assertFalse(repo.registrarUsuario(contexto, ""))

        assertTrue(
            repo.obtenerUsuariosPendientes(contexto).isEmpty()
        )
    }

    @Test
    fun rechazarUsuarioSoloEspacios() {
        assertFalse(repo.registrarUsuario(contexto, "   "))
    }

    @Test
    fun protegerUsuarioPrincipalTI() {
        assertFalse(repo.registrarUsuario(contexto, "blorex"))

        assertTrue(
            repo.obtenerUsuariosPendientes(contexto).isEmpty()
        )
    }

    @Test
    fun protegerUsuarioPrincipalConMayusculas() {
        assertFalse(repo.registrarUsuario(contexto, "BLOREX"))
    }

    @Test
    fun protegerUsuarioPrincipalConEspacios() {
        assertFalse(repo.registrarUsuario(contexto, "  blorex  "))
    }

    @Test
    fun obtenerUsuariosSinPendientes() {
        assertTrue(
            repo.obtenerUsuariosPendientes(contexto).isEmpty()
        )
    }

    @Test
    fun quitarUsuarioPendiente() {
        repo.registrarUsuario(contexto, "usuario_test")

        assertTrue(
            repo.quitarUsuario(contexto, "usuario_test")
        )

        assertTrue(
            repo.obtenerUsuariosPendientes(contexto).isEmpty()
        )
    }

    @Test
    fun quitarUsuarioIgnorandoMayusculas() {
        repo.registrarUsuario(contexto, "usuario_test")

        assertTrue(
            repo.quitarUsuario(contexto, "USUARIO_TEST")
        )

        assertTrue(
            repo.obtenerUsuariosPendientes(contexto).isEmpty()
        )
    }

    @Test
    fun quitarUsuarioConEspacios() {
        repo.registrarUsuario(contexto, "usuario_test")

        assertTrue(
            repo.quitarUsuario(contexto, "  usuario_test  ")
        )

        assertTrue(
            repo.obtenerUsuariosPendientes(contexto).isEmpty()
        )
    }

    @Test
    fun quitarUsuarioConservaLosDemas() {
        repo.registrarUsuario(contexto, "usuario1")
        repo.registrarUsuario(contexto, "usuario2")

        repo.quitarUsuario(contexto, "usuario1")

        assertEquals(
            setOf("usuario2"),
            repo.obtenerUsuariosPendientes(contexto)
        )
    }

    @Test
    fun quitarUsuarioInexistente() {
        repo.registrarUsuario(contexto, "usuario1")

        assertTrue(
            repo.quitarUsuario(contexto, "inexistente")
        )

        assertEquals(
            setOf("usuario1"),
            repo.obtenerUsuariosPendientes(contexto)
        )
    }

    @Test
    fun usuariosYProductosSonIndependientes() {
        repo.registrar(contexto, "PROD-001")
        repo.registrarUsuario(contexto, "usuario_test")

        assertEquals(
            setOf("PROD-001"),
            repo.obtenerPendientes(contexto)
        )

        assertEquals(
            setOf("usuario_test"),
            repo.obtenerUsuariosPendientes(contexto)
        )
    }

    @Test
    fun quitarUsuarioNoEliminaProductos() {
        repo.registrar(contexto, "PROD-001")
        repo.registrarUsuario(contexto, "usuario_test")

        repo.quitarUsuario(contexto, "usuario_test")

        assertEquals(
            setOf("PROD-001"),
            repo.obtenerPendientes(contexto)
        )
    }

    @Test
    fun quitarProductoNoEliminaUsuarios() {
        repo.registrar(contexto, "PROD-001")
        repo.registrarUsuario(contexto, "usuario_test")

        repo.quitar(contexto, "PROD-001")

        assertEquals(
            setOf("usuario_test"),
            repo.obtenerUsuariosPendientes(contexto)
        )
    }

    @Test
    fun obtenerUsuariosDevuelveUnaCopia() {
        repo.registrarUsuario(contexto, "usuario1")

        val resultado = repo.obtenerUsuariosPendientes(contexto)

        repo.registrarUsuario(contexto, "usuario2")

        assertEquals(setOf("usuario1"), resultado)
    }

    @Test
    fun usuarioQuedaAlmacenadoEnPreferencias() {
        repo.registrarUsuario(contexto, "usuario_test")

        val preferencias = contexto.getSharedPreferences(
            "cappucare_sincronizacion",
            Context.MODE_PRIVATE
        )

        assertEquals(
            setOf("usuario_test"),
            preferencias.getStringSet(
                "usuarios_eliminados_pendientes",
                emptySet()
            )
        )
    }
}