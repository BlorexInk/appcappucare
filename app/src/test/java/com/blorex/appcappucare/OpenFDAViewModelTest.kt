package com.blorex.appcappucare

import com.blorex.appcappucare.network.DatosOpenFDA
import com.blorex.appcappucare.repository.api.OpenFDARepository
import com.blorex.appcappucare.repository.api.ResultadoOpenFDA
import com.blorex.appcappucare.viewmodel.OpenFDAViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*

@OptIn(ExperimentalCoroutinesApi::class)
class OpenFDAViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var repository: OpenFDARepository
    private lateinit var viewModel: OpenFDAViewModel

    private val medicamento = DatosOpenFDA(
        nombreComercial = listOf("Tylenol"),
        nombreGenerico = listOf("Acetaminophen"),
        fabricante = listOf("Fabricante de prueba"),
        tipoProducto = listOf("HUMAN OTC DRUG")
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        repository = mock(OpenFDARepository::class.java)
        viewModel = OpenFDAViewModel(repository)
    }

    @After
    fun finalizar() {
        Dispatchers.resetMain()
    }

    @Test
    fun estadoInicialBusquedaVacia() {
        assertEquals("", viewModel.busqueda)
    }

    @Test
    fun estadoInicialSinCarga() {
        assertFalse(viewModel.cargando)
    }

    @Test
    fun estadoInicialSinMedicamentos() {
        assertTrue(viewModel.medicamentos.isEmpty())
    }

    @Test
    fun estadoInicialSinErrores() {
        assertNull(viewModel.mensajeError)
    }

    @Test
    fun actualizarBusquedaModificaTexto() {
        viewModel.actualizarBusqueda("Paracetamol")

        assertEquals("Paracetamol", viewModel.busqueda)
    }

    @Test
    fun actualizarBusquedaEliminaErrorAnterior() {
        viewModel.buscarMedicamento()

        assertNotNull(viewModel.mensajeError)

        viewModel.actualizarBusqueda("Ibuprofen")

        assertNull(viewModel.mensajeError)
    }

    @Test
    fun buscarSinTextoMuestraError() {
        viewModel.buscarMedicamento()

        assertEquals(
            "Ingresa el nombre de un medicamento.",
            viewModel.mensajeError
        )

        assertFalse(viewModel.cargando)
        verifyNoInteractions(repository)
    }

    @Test
    fun buscarSoloEspaciosMuestraError() {
        viewModel.actualizarBusqueda("   ")
        viewModel.buscarMedicamento()

        assertNotNull(viewModel.mensajeError)
        assertFalse(viewModel.cargando)
        verifyNoInteractions(repository)
    }

    @Test
    fun busquedaExitosaDevuelveMedicamentos() =
        runTest(dispatcher) {

            `when`(repository.buscar("Paracetamol"))
                .thenReturn(
                    ResultadoOpenFDA.Exito(
                        listOf(medicamento)
                    )
                )

            viewModel.actualizarBusqueda("Paracetamol")
            viewModel.buscarMedicamento()

            advanceUntilIdle()

            assertEquals(
                listOf(medicamento),
                viewModel.medicamentos
            )

            assertNull(viewModel.mensajeError)
            assertFalse(viewModel.cargando)
        }

    @Test
    fun busquedaEliminaEspaciosExtremos() =
        runTest(dispatcher) {

            `when`(repository.buscar("Aspirin"))
                .thenReturn(
                    ResultadoOpenFDA.Exito(
                        listOf(medicamento)
                    )
                )

            viewModel.actualizarBusqueda("  Aspirin  ")
            viewModel.buscarMedicamento()

            advanceUntilIdle()

            verify(repository).buscar("Aspirin")
        }

    @Test
    fun busquedaActivaIndicadorDeCarga() =
        runTest(dispatcher) {

            `when`(repository.buscar("Paracetamol"))
                .thenReturn(
                    ResultadoOpenFDA.Exito(
                        listOf(medicamento)
                    )
                )

            viewModel.actualizarBusqueda("Paracetamol")
            viewModel.buscarMedicamento()

            assertTrue(viewModel.cargando)

            advanceUntilIdle()

            assertFalse(viewModel.cargando)
        }

    @Test
    fun busquedaConErrorMuestraMensaje() =
        runTest(dispatcher) {

            `when`(repository.buscar("Desconocido"))
                .thenReturn(
                    ResultadoOpenFDA.Error(
                        "No se encontraron medicamentos."
                    )
                )

            viewModel.actualizarBusqueda("Desconocido")
            viewModel.buscarMedicamento()

            advanceUntilIdle()

            assertEquals(
                "No se encontraron medicamentos.",
                viewModel.mensajeError
            )

            assertTrue(viewModel.medicamentos.isEmpty())
            assertFalse(viewModel.cargando)
        }

    @Test
    fun errorDeConexionDesactivaCarga() =
        runTest(dispatcher) {

            `when`(repository.buscar("Aspirin"))
                .thenReturn(
                    ResultadoOpenFDA.Error(
                        "Error de conexión"
                    )
                )

            viewModel.actualizarBusqueda("Aspirin")
            viewModel.buscarMedicamento()

            advanceUntilIdle()

            assertFalse(viewModel.cargando)
            assertEquals(
                "Error de conexión",
                viewModel.mensajeError
            )
        }

    @Test
    fun evitaBusquedasSimultaneas() =
        runTest(dispatcher) {

            `when`(repository.buscar("Paracetamol"))
                .thenReturn(
                    ResultadoOpenFDA.Exito(
                        listOf(medicamento)
                    )
                )

            viewModel.actualizarBusqueda("Paracetamol")

            viewModel.buscarMedicamento()
            viewModel.buscarMedicamento()

            advanceUntilIdle()

            verify(repository, times(1))
                .buscar("Paracetamol")
        }

    @Test
    fun nuevaBusquedaEliminaResultadosAnteriores() =
        runTest(dispatcher) {

            `when`(repository.buscar("Paracetamol"))
                .thenReturn(
                    ResultadoOpenFDA.Exito(
                        listOf(medicamento)
                    )
                )

            `when`(repository.buscar("Aspirin"))
                .thenReturn(
                    ResultadoOpenFDA.Error(
                        "Sin resultados"
                    )
                )

            viewModel.actualizarBusqueda("Paracetamol")
            viewModel.buscarMedicamento()
            advanceUntilIdle()

            assertFalse(viewModel.medicamentos.isEmpty())

            viewModel.actualizarBusqueda("Aspirin")
            viewModel.buscarMedicamento()

            assertTrue(viewModel.medicamentos.isEmpty())

            advanceUntilIdle()

            assertEquals(
                "Sin resultados",
                viewModel.mensajeError
            )
        }

    @Test
    fun limpiarBusquedaRestableceEstado() =
        runTest(dispatcher) {

            `when`(repository.buscar("Paracetamol"))
                .thenReturn(
                    ResultadoOpenFDA.Exito(
                        listOf(medicamento)
                    )
                )

            viewModel.actualizarBusqueda("Paracetamol")
            viewModel.buscarMedicamento()
            advanceUntilIdle()

            viewModel.limpiarBusqueda()

            assertEquals("", viewModel.busqueda)
            assertTrue(viewModel.medicamentos.isEmpty())
            assertNull(viewModel.mensajeError)
            assertFalse(viewModel.cargando)
        }

    @Test
    fun limpiarBusquedaEliminaError() {
        viewModel.buscarMedicamento()

        assertNotNull(viewModel.mensajeError)

        viewModel.limpiarBusqueda()

        assertNull(viewModel.mensajeError)
        assertEquals("", viewModel.busqueda)
    }

    @Test
    fun limpiarBusquedaDuranteCargaNoModificaEstado() =
        runTest(dispatcher) {

            `when`(repository.buscar("Paracetamol"))
                .thenReturn(
                    ResultadoOpenFDA.Exito(
                        listOf(medicamento)
                    )
                )

            viewModel.actualizarBusqueda("Paracetamol")
            viewModel.buscarMedicamento()

            viewModel.limpiarBusqueda()

            assertEquals(
                "Paracetamol",
                viewModel.busqueda
            )

            assertTrue(viewModel.cargando)

            advanceUntilIdle()

            assertFalse(viewModel.cargando)
            assertFalse(viewModel.medicamentos.isEmpty())
        }
}
