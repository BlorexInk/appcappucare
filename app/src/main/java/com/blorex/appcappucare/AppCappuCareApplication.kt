package com.blorex.appcappucare

import android.app.Application
import com.blorex.appcappucare.repository.AuthRepository
import com.blorex.appcappucare.repository.ConfiguracionAppRepository
import com.blorex.appcappucare.repository.FavoritosRepository
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.repository.SolicitudesRepository
import com.blorex.appcappucare.repository.VentasRepository

class AppCappuCareApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Inicialización de los repositorios conectados a Room
        ProductosRepository.inicializarBaseDeDatos(this)
        FavoritosRepository.inicializar(this)
        AuthRepository.inicializar(this)
        SolicitudesRepository.inicializar(this)
        ConfiguracionAppRepository.inicializar(this)
        VentasRepository.inicializar(this)
    }
}
