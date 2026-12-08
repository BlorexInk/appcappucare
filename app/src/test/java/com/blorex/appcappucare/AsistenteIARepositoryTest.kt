package com.blorex.appcappucare

import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.repository.api.AsistenteIARepository
import com.blorex.appcappucare.repository.api.MensajeIA
import com.blorex.appcappucare.repository.api.ResultadoIA
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class AsistenteIARepositoryTest {

    private lateinit var servidor: MockWebServer
    private lateinit var baseUrl: String

    private val producto = Producto(
        codigo = "MED-001",
        nombre = "Paracetamol",
        descripcion = "Medicamento de prueba",
        valor = 2500.0,
        cantidadDisponible = 20,
        unidadMedida = "Unidad",
        nivelMinimo = 5,
        estadoStock = EstadoStock.DISPONIBLE
    )

    @Before
    fun prepararPrueba() {
        servidor = MockWebServer()
        servidor.start()
        baseUrl = servidor.url("/").toString().trimEnd('/')
    }

    @After
    fun finalizarPrueba() {
        servidor.shutdown()
    }

    private fun prepararRespuesta(
        cuerpo: String,
        codigo: Int = 200
    ) {
        servidor.enqueue(
            MockResponse()
                .setResponseCode(codigo)
                .setHeader("Content-Type", "application/json")
                .setBody(cuerpo)
        )
    }

    private suspend fun preguntar(
        mensaje: String = "Consulta de prueba",
        historial: List<MensajeIA> = emptyList(),
        catalogo: List<Producto> = emptyList()
    ): ResultadoIA {
        return AsistenteIARepository.preguntar(
            baseUrl = baseUrl,
            mensaje = mensaje,
            historial = historial,
            catalogo = catalogo
        )
    }

    @Test
    fun obtenerRespuestaExitosa() = runBlocking {
        prepararRespuesta(
            """{"respuesta":"Hola, puedo ayudarte.","productos":[]}"""
        )

        val resultado = preguntar()

        assertTrue(resultado is ResultadoIA.Exito)

        resultado as ResultadoIA.Exito

        assertEquals(
            "Hola, puedo ayudarte.",
            resultado.respuesta.texto
        )
    }

    @Test
    fun obtenerProductoSugerido() = runBlocking {
        prepararRespuesta(
            """
            {
                "respuesta": "Producto disponible",
                "productos": [
                    {
                        "codigo": "MED-001",
                        "nombre": "Paracetamol",
                        "valor": 2500.0,
                        "estadoStock": "DISPONIBLE",
                        "cantidad": 2
                    }
                ]
            }
            """.trimIndent()
        )

        val resultado = preguntar(
            catalogo = listOf(producto)
        ) as ResultadoIA.Exito

        val sugerido = resultado.respuesta.sugeridos.first()

        assertEquals(1, resultado.respuesta.sugeridos.size)
        assertEquals("MED-001", sugerido.codigo)
        assertEquals("Paracetamol", sugerido.nombre)
        assertEquals(2500.0, sugerido.valor, 0.001)
        assertEquals("DISPONIBLE", sugerido.estadoStock)
        assertEquals(2, sugerido.cantidad)
    }

    @Test
    fun obtenerMultiplesProductosSugeridos() = runBlocking {
        prepararRespuesta(
            """
            {
                "respuesta": "Productos encontrados",
                "productos": [
                    {
                        "codigo": "MED-001",
                        "nombre": "Paracetamol"
                    },
                    {
                        "codigo": "MED-002",
                        "nombre": "Ibuprofeno"
                    }
                ]
            }
            """.trimIndent()
        )

        val resultado = preguntar() as ResultadoIA.Exito

        assertEquals(2, resultado.respuesta.sugeridos.size)

        assertEquals(
            "MED-001",
            resultado.respuesta.sugeridos[0].codigo
        )

        assertEquals(
            "MED-002",
            resultado.respuesta.sugeridos[1].codigo
        )
    }

    @Test
    fun respuestaSinProductosSugeridos() = runBlocking {
        prepararRespuesta(
            """{"respuesta":"No encontré productos."}"""
        )

        val resultado = preguntar() as ResultadoIA.Exito

        assertTrue(
            resultado.respuesta.sugeridos.isEmpty()
        )
    }

    @Test
    fun productoSugeridoUtilizaValoresPredeterminados() =
        runBlocking {

            prepararRespuesta(
                """
                {
                    "respuesta": "Producto encontrado",
                    "productos": [
                        {
                            "codigo": "MED-001",
                            "nombre": "Paracetamol"
                        }
                    ]
                }
                """.trimIndent()
            )

            val resultado = preguntar() as ResultadoIA.Exito

            val sugerido = resultado.respuesta.sugeridos.first()

            assertEquals(0.0, sugerido.valor, 0.001)
            assertEquals("DISPONIBLE", sugerido.estadoStock)
            assertEquals(1, sugerido.cantidad)
        }

    @Test
    fun historialLimitadoALosUltimosSeisMensajes() =
        runBlocking {

            prepararRespuesta(
                """{"respuesta":"Respuesta de prueba"}"""
            )

            val historial = (1..10).map {
                MensajeIA(
                    esUsuario = it % 2 == 0,
                    texto = "Mensaje $it"
                )
            }

            preguntar(historial = historial)

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            val cuerpo = JSONObject(
                peticion.body.readUtf8()
            )

            val historialEnviado =
                cuerpo.getJSONArray("historial")

            assertEquals(6, historialEnviado.length())

            assertEquals(
                "Mensaje 5",
                historialEnviado.getJSONObject(0)
                    .getString("texto")
            )

            assertEquals(
                "Mensaje 10",
                historialEnviado.getJSONObject(5)
                    .getString("texto")
            )
        }

    @Test
    fun identificarCorrectamenteRolesDelHistorial() =
        runBlocking {

            prepararRespuesta(
                """{"respuesta":"Respuesta de prueba"}"""
            )

            val historial = listOf(
                MensajeIA(true, "Hola"),
                MensajeIA(false, "¿En qué puedo ayudarte?")
            )

            preguntar(historial = historial)

            val peticion = requireNotNull(
                servidor.takeRequest(5, TimeUnit.SECONDS)
            )

            val cuerpo = JSONObject(
                peticion.body.readUtf8()
            )

            val mensajes = cuerpo.getJSONArray("historial")

            assertEquals(
                "usuario",
                mensajes.getJSONObject(0).getString("rol")
            )

            assertEquals(
                "asistente",
                mensajes.getJSONObject(1).getString("rol")
            )
        }

    @Test
    fun enviarCatalogoCorrectamenteAlServidor() = runBlocking {
        prepararRespuesta(
            """{"respuesta":"Catálogo recibido"}"""
        )

        preguntar(
            mensaje = "Buscar Paracetamol",
            catalogo = listOf(producto)
        )

        val peticion = requireNotNull(
            servidor.takeRequest(5, TimeUnit.SECONDS)
        )

        assertEquals("POST", peticion.method)
        assertEquals("/api/ia/chat", peticion.path)

        val cuerpo = JSONObject(
            peticion.body.readUtf8()
        )

        assertEquals(
            "Buscar Paracetamol",
            cuerpo.getString("mensaje")
        )

        val catalogo = cuerpo.getJSONArray("catalogo")

        assertEquals(1, catalogo.length())

        val enviado = catalogo.getJSONObject(0)

        assertEquals("MED-001", enviado.getString("codigo"))
        assertEquals("Paracetamol", enviado.getString("nombre"))

        assertEquals(
            "Medicamento de prueba",
            enviado.getString("descripcion")
        )

        assertEquals(
            2500.0,
            enviado.getDouble("valor"),
            0.001
        )

        assertEquals(
            20,
            enviado.getInt("cantidadDisponible")
        )

        assertEquals(
            "DISPONIBLE",
            enviado.getString("estadoStock")
        )
    }

    @Test
    fun manejarErrorHttpConMensajeDelServidor() = runBlocking {
        prepararRespuesta(
            """{"error":"Solicitud incorrecta"}""",
            codigo = 400
        )

        val resultado = preguntar() as ResultadoIA.Error

        assertEquals(
            "Solicitud incorrecta",
            resultado.mensaje
        )
    }

    @Test
    fun manejarErrorHttpSinMensaje() = runBlocking {
        prepararRespuesta(
            """{}""",
            codigo = 500
        )

        val resultado = preguntar() as ResultadoIA.Error

        assertEquals(
            "El servidor respondió con error (500).",
            resultado.mensaje
        )
    }

    @Test
    fun manejarServidorTemporalmenteNoDisponible() =
        runBlocking {

            prepararRespuesta(
                """{"error":"Servicio temporalmente no disponible"}""",
                codigo = 503
            )

            val resultado = preguntar() as ResultadoIA.Error

            assertEquals(
                "Servicio temporalmente no disponible",
                resultado.mensaje
            )
        }

    @Test
    fun rechazarRespuestaJsonInvalida() = runBlocking {
        prepararRespuesta(
            "Respuesta que no corresponde a JSON"
        )

        val resultado = preguntar() as ResultadoIA.Error

        assertEquals(
            "Respuesta inválida del servidor.",
            resultado.mensaje
        )
    }

    @Test
    fun manejarUrlDeConexionInvalida() = runBlocking {
        val resultado = AsistenteIARepository.preguntar(
            baseUrl = "url-invalida",
            mensaje = "Consulta de prueba",
            historial = emptyList(),
            catalogo = emptyList()
        )

        assertTrue(resultado is ResultadoIA.Error)

        resultado as ResultadoIA.Error

        assertEquals(
            "No pude conectar con el servidor. " +
                    "Revisa que el backend esté encendido " +
                    "y que la URL del servidor sea correcta.",
            resultado.mensaje
        )
    }
}