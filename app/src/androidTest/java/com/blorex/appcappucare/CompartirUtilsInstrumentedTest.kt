package com.blorex.appcappucare

import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class CompartirUtilsInstrumentedTest {

    @Test
    fun fileProviderComparteArchivoLocalDeFormaSegura() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val directorio = File(
            context.filesDir,
            "imagenes_productos"
        ).apply {
            mkdirs()
        }

        val archivo = File.createTempFile(
            "producto_prueba_",
            ".jpg",
            directorio
        )

        val contenido = byteArrayOf(1, 2, 3, 4)

        try {
            archivo.writeBytes(contenido)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                archivo
            )

            assertEquals("content", uri.scheme)

            assertEquals(
                "${context.packageName}.fileprovider",
                uri.authority
            )

            assertNotEquals(Uri.fromFile(archivo), uri)

            val contenidoLeido = context.contentResolver
                .openInputStream(uri)
                ?.use { it.readBytes() }

            assertNotNull(contenidoLeido)
            assertArrayEquals(contenido, contenidoLeido)

        } finally {
            archivo.delete()
        }
    }
}