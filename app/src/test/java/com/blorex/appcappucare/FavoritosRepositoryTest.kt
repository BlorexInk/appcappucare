package com.blorex.appcappucare

import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.repository.FavoritosRepository
import com.blorex.appcappucare.repository.ProductosRepository
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritosRepositoryTest {

    private val codigoA = "TEST-FAV-001"
    private val codigoB = "TEST-FAV-002"

    private val productoA = Producto(
        codigo = codigoA,
        nombre = "Producto Favorito A",
        valor = 2500.0,
        cantidadDisponible = 20,
        unidadMedida = "Unidad",
        nivelMinimo = 5,
        estadoStock = EstadoStock.DISPONIBLE
    )

    private val productoB = productoA.copy(
        codigo = codigoB,
        nombre = "Producto Favorito B"
    )

    @Before
    fun prepararPrueba() {
        limpiarFavoritos()
    }

    @After
    fun finalizarPrueba() {
        limpiarFavoritos()
    }

    private fun limpiarFavoritos() {
        FavoritosRepository.eliminarFavorito(codigoA)
        FavoritosRepository.eliminarFavorito(codigoB)
    }

    // Agregar favoritos

    @Test
    fun agregarProductoAFavoritos() {
        FavoritosRepository.agregarFavorito(codigoA)

        assertTrue(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    @Test
    fun agregarMultiplesFavoritos() {
        FavoritosRepository.agregarFavorito(codigoA)
        FavoritosRepository.agregarFavorito(codigoB)

        assertTrue(
            FavoritosRepository.esFavorito(codigoA)
        )

        assertTrue(
            FavoritosRepository.esFavorito(codigoB)
        )
    }

    @Test
    fun agregarFavoritoDuplicado() {
        FavoritosRepository.agregarFavorito(codigoA)
        FavoritosRepository.agregarFavorito(codigoA)

        FavoritosRepository.eliminarFavorito(codigoA)

        assertFalse(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    @Test
    fun agregarFavoritoNormalizaCodigo() {
        FavoritosRepository.agregarFavorito(
            "  test-fav-001  "
        )

        assertTrue(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    // Consultar favoritos

    @Test
    fun consultarProductoNoFavorito() {
        assertFalse(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    @Test
    fun consultarFavoritoEnMinusculas() {
        FavoritosRepository.agregarFavorito(codigoA)

        assertTrue(
            FavoritosRepository.esFavorito("test-fav-001")
        )
    }

    @Test
    fun consultarFavoritoConEspacios() {
        FavoritosRepository.agregarFavorito(codigoA)

        assertTrue(
            FavoritosRepository.esFavorito("  TEST-FAV-001  ")
        )
    }

    // Eliminar favoritos

    @Test
    fun eliminarFavoritoExistente() {
        FavoritosRepository.agregarFavorito(codigoA)
        FavoritosRepository.eliminarFavorito(codigoA)

        assertFalse(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    @Test
    fun eliminarFavoritoInexistente() {
        FavoritosRepository.agregarFavorito(codigoA)
        FavoritosRepository.eliminarFavorito(codigoB)

        assertTrue(
            FavoritosRepository.esFavorito(codigoA)
        )

        assertFalse(
            FavoritosRepository.esFavorito(codigoB)
        )
    }

    @Test
    fun eliminarFavoritoNormalizaCodigo() {
        FavoritosRepository.agregarFavorito(codigoA)

        FavoritosRepository.eliminarFavorito(
            "  test-fav-001  "
        )

        assertFalse(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    // Alternar favoritos

    @Test
    fun toggleAgregaFavorito() {
        FavoritosRepository.toggleFavorito(codigoA)

        assertTrue(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    @Test
    fun toggleEliminaFavorito() {
        FavoritosRepository.agregarFavorito(codigoA)
        FavoritosRepository.toggleFavorito(codigoA)

        assertFalse(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    @Test
    fun toggleRepetidoRestauraEstadoOriginal() {
        repeat(4) {
            FavoritosRepository.toggleFavorito(codigoA)
        }

        assertFalse(
            FavoritosRepository.esFavorito(codigoA)
        )
    }

    // Filtrar productos favoritos

    @Test
    fun obtenerProductosFavoritosFiltraCorrectamente() {
        val productos = ProductosRepository
            .getProductosFicticios() as MutableList<Producto>

        val originales = productos.toList()

        try {
            productos.clear()
            productos.addAll(listOf(productoA, productoB))

            FavoritosRepository.agregarFavorito(codigoA)

            val resultado =
                FavoritosRepository.obtenerProductosFavoritos()

            assertEquals(
                listOf(productoA),
                resultado
            )
        } finally {
            productos.clear()
            productos.addAll(originales)
        }
    }

    @Test
    fun obtenerFavoritosSinProductosCoincidentes() {
        val productos = ProductosRepository
            .getProductosFicticios() as MutableList<Producto>

        val originales = productos.toList()

        try {
            productos.clear()
            productos.add(productoB)

            FavoritosRepository.agregarFavorito(codigoA)

            assertTrue(
                FavoritosRepository
                    .obtenerProductosFavoritos()
                    .isEmpty()
            )
        } finally {
            productos.clear()
            productos.addAll(originales)
        }
    }
}