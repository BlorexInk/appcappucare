package com.blorex.appcappucare

import android.content.Context
import androidx.room.Room
import com.blorex.appcappucare.repository.FavoritosRepository
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.FavoritoEntity
import kotlinx.coroutines.Dispatchers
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FavoritosRepositoryPersistenciaTest {
    private lateinit var context: Context
    private lateinit var db: AppRoomDatabase
    private val repository = FavoritosRepository
    private val scheduler = TestCoroutineScheduler()
    private var dbAnterior: Any? = null
    private var favoritosAnteriores = emptyList<String>()
    private val campoDb = repository.javaClass.getDeclaredField("roomDatabase").apply { isAccessible = true }
    private val campoFavoritos = repository.javaClass.getDeclaredField("codigosFavoritos").apply { isAccessible = true }

    @Suppress("UNCHECKED_CAST")
    private fun lista() = campoFavoritos.get(repository) as MutableList<String>
    private fun guardados() = db.favoritoDao().obtenerFavoritosCodigos().toSet()
    private fun esperar(condicion: () -> Boolean) {
        val limite = System.nanoTime() + 5_000_000_000L
        while (true) {
            scheduler.runCurrent()
            if (condicion()) return
            if (System.nanoTime() >= limite) throw AssertionError("La operacion no termino a tiempo")
            Thread.sleep(10)
        }
    }
    @Before fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        context = RuntimeEnvironment.getApplication()
        dbAnterior = campoDb.get(repository)
        favoritosAnteriores = lista().toList()
        db = Room.inMemoryDatabaseBuilder(context, AppRoomDatabase::class.java).allowMainThreadQueries().build()
        campoDb.set(repository, db)
        lista().clear()
    }
    @After fun finalizar() {
        try {
            lista().clear()
            lista().addAll(favoritosAnteriores)
            campoDb.set(repository, dbAnterior)
            if (::db.isInitialized) db.close()
        } finally { Dispatchers.resetMain() }
    }
    @Test fun baseInicialmenteVacia() { assertTrue(guardados().isEmpty()) }
    @Test fun insertarFavoritoDirectamente() {
        db.favoritoDao().agregarFavorito(FavoritoEntity("A"))
        assertEquals(setOf("A"), guardados())
    }
    @Test fun insertarMultiplesFavoritos() {
        db.favoritoDao().agregarTodos(listOf(FavoritoEntity("A"), FavoritoEntity("B")))
        assertEquals(setOf("A", "B"), guardados())
    }
    @Test fun insertarDuplicadoEnRoom() {
        repeat(2) { db.favoritoDao().agregarFavorito(FavoritoEntity("A")) }
        assertEquals(1, db.favoritoDao().obtenerFavoritosCodigos().size)
    }
    @Test fun eliminarDirectamente() {
        db.favoritoDao().agregarFavorito(FavoritoEntity("A"))
        db.favoritoDao().eliminarFavorito("A")
        assertTrue(guardados().isEmpty())
    }
    @Test fun cargarFavoritosPersistidos() {
        db.favoritoDao().agregarTodos(listOf(FavoritoEntity("A"), FavoritoEntity("B")))
        repository.cargarDesdeDb()
        esperar { lista().toList().toSet() == setOf("A", "B") }
        assertEquals(2, lista().size)
    }
    @Test fun cargarReemplazaListaAnterior() {
        lista().add("ANTERIOR")
        db.favoritoDao().agregarFavorito(FavoritoEntity("NUEVO"))
        repository.cargarDesdeDb()
        esperar { lista().toList() == listOf("NUEVO") }
        assertFalse(repository.esFavorito("ANTERIOR"))
    }
    @Test fun cargarBaseVaciaLimpiaLista() {
        lista().add("A")
        repository.cargarDesdeDb()
        esperar { lista().isEmpty() }
        assertFalse(repository.esFavorito("A"))
    }
    @Test fun cargarSinBaseConservaLista() {
        lista().add("A")
        campoDb.set(repository, null)
        repository.cargarDesdeDb()
        assertEquals(listOf("A"), lista().toList())
    }
    @Test fun inicializarConConexionExistente() {
        repository.inicializar(context)
        assertSame(db, campoDb.get(repository))
    }
    @Test fun agregarPersisteFavorito() {
        repository.agregarFavorito("A")
        esperar { guardados() == setOf("A") }
        assertTrue(repository.esFavorito("A"))
    }
    @Test fun agregarNormalizaCodigo() {
        repository.agregarFavorito("  abc  ")
        esperar { guardados() == setOf("ABC") }
        assertEquals(listOf("ABC"), lista().toList())
    }
    @Test fun agregarDuplicadoNoDuplicaLista() {
        repository.agregarFavorito("ABC")
        esperar { guardados() == setOf("ABC") }
        repository.agregarFavorito(" abc ")
        assertEquals(listOf("ABC"), lista().toList())
        assertEquals(1, db.favoritoDao().obtenerFavoritosCodigos().size)
    }
    @Test fun eliminarPersisteCambio() {
        repository.agregarFavorito("ABC")
        esperar { guardados() == setOf("ABC") }
        repository.eliminarFavorito(" abc ")
        esperar { guardados().isEmpty() }
        assertFalse(repository.esFavorito("ABC"))
    }
    @Test fun eliminarConservaOtrosFavoritos() {
        repository.agregarFavorito("A")
        repository.agregarFavorito("B")
        esperar { guardados() == setOf("A", "B") }
        repository.eliminarFavorito("A")
        esperar { guardados() == setOf("B") }
        assertEquals(listOf("B"), lista().toList())
    }
    @Test fun eliminarInexistenteNoCambiaDatos() {
        repository.agregarFavorito("A")
        esperar { guardados() == setOf("A") }
        repository.eliminarFavorito("B")
        assertEquals(setOf("A"), guardados())
        assertEquals(listOf("A"), lista().toList())
    }
    @Test fun toggleAgregaYEliminaEnRoom() {
        repository.toggleFavorito(" abc ")
        esperar { guardados() == setOf("ABC") }
        assertTrue(repository.esFavorito("ABC"))
        repository.toggleFavorito("abc")
        esperar { guardados().isEmpty() }
        assertFalse(repository.esFavorito("ABC"))
    }
    @Test fun recargarRecuperaFavorito() {
        repository.agregarFavorito("A")
        esperar { guardados() == setOf("A") }
        lista().clear()
        repository.cargarDesdeDb()
        esperar { lista().toList() == listOf("A") }
        assertTrue(repository.esFavorito("A"))
    }
    @Test fun agregarSinBaseActualizaMemoria() {
        campoDb.set(repository, null)
        repository.agregarFavorito("A")
        assertTrue(repository.esFavorito("A"))
        assertTrue(guardados().isEmpty())
    }
    @Test fun eliminarSinBaseActualizaMemoria() {
        campoDb.set(repository, null)
        lista().add("A")
        repository.eliminarFavorito("A")
        assertFalse(repository.esFavorito("A"))
    }
}
