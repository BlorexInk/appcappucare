package com.blorex.appcappucare.utils

object ValidadorCheckout {

    fun validar(
        nombreComprador: String,
        telefono: String,
        email: String,
        tipoComprobante: String,
        rutEmpresa: String,
        razonSocial: String,
        esEnvioDomicilio: Boolean,
        regionChile: String,
        comunaChile: String,
        direccionEnvio: String,
        metodoPago: String
    ): String? {

        if (nombreComprador.isBlank()) {
            return "Ingresa el nombre del comprador."
        }

        if (telefono.isBlank()) {
            return "Ingresa un número de teléfono."
        }

        val telefonoLimpio = telefono.trim()

        if (!telefonoLimpio.matches(Regex("\\+?[0-9 ()-]{8,20}")) ||
            telefonoLimpio.count { it.isDigit() } !in 8..15
        ) {
            return "Ingresa un número de teléfono válido."
        }

        if (email.isBlank()) {
            return "Ingresa un correo electrónico."
        }

        if (!email.trim().matches(
                Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
            )
        ) {
            return "Ingresa un correo electrónico válido."
        }

        if (tipoComprobante !in listOf("Boleta", "Factura")) {
            return "Selecciona un tipo de comprobante válido."
        }

        if (tipoComprobante == "Factura") {

            if (rutEmpresa.isBlank()) {
                return "Ingresa el RUT de la empresa."
            }

            if (!validarRut(rutEmpresa)) {
                return "Ingresa un RUT de empresa válido."
            }

            if (razonSocial.isBlank()) {
                return "Ingresa la razón social de la empresa."
            }
        }

        if (esEnvioDomicilio) {

            if (regionChile.isBlank()) {
                return "Selecciona una región."
            }

            if (comunaChile.isBlank()) {
                return "Selecciona una comuna."
            }

            if (direccionEnvio.isBlank()) {
                return "Ingresa la dirección de despacho."
            }
        }

        if (metodoPago !in listOf(
                "Webpay / Transbank",
                "Transferencia Bancaria",
                "Efectivo / Mostrador"
            )
        ) {
            return "Selecciona un método de pago válido."
        }

        return null
    }

    fun validarRut(rut: String): Boolean {

        val limpio = rut.trim()
            .replace(".", "")
            .replace("-", "")
            .uppercase()

        if (!limpio.matches(Regex("[0-9]{7,8}[0-9K]"))) {
            return false
        }

        val cuerpo = limpio.dropLast(1)
        val digitoVerificador = limpio.last()

        if (cuerpo.all { it == '0' }) {
            return false
        }

        var suma = 0
        var multiplicador = 2

        for (digito in cuerpo.reversed()) {

            suma += digito.digitToInt() * multiplicador

            multiplicador++

            if (multiplicador > 7) {
                multiplicador = 2
            }
        }

        val resultado = 11 - (suma % 11)

        val digitoEsperado = when (resultado) {
            11 -> '0'
            10 -> 'K'
            else -> resultado.digitToChar()
        }

        return digitoVerificador == digitoEsperado
    }
}