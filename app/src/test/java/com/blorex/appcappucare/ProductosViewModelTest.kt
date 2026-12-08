package com.blorex.appcappucare

import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.viewmodel.ProductosViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Test
import com.blorex.appcappucare.repository.sync.ModoConexion
import com.blorex.appcappucare.repository.sync.SyncBackendRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain

@OptIn(ExperimentalCoroutinesApi::class)
class ProductosViewModelTest {

    private var modoAnterior = ModoConexion.OFFLINE_ROOM

    private lateinit var viewModel: ProductosViewModel

    private lateinit var inventario: MutableList<Producto>
    private lateinit var respaldoInventario: List<Producto>

    private val producto1 = Producto(
        codigo = "MED-001",
        nombre = "Paracetamol",
        descripcion = "Medicamento de prueba",
        valor = 2500.0,
        cantidadDisponible = 20,
        unidadMedida = "Caja",
        nivelMinimo = 5,
        estadoStock = EstadoStock.DISPONIBLE
    )

    private val producto2 = Producto(
        codigo = "MED-002",
        nombre = "Ibuprofeno",
        valor = 3500.0,
        cantidadDisponible = 3,
        unidadMedida = "Caja",
        nivelMinimo = 5,
        estadoStock = EstadoStock.STOCK_BAJO
    )

    private val producto3 = Producto(
        codigo = "INS-001",
        nombre = "Jeringa",
        valor = 500.0,
        cantidadDisponible = 0,
        unidadMedida = "Unidad",
        nivelMinimo = 5,
        estadoStock = EstadoStock.AGOTADO
    )

    @Before
    fun prepararPrueba() {

        Dispatchers.setMain(UnconfinedTestDispatcher())

        modoAnterior = SyncBackendRepository.modoConexion

        SyncBackendRepository.modoConexion =
            ModoConexion.OFFLINE_ROOM
        viewModel = ProductosViewModel()

        inventario =
            ProductosRepository.getProductosFicticios()
                    as MutableList<Producto>

        respaldoInventario = inventario.toList()

        inventario.clear()

        inventario.addAll(
            listOf(producto1, producto2, producto3)
        )
    }

    @After
    fun finalizarPrueba() {
        try {
            inventario.clear()
            inventario.addAll(respaldoInventario)

            SyncBackendRepository.modoConexion =
                modoAnterior
        } finally {
            Dispatchers.resetMain()
        }
    }

    // Estados iniciales

    @Test
    fun busquedaInicialmenteVacia() {
        assertEquals("", viewModel.busqueda)
    }

    @Test
    fun formularioInicialmenteCerrado() {
        assertFalse(viewModel.mostrarDialogoFormulario)
    }

    @Test
    fun inicialmenteNoHayProductoEnEdicion() {
        assertNull(viewModel.productoEnEdicion)
    }

    @Test
    fun dialogoEliminarInicialmenteCerrado() {
        assertFalse(viewModel.mostrarDialogoEliminar)
    }

    @Test
    fun inicialmenteNoHayProductoAEliminar() {
        assertNull(viewModel.productoAEliminar)
    }

    @Test
    fun inicialmenteNoHayMensajeDeError() {
        assertNull(viewModel.mensajeError)
    }

    // Búsqueda de productos

    @Test
    fun busquedaVaciaRetornaTodosLosProductos() {
        viewModel.busqueda = ""

        assertEquals(3, viewModel.productos.size)
    }

    @Test
    fun busquedaSoloEspaciosRetornaTodosLosProductos() {
        viewModel.busqueda = "   "

        assertEquals(3, viewModel.productos.size)
    }

    @Test
    fun buscarProductoPorNombreCompleto() {
        viewModel.busqueda = "Paracetamol"

        assertEquals(
            listOf(producto1),
            viewModel.productos
        )
    }

    @Test
    fun buscarProductoPorNombreParcial() {
        viewModel.busqueda = "para"

        assertEquals(
            listOf(producto1),
            viewModel.productos
        )
    }

    @Test
    fun buscarProductoIgnoraMayusculas() {
        viewModel.busqueda = "IBUPROFENO"

        assertEquals(
            listOf(producto2),
            viewModel.productos
        )
    }

    @Test
    fun buscarProductoPorCodigoCompleto() {
        viewModel.busqueda = "INS-001"

        assertEquals(
            listOf(producto3),
            viewModel.productos
        )
    }

    @Test
    fun buscarProductoPorCodigoParcial() {
        viewModel.busqueda = "MED"

        assertEquals(
            listOf(producto1, producto2),
            viewModel.productos
        )
    }

    @Test
    fun buscarCodigoIgnoraMayusculas() {
        viewModel.busqueda = "med-002"

        assertEquals(
            listOf(producto2),
            viewModel.productos
        )
    }

    @Test
    fun buscarProductoInexistente() {
        viewModel.busqueda = "No existe"

        assertTrue(viewModel.productos.isEmpty())
    }

    @Test
    fun limpiarBusquedaRecuperaInventarioCompleto() {
        viewModel.busqueda = "Jeringa"

        assertEquals(1, viewModel.productos.size)

        viewModel.busqueda = ""

        assertEquals(3, viewModel.productos.size)
    }

    @Test
    fun buscarConInventarioVacio() {
        inventario.clear()

        viewModel.busqueda = "Paracetamol"

        assertTrue(viewModel.productos.isEmpty())
    }

    // Formulario de productos

    @Test
    fun abrirFormularioNuevo() {
        viewModel.abrirFormularioNuevo()

        assertTrue(viewModel.mostrarDialogoFormulario)
        assertNull(viewModel.productoEnEdicion)
    }

    @Test
    fun abrirFormularioNuevoLimpiaErrorAnterior() {
        viewModel.mensajeError = "Error anterior"

        viewModel.abrirFormularioNuevo()

        assertNull(viewModel.mensajeError)
    }

    @Test
    fun abrirFormularioNuevoLimpiaProductoEnEdicion() {
        viewModel.abrirFormularioEditar(producto1)

        viewModel.abrirFormularioNuevo()

        assertNull(viewModel.productoEnEdicion)
        assertTrue(viewModel.mostrarDialogoFormulario)
    }

    @Test
    fun abrirFormularioEditar() {
        viewModel.abrirFormularioEditar(producto1)

        assertTrue(viewModel.mostrarDialogoFormulario)

        assertEquals(
            producto1,
            viewModel.productoEnEdicion
        )
    }

    @Test
    fun abrirFormularioEditarLimpiaErrorAnterior() {
        viewModel.mensajeError = "Error anterior"

        viewModel.abrirFormularioEditar(producto2)

        assertNull(viewModel.mensajeError)
    }

    @Test
    fun cambiarProductoEnEdicion() {
        viewModel.abrirFormularioEditar(producto1)
        viewModel.abrirFormularioEditar(producto2)

        assertEquals(
            producto2,
            viewModel.productoEnEdicion
        )
    }

    @Test
    fun cerrarFormularioLimpiaEstados() {
        viewModel.abrirFormularioEditar(producto1)

        viewModel.mensajeError = "Error de prueba"

        viewModel.cerrarFormulario()

        assertFalse(viewModel.mostrarDialogoFormulario)
        assertNull(viewModel.productoEnEdicion)
        assertNull(viewModel.mensajeError)
    }

    // Confirmación de eliminación

    @Test
    fun solicitarEliminacionDeProducto() {
        viewModel.solicitarEliminacion(producto1)

        assertTrue(viewModel.mostrarDialogoEliminar)

        assertEquals(
            producto1,
            viewModel.productoAEliminar
        )
    }

    @Test
    fun cancelarEliminacionDeProducto() {
        viewModel.solicitarEliminacion(producto1)

        viewModel.cancelarEliminacion()

        assertFalse(viewModel.mostrarDialogoEliminar)
        assertNull(viewModel.productoAEliminar)

        assertTrue(inventario.contains(producto1))
    }

    @Test
    fun cambiarProductoSeleccionadoParaEliminar() {
        viewModel.solicitarEliminacion(producto1)
        viewModel.solicitarEliminacion(producto2)

        assertEquals(
            producto2,
            viewModel.productoAEliminar
        )
    }

    @Test
    fun confirmarEliminacionSinProductoSeleccionado() {
        viewModel.confirmarEliminacion()

        assertFalse(viewModel.mostrarDialogoEliminar)
        assertNull(viewModel.productoAEliminar)

        assertEquals(3, inventario.size)
    }

    // Validaciones del formulario

    @Test
    fun guardarProductoSinCodigo() {
        val resultado = viewModel.guardarProducto(
            codigo = "",
            nombre = "Producto de prueba",
            cantidadDisponible = 10,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertFalse(resultado)

        assertEquals(
            "Todos los campos son obligatorios",
            viewModel.mensajeError
        )
    }

    @Test
    fun guardarProductoSinNombre() {
        val resultado = viewModel.guardarProducto(
            codigo = "TEST-001",
            nombre = "",
            cantidadDisponible = 10,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertFalse(resultado)

        assertEquals(
            "Todos los campos son obligatorios",
            viewModel.mensajeError
        )
    }

    @Test
    fun guardarProductoSinUnidadDeMedida() {
        val resultado = viewModel.guardarProducto(
            codigo = "TEST-001",
            nombre = "Producto de prueba",
            cantidadDisponible = 10,
            unidadMedida = "",
            nivelMinimo = 5
        )

        assertFalse(resultado)

        assertEquals(
            "Todos los campos son obligatorios",
            viewModel.mensajeError
        )
    }

    @Test
    fun guardarProductoConCamposSoloEspacios() {
        val resultado = viewModel.guardarProducto(
            codigo = "   ",
            nombre = "   ",
            cantidadDisponible = 10,
            unidadMedida = "   ",
            nivelMinimo = 5
        )

        assertFalse(resultado)
        assertNotNull(viewModel.mensajeError)
    }

    @Test
    fun guardadoInvalidoMantieneFormularioAbierto() {
        viewModel.abrirFormularioNuevo()

        val resultado = viewModel.guardarProducto(
            codigo = "",
            nombre = "Producto de prueba",
            cantidadDisponible = 10,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertFalse(resultado)
        assertTrue(viewModel.mostrarDialogoFormulario)
    }

    @Test
    fun guardadoInvalidoNoModificaInventario() {
        val respaldo = inventario.toList()

        viewModel.guardarProducto(
            codigo = "",
            nombre = "",
            cantidadDisponible = 10,
            unidadMedida = "",
            nivelMinimo = 5
        )

        assertEquals(respaldo, inventario.toList())
    }
    // Creación de productos

    @Test
    fun guardarProductoNuevoCorrectamente() {
        viewModel.abrirFormularioNuevo()

        val resultado = viewModel.guardarProducto(
            codigo = "TEST-001",
            nombre = "Producto nuevo",
            cantidadDisponible = 20,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertTrue(resultado)
        assertEquals(4, inventario.size)

        assertTrue(
            inventario.any { it.codigo == "TEST-001" }
        )

        assertFalse(viewModel.mostrarDialogoFormulario)
        assertNull(viewModel.mensajeError)
    }

    @Test
    fun guardarProductoNormalizaCodigo() {
        val resultado = viewModel.guardarProducto(
            codigo = "  test-002  ",
            nombre = "Producto nuevo",
            cantidadDisponible = 20,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertTrue(resultado)

        assertTrue(
            inventario.any { it.codigo == "TEST-002" }
        )
    }

    @Test
    fun guardarProductoEliminaEspaciosDelNombreYUnidad() {
        assertTrue(
            viewModel.guardarProducto(
                codigo = "TEST-003",
                nombre = "  Producto nuevo  ",
                cantidadDisponible = 20,
                unidadMedida = "  Caja  ",
                nivelMinimo = 5
            )
        )

        val producto = inventario.first {
            it.codigo == "TEST-003"
        }

        assertEquals("Producto nuevo", producto.nombre)
        assertEquals("Caja", producto.unidadMedida)
    }

    @Test
    fun guardarProductoConCodigoDuplicado() {
        viewModel.abrirFormularioNuevo()

        val resultado = viewModel.guardarProducto(
            codigo = "MED-001",
            nombre = "Producto duplicado",
            cantidadDisponible = 10,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertFalse(resultado)

        assertEquals(
            "Ya existe un producto con el código MED-001",
            viewModel.mensajeError
        )

        assertEquals(3, inventario.size)
        assertTrue(viewModel.mostrarDialogoFormulario)
    }

    @Test
    fun guardarCodigoDuplicadoEnMinusculas() {
        val resultado = viewModel.guardarProducto(
            codigo = "med-001",
            nombre = "Producto duplicado",
            cantidadDisponible = 10,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertFalse(resultado)
        assertEquals(3, inventario.size)
    }

    @Test
    fun guardarCodigoDuplicadoConEspacios() {
        val resultado = viewModel.guardarProducto(
            codigo = "  MED-001  ",
            nombre = "Producto duplicado",
            cantidadDisponible = 10,
            unidadMedida = "Unidad",
            nivelMinimo = 5
        )

        assertFalse(resultado)
        assertEquals(3, inventario.size)
    }

    // Estados de stock

    @Test
    fun guardarProductoConStockDisponible() {
        assertTrue(
            viewModel.guardarProducto(
                "TEST-004",
                "Producto disponible",
                20,
                "Unidad",
                5
            )
        )

        val producto = inventario.first {
            it.codigo == "TEST-004"
        }

        assertEquals(
            EstadoStock.DISPONIBLE,
            producto.estadoStock
        )
    }

    @Test
    fun guardarProductoConStockBajo() {
        assertTrue(
            viewModel.guardarProducto(
                "TEST-005",
                "Producto con stock bajo",
                3,
                "Unidad",
                5
            )
        )

        val producto = inventario.first {
            it.codigo == "TEST-005"
        }

        assertEquals(
            EstadoStock.STOCK_BAJO,
            producto.estadoStock
        )
    }

    @Test
    fun guardarProductoConStockIgualAlMinimo() {
        assertTrue(
            viewModel.guardarProducto(
                "TEST-006",
                "Producto en nivel mínimo",
                5,
                "Unidad",
                5
            )
        )

        val producto = inventario.first {
            it.codigo == "TEST-006"
        }

        assertEquals(
            EstadoStock.STOCK_BAJO,
            producto.estadoStock
        )
    }

    @Test
    fun guardarProductoAgotado() {
        assertTrue(
            viewModel.guardarProducto(
                "TEST-007",
                "Producto agotado",
                0,
                "Unidad",
                5
            )
        )

        val producto = inventario.first {
            it.codigo == "TEST-007"
        }

        assertEquals(
            EstadoStock.AGOTADO,
            producto.estadoStock
        )
    }

    // Actualización de productos

    @Test
    fun actualizarProductoExistente() {
        viewModel.abrirFormularioEditar(producto1)

        val resultado = viewModel.guardarProducto(
            codigo = "MED-001",
            nombre = "Paracetamol actualizado",
            cantidadDisponible = 30,
            unidadMedida = "Caja",
            nivelMinimo = 10
        )

        assertTrue(resultado)

        val actualizado = inventario.first {
            it.codigo == "MED-001"
        }

        assertEquals(
            "Paracetamol actualizado",
            actualizado.nombre
        )

        assertEquals(30, actualizado.cantidadDisponible)
        assertEquals(10, actualizado.nivelMinimo)
        assertEquals(3, inventario.size)
    }

    @Test
    fun actualizarProductoRecalculaEstadoStock() {
        viewModel.abrirFormularioEditar(producto1)

        assertTrue(
            viewModel.guardarProducto(
                "MED-001",
                "Paracetamol",
                0,
                "Caja",
                5
            )
        )

        val actualizado = inventario.first {
            it.codigo == "MED-001"
        }

        assertEquals(
            EstadoStock.AGOTADO,
            actualizado.estadoStock
        )
    }

    @Test
    fun actualizarProductoCierraFormulario() {
        viewModel.abrirFormularioEditar(producto1)

        assertTrue(
            viewModel.guardarProducto(
                "MED-001",
                "Paracetamol actualizado",
                25,
                "Caja",
                5
            )
        )

        assertFalse(viewModel.mostrarDialogoFormulario)
        assertNull(viewModel.productoEnEdicion)
        assertNull(viewModel.mensajeError)
    }

    @Test
    fun actualizarProductoInexistente() {
        val inexistente = producto1.copy(
            codigo = "NO-EXISTE"
        )

        viewModel.abrirFormularioEditar(inexistente)

        val resultado = viewModel.guardarProducto(
            "NO-EXISTE",
            "Producto inexistente",
            20,
            "Caja",
            5
        )

        assertFalse(resultado)

        assertEquals(
            "No se pudo actualizar el producto",
            viewModel.mensajeError
        )

        assertTrue(viewModel.mostrarDialogoFormulario)
        assertEquals(3, inventario.size)
    }

    @Test
    fun guardadoCorrectoLimpiaErrorAnterior() {
        viewModel.abrirFormularioNuevo()

        viewModel.mensajeError = "Error anterior"

        assertTrue(
            viewModel.guardarProducto(
                "TEST-008",
                "Producto nuevo",
                20,
                "Unidad",
                5
            )
        )

        assertNull(viewModel.mensajeError)
    }

    // Eliminación sin base de datos inicializada

    @Test
    fun confirmarEliminacionSinBaseDeDatos() {
        viewModel.solicitarEliminacion(producto1)

        viewModel.confirmarEliminacion()

        assertFalse(viewModel.mostrarDialogoEliminar)
        assertNull(viewModel.productoAEliminar)

        assertTrue(
            inventario.any { it.codigo == "MED-001" }
        )

        assertEquals(3, inventario.size)
    }
}