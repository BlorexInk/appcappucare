package com.blorex.appcappucare

import com.blorex.appcappucare.model.SolicitudModificacion
import com.blorex.appcappucare.repository.SolicitudesRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolicitudesRepositoryTest {

    private lateinit var solicitudesOriginales:
            List<SolicitudModificacion>

    @Suppress("UNCHECKED_CAST")
    private fun solicitudesMutables():
            MutableList<SolicitudModificacion> {
        return SolicitudesRepository.obtenerSolicitudes()
                as MutableList<SolicitudModificacion>
    }

    @Before
    fun prepararPrueba() {
        solicitudesOriginales = solicitudesMutables().toList()
        solicitudesMutables().clear()
    }

    @After
    fun finalizarPrueba() {
        solicitudesMutables().clear()
        solicitudesMutables().addAll(solicitudesOriginales)
    }

    private fun crearSolicitud(
        id: String,
        estado: String = "PENDIENTE"
    ): SolicitudModificacion {
        return SolicitudModificacion(
            id = id,
            usernameEmpleado = "usuario_prueba",
            nombreEmpleado = "Empleado de Prueba",
            rolEmpleado = "Vendedor",
            asunto = "Actualizar datos personales",
            detalle = "Solicito actualizar mi número de teléfono.",
            estado = estado
        )
    }

    @Test
    fun obtenerListaVacia() {
        assertTrue(
            SolicitudesRepository.obtenerSolicitudes().isEmpty()
        )
    }

    @Test
    fun obtenerSolicitudesExistentes() {
        val solicitud = crearSolicitud("TEST-001")

        solicitudesMutables().add(solicitud)

        assertEquals(
            solicitud,
            SolicitudesRepository.obtenerSolicitudes().first()
        )
    }

    @Test
    fun conteoPendientesSinSolicitudes() {
        assertEquals(
            0,
            SolicitudesRepository.conteoPendientes()
        )
    }

    @Test
    fun contarUnaSolicitudPendiente() {
        solicitudesMutables().add(
            crearSolicitud("TEST-002")
        )

        assertEquals(
            1,
            SolicitudesRepository.conteoPendientes()
        )
    }

    @Test
    fun contarMultiplesSolicitudesPendientes() {
        solicitudesMutables().addAll(
            listOf(
                crearSolicitud("TEST-003"),
                crearSolicitud("TEST-004"),
                crearSolicitud("TEST-005")
            )
        )

        assertEquals(
            3,
            SolicitudesRepository.conteoPendientes()
        )
    }

    @Test
    fun excluirSolicitudesAtendidasDelConteo() {
        solicitudesMutables().addAll(
            listOf(
                crearSolicitud("TEST-006", "PENDIENTE"),
                crearSolicitud("TEST-007", "ATENDIDO"),
                crearSolicitud("TEST-008", "PENDIENTE")
            )
        )

        assertEquals(
            2,
            SolicitudesRepository.conteoPendientes()
        )
    }

    @Test
    fun contarPendientesSinDistinguirMayusculas() {
        solicitudesMutables().addAll(
            listOf(
                crearSolicitud("TEST-009", "pendiente"),
                crearSolicitud("TEST-010", "Pendiente"),
                crearSolicitud("TEST-011", "PENDIENTE")
            )
        )

        assertEquals(
            3,
            SolicitudesRepository.conteoPendientes()
        )
    }

    @Test
    fun marcarSolicitudComoAtendida() {
        val solicitud = crearSolicitud("TEST-012")

        solicitudesMutables().add(solicitud)

        assertTrue(
            SolicitudesRepository.marcarComoAtendido(
                solicitud.id
            )
        )

        assertEquals(
            "ATENDIDO",
            SolicitudesRepository.obtenerSolicitudes()
                .first().estado
        )
    }

    @Test
    fun marcarAtendidaReduceConteoPendientes() {
        solicitudesMutables().addAll(
            listOf(
                crearSolicitud("TEST-013"),
                crearSolicitud("TEST-014")
            )
        )

        assertEquals(
            2,
            SolicitudesRepository.conteoPendientes()
        )

        assertTrue(
            SolicitudesRepository.marcarComoAtendido(
                "TEST-013"
            )
        )

        assertEquals(
            1,
            SolicitudesRepository.conteoPendientes()
        )
    }

    @Test
    fun marcarSolicitudInexistente() {
        assertFalse(
            SolicitudesRepository.marcarComoAtendido(
                "NO-EXISTE"
            )
        )
    }

    @Test
    fun marcarAtendidaConservaLosDatosOriginales() {
        val solicitud = crearSolicitud("TEST-015")

        solicitudesMutables().add(solicitud)

        assertTrue(
            SolicitudesRepository.marcarComoAtendido(
                solicitud.id
            )
        )

        assertEquals(
            solicitud.copy(estado = "ATENDIDO"),
            SolicitudesRepository.obtenerSolicitudes().first()
        )
    }

    @Test
    fun rechazarCreacionSinBaseDeDatos() = runBlocking {
        val solicitud = crearSolicitud("TEST-016")

        assertFalse(
            SolicitudesRepository.crearSolicitud(solicitud)
        )

        assertTrue(
            SolicitudesRepository.obtenerSolicitudes().isEmpty()
        )
    }
}