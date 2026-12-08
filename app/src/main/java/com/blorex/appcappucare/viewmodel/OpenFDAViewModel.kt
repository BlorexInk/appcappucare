
package com.blorex.appcappucare.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blorex.appcappucare.network.DatosOpenFDA
import com.blorex.appcappucare.repository.api.OpenFDARepository
import com.blorex.appcappucare.repository.api.ResultadoOpenFDA
import kotlinx.coroutines.launch

class OpenFDAViewModel(
    private val repository: OpenFDARepository = OpenFDARepository()
) : ViewModel() {

    var busqueda by mutableStateOf("")
        private set

    var cargando by mutableStateOf(false)
        private set

    var medicamentos by mutableStateOf<List<DatosOpenFDA>>(emptyList())
        private set

    var mensajeError by mutableStateOf<String?>(null)
        private set

    fun actualizarBusqueda(valor: String) {
        busqueda = valor
        mensajeError = null
    }

    fun buscarMedicamento() {

        if (cargando) return

        val consulta = busqueda.trim()

        mensajeError = null
        medicamentos = emptyList()

        if (consulta.isBlank()) {
            mensajeError = "Ingresa el nombre de un medicamento."
            return
        }

        cargando = true

        viewModelScope.launch {
            try {
                when (val resultado = repository.buscar(consulta)) {

                    is ResultadoOpenFDA.Exito -> {
                        medicamentos = resultado.medicamentos
                    }

                    is ResultadoOpenFDA.Error -> {
                        mensajeError = resultado.mensaje
                    }
                }
            } finally {
                cargando = false
            }
        }
    }

    fun limpiarBusqueda() {
        if (cargando) return

        busqueda = ""
        medicamentos = emptyList()
        mensajeError = null
    }
}
