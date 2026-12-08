package com.blorex.appcappucare

import android.content.Context
import androidx.room.Room
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.dao.ProductoDao
import com.blorex.appcappucare.room.entities.ProductoEntity
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductosRepositoryRoomTest {

    private lateinit var context: Context
    private lateinit var db: AppRoomDatabase
    private lateinit var dao: ProductoDao

    @Before
    fun preparar() {
        context = RuntimeEnvironment.getApplication()

        db = Room.inMemoryDatabaseBuilder(
            context,
            AppRoomDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()

        dao = db.productoDao()
    }

    @After
    fun finalizar() {
        if (::db.isInitialized) {
            db.close()
        }
    }

    private fun crearProducto(
        codigo: String = "ROOM-001"
    ): Producto {
        return Producto(
            codigo = codigo,
            nombre = "Producto de prueba",
            descripcion = "Descripcion de prueba",
            valor = 2500.50,
            cantidadDisponible = 20,
            unidadMedida = "Caja",
            nivelMinimo = 5,
            estadoStock = EstadoStock.DISPONIBLE,
            imagenes = listOf(
                "imagen1.jpg",
                "imagen2.jpg"
            )
        )
    }

    // Conversion de entidades

    @Test
    fun convertirProductoAEntidad() {
        val producto = crearProducto()
        val entidad = ProductoEntity.fromDomainModel(producto)

        assertEquals(producto.codigo, entidad.codigo)
        assertEquals(producto.nombre, entidad.nombre)
        assertEquals(producto.descripcion, entidad.descripcion)
        assertEquals(producto.valor, entidad.valor, 0.001)
        assertEquals(
            producto.cantidadDisponible,
            entidad.cantidadDisponible
        )
        assertEquals(producto.unidadMedida, entidad.unidadMedida)
        assertEquals(producto.nivelMinimo, entidad.nivelMinimo)
        assertEquals("DISPONIBLE", entidad.estadoStock)
        assertEquals("imagen1.jpg;imagen2.jpg", entidad.imagenes)
    }

    @Test
    fun convertirEntidadAProducto() {
        val producto = crearProducto()

        val resultado = ProductoEntity
            .fromDomainModel(producto)
            .toDomainModel()

        assertEquals(producto, resultado)
    }

    @Test
    fun convertirProductoSinImagenes() {
        val producto = crearProducto().copy(
            imagenes = emptyList()
        )

        val entidad = ProductoEntity.fromDomainModel(producto)

        assertEquals("", entidad.imagenes)
        assertTrue(entidad.toDomainModel().imagenes.isEmpty())
    }

    @Test
    fun convertirImagenesEnBlanco() {
        val entidad = ProductoEntity(
            codigo = "ROOM-002",
            nombre = "Prueba",
            imagenes = "   "
        )

        assertTrue(entidad.toDomainModel().imagenes.isEmpty())
    }

    @Test
    fun convertirProductoConUnaImagen() {
        val producto = crearProducto().copy(
            imagenes = listOf("foto.jpg")
        )

        val resultado = ProductoEntity
            .fromDomainModel(producto)
            .toDomainModel()

        assertEquals(listOf("foto.jpg"), resultado.imagenes)
    }

    @Test
    fun convertirEstadoStockBajo() {
        val producto = crearProducto().copy(
            estadoStock = EstadoStock.STOCK_BAJO
        )

        val resultado = ProductoEntity
            .fromDomainModel(producto)
            .toDomainModel()

        assertEquals(EstadoStock.STOCK_BAJO, resultado.estadoStock)
    }

    @Test
    fun convertirEstadoAgotado() {
        val producto = crearProducto().copy(
            estadoStock = EstadoStock.AGOTADO
        )

        val resultado = ProductoEntity
            .fromDomainModel(producto)
            .toDomainModel()

        assertEquals(EstadoStock.AGOTADO, resultado.estadoStock)
    }

    @Test
    fun estadoInvalidoUtilizaDisponible() {
        val entidad = ProductoEntity(
            codigo = "ROOM-003",
            nombre = "Prueba",
            estadoStock = "ESTADO_INVALIDO"
        )

        assertEquals(
            EstadoStock.DISPONIBLE,
            entidad.toDomainModel().estadoStock
        )
    }

    @Test
    fun entidadUtilizaValoresPredeterminados() {
        val entidad = ProductoEntity(
            codigo = "ROOM-004",
            nombre = "Prueba"
        )

        assertEquals("", entidad.descripcion)
        assertEquals(0.0, entidad.valor, 0.001)
        assertEquals(0, entidad.cantidadDisponible)
        assertEquals("un", entidad.unidadMedida)
        assertEquals(10, entidad.nivelMinimo)
        assertEquals("DISPONIBLE", entidad.estadoStock)
        assertEquals("", entidad.imagenes)
    }

    // Persistencia real mediante Room

    @Test
    fun baseDeDatosInicialmenteVacia() {
        assertTrue(dao.obtenerTodos().isEmpty())
    }

    @Test
    fun guardarProductoEnRoom() {
        val producto = crearProducto()

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        val resultado = dao.obtenerTodos()

        assertEquals(1, resultado.size)
        assertEquals(producto, resultado.first().toDomainModel())
    }

    @Test
    fun guardarMultiplesProductos() {
        val productos = listOf(
            crearProducto("ROOM-001"),
            crearProducto("ROOM-002"),
            crearProducto("ROOM-003")
        )

        dao.guardarTodos(
            productos.map {
                ProductoEntity.fromDomainModel(it)
            }
        )

        assertEquals(3, dao.obtenerTodos().size)

        assertEquals(
            productos.map { it.codigo }.toSet(),
            dao.obtenerTodos().map { it.codigo }.toSet()
        )
    }

    @Test
    fun actualizarProductoExistente() {
        val producto = crearProducto()

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        val actualizado = producto.copy(
            nombre = "Producto actualizado",
            valor = 4500.0,
            cantidadDisponible = 35
        )

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(actualizado)
        )

        val resultado = dao.obtenerTodos()

        assertEquals(1, resultado.size)
        assertEquals(
            actualizado,
            resultado.first().toDomainModel()
        )
    }

    @Test
    fun codigoDuplicadoReemplazaRegistro() {
        val producto = crearProducto()

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(
                producto.copy(nombre = "Nuevo nombre")
            )
        )

        assertEquals(1, dao.obtenerTodos().size)
        assertEquals(
            "Nuevo nombre",
            dao.obtenerTodos().first().nombre
        )
    }

    @Test
    fun eliminarProductoExistente() {
        val producto = crearProducto()

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        dao.eliminarPorCodigo(producto.codigo)

        assertTrue(dao.obtenerTodos().isEmpty())
    }

    @Test
    fun eliminarProductoInexistenteConservaRegistros() {
        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(crearProducto())
        )

        dao.eliminarPorCodigo("NO-EXISTE")

        assertEquals(1, dao.obtenerTodos().size)
    }

    @Test
    fun eliminarProductoConservaLosDemas() {
        dao.guardarTodos(
            listOf(
                ProductoEntity.fromDomainModel(
                    crearProducto("ROOM-001")
                ),
                ProductoEntity.fromDomainModel(
                    crearProducto("ROOM-002")
                )
            )
        )

        dao.eliminarPorCodigo("ROOM-001")

        val resultado = dao.obtenerTodos()

        assertEquals(1, resultado.size)
        assertEquals("ROOM-002", resultado.first().codigo)
    }

    @Test
    fun conservarPrecioDecimal() {
        val producto = crearProducto().copy(
            valor = 1999.75
        )

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        assertEquals(
            1999.75,
            dao.obtenerTodos().first().valor,
            0.001
        )
    }

    @Test
    fun conservarFotografiasLocalesYRemotas() {
        val imagenes = listOf(
            "file:///imagenes/foto.jpg",
            "content://imagenes/producto",
            "https://example.com/foto.jpg"
        )

        val producto = crearProducto().copy(
            imagenes = imagenes
        )

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        assertEquals(
            imagenes,
            dao.obtenerTodos().first().toDomainModel().imagenes
        )
    }

    @Test
    fun conservarEstadoDeStockAgotado() {
        val producto = crearProducto().copy(
            cantidadDisponible = 0,
            estadoStock = EstadoStock.AGOTADO
        )

        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(producto)
        )

        val resultado = dao.obtenerTodos()
            .first()
            .toDomainModel()

        assertEquals(0, resultado.cantidadDisponible)
        assertEquals(EstadoStock.AGOTADO, resultado.estadoStock)
    }

    @Test
    fun guardarListaVaciaNoModificaInventario() {
        dao.guardarOActualizar(
            ProductoEntity.fromDomainModel(crearProducto())
        )

        dao.guardarTodos(emptyList())

        assertEquals(1, dao.obtenerTodos().size)
    }
}
