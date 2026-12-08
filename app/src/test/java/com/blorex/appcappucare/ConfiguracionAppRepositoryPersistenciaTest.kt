package com.blorex.appcappucare

import android.content.Context
import androidx.room.Room
import com.blorex.appcappucare.repository.ConfiguracionAppRepository
import com.blorex.appcappucare.repository.GamaColorApp
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.ConfiguracionEntity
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
class ConfiguracionAppRepositoryPersistenciaTest {
    private val repository = ConfiguracionAppRepository
    private val scheduler = TestCoroutineScheduler()
    private lateinit var context: Context
    private lateinit var db: AppRoomDatabase
    private val campoDb = ConfiguracionAppRepository::class.java
        .getDeclaredField("roomDatabase").apply { isAccessible = true }
    private var dbAnterior: Any? = null
    private var logoAnterior = ""
    private var portadaAnterior = ""
    private var gamaAnterior = GamaColorApp.VERDE_SALUD

    @Before fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        context = RuntimeEnvironment.getApplication()
        dbAnterior = campoDb.get(repository)
        logoAnterior = repository.logoAppUri
        portadaAnterior = repository.portadaAppUri
        gamaAnterior = repository.gamaColorSeleccionada
        db = Room.inMemoryDatabaseBuilder(context, AppRoomDatabase::class.java)
            .allowMainThreadQueries().build()
        campoDb.set(repository, db)
        repository.logoAppUri = ""
        repository.portadaAppUri = ""
        repository.gamaColorSeleccionada = GamaColorApp.VERDE_SALUD
    }

    @After fun finalizar() {
        campoDb.set(repository, dbAnterior)
        repository.logoAppUri = logoAnterior
        repository.portadaAppUri = portadaAnterior
        repository.gamaColorSeleccionada = gamaAnterior
        if (::db.isInitialized) db.close()
        Dispatchers.resetMain()
    }

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.nanoTime() + 5_000_000_000L
        while (true) {
            scheduler.runCurrent()
            if (condicion()) return
            if (System.nanoTime() >= limite) throw AssertionError("La operacion no termino a tiempo")
            Thread.sleep(10)
        }
    }

    private fun guardar(clave: String, valor: String) {
        db.configuracionDao().guardarConfiguracion(ConfiguracionEntity(clave, valor))
    }

    private fun guardados(): Map<String, String> = db.configuracionDao()
        .obtenerConfiguracion().associate { it.clave to it.valor }

    private fun comprobarGama(gama: GamaColorApp) {
        repository.logoAppUri = "file:///logo.jpg"
        repository.actualizarGamaColor(gama)
        esperar { guardados() == mapOf("logoAppUri" to "file:///logo.jpg", "gamaColor" to gama.name) }
        assertEquals(gama, repository.gamaColorSeleccionada)
    }

    @Test fun baseInicialmenteVacia() { assertTrue(guardados().isEmpty()) }
    @Test fun guardarConfiguracion() {
        guardar("logoAppUri", "logo.jpg")
        assertEquals(mapOf("logoAppUri" to "logo.jpg"), guardados())
    }
    @Test fun reemplazarClaveExistente() {
        guardar("logoAppUri", "a.jpg")
        guardar("logoAppUri", "b.jpg")
        assertEquals(mapOf("logoAppUri" to "b.jpg"), guardados())
    }
    @Test fun actualizarLogoPersisteAmbasPreferencias() {
        repository.gamaColorSeleccionada = GamaColorApp.ROJO_PALIDO
        repository.actualizarLogo("file:///nuevo.jpg")
        esperar { guardados() == mapOf("logoAppUri" to "file:///nuevo.jpg", "gamaColor" to "ROJO_PALIDO") }
        assertEquals("file:///nuevo.jpg", repository.logoAppUri)
    }
    @Test fun quitarLogoPersisteValorVacio() {
        guardar("logoAppUri", "anterior.jpg")
        repository.logoAppUri = "anterior.jpg"
        repository.actualizarLogo("")
        esperar { guardados() == mapOf("logoAppUri" to "", "gamaColor" to "VERDE_SALUD") }
        assertEquals("", repository.logoAppUri)
    }
    @Test fun persistirVerde() = comprobarGama(GamaColorApp.VERDE_SALUD)
    @Test fun persistirRojo() = comprobarGama(GamaColorApp.ROJO_PALIDO)
    @Test fun persistirAzulHospitalario() = comprobarGama(GamaColorApp.AZUL_HOSPITALARIO)
    @Test fun persistirAzulCorporativo() = comprobarGama(GamaColorApp.AZUL_CORPORATIVO)
    @Test fun persistirPurpura() = comprobarGama(GamaColorApp.PURPURA_SALUD)
    @Test fun cargarLogoYGama() {
        guardar("logoAppUri", "guardado.jpg")
        guardar("gamaColor", "PURPURA_SALUD")
        repository.cargarDesdeDb()
        esperar { repository.logoAppUri == "guardado.jpg" && repository.gamaColorSeleccionada == GamaColorApp.PURPURA_SALUD }
    }
    @Test fun cargarGamaInvalidaUsaVerde() {
        guardar("logoAppUri", "guardado.jpg")
        guardar("gamaColor", "INVALIDA")
        repository.gamaColorSeleccionada = GamaColorApp.ROJO_PALIDO
        repository.cargarDesdeDb()
        esperar { repository.logoAppUri == "guardado.jpg" && repository.gamaColorSeleccionada == GamaColorApp.VERDE_SALUD }
    }
    @Test fun cargarBaseVaciaRestauraValores() {
        repository.logoAppUri = "anterior.jpg"
        repository.gamaColorSeleccionada = GamaColorApp.PURPURA_SALUD
        repository.cargarDesdeDb()
        esperar { repository.logoAppUri.isEmpty() && repository.gamaColorSeleccionada == GamaColorApp.VERDE_SALUD }
    }
    @Test fun cargarSoloLogoUsaGamaPredeterminada() {
        guardar("logoAppUri", "logo.jpg")
        repository.gamaColorSeleccionada = GamaColorApp.ROJO_PALIDO
        repository.cargarDesdeDb()
        esperar { repository.logoAppUri == "logo.jpg" && repository.gamaColorSeleccionada == GamaColorApp.VERDE_SALUD }
    }
    @Test fun cargarSoloGamaLimpiaLogo() {
        guardar("gamaColor", "AZUL_CORPORATIVO")
        repository.logoAppUri = "anterior.jpg"
        repository.cargarDesdeDb()
        esperar { repository.logoAppUri.isEmpty() && repository.gamaColorSeleccionada == GamaColorApp.AZUL_CORPORATIVO }
    }
    @Test fun cargarIgnoraClaveDesconocida() {
        guardar("desconocida", "valor")
        repository.logoAppUri = "anterior.jpg"
        repository.gamaColorSeleccionada = GamaColorApp.ROJO_PALIDO
        repository.cargarDesdeDb()
        esperar { repository.logoAppUri.isEmpty() && repository.gamaColorSeleccionada == GamaColorApp.VERDE_SALUD }
    }
    @Test fun actualizarLogoSinRoom() {
        campoDb.set(repository, null)
        repository.actualizarLogo("local.jpg")
        assertEquals("local.jpg", repository.logoAppUri)
        assertTrue(guardados().isEmpty())
    }
    @Test fun actualizarGamaSinRoom() {
        campoDb.set(repository, null)
        repository.actualizarGamaColor(GamaColorApp.PURPURA_SALUD)
        assertEquals(GamaColorApp.PURPURA_SALUD, repository.gamaColorSeleccionada)
        assertTrue(guardados().isEmpty())
    }
    @Test fun cargarSinRoomConservaValores() {
        campoDb.set(repository, null)
        repository.logoAppUri = "local.jpg"
        repository.gamaColorSeleccionada = GamaColorApp.ROJO_PALIDO
        repository.cargarDesdeDb()
        assertEquals("local.jpg", repository.logoAppUri)
        assertEquals(GamaColorApp.ROJO_PALIDO, repository.gamaColorSeleccionada)
    }
    @Test fun inicializarConConexionExistente() {
        repository.inicializar(context)
        assertSame(db, campoDb.get(repository))
    }
}
