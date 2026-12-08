package com.blorex.appcappucare

import com.blorex.appcappucare.network.*
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import retrofit2.Retrofit
import retrofit2.HttpException
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ClientesRetrofitTest {
    private lateinit var server: MockWebServer
    private lateinit var medicamentos: ApiMedicamentos
    private lateinit var fda: ApiOpenFDA

    @Before fun preparar() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build()
        medicamentos = retrofit.create(ApiMedicamentos::class.java)
        fda = retrofit.create(ApiOpenFDA::class.java)
    }
    @After fun limpiar() { server.shutdown() }
    private fun responder(json: String, status: Int = 200) {
        server.enqueue(MockResponse().setResponseCode(status)
            .setHeader("Content-Type", "application/json").setBody(json))
    }
    private fun peticion() = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS))

    @Test fun clienteMedicamentosSingleton() {
        assertSame(ClienteMedicamentos.servicio, ClienteMedicamentos.servicio)
    }
    @Test fun clienteOpenFDASingleton() {
        assertSame(ClienteOpenFDA.servicio, ClienteOpenFDA.servicio)
    }
    @Test fun rutaMedicamento() = runBlocking {
        responder("{}")
        assertNotNull(medicamentos.buscarMedicamento("ABC-123"))
        val r = peticion()
        assertEquals("GET", r.method)
        assertEquals("/api/medicamentos/codigo/ABC-123", r.path)
    }
    @Test fun codigoConEspacio() = runBlocking {
        responder("{}")
        medicamentos.buscarMedicamento("ABC 123")
        assertEquals("/api/medicamentos/codigo/ABC%20123", peticion().path)
    }
    @Test fun rutaListado() = runBlocking {
        responder("{}")
        assertNotNull(medicamentos.obtenerMedicamentos())
        assertEquals("/api/medicamentos", peticion().path)
    }
    @Test fun medicamentoNoEncontrado() = runBlocking {
        responder("{}", 404)
        try { medicamentos.buscarMedicamento("NO-EXISTE"); fail("Se esperaba HTTP 404") }
        catch (e: HttpException) { assertEquals(404, e.code()) }
    }
    @Test fun listadoErrorServidor() = runBlocking {
        responder("{}", 500)
        try { medicamentos.obtenerMedicamentos(); fail("Se esperaba HTTP 500") }
        catch (e: HttpException) { assertEquals(500, e.code()) }
    }
    @Test fun rutaYParametrosFDA() = runBlocking {
        responder("""{"results":[]}""")
        assertTrue(fda.buscarMedicamento("openfda.generic_name:acetaminophen").results!!.isEmpty())
        val url = peticion().requestUrl!!
        assertEquals("/drug/label.json", url.encodedPath)
        assertEquals("openfda.generic_name:acetaminophen", url.queryParameter("search"))
        assertEquals("5", url.queryParameter("limit"))
    }
    @Test fun limitePersonalizado() = runBlocking {
        responder("{}")
        fda.buscarMedicamento("nombre con espacios", 2)
        val url = peticion().requestUrl!!
        assertEquals("nombre con espacios", url.queryParameter("search"))
        assertEquals("2", url.queryParameter("limit"))
    }
    @Test fun convierteCamposFDA() = runBlocking {
        responder("""{"results":[{"openfda":{"brand_name":["Marca"],"generic_name":["Generico"],"manufacturer_name":["Fabricante"],"product_type":["HUMAN OTC DRUG"]}}]}""")
        val datos = fda.buscarMedicamento("prueba").results!!.single().openfda!!
        assertEquals(listOf("Marca"), datos.nombreComercial)
        assertEquals(listOf("Generico"), datos.nombreGenerico)
        assertEquals(listOf("Fabricante"), datos.fabricante)
        assertEquals(listOf("HUMAN OTC DRUG"), datos.tipoProducto)
    }
    @Test fun resultadosAusentes() = runBlocking {
        responder("{}")
        assertNull(fda.buscarMedicamento("prueba").results)
    }
    @Test fun openfdaAusente() = runBlocking {
        responder("""{"results":[{}]}""")
        assertNull(fda.buscarMedicamento("prueba").results!!.single().openfda)
    }
    @Test fun camposOpcionales() = runBlocking {
        responder("""{"results":[{"openfda":{}}]}""")
        val datos = fda.buscarMedicamento("prueba").results!!.single().openfda!!
        assertNull(datos.nombreComercial)
        assertNull(datos.nombreGenerico)
        assertNull(datos.fabricante)
        assertNull(datos.tipoProducto)
    }
    @Test fun modelosValoresPredeterminados() {
        assertNull(RespuestaOpenFDA().results)
        assertNull(MedicamentoOpenFDA().openfda)
        val datos = DatosOpenFDA()
        assertNull(datos.nombreComercial)
        assertNull(datos.nombreGenerico)
        assertNull(datos.fabricante)
        assertNull(datos.tipoProducto)
    }
    @Test fun errorFDA429() = runBlocking {
        responder("{}", 429)
        try { fda.buscarMedicamento("prueba"); fail("Se esperaba HTTP 429") }
        catch (e: HttpException) { assertEquals(429, e.code()) }
    }
}
