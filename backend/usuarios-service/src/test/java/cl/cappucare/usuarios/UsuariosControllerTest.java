package cl.cappucare.usuarios;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuariosControllerTest {
    private JdbcTemplate db;
    private UsuariosController controller;

    @BeforeEach
    void prepararPruebas() {
        db = mock(JdbcTemplate.class);
        controller = new UsuariosController(db);
    }

    @Test
    void eliminarUsuarioCorrectamente() {
        var respuesta = controller.eliminarUsuario("usuario_test");

        assertEquals(200, respuesta.getStatusCode().value());

        verify(db).update(
                "INSERT OR IGNORE INTO usuarios_eliminados(username) VALUES(?)",
                "usuario_test"
        );

        verify(db).update(
                "DELETE FROM usuarios WHERE username COLLATE NOCASE = ?",
                "usuario_test"
        );
    }

    @Test
    void eliminarUsuarioConEspacios() {
        var respuesta = controller.eliminarUsuario("  usuario_test  ");

        assertEquals(200, respuesta.getStatusCode().value());

        verify(db).update(
                "DELETE FROM usuarios WHERE username COLLATE NOCASE = ?",
                "usuario_test"
        );
    }

    @Test
    void eliminarUsuarioVacio() {
        var respuesta = controller.eliminarUsuario("");

        assertEquals(400, respuesta.getStatusCode().value());

        verifyNoInteractions(db);
    }

    @Test
    void eliminarUsuarioSoloEspacios() {
        var respuesta = controller.eliminarUsuario("   ");

        assertEquals(400, respuesta.getStatusCode().value());

        verifyNoInteractions(db);
    }

    @Test
    void protegerUsuarioPrincipalTI() {
        var respuesta = controller.eliminarUsuario("blorex");

        assertEquals(403, respuesta.getStatusCode().value());

        verifyNoInteractions(db);
    }

    @Test
    void protegerUsuarioPrincipalConMayusculas() {
        var respuesta = controller.eliminarUsuario("BLOREX");

        assertEquals(403, respuesta.getStatusCode().value());

        verifyNoInteractions(db);
    }

    @Test
    void protegerUsuarioPrincipalConEspacios() {
        var respuesta = controller.eliminarUsuario("  blorex  ");

        assertEquals(403, respuesta.getStatusCode().value());

        verifyNoInteractions(db);
    }

    @Test
    void eliminarUsuarioRepetidamente() {
        var primera = controller.eliminarUsuario("usuario_test");
        var segunda = controller.eliminarUsuario("usuario_test");

        assertEquals(200, primera.getStatusCode().value());
        assertEquals(200, segunda.getStatusCode().value());

        verify(db, times(2)).update(
                "INSERT OR IGNORE INTO usuarios_eliminados(username) VALUES(?)",
                "usuario_test"
        );

        verify(db, times(2)).update(
                "DELETE FROM usuarios WHERE username COLLATE NOCASE = ?",
                "usuario_test"
        );
    }

    @Test
    void sincronizacionIgnoraUsuarioSinNombre() {
        controller.sync(Map.of(
                "usuarios",
                List.of(Map.of("username", ""))
        ));

        verify(db, never()).update(anyString());
    }

    @Test
    void sincronizacionNoReincorporaUsuarioEliminado() {
        when(db.queryForObject(
                "SELECT COUNT(*) FROM usuarios_eliminados WHERE username COLLATE NOCASE = ?",
                Integer.class,
                "usuario_test"
        )).thenReturn(1);

        controller.sync(Map.of(
                "usuarios",
                List.of(Map.of("username", "usuario_test"))
        ));

        verify(db).queryForObject(
                "SELECT COUNT(*) FROM usuarios_eliminados WHERE username COLLATE NOCASE = ?",
                Integer.class,
                "usuario_test"
        );

        verify(db, never()).update(
                anyString(),
                any(Object[].class)
        );
    }

    @Test
    void sincronizacionRetornaUsuariosEliminados() {
        when(db.queryForList(
                "SELECT username FROM usuarios_eliminados",
                String.class
        )).thenReturn(List.of(
                "usuario_eliminado1",
                "usuario_eliminado2"
        ));

        var respuesta = controller.sync(Map.of());

        assertEquals(
                List.of("usuario_eliminado1", "usuario_eliminado2"),
                respuesta.get("usuariosEliminados")
        );
    }

    @Test
    void sincronizacionRetornaListaEliminadosVacia() {
        when(db.queryForList(
                "SELECT username FROM usuarios_eliminados",
                String.class
        )).thenReturn(List.of());

        var respuesta = controller.sync(Map.of());

        assertEquals(
                List.of(),
                respuesta.get("usuariosEliminados")
        );
    }
    @Test
    void consultarUsuariosSinRegistros() {
        when(db.queryForList(
                "SELECT * FROM usuarios"
        )).thenReturn(List.of());

        var respuesta = controller.usuarios();

        assertEquals(
                List.of(),
                respuesta.get("usuarios")
        );
    }

    @Test
    void consultarUsuariosConRegistros() {
        var usuario = Map.<String, Object>of(
                "username", "usuario_test",
                "nombreCompleto", "Usuario de prueba",
                "rol", "Vendedor"
        );

        when(db.queryForList(
                "SELECT * FROM usuarios"
        )).thenReturn(List.of(usuario));

        var respuesta = controller.usuarios();

        assertEquals(
                List.of(usuario),
                respuesta.get("usuarios")
        );
    }

    @Test
    void consultarConfiguracionVacia() {
        var respuesta = controller.config();

        assertEquals(
                Map.of(),
                respuesta.get("configuracion")
        );
    }

    @Test
    void consultarConfiguracionExistente() {
        when(db.queryForList(
                "SELECT * FROM configuracion"
        )).thenReturn(List.of(
                Map.of(
                        "clave", "gamaColor",
                        "valor", "VERDE_SALUD"
                ),
                Map.of(
                        "clave", "logoAppUri",
                        "valor", "logo.jpg"
                )
        ));

        var respuesta = controller.config();

        assertEquals(
                Map.of(
                        "gamaColor", "VERDE_SALUD",
                        "logoAppUri", "logo.jpg"
                ),
                respuesta.get("configuracion")
        );
    }

    @Test
    void guardarGamaColor() {
        controller.configPost(
                Map.of("gamaColor", "AZUL_HOSPITALARIO")
        );

        verify(db).update(
                "INSERT OR REPLACE INTO configuracion(clave,valor) VALUES(?,?)",
                "gamaColor",
                "AZUL_HOSPITALARIO"
        );
    }

    @Test
    void guardarLogoAplicacion() {
        controller.configPost(
                Map.of("logoAppUri", "logo.jpg")
        );

        verify(db).update(
                "INSERT OR REPLACE INTO configuracion(clave,valor) VALUES(?,?)",
                "logoAppUri",
                "logo.jpg"
        );
    }

    @Test
    void guardarConfiguracionCompleta() {
        controller.configPost(Map.of(
                "logoAppUri", "logo.jpg",
                "gamaColor", "VERDE_SALUD"
        ));

        verify(db).update(
                "INSERT OR REPLACE INTO configuracion(clave,valor) VALUES(?,?)",
                "logoAppUri",
                "logo.jpg"
        );

        verify(db).update(
                "INSERT OR REPLACE INTO configuracion(clave,valor) VALUES(?,?)",
                "gamaColor",
                "VERDE_SALUD"
        );
    }

    @Test
    void configuracionIgnoraCamposDesconocidos() {
        controller.configPost(
                Map.of("campoDesconocido", "valor")
        );

        verifyNoInteractions(db);
    }

    @Test
    void configuracionIgnoraValoresVacios() {
        controller.configPost(Map.of(
                "logoAppUri", "",
                "gamaColor", ""
        ));

        verifyNoInteractions(db);
    }

    @Test
    void configuracionIgnoraValoresNulos() {
        Map<String, Object> datos = new HashMap<>();

        datos.put("logoAppUri", null);
        datos.put("gamaColor", null);

        controller.configPost(datos);

        verifyNoInteractions(db);
    }

    @Test
    void guardarConfiguracionRetornaMensaje() {
        var respuesta = controller.configPost(Map.of());

        assertNotNull(respuesta.get("mensaje"));
    }

    @Test
    void sincronizacionVaciaRetornaTotalesCero() {
        var respuesta = controller.sync(Map.of());

        assertEquals(0, respuesta.get("totalUsuarios"));
    }

    @Test
    void sincronizacionRetornaEstructuraCompleta() {
        var respuesta = controller.sync(Map.of());

        assertTrue(respuesta.containsKey("mensaje"));

        assertTrue(respuesta.containsKey("totalUsuarios"));

        assertTrue(respuesta.containsKey("usuarios"));
        assertTrue(respuesta.containsKey("configuracion"));
    }

    @Test
    void sincronizacionIgnoraElementosQueNoSonMapas() {
        var respuesta = controller.sync(Map.of(

                "usuarios", List.of(false, "invalido")
        ));

        assertEquals(0, respuesta.get("totalUsuarios"));
    }

    @Test
    void sincronizacionIgnoraColeccionesInvalidas() {
        var respuesta = controller.sync(Map.of(

                "usuarios", 123,
                "configuracion", false
        ));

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

        controller.sync(Map.of(
                "usuarios", List.of(usuario)
        ));

        verify(db).update(
                anyString(),
                eq("usuario_test"),
                eq("Prueba1234"),
                eq("Usuario de prueba"),
                eq("Vendedor"),
                eq("Ventas y Mostrador"),
                eq("prueba@example.com"),
                eq("+56912345678"),
                eq("Direccion de prueba"),
                eq("Bodega de prueba"),
                eq("foto.jpg"),
                eq("08/12/2026"),
                eq("10:00")
        );
    }

    @Test
    void sincronizarUsuarioConValoresPredeterminados() {
        controller.sync(Map.of(
                "usuarios",
                List.of(Map.of("username", "usuario_test"))
        ));

        verify(db).update(
                anyString(),
                eq("usuario_test"),
                eq("1234"),
                eq("usuario_test"),
                eq("Vendedor"),
                eq("Ventas y Mostrador"),
                eq(""),
                eq(""),
                eq(""),
                eq("Bodega Central XXXX"),
                eq(""),
                eq(""),
                eq("Sesión Inactiva")
        );
    }

    @Test
    void sincronizarConfiguracion() {
        controller.sync(Map.of(
                "configuracion",
                Map.of("gamaColor", "PURPURA_SALUD")
        ));

        verify(db).update(
                "INSERT OR REPLACE INTO configuracion(clave,valor) VALUES(?,?)",
                "gamaColor",
                "PURPURA_SALUD"
        );
    }

    @Test
    void sincronizacionRetornaTotalUsuarios() {
        when(db.queryForList(
                "SELECT * FROM usuarios"
        )).thenReturn(List.of(
                Map.of("username", "usuario1"),
                Map.of("username", "usuario2")
        ));

        var respuesta = controller.sync(Map.of());

        assertEquals(2, respuesta.get("totalUsuarios"));
    }

    @Test
    void sincronizacionRetornaConfiguracionAlmacenada() {
        when(db.queryForList(
                "SELECT * FROM configuracion"
        )).thenReturn(List.of(
                Map.of(
                        "clave", "gamaColor",
                        "valor", "VERDE_SALUD"
                )
        ));

        var respuesta = controller.sync(Map.of());

        assertEquals(
                Map.of("gamaColor", "VERDE_SALUD"),
                respuesta.get("configuracion")
        );
    }
}
