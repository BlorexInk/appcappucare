
package cl.cappucare.backend;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MedicamentoControllerTest {

 private Map<String, Object> medicamentoValido() {
  return Map.of(
          "codigo", "QR-01",
          "nombre", "Paracetamol",
          "principioActivo", "Paracetamol",
          "concentracion", "500 mg",
          "laboratorio", "Laboratorio A",
          "stock", 20
  );
 }

 @Test
 void listaMedicamentosConFormatoCompatibleConRetrofit() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.queryForList("SELECT * FROM medicamentos"))
          .thenReturn(List.of(
                  Map.of("codigo", "QR-01", "nombre", "Paracetamol", "stock", 5)
          ));

  var respuesta = new MedicamentoController(db).listar();

  assertEquals(1, ((List<?>) respuesta.get("medicamentos")).size());
  verify(db).queryForList("SELECT * FROM medicamentos");
 }

 @Test
 void codigoInexistenteDevuelve404() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.queryForList(
          "SELECT * FROM medicamentos WHERE codigo=?", "X"
  )).thenReturn(List.of());

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).buscar("X")
  );

  assertEquals(404, error.status.value());
 }

 @Test
 void buscarMedicamentoExistente() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.queryForList(
          "SELECT * FROM medicamentos WHERE codigo=?", "QR-01"
  )).thenReturn(List.of(medicamentoValido()));

  var respuesta = new MedicamentoController(db).buscar(" QR-01 ");

  assertNotNull(respuesta.get("medicamento"));
 }

 @Test
 void crearMedicamentoCorrectamente() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.update(anyString(), any(Object[].class))).thenReturn(1);

  when(db.queryForList(
          "SELECT * FROM medicamentos WHERE codigo=?", "QR-01"
  )).thenReturn(List.of(medicamentoValido()));

  var respuesta = new MedicamentoController(db).crear(medicamentoValido());

  assertEquals("Medicamento registrado correctamente", respuesta.get("mensaje"));
  assertNotNull(respuesta.get("medicamento"));

  verify(db).update(anyString(), any(Object[].class));
 }

 @Test
 void crearMedicamentoConCodigoDuplicadoDevuelve409() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.update(anyString(), any(Object[].class)))
          .thenThrow(new DuplicateKeyException("Código duplicado"));

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).crear(medicamentoValido())
  );

  assertEquals(409, error.status.value());
 }

 @Test
 void crearMedicamentoSinCodigoDevuelve400() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  Map<String, Object> datos = Map.of(
          "nombre", "Paracetamol",
          "stock", 10
  );

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).crear(datos)
  );

  assertEquals(400, error.status.value());
  verifyNoInteractions(db);
 }

 @Test
 void crearMedicamentoSinNombreDevuelve400() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  Map<String, Object> datos = Map.of(
          "codigo", "QR-01",
          "nombre", " ",
          "stock", 10
  );

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).crear(datos)
  );

  assertEquals(400, error.status.value());
 }

 @Test
 void crearMedicamentoConStockNegativoDevuelve400() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  Map<String, Object> datos = Map.of(
          "codigo", "QR-01",
          "nombre", "Paracetamol",
          "stock", -5
  );

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).crear(datos)
  );

  assertEquals(400, error.status.value());
 }

 @Test
 void crearMedicamentoConStockDecimalDevuelve400() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  Map<String, Object> datos = Map.of(
          "codigo", "QR-01",
          "nombre", "Paracetamol",
          "stock", 5.5
  );

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).crear(datos)
  );

  assertEquals(400, error.status.value());
 }

 @Test
 void editarMedicamentoExistente() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.update(anyString(), any(Object[].class))).thenReturn(1);

  when(db.queryForList(
          "SELECT * FROM medicamentos WHERE codigo=?", "QR-01"
  )).thenReturn(List.of(medicamentoValido()));

  var respuesta = new MedicamentoController(db)
          .editar("QR-01", medicamentoValido());

  assertEquals("Medicamento actualizado correctamente", respuesta.get("mensaje"));
  assertNotNull(respuesta.get("medicamento"));
 }

 @Test
 void editarMedicamentoInexistenteDevuelve404() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.update(anyString(), any(Object[].class))).thenReturn(0);

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db)
                  .editar("NO-EXISTE", medicamentoValido())
  );

  assertEquals(404, error.status.value());
 }

 @Test
 void editarSinNombreDevuelve400() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  Map<String, Object> datos = Map.of(
          "nombre", "",
          "stock", 10
  );

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).editar("QR-01", datos)
  );

  assertEquals(400, error.status.value());
 }

 @Test
 void borrarMedicamentoExistente() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.update(anyString(), any(Object[].class))).thenReturn(1);

  var respuesta = new MedicamentoController(db).borrar("QR-01");

  assertEquals("Medicamento eliminado correctamente", respuesta.get("mensaje"));
  assertEquals("QR-01", respuesta.get("codigoEliminado"));
 }

 @Test
 void borrarMedicamentoInexistenteDevuelve404() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  when(db.update(anyString(), any(Object[].class))).thenReturn(0);

  ApiError error = assertThrows(
          ApiError.class,
          () -> new MedicamentoController(db).borrar("NO-EXISTE")
  );

  assertEquals(404, error.status.value());
 }

 @Test
 void stockAusenteSeConsideraCero() {
  JdbcTemplate db = mock(JdbcTemplate.class);

  Map<String, Object> datos = Map.of(
          "codigo", "QR-01",
          "nombre", "Paracetamol"
  );

  when(db.update(anyString(), any(Object[].class))).thenReturn(1);

  when(db.queryForList(
          "SELECT * FROM medicamentos WHERE codigo=?", "QR-01"
  )).thenReturn(List.of(medicamentoValido()));

  assertDoesNotThrow(
          () -> new MedicamentoController(db).crear(datos)
  );
 }
}
