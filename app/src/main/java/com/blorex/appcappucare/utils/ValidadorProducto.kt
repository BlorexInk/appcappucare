package com.blorex.appcappucare.utils

object ValidadorProducto {

    fun validar(
        codigo: String,
        nombre: String,
        valor: String,
        cantidad: String,
        unidadMedida: String,
        nivelMinimo: String,
        codigoDuplicado: Boolean = false
    ): String? {

        if (nombre.isBlank()) {
            return "El nombre del producto es obligatorio."
        }

        if (codigo.isBlank()) {
            return "El código del producto es obligatorio."
        }

        if (codigoDuplicado) {
            return "Ya existe un producto con este código."
        }

        val precio = valor.trim().toDoubleOrNull()

        if (precio == null || !precio.isFinite() || precio < 0) {
            return "Ingrese un precio válido mayor o igual a cero."
        }

        val stock = cantidad.trim().toIntOrNull()

        if (stock == null || stock < 0) {
            return "Ingrese una cantidad de stock válida."
        }

        if (unidadMedida.isBlank()) {
            return "La unidad de medida es obligatoria."
        }

        val minimo = nivelMinimo.trim().toIntOrNull()

        if (minimo == null || minimo < 0) {
            return "Ingrese un nivel mínimo de stock válido."
        }

        return null
    }
}