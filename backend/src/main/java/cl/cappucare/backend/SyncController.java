package cl.cappucare.backend;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import org.springframework.dao.DuplicateKeyException;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;

@RestController
@RequestMapping("/api")
public class SyncController {

 private final JdbcTemplate db;

 @Value("${cappucare.usuarios.url:http://localhost:3001}")
 private String usuariosUrl = "http://localhost:3001";

 private Map<String, Object> llamarUsuarios(String ruta, Map<String, Object> payload) {
  var factory = new SimpleClientHttpRequestFactory();
  factory.setConnectTimeout(3000);
  factory.setReadTimeout(5000);
  var cliente = RestClient.builder().baseUrl(usuariosUrl).requestFactory(factory).build();
  var tipo = new ParameterizedTypeReference<Map<String, Object>>() {};
  try {
   var respuesta = payload == null
           ? cliente.get().uri(ruta).retrieve().body(tipo)
           : cliente.post().uri(ruta).contentType(MediaType.APPLICATION_JSON)
                   .body(payload).retrieve().body(tipo);
   if (respuesta == null) {
    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Respuesta vacía del servicio de usuarios");
   }
   return respuesta;
  } catch (RestClientException e) {
   throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Servicio de usuarios no disponible", e);
  }
 }


 public SyncController(JdbcTemplate db) {
  this.db = db;
 }

 // ==================== PRODUCTOS ====================

 private List<Map<String, Object>> productos() {
  List<Map<String, Object>> rows =
          db.queryForList("SELECT * FROM productos");

  for (var row : rows) {
   Object imgs = row.get("imagenes");

   row.put("imagenes",
           imgs == null || imgs.toString().isEmpty()
                   ? List.of()
                   : Arrays.asList(imgs.toString().split(";")));
  }

  return rows;
 }

 @GetMapping("/productos")
 public Map<String, Object> productosGet() {
  return Map.of("productos", productos());
 }

 // Crear producto
 @PostMapping("/productos")
 public ResponseEntity<Map<String, Object>> crearProducto(
         @RequestBody Map<String, Object> p) {

  String error = validarProducto(p);

  if (error != null) {
   return ResponseEntity.badRequest()
           .body(Map.of("mensaje", error));
  }

  String codigo = str(p, "codigo", "").trim();

  Integer existentes = db.queryForObject(
          "SELECT COUNT(*) FROM productos WHERE codigo = ?",
          Integer.class,
          codigo
  );

  if (existentes != null && existentes > 0) {
   return ResponseEntity.status(HttpStatus.CONFLICT)
           .body(Map.of("mensaje", "El código ya existe"));
  }

  try {
   db.update(
           "INSERT INTO productos(codigo,nombre,descripcion,valor,cantidadDisponible,unidadMedida,nivelMinimo,estadoStock,imagenes) VALUES(?,?,?,?,?,?,?,?,?)",
           codigo,
           str(p, "nombre", "").trim(),
           str(p, "descripcion", ""),
           p.get("valor"),
           p.get("cantidadDisponible"),
           str(p, "unidadMedida", "un"),
           p.get("nivelMinimo"),
           calcularEstadoStock(p),
           imgs(p.get("imagenes"))
   );
  } catch (DuplicateKeyException e) {
   return ResponseEntity.status(HttpStatus.CONFLICT)
           .body(Map.of("mensaje", "El código ya existe"));
  }

  return ResponseEntity.status(HttpStatus.CREATED)
          .body(Map.of(
                  "mensaje", "Producto creado correctamente",
                  "codigo", codigo
          ));
 }

 // Actualizar producto
 @PutMapping("/productos/{codigo}")
 public ResponseEntity<Map<String, Object>> actualizarProducto(
         @PathVariable String codigo,
         @RequestBody Map<String, Object> p) {

  if (p.containsKey("codigo")
          && !codigo.equals(str(p, "codigo", ""))) {
   return ResponseEntity.badRequest()
           .body(Map.of(
                   "mensaje", "No se puede modificar el código del producto"
           ));
  }

  Map<String, Object> datos = new HashMap<>(p);
  datos.put("codigo", codigo);

  String error = validarProducto(datos);

  if (error != null) {
   return ResponseEntity.badRequest()
           .body(Map.of("mensaje", error));
  }

  int actualizados = db.update(
          "UPDATE productos SET nombre=?, descripcion=?, valor=?, cantidadDisponible=?, unidadMedida=?, nivelMinimo=?, estadoStock=?, imagenes=? WHERE codigo=?",
          str(datos, "nombre", "").trim(),
          str(datos, "descripcion", ""),
          datos.get("valor"),
          datos.get("cantidadDisponible"),
          str(datos, "unidadMedida", "un"),
          datos.get("nivelMinimo"),
          calcularEstadoStock(datos),
          imgs(datos.get("imagenes")),
          codigo
  );

  if (actualizados == 0) {
   return ResponseEntity.status(HttpStatus.NOT_FOUND)
           .body(Map.of("mensaje", "Producto no encontrado"));
  }

  return ResponseEntity.ok(
          Map.of("mensaje", "Producto actualizado correctamente")
  );
 }

 // Eliminar producto
 @DeleteMapping("/productos/{codigo}")
 public ResponseEntity<Map<String, Object>> eliminarProducto(
         @PathVariable String codigo) {

  int eliminados = db.update(
          "DELETE FROM productos WHERE codigo = ?",
          codigo
  );

  if (eliminados == 0) {
   return ResponseEntity.status(HttpStatus.NOT_FOUND)
           .body(Map.of("mensaje", "Producto no encontrado"));
  }

  return ResponseEntity.ok(
          Map.of("mensaje", "Producto eliminado correctamente")
  );
 }

 // Validación de productos
 private static String validarProducto(Map<String, Object> p) {

  if (str(p, "codigo", "").isBlank()) {
   return "El código es obligatorio";
  }

  if (str(p, "nombre", "").isBlank()) {
   return "El nombre es obligatorio";
  }

  if (str(p, "unidadMedida", "").isBlank()) {
   return "La unidad de medida es obligatoria";
  }

  Object valor = p.get("valor");
  Object cantidad = p.get("cantidadDisponible");
  Object minimo = p.get("nivelMinimo");

  if (!(valor instanceof Number n)
          || !Double.isFinite(n.doubleValue())
          || n.doubleValue() < 0) {
   return "El valor debe ser un número mayor o igual a cero";
  }

  if (!enteroNoNegativo(cantidad)) {
   return "La cantidad disponible debe ser un entero no negativo";
  }

  if (!enteroNoNegativo(minimo)) {
   return "El nivel mínimo debe ser un entero no negativo";
  }

  return null;
 }

 private static boolean enteroNoNegativo(Object valor) {
  if (!(valor instanceof Number n)) {
   return false;
  }

  double numero = n.doubleValue();

  return Double.isFinite(numero)
          && numero >= 0
          && numero <= Integer.MAX_VALUE
          && numero == Math.floor(numero);
 }

 private static String calcularEstadoStock(Map<String, Object> p) {

  int cantidad = ((Number) p.get("cantidadDisponible")).intValue();
  int minimo = ((Number) p.get("nivelMinimo")).intValue();

  if (cantidad <= 0) {
   return "AGOTADO";
  }

  if (cantidad <= minimo) {
   return "STOCK_BAJO";
  }

  return "DISPONIBLE";
 }

 // ==================== USUARIOS ====================

 @GetMapping("/usuarios")
 public Map<String, Object> usuarios() {
  return llamarUsuarios("/api/usuarios", null);
 }

 @DeleteMapping("/usuarios/{username}")
 public ResponseEntity<Map<String, Object>> eliminarUsuario(
         @PathVariable String username) {

  var factory = new SimpleClientHttpRequestFactory();
  factory.setConnectTimeout(3000);
  factory.setReadTimeout(5000);

  var cliente = RestClient.builder()
          .baseUrl(usuariosUrl)
          .requestFactory(factory)
          .build();

  var tipo = new ParameterizedTypeReference<Map<String, Object>>() {};

  try {
   return cliente.delete()
           .uri("/api/usuarios/{username}", username)
           .retrieve()
           .toEntity(tipo);
  } catch (RestClientResponseException e) {
   return ResponseEntity.status(e.getStatusCode())
           .body(Map.of("mensaje", "No se pudo eliminar el usuario"));
  } catch (RestClientException e) {
   return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
           .body(Map.of("mensaje", "Servicio de usuarios no disponible"));
  }
 }

 @GetMapping("/configuracion")
 public Map<String, Object> config() {
  return llamarUsuarios("/api/configuracion", null);
 }

 @PostMapping("/configuracion")
 public Map<String, Object> configPost(@RequestBody Map<String, Object> m) {
  return llamarUsuarios("/api/configuracion", m);
 }

 // ==================== SINCRONIZACIÓN MANUAL ====================

 @PostMapping("/sync")
 public Map<String, Object> sync(
         @RequestBody Map<String, Object> payload) {

  for (var p : items(payload.get("productos"))) {

   db.update(
           "INSERT OR REPLACE INTO productos(codigo,nombre,descripcion,valor,cantidadDisponible,unidadMedida,nivelMinimo,estadoStock,imagenes) VALUES(?,?,?,?,?,?,?,?,?)",
           str(p, "codigo", ""),
           str(p, "nombre", ""),
           str(p, "descripcion", ""),
           p.getOrDefault("valor", 0),
           p.getOrDefault("cantidadDisponible", 0),
           str(p, "unidadMedida", "un"),
           p.getOrDefault("nivelMinimo", 10),
           str(p, "estadoStock", "DISPONIBLE"),
           imgs(p.get("imagenes"))
   );
  }

  Map<String, Object> datosUsuarios = new HashMap<>();
  datosUsuarios.put("usuarios", items(payload.get("usuarios")));
  if (payload.get("configuracion") instanceof Map<?, ?> cfg) {
   datosUsuarios.put("configuracion", cfg);
  }
  var remoto = llamarUsuarios("/api/sync", datosUsuarios);
  var p = productos();
  var u = items(remoto.get("usuarios"));

  Map<String, Object> result = new LinkedHashMap<>();

  result.put("mensaje",
          "Sincronización exitosa de productos, usuarios y configuración");

  result.put("totalProductos", p.size());
  result.put("totalUsuarios", u.size());
  result.put("productos", p);
  result.put("usuarios", u);
  result.put("usuariosEliminados", remoto.getOrDefault("usuariosEliminados", List.of()));
  result.put("configuracion", remoto.getOrDefault("configuracion", Map.of()));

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

 private static String imgs(Object o) {

  if (o instanceof List<?> l) {
   return String.join(
           ";",
           l.stream()
                   .filter(Objects::nonNull)
                   .map(Object::toString)
                   .toList()
   );
  }

  return o == null ? "" : o.toString();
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

 // ==================== SUBIDA DE IMÁGENES ====================

 @PostMapping("/upload")
 public Map<String, String> upload(
         @RequestParam("imagen") MultipartFile file)
         throws IOException {

  Path dir = Path.of("uploads");

  Files.createDirectories(dir);

  String original = Optional
          .ofNullable(file.getOriginalFilename())
          .orElse("image.jpg");

  String ext = original.contains(".")
          ? original.substring(original.lastIndexOf('.'))
          : ".jpg";

  String name = "img-" + UUID.randomUUID()
          + ext.replaceAll("[^.a-zA-Z0-9]", "");

  try (var input = file.getInputStream()) {
   Files.copy(input, dir.resolve(name));
  }

  return Map.of(
          "url", "http://10.0.2.2:3000/uploads/" + name,
          "filename", name
  );
 }
}
