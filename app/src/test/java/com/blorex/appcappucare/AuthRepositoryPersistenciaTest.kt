package com.blorex.appcappucare

import android.content.Context
import androidx.room.Room
import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.repository.AuthRepository
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.dao.UsuarioDao
import com.blorex.appcappucare.room.entities.UsuarioEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import com.blorex.appcappucare.repository.sync.EliminacionesPendientesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.mockito.Mockito.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthRepositoryPersistenciaTest {
    private val repository = AuthRepository
    private val scheduler = TestCoroutineScheduler()
    private lateinit var context: Context
    private lateinit var db: AppRoomDatabase
    private val campoDb = campo("roomDatabase")
    private val campoContext = campo("appContext")
    private var dbAnterior: Any? = null
    private var contextoAnterior: Any? = null
    private var usuariosAnteriores = emptyList<Usuario>()
    private var cargadosAnterior = false
    private var errorAnterior = false
    private var teniaMarca = false
    private var marcaAnterior = false

    private fun campo(nombre: String) = AuthRepository::class.java
        .getDeclaredField(nombre).apply { isAccessible = true }

    @Suppress("UNCHECKED_CAST")
    private fun lista() = repository.obtenerUsuarios() as MutableList<Usuario>

    private fun prefs() = context.getSharedPreferences("cappucare_usuarios", Context.MODE_PRIVATE)
    private fun marcar() { assertTrue(prefs().edit().putBoolean("usuarios_inicializados", true).commit()) }
    private fun usuario(id: String = "prueba_auth") = UsuarioEntity(
        username = id, password = "Prueba1234", nombreCompleto = "Usuario de prueba",
        rol = "Vendedor", email = "prueba@example.com"
    ).toDomainModel()
    private fun guardar(u: Usuario) = db.usuarioDao().guardarOActualizarUsuario(UsuarioEntity.fromDomainModel(u))
    private fun guardados() = db.usuarioDao().obtenerTodosUsuarios().map { it.toDomainModel() }
    private fun esperar(condicion: () -> Boolean) {
        val limite = System.nanoTime() + 5_000_000_000L
        while (true) {
            scheduler.runCurrent()
            if (condicion()) return
            if (System.nanoTime() >= limite) throw AssertionError("La operacion no termino a tiempo")
            Thread.sleep(10)
        }
    }
    private fun cargar() {
        repository.cargarDesdeDb()
        esperar { repository.usuariosCargados || repository.errorCargaUsuarios }
        assertTrue(repository.usuariosCargados)
        assertFalse(repository.errorCargaUsuarios)
    }
    @Before fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        context = RuntimeEnvironment.getApplication()
        dbAnterior = campoDb.get(repository)
        contextoAnterior = campoContext.get(repository)
        usuariosAnteriores = lista().toList()
        cargadosAnterior = repository.usuariosCargados
        errorAnterior = repository.errorCargaUsuarios
        teniaMarca = prefs().contains("usuarios_inicializados")
        marcaAnterior = prefs().getBoolean("usuarios_inicializados", false)
        assertTrue(prefs().edit().remove("usuarios_inicializados").commit())
        db = Room.inMemoryDatabaseBuilder(context, AppRoomDatabase::class.java)
            .allowMainThreadQueries().build()
        campoDb.set(repository, db)
        campoContext.set(repository, context)
        lista().clear()
    }
    @After fun finalizar() {
        try {
            lista().clear()
            lista().addAll(usuariosAnteriores)
            campoDb.set(repository, dbAnterior)
            campoContext.set(repository, contextoAnterior)
            (campo("usuariosCargados\$delegate").get(repository) as androidx.compose.runtime.MutableState<Boolean>).value = cargadosAnterior
            (campo("errorCargaUsuarios\$delegate").get(repository) as androidx.compose.runtime.MutableState<Boolean>).value = errorAnterior
        } finally {
            if (::context.isInitialized) {
                val editor = prefs().edit()
                if (teniaMarca) editor.putBoolean("usuarios_inicializados", marcaAnterior) else editor.remove("usuarios_inicializados")
                editor.commit()
            }
            if (::db.isInitialized) db.close()
            Dispatchers.resetMain()
        }
    }
    @Test fun conversionConservaTodosLosCampos() {
        val u = usuario().copy(fotoPerfilUrl = "file:///foto.jpg", horaInicioSesion = "10:00", fechaRegistro = "08/12/2026")
        assertEquals(u, UsuarioEntity.fromDomainModel(u).toDomainModel())
    }
    @Test fun baseInicialmenteVacia() { assertTrue(guardados().isEmpty()) }
    @Test fun guardarVariosUsuarios() {
        val usuarios = listOf(usuario("a"), usuario("b"))
        db.usuarioDao().guardarTodos(usuarios.map { UsuarioEntity.fromDomainModel(it) })
        assertEquals(usuarios.toSet(), guardados().toSet())
    }
    @Test fun primeraCargaPrecargaUsuarios() {
        cargar()
        assertEquals(4, guardados().size)
        assertEquals(repository.usuariosPorDefecto.toSet(), lista().toSet())
        assertTrue(prefs().getBoolean("usuarios_inicializados", false))
    }
    @Test fun primeraCargaConDatosNoPrecarga() {
        guardar(usuario()); cargar()
        assertEquals(listOf(usuario()), lista().toList())
        assertTrue(prefs().getBoolean("usuarios_inicializados", false))
    }
    @Test fun baseInicializadaVaciaNoRestauraUsuarios() {
        marcar(); cargar()
        assertTrue(lista().isEmpty()); assertTrue(guardados().isEmpty())
    }
    @Test fun recargaReemplazaListaAnterior() {
        marcar(); lista().add(usuario("anterior")); guardar(usuario("nuevo")); cargar()
        assertEquals(listOf(usuario("nuevo")), lista().toList())
    }
    @Test fun recargaConservaUsuariosPersistidos() {
        marcar(); guardar(usuario()); cargar(); cargar()
        assertEquals(listOf(usuario()), lista().toList())
    }
    @Test fun guardarUsuarioPersiste() {
        val u = usuario(); assertTrue(repository.guardarOActualizarUsuario(u))
        esperar { guardados() == listOf(u) }
        assertEquals(listOf(u), lista().toList())
    }
    @Test fun actualizarUsuarioPersiste() {
        val u = usuario(); guardar(u); lista().add(u)
        val nuevo = u.copy(nombreCompleto = "Nombre actualizado")
        assertTrue(repository.guardarOActualizarUsuario(nuevo))
        esperar { guardados() == listOf(nuevo) }
        assertEquals(listOf(nuevo), lista().toList())
    }
    @Test fun cambioPasswordPersisteTrasRecarga() {
        marcar(); val u = usuario(); guardar(u); lista().add(u)
        val nuevo = u.copy(password = "NuevaClave2026")
        repository.guardarOActualizarUsuario(nuevo)
        esperar { guardados() == listOf(nuevo) }; cargar()
        assertNull(repository.autenticar(u.username, u.password))
        assertEquals(nuevo.password, lista().first().password)
    }
    @Test fun autenticacionRegistraSesionEnRoom() {
        val u = usuario(); guardar(u); lista().add(u)
        val autenticado = repository.autenticar(" PRUEBA_AUTH ", u.password)
        assertNotNull(autenticado)
        val sesion = autenticado!!
        assertTrue(sesion.horaInicioSesion.matches(Regex("\\d{2}:\\d{2} hrs - \\d{2}/\\d{2}/\\d{4}")))
        esperar { guardados() == listOf(sesion) }
    }
    @Test fun passwordIncorrectaNoModificaRoom() {
        val u = usuario(); guardar(u); lista().add(u)
        assertNull(repository.autenticar(u.username, "incorrecta"))
        assertEquals(listOf(u), guardados())
    }
    @Test fun eliminarUsuarioPersiste() {
        val u = usuario(); guardar(u); lista().add(u)
        assertTrue(repository.eliminarUsuario(u.username))
        esperar { guardados().isEmpty() }; assertTrue(lista().isEmpty())
    }
    @Test fun usuarioEliminadoNoReaparece() {
        marcar(); val u = usuario(); guardar(u); lista().add(u)
        repository.eliminarUsuario(u.username)
        esperar { guardados().isEmpty() }; cargar()
        assertTrue(lista().isEmpty())
    }
    @Test fun eliminarConservaOtrosUsuarios() {
        val a = usuario("a"); val b = usuario("b")
        guardar(a); guardar(b); lista().addAll(listOf(a,b))
        assertTrue(repository.eliminarUsuario("a"))
        esperar { guardados() == listOf(b) }; assertEquals(listOf(b), lista().toList())
    }
    @Test
    fun eliminacionRemotaPersisteEnRoom() = runBlocking {
        val u = usuario()
        guardar(u)
        lista().add(u)

        assertTrue(
            repository.aplicarEliminacionRemota(u.username)
        )

        assertTrue(guardados().isEmpty())
        assertTrue(lista().isEmpty())
    }

    @Test
    fun eliminacionRemotaImpideAutenticacion() = runBlocking {
        val u = usuario()
        guardar(u)
        lista().add(u)

        assertTrue(
            repository.aplicarEliminacionRemota(u.username)
        )

        assertNull(
            repository.autenticar(u.username, u.password)
        )
    }

    @Test
    fun eliminacionRemotaNoReapareceTrasRecarga() = runBlocking {
        marcar()

        val u = usuario()
        guardar(u)
        lista().add(u)

        assertTrue(
            repository.aplicarEliminacionRemota(u.username)
        )

        cargar()

        assertTrue(lista().isEmpty())
        assertTrue(guardados().isEmpty())
    }

    @Test
    fun eliminacionRemotaConservaOtrosUsuarios() = runBlocking {
        val a = usuario("usuario_a")
        val b = usuario("usuario_b")

        guardar(a)
        guardar(b)
        lista().addAll(listOf(a, b))

        assertTrue(
            repository.aplicarEliminacionRemota(a.username)
        )

        assertEquals(listOf(b), guardados())
        assertEquals(listOf(b), lista().toList())
    }

    @Test
    fun eliminacionRemotaIgnoraMayusculas() = runBlocking {
        val u = usuario()
        guardar(u)
        lista().add(u)

        assertTrue(
            repository.aplicarEliminacionRemota("PRUEBA_AUTH")
        )

        assertTrue(guardados().isEmpty())
        assertTrue(lista().isEmpty())
    }

    @Test
    fun eliminacionRemotaIgnoraEspacios() = runBlocking {
        val u = usuario()
        guardar(u)
        lista().add(u)

        assertTrue(
            repository.aplicarEliminacionRemota("  prueba_auth  ")
        )

        assertTrue(guardados().isEmpty())
        assertTrue(lista().isEmpty())
    }

    @Test
    fun eliminacionRemotaUsuarioInexistente() = runBlocking {
        val u = usuario()
        guardar(u)
        lista().add(u)

        assertTrue(
            repository.aplicarEliminacionRemota("no_existe")
        )

        assertEquals(listOf(u), guardados())
        assertEquals(listOf(u), lista().toList())
    }

    @Test
    fun eliminacionRemotaRepetida() = runBlocking {
        val u = usuario()
        guardar(u)
        lista().add(u)

        assertTrue(
            repository.aplicarEliminacionRemota(u.username)
        )

        assertTrue(
            repository.aplicarEliminacionRemota(u.username)
        )

        assertTrue(guardados().isEmpty())
        assertTrue(lista().isEmpty())
    }

    @Test
    fun eliminacionRemotaRechazaNombreVacio() = runBlocking {
        val u = usuario()
        guardar(u)
        lista().add(u)

        assertFalse(
            repository.aplicarEliminacionRemota("")
        )

        assertFalse(
            repository.aplicarEliminacionRemota("   ")
        )

        assertEquals(listOf(u), guardados())
        assertEquals(listOf(u), lista().toList())
    }

    @Test
    fun eliminacionRemotaProtegeCuentaTI() = runBlocking {
        val ti = repository.usuariosPorDefecto.first {
            it.username == "blorex"
        }

        guardar(ti)
        lista().add(ti)

        assertFalse(
            repository.aplicarEliminacionRemota("blorex")
        )

        assertFalse(
            repository.aplicarEliminacionRemota(" BLOREX ")
        )

        assertEquals(listOf(ti), guardados())
        assertEquals(listOf(ti), lista().toList())
    }

    @Test
    fun eliminacionLocalProtegeCuentaTI() {
        val ti = repository.usuariosPorDefecto.first {
            it.username == "blorex"
        }

        guardar(ti)
        lista().add(ti)

        assertFalse(repository.eliminarUsuario("blorex"))
        assertFalse(repository.eliminarUsuario("BLOREX"))

        assertEquals(listOf(ti), guardados())
        assertEquals(listOf(ti), lista().toList())
    }

    @Test
    fun eliminacionRemotaNoGeneraPendientes() = runBlocking {
        val u = usuario("usuario_remoto_test")
        guardar(u)
        lista().add(u)

        val pendientesAntes =
            EliminacionesPendientesRepository
                .obtenerUsuariosPendientes(context)

        assertTrue(
            repository.aplicarEliminacionRemota(u.username)
        )

        assertEquals(
            pendientesAntes,
            EliminacionesPendientesRepository
                .obtenerUsuariosPendientes(context)
        )

        assertTrue(guardados().isEmpty())
    }

    @Test
    fun eliminacionRemotaSinBaseDeDatos() = runBlocking {
        val u = usuario()
        lista().add(u)

        campoDb.set(repository, null)

        assertFalse(
            repository.aplicarEliminacionRemota(u.username)
        )

        assertEquals(listOf(u), lista().toList())
    }

    @Test
    fun eliminacionRemotaManejaErrorDeRoom() = runBlocking {
        val u = usuario()
        lista().add(u)

        val simulada = mock(AppRoomDatabase::class.java)
        val dao = mock(UsuarioDao::class.java)

        `when`(simulada.usuarioDao()).thenReturn(dao)

        `when`(dao.obtenerTodosUsuarios()).thenThrow(
            IllegalStateException("Error simulado")
        )

        campoDb.set(repository, simulada)

        assertFalse(
            repository.aplicarEliminacionRemota(u.username)
        )

        assertEquals(listOf(u), lista().toList())
    }

    @Test fun cargarSinDbConservaLista() {
        val u = usuario(); lista().add(u); campoDb.set(repository, null)
        repository.cargarDesdeDb(); assertEquals(listOf(u), lista().toList())
    }
    @Test fun cargarSinContextoConservaLista() {
        val u = usuario(); lista().add(u); campoContext.set(repository, null)
        repository.cargarDesdeDb(); assertEquals(listOf(u), lista().toList())
    }
    @Test fun inicializarConConexionExistente() {
        repository.inicializar(context); assertSame(db, campoDb.get(repository))
        assertSame(context.applicationContext, campoContext.get(repository))
    }
    @Test fun errorDeCargaActivaIndicador() {
        val simulada = mock(AppRoomDatabase::class.java)
        val dao = mock(UsuarioDao::class.java)
        `when`(simulada.usuarioDao()).thenReturn(dao)
        `when`(dao.obtenerTodosUsuarios()).thenThrow(IllegalStateException("Error simulado"))
        campoDb.set(repository, simulada); repository.cargarDesdeDb()
        esperar { repository.errorCargaUsuarios }
        assertFalse(repository.usuariosCargados)
        assertFalse(prefs().getBoolean("usuarios_inicializados", false))
    }
}
