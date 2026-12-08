package com.blorex.appcappucare.utils

object ValidadorUsuario {

    fun validar(
        username: String,
        password: String,
        nombre: String,
        email: String,
        rol: String,
        categoria: String,
        telefono: String,
        direccion: String,
        bodega: String,
        usuarioDuplicado: Boolean = false,
        conservarPassword: Boolean = false
    ): String? {

        if (username.isBlank()) {
            return "El nombre de usuario es obligatorio."
        }

        if (!username.trim().matches(
                Regex("[a-zA-Z0-9._-]{3,30}")
            )
        ) {
            return "El usuario debe tener entre 3 y 30 caracteres válidos."
        }

        if (usuarioDuplicado) {
            return "Ya existe un usuario con ese nombre."
        }

        if (!conservarPassword) {
            if (password.isBlank()) {
                return "La contraseña es obligatoria."
            }

            if (password.length < 8) {
                return "La contraseña debe tener al menos 8 caracteres."
            }
        }

        if (nombre.isBlank()) {
            return "El nombre completo es obligatorio."
        }

        if (email.isBlank()) {
            return "El correo electrónico es obligatorio."
        }

        if (!email.trim().matches(
                Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
            )
        ) {
            return "Ingrese un correo electrónico válido."
        }

        if (rol !in listOf(
                "TI",
                "Administrador",
                "Gerente de Tienda",
                "Vendedor"
            )
        ) {
            return "Seleccione un rol válido."
        }

        if (categoria !in listOf(
                "Sistemas / TI",
                "Administración General",
                "Gerencia de Tienda",
                "Ventas y Mostrador"
            )
        ) {
            return "Seleccione una categoría de cargo válida."
        }

        if (telefono.isBlank()) {
            return "El teléfono es obligatorio."
        }

        if (!telefono.trim().matches(
                Regex("\\+?[0-9 ()-]{8,20}")
            ) || telefono.count { it.isDigit() } !in 8..15
        ) {
            return "Ingrese un número de teléfono válido."
        }

        if (direccion.isBlank()) {
            return "La dirección es obligatoria."
        }

        if (bodega.isBlank()) {
            return "La ubicación de bodega es obligatoria."
        }

        return null
    }
}