package com.blorex.appcappucare

import com.blorex.appcappucare.model.Medicamento
import com.blorex.appcappucare.model.RespuestaMedicamento
import com.blorex.appcappucare.model.RespuestaListaMedicamentos
import com.blorex.appcappucare.network.ApiMedicamentos
import com.blorex.appcappucare.repository.MedicamentosRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class MedicamentosRepositoryTest {

    private val medicamentoA = Medicamento(
        codigo = "MED-001",
        nombre = "Paracetamol",
        principioActivo = "Paracetamol",
        concentracion = "500 mg",
        laboratorio = "Laboratorio de Prueba",
        stock = 50
    )

    private val medicamentoB = Medicamento(
        codigo = "MED-002",
        nombre = "Ibuprofeno",
        principioActivo = "Ibuprofeno",
        concentracion = "400 mg",
        laboratorio = "Laboratorio de Prueba",
        stock = 30
    )

    private class ApiMedicamentosFake(
        private val medicamento: Medicamento,
        private val medicamentos: List<Medicamento> = emptyList(),
        private val error: IOException? = null
    ) : ApiMedicamentos {

        var ultimoCodigoConsultado: String? = null
        var consultasPorCodigo = 0
        var consultasListado = 0

        override suspend fun buscarMedicamento(
            codigo: String
        ): RespuestaMedicamento {

            consultasPorCodigo++
            ultimoCodigoConsultado = codigo

            error?.let { throw it }

            return RespuestaMedicamento(medicamento)
        }

        override suspend fun obtenerMedicamentos():
                RespuestaListaMedicamentos {

            consultasListado++

            error?.let { throw it }

            return RespuestaListaMedicamentos(medicamentos)
        }
    }

    private suspend fun comprobarCodigoInvalido(
        codigo: String
    ) {
        val api = ApiMedicamentosFake(medicamentoA)
        val repo = MedicamentosRepository(api)

        try {
            repo.buscarPorCodigo(codigo)
            fail("Debió rechazar un código vacío")
        } catch (e: IllegalArgumentException) {
            assertEquals(
                "El código del medicamento no puede estar vacío",
                e.message
            )
        }

        assertEquals(0, api.consultasPorCodigo)
        assertNull(api.ultimoCodigoConsultado)
    }

    // Validación de códigos

    @Test
    fun codigoVacioEsRechazadoAntesDeConsultarServidor() =
        runBlocking {
            comprobarCodigoInvalido("  ")
        }

    @Test
    fun cadenaVaciaEsRechazada() = runBlocking {
        comprobarCodigoInvalido("")
    }

    @Test
    fun codigoConTabulacionesEsRechazado() = runBlocking {
        comprobarCodigoInvalido("\t\n")
    }

    // Búsqueda de medicamentos

    @Test
    fun buscarMedicamentoCorrectamente() = runBlocking {
        val api = ApiMedicamentosFake(medicamentoA)
        val repo = MedicamentosRepository(api)

        val resultado = repo.buscarPorCodigo("MED-001")

        assertEquals(medicamentoA, resultado)
        assertEquals("MED-001", api.ultimoCodigoConsultado)
        assertEquals(1, api.consultasPorCodigo)
    }

    @Test
    fun eliminarEspaciosSobrantesDelCodigo() = runBlocking {
        val api = ApiMedicamentosFake(medicamentoA)
        val repo = MedicamentosRepository(api)

        val resultado = repo.buscarPorCodigo("  MED-001  ")

        assertEquals(medicamentoA, resultado)
        assertEquals("MED-001", api.ultimoCodigoConsultado)
        assertEquals(1, api.consultasPorCodigo)
    }

    @Test
    fun conservarMayusculasYMinusculasDelCodigo() = runBlocking {
        val api = ApiMedicamentosFake(medicamentoA)
        val repo = MedicamentosRepository(api)

        repo.buscarPorCodigo("Med-001")

        assertEquals("Med-001", api.ultimoCodigoConsultado)
        assertEquals(1, api.consultasPorCodigo)
    }

    // Listado de medicamentos

    @Test
    fun obtenerTodosLosMedicamentos() = runBlocking {
        val listaEsperada = listOf(
            medicamentoA,
            medicamentoB
        )

        val api = ApiMedicamentosFake(
            medicamento = medicamentoA,
            medicamentos = listaEsperada
        )

        val repo = MedicamentosRepository(api)

        val resultado = repo.obtenerTodos()

        assertEquals(2, resultado.size)
        assertEquals(listaEsperada, resultado)
        assertEquals(1, api.consultasListado)
    }

    @Test
    fun obtenerListaVaciaDeMedicamentos() = runBlocking {
        val api = ApiMedicamentosFake(
            medicamento = medicamentoA,
            medicamentos = emptyList()
        )

        val repo = MedicamentosRepository(api)

        assertTrue(repo.obtenerTodos().isEmpty())
        assertEquals(1, api.consultasListado)
    }

    // Errores de conexión

    @Test
    fun propagarErrorDeConexionAlBuscar() = runBlocking {
        val error = IOException("Servidor no disponible")

        val api = ApiMedicamentosFake(
            medicamento = medicamentoA,
            error = error
        )

        val repo = MedicamentosRepository(api)

        try {
            repo.buscarPorCodigo("MED-001")
            fail("Debió producirse un error de conexión")
        } catch (e: IOException) {
            assertSame(error, e)
        }

        assertEquals(1, api.consultasPorCodigo)
    }

    @Test
    fun propagarErrorDeConexionAlObtenerTodos() = runBlocking {
        val error = IOException("Servidor no disponible")

        val api = ApiMedicamentosFake(
            medicamento = medicamentoA,
            error = error
        )

        val repo = MedicamentosRepository(api)

        try {
            repo.obtenerTodos()
            fail("Debió producirse un error de conexión")
        } catch (e: IOException) {
            assertSame(error, e)
        }

        assertEquals(1, api.consultasListado)
    }
}