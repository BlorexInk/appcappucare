package com.blorex.appcappucare.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImagenesLocalesUtils {

    private fun directorioImagenes(context: Context): File {
        return File(
            context.filesDir,
            "imagenes_productos"
        ).apply {
            mkdirs()
        }
    }

    suspend fun guardarImagenLocal(
        context: Context,
        uriString: String
    ): String? = withContext(Dispatchers.IO) {

        var archivo: File? = null

        try {
            val uri = Uri.parse(uriString)

            val destino = File(
                directorioImagenes(context),
                "local_${UUID.randomUUID()}.jpg"
            )

            archivo = destino

            val entrada = context.contentResolver
                .openInputStream(uri)
                ?: return@withContext null

            entrada.use { input ->
                destino.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            Uri.fromFile(destino).toString()

        } catch (e: CancellationException) {
            archivo?.delete()
            throw e

        } catch (e: Exception) {
            archivo?.delete()

            android.util.Log.e(
                "CappuCareImagenes",
                "Error al guardar fotografía local",
                e
            )

            null
        }
    }

    private fun archivoImagenRemota(
        context: Context,
        url: String
    ): File {

        val identificador = MessageDigest
            .getInstance("SHA-256")
            .digest(url.toByteArray(Charsets.UTF_8))
            .joinToString("") {
                "%02x".format(it.toInt() and 0xff)
            }

        return File(
            directorioImagenes(context),
            "remota_$identificador.jpg"
        )
    }

    suspend fun obtenerImagenRemota(
        context: Context,
        url: String
    ): File? = withContext(Dispatchers.IO) {

        val archivo = archivoImagenRemota(context, url)

        if (archivo.exists() && archivo.length() > 0) {
            return@withContext archivo
        }

        var conexion: HttpURLConnection? = null
        var temporal: File? = null

        try {
            conexion = URL(url)
                .openConnection() as HttpURLConnection

            conexion.requestMethod = "GET"
            conexion.connectTimeout = 10000
            conexion.readTimeout = 10000

            if (conexion.responseCode !in 200..299) {
                return@withContext null
            }

            val descarga = File.createTempFile(
                "descarga_",
                ".tmp",
                directorioImagenes(context)
            )

            temporal = descarga

            conexion.inputStream.use { input ->
                descarga.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (descarga.length() > 0 &&
                descarga.renameTo(archivo)
            ) {
                archivo
            } else {
                null
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {

            android.util.Log.e(
                "CappuCareImagenes",
                "Error al descargar fotografía",
                e
            )

            null

        } finally {
            conexion?.disconnect()
            temporal?.delete()
        }
    }
}
