package com.blorex.appcappucare

import com.blorex.appcappucare.utils.ValidadorProducto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorProductoTest {

    private fun validar(
        codigo: String = "PROD-001",
        nombre: String = "Paracetamol",
        valor: String = "2500",
        cantidad: String = "20",
        unidadMedida: String = "Unidad",
        nivelMinimo: String = "5",
        codigoDuplicado: Boolean = false
    ): String? {
        return ValidadorProducto.validar(
            codigo = codigo,
            nombre = nombre,
            valor = valor,
            cantidad = cantidad,
            unidadMedida = unidadMedida,
            nivelMinimo = nivelMinimo,
            codigoDuplicado = codigoDuplicado
        )
    }

    @Test
    fun productoValido() {
        assertNull(validar())
    }

    @Test
    fun productoValidoConParametrosPredeterminados() {
        assertNull(
            ValidadorProducto.validar(
                codigo = "PROD-001",
                nombre = "Paracetamol",
                valor = "2500",
                cantidad = "20",
                unidadMedida = "Unidad",
                nivelMinimo = "5"
            )
        )
    }

    @Test
    fun nombreVacio() {
        assertEquals(
            "El nombre del producto es obligatorio.",
            validar(nombre = "")
        )
    }

    @Test
    fun nombreConEspacios() {
        assertEquals(
            "El nombre del producto es obligatorio.",
            validar(nombre = "   ")
        )
    }

    @Test
    fun codigoVacio() {
        assertEquals(
            "El código del producto es obligatorio.",
            validar(codigo = "")
        )
    }

    @Test
    fun codigoConEspacios() {
        assertEquals(
            "El código del producto es obligatorio.",
            validar(codigo = "   ")
        )
    }

    @Test
    fun codigoDuplicado() {
        assertEquals(
            "Ya existe un producto con este código.",
            validar(codigoDuplicado = true)
        )
    }

    @Test
    fun precioVacio() {
        assertEquals(
            "Ingrese un precio válido mayor o igual a cero.",
            validar(valor = "")
        )
    }

    @Test
    fun precioNoNumerico() {
        assertEquals(
            "Ingrese un precio válido mayor o igual a cero.",
            validar(valor = "abc")
        )
    }

    @Test
    fun precioNegativo() {
        assertEquals(
            "Ingrese un precio válido mayor o igual a cero.",
            validar(valor = "-100")
        )
    }

    @Test
    fun precioCero() {
        assertNull(validar(valor = "0"))
    }

    @Test
    fun precioDecimal() {
        assertNull(validar(valor = "2500.50"))
    }

    @Test
    fun precioInfinito() {
        assertEquals(
            "Ingrese un precio válido mayor o igual a cero.",
            validar(valor = "Infinity")
        )
    }

    @Test
    fun precioNaN() {
        assertEquals(
            "Ingrese un precio válido mayor o igual a cero.",
            validar(valor = "NaN")
        )
    }

    @Test
    fun stockVacio() {
        assertEquals(
            "Ingrese una cantidad de stock válida.",
            validar(cantidad = "")
        )
    }

    @Test
    fun stockNoNumerico() {
        assertEquals(
            "Ingrese una cantidad de stock válida.",
            validar(cantidad = "abc")
        )
    }

    @Test
    fun stockNegativo() {
        assertEquals(
            "Ingrese una cantidad de stock válida.",
            validar(cantidad = "-5")
        )
    }

    @Test
    fun stockDecimal() {
        assertEquals(
            "Ingrese una cantidad de stock válida.",
            validar(cantidad = "2.5")
        )
    }

    @Test
    fun stockCero() {
        assertNull(validar(cantidad = "0"))
    }

    @Test
    fun unidadMedidaVacia() {
        assertEquals(
            "La unidad de medida es obligatoria.",
            validar(unidadMedida = "")
        )
    }

    @Test
    fun nivelMinimoVacio() {
        assertEquals(
            "Ingrese un nivel mínimo de stock válido.",
            validar(nivelMinimo = "")
        )
    }

    @Test
    fun nivelMinimoNegativo() {
        assertEquals(
            "Ingrese un nivel mínimo de stock válido.",
            validar(nivelMinimo = "-1")
        )
    }

    @Test
    fun nivelMinimoDecimal() {
        assertEquals(
            "Ingrese un nivel mínimo de stock válido.",
            validar(nivelMinimo = "2.5")
        )
    }

    @Test
    fun nivelMinimoCero() {
        assertNull(validar(nivelMinimo = "0"))
    }

    @Test
    fun valoresNumericosConEspacios() {
        assertNull(
            validar(
                valor = " 2500.50 ",
                cantidad = " 20 ",
                nivelMinimo = " 5 "
            )
        )
    }
}