package cl.cappucare.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import com.sun.net.httpserver.HttpServer;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DuplicateKeyException;

import java.util.*;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SyncControllerTest {

    private JdbcTemplate db;
    private SyncController controller;

    private HttpServer servidor;
    private final ObjectMapper json = new ObjectMapper();
    private volatile Map<String, Object> respuestaRemota = Map.of();
    private volatile int estadoRemoto = 200;
    private volatile String metodoRecibido;
    private volatile String rutaRecibida;
    private volatile Map<String, Object> cuerpoRecibido;

    @BeforeEach
    void prepararPruebas() throws IOException {
        db = mock(JdbcTemplate.class);
        controller = new SyncController(db);
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", exchange -> {
            try {
                metodoRecibido = exchange.getRequestMethod();
                rutaRecibida = exchange.getRequestURI().getPath();
                byte[] entrada = exchange.getRequestBody().readAllBytes();
                cuerpoRecibido = entrada.length == 0 ? Map.of() :
                        json.readValue(entrada, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
                if (estadoRemoto == 204) {
                    exchange.sendResponseHeaders(204, -1);
                } else {
                    byte[] salida = json.writeValueAsBytes(respuestaRemota);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(estadoRemoto, salida.length);
                    exchange.getResponseBody().write(salida);
                }
            } finally {
                exchange.close();
            }
        });
        servidor.start();
        ReflectionTestUtils.setField(controller, "usuariosUrl",
                "http://127.0.0.1:" + servidor.getAddress().getPort());
    }

    @AfterEach
    void detenerServidor() {
        if (servidor != null) servidor.stop(0);
    }

    private void comprobarPeticion(String metodo, String ruta, Map<String, Object> cuerpo) {
        assertEquals(metodo, metodoRecibido);
        assertEquals(ruta, rutaRecibida);
        assertEquals(cuerpo, cuerpoRecibido);
    }

    private void comprobarConfig(Map<String, Object> datos) {
        respuestaRemota = Map.of("mensaje", "Configuración guardada");
        assertNotNull(controller.configPost(datos).get("mensaje"));
        comprobarPeticion("POST", "/api/configuracion", datos);
        verifyNoInteractions(db);
    }

    private Map<String, Object> productoValido() {
        Map<String, Object> producto = new HashMap<>();

        producto.put("codigo", "TEST-001");
        producto.put("nombre", "Paracetamol");
        producto.put("descripcion", "Producto de prueba");
        producto.put("valor", 2500.0);
        producto.put("cantidadDisponible", 20);
        producto.put("unidadMedida", "Caja");
        producto.put("nivelMinimo", 5);
        producto.put("estadoStock", "DISPONIBLE");
        producto.put("imagenes", List.of());

        return producto;
    }

    private void comprobarProductoInvalido(
            String campo, Object valor) {

        var producto = productoValido();
        producto.put(campo, valor);

        var respuesta = controller.crearProducto(producto);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                respuesta.getStatusCode()
        );

        assertNotNull(respuesta.getBody());
        assertTrue(respuesta.getBody().containsKey("mensaje"));

        verifyNoInteractions(db);
    }

    // ==================== CREACION ====================

    @Test
    void crearProductoValido() {
        var respuesta =
                controller.crearProducto(productoValido());

        assertEquals(
                HttpStatus.CREATED,
                respuesta.getStatusCode()
        );

        assertEquals(
                "TEST-001",
                respuesta.getBody().get("codigo")
        );
    }

    @Test
    void crearProductoConCodigoDuplicado() {
        when(db.queryForObject(
                "SELECT COUNT(*) FROM productos WHERE codigo = ?",
                Integer.class,
                "TEST-001"
        )).thenReturn(1);

        var respuesta =
                controller.crearProducto(productoValido());

        assertEquals(
                HttpStatus.CONFLICT,
                respuesta.getStatusCode()
        );
    }

    @Test
    void crearProductoRecortaCodigoYNombre() {
        var producto = productoValido();

        producto.put("codigo", "  TEST-001  ");
        producto.put("nombre", "  Paracetamol  ");

        var respuesta = controller.crearProducto(producto);

        assertEquals(
                HttpStatus.CREATED,
                respuesta.getStatusCode()
        );

        assertEquals(
                "TEST-001",
                respuesta.getBody().get("codigo")
        );

        verify(db).update(
                anyString(),
                eq("TEST-001"),
                eq("Paracetamol"),
                eq("Producto de prueba"),
                eq(2500.0),
                eq(20),
                eq("Caja"),
                eq(5),
                eq("DISPONIBLE"),
                eq("")
        );
    }

    // ==================== VALIDACIONES ====================

    @Test
    void rechazarCodigoVacio() {
        comprobarProductoInvalido("codigo", "");
    }

    @Test
    void rechazarCodigoConEspacios() {
        comprobarProductoInvalido("codigo", "   ");
    }

    @Test
    void rechazarCodigoNulo() {
        comprobarProductoInvalido("codigo", null);
    }

    @Test
    void rechazarNombreVacio() {
        comprobarProductoInvalido("nombre", "");
    }

    @Test
    void rechazarNombreConEspacios() {
        comprobarProductoInvalido("nombre", "   ");
    }

    @Test
    void rechazarNombreNulo() {
        comprobarProductoInvalido("nombre", null);
    }

    @Test
    void rechazarUnidadVacia() {
        comprobarProductoInvalido("unidadMedida", "");
    }

    @Test
    void rechazarUnidadNula() {
        comprobarProductoInvalido("unidadMedida", null);
    }

    @Test
    void rechazarPrecioNegativo() {
        comprobarProductoInvalido("valor", -100);
    }

    @Test
    void rechazarPrecioTexto() {
        comprobarProductoInvalido("valor", "abc");
    }

    @Test
    void rechazarPrecioNulo() {
        comprobarProductoInvalido("valor", null);
    }

    @Test
    void rechazarPrecioNaN() {
        comprobarProductoInvalido("valor", Double.NaN);
    }

    @Test
    void rechazarPrecioInfinito() {
        comprobarProductoInvalido(
                "valor", Double.POSITIVE_INFINITY
        );
    }

    @Test
    void rechazarCantidadNegativa() {
        comprobarProductoInvalido(
                "cantidadDisponible", -1
        );
    }

    @Test
    void rechazarCantidadDecimal() {
        comprobarProductoInvalido(
                "cantidadDisponible", 2.5
        );
    }

    @Test
    void rechazarCantidadTexto() {
        comprobarProductoInvalido(
                "cantidadDisponible", "20"
        );
    }

    @Test
    void rechazarCantidadNula() {
        comprobarProductoInvalido(
                "cantidadDisponible", null
        );
    }

    @Test
    void rechazarCantidadFueraDeRango() {
        comprobarProductoInvalido(
                "cantidadDisponible",
                (long) Integer.MAX_VALUE + 1
        );
    }

    @Test
    void rechazarCantidadInfinita() {
        comprobarProductoInvalido(
                "cantidadDisponible",
                Double.POSITIVE_INFINITY
        );
    }

    @Test
    void rechazarNivelMinimoNegativo() {
        comprobarProductoInvalido("nivelMinimo", -1);
    }

    @Test
    void rechazarNivelMinimoDecimal() {
        comprobarProductoInvalido("nivelMinimo", 1.5);
    }

    @Test
    void rechazarNivelMinimoTexto() {
        comprobarProductoInvalido("nivelMinimo", "abc");
    }

    @Test
    void rechazarNivelMinimoNulo() {
        comprobarProductoInvalido("nivelMinimo", null);
    }

    @Test
    void rechazarNivelMinimoFueraDeRango() {
        comprobarProductoInvalido(
                "nivelMinimo",
                (long) Integer.MAX_VALUE + 1
        );
    }

    @Test
    void aceptarPrecioCero() {
        var producto = productoValido();
        producto.put("valor", 0);

        assertEquals(
                HttpStatus.CREATED,
                controller.crearProducto(producto)
                        .getStatusCode()
        );
    }

    @Test
    void aceptarPrecioDecimal() {
        var producto = productoValido();
        producto.put("valor", 2500.50);

        assertEquals(
                HttpStatus.CREATED,
                controller.crearProducto(producto)
                        .getStatusCode()
        );
    }

    @Test
    void aceptarNivelMinimoCero() {
        var producto = productoValido();
        producto.put("nivelMinimo", 0);

        assertEquals(
                HttpStatus.CREATED,
                controller.crearProducto(producto)
                        .getStatusCode()
        );
    }

    // ==================== ESTADO DE STOCK ====================

    private void comprobarEstadoStock(
            int cantidad, int minimo, String estado) {

        var producto = productoValido();

        producto.put("cantidadDisponible", cantidad);
        producto.put("nivelMinimo", minimo);

        assertEquals(
                HttpStatus.CREATED,
                controller.crearProducto(producto)
                        .getStatusCode()
        );

        verify(db).update(
                anyString(),
                eq("TEST-001"),
                eq("Paracetamol"),
                eq("Producto de prueba"),
                eq(2500.0),
                eq(cantidad),
                eq("Caja"),
                eq(minimo),
                eq(estado),
                eq("")
        );
    }

    @Test
    void stockCeroGeneraAgotado() {
        comprobarEstadoStock(0, 5, "AGOTADO");
    }

    @Test
    void stockInferiorAlMinimoGeneraStockBajo() {
        comprobarEstadoStock(2, 5, "STOCK_BAJO");
    }

    @Test
    void stockIgualAlMinimoGeneraStockBajo() {
        comprobarEstadoStock(5, 5, "STOCK_BAJO");
    }

    @Test
    void stockSuperiorAlMinimoGeneraDisponible() {
        comprobarEstadoStock(6, 5, "DISPONIBLE");
    }

    // ==================== ACTUALIZACION ====================

    private void simularActualizacion(int filas) {
        when(db.update(
                anyString(),
                any(), any(), any(),
                any(), any(), any(),
                any(), any(), any()
        )).thenReturn(filas);
    }

    @Test
    void actualizarProductoExistente() {
        simularActualizacion(1);

        var respuesta = controller.actualizarProducto(
                "TEST-001",
                productoValido()
        );

        assertEquals(
                HttpStatus.OK,
                respuesta.getStatusCode()
        );
    }

    @Test
    void actualizarProductoInexistente() {
        simularActualizacion(0);

        var respuesta = controller.actualizarProducto(
                "TEST-001",
                productoValido()
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                respuesta.getStatusCode()
        );
    }

    @Test
    void actualizarNoPermiteCambiarCodigo() {
        var producto = productoValido();
        producto.put("codigo", "OTRO-001");

        var respuesta = controller.actualizarProducto(
                "TEST-001", producto
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                respuesta.getStatusCode()
        );

        verifyNoInteractions(db);
    }

    @Test
    void actualizarRechazaNombreVacio() {
        var producto = productoValido();
        producto.put("nombre", "");

        var respuesta = controller.actualizarProducto(
                "TEST-001", producto
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                respuesta.getStatusCode()
        );

        verifyNoInteractions(db);
    }

    @Test
    void actualizarRechazaPrecioNegativo() {
        var producto = productoValido();
        producto.put("valor", -100);

        var respuesta = controller.actualizarProducto(
                "TEST-001", producto
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                respuesta.getStatusCode()
        );
    }

    @Test
    void actualizarAceptaCodigoDesdeRuta() {
        simularActualizacion(1);

        var producto = productoValido();
        producto.remove("codigo");

        var respuesta = controller.actualizarProducto(
                "TEST-001", producto
        );

        assertEquals(
                HttpStatus.OK,
                respuesta.getStatusCode()
        );
    }

    // ==================== ELIMINACION ====================

    @Test
    void eliminarProductoExistente() {
        when(db.update(
                "DELETE FROM productos WHERE codigo = ?",
                "TEST-001"
        )).thenReturn(1);

        var respuesta =
                controller.eliminarProducto("TEST-001");

        assertEquals(
                HttpStatus.OK,
                respuesta.getStatusCode()
        );
    }

    @Test
    void eliminarProductoInexistente() {
        when(db.update(
                "DELETE FROM productos WHERE codigo = ?",
                "TEST-001"
        )).thenReturn(0);

        var respuesta =
                controller.eliminarProducto("TEST-001");

        assertEquals(
                HttpStatus.NOT_FOUND,
                respuesta.getStatusCode()
        );
    }

    // ==================== CONSULTAS ====================

    @Test
    void consultarProductosSinRegistros() {
        when(db.queryForList(
                "SELECT * FROM productos"
        )).thenReturn(List.of());

        var respuesta = controller.productosGet();

        assertEquals(
                List.of(),
                respuesta.get("productos")
        );
    }

    @Test
    void consultarProductoConvierteImagenesEnLista() {
        var producto = productoValido();

        producto.put(
                "imagenes",
                "foto1.jpg;foto2.jpg"
        );

        when(db.queryForList(
                "SELECT * FROM productos"
        )).thenReturn(List.of(producto));

        controller.productosGet();

        assertEquals(
                List.of("foto1.jpg", "foto2.jpg"),
                producto.get("imagenes")
        );
    }

    @Test
    void consultarProductoConImagenesNulas() {
        var producto = productoValido();
        producto.put("imagenes", null);

        when(db.queryForList(
                "SELECT * FROM productos"
        )).thenReturn(List.of(producto));

        controller.productosGet();

        assertEquals(
                List.of(),
                producto.get("imagenes")
        );
    }

    @Test
    void consultarProductoConImagenesVacias() {
        var producto = productoValido();
        producto.put("imagenes", "");

        when(db.queryForList(
                "SELECT * FROM productos"
        )).thenReturn(List.of(producto));

        controller.productosGet();

        assertEquals(
                List.of(),
                producto.get("imagenes")
        );
    }

    @Test
    void crearProductoCapturaCodigoDuplicadoEnInsercion() {
        when(db.update(
                anyString(),
                any(), any(), any(),
                any(), any(), any(),
                any(), any(), any()
        )).thenThrow(
                new DuplicateKeyException("Codigo duplicado")
        );

        var respuesta =
                controller.crearProducto(productoValido());

        assertEquals(
                HttpStatus.CONFLICT,
                respuesta.getStatusCode()
        );
    }
    // ==================== USUARIOS ====================

    @Test
    void consultarUsuariosSinRegistros() {
        respuestaRemota = Map.of("usuarios", List.of());
        assertEquals(List.of(), controller.usuarios().get("usuarios"));
        comprobarPeticion("GET", "/api/usuarios", Map.of());
        verifyNoInteractions(db);
    }

    @Test
    void consultarUsuariosConRegistros() {
        var usuario = Map.of("username", "usuario_test", "rol", "Vendedor");
        respuestaRemota = Map.of("usuarios", List.of(usuario));
        assertEquals(List.of(usuario), controller.usuarios().get("usuarios"));
        comprobarPeticion("GET", "/api/usuarios", Map.of());
        verifyNoInteractions(db);
    }

    // ==================== CONFIGURACION ====================

    @Test
    void consultarConfiguracionVacia() {
        var config = Map.of();
        respuestaRemota = Map.of("configuracion", config);
        assertEquals(config, controller.config().get("configuracion"));
        comprobarPeticion("GET", "/api/configuracion", Map.of());
        verifyNoInteractions(db);
    }

    @Test
    void consultarConfiguracionExistente() {
        var config = Map.of("gamaColor", "VERDE_SALUD", "logoAppUri", "logo.jpg");
        respuestaRemota = Map.of("configuracion", config);
        assertEquals(config, controller.config().get("configuracion"));
        comprobarPeticion("GET", "/api/configuracion", Map.of());
        verifyNoInteractions(db);
    }

    @Test
    void guardarGamaColor() {
        comprobarConfig(Map.of("gamaColor", "AZUL_HOSPITALARIO"));
    }

    @Test
    void guardarLogoAplicacion() {
        comprobarConfig(Map.of("logoAppUri", "logo.jpg"));
    }

    @Test
    void guardarConfiguracionCompleta() {
        comprobarConfig(Map.of("logoAppUri", "logo.jpg", "gamaColor", "VERDE_SALUD"));
    }

    @Test
    void configuracionReenviaCamposDesconocidos() {
        comprobarConfig(Map.of("campoDesconocido", "valor"));
    }

    @Test
    void configuracionReenviaValoresVacios() {
        comprobarConfig(Map.of("logoAppUri", "", "gamaColor", ""));
    }

    @Test
    void configuracionReenviaValoresNulos() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("logoAppUri", null);
        datos.put("gamaColor", null);
        comprobarConfig(datos);
    }

    @Test
    void guardarConfiguracionRetornaMensaje() {
        comprobarConfig(Map.of());
    }

    // ==================== SINCRONIZACION ====================

    @Test
    void sincronizacionVaciaRetornaTotalesCero() {
        var respuesta = controller.sync(Map.of());

        assertEquals(0, respuesta.get("totalProductos"));
        assertEquals(0, respuesta.get("totalUsuarios"));
    }

    @Test
    void sincronizacionRetornaEstructuraCompleta() {
        var respuesta = controller.sync(Map.of());

        assertTrue(respuesta.containsKey("mensaje"));
        assertTrue(respuesta.containsKey("totalProductos"));
        assertTrue(respuesta.containsKey("totalUsuarios"));
        assertTrue(respuesta.containsKey("productos"));
        assertTrue(respuesta.containsKey("usuarios"));
        assertTrue(respuesta.containsKey("configuracion"));
        assertTrue(respuesta.containsKey("usuariosEliminados"));
    }

    @Test
    void sincronizarProductoCompleto() {
        controller.sync(Map.of(
                "productos", List.of(productoValido())
        ));

        verify(db).update(
                anyString(),
                eq("TEST-001"),
                eq("Paracetamol"),
                eq("Producto de prueba"),
                eq(2500.0),
                eq(20),
                eq("Caja"),
                eq(5),
                eq("DISPONIBLE"),
                eq("")
        );
    }

    @Test
    void sincronizarProductoConImagenes() {
        var producto = productoValido();

        producto.put(
                "imagenes",
                List.of("foto1.jpg", "foto2.jpg")
        );

        controller.sync(Map.of(
                "productos", List.of(producto)
        ));

        verify(db).update(
                anyString(),
                eq("TEST-001"),
                eq("Paracetamol"),
                eq("Producto de prueba"),
                eq(2500.0),
                eq(20),
                eq("Caja"),
                eq(5),
                eq("DISPONIBLE"),
                eq("foto1.jpg;foto2.jpg")
        );
    }

    @Test
    void sincronizarProductoConImagenesNulas() {
        var producto = productoValido();
        producto.put("imagenes", null);

        controller.sync(Map.of(
                "productos", List.of(producto)
        ));

        verify(db).update(
                anyString(),
                eq("TEST-001"),
                eq("Paracetamol"),
                eq("Producto de prueba"),
                eq(2500.0),
                eq(20),
                eq("Caja"),
                eq(5),
                eq("DISPONIBLE"),
                eq("")
        );
    }

    @Test
    void sincronizarProductoConImagenComoTexto() {
        var producto = productoValido();
        producto.put("imagenes", "foto.jpg");

        controller.sync(Map.of(
                "productos", List.of(producto)
        ));

        verify(db).update(
                anyString(),
                eq("TEST-001"),
                eq("Paracetamol"),
                eq("Producto de prueba"),
                eq(2500.0),
                eq(20),
                eq("Caja"),
                eq(5),
                eq("DISPONIBLE"),
                eq("foto.jpg")
        );
    }

    @Test
    void sincronizarProductoIgnoraImagenesNulasEnLista() {
        var producto = productoValido();

        producto.put(
                "imagenes",
                Arrays.asList("foto1.jpg", null, "foto2.jpg")
        );

        controller.sync(Map.of(
                "productos", List.of(producto)
        ));

        verify(db).update(
                anyString(),
                eq("TEST-001"),
                eq("Paracetamol"),
                eq("Producto de prueba"),
                eq(2500.0),
                eq(20),
                eq("Caja"),
                eq(5),
                eq("DISPONIBLE"),
                eq("foto1.jpg;foto2.jpg")
        );
    }

    @Test
    void sincronizacionIgnoraElementosQueNoSonMapas() {
        var respuesta = controller.sync(Map.of(
                "productos", List.of("invalido", 123),
                "usuarios", List.of(false, "invalido")
        ));

        assertEquals(0, respuesta.get("totalProductos"));
        assertEquals(0, respuesta.get("totalUsuarios"));
    }

    @Test
    void sincronizacionIgnoraColeccionesInvalidas() {
        var respuesta = controller.sync(Map.of(
                "productos", "invalido",
                "usuarios", 123,
                "configuracion", false
        ));

        assertEquals(0, respuesta.get("totalProductos"));
        assertEquals(0, respuesta.get("totalUsuarios"));
    }

    @Test
    void sincronizarUsuarioCompleto() {
        Map<String, Object> usuario = new HashMap<>();

        usuario.put("username", "usuario_test");
        usuario.put("password", "Prueba1234");
        usuario.put("nombreCompleto", "Usuario de prueba");
        usuario.put("rol", "Vendedor");
        usuario.put("categoriaCargo", "Ventas y Mostrador");
        usuario.put("email", "prueba@example.com");
        usuario.put("telefono", "+56912345678");
        usuario.put("direccion", "Direccion de prueba");
        usuario.put("ubicacionBodega", "Bodega de prueba");
        usuario.put("fotoPerfilUrl", "foto.jpg");
        usuario.put("fechaRegistro", "08/12/2026");
        usuario.put("horaInicioSesion", "10:00");

        controller.sync(Map.of("usuarios", List.of(usuario)));
        comprobarPeticion("POST", "/api/sync", Map.of("usuarios", List.of(usuario)));
        verify(db).queryForList("SELECT * FROM productos");
        verifyNoMoreInteractions(db);
    }

    @Test
    void sincronizarUsuarioMinimoSinAlterarDatos() {
        var usuarios = List.of(Map.of("username", "usuario_test"));
        controller.sync(Map.of("usuarios", usuarios));
        comprobarPeticion("POST", "/api/sync", Map.of("usuarios", usuarios));
        verify(db).queryForList("SELECT * FROM productos");
        verifyNoMoreInteractions(db);
    }

    @Test
    void sincronizarConfiguracion() {
        var config = Map.of("gamaColor", "PURPURA_SALUD");
        controller.sync(Map.of("configuracion", config));
        comprobarPeticion("POST", "/api/sync", Map.of("usuarios", List.of(), "configuracion", config));
        verify(db).queryForList("SELECT * FROM productos");
        verifyNoMoreInteractions(db);
    }

    @Test
    void sincronizacionRetornaTotalProductos() {
        when(db.queryForList(
                "SELECT * FROM productos"
        )).thenReturn(List.of(productoValido()));

        var respuesta = controller.sync(Map.of());

        assertEquals(1, respuesta.get("totalProductos"));
    }

    @Test
    void sincronizacionRetornaTotalUsuarios() {
        respuestaRemota = Map.of("usuarios", List.of(Map.of("username", "usuario1"), Map.of("username", "usuario2")));
        assertEquals(2, controller.sync(Map.of()).get("totalUsuarios"));
    }

    @Test
    void sincronizacionRetornaConfiguracionAlmacenada() {
        var config = Map.of("gamaColor", "VERDE_SALUD");
        respuestaRemota = Map.of("configuracion", config);
        assertEquals(config, controller.sync(Map.of()).get("configuracion"));
    }

    // ==================== SUBIDA DE IMAGENES ====================

    private Map<String, String> subirImagenPrueba(
            String nombre,
            byte[] contenido
    ) throws IOException {

        var archivo = new MockMultipartFile(
                "imagen",
                nombre,
                "image/jpeg",
                contenido
        );

        return controller.upload(archivo);
    }

    @Test
    void subirImagenConservaContenido() throws IOException {
        byte[] contenido = {1, 2, 3, 4, 5};

        var respuesta = subirImagenPrueba(
                "prueba.jpg", contenido
        );

        Path archivo = Path.of(
                "uploads", respuesta.get("filename")
        );

        try {
            assertTrue(Files.exists(archivo));

            assertArrayEquals(
                    contenido,
                    Files.readAllBytes(archivo)
            );
        } finally {
            Files.deleteIfExists(archivo);
        }
    }

    @Test
    void subirImagenRetornaUrlCorrecta() throws IOException {
        var respuesta = subirImagenPrueba(
                "prueba.jpg", new byte[]{1, 2, 3}
        );

        try {
            assertEquals(
                    "http://10.0.2.2:3000/uploads/"
                            + respuesta.get("filename"),
                    respuesta.get("url")
            );
        } finally {
            Files.deleteIfExists(Path.of(
                    "uploads", respuesta.get("filename")
            ));
        }
    }

    @Test
    void subirImagenConservaExtensionPng() throws IOException {
        var respuesta = subirImagenPrueba(
                "prueba.png", new byte[]{1, 2, 3}
        );

        try {
            assertTrue(
                    respuesta.get("filename").endsWith(".png")
            );
        } finally {
            Files.deleteIfExists(Path.of(
                    "uploads", respuesta.get("filename")
            ));
        }
    }

    @Test
    void subirImagenSinExtensionUtilizaJpg() throws IOException {
        var respuesta = subirImagenPrueba(
                "prueba", new byte[]{1, 2, 3}
        );

        try {
            assertTrue(
                    respuesta.get("filename").endsWith(".jpg")
            );
        } finally {
            Files.deleteIfExists(Path.of(
                    "uploads", respuesta.get("filename")
            ));
        }
    }

    @Test
    void subirImagenGeneraNombreUnico() throws IOException {
        var primera = subirImagenPrueba(
                "prueba.jpg", new byte[]{1}
        );

        try {
            var segunda = subirImagenPrueba(
                    "prueba.jpg", new byte[]{2}
            );

            try {
                assertNotEquals(
                        primera.get("filename"),
                        segunda.get("filename")
                );
            } finally {
                Files.deleteIfExists(Path.of(
                        "uploads", segunda.get("filename")
                ));
            }
        } finally {
            Files.deleteIfExists(Path.of(
                    "uploads", primera.get("filename")
            ));
        }
    }

    @Test
    void subirImagenLimpiaCaracteresDeExtension()
            throws IOException {

        var respuesta = subirImagenPrueba(
                "prueba.j$p#g", new byte[]{1, 2, 3}
        );

        try {
            assertTrue(
                    respuesta.get("filename").endsWith(".jpg")
            );

            assertFalse(
                    respuesta.get("filename").contains("$")
            );

            assertFalse(
                    respuesta.get("filename").contains("#")
            );
        } finally {
            Files.deleteIfExists(Path.of(
                    "uploads", respuesta.get("filename")
            ));
        }
    }

    @Test
    void eliminarUsuarioRemoto() {
        respuestaRemota = Map.of("mensaje", "Usuario eliminado correctamente");
        var respuesta = controller.eliminarUsuario("usuario_test");
        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(respuestaRemota, respuesta.getBody());
        comprobarPeticion("DELETE", "/api/usuarios/usuario_test", Map.of());
        verifyNoInteractions(db);
    }

    @Test
    void eliminarUsuarioProtegidoRetorna403() {
        estadoRemoto = 403;
        assertEquals(HttpStatus.FORBIDDEN, controller.eliminarUsuario("blorex").getStatusCode());
        comprobarPeticion("DELETE", "/api/usuarios/blorex", Map.of());
        verifyNoInteractions(db);
    }

    @Test
    void eliminarUsuarioServicioNoDisponible() {
        servidor.stop(0);
        servidor = null;
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, controller.eliminarUsuario("usuario_test").getStatusCode());
    }

    @Test
    void consultarUsuariosServicioNoDisponible() {
        servidor.stop(0);
        servidor = null;
        var error = assertThrows(ResponseStatusException.class, () -> controller.usuarios());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
    }

    @Test
    void sincronizacionServicioRetornaError() {
        estadoRemoto = 500;
        var error = assertThrows(ResponseStatusException.class, () -> controller.sync(Map.of()));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
    }

    @Test
    void consultarUsuariosRespuestaVacia() {
        estadoRemoto = 204;
        var error = assertThrows(ResponseStatusException.class, () -> controller.usuarios());
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void sincronizacionReenviaUsuariosEliminados() {
        respuestaRemota = Map.of("usuariosEliminados", List.of("usuario_test"));
        assertEquals(List.of("usuario_test"), controller.sync(Map.of()).get("usuariosEliminados"));
    }

    @Test
    void sincronizacionSinUsuariosEliminadosRetornaListaVacia() {
        assertEquals(List.of(), controller.sync(Map.of()).get("usuariosEliminados"));
    }
}
