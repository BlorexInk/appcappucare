
package com.blorex.appcappucare.repository.api

import com.blorex.appcappucare.network.ApiOpenFDA
import com.blorex.appcappucare.network.ClienteOpenFDA
import com.blorex.appcappucare.network.DatosOpenFDA
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

sealed class ResultadoOpenFDA {

    data class Exito(
        val medicamentos: List<DatosOpenFDA>
    ) : ResultadoOpenFDA()

    data class Error(
        val mensaje: String
    ) : ResultadoOpenFDA()
}

class OpenFDARepository(
    private val api: ApiOpenFDA = ClienteOpenFDA.servicio
) {

    suspend fun buscar(nombre: String): ResultadoOpenFDA {

        val consulta = nombre.trim()

        if (consulta.isBlank()) {
            return ResultadoOpenFDA.Error(
                "Ingresa el nombre de un medicamento."
            )
        }

        if (!consulta.matches(Regex("[a-zA-Z0-9 -]{2,80}"))) {
            return ResultadoOpenFDA.Error(
                "Ingresa un nombre válido de 2 a 80 caracteres."
            )
        }

        val termino = if (
            consulta.equals("paracetamol", ignoreCase = true)
        ) {
            "acetaminophen"
        } else {
            consulta
        }

        return try {

            val respuesta = api.buscarMedicamento(
                busqueda = "openfda.generic_name:\"$termino\" OR openfda.brand_name:\"$termino\"",
                limite = 5
            )

            val medicamentos = respuesta.results
                .orEmpty()
                .mapNotNull { it.openfda }
                .filter {
                    !it.nombreGenerico.isNullOrEmpty() ||
                            !it.nombreComercial.isNullOrEmpty()
                }

            if (medicamentos.isEmpty()) {
                ResultadoOpenFDA.Error(
                    "No se encontraron medicamentos."
                )
            } else {
                ResultadoOpenFDA.Exito(medicamentos)
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: HttpException) {

            when (e.code()) {
                404 -> ResultadoOpenFDA.Error(
                    "No se encontraron medicamentos."
                )

                429 -> ResultadoOpenFDA.Error(
                    "Demasiadas consultas. Intenta más tarde."
                )

                else -> ResultadoOpenFDA.Error(
                    "Error del servicio externo (${e.code()})."
                )
            }

        } catch (e: IOException) {
            ResultadoOpenFDA.Error(
                "No se pudo conectar con openFDA. Revisa tu conexión a Internet."
            )

        } catch (e: Exception) {
            ResultadoOpenFDA.Error(
                "No se pudo procesar la información del medicamento."
            )
        }
    }
}
