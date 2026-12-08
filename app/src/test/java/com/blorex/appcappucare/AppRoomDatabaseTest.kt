package com.blorex.appcappucare

import android.app.Application
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.ConfiguracionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AppRoomDatabaseTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val nombre = "appcappucare_room.db"
    private val campo = AppRoomDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
    private var anterior: AppRoomDatabase? = null
    private lateinit var db: AppRoomDatabase

    private fun enIO(accion: () -> Unit) {
        runBlocking { withContext(Dispatchers.IO) { accion() } }
    }

    @Before fun preparar() {
        anterior = campo.get(null) as AppRoomDatabase?
        campo.set(null, null)
        context.deleteDatabase(nombre)
        db = AppRoomDatabase.getDatabase(context)
        enIO {
            db.openHelper.writableDatabase
            val limite = System.nanoTime() + 10_000_000_000L
            while (db.solicitudDao().obtenerTodasSolicitudes().isEmpty() && System.nanoTime() < limite) {
                Thread.sleep(20)
            }
            assertEquals("La precarga debe finalizar", 1, db.solicitudDao().obtenerTodasSolicitudes().size)
        }
    }

    @After fun limpiar() {
        if (::db.isInitialized) db.close()
        campo.set(null, anterior)
        context.deleteDatabase(nombre)
    }

    @Test fun instanciaSingleton() { assertSame(db, AppRoomDatabase.getDatabase(context)) }
    @Test fun baseAbierta() { assertTrue(db.isOpen) }
    @Test fun cincoDaoDisponibles() {
        assertNotNull(db.productoDao()); assertNotNull(db.favoritoDao())
        assertNotNull(db.usuarioDao()); assertNotNull(db.solicitudDao()); assertNotNull(db.configuracionDao())
    }
    @Test fun veinteProductosIniciales() = enIO { assertEquals(20, db.productoDao().obtenerTodos().size) }
    @Test fun codigosUnicos() = enIO { assertEquals(20, db.productoDao().obtenerTodos().map { it.codigo }.toSet().size) }
    @Test fun favoritosIniciales() = enIO { assertEquals(setOf("MK95-01", "TERM-DIG-01"), db.favoritoDao().obtenerFavoritosCodigos().toSet()) }
    @Test fun usuariosIniciales() = enIO { assertEquals(setOf("blorex", "admin", "gerente", "vendedor"), db.usuarioDao().obtenerTodosUsuarios().map { it.username }.toSet()) }
    @Test fun solicitudInicial() = enIO { assertEquals("vendedor", db.solicitudDao().obtenerTodasSolicitudes().single().usernameEmpleado) }
    @Test fun configuracionInicialVacia() = enIO { assertTrue(db.configuracionDao().obtenerConfiguracion().isEmpty()) }
    @Test fun persistenciaAlReabrir() = enIO {
        db.configuracionDao().guardarConfiguracion(ConfiguracionEntity("gamaColor", "ROJO_PALIDO"))
        db.close()
        campo.set(null, null)
        db = AppRoomDatabase.getDatabase(context)
        assertEquals("ROJO_PALIDO", db.configuracionDao().obtenerConfiguracion().single().valor)
        assertEquals(20, db.productoDao().obtenerTodos().size)
        assertEquals(1, db.solicitudDao().obtenerTodasSolicitudes().size)
    }
}
