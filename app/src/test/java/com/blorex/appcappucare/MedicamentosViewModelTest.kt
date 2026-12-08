package com.blorex.appcappucare

import com.blorex.appcappucare.model.Medicamento
import com.blorex.appcappucare.repository.MedicamentosRepository
import com.blorex.appcappucare.viewmodel.MedicamentosViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.advanceUntilIdle
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Test
import org.mockito.Mockito.*
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MedicamentosViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var repositorio: MedicamentosRepository
    private lateinit var viewModel: MedicamentosViewModel

    private val medicamento = Medicamento(
        codigo = "MED-001",
        nombre = "Paracetamol",
        principioActivo = "Paracetamol",
        concentracion = "500 mg",
        laboratorio = "Laboratorio de prueba",
        stock = 20
    )

    @Before
    fun prepararPrueba() {
        Dispatchers.setMain(dispatcher)

        repositorio = mock(
            MedicamentosRepository::class.java
        )

        viewModel = MedicamentosViewModel(repositorio)
    }

    @After
    fun finalizarPrueba() {
        Dispatchers.resetMain()
    }

    private fun errorHttp(codigo: Int): HttpException {
        return HttpException(
            Response.error<Any>(
                codigo,
                "Error de prueba".toResponseBody()
            )
        )
    }

    // Estados iniciales

    @Test
    fun inicialmenteNoHayMedicamento() {
        assertNull(viewModel.medicamentoEncontrado)
    }

    @Test
    fun inicialmenteNoEstaCargando() {
        assertFalse(viewModel.cargando)
    }

    @Test
    fun inicialmenteNoHayError() {
        assertNull(viewModel.mensajeError)
    }

    // Validaciones

    @Test
    fun buscarConCodigoVacio() = runTest(dispatcher) {
        viewModel.buscarMedicamento("")

        assertEquals(
            "El código no puede estar vacío",
            viewModel.mensajeError
        )

        assertNull(viewModel.medicamentoEncontrado)
        assertFalse(viewModel.cargando)

        verifyNoInteractions(repositorio)
    }

    @Test
    fun buscarConCodigoSoloEspacios() = runTest(dispatcher) {
        viewModel.buscarMedicamento("   ")

        assertEquals(
            "El código no puede estar vacío",
            viewModel.mensajeError
        )

        verifyNoInteractions(repositorio)
    }

    // Consultas exitosas

    @Test
    fun buscarMedicamentoCorrectamente() = runTest(dispatcher) {
        `when`(
            repositorio.buscarPorCodigo("MED-001")
        ).thenReturn(medicamento)

        viewModel.buscarMedicamento("MED-001")

        advanceUntilIdle()

        assertEquals(
            medicamento,
            viewModel.medicamentoEncontrado
        )

        assertNull(viewModel.mensajeError)
        assertFalse(viewModel.cargando)
    }

    @Test
    fun buscarMedicamentoEliminaEspaciosDelCodigo() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenReturn(medicamento)

            viewModel.buscarMedicamento("  MED-001  ")

            advanceUntilIdle()

            verify(repositorio)
                .buscarPorCodigo("MED-001")

            assertEquals(
                medicamento,
                viewModel.medicamentoEncontrado
            )
        }

    @Test
    fun buscarMedicamentoConservaDatosRecibidos() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenReturn(medicamento)

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            val resultado =
                viewModel.medicamentoEncontrado

            assertNotNull(resultado)
            assertEquals("MED-001", resultado?.codigo)
            assertEquals("Paracetamol", resultado?.nombre)
            assertEquals("500 mg", resultado?.concentracion)
            assertEquals(20, resultado?.stock)
        }

    // Manejo de errores

    @Test
    fun buscarMedicamentoNoEncontrado404() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("NO-EXISTE")
            ).thenThrow(errorHttp(404))

            viewModel.buscarMedicamento("NO-EXISTE")

            advanceUntilIdle()

            assertEquals(
                "Medicamento no encontrado en la base de datos",
                viewModel.mensajeError
            )

            assertNull(viewModel.medicamentoEncontrado)
            assertFalse(viewModel.cargando)
        }

    @Test
    fun buscarMedicamentoConError500() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenThrow(errorHttp(500))

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertEquals(
                "Error del servidor: 500",
                viewModel.mensajeError
            )

            assertNull(viewModel.medicamentoEncontrado)
            assertFalse(viewModel.cargando)
        }

    @Test
    fun buscarMedicamentoConError503() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenThrow(errorHttp(503))

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertEquals(
                "Error del servidor: 503",
                viewModel.mensajeError
            )

            assertFalse(viewModel.cargando)
        }

    @Test
    fun buscarMedicamentoSinConexion() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenAnswer {
                throw IOException("Sin conexión")
            }

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertEquals(
                "No se pudo conectar con el servidor Spring Boot",
                viewModel.mensajeError
            )

            assertNull(viewModel.medicamentoEncontrado)
            assertFalse(viewModel.cargando)
        }

    @Test
    fun buscarMedicamentoConErrorInesperado() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenThrow(
                IllegalStateException("Error inesperado")
            )

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertEquals(
                "Ocurrió un error al consultar el medicamento",
                viewModel.mensajeError
            )

            assertFalse(viewModel.cargando)
        }

    @Test
    fun cancelarConsultaLiberaEstadoDeCarga() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenThrow(
                CancellationException("Consulta cancelada")
            )

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertFalse(viewModel.cargando)
            assertNull(viewModel.mensajeError)
            assertNull(viewModel.medicamentoEncontrado)
        }

    // Limpieza de resultados

    @Test
    fun limpiarBusquedaEliminaMedicamento() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenReturn(medicamento)

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertNotNull(viewModel.medicamentoEncontrado)

            viewModel.limpiarBusqueda()

            assertNull(viewModel.medicamentoEncontrado)
            assertNull(viewModel.mensajeError)
        }

    @Test
    fun limpiarBusquedaEliminaMensajeDeError() {
        viewModel.buscarMedicamento("")

        assertNotNull(viewModel.mensajeError)

        viewModel.limpiarBusqueda()

        assertNull(viewModel.mensajeError)
        assertNull(viewModel.medicamentoEncontrado)
    }

    @Test
    fun nuevaBusquedaExitosaEliminaErrorAnterior() =
        runTest(dispatcher) {

            viewModel.buscarMedicamento("")

            assertNotNull(viewModel.mensajeError)

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenReturn(medicamento)

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertNull(viewModel.mensajeError)

            assertEquals(
                medicamento,
                viewModel.medicamentoEncontrado
            )
        }

    @Test
    fun nuevaBusquedaFallidaEliminaResultadoAnterior() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenReturn(medicamento)

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            assertNotNull(viewModel.medicamentoEncontrado)

            `when`(
                repositorio.buscarPorCodigo("NO-EXISTE")
            ).thenThrow(errorHttp(404))

            viewModel.buscarMedicamento("NO-EXISTE")

            advanceUntilIdle()

            assertNull(viewModel.medicamentoEncontrado)
            assertNotNull(viewModel.mensajeError)
        }

    @Test
    fun codigoVacioEliminaResultadoAnterior() =
        runTest(dispatcher) {

            `when`(
                repositorio.buscarPorCodigo("MED-001")
            ).thenReturn(medicamento)

            viewModel.buscarMedicamento("MED-001")

            advanceUntilIdle()

            viewModel.buscarMedicamento("")

            assertNull(viewModel.medicamentoEncontrado)

            assertEquals(
                "El código no puede estar vacío",
                viewModel.mensajeError
            )
        }
}