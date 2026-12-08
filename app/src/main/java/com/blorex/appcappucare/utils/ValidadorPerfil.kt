package com.blorex.appcappucare.utils

object ValidadorPerfil {

    fun validar(
        nombre: String,
        telefono: String,
        direccion: String,
        bodega: String
    ): String? {

        if (nombre.isBlank()) {
            return "El nombre completo es obligatorio."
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