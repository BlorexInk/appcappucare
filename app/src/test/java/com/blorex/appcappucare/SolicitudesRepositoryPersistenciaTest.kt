package com.blorex.appcappucare

import android.content.Context
import androidx.room.Room
import com.blorex.appcappucare.model.SolicitudModificacion
import com.blorex.appcappucare.repository.SolicitudesRepository
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.SolicitudEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import com.blorex.appcappucare.room.dao.SolicitudDao
import org.mockito.Mockito.*
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SolicitudesRepositoryPersistenciaTest {

    private lateinit var context: Context
    private lateinit var db: AppRoomDatabase

    private val repository = SolicitudesRepository
    private val scheduler = TestCoroutineScheduler()

    private var dbAnterior: Any? = null

    private var solicitudesAnteriores =
        emptyList<SolicitudModificacion>()

    private val campoDb =
        SolicitudesRepository::class.java
            .getDeclaredField("roomDatabase")
            .apply { isAccessible = true }

    @Suppress("UNCHECKED_CAST")
    private fun listaSolicitudes():
            MutableList<SolicitudModificacion> {

        return repository.obtenerSolicitudes()
                as MutableList<SolicitudModificacion>
    }

    private fun esperarCondicion(
        condicion: () -> Boolean
    ) {
        val limite = System.nanoTime() +
                5_000_000_000L

        while (true) {
            scheduler.runCurrent()

            if (condicion()) {
                return
            }

            if (System.nanoTime() >= limite) {
                throw AssertionError(
                    "La operacion no termino a tiempo"
                )
            }

            Thread.sleep(10)
        }
    }

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))

        context = RuntimeEnvironment.getApplication()

        dbAnterior = campoDb.get(repository)

        solicitudesAnteriores =
            listaSolicitudes().toList()

        db = Room.inMemoryDatabaseBuilder(
            context,
            AppRoomDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()

        campoDb.set(repository, db)

        listaSolicitudes().clear()
    }

    @After
    fun finalizar() {
        listaSolicitudes().clear()
        listaSolicitudes().addAll(solicitudesAnteriores)

        campoDb.set(repository, dbAnterior)

        if (::db.isInitialized) {
            db.close()
        }

        Dispatchers.resetMain()
    }

    private fun crearSolicitud(
        id: String = "SOL-001",
        estado: String = "PENDIENTE"
    ): SolicitudModificacion {
        return SolicitudModificacion(
            id = id,
            usernameEmpleado = "vendedor",
            nombreEmpleado = "Usuario de prueba",
            rolEmpleado = "Vendedor",
            asunto = "Cambio de telefono",
            detalle = "Solicito actualizar mi telefono.",
            fechaSolicitud = "08/12/2026",
            estado = estado
        )
    }

    private fun guardarDirectamente(
        solicitud: SolicitudModificacion
    ) {
        db.solicitudDao()
            .guardarOActualizarSolicitud(
                SolicitudEntity.fromDomainModel(solicitud)
            )
    }

    // Conversion de entidades

    @Test
    fun convertirSolicitudAEntidad() {
        val solicitud = crearSolicitud()

        val entidad =
            SolicitudEntity.fromDomainModel(solicitud)

        assertEquals(solicitud.id, entidad.id)
        assertEquals(
            solicitud.usernameEmpleado,
            entidad.usernameEmpleado
        )
        assertEquals(
            solicitud.nombreEmpleado,
            entidad.nombreEmpleado
        )
        assertEquals(
            solicitud.rolEmpleado,
            entidad.rolEmpleado
        )
        assertEquals(solicitud.asunto, entidad.asunto)
        assertEquals(solicitud.detalle, entidad.detalle)
        assertEquals(
            solicitud.fechaSolicitud,
            entidad.fechaSolicitud
        )
        assertEquals(solicitud.estado, entidad.estado)
    }

    @Test
    fun convertirEntidadADominio() {
        val solicitud = crearSolicitud()

        val resultado = SolicitudEntity
            .fromDomainModel(solicitud)
            .toDomainModel()

        assertEquals(solicitud, resultado)
    }

    @Test
    fun conversionConservaEstadoAtendido() {
        val solicitud = crearSolicitud(
            estado = "ATENDIDO"
        )

        val resultado = SolicitudEntity
            .fromDomainModel(solicitud)
            .toDomainModel()

        assertEquals("ATENDIDO", resultado.estado)
    }

    // Operaciones directas de Room

    @Test
    fun baseDeDatosInicialmenteVacia() {
        assertTrue(
            db.solicitudDao()
                .obtenerTodasSolicitudes()
                .isEmpty()
        )
    }

    @Test
    fun guardarSolicitudDirectamenteEnRoom() {
        val solicitud = crearSolicitud()

        guardarDirectamente(solicitud)

        val resultado = db.solicitudDao()
            .obtenerTodasSolicitudes()

        assertEquals(1, resultado.size)
        assertEquals(
            solicitud,
            resultado.first().toDomainModel()
        )
    }

    @Test
    fun guardarMultiplesSolicitudes() {
        val solicitudes = listOf(
            crearSolicitud("SOL-001"),
            crearSolicitud("SOL-002"),
            crearSolicitud("SOL-003")
        )

        db.solicitudDao().guardarTodas(
            solicitudes.map {
                SolicitudEntity.fromDomainModel(it)
            }
        )

        val resultado = db.solicitudDao()
            .obtenerTodasSolicitudes()

        assertEquals(3, resultado.size)

        assertEquals(
            solicitudes.map { it.id }.toSet(),
            resultado.map { it.id }.toSet()
        )
    }

    @Test
    fun actualizarSolicitudExistenteEnRoom() {
        val solicitud = crearSolicitud()

        guardarDirectamente(solicitud)

        guardarDirectamente(
            solicitud.copy(estado = "ATENDIDO")
        )

        val resultado = db.solicitudDao()
            .obtenerTodasSolicitudes()

        assertEquals(1, resultado.size)
        assertEquals(
            "ATENDIDO",
            resultado.first().estado
        )
    }

    @Test
    fun guardarListaVaciaConservaSolicitudes() {
        guardarDirectamente(crearSolicitud())

        db.solicitudDao().guardarTodas(emptyList())

        assertEquals(
            1,
            db.solicitudDao()
                .obtenerTodasSolicitudes().size
        )
    }

    // Persistencia mediante el repositorio

    @Test
    fun crearSolicitudPersisteEnRoom() {
        val solicitud = crearSolicitud()

        val resultado = runBlocking {
            repository.crearSolicitud(solicitud)
        }

        assertTrue(resultado)

        assertEquals(
            solicitud,
            db.solicitudDao()
                .obtenerTodasSolicitudes()
                .first()
                .toDomainModel()
        )

        assertEquals(
            listOf(solicitud),
            repository.obtenerSolicitudes().toList()
        )
    }

    @Test
    fun crearSolicitudIncrementaPendientes() {
        runBlocking {
            assertTrue(
                repository.crearSolicitud(
                    crearSolicitud()
                )
            )
        }

        assertEquals(1, repository.conteoPendientes())
    }

    @Test
    fun crearSolicitudAtendidaNoIncrementaPendientes() {
        runBlocking {
            assertTrue(
                repository.crearSolicitud(
                    crearSolicitud(estado = "ATENDIDO")
                )
            )
        }

        assertEquals(0, repository.conteoPendientes())
    }

    @Test
    fun nuevaSolicitudAparecePrimeroEnLaLista() {
        val primera = crearSolicitud("SOL-001")
        val segunda = crearSolicitud("SOL-002")

        runBlocking {
            assertTrue(
                repository.crearSolicitud(primera)
            )

            assertTrue(
                repository.crearSolicitud(segunda)
            )
        }

        assertEquals(
            listOf(segunda, primera),
            repository.obtenerSolicitudes().toList()
        )
    }

    @Test
    fun crearSolicitudSinBaseDeDatosDevuelveFalse() {
        campoDb.set(repository, null)

        val resultado = runBlocking {
            repository.crearSolicitud(
                crearSolicitud()
            )
        }

        assertFalse(resultado)
        assertTrue(
            repository.obtenerSolicitudes().isEmpty()
        )
    }

    @Test
    fun crearSolicitudConErrorDeRoomDevuelveFalse() {
        val dbSimulada = mock(AppRoomDatabase::class.java)
        val daoSimulado = mock(SolicitudDao::class.java)

        `when`(dbSimulada.solicitudDao())
            .thenReturn(daoSimulado)

        val solicitud = crearSolicitud()

        doThrow(
            IllegalStateException("Error simulado de Room")
        ).`when`(daoSimulado)
            .guardarOActualizarSolicitud(
                SolicitudEntity.fromDomainModel(solicitud)
            )

        campoDb.set(repository, dbSimulada)

        val resultado = runBlocking {
            repository.crearSolicitud(solicitud)
        }

        assertFalse(resultado)

        assertTrue(
            repository.obtenerSolicitudes().isEmpty()
        )

        verify(daoSimulado)
            .guardarOActualizarSolicitud(
                SolicitudEntity.fromDomainModel(solicitud)
            )
    }
    // Carga de solicitudes persistidas

    @Test
    fun cargarSolicitudesDesdeRoom() {
        val solicitud = crearSolicitud()

        guardarDirectamente(solicitud)

        repository.cargarDesdeDb()

        esperarCondicion {
            repository.obtenerSolicitudes().toList() ==
                    listOf(solicitud)
        }

        assertEquals(
            listOf(solicitud),
            repository.obtenerSolicitudes().toList()
        )
    }

    @Test
    fun cargarSolicitudesReemplazaListaAnterior() {
        val anterior = crearSolicitud("ANTERIOR")
        val persistida = crearSolicitud("PERSISTIDA")

        listaSolicitudes().add(anterior)

        guardarDirectamente(persistida)

        repository.cargarDesdeDb()

        esperarCondicion {
            repository.obtenerSolicitudes().toList() ==
                    listOf(persistida)
        }

        assertEquals(
            listOf(persistida),
            repository.obtenerSolicitudes().toList()
        )
    }

    @Test
    fun cargarBaseVaciaLimpiaLista() {
        listaSolicitudes().add(crearSolicitud())

        repository.cargarDesdeDb()

        esperarCondicion {
            repository.obtenerSolicitudes().isEmpty()
        }

        assertTrue(
            repository.obtenerSolicitudes().isEmpty()
        )
    }

    @Test
    fun cargarSinBaseDeDatosConservaLista() {
        val solicitud = crearSolicitud()

        listaSolicitudes().add(solicitud)

        campoDb.set(repository, null)

        repository.cargarDesdeDb()

        assertEquals(
            listOf(solicitud),
            repository.obtenerSolicitudes().toList()
        )
    }

    @Test
    fun inicializarConBaseExistenteConservaConexion() {
        repository.inicializar(context)

        assertSame(db, campoDb.get(repository))
    }

    // Actualizacion de estados

    @Test
    fun marcarComoAtendidoPersisteEstadoEnRoom() {
        val solicitud = crearSolicitud()

        runBlocking {
            assertTrue(
                repository.crearSolicitud(solicitud)
            )
        }

        assertTrue(
            repository.marcarComoAtendido(solicitud.id)
        )

        esperarCondicion {
            db.solicitudDao()
                .obtenerTodasSolicitudes()
                .any {
                    it.id == solicitud.id &&
                            it.estado == "ATENDIDO"
                }
        }

        assertEquals(
            "ATENDIDO",
            repository.obtenerSolicitudes().first().estado
        )

        assertEquals(
            "ATENDIDO",
            db.solicitudDao()
                .obtenerTodasSolicitudes()
                .first().estado
        )

        assertEquals(0, repository.conteoPendientes())
    }

    @Test
    fun atenderUnaSolicitudConservaLasDemas() {
        val primera = crearSolicitud("SOL-001")
        val segunda = crearSolicitud("SOL-002")

        runBlocking {
            assertTrue(
                repository.crearSolicitud(primera)
            )

            assertTrue(
                repository.crearSolicitud(segunda)
            )
        }

        assertTrue(
            repository.marcarComoAtendido(primera.id)
        )

        esperarCondicion {
            db.solicitudDao()
                .obtenerTodasSolicitudes()
                .any {
                    it.id == primera.id &&
                            it.estado == "ATENDIDO"
                }
        }

        val resultado = db.solicitudDao()
            .obtenerTodasSolicitudes()
            .associateBy { it.id }

        assertEquals(2, resultado.size)

        assertEquals(
            "ATENDIDO",
            resultado[primera.id]?.estado
        )

        assertEquals(
            "PENDIENTE",
            resultado[segunda.id]?.estado
        )

        assertEquals(1, repository.conteoPendientes())
    }

    @Test
    fun atenderSolicitudInexistenteDevuelveFalse() {
        assertFalse(
            repository.marcarComoAtendido("NO-EXISTE")
        )

        assertTrue(
            db.solicitudDao()
                .obtenerTodasSolicitudes()
                .isEmpty()
        )
    }
}
