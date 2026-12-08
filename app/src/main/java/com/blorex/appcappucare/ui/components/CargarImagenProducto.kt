package com.blorex.appcappucare.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blorex.appcappucare.utils.ImagenesLocalesUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Componente encargado de cargar imágenes locales,
 * recursos Assets y fotografías remotas del servidor.
 *
 * Las imágenes remotas se almacenan internamente
 * para permitir su visualización sin conexión.
 */
@Composable
fun CargarImagenProducto(
    uriString: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val context = LocalContext.current

    var imageBitmap by remember(uriString) {
        mutableStateOf<ImageBitmap?>(null)
    }

    var errorCarga by remember(uriString) {
        mutableStateOf(false)
    }

    LaunchedEffect(uriString) {

        if (uriString.isBlank()) {
            errorCarga = true
            return@LaunchedEffect
        }

        try {
            val bitmap = withContext(Dispatchers.IO) {

                when {

                    // Fotografías remotas con almacenamiento local
                    uriString.startsWith("http://") ||
                            uriString.startsWith("https://") -> {

                        val archivo =
                            ImagenesLocalesUtils.obtenerImagenRemota(
                                context = context,
                                url = uriString
                            )

                        archivo?.let {
                            BitmapFactory.decodeFile(it.absolutePath)
                        }
                    }

                    // Imágenes incluidas en Assets
                    uriString.startsWith("asset://") ||
                            uriString.startsWith("assets/") -> {

                        val assetPath = uriString
                            .removePrefix("asset://")
                            .removePrefix("assets/")

                        context.assets.open(assetPath).use {
                            BitmapFactory.decodeStream(it)
                        }
                    }

                    // Fotografías de cámara y almacenamiento local
                    uriString.startsWith("content://") ||
                            uriString.startsWith("file://") -> {

                        context.contentResolver
                            .openInputStream(Uri.parse(uriString))
                            ?.use {
                                BitmapFactory.decodeStream(it)
                            }
                    }

                    else -> null
                }
            }

            imageBitmap = bitmap?.asImageBitmap()
            errorCarga = bitmap == null

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            errorCarga = true

            android.util.Log.e(
                "CappuCareImagenes",
                "Error al cargar imagen: $uriString",
                e
            )
        }
    }

    Box(
        modifier = modifier.background(
            MaterialTheme.colorScheme.secondaryContainer
        ),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null && !errorCarga) {

            Image(
                bitmap = imageBitmap!!,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

        } else {

            // Icono predeterminado cuando no hay fotografía
            Icon(
                imageVector = Icons.Default.MedicalServices,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
