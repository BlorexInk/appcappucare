package com.blorex.appcappucare.repository.sync

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.blorex.appcappucare.repository.ProductosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class ModoConexion {
    OFFLINE_ROOM,
    ONLINE_BACKEND
}

object SyncBackendRepository {

    var modoConexion by mutableStateOf(
        ModoConexion.OFFLINE_ROOM
    )

    var servidorUrlInput by mutableStateOf(
        "http://10.0.2.2:3000"
    )

    var estaSincronizando by mutableStateOf(false)
        private set

    var ultimoMensajeSincronizacion by mutableStateOf<String?>(null)

    fun sincronizarConServidorBackend(
        context: Context,
        scope: CoroutineScope
    ) {
        if (estaSincronizando) return

        estaSincronizando = true

        val baseUrl = servidorUrlInput.trim().trimEnd('/')

        scope.launch {
            try {
                ultimoMensajeSincronizacion =
                    "Esperando operaciones pendientes..."

                val resultado =
                    ProductosRepository.ejecutarOperacionExclusiva {

                        ultimoMensajeSincronizacion =
                            "Sincronizando productos, imágenes y eliminaciones pendientes..."

                        HttpSyncClient.procesarSincronizacionCompleta(
                            context = context.applicationContext,
                            baseUrl = baseUrl
                        )
                    }

                ultimoMensajeSincronizacion = resultado.mensaje

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                ultimoMensajeSincronizacion =
                    "Error durante la sincronización: ${e.localizedMessage}"

                android.util.Log.e(
                    "CappuCareSync",
                    "Error de sincronización",
                    e
                )

            } finally {
                estaSincronizando = false
            }
        }
    }
}
