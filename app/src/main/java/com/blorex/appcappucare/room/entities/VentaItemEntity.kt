package com.blorex.appcappucare.room.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "venta_items",
    foreignKeys = [
        ForeignKey(
            entity = VentaEntity::class,
            parentColumns = ["folio"],
            childColumns = ["ventaFolio"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ventaFolio")]
)
data class VentaItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ventaFolio: String,
    val productoCodigo: String,
    val productoNombre: String,
    val productoDescripcion: String,
    val precioUnitario: Double,
    val cantidadVendida: Int,
    val unidadMedida: String,
    val cantidadDisponible: Int,
    val nivelMinimo: Int,
    val estadoStock: String,
    val imagenesJson: String
)
