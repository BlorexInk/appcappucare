package com.blorex.appcappucare.repository

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.room.AppRoomDatabase
import com.blorex.appcappucare.room.entities.UsuarioEntity
import com.blorex.appcappucare.repository.sync.EliminacionesPendientesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Repositorio encargado del control de usuarios, roles, permisos y autenticación en Jetpack Room.
 */
object AuthRepository {

    private var roomDatabase: AppRoomDatabase? = null

    private var appContext: Context? = null
    private val listaUsuarios = mutableStateListOf<Usuario>()
    var usuariosCargados by mutableStateOf(false)
        private set

    var errorCargaUsuarios by mutableStateOf(false)
        private set

    /** Usuarios habilitados por defecto en el sistema. */
    val usuariosPorDefecto = listOf(
        Usuario(
            "blorex",
            "1234",
            "Carlos Blorex",
            "TI",
            "Sistemas / TI",
            "blorexink@gmail.com",
            "+56 9 1234 5678",
            "Av. Principal 100",
            "Bodega Central XXXX"
        ),
        Usuario(
            "admin",
            "admin123",
            "Ana Martínez",
            "Administrador",
            "Administración General",
            "blorexink@gmail.com",
            "+56 9 8765 4321",
            "Calle Centro 250",
            "Bodega Central XXXX"
        ),
        Usuario(
            "gerente",
            "gerente123",
            "Roberto Silva",
            "Gerente de Tienda",
            "Gerencia de Tienda",
            "blorexink@gmail.com",
            "+56 9 5555 6666",
            "Av. Los Leones 50",
            "Bodega Central XXXX"
        ),
        Usuario(
            "vendedor",
            "pass123",
            "Luis Gómez",
            "Vendedor",
            "Ventas y Mostrador",
            "blorexink@gmail.com",
            "+56 9 4444 3333",
            "Pasaje Sol 12",
            "Bodega Central XXXX"
        )
    )

    /**
     * Inicializa el repositorio con la base de datos de Room y carga los usuarios persistidos.
     */
    fun inicializar(context: Context) {
        appContext = context.applicationContext

        if (roomDatabase == null) {
            roomDatabase = AppRoomDatabase.getDatabase(context.applicationContext)
            cargarDesdeDb()
        }
    }

    /** Recarga los usuarios desde la base de datos local Room. */
    fun cargarDesdeDb() {
        val db = roomDatabase ?: return
        val context = appContext ?: return

        CoroutineScope(Dispatchers.Main).launch {
            usuariosCargados = false
            errorCargaUsuarios = false

            try {
                val lista = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    val preferencias = context.getSharedPreferences(
                        "cappucare_usuarios",
                        Context.MODE_PRIVATE
                    )

                    val inicializado = preferencias.getBoolean(
                        "usuarios_inicializados",
                        false
                    )

                    val dao = db.usuarioDao()
                    val entidades = dao.obtenerTodosUsuarios()

                    if (!inicializado) {
                        if (entidades.isEmpty()) {
                            dao.guardarTodos(
                                usuariosPorDefecto.map {
                                    UsuarioEntity.fromDomainModel(it)
                                }
                            )
                        }

                        check(
                            preferencias.edit()
                                .putBoolean("usuarios_inicializados", true)
                                .commit()
                        ) {
                            "No se pudo registrar la inicialización de usuarios"
                        }
                    }

                    dao.obtenerTodosUsuarios().map {
                        it.toDomainModel()
                    }
                }

                listaUsuarios.clear()
                listaUsuarios.addAll(lista)
                usuariosCargados = true

            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                errorCargaUsuarios = true
                android.util.Log.e(
                    "CappuCareAuth",
                    "Error al cargar usuarios desde Room",
                    e
                )
            }
        }
    }

    /** Retorna la lista reactiva de usuarios registrados. */
    fun obtenerUsuarios(): List<Usuario> {
        return listaUsuarios
    }

    /**
     * Valida credenciales e inscribe el horario exacto de inicio de sesión del usuario.
     *
     * @param usernameInput Nombre de usuario ingresado.
     * @param passwordInput Contraseña ingresada.
     * @return Objeto [Usuario] autenticado con horario de sesión registrado.
     */
    fun autenticar(usernameInput: String, passwordInput: String): Usuario? {
        val inputUser = usernameInput.trim()
        val inputPass = passwordInput

        val usuarioEncontrado = listaUsuarios.find {
            it.username.equals(inputUser, ignoreCase = true) &&
                    it.password == inputPass
        }

        if (usuarioEncontrado != null) {
            val horaActual =
                SimpleDateFormat("HH:mm 'hrs' - dd/MM/yyyy", Locale.getDefault()).format(Date())
            val usuarioConSesion = usuarioEncontrado.copy(horaInicioSesion = horaActual)

            guardarOActualizarUsuario(usuarioConSesion)
            return usuarioConSesion
        }
        return null
    }

    /** Busca un usuario por username o correo. */
    fun buscarPorUsernameOEmail(query: String): Usuario? {
        val q = query.trim()

        return listaUsuarios.find {
            it.username.equals(q, ignoreCase = true) ||
                    it.email.equals(q, ignoreCase = true)
        }
    }

    /** Registra o actualiza un usuario en la BD de Room. */
    fun guardarOActualizarUsuario(usuario: Usuario): Boolean {
        roomDatabase?.let { db ->
            CoroutineScope(Dispatchers.IO).launch {
                db.usuarioDao().guardarOActualizarUsuario(UsuarioEntity.fromDomainModel(usuario))
            }
        }

        val idx =
            listaUsuarios.indexOfFirst { it.username.equals(usuario.username, ignoreCase = true) }
        if (idx != -1) {
            listaUsuarios[idx] = usuario
        } else {
            listaUsuarios.add(usuario)
        }
        return true
    }

    /** Aplica una eliminación recibida desde el servidor. */
    suspend fun aplicarEliminacionRemota(
        username: String
    ): Boolean = withContext(Dispatchers.Main) {

        val nombreUsuario = username.trim()

        if (nombreUsuario.isBlank() ||
            nombreUsuario.equals("blorex", ignoreCase = true)
        ) {
            return@withContext false
        }

        val db = roomDatabase ?: return@withContext false

        try {
            withContext(Dispatchers.IO) {
                val dao = db.usuarioDao()

                val usuarios = dao.obtenerTodosUsuarios()

                for (usuario in usuarios) {
                    if (usuario.username.equals(
                            nombreUsuario,
                            ignoreCase = true
                        )
                    ) {
                        dao.eliminarUsuario(usuario.username)
                    }
                }
            }

            listaUsuarios.removeAll {
                it.username.equals(
                    nombreUsuario,
                    ignoreCase = true
                )
            }

            true

        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e

        } catch (e: Exception) {
            android.util.Log.e(
                "CappuCareAuth",
                "Error al aplicar eliminación remota",
                e
            )
            false
        }
    }
    /** Elimina un usuario de la BD de Room. */
    fun eliminarUsuario(username: String): Boolean {
        val usuario = listaUsuarios.firstOrNull {
            it.username.equals(username.trim(), ignoreCase = true)
        } ?: return false

        if (usuario.username.equals("blorex", ignoreCase = true)) {
            return false
        }

        val context = appContext
        val db = roomDatabase

        if (db != null) {
            if (context == null) return false

            val registrado =
                EliminacionesPendientesRepository.registrarUsuario(
                    context,
                    usuario.username
                )

            if (!registrado) return false

            CoroutineScope(Dispatchers.IO).launch {
                db.usuarioDao().eliminarUsuario(usuario.username)
            }
        }

        return listaUsuarios.removeIf {
            it.username.equals(usuario.username, ignoreCase = true)
        }
    }
}
