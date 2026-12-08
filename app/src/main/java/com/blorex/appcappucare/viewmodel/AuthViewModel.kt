package com.blorex.appcappucare.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.repository.AuthRepository
import com.blorex.appcappucare.ui.theme.OpcionTema

/**
 * ViewModel que gestiona la autenticación de usuarios, inicio/cierre de sesión, recuperación de contraseña y preferencias de tema visual.
 */
class AuthViewModel : ViewModel() {

    /** Usuario actualmente autenticado en el sistema (`null` si no hay sesión activa). */
    var usuarioLogueado by mutableStateOf<Usuario?>(null)
        private set

    /** Estado del campo de texto de usuario. */
    var usernameInput by mutableStateOf("")

    /** Estado del campo de texto de contraseña. */
    var passwordInput by mutableStateOf("")

    /** Mensaje de error de inicio de sesión. */
    var errorLogin by mutableStateOf<String?>(null)

    /** Estado de visibilidad del diálogo de recuperación de clave. */
    var mostrarDialogoRecuperar by mutableStateOf(false)
        private set

    /** Campo de búsqueda para recuperación (Usuario o Email). */
    var recoveryQueryInput by mutableStateOf("")

    /** Mensaje de respuesta del proceso de recuperación de contraseña. */
    var mensajeRecuperacion by mutableStateOf<String?>(null)

    /** Opción de configuración de notificaciones de stock activas. */
    var notificacionesActivas by mutableStateOf(true)

    /** Opción seleccionada para el tema visual de la app (SISTEMA, CLARO, OSCURO). */
    var opcionTema by mutableStateOf(OpcionTema.SISTEMA)

    /**
     * Inicia sesión con las credenciales ingresadas.
     *
     * @return `true` si el acceso fue exitoso; `false` si las credenciales son incorrectas.
     */
    fun iniciarSesion(): Boolean {
        errorLogin = null

        if (usernameInput.isBlank()) {
            errorLogin = "El nombre de usuario es obligatorio."
            return false
        }

        if (passwordInput.isBlank()) {
            errorLogin = "La contraseña es obligatoria."
            return false
        }

        if (AuthRepository.errorCargaUsuarios) {
            errorLogin = "No se pudieron cargar los usuarios. Reinicia la aplicación."
            return false
        }

        if (!AuthRepository.usuariosCargados) {
            errorLogin = "Cargando usuarios. Espere un momento."
            return false
        }

        return try {
            val usuario = AuthRepository.autenticar(
                usernameInput.trim(),
                passwordInput
            )

            if (usuario != null) {
                usuarioLogueado = usuario
                errorLogin = null
                usernameInput = ""
                passwordInput = ""
                true
            } else {
                errorLogin = "Usuario o contraseña incorrectos."
                false
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "CappuCareAuth",
                "Error durante el inicio de sesión",
                e
            )

            errorLogin = "No se pudo iniciar sesión. Intente nuevamente."
            false
        }
    }

    /** Cierra la sesión activa y limpia los datos en memoria. */
    fun cerrarSesion() {
        usuarioLogueado = null
        errorLogin = null
        usernameInput = ""
        passwordInput = ""
    }

    /** Abre el cuadro de diálogo para recuperación de contraseña. */
    fun abrirDialogoRecuperar() {
        recoveryQueryInput = ""
        mensajeRecuperacion = null
        mostrarDialogoRecuperar = true
    }

    /** Cierra el diálogo de recuperación de contraseña. */
    fun cerrarDialogoRecuperar() {
        mostrarDialogoRecuperar = false
        recoveryQueryInput = ""
        mensajeRecuperacion = null
    }

    /** Procesa la solicitud de recuperación de contraseña para el correo o usuario ingresado. */
    fun enviarSolicitudRecuperacion() {
        mensajeRecuperacion = null

        val consulta = recoveryQueryInput.trim()

        if (consulta.isBlank()) {
            mensajeRecuperacion =
                "Ingresa tu usuario o correo electrónico."
            return
        }

        if (AuthRepository.errorCargaUsuarios) {
            mensajeRecuperacion =
                "No se pudieron cargar los usuarios. Reinicia la aplicación."
            return
        }

        if (!AuthRepository.usuariosCargados) {
            mensajeRecuperacion =
                "Cargando usuarios. Espere un momento."
            return
        }

        mensajeRecuperacion =
            "¡Información de recuperación! Contacta al administrador del sistema para verificar tu identidad y solicitar el restablecimiento de tu contraseña."
    }
}
