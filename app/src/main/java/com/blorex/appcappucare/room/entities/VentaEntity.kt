package com.blorex.appcappucare.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ventas")
data class VentaEntity(
    @PrimaryKey
    val folio: String,
    val fecha: String,
    val cliente: String,
    val totalItems: Int,
    val montoTotal: Double,
    val vendedorUsername: String,
    val vendedorNombre: String,
    val tipoComprobante: String,
    val metodoPago: String,
    val emailCliente: String,
    val telefonoCliente: String,
    val direccionCliente: String,
    val regionCliente: String,
    val comunaCliente: String
)
