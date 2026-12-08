package com.blorex.appcappucare

import com.blorex.appcappucare.viewmodel.AuthViewModel
import com.blorex.appcappucare.ui.theme.OpcionTema
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.repository.AuthRepository
import androidx.compose.runtime.MutableState

class AuthViewModelTest {

    private lateinit var viewModel: AuthViewModel

    @Before
    fun prepararPrueba() {
        viewModel = AuthViewModel()
    }

    // Estados iniciales

    @Test
    fun inicialmenteNoExisteSesionActiva() {
        assertNull(viewModel.usuarioLogueado)
    }

    @Test
    fun camposDeLoginInicialmenteVacios() {
        assertEquals("", viewModel.usernameInput)
        assertEquals("", viewModel.passwordInput)
    }

    @Test
    fun inicialmenteNoExisteErrorDeLogin() {
        assertNull(viewModel.errorLogin)
    }

    @Test
    fun dialogoRecuperacionInicialmenteCerrado() {
        assertFalse(viewModel.mostrarDialogoRecuperar)
    }

    @Test
    fun recuperacionInicialmenteSinDatos() {
        assertEquals("", viewModel.recoveryQueryInput)
        assertNull(viewModel.mensajeRecuperacion)
    }

    // Validaciones de inicio de sesión

    @Test
    fun iniciarSesionSinUsuario() {
        viewModel.usernameInput = ""
        viewModel.passwordInput = "Prueba1234"

        assertFalse(viewModel.iniciarSesion())

        assertEquals(
            "El nombre de usuario es obligatorio.",
            viewModel.errorLogin
        )

        assertNull(viewModel.usuarioLogueado)
    }

    @Test
    fun iniciarSesionConUsuarioSoloEspacios() {
        viewModel.usernameInput = "   "
        viewModel.passwordInput = "Prueba1234"

        assertFalse(viewModel.iniciarSesion())

        assertEquals(
            "El nombre de usuario es obligatorio.",
            viewModel.errorLogin
        )
    }

    @Test
    fun iniciarSesionSinPassword() {
        viewModel.usernameInput = "usuario_prueba"
        viewModel.passwordInput = ""

        assertFalse(viewModel.iniciarSesion())

        assertEquals(
            "La contraseña es obligatoria.",
            viewModel.errorLogin
        )
    }

    @Test
    fun iniciarSesionConPasswordSoloEspacios() {
        viewModel.usernameInput = "usuario_prueba"
        viewModel.passwordInput = "   "

        assertFalse(viewModel.iniciarSesion())

        assertEquals(
            "La contraseña es obligatoria.",
            viewModel.errorLogin
        )
    }

    @Test
    fun iniciarSesionConAmbosCamposVacios() {
        assertFalse(viewModel.iniciarSesion())

        assertEquals(
            "El nombre de usuario es obligatorio.",
            viewModel.errorLogin
        )
    }

    @Test
    fun iniciarSesionReemplazaErrorAnterior() {
        viewModel.errorLogin = "Error anterior"
        viewModel.usernameInput = ""

        assertFalse(viewModel.iniciarSesion())

        assertEquals(
            "El nombre de usuario es obligatorio.",
            viewModel.errorLogin
        )
    }

    // Cierre de sesión

    @Test
    fun cerrarSesionLimpiaCredenciales() {
        viewModel.usernameInput = "usuario_prueba"
        viewModel.passwordInput = "Prueba1234"

        viewModel.cerrarSesion()

        assertEquals("", viewModel.usernameInput)
        assertEquals("", viewModel.passwordInput)
        assertNull(viewModel.usuarioLogueado)
    }

    @Test
    fun cerrarSesionLimpiaError() {
        viewModel.errorLogin = "Error de prueba"

        viewModel.cerrarSesion()

        assertNull(viewModel.errorLogin)
    }

    // Recuperación de contraseña

    @Test
    fun abrirDialogoRecuperacion() {
        viewModel.abrirDialogoRecuperar()

        assertTrue(viewModel.mostrarDialogoRecuperar)
    }

    @Test
    fun abrirDialogoLimpiaDatosAnteriores() {
        viewModel.recoveryQueryInput = "usuario_prueba"
        viewModel.mensajeRecuperacion = "Mensaje anterior"

        viewModel.abrirDialogoRecuperar()

        assertEquals("", viewModel.recoveryQueryInput)
        assertNull(viewModel.mensajeRecuperacion)
        assertTrue(viewModel.mostrarDialogoRecuperar)
    }

    @Test
    fun cerrarDialogoRecuperacion() {
        viewModel.abrirDialogoRecuperar()
        viewModel.cerrarDialogoRecuperar()

        assertFalse(viewModel.mostrarDialogoRecuperar)
    }

    @Test
    fun cerrarDialogoLimpiaDatos() {
        viewModel.abrirDialogoRecuperar()

        viewModel.recoveryQueryInput = "usuario_prueba"
        viewModel.mensajeRecuperacion = "Mensaje de prueba"

        viewModel.cerrarDialogoRecuperar()

        assertEquals("", viewModel.recoveryQueryInput)
        assertNull(viewModel.mensajeRecuperacion)
    }

    @Test
    fun recuperacionSinUsuarioOCorreo() {
        viewModel.recoveryQueryInput = ""

        viewModel.enviarSolicitudRecuperacion()

        assertEquals(
            "Ingresa tu usuario o correo electrónico.",
            viewModel.mensajeRecuperacion
        )
    }

    @Test
    fun recuperacionConSoloEspacios() {
        viewModel.recoveryQueryInput = "   "

        viewModel.enviarSolicitudRecuperacion()

        assertEquals(
            "Ingresa tu usuario o correo electrónico.",
            viewModel.mensajeRecuperacion
        )
    }

    @Test
    fun recuperacionReemplazaMensajeAnterior() {
        viewModel.mensajeRecuperacion = "Mensaje anterior"
        viewModel.recoveryQueryInput = ""

        viewModel.enviarSolicitudRecuperacion()

        assertEquals(
            "Ingresa tu usuario o correo electrónico.",
            viewModel.mensajeRecuperacion
        )
    }

    // Preferencias de usuario

    @Test
    fun notificacionesInicialmenteActivas() {
        assertTrue(viewModel.notificacionesActivas)
    }

    @Test
    fun desactivarNotificaciones() {
        viewModel.notificacionesActivas = false

        assertFalse(viewModel.notificacionesActivas)
    }

    @Test
    fun reactivarNotificaciones() {
        viewModel.notificacionesActivas = false
        viewModel.notificacionesActivas = true

        assertTrue(viewModel.notificacionesActivas)
    }

    @Test
    fun temaInicialEsSistema() {
        assertEquals(
            OpcionTema.SISTEMA,
            viewModel.opcionTema
        )
    }

    @Test
    fun cambiarTemaClaro() {
        viewModel.opcionTema = OpcionTema.CLARO

        assertEquals(
            OpcionTema.CLARO,
            viewModel.opcionTema
        )
    }

    @Test
    fun cambiarTemaOscuro() {
        viewModel.opcionTema = OpcionTema.OSCURO

        assertEquals(
            OpcionTema.OSCURO,
            viewModel.opcionTema
        )
    }

    @Test
    fun restaurarTemaSistema() {
        viewModel.opcionTema = OpcionTema.OSCURO
        viewModel.opcionTema = OpcionTema.SISTEMA

        assertEquals(
            OpcionTema.SISTEMA,
            viewModel.opcionTema
        )
    }
    // Entorno controlado de autenticación

    private fun conEstadoUsuarios(
        cargados: Boolean,
        error: Boolean,
        prueba: () -> Unit
    ) {
        val campoCargados = AuthRepository::class.java
            .getDeclaredField("usuariosCargados\$delegate")

        val campoError = AuthRepository::class.java
            .getDeclaredField("errorCargaUsuarios\$delegate")

        campoCargados.isAccessible = true
        campoError.isAccessible = true

        @Suppress("UNCHECKED_CAST")
        val estadoCargados =
            campoCargados.get(AuthRepository)
                    as MutableState<Boolean>

        @Suppress("UNCHECKED_CAST")
        val estadoError =
            campoError.get(AuthRepository)
                    as MutableState<Boolean>

        val cargadosAnterior = estadoCargados.value
        val errorAnterior = estadoError.value

        val usuarios = AuthRepository.obtenerUsuarios()
                as MutableList<Usuario>

        val respaldoUsuarios = usuarios.toList()

        try {
            estadoCargados.value = cargados
            estadoError.value = error

            usuarios.clear()

            usuarios.add(
                Usuario(
                    username = "usuario_test",
                    password = "Prueba1234",
                    nombreCompleto = "Usuario de Prueba",
                    rol = "Vendedor",
                    email = "prueba@example.com"
                )
            )

            prueba()

        } finally {
            usuarios.clear()
            usuarios.addAll(respaldoUsuarios)

            estadoCargados.value = cargadosAnterior
            estadoError.value = errorAnterior
        }
    }

    // Autenticación con usuarios cargados

    @Test
    fun iniciarSesionConCredencialesCorrectas() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = "Prueba1234"

            assertTrue(viewModel.iniciarSesion())

            assertEquals(
                "usuario_test",
                viewModel.usuarioLogueado?.username
            )

            assertNull(viewModel.errorLogin)
        }
    }

    @Test
    fun inicioSesionLimpiaCredenciales() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = "Prueba1234"

            assertTrue(viewModel.iniciarSesion())

            assertEquals("", viewModel.usernameInput)
            assertEquals("", viewModel.passwordInput)
        }
    }

    @Test
    fun iniciarSesionConUsuarioMayusculas() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "USUARIO_TEST"
            viewModel.passwordInput = "Prueba1234"

            assertTrue(viewModel.iniciarSesion())
        }
    }

    @Test
    fun iniciarSesionConEspaciosEnUsuario() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "  usuario_test  "
            viewModel.passwordInput = "Prueba1234"

            assertTrue(viewModel.iniciarSesion())
        }
    }

    @Test
    fun iniciarSesionConPasswordIncorrecta() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = "Incorrecta123"

            assertFalse(viewModel.iniciarSesion())
            assertNull(viewModel.usuarioLogueado)

            assertEquals(
                "Usuario o contraseña incorrectos.",
                viewModel.errorLogin
            )
        }
    }

    @Test
    fun iniciarSesionConUsuarioInexistente() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "no_existe"
            viewModel.passwordInput = "Prueba1234"

            assertFalse(viewModel.iniciarSesion())
            assertNull(viewModel.usuarioLogueado)

            assertEquals(
                "Usuario o contraseña incorrectos.",
                viewModel.errorLogin
            )
        }
    }

    @Test
    fun iniciarSesionConPasswordYEspacios() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = " Prueba1234 "

            assertFalse(viewModel.iniciarSesion())
        }
    }

    @Test
    fun iniciarSesionMientrasCarganUsuarios() {
        conEstadoUsuarios(false, false) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = "Prueba1234"

            assertFalse(viewModel.iniciarSesion())

            assertEquals(
                "Cargando usuarios. Espere un momento.",
                viewModel.errorLogin
            )
        }
    }

    @Test
    fun iniciarSesionConErrorDeCarga() {
        conEstadoUsuarios(false, true) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = "Prueba1234"

            assertFalse(viewModel.iniciarSesion())

            assertEquals(
                "No se pudieron cargar los usuarios. Reinicia la aplicación.",
                viewModel.errorLogin
            )
        }
    }

    @Test
    fun cerrarSesionActiva() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = "Prueba1234"

            assertTrue(viewModel.iniciarSesion())
            assertNotNull(viewModel.usuarioLogueado)

            viewModel.cerrarSesion()

            assertNull(viewModel.usuarioLogueado)
            assertNull(viewModel.errorLogin)
            assertEquals("", viewModel.usernameInput)
            assertEquals("", viewModel.passwordInput)
        }
    }

    @Test
    fun inicioSesionCorrectoEliminaErrorAnterior() {
        conEstadoUsuarios(true, false) {

            viewModel.usernameInput = "usuario_test"
            viewModel.passwordInput = "Incorrecta"

            assertFalse(viewModel.iniciarSesion())
            assertNotNull(viewModel.errorLogin)

            viewModel.passwordInput = "Prueba1234"

            assertTrue(viewModel.iniciarSesion())
            assertNull(viewModel.errorLogin)
        }
    }

    // Recuperación con estados del repositorio

    @Test
    fun recuperacionConUsuarioValido() {
        conEstadoUsuarios(true, false) {

            viewModel.recoveryQueryInput = "usuario_test"

            viewModel.enviarSolicitudRecuperacion()

            assertTrue(
                viewModel.mensajeRecuperacion
                    ?.contains("Contacta al administrador")
                        == true
            )
        }
    }

    @Test
    fun recuperacionConCorreoValido() {
        conEstadoUsuarios(true, false) {

            viewModel.recoveryQueryInput =
                "prueba@example.com"

            viewModel.enviarSolicitudRecuperacion()

            assertTrue(
                viewModel.mensajeRecuperacion
                    ?.contains("Contacta al administrador")
                        == true
            )
        }
    }

    @Test
    fun recuperacionNoRevelaExistenciaDeUsuarios() {
        conEstadoUsuarios(true, false) {

            viewModel.recoveryQueryInput = "usuario_test"
            viewModel.enviarSolicitudRecuperacion()

            val mensajeUsuarioExistente =
                viewModel.mensajeRecuperacion

            viewModel.recoveryQueryInput = "no_existe"
            viewModel.enviarSolicitudRecuperacion()

            assertNotNull(mensajeUsuarioExistente)

            assertEquals(
                mensajeUsuarioExistente,
                viewModel.mensajeRecuperacion
            )
        }
    }

    @Test
    fun recuperacionMientrasCarganUsuarios() {
        conEstadoUsuarios(false, false) {

            viewModel.recoveryQueryInput = "usuario_test"

            viewModel.enviarSolicitudRecuperacion()

            assertEquals(
                "Cargando usuarios. Espere un momento.",
                viewModel.mensajeRecuperacion
            )
        }
    }

    @Test
    fun recuperacionConErrorDeCarga() {
        conEstadoUsuarios(false, true) {

            viewModel.recoveryQueryInput = "usuario_test"

            viewModel.enviarSolicitudRecuperacion()

            assertEquals(
                "No se pudieron cargar los usuarios. Reinicia la aplicación.",
                viewModel.mensajeRecuperacion
            )
        }
    }
}