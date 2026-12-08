package com.blorex.appcappucare

import com.blorex.appcappucare.network.*
import com.blorex.appcappucare.repository.api.*
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class OpenFDARepositoryTest {

    private class ApiFalsa(
        private val respuesta: RespuestaOpenFDA =
            RespuestaOpenFDA(emptyList()),
        private val error: Exception? = null
    ) : ApiOpenFDA {

        var ultimaBusqueda = ""
        var ultimoLimite = 0
        var llamadas = 0

        override suspend fun buscarMedicamento(
            busqueda: String,
            limite: Int
        ): RespuestaOpenFDA {
            llamadas++
            ultimaBusqueda = busqueda
            ultimoLimite = limite
            error?.let { throw it }
            return respuesta
        }
    }

    private fun respuestaValida(): RespuestaOpenFDA {
        return RespuestaOpenFDA(
            listOf(
                MedicamentoOpenFDA(
                    DatosOpenFDA(
                        nombreComercial = listOf("Tylenol"),
                        nombreGenerico = listOf("ACETAMINOPHEN"),
                        fabricante = listOf("Fabricante de prueba"),
                        tipoProducto = listOf("HUMAN OTC DRUG")
                    )
                )
            )
        )
    }

    private fun errorHttp(codigo: Int): HttpException {
        return HttpException(
            Response.error<RespuestaOpenFDA>(
                codigo,
                "".toResponseBody()
            )
        )
    }

    @Test
    fun busquedaVaciaEsRechazada() = runBlocking {
        val api = ApiFalsa()
        val resultado = OpenFDARepository(api).buscar("")
        assertTrue(resultado is ResultadoOpenFDA.Error)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun busquedaConEspaciosEsRechazada() = runBlocking {
        val api = ApiFalsa()
        val resultado = OpenFDARepository(api).buscar("   ")
        assertTrue(resultado is ResultadoOpenFDA.Error)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun caracteresInvalidosSonRechazados() = runBlocking {
        val api = ApiFalsa()
        val resultado = OpenFDARepository(api).buscar("@#$%")
        assertTrue(resultado is ResultadoOpenFDA.Error)
        assertEquals(0, api.llamadas)
    }

    @Test
    fun nombreDemasiadoCortoEsRechazado() = runBlocking {
        val resultado = OpenFDARepository(ApiFalsa()).buscar("A")
        assertTrue(resultado is ResultadoOpenFDA.Error)
    }

    @Test
    fun nombreDemasiadoLargoEsRechazado() = runBlocking {
        val resultado = OpenFDARepository(ApiFalsa())
            .buscar("A".repeat(81))
        assertTrue(resultado is ResultadoOpenFDA.Error)
    }

    @Test
    fun paracetamolSeConvierteEnAcetaminophen() = runBlocking {
        val api = ApiFalsa(respuestaValida())
        OpenFDARepository(api).buscar("Paracetamol")
        assertTrue(api.ultimaBusqueda.contains("acetaminophen"))
    }

    @Test
    fun busquedaEliminaEspaciosExternos() = runBlocking {
        val api = ApiFalsa(respuestaValida())
        OpenFDARepository(api).buscar("  Ibuprofen  ")
        assertEquals(
            "openfda.generic_name:\"Ibuprofen\" OR openfda.brand_name:\"Ibuprofen\"",
            api.ultimaBusqueda
        )
    }

    @Test
    fun consultaUtilizaLimiteDeCincoResultados() = runBlocking {
        val api = ApiFalsa(respuestaValida())
        OpenFDARepository(api).buscar("Aspirin")
        assertEquals(5, api.ultimoLimite)
    }

    @Test
    fun respuestaValidaDevuelveMedicamentos() = runBlocking {
        val api = ApiFalsa(respuestaValida())
        val resultado = OpenFDARepository(api).buscar("Paracetamol")

        assertTrue(resultado is ResultadoOpenFDA.Exito)

        val exito = resultado as ResultadoOpenFDA.Exito

        assertEquals(1, exito.medicamentos.size)
        assertEquals(
            "Tylenol",
            exito.medicamentos.first().nombreComercial?.first()
        )
    }

    @Test
    fun respuestaVaciaDevuelveError() = runBlocking {
        val resultado = OpenFDARepository(ApiFalsa())
            .buscar("Ibuprofen")

        assertTrue(resultado is ResultadoOpenFDA.Error)
    }

    @Test
    fun resultadosSinDatosSonDescartados() = runBlocking {
        val api = ApiFalsa(
            RespuestaOpenFDA(
                listOf(
                    MedicamentoOpenFDA(null),
                    MedicamentoOpenFDA(DatosOpenFDA())
                )
            )
        )

        val resultado = OpenFDARepository(api).buscar("Aspirin")
        assertTrue(resultado is ResultadoOpenFDA.Error)
    }

    @Test
    fun error404IndicaMedicamentoNoEncontrado() = runBlocking {
        val api = ApiFalsa(error = errorHttp(404))
        val resultado = OpenFDARepository(api).buscar("Aspirin")

        assertEquals(
            ResultadoOpenFDA.Error("No se encontraron medicamentos."),
            resultado
        )
    }

    @Test
    fun error429IndicaLimiteDeConsultas() = runBlocking {
        val api = ApiFalsa(error = errorHttp(429))
        val resultado = OpenFDARepository(api).buscar("Aspirin")

        assertEquals(
            ResultadoOpenFDA.Error(
                "Demasiadas consultas. Intenta más tarde."
            ),
            resultado
        )
    }

    @Test
    fun error500IndicaFalloDelServicio() = runBlocking {
        val api = ApiFalsa(error = errorHttp(500))
        val resultado = OpenFDARepository(api).buscar("Aspirin")

        assertEquals(
            ResultadoOpenFDA.Error(
                "Error del servicio externo (500)."
            ),
            resultado
        )
    }

    @Test
    fun errorDeConexionEsControlado() = runBlocking {
        val api = ApiFalsa(error = IOException("Sin Internet"))
        val resultado = OpenFDARepository(api).buscar("Aspirin")

        assertEquals(
            ResultadoOpenFDA.Error(
                "No se pudo conectar con openFDA. Revisa tu conexión a Internet."
            ),
            resultado
        )
    }
}
