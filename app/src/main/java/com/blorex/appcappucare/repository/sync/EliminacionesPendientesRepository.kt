package com.blorex.appcappucare.repository.sync

import android.content.Context

object EliminacionesPendientesRepository {

    private const val PREFERENCIAS =
        "cappucare_sincronizacion"

    private const val CLAVE =
        "productos_eliminados_pendientes"

    private fun preferencias(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFERENCIAS,
            Context.MODE_PRIVATE
        )

    @Synchronized
    fun registrar(context: Context, codigo: String): Boolean {
        val pendientes = obtenerPendientes(context).toMutableSet()
        pendientes.add(codigo)

        return preferencias(context)
            .edit()
            .putStringSet(CLAVE, pendientes)
            .commit()
    }

    @Synchronized
    fun obtenerPendientes(context: Context): Set<String> {
        return preferencias(context)
            .getStringSet(CLAVE, emptySet())
            ?.toSet()
            ?: emptySet()
    }

    @Synchronized
    fun quitar(context: Context, codigo: String): Boolean {
        val pendientes = obtenerPendientes(context).toMutableSet()
        pendientes.remove(codigo)

        return preferencias(context)
            .edit()
            .putStringSet(CLAVE, pendientes)
            .commit()
    }
}
