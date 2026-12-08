package com.blorex.appcappucare

import android.content.Context
import android.content.SharedPreferences
import com.blorex.appcappucare.repository.sync.EliminacionesPendientesRepository
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mockito.*

class EliminacionesPendientesRepositoryTest {

    private lateinit var contexto: Context
    private lateinit var preferencias: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor

    private var almacenados = mutableSetOf<String>()
    private var pendientesEscritura = mutableSetOf<String>()
    private var escrituraExitosa = true

    private val nombrePreferencias =
        "cappucare_sincronizacion"

    private val clave =
        "productos_eliminados_pendientes"

    @Before
    fun prepararPrueba() {
        almacenados = mutableSetOf()
        pendientesEscritura = mutableSetOf()
        escrituraExitosa = true

        contexto = mock(Context::class.java)

        preferencias = mock(
            SharedPreferences::class.java
        )

        editor = mock(
            SharedPreferences.Editor::class.java
        )

        `when`(contexto.applicationContext)
            .thenReturn(contexto)

        `when`(
            contexto.getSharedPreferences(
                nombrePreferencias,
                Context.MODE_PRIVATE
            )
        ).thenReturn(preferencias)

        `when`(
            preferencias.getStringSet(
                eq(clave),
                anySet<String>()
            )
        ).thenAnswer {
            almacenados
        }

        `when`(preferencias.edit())
            .thenReturn(editor)

        `when`(
            editor.putStringSet(
                eq(clave),
                anySet<String>()
            )
        ).thenAnswer { llamada ->

            pendientesEscritura =
                llamada.getArgument<Set<String>>(1)
                    .toMutableSet()

            editor
        }

        `when`(editor.commit()).thenAnswer {

            if (escrituraExitosa) {
                almacenados =
                    pendientesEscritura.toMutableSet()
            }

            escrituraExitosa
        }
    }

    // Registro de eliminaciones pendientes

    @Test
    fun registrarEliminacionPendiente() {
        assertTrue(
            EliminacionesPendientesRepository.registrar(
                contexto,
                "PROD-001"
            )
        )

        assertEquals(
            setOf("PROD-001"),
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
        )
    }

    @Test
    fun registrarMultiplesEliminaciones() {
        EliminacionesPendientesRepository.registrar(
            contexto,
            "PROD-001"
        )

        EliminacionesPendientesRepository.registrar(
            contexto,
            "PROD-002"
        )

        EliminacionesPendientesRepository.registrar(
            contexto,
            "PROD-003"
        )

        assertEquals(
            setOf("PROD-001", "PROD-002", "PROD-003"),
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
        )
    }

    @Test
    fun registrarConservaEliminacionesAnteriores() {
        almacenados.add("PROD-ANTERIOR")

        EliminacionesPendientesRepository.registrar(
            contexto,
            "PROD-NUEVO"
        )

        assertEquals(
            setOf("PROD-ANTERIOR", "PROD-NUEVO"),
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
        )
    }

    // Prevención de duplicados

    @Test
    fun registrarCodigoDuplicadoNoLoRepite() {
        repeat(3) {
            EliminacionesPendientesRepository.registrar(
                contexto,
                "PROD-001"
            )
        }

        assertEquals(
            1,
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto).size
        )
    }

    // Consulta de eliminaciones pendientes

    @Test
    fun obtenerPendientesSinRegistros() {
        assertTrue(
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
                .isEmpty()
        )
    }

    @Test
    fun obtenerPendientesCuandoPreferenciasRetornaNull() {
        `when`(
            preferencias.getStringSet(
                eq(clave),
                anySet<String>()
            )
        ).thenReturn(null)

        assertTrue(
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
                .isEmpty()
        )
    }

    // Eliminación de códigos pendientes

    @Test
    fun quitarEliminacionPendienteExistente() {
        almacenados.add("PROD-001")

        assertTrue(
            EliminacionesPendientesRepository.quitar(
                contexto,
                "PROD-001"
            )
        )

        assertTrue(
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
                .isEmpty()
        )
    }

    @Test
    fun quitarCodigoConservaLosDemasPendientes() {
        almacenados.addAll(
            setOf("PROD-001", "PROD-002", "PROD-003")
        )

        EliminacionesPendientesRepository.quitar(
            contexto,
            "PROD-002"
        )

        assertEquals(
            setOf("PROD-001", "PROD-003"),
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
        )
    }

    @Test
    fun quitarCodigoInexistenteNoModificaPendientes() {
        almacenados.add("PROD-001")

        assertTrue(
            EliminacionesPendientesRepository.quitar(
                contexto,
                "NO-EXISTE"
            )
        )

        assertEquals(
            setOf("PROD-001"),
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)
        )
    }

    // Manejo de errores de almacenamiento

    @Test
    fun registrarRetornaFalseCuandoFallaEscritura() {
        escrituraExitosa = false

        assertFalse(
            EliminacionesPendientesRepository.registrar(
                contexto,
                "PROD-001"
            )
        )

        verify(editor).commit()
    }

    @Test
    fun quitarRetornaFalseCuandoFallaEscritura() {
        almacenados.add("PROD-001")
        escrituraExitosa = false

        assertFalse(
            EliminacionesPendientesRepository.quitar(
                contexto,
                "PROD-001"
            )
        )

        verify(editor).commit()
    }

    // Protección de los datos almacenados

    @Test
    fun obtenerPendientesDevuelveUnaCopia() {
        almacenados.addAll(
            setOf("PROD-001", "PROD-002")
        )

        val resultado =
            EliminacionesPendientesRepository
                .obtenerPendientes(contexto)

        assertNotSame(almacenados, resultado)

        almacenados.add("PROD-003")

        assertEquals(
            setOf("PROD-001", "PROD-002"),
            resultado
        )
    }
}