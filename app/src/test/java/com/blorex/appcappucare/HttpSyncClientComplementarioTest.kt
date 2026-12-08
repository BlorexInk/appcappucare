package com.blorex.appcappucare

import android.app.Application
import android.content.Context
import android.net.Uri
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.repository.*
import com.blorex.appcappucare.repository.sync.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import okhttp3.mockwebserver.*
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class HttpSyncClientComplementarioTest {
    private val contexto get() = RuntimeEnvironment.getApplication()
    private lateinit var servidor: MockWebServer
    private val base get() = servidor.url("/").toString().trimEnd('/')
    private val productos get() = ProductosRepository.getProductosFicticios() as MutableList<Producto>
    private val usuarios get() = AuthRepository.obtenerUsuarios() as MutableList<Usuario>
    private lateinit var productosPrevios: List<Producto>
    private lateinit var usuariosPrevios: List<Usuario>
    private lateinit var logoPrevio: String
    private lateinit var gamaPrevia: GamaColorApp
    private val producto = Producto("SYNC-001", "Producto prueba", "Descripcion", 1000.0, 20, "un", 5, EstadoStock.DISPONIBLE, emptyList())
    private val usuario = AuthRepository.usuariosPorDefecto.first().copy(username = "sync_local", password = "ClavePrueba123", email = "local@example.com")
    private val archivos = mutableListOf<File>()
    private fun limpiarPreferencias() {
        for (nombre in listOf("cappucare_sincronizacion", "cappucare_imagenes_sincronizadas")) {
            contexto.getSharedPreferences(nombre, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }
    @Before fun preparar() {
        servidor = MockWebServer(); servidor.start()
        Dispatchers.setMain(UnconfinedTestDispatcher())
        productosPrevios = productos.toList(); usuariosPrevios = usuarios.toList()
        logoPrevio = ConfiguracionAppRepository.logoAppUri
        gamaPrevia = ConfiguracionAppRepository.gamaColorSeleccionada
        productos.clear(); productos.add(producto)
        usuarios.clear(); usuarios.add(usuario)
        ConfiguracionAppRepository.logoAppUri = "asset://local.png"
        ConfiguracionAppRepository.gamaColorSeleccionada = GamaColorApp.VERDE_SALUD
        limpiarPreferencias()
    }
    @After fun limpiar() {
        productos.clear(); productos.addAll(productosPrevios)
        usuarios.clear(); usuarios.addAll(usuariosPrevios)
        ConfiguracionAppRepository.logoAppUri = logoPrevio
        ConfiguracionAppRepository.gamaColorSeleccionada = gamaPrevia
        archivos.forEach { it.delete() }
        limpiarPreferencias(); Dispatchers.resetMain(); servidor.shutdown()
    }
    private fun respuesta(cuerpo: String = "{}", codigo: Int = 200) {
        servidor.enqueue(MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(cuerpo))
    }
    private suspend fun sync() = HttpSyncClient.procesarSincronizacionCompleta(contexto, base)
    private fun peticion() = requireNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
    private fun foto(): String {
        val f = File.createTempFile("sync_foto", ".jpg", contexto.cacheDir)
        archivos.add(f); f.writeBytes(byteArrayOf(1,2,3)); return Uri.fromFile(f).toString()
    }
    @Test fun enviaUsuarioCompleto() = runBlocking {
        respuesta(); assertTrue(sync().exitoso)
        val u = JSONObject(peticion().body.readUtf8()).getJSONArray("usuarios").getJSONObject(0)
        val esperado = mapOf("username" to usuario.username, "password" to usuario.password, "nombreCompleto" to usuario.nombreCompleto, "rol" to usuario.rol, "categoriaCargo" to usuario.categoriaCargo, "email" to usuario.email, "telefono" to usuario.telefono, "direccion" to usuario.direccion, "ubicacionBodega" to usuario.ubicacionBodega, "fotoPerfilUrl" to usuario.fotoPerfilUrl, "fechaRegistro" to usuario.fechaRegistro, "horaInicioSesion" to usuario.horaInicioSesion)
        esperado.forEach { (k,v) -> assertEquals(k,v,u.getString(k)) }
    }
    @Test fun recibeUsuarioCompleto() = runBlocking {
        respuesta("""{"usuarios":[{"username":"remoto","password":"Nueva123","nombreCompleto":"Remoto","rol":"TI","categoriaCargo":"Sistemas / TI","email":"remoto@example.com","telefono":"123456789","direccion":"Calle 1","ubicacionBodega":"Bodega 2","fotoPerfilUrl":"foto.jpg","fechaRegistro":"01/01/2026","horaInicioSesion":"10:00"}]}""")
        assertTrue(sync().exitoso)
        val u = usuarios.single { it.username == "remoto" }
        assertEquals("Nueva123",u.password); assertEquals("Remoto",u.nombreCompleto); assertEquals("TI",u.rol)
        assertEquals("Sistemas / TI",u.categoriaCargo); assertEquals("remoto@example.com",u.email); assertEquals("123456789",u.telefono)
        assertEquals("Calle 1",u.direccion); assertEquals("Bodega 2",u.ubicacionBodega); assertEquals("foto.jpg",u.fotoPerfilUrl)
        assertEquals("01/01/2026",u.fechaRegistro); assertEquals("10:00",u.horaInicioSesion)
    }
    @Test fun usuarioConCamposAusentes() = runBlocking {
        respuesta("""{"usuarios":[{"username":"minimo"}]}"""); assertTrue(sync().exitoso)
        val u = usuarios.single { it.username == "minimo" }
        assertEquals("minimo",u.nombreCompleto); assertEquals("Vendedor",u.rol); assertEquals("1234",u.password); assertEquals("",u.telefono)
    }
    @Test fun correoVacioUsaPredeterminado() = runBlocking {
        respuesta("""{"usuarios":[{"username":"remoto","email":" "}]}"""); assertTrue(sync().exitoso)
        assertEquals("blorexink@gmail.com",usuarios.single { it.username == "remoto" }.email)
    }
    @Test fun actualizaUsuarioExistente() = runBlocking {
        respuesta("""{"usuarios":[{"username":"sync_local","password":"Actualizada123"}]}"""); assertTrue(sync().exitoso)
        assertEquals(1,usuarios.size); assertEquals("Actualizada123",usuarios.single().password)
    }
    @Test fun usuarioSinUsernameFalla() = runBlocking {
        respuesta("""{"usuarios":[{}]}"""); assertFalse(sync().exitoso)
    }
    @Test fun aplicaLogoYGama() = runBlocking {
        respuesta("""{"configuracion":{"logoAppUri":"https://example.com/logo.png","gamaColor":"ROJO_PALIDO"}}"""); assertTrue(sync().exitoso)
        assertEquals("https://example.com/logo.png",ConfiguracionAppRepository.logoAppUri); assertEquals(GamaColorApp.ROJO_PALIDO,ConfiguracionAppRepository.gamaColorSeleccionada)
    }
    @Test fun gamaInvalidaConservaActual() = runBlocking {
        respuesta("""{"configuracion":{"gamaColor":"INVALIDA"}}"""); assertTrue(sync().exitoso)
        assertEquals(GamaColorApp.VERDE_SALUD,ConfiguracionAppRepository.gamaColorSeleccionada); assertEquals("asset://local.png",ConfiguracionAppRepository.logoAppUri)
    }
    @Test fun configuracionVaciaConservaValores() = runBlocking {
        respuesta("""{"configuracion":{"logoAppUri":"","gamaColor":" "}}"""); assertTrue(sync().exitoso)
        assertEquals("asset://local.png",ConfiguracionAppRepository.logoAppUri); assertEquals(GamaColorApp.VERDE_SALUD,ConfiguracionAppRepository.gamaColorSeleccionada)
    }
    @Test fun configuracionSinCampos() = runBlocking {
        respuesta("""{"configuracion":{}}"""); assertTrue(sync().exitoso)
        assertEquals("asset://local.png",ConfiguracionAppRepository.logoAppUri); assertEquals(GamaColorApp.VERDE_SALUD,ConfiguracionAppRepository.gamaColorSeleccionada)
    }
    @Test fun conteoPredeterminado() = runBlocking {
        respuesta(); val r = sync(); assertTrue(r.exitoso); assertEquals(2,r.totalSincronizados)
    }
    @Test fun productoRecreadoNoSeElimina() = runBlocking {
        EliminacionesPendientesRepository.registrar(contexto,producto.codigo)
        respuesta(); assertTrue(sync().exitoso); assertEquals("/api/sync",peticion().path); assertEquals(1,servidor.requestCount)
    }
    @Test fun fotoLocalSeSubeAntesDeSync() = runBlocking {
        val uri = foto(); val remota = "$base/uploads/prueba.jpg"
        productos[0] = producto.copy(imagenes = listOf(uri,"asset://otra.jpg"))
        respuesta("""{"url":"$remota"}"""); respuesta()
        assertTrue(sync().exitoso); assertEquals("/api/upload",peticion().path)
        val p = peticion(); assertEquals("/api/sync",p.path)
        val imgs = JSONObject(p.body.readUtf8()).getJSONArray("productos").getJSONObject(0).getJSONArray("imagenes")
        assertEquals(remota,imgs.getString(0)); assertEquals("asset://otra.jpg",imgs.getString(1)); assertEquals(uri,productos[0].imagenes.first())
    }
    @Test fun falloFotoInterrumpeSync() = runBlocking {
        val uri = foto(); productos[0] = producto.copy(imagenes = listOf(uri))
        respuesta(codigo = 500); assertFalse(sync().exitoso); assertEquals(1,servidor.requestCount); assertEquals(uri,productos[0].imagenes.first())
    }
    @Test fun cacheConUrlInvalidaPermiteNuevaSubida() = runBlocking {
        val uri = foto(); val remota = "$base/uploads/nueva.jpg"
        contexto.getSharedPreferences("cappucare_imagenes_sincronizadas",Context.MODE_PRIVATE).edit().putString("$base|$uri","url-invalida").commit()
        respuesta("""{"url":"$remota"}""")
        assertEquals(remota,withContext(Dispatchers.IO) { HttpSyncClient.subirImagenBinariaServidor(contexto,base,uri) })
        assertEquals("/api/upload",peticion().path)
    }
}
