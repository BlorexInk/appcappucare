
package com.blorex.appcappucare.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class RespuestaOpenFDA(
    val results: List<MedicamentoOpenFDA>? = null
)

data class MedicamentoOpenFDA(
    val openfda: DatosOpenFDA? = null
)

data class DatosOpenFDA(
    @SerializedName("brand_name")
    val nombreComercial: List<String>? = null,

    @SerializedName("generic_name")
    val nombreGenerico: List<String>? = null,

    @SerializedName("manufacturer_name")
    val fabricante: List<String>? = null,

    @SerializedName("product_type")
    val tipoProducto: List<String>? = null
)

interface ApiOpenFDA {

    @GET("drug/label.json")
    suspend fun buscarMedicamento(
        @Query("search") busqueda: String,
        @Query("limit") limite: Int = 5
    ): RespuestaOpenFDA
}

object ClienteOpenFDA {

    private const val URL_BASE = "https://api.fda.gov/"

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val servicio: ApiOpenFDA by lazy {
        retrofit.create(ApiOpenFDA::class.java)
    }
}
