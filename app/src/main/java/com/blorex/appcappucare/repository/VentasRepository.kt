package com.blorex.appcappucare.repository

import androidx.compose.runtime.mutableStateListOf
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.model.Venta
import com.blorex.appcappucare.model.VentaItem
import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.VentaEntity
import com.blorex.appcappucare.room.entities.VentaItemEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * Repositorio de historial de ventas, compradores y generación de informes ejecutivos con estadísticas.
 */
object VentasRepository {

    private val historialVentas = mutableStateListOf<Venta>()

    private var roomDatabase: AppRoomDatabase? = null

    private val repositoryScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }

    var ventasCargadas by androidx.compose.runtime.mutableStateOf(false)
        private set

    init {
        // Ventas de muestra precargadas para informes y estadísticas
        val prod1 = Producto("JR-10ML", "Jeringa 10ml", "Jeringa estéril", 1200.0, 45, "un", 20, EstadoStock.DISPONIBLE)
        val prod2 = Producto("OXI-PUL-01", "Oxímetro de Pulso", "Oxímetro digital", 24900.0, 12, "un", 5, EstadoStock.DISPONIBLE)
        val prod3 = Producto("TERM-DIG-01", "Termómetro Digital", "Termómetro digital", 4500.0, 18, "un", 8, EstadoStock.DISPONIBLE)

        historialVentas.addAll(
            listOf(
                Venta(
                    folio = "VTA-8492",
                    fecha = "21/10/2026 09:15",
                    cliente = "Clínica RedSalud SpA",
                    items = listOf(VentaItem(prod1, 10), VentaItem(prod2, 2)),
                    vendedorUsername = "vendedor",
                    vendedorNombre = "Luis Gómez",
                    tipoComprobante = "Factura",
                    metodoPago = "Webpay / Transbank",
                    emailCliente = "contacto@redsalud.cl",
                    telefonoCliente = "+56 9 8877 6655",
                    direccionCliente = "Av. Providencia 2000",
                    regionCliente = "Región Metropolitana de Santiago",
                    comunaCliente = "Providencia"
                ),
                Venta(
                    folio = "VTA-3104",
                    fecha = "21/10/2026 11:30",
                    cliente = "María Fernández",
                    items = listOf(VentaItem(prod3, 1), VentaItem(prod1, 5)),
                    vendedorUsername = "gerente",
                    vendedorNombre = "Roberto Silva",
                    tipoComprobante = "Boleta",
                    metodoPago = "Transferencia Bancaria",
                    emailCliente = "m.fernandez@gmail.com",
                    telefonoCliente = "+56 9 5544 3322",
                    direccionCliente = "Calle Los Alerces 45",
                    regionCliente = "Valparaíso",
                    comunaCliente = "Viña del Mar"
                )
            )
        )
    }


    private fun convertirVenta(venta: Venta): VentaEntity {
        return VentaEntity(
            folio = venta.folio,
            fecha = venta.fecha,
            cliente = venta.cliente,
            totalItems = venta.totalItems,
            montoTotal = venta.montoTotal,
            vendedorUsername = venta.vendedorUsername,
            vendedorNombre = venta.vendedorNombre,
            tipoComprobante = venta.tipoComprobante,
            metodoPago = venta.metodoPago,
            emailCliente = venta.emailCliente,
            telefonoCliente = venta.telefonoCliente,
            direccionCliente = venta.direccionCliente,
            regionCliente = venta.regionCliente,
            comunaCliente = venta.comunaCliente
        )
    }

    private fun convertirItems(venta: Venta): List<VentaItemEntity> {
        return venta.items.map { item ->
            val producto = item.producto

            VentaItemEntity(
                ventaFolio = venta.folio,
                productoCodigo = producto.codigo,
                productoNombre = producto.nombre,
                productoDescripcion = producto.descripcion,
                precioUnitario = producto.valor,
                cantidadVendida = item.cantidadVendida,
                unidadMedida = producto.unidadMedida,
                cantidadDisponible = producto.cantidadDisponible,
                nivelMinimo = producto.nivelMinimo,
                estadoStock = producto.estadoStock.name,
                imagenesJson = JSONArray(producto.imagenes).toString()
            )
        }
    }

    private fun reconstruirVenta(
        entidad: VentaEntity,
        items: List<VentaItemEntity>
    ): Venta {
        return Venta(
            folio = entidad.folio,
            fecha = entidad.fecha,
            cliente = entidad.cliente,
            items = items.map { item ->

                val json = JSONArray(item.imagenesJson)

                val imagenes = List(json.length()) { index ->
                    json.getString(index)
                }

                VentaItem(
                    producto = Producto(
                        codigo = item.productoCodigo,
                        nombre = item.productoNombre,
                        descripcion = item.productoDescripcion,
                        valor = item.precioUnitario,
                        cantidadDisponible = item.cantidadDisponible,
                        unidadMedida = item.unidadMedida,
                        nivelMinimo = item.nivelMinimo,
                        estadoStock = EstadoStock.valueOf(
                            item.estadoStock
                        ),
                        imagenes = imagenes
                    ),
                    cantidadVendida = item.cantidadVendida
                )
            },
            totalItems = entidad.totalItems,
            montoTotal = entidad.montoTotal,
            vendedorUsername = entidad.vendedorUsername,
            vendedorNombre = entidad.vendedorNombre,
            tipoComprobante = entidad.tipoComprobante,
            metodoPago = entidad.metodoPago,
            emailCliente = entidad.emailCliente,
            telefonoCliente = entidad.telefonoCliente,
            direccionCliente = entidad.direccionCliente,
            regionCliente = entidad.regionCliente,
            comunaCliente = entidad.comunaCliente
        )
    }


    fun inicializar(context: Context) {
        if (roomDatabase != null) return

        roomDatabase = AppRoomDatabase.getDatabase(
            context.applicationContext
        )

        cargarDesdeBaseDeDatos()
    }

    fun cargarDesdeBaseDeDatos() {
        val db = roomDatabase ?: return

        repositoryScope.launch {
            ventasCargadas = false

            try {
                ProductosRepository.ejecutarOperacionExclusiva {

                    val ventasIniciales = historialVentas.toList()

                    val ventasGuardadas = withContext(Dispatchers.IO) {

                        db.withTransaction {
                            val dao = db.ventaDao()

                            if (dao.contarVentas() == 0) {
                                ventasIniciales.asReversed().forEach { venta ->
                                    dao.guardarVentaCompleta(
                                        convertirVenta(venta),
                                        convertirItems(venta)
                                    )
                                }
                            }

                            dao.obtenerTodas().map { entidad ->
                                reconstruirVenta(
                                    entidad,
                                    dao.obtenerItemsPorVenta(entidad.folio)
                                )
                            }
                        }
                    }

                    historialVentas.clear()
                    historialVentas.addAll(ventasGuardadas)

                    ventasCargadas = true
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "CappuCareVentas",
                    "Error al cargar el historial de ventas desde Room",
                    e
                )
            }
        }
    }



    /** Retorna el historial completo de ventas registradas. */
    fun obtenerHistorialVentas(): List<Venta> = historialVentas

    /** Registra una nueva venta completada en el historial. */
    fun registrarVenta(venta: Venta) {
        historialVentas.add(0, venta)
    }


    suspend fun registrarVentaPersistente(venta: Venta): Boolean {

        if (roomDatabase == null || !ventasCargadas) {
            return false
        }

        if (venta.items.isEmpty()) {
            return false
        }

        val ventaSegura = venta.copy(
            items = venta.items.map { item ->
                item.copy(
                    producto = item.producto.copy(
                        imagenes = item.producto.imagenes.toList()
                    )
                )
            }
        )

        val guardada = ProductosRepository.guardarVentaYDescontarStock(
            venta = ventaSegura
        ) { db ->

            val dao = db.ventaDao()

            check(!dao.existeVenta(ventaSegura.folio)) {
                "El folio de la venta ya existe."
            }

            dao.guardarVentaCompleta(
                convertirVenta(ventaSegura),
                convertirItems(ventaSegura)
            )
        }

        if (guardada) {
            historialVentas.add(0, ventaSegura)
        }

        return guardada
    }


    /** Suma total acumulada en dinero ($) de todas las ventas. */
    fun calcularMontoTotalAcumulado(): Double {
        return historialVentas.sumOf { it.montoTotal }
    }

    /** Total de productos/unidades comercializadas. */
    fun calcularTotalUnidadesVendidas(): Int {
        return historialVentas.sumOf { it.totalItems }
    }

    /** Producto con mayor número de unidades vendidas. */
    fun obtenerProductoMasVendido(): String {
        val mapaCantidades = mutableMapOf<String, Int>()
        for (v in historialVentas) {
            for (item in v.items) {
                val ac = mapaCantidades.getOrDefault(item.producto.nombre, 0)
                mapaCantidades[item.producto.nombre] = ac + item.cantidadVendida
            }
        }
        return mapaCantidades.maxByOrNull { it.value }?.key ?: "Jeringa 10ml"
    }
}
