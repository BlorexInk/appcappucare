package com.blorex.appcappucare

import com.blorex.appcappucare.utils.ValidadorCheckout
import org.junit.Assert.*
import org.junit.Test

class ValidadorCheckoutTest {

    private fun validar(
        nombre: String = "Cliente de Prueba",
        telefono: String = "+56 9 1234 5678",
        email: String = "prueba@example.com",
        comprobante: String = "Boleta",
        rut: String = "12.345.678-5",
        razonSocial: String = "Empresa de Prueba",
        envio: Boolean = false,
        region: String = "Región Metropolitana",
        comuna: String = "Santiago",
        direccion: String = "Av. Principal 123",
        pago: String = "Efectivo / Mostrador"
    ): String? {
        return ValidadorCheckout.validar(
            nombreComprador = nombre,
            telefono = telefono,
            email = email,
            tipoComprobante = comprobante,
            rutEmpresa = rut,
            razonSocial = razonSocial,
            esEnvioDomicilio = envio,
            regionChile = region,
            comunaChile = comuna,
            direccionEnvio = direccion,
            metodoPago = pago
        )
    }

    @Test
    fun boletaValida() {
        assertNull(validar())
    }

    @Test
    fun nombreVacio() {
        assertEquals(
            "Ingresa el nombre del comprador.",
            validar(nombre = "")
        )
    }

    @Test
    fun nombreSoloEspacios() {
        assertNotNull(validar(nombre = "   "))
    }

    @Test
    fun telefonoVacio() {
        assertEquals(
            "Ingresa un número de teléfono.",
            validar(telefono = "")
        )
    }

    @Test
    fun telefonoConLetras() {
        assertNotNull(validar(telefono = "abcdefgh"))
    }

    @Test
    fun telefonoDemasiadoCorto() {
        assertNotNull(validar(telefono = "123"))
    }

    @Test
    fun telefonoConPocosDigitos() {
        assertNotNull(validar(telefono = "1234----"))
    }

    @Test
    fun telefonoDemasiadosDigitos() {
        assertNotNull(
            validar(telefono = "1234567890123456")
        )
    }

    @Test
    fun telefonoNacionalValido() {
        assertNull(validar(telefono = "912345678"))
    }

    @Test
    fun telefonoConFormatoValido() {
        assertNull(validar(telefono = "+56 (9) 1234-5678"))
    }

    @Test
    fun emailVacio() {
        assertEquals(
            "Ingresa un correo electrónico.",
            validar(email = "")
        )
    }

    @Test
    fun emailSinArroba() {
        assertNotNull(validar(email = "correo123"))
    }

    @Test
    fun emailSinDominio() {
        assertNotNull(validar(email = "cliente@"))
    }

    @Test
    fun emailSinExtension() {
        assertNotNull(validar(email = "cliente@empresa"))
    }

    @Test
    fun emailConEspaciosExternos() {
        assertNull(
            validar(email = " prueba@example.com ")
        )
    }

    @Test
    fun comprobanteInvalido() {
        assertEquals(
            "Selecciona un tipo de comprobante válido.",
            validar(comprobante = "Recibo")
        )
    }

    @Test
    fun facturaValida() {
        assertNull(validar(comprobante = "Factura"))
    }

    @Test
    fun facturaSinRut() {
        assertEquals(
            "Ingresa el RUT de la empresa.",
            validar(comprobante = "Factura", rut = "")
        )
    }

    @Test
    fun facturaConRutInvalido() {
        assertEquals(
            "Ingresa un RUT de empresa válido.",
            validar(
                comprobante = "Factura",
                rut = "12.345.678-0"
            )
        )
    }

    @Test
    fun facturaSinRazonSocial() {
        assertEquals(
            "Ingresa la razón social de la empresa.",
            validar(
                comprobante = "Factura",
                razonSocial = ""
            )
        )
    }

    @Test
    fun boletaSinDatosEmpresa() {
        assertNull(
            validar(rut = "", razonSocial = "")
        )
    }

    @Test
    fun despachoValido() {
        assertNull(validar(envio = true))
    }

    @Test
    fun despachoSinRegion() {
        assertEquals(
            "Selecciona una región.",
            validar(envio = true, region = "")
        )
    }

    @Test
    fun despachoSinComuna() {
        assertEquals(
            "Selecciona una comuna.",
            validar(envio = true, comuna = "")
        )
    }

    @Test
    fun despachoSinDireccion() {
        assertEquals(
            "Ingresa la dirección de despacho.",
            validar(envio = true, direccion = "")
        )
    }

    @Test
    fun retiroSinDatosDespacho() {
        assertNull(
            validar(
                envio = false,
                region = "",
                comuna = "",
                direccion = ""
            )
        )
    }

    @Test
    fun pagoWebpay() {
        assertNull(validar(pago = "Webpay / Transbank"))
    }

    @Test
    fun pagoTransferencia() {
        assertNull(validar(pago = "Transferencia Bancaria"))
    }

    @Test
    fun pagoEfectivo() {
        assertNull(validar(pago = "Efectivo / Mostrador"))
    }

    @Test
    fun metodoPagoInvalido() {
        assertEquals(
            "Selecciona un método de pago válido.",
            validar(pago = "Desconocido")
        )
    }

    @Test
    fun rutConFormatoValido() {
        assertTrue(
            ValidadorCheckout.validarRut("12.345.678-5")
        )
    }

    @Test
    fun rutSinFormatoValido() {
        assertTrue(
            ValidadorCheckout.validarRut("123456785")
        )
    }

    @Test
    fun rutConEspaciosExternos() {
        assertTrue(
            ValidadorCheckout.validarRut(" 12.345.678-5 ")
        )
    }

    @Test
    fun rutConDigitoK() {
        assertTrue(
            ValidadorCheckout.validarRut("10.000.013-K")
        )
    }

    @Test
    fun rutConKMinuscula() {
        assertTrue(
            ValidadorCheckout.validarRut("10.000.013-k")
        )
    }

    @Test
    fun rutConDigitoCero() {
        assertTrue(
            ValidadorCheckout.validarRut("10.000.004-0")
        )
    }

    @Test
    fun rutDeSieteDigitos() {
        assertTrue(
            ValidadorCheckout.validarRut("1.234.567-4")
        )
    }

    @Test
    fun rutConDigitoIncorrecto() {
        assertFalse(
            ValidadorCheckout.validarRut("12.345.678-9")
        )
    }

    @Test
    fun rutVacio() {
        assertFalse(ValidadorCheckout.validarRut(""))
    }

    @Test
    fun rutConLetrasInvalidas() {
        assertFalse(
            ValidadorCheckout.validarRut("AB.CDE.FGH-5")
        )
    }

    @Test
    fun rutDemasiadoCorto() {
        assertFalse(
            ValidadorCheckout.validarRut("123-4")
        )
    }

    @Test
    fun rutCompuestoPorCeros() {
        assertFalse(
            ValidadorCheckout.validarRut("00.000.000-0")
        )
    }
}