package com.blorex.appcappucare

import android.content.Context
import android.net.Uri
import com.blorex.appcappucare.utils.ImagenesLocalesUtils
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImagenesLocalesUtilsTest {

    private lateinit var context: Context
    private lateinit var servidor: MockWebServer
    private lateinit var directorio: File

    private val contenidoPrueba =
        byteArrayOf(1, 2, 3, 4, 5)

    @Before
    fun prepararPrueba() {
        context = RuntimeEnvironment.getApplication()

        directorio = File(
            context.filesDir,
            "imagenes_productos"
        )

        directorio.deleteRecursively()

        servidor = MockWebServer()
        servidor.start()
    }

    @After
    fun finalizarPrueba() {
        servidor.shutdown()
        directorio.deleteRecursively()
    }

    private fun crearArchivoOrigen(): File {
        return File.createTempFile(
            "imagen_prueba_",
            ".jpg",
            context.cacheDir
        ).apply {
            writeBytes(contenidoPrueba)
        }
    }

    private fun archivoCache(url: String): File {
        val identificador = MessageDigest
            .getInstance("SHA-256")
            .digest(url.toByteArray(Charsets.UTF_8))
            .joinToString("") {
                "%02x".format(it.toInt() and 0xff)
            }

        directorio.mkdirs()

        return File(
            directorio,
            "remota_$identificador.jpg"
        )
    }

    // Almacenamiento local

    @Test
    fun guardarImagenLocalCorrectamente() = runTest {
        val origen = crearArchivoOrigen()

        try {
            val resultado =
                ImagenesLocalesUtils.guardarImagenLocal(
                    context,
                    Uri.fromFile(origen).toString()
                )

            assertNotNull(resultado)
            assertTrue(resultado!!.startsWith("file:"))
        } finally {
            origen.delete()
        }
    }

    @Test
    fun guardarImagenLocalConservaContenido() = runTest {
        val origen = crearArchivoOrigen()

        try {
            val resultado =
                ImagenesLocalesUtils.guardarImagenLocal(
                    context,
                    Uri.fromFile(origen).toString()
                )

            assertNotNull(resultado)

            val destino = File(
                Uri.parse(resultado!!).path!!
            )

            assertArrayEquals(
                contenidoPrueba,
                destino.readBytes()
            )
        } finally {
            origen.delete()
        }
    }

    @Test
    fun guardarImagenCreaDirectorio() = runTest {
        val origen = crearArchivoOrigen()

        try {
            assertFalse(directorio.exists())

            ImagenesLocalesUtils.guardarImagenLocal(
                context,
                Uri.fromFile(origen).toString()
            )

            assertTrue(directorio.isDirectory)
        } finally {
            origen.delete()
        }
    }

    @Test
    fun guardarImagenUtilizaNombreCorrecto() = runTest {
        val origen = crearArchivoOrigen()

        try {
            val resultado =
                ImagenesLocalesUtils.guardarImagenLocal(
                    context,
                    Uri.fromFile(origen).toString()
                )

            assertNotNull(resultado)

            val destino = File(
                Uri.parse(resultado!!).path!!
            )

            assertTrue(destino.name.startsWith("local_"))
            assertTrue(destino.name.endsWith(".jpg"))
            assertEquals(directorio, destino.parentFile)
        } finally {
            origen.delete()
        }
    }

    @Test
    fun guardarMismaImagenGeneraArchivosDiferentes() =
        runTest {

            val origen = crearArchivoOrigen()

            try {
                val uri = Uri.fromFile(origen).toString()

                val primera =
                    ImagenesLocalesUtils.guardarImagenLocal(
                        context,
                        uri
                    )

                val segunda =
                    ImagenesLocalesUtils.guardarImagenLocal(
                        context,
                        uri
                    )

                assertNotNull(primera)
                assertNotNull(segunda)
                assertNotEquals(primera, segunda)
            } finally {
                origen.delete()
            }
        }

    @Test
    fun guardarArchivoInexistenteRetornaNull() = runTest {
        val inexistente = File(
            context.cacheDir,
            "imagen_inexistente.jpg"
        )

        inexistente.delete()

        val resultado =
            ImagenesLocalesUtils.guardarImagenLocal(
                context,
                Uri.fromFile(inexistente).toString()
            )

        assertNull(resultado)
    }

    @Test
    fun errorLocalNoDejaArchivosIncompletos() = runTest {
        val inexistente = File(
            context.cacheDir,
            "archivo_inexistente.jpg"
        )

        inexistente.delete()

        ImagenesLocalesUtils.guardarImagenLocal(
            context,
            Uri.fromFile(inexistente).toString()
        )

        assertTrue(
            directorio.listFiles().orEmpty().isEmpty()
        )
    }

    // Descarga de imágenes remotas

    @Test
    fun descargarImagenRemotaCorrectamente() = runTest {
        servidor.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("Imagen de prueba")
        )

        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/imagen.jpg").toString()
            )

        assertNotNull(resultado)
        assertTrue(resultado!!.exists())
        assertEquals(
            "Imagen de prueba",
            resultado.readText()
        )
    }

    @Test
    fun descargaUtilizaMetodoGet() = runTest {
        servidor.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("Imagen")
        )

        ImagenesLocalesUtils.obtenerImagenRemota(
            context,
            servidor.url("/foto.jpg").toString()
        )

        val solicitud = servidor.takeRequest()

        assertEquals("GET", solicitud.method)
        assertEquals("/foto.jpg", solicitud.path)
    }

    @Test
    fun descargaUtilizaNombreBasadoEnSha256() = runTest {
        servidor.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("Imagen")
        )

        val url = servidor.url("/foto.jpg").toString()

        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                url
            )

        assertEquals(
            archivoCache(url),
            resultado
        )
    }

    @Test
    fun descargarMismaUrlUtilizaCache() = runTest {
        servidor.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("Imagen original")
        )

        val url = servidor.url("/foto.jpg").toString()

        val primera =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                url
            )

        assertNotNull(primera)

        val segunda =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                url
            )

        assertEquals(primera, segunda)
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun cacheExistenteEvitaPeticionHttp() = runTest {
        val url = servidor.url("/cache.jpg").toString()

        val cache = archivoCache(url)
        cache.writeText("Imagen almacenada")

        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                url
            )

        assertEquals(cache, resultado)
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun cacheVaciaSeDescargaNuevamente() = runTest {
        val url = servidor.url("/cache.jpg").toString()

        archivoCache(url).writeText("")

        servidor.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("Nueva imagen")
        )

        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                url
            )

        assertNotNull(resultado)
        assertEquals("Nueva imagen", resultado!!.readText())
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun urlsDiferentesGeneranArchivosDiferentes() = runTest {
        servidor.enqueue(
            MockResponse().setBody("Primera imagen")
        )

        servidor.enqueue(
            MockResponse().setBody("Segunda imagen")
        )

        val primera =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/primera.jpg").toString()
            )

        val segunda =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/segunda.jpg").toString()
            )

        assertNotNull(primera)
        assertNotNull(segunda)
        assertNotEquals(primera, segunda)
        assertEquals(2, servidor.requestCount)
    }

    // Manejo de errores

    @Test
    fun descargaHttp404RetornaNull() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(404)
        )

        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/inexistente.jpg").toString()
            )

        assertNull(resultado)
    }

    @Test
    fun descargaHttp500RetornaNull() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(500)
        )

        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/error.jpg").toString()
            )

        assertNull(resultado)
    }

    @Test
    fun descargaConContenidoVacioRetornaNull() = runTest {
        servidor.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("")
        )

        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/vacia.jpg").toString()
            )

        assertNull(resultado)
    }

    @Test
    fun descargaConUrlInvalidaRetornaNull() = runTest {
        val resultado =
            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                "url-invalida"
            )

        assertNull(resultado)
    }

    @Test
    fun descargaExitosaEliminaArchivosTemporales() =
        runTest {

            servidor.enqueue(
                MockResponse().setBody("Imagen")
            )

            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/foto.jpg").toString()
            )

            assertFalse(
                directorio.listFiles().orEmpty().any {
                    it.name.endsWith(".tmp")
                }
            )
        }

    @Test
    fun descargaVaciaEliminaArchivosTemporales() =
        runTest {

            servidor.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("")
            )

            ImagenesLocalesUtils.obtenerImagenRemota(
                context,
                servidor.url("/vacia.jpg").toString()
            )

            assertTrue(
                directorio.listFiles().orEmpty().isEmpty()
            )
        }
}