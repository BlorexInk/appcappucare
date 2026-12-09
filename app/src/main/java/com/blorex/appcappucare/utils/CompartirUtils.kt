
package com.blorex.appcappucare.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.blorex.appcappucare.model.Producto
import java.io.File
import java.text.NumberFormat
import java.util.*

/**
 * Utilidad encargada de compartir fichas de productos
 * mediante los recursos nativos de Android.
 */
object CompartirUtils {

    fun compartirProducto(context: Context, producto: Producto) {
        val formatoMoneda = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply {
            maximumFractionDigits = 0
        }

        val primeraImagenUri = producto.imagenes.firstOrNull() ?: ""

        val textoCompartir = """
            🏥 AppCappuCare - Insumo Médico

            📌 Producto: ${producto.nombre}
            🔢 Código Identificador: ${producto.codigo}
            💲 Precio: ${formatoMoneda.format(producto.valor)}
            📦 Stock Disponible: ${producto.cantidadDisponible} ${producto.unidadMedida}
            📝 Descripción: ${if (producto.descripcion.isNotBlank()) producto.descripcion else "Insumo médico hospitalario de alta calidad para clínica y salud."}

            📲 Descarga la AppCappuCare para realizar tus pedidos y consultar el catálogo completo.
        """.trimIndent()

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_SUBJECT,
                "Insumo Médico AppCappuCare: ${producto.nombre}"
            )
            putExtra(Intent.EXTRA_TEXT, textoCompartir)

            try {
                val uriSegura = when {
                    primeraImagenUri.startsWith("content://") -> {
                        Uri.parse(primeraImagenUri)
                    }

                    primeraImagenUri.startsWith("file://") -> {
                        val ruta = Uri.parse(primeraImagenUri).path
                        val archivo = ruta?.let { File(it) }

                        if (archivo != null && archivo.isFile) {
                            FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                archivo
                            )
                        } else {
                            null
                        }
                    }

                    else -> null
                }

                if (uriSegura != null) {
                    putExtra(Intent.EXTRA_STREAM, uriSegura)

                    clipData = ClipData.newRawUri(
                        "Imagen del producto",
                        uriSegura
                    )

                    type = "image/*"
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

            } catch (e: Exception) {
                Log.w(
                    "CompartirUtils",
                    "No fue posible adjuntar la imagen.",
                    e
                )
            }
        }

        try {
            val chooser = Intent.createChooser(
                sendIntent,
                "Compartir insumo '${producto.nombre}' vía..."
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(chooser)

        } catch (e: Exception) {
            Log.e(
                "CompartirUtils",
                "Error al compartir el producto.",
                e
            )

            Toast.makeText(
                context,
                "No fue posible compartir el producto.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
