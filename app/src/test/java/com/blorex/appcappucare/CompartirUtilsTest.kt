package com.blorex.appcappucare

import android.app.Activity
import android.content.Intent
import android.net.Uri
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.utils.CompartirUtils
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLog
import org.robolectric.annotation.Config
import java.text.NumberFormat
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CompartirUtilsTest {

    private lateinit var activity: Activity

    private val producto = Producto(
        codigo = "MED-001",
        nombre = "Paracetamol",
        descripcion = "Medicamento de prueba",
        valor = 2500.0,
        cantidadDisponible = 20,
        unidadMedida = "Caja",
        nivelMinimo = 5,
        estadoStock = EstadoStock.DISPONIBLE
    )

    @Before
    fun prepararPrueba() {
        ShadowLog.stream = System.out

        activity = Robolectric
            .buildActivity(Activity::class.java)
            .setup()
            .get()
    }

    private fun obtenerChooser(
        producto: Producto
    ): Intent {
        CompartirUtils.compartirProducto(
            activity,
            producto
        )

        val chooser =
            shadowOf(activity).nextStartedActivity

        assertNotNull(chooser)

        return chooser!!
    }

    @Suppress("DEPRECATION")
    private fun obtenerIntent(
        producto: Producto
    ): Intent {
        val chooser = obtenerChooser(producto)

        val intent =
            chooser.getParcelableExtra<Intent>(
                Intent.EXTRA_INTENT
            )

        assertNotNull(intent)

        return intent!!
    }

    private fun obtenerTexto(
        producto: Producto
    ): String {
        return obtenerIntent(producto)
            .getStringExtra(Intent.EXTRA_TEXT)
            .orEmpty()
    }

    // Intents nativos

    @Test
    fun compartirProductoAbreSelectorNativo() {
        val chooser = obtenerChooser(producto)

        assertEquals(
            Intent.ACTION_CHOOSER,
            chooser.action
        )
    }

    @Test
    fun selectorIncluyeNombreDelProducto() {
        val chooser = obtenerChooser(producto)

        val titulo = chooser
            .getCharSequenceExtra(Intent.EXTRA_TITLE)
            .toString()

        assertTrue(titulo.contains("Paracetamol"))
    }

    @Test
    fun compartirUtilizaActionSend() {
        val intent = obtenerIntent(producto)

        assertEquals(
            Intent.ACTION_SEND,
            intent.action
        )
    }

    @Test
    fun compartirSinImagenUtilizaTextoPlano() {
        val intent = obtenerIntent(producto)

        assertEquals("text/plain", intent.type)
    }

    @Test
    fun compartirIncluyeAsuntoCorrecto() {
        val intent = obtenerIntent(producto)

        assertEquals(
            "Insumo Médico AppCappuCare: Paracetamol",
            intent.getStringExtra(Intent.EXTRA_SUBJECT)
        )
    }

    // Contenido de la ficha

    @Test
    fun fichaIncluyeNombreDeAplicacion() {
        val texto = obtenerTexto(producto)

        assertTrue(texto.contains("AppCappuCare"))
    }

    @Test
    fun fichaIncluyeNombreDelProducto() {
        val texto = obtenerTexto(producto)

        assertTrue(
            texto.contains("Producto: Paracetamol")
        )
    }

    @Test
    fun fichaIncluyeCodigoIdentificador() {
        val texto = obtenerTexto(producto)

        assertTrue(
            texto.contains("Código Identificador: MED-001")
        )
    }

    @Test
    fun fichaIncluyePrecioEnFormatoChileno() {
        val formato = NumberFormat
            .getCurrencyInstance(Locale("es", "CL"))
            .apply {
                maximumFractionDigits = 0
            }

        val precioEsperado =
            formato.format(producto.valor)

        val texto = obtenerTexto(producto)

        assertTrue(
            texto.contains("Precio: $precioEsperado")
        )
    }

    @Test
    fun fichaIncluyeCantidadYUnidadDeMedida() {
        val texto = obtenerTexto(producto)

        assertTrue(
            texto.contains("Stock Disponible: 20 Caja")
        )
    }

    @Test
    fun fichaIncluyeDescripcionPersonalizada() {
        val texto = obtenerTexto(producto)

        assertTrue(
            texto.contains("Medicamento de prueba")
        )
    }

    @Test
    fun fichaSinDescripcionUtilizaTextoPredeterminado() {
        val texto = obtenerTexto(
            producto.copy(descripcion = "")
        )

        assertTrue(
            texto.contains(
                "Insumo médico hospitalario de alta calidad"
            )
        )
    }

    @Test
    fun fichaConDescripcionEnBlancoUtilizaTextoPredeterminado() {
        val texto = obtenerTexto(
            producto.copy(descripcion = "   ")
        )

        assertTrue(
            texto.contains(
                "Insumo médico hospitalario de alta calidad"
            )
        )
    }

    @Test
    fun fichaIncluyeStockAgotado() {
        val texto = obtenerTexto(
            producto.copy(
                cantidadDisponible = 0,
                estadoStock = EstadoStock.AGOTADO
            )
        )

        assertTrue(
            texto.contains("Stock Disponible: 0 Caja")
        )
    }

    @Test
    fun fichaIncluyeInvitacionAConsultarCatalogo() {
        val texto = obtenerTexto(producto)

        assertTrue(
            texto.contains("consultar el catálogo completo")
        )
    }

    // Fotografías

    @Test
    fun compartirSinImagenNoIncluyeStream() {
        val intent = obtenerIntent(producto)

        assertFalse(
            intent.hasExtra(Intent.EXTRA_STREAM)
        )
    }

    @Test
    fun compartirImagenContentUtilizaTipoImagen() {
        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(
                    "content://imagenes/producto.jpg"
                )
            )
        )

        assertEquals("image/*", intent.type)
    }

    @Test
    @Suppress("DEPRECATION")
    fun compartirImagenContentIncluyeUri() {
        val uri = "content://imagenes/producto.jpg"

        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(uri)
            )
        )

        assertEquals(
            Uri.parse(uri),
            intent.getParcelableExtra<Uri>(
                Intent.EXTRA_STREAM
            )
        )
    }

    @Test
    fun compartirImagenOtorgaPermisoDeLectura() {
        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(
                    "content://imagenes/producto.jpg"
                )
            )
        )

        assertTrue(
            intent.flags and
                    Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
        )
    }


    @Test
    @Suppress("DEPRECATION")
    fun compartirImagenFileConstruyeIntentDeImagen() {
        val archivo = File.createTempFile(
            "producto_prueba_",
            ".jpg",
            activity.filesDir
        )

        val uriSegura = Uri.parse(
            "content://${activity.packageName}.fileprovider/files/${archivo.name}"
        )

        try {
            archivo.writeBytes(byteArrayOf(1, 2, 3, 4))

            org.mockito.Mockito.mockStatic(
                androidx.core.content.FileProvider::class.java
            ).use { proveedor ->

                proveedor.`when`<Uri> {
                    androidx.core.content.FileProvider.getUriForFile(
                        activity,
                        "${activity.packageName}.fileprovider",
                        archivo
                    )
                }.thenReturn(uriSegura)

                val intent = obtenerIntent(
                    producto.copy(
                        imagenes = listOf(
                            Uri.fromFile(archivo).toString()
                        )
                    )
                )

                val uri = intent.getParcelableExtra<Uri>(
                    Intent.EXTRA_STREAM
                )

                assertEquals("image/*", intent.type)
                assertEquals(uriSegura, uri)
                assertEquals("content", uri?.scheme)

                assertEquals(
                    "${activity.packageName}.fileprovider",
                    uri?.authority
                )

                assertTrue(
                    intent.flags and
                            Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
                )

                assertEquals(
                    uri,
                    intent.clipData?.getItemAt(0)?.uri
                )

                proveedor.verify {
                    androidx.core.content.FileProvider.getUriForFile(
                        activity,
                        "${activity.packageName}.fileprovider",
                        archivo
                    )
                }
            }
        } finally {
            archivo.delete()
        }
    }

    @Test
    fun compartirArchivoInexistenteMantieneTextoPlano() {
        val archivo = File(
            activity.filesDir,
            "imagen_inexistente.jpg"
        )

        archivo.delete()

        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(
                    Uri.fromFile(archivo).toString()
                )
            )
        )

        assertEquals("text/plain", intent.type)
        assertFalse(intent.hasExtra(Intent.EXTRA_STREAM))
    }

    @Test
    fun compartirImagenContentIncluyeClipData() {
        val uri = Uri.parse(
            "content://imagenes/producto.jpg"
        )

        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(uri.toString())
            )
        )

        assertNotNull(intent.clipData)

        assertEquals(
            uri,
            intent.clipData?.getItemAt(0)?.uri
        )
    }

    @Test
    fun compartirSinImagenNoOtorgaPermisosDeLectura() {
        val intent = obtenerIntent(producto)

        assertEquals("text/plain", intent.type)

        assertEquals(
            0,
            intent.flags and
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
        )

        assertFalse(intent.hasExtra(Intent.EXTRA_STREAM))

        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                assertNull(clip.getItemAt(i).uri)
            }
        }
    }

    @Test
    fun selectorIncluyeFlagNewTask() {
        val chooser = obtenerChooser(producto)

        assertTrue(
            chooser.flags and
                    Intent.FLAG_ACTIVITY_NEW_TASK != 0
        )
    }

    @Test
    fun compartirImagenRemotaMantieneTextoPlano() {
        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(
                    "https://example.com/producto.jpg"
                )
            )
        )

        assertEquals("text/plain", intent.type)

        assertFalse(
            intent.hasExtra(Intent.EXTRA_STREAM)
        )
    }

    @Test
    fun compartirImagenDeAssetsMantieneTextoPlano() {
        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf("productos/foto.jpg")
            )
        )

        assertEquals("text/plain", intent.type)
    }

    @Test
    @Suppress("DEPRECATION")
    fun compartirVariasImagenesSeleccionaPrimera() {
        val primera = "content://imagenes/primera.jpg"
        val segunda = "content://imagenes/segunda.jpg"

        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(primera, segunda)
            )
        )

        assertEquals(
            Uri.parse(primera),
            intent.getParcelableExtra<Uri>(
                Intent.EXTRA_STREAM
            )
        )
    }

    @Test
    fun compartirImagenConservaTextoDescriptivo() {
        val intent = obtenerIntent(
            producto.copy(
                imagenes = listOf(
                    "content://imagenes/producto.jpg"
                )
            )
        )

        val texto = intent
            .getStringExtra(Intent.EXTRA_TEXT)
            .orEmpty()

        assertTrue(texto.contains("Paracetamol"))
        assertTrue(texto.contains("MED-001"))
    }
}