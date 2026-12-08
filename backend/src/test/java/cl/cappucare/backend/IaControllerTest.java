package cl.cappucare.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IaControllerTest {

    private HttpClient cliente;
    private IaController controller;
    private ObjectMapper mapper;

    @BeforeEach
    void prepararPruebas() {
        cliente = mock(HttpClient.class);
        controller = spy(new IaController(cliente));
        mapper = new ObjectMapper();

        doReturn("clave-ficticia-pruebas")
                .when(controller)
                .variable("GEMINI_API_KEY", "");

        doReturn("gemini-flash-latest")
                .when(controller)
                .variable(
                        "GEMINI_MODEL",
                        "gemini-flash-latest"
                );

        doReturn("gemini-flash-lite-latest")
                .when(controller)
                .variable(
                        "GEMINI_FALLBACK_MODEL",
                        "gemini-flash-lite-latest"
                );
    }

    private ObjectNode solicitudValida() {
        ObjectNode solicitud = mapper.createObjectNode();

        solicitud.put(
                "mensaje",
                "Recomiéndame un producto"
        );

        ArrayNode catalogo = solicitud.putArray("catalogo");

        catalogo.addObject()
                .put("codigo", "MED-001")
                .put("nombre", "Paracetamol")
                .put("descripcion", "Producto de prueba")
                .put("valor", 2500.0)
                .put("estadoStock", "DISPONIBLE")
                .put("cantidadDisponible", 20);

        solicitud.putArray("historial");

        return solicitud;
    }

    @SuppressWarnings("unchecked")
    private void simularHttp(
            int codigo,
            String cuerpo
    ) throws Exception {

        HttpResponse<String> respuesta =
                mock(HttpResponse.class);

        when(respuesta.statusCode()).thenReturn(codigo);
        when(respuesta.body()).thenReturn(cuerpo);

        when(cliente.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(respuesta);
    }

    private void simularGemini(
            String contenido
    ) throws Exception {

        ObjectNode respuesta = mapper.createObjectNode();

        respuesta.putArray("candidates")
                .addObject()
                .putObject("content")
                .putArray("parts")
                .addObject()
                .put("text", contenido);

        simularHttp(200, respuesta.toString());
    }

    // ==================== ESTADO ====================

    @Test
    void estadoIdentificaProveedorGemini() {
        assertEquals(
                "gemini",
                controller.estado().get("proveedor")
        );
    }

    @Test
    void estadoConClaveConfigurada() {
        assertEquals(
                true,
                controller.estado().get("configurado")
        );
    }

    @Test
    void estadoSinClaveConfigurada() {
        doReturn("")
                .when(controller)
                .variable("GEMINI_API_KEY", "");

        assertEquals(
                false,
                controller.estado().get("configurado")
        );
    }

    @Test
    void estadoConClaveEnBlanco() {
        doReturn("   ")
                .when(controller)
                .variable("GEMINI_API_KEY", "");

        assertEquals(
                false,
                controller.estado().get("configurado")
        );
    }

    // ==================== VALIDACIONES ====================

    @Test
    void chatSinClaveRetorna503() {
        doReturn("")
                .when(controller)
                .variable("GEMINI_API_KEY", "");

        var respuesta = controller.chat(solicitudValida());

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                respuesta.getStatusCode()
        );

        verifyNoInteractions(cliente);
    }

    @Test
    void chatConMensajeVacioRetorna400() {
        var solicitud = solicitudValida();
        solicitud.put("mensaje", "");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );

        verifyNoInteractions(cliente);
    }

    @Test
    void chatConMensajeEnBlancoRetorna400() {
        var solicitud = solicitudValida();
        solicitud.put("mensaje", "   ");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );

        verifyNoInteractions(cliente);
    }

    @Test
    void chatSinMensajeRetorna400() {
        var solicitud = solicitudValida();
        solicitud.remove("mensaje");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );
    }

    @Test
    void chatSinCatalogoRetorna400() {
        var solicitud = solicitudValida();
        solicitud.remove("catalogo");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );

        verifyNoInteractions(cliente);
    }

    @Test
    void chatConCatalogoVacioRetorna400() {
        var solicitud = solicitudValida();
        solicitud.putArray("catalogo");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );
    }

    @Test
    void chatConCatalogoInvalidoRetorna400() {
        var solicitud = solicitudValida();
        solicitud.put("catalogo", "invalido");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );
    }

    @Test
    void chatConProductoSinCodigoRetorna400() {
        var solicitud = solicitudValida();

        ((ObjectNode) solicitud.path("catalogo").get(0))
                .remove("codigo");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );
    }

    @Test
    void chatConProductoSinNombreRetorna400() {
        var solicitud = solicitudValida();

        ((ObjectNode) solicitud.path("catalogo").get(0))
                .remove("nombre");

        assertEquals(
                HttpStatus.BAD_REQUEST,
                controller.chat(solicitud).getStatusCode()
        );
    }

    // ==================== RESPUESTAS EXITOSAS ====================

    @Test
    void chatExitosoRetorna200() throws Exception {
        simularGemini("""
                {
                  "respuesta": "Consulta exitosa",
                  "productos": []
                }
                """);

        var respuesta = controller.chat(solicitudValida());

        assertEquals(
                HttpStatus.OK,
                respuesta.getStatusCode()
        );

        assertEquals(
                "Consulta exitosa",
                respuesta.getBody().get("respuesta")
        );
    }

    @Test
    void chatIdentificaProveedorGemini() throws Exception {
        simularGemini("""
                {"respuesta":"Correcto","productos":[]}
                """);

        var respuesta = controller.chat(solicitudValida());

        assertEquals(
                "gemini",
                respuesta.getBody().get("proveedor")
        );
    }

    @Test
    void chatSinRecomendacionesRetornaListaVacia()
            throws Exception {

        simularGemini("""
                {"respuesta":"Correcto","productos":[]}
                """);

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertTrue(productos.isEmpty());
    }

    @Test
    void chatRetornaProductoDelCatalogo() throws Exception {
        simularGemini("""
                {
                  "respuesta":"Producto recomendado",
                  "productos":[
                    {"codigo":"MED-001","cantidad":2}
                  ]
                }
                """);

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertEquals(1, productos.size());

        JsonNode producto = productos.get(0);

        assertEquals(
                "MED-001",
                producto.path("codigo").asText()
        );

        assertEquals(
                "Paracetamol",
                producto.path("nombre").asText()
        );

        assertEquals(
                2500.0,
                producto.path("valor").asDouble()
        );

        assertEquals(
                "DISPONIBLE",
                producto.path("estadoStock").asText()
        );

        assertEquals(
                2,
                producto.path("cantidad").asInt()
        );
    }

    @Test
    void chatIgnoraProductosInexistentes() throws Exception {
        simularGemini("""
                {
                  "respuesta":"Recomendacion",
                  "productos":[
                    {"codigo":"INVENTADO","cantidad":1}
                  ]
                }
                """);

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertTrue(productos.isEmpty());
    }

    @Test
    void chatIgnoraProductosDuplicados() throws Exception {
        simularGemini("""
                {
                  "respuesta":"Recomendacion",
                  "productos":[
                    {"codigo":"MED-001","cantidad":1},
                    {"codigo":"MED-001","cantidad":2}
                  ]
                }
                """);

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertEquals(1, productos.size());
    }

    @Test
    void chatAceptaCodigoEnMinusculas() throws Exception {
        simularGemini("""
                {
                  "respuesta":"Recomendacion",
                  "productos":[
                    {"codigo":"med-001","cantidad":1}
                  ]
                }
                """);

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertEquals(1, productos.size());

        assertEquals(
                "MED-001",
                productos.get(0).path("codigo").asText()
        );
    }

    // ==================== CANTIDADES ====================

    private void comprobarCantidad(
            int cantidad,
            int esperada
    ) throws Exception {

        simularGemini("""
                {
                  "respuesta":"Recomendacion",
                  "productos":[
                    {"codigo":"MED-001","cantidad":%d}
                  ]
                }
                """.formatted(cantidad));

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertEquals(
                esperada,
                productos.get(0).path("cantidad").asInt()
        );
    }

    @Test
    void cantidadNegativaSeLimitaAUno() throws Exception {
        comprobarCantidad(-5, 1);
    }

    @Test
    void cantidadCeroSeLimitaAUno() throws Exception {
        comprobarCantidad(0, 1);
    }

    @Test
    void cantidadValidaSeConserva() throws Exception {
        comprobarCantidad(10, 10);
    }

    @Test
    void cantidadExcesivaSeLimitaACincuenta()
            throws Exception {

        comprobarCantidad(100, 50);
    }

    @Test
    void cantidadAusenteUtilizaUno() throws Exception {
        simularGemini("""
                {
                  "respuesta":"Recomendacion",
                  "productos":[{"codigo":"MED-001"}]
                }
                """);

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertEquals(
                1,
                productos.get(0).path("cantidad").asInt()
        );
    }

    // ==================== FORMATO DE RESPUESTA ====================

    @Test
    void chatEliminaBloquesMarkdown() throws Exception {
        simularGemini(
                "```json\n"
                        + "{\"respuesta\":\"Correcto\",\"productos\":[]}"
                        + "\n```"
        );

        var respuesta = controller.chat(solicitudValida());

        assertEquals(
                HttpStatus.OK,
                respuesta.getStatusCode()
        );

        assertEquals(
                "Correcto",
                respuesta.getBody().get("respuesta")
        );
    }

    @Test
    void chatConRespuestaVaciaUtilizaMensajeAlternativo()
            throws Exception {

        simularGemini("""
                {"respuesta":"","productos":[]}
                """);

        var respuesta = controller.chat(solicitudValida());

        assertEquals(
                "No pude generar una respuesta clara. Intenta reformular la pregunta.",
                respuesta.getBody().get("respuesta")
        );
    }

    @Test
    void chatConProductosInvalidosRetornaListaVacia()
            throws Exception {

        simularGemini("""
                {"respuesta":"Correcto","productos":"invalido"}
                """);

        var respuesta = controller.chat(solicitudValida());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertTrue(productos.isEmpty());
    }

    // ==================== MANEJO DE ERRORES ====================

    @Test
    void geminiConJsonInvalidoRetorna503() throws Exception {
        simularGemini("respuesta no JSON");

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                controller.chat(solicitudValida())
                        .getStatusCode()
        );
    }

    @Test
    void geminiHttp400Retorna502() throws Exception {
        simularHttp(400, "Solicitud incorrecta");

        assertEquals(
                HttpStatus.BAD_GATEWAY,
                controller.chat(solicitudValida())
                        .getStatusCode()
        );
    }

    @Test
    void geminiHttp401Retorna502() throws Exception {
        simularHttp(401, "Clave incorrecta");

        assertEquals(
                HttpStatus.BAD_GATEWAY,
                controller.chat(solicitudValida())
                        .getStatusCode()
        );
    }

    @Test
    void geminiHttp403Retorna502() throws Exception {
        simularHttp(403, "Acceso denegado");

        assertEquals(
                HttpStatus.BAD_GATEWAY,
                controller.chat(solicitudValida())
                        .getStatusCode()
        );
    }

    @Test
    void geminiHttp404Retorna502() throws Exception {
        simularHttp(404, "Modelo inexistente");

        assertEquals(
                HttpStatus.BAD_GATEWAY,
                controller.chat(solicitudValida())
                        .getStatusCode()
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void geminiErrorDeConexionRetorna503() throws Exception {
        when(cliente.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenThrow(new IOException("Error de prueba"));

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                controller.chat(solicitudValida())
                        .getStatusCode()
        );
    }

    @Test
    void errorRetornaMensajeDescriptivo() throws Exception {
        simularHttp(400, "Error de prueba");

        var respuesta = controller.chat(solicitudValida());

        assertNotNull(respuesta.getBody());
        assertTrue(respuesta.getBody().containsKey("error"));
    }

    // ==================== PRUEBAS ADICIONALES ====================

    @Test
    void variableInexistenteUtilizaValorPredeterminado() {
        IaController controlador = new IaController(cliente);

        assertEquals(
                "valor_predeterminado",
                controlador.variable(
                        "CAPPUCARE_TEST_VARIABLE_" + java.util.UUID.randomUUID(),
                        "valor_predeterminado"
                )
        );
    }

    @Test
    void chatAceptaHistorialDeConversacion() throws Exception {
        var solicitud = solicitudValida();

        solicitud.putArray("historial")
                .addObject()
                .put("rol", "usuario")
                .put("texto", "Hola");

        simularGemini("""
                {"respuesta":"Hola, ¿en qué puedo ayudarte?","productos":[]}
                """);

        var respuesta = controller.chat(solicitud);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());

        assertEquals(
                "Hola, ¿en qué puedo ayudarte?",
                respuesta.getBody().get("respuesta")
        );
    }

    @Test
    void chatIgnoraProductosInvalidosDelCatalogo() throws Exception {
        var solicitud = solicitudValida();

        ((ArrayNode) solicitud.get("catalogo"))
                .addObject()
                .put("nombre", "Producto sin codigo");

        simularGemini("""
                {
                  "respuesta":"Producto encontrado",
                  "productos":[
                    {"codigo":"MED-001","cantidad":1}
                  ]
                }
                """);

        var respuesta = controller.chat(solicitud);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());

        JsonNode productos =
                (JsonNode) respuesta.getBody().get("productos");

        assertEquals(1, productos.size());
    }

    @Test
    void chatAceptaDescripcionExtensa() throws Exception {
        var solicitud = solicitudValida();

        ((ObjectNode) solicitud.path("catalogo").get(0))
                .put("descripcion", "Descripcion extensa ".repeat(30));

        simularGemini("""
                {"respuesta":"Consulta correcta","productos":[]}
                """);

        var respuesta = controller.chat(solicitud);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
    }
}
