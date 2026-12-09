package cl.cappucare.usuarios;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@RestController
@RequestMapping("/api")
public class UsuariosController {

    private final JdbcTemplate db;

    public UsuariosController(JdbcTemplate db) {
        this.db = db;
    }

// ==================== USUARIOS ====================

 @GetMapping("/usuarios")
 public Map<String, Object> usuarios() {
  return Map.of(
          "usuarios",
          db.queryForList("SELECT * FROM usuarios")
  );
 }
 @Transactional
 @DeleteMapping("/usuarios/{username}")
 public ResponseEntity<Map<String, Object>> eliminarUsuario(
         @PathVariable String username) {

  String usuario = username.trim();

  if (usuario.isBlank()) {
   return ResponseEntity.badRequest()
           .body(Map.of("mensaje", "El usuario es obligatorio"));
  }

  if (usuario.equalsIgnoreCase("blorex")) {
   return ResponseEntity.status(403)
           .body(Map.of("mensaje",
                   "No se puede eliminar la cuenta TI principal"));
  }

  db.update(
          "INSERT OR IGNORE INTO usuarios_eliminados(username) VALUES(?)",
          usuario
  );

  db.update(
          "DELETE FROM usuarios WHERE username COLLATE NOCASE = ?",
          usuario
  );

  return ResponseEntity.ok(
          Map.of("mensaje", "Usuario eliminado correctamente")
  );
 }

 // ==================== CONFIGURACIÓN ====================

 @GetMapping("/configuracion")
 public Map<String, Object> config() {
  return Map.of("configuracion", configMap());
 }

 private Map<String, Object> configMap() {

  Map<String, Object> result = new HashMap<>();

  db.queryForList("SELECT * FROM configuracion")
          .forEach(r -> result.put(
                  r.get("clave").toString(),
                  r.get("valor")
          ));

  return result;
 }

 private void guardarConfig(Map<String, Object> m) {

  for (String key : List.of("logoAppUri", "gamaColor")) {

   Object v = m.get(key);

   if (v != null && !v.toString().isEmpty()) {
    db.update(
            "INSERT OR REPLACE INTO configuracion(clave,valor) VALUES(?,?)",
            key,
            v.toString()
    );
   }
  }
 }

 @PostMapping("/configuracion")
 public Map<String, Object> configPost(
         @RequestBody Map<String, Object> m) {

  guardarConfig(m);

  return Map.of(
          "mensaje",
          "Configuración de marca guardada en el servidor"
  );
 }

 // ==================== SINCRONIZACIÓN MANUAL ====================
 @Transactional
 @PostMapping("/sync")
 public Map<String, Object> sync(
         @RequestBody Map<String, Object> payload) {

  for (var u : items(payload.get("usuarios"))) {

   String username = str(u, "username", "").trim();

   if (username.isBlank()) {
    continue;
   }

   Integer eliminado = db.queryForObject(
           "SELECT COUNT(*) FROM usuarios_eliminados WHERE username COLLATE NOCASE = ?",
           Integer.class,
           username
   );

   if (eliminado != null && eliminado > 0) {
    continue;
   }

   db.update(
           "INSERT OR REPLACE INTO usuarios(username,password,nombreCompleto,rol,categoriaCargo,email,telefono,direccion,ubicacionBodega,fotoPerfilUrl,fechaRegistro,horaInicioSesion) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
           str(u, "username", ""),
           str(u, "password", "1234"),
           str(u, "nombreCompleto", str(u, "username", "")),
           str(u, "rol", "Vendedor"),
           str(u, "categoriaCargo", "Ventas y Mostrador"),
           str(u, "email", ""),
           str(u, "telefono", ""),
           str(u, "direccion", ""),
           str(u, "ubicacionBodega", "Bodega Central XXXX"),
           str(u, "fotoPerfilUrl", ""),
           str(u, "fechaRegistro", ""),
           str(u, "horaInicioSesion", "Sesión Inactiva")
   );
  }

  if (payload.get("configuracion") instanceof Map<?, ?> cfg) {

   Map<String, Object> c = new HashMap<>();

   cfg.forEach((k, v) -> c.put(k.toString(), v));

   guardarConfig(c);
  }


  var u = db.queryForList("SELECT * FROM usuarios");

  Map<String, Object> result = new LinkedHashMap<>();

  result.put("mensaje",
          "Sincronización exitosa de usuarios y configuración");


  result.put("totalUsuarios", u.size());

  result.put("usuarios", u);
  result.put("usuariosEliminados",
          db.queryForList(
                  "SELECT username FROM usuarios_eliminados",
                  String.class
          ));
  result.put("configuracion", configMap());

  return result;
 }

 // ==================== MÉTODOS AUXILIARES ====================

 private static String str(
         Map<String, Object> m,
         String k,
         String fallback) {

  Object v = m.get(k);

  return v == null ? fallback : v.toString();
 }

 private static List<Map<String, Object>> items(Object o) {

  if (!(o instanceof List<?> l)) {
   return List.of();
  }

  List<Map<String, Object>> out = new ArrayList<>();

  for (Object v : l) {

   if (v instanceof Map<?, ?> m) {

    Map<String, Object> a = new HashMap<>();

    m.forEach((k, val) -> a.put(k.toString(), val));

    out.add(a);
   }
  }

  return out;
 }


}