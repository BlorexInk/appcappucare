
package com.blorex.appcappucare.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.blorex.appcappucare.room.entities.VentaEntity
import com.blorex.appcappucare.room.entities.VentaItemEntity

@Dao
interface VentaDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insertarVenta(venta: VentaEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insertarItems(items: List<VentaItemEntity>)

    @Query("SELECT * FROM ventas ORDER BY rowid DESC")
    fun obtenerTodas(): List<VentaEntity>

    @Query("SELECT * FROM venta_items WHERE ventaFolio = :folio ORDER BY id ASC")
    fun obtenerItemsPorVenta(folio: String): List<VentaItemEntity>

    @Query("SELECT COUNT(*) FROM ventas")
    fun contarVentas(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM ventas WHERE folio = :folio)")
    fun existeVenta(folio: String): Boolean

    @Transaction
    fun guardarVentaCompleta(
        venta: VentaEntity,
        items: List<VentaItemEntity>
    ) {
        require(items.isNotEmpty())

        require(items.all {
            it.ventaFolio == venta.folio
        })

        insertarVenta(venta)
        insertarItems(items)
    }
}
