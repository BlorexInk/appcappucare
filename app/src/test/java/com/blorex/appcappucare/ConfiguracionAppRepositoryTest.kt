package com.blorex.appcappucare

import com.blorex.appcappucare.repository.ConfiguracionAppRepository
import com.blorex.appcappucare.repository.GamaColorApp
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Test

class ConfiguracionAppRepositoryTest {

    private lateinit var logoOriginal: String
    private lateinit var portadaOriginal: String
    private lateinit var gamaOriginal: GamaColorApp

    @Before
    fun prepararPrueba() {
        logoOriginal = ConfiguracionAppRepository.logoAppUri
        portadaOriginal = ConfiguracionAppRepository.portadaAppUri
        gamaOriginal = ConfiguracionAppRepository.gamaColorSeleccionada

        ConfiguracionAppRepository.logoAppUri = ""
        ConfiguracionAppRepository.portadaAppUri = ""
        ConfiguracionAppRepository.gamaColorSeleccionada =
            GamaColorApp.VERDE_SALUD
    }

    @After
    fun finalizarPrueba() {
        ConfiguracionAppRepository.logoAppUri = logoOriginal
        ConfiguracionAppRepository.portadaAppUri = portadaOriginal
        ConfiguracionAppRepository.gamaColorSeleccionada = gamaOriginal
    }

    // Portadas según gama de colores

    @Test
    fun obtenerPortadaVerdeSalud() {
        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.VERDE_SALUD
        )

        assertEquals(
            "asset://portadas/celeste.jpeg",
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    @Test
    fun obtenerPortadaRojoPalido() {
        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.ROJO_PALIDO
        )

        assertEquals(
            "asset://portadas/rojo.jpeg",
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    @Test
    fun obtenerPortadaAzulHospitalario() {
        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.AZUL_HOSPITALARIO
        )

        assertEquals(
            "asset://portadas/celeste.jpeg",
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    @Test
    fun obtenerPortadaAzulCorporativo() {
        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.AZUL_CORPORATIVO
        )

        assertEquals(
            "asset://portadas/azul marino.jpeg",
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    @Test
    fun obtenerPortadaPurpuraSalud() {
        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.PURPURA_SALUD
        )

        assertEquals(
            "asset://portadas/morado.jpeg",
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    // Portadas personalizadas

    @Test
    fun obtenerPortadaPersonalizada() {
        val portada = "file:///portada_prueba.jpg"

        ConfiguracionAppRepository.portadaAppUri = portada

        assertEquals(
            portada,
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    @Test
    fun portadaPersonalizadaTienePrioridadSobreTema() {
        val portada = "file:///portada_personalizada.jpg"

        ConfiguracionAppRepository.portadaAppUri = portada

        for (gama in GamaColorApp.values()) {
            ConfiguracionAppRepository.actualizarGamaColor(gama)

            assertEquals(
                portada,
                ConfiguracionAppRepository.obtenerPortadaActual()
            )
        }
    }

    @Test
    fun portadaVaciaUtilizaPortadaDelTema() {
        ConfiguracionAppRepository.portadaAppUri = ""

        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.ROJO_PALIDO
        )

        assertEquals(
            "asset://portadas/rojo.jpeg",
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    @Test
    fun portadaConSoloEspaciosUtilizaPortadaDelTema() {
        ConfiguracionAppRepository.portadaAppUri = "   "

        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.PURPURA_SALUD
        )

        assertEquals(
            "asset://portadas/morado.jpeg",
            ConfiguracionAppRepository.obtenerPortadaActual()
        )
    }

    // Actualización del logo

    @Test
    fun actualizarLogoCorporativo() {
        val logo = "file:///logo_prueba.jpg"

        ConfiguracionAppRepository.actualizarLogo(logo)

        assertEquals(
            logo,
            ConfiguracionAppRepository.logoAppUri
        )
    }

    @Test
    fun reemplazarLogoExistente() {
        ConfiguracionAppRepository.actualizarLogo(
            "file:///logo_anterior.jpg"
        )

        ConfiguracionAppRepository.actualizarLogo(
            "file:///logo_nuevo.jpg"
        )

        assertEquals(
            "file:///logo_nuevo.jpg",
            ConfiguracionAppRepository.logoAppUri
        )
    }

    @Test
    fun eliminarLogoPersonalizado() {
        ConfiguracionAppRepository.actualizarLogo(
            "file:///logo_prueba.jpg"
        )

        ConfiguracionAppRepository.actualizarLogo("")

        assertEquals(
            "",
            ConfiguracionAppRepository.logoAppUri
        )
    }

    // Actualización de temas

    @Test
    fun actualizarGamaDeColor() {
        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.AZUL_CORPORATIVO
        )

        assertEquals(
            GamaColorApp.AZUL_CORPORATIVO,
            ConfiguracionAppRepository.gamaColorSeleccionada
        )
    }

    @Test
    fun cambiarEntreTodasLasGamasDisponibles() {
        for (gama in GamaColorApp.values()) {
            ConfiguracionAppRepository.actualizarGamaColor(gama)

            assertEquals(
                gama,
                ConfiguracionAppRepository.gamaColorSeleccionada
            )
        }
    }

    @Test
    fun cambiarTemaConservaLogoPersonalizado() {
        val logo = "file:///logo_corporativo.jpg"

        ConfiguracionAppRepository.actualizarLogo(logo)

        ConfiguracionAppRepository.actualizarGamaColor(
            GamaColorApp.PURPURA_SALUD
        )

        assertEquals(
            logo,
            ConfiguracionAppRepository.logoAppUri
        )

        assertEquals(
            GamaColorApp.PURPURA_SALUD,
            ConfiguracionAppRepository.gamaColorSeleccionada
        )
    }
}