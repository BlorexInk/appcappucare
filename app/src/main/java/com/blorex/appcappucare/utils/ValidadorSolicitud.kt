package com.blorex.appcappucare.utils

object ValidadorSolicitud {

    fun validar(
        asunto: String,
        detalle: String
    ): String? {

        if (asunto.isBlank()) {
            return "El asunto es obligatorio."
        }

        if (asunto.trim().length < 5) {
            return "El asunto debe tener al menos 5 caracteres."
        }

        if (asunto.trim().length > 100) {
            return "El asunto no puede superar los 100 caracteres."
        }

        if (detalle.isBlank()) {
            return "El detalle de la solicitud es obligatorio."
        }

        if (detalle.trim().length < 10) {
            return "El detalle debe tener al menos 10 caracteres."
        }

        if (detalle.trim().length > 1000) {
            return "El detalle no puede superar los 1000 caracteres."
        }

        return null
    }
}