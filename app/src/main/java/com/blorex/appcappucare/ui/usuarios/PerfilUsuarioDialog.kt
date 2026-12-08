package com.blorex.appcappucare.ui.usuarios

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blorex.appcappucare.model.SolicitudModificacion
import com.blorex.appcappucare.model.Usuario
import com.blorex.appcappucare.repository.AuthRepository
import com.blorex.appcappucare.repository.SolicitudesRepository
import com.blorex.appcappucare.ui.components.CargarImagenProducto
import com.blorex.appcappucare.utils.ValidadorPerfil
import com.blorex.appcappucare.utils.ValidadorSolicitud
import com.blorex.appcappucare.utils.ImagenesLocalesUtils
import kotlinx.coroutines.launch

/**
 * Diálogo modal para visualizar el Perfil de Usuario Completo.
 *
 * Para empleados no-TI, los datos son de solo lectura y ofrece la opción de **"Enviar Solicitud de Cambio a TI"**.
 * Las solicitudes de modificación se almacenan localmente en Room para su revisión por el personal de TI.
 *
 * @param usuario Usuario a consultar.
 * @param usuarioLogueado Usuario autenticado en uso.
 * @param onDismiss Callback para cerrar la ventana modal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilUsuarioDialog(
    usuario: Usuario,
    usuarioLogueado: Usuario,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val esTI = usuarioLogueado.rol.equals("TI", ignoreCase = true)

    var modoEdicion by remember { mutableStateOf(false) }
    var mostrarModalSolicitud by remember { mutableStateOf(false) }
    var mensajeConfirmacionSolicitud by remember { mutableStateOf<String?>(null) }
    var errorValidacion by remember { mutableStateOf<String?>(null) }

    var nombreCompleto by remember { mutableStateOf(usuario.nombreCompleto) }
    var telefono by remember { mutableStateOf(usuario.telefono) }
    var direccion by remember { mutableStateOf(usuario.direccion) }
    var bodega by remember { mutableStateOf(usuario.ubicacionBodega) }
    var fotoUrl by remember(usuario.username) {
        mutableStateOf(
            AuthRepository.obtenerUsuarios()
                .firstOrNull {
                    it.username.equals(
                        usuario.username,
                        ignoreCase = true
                    )
                }
                ?.fotoPerfilUrl ?: usuario.fotoPerfilUrl
        )
    }
    var categoriaCargo by remember { mutableStateOf(usuario.categoriaCargo) }

    // Launcher para cambiar foto de perfil desde la galería (Exclusivo para TI)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && esTI) {
            scope.launch {
                errorValidacion = null

                val imagenLocal = ImagenesLocalesUtils.guardarImagenLocal(
                    context,
                    uri.toString()
                )

                if (imagenLocal != null) {
                    val usuarioActual = AuthRepository.obtenerUsuarios()
                        .firstOrNull {
                            it.username.equals(
                                usuario.username,
                                ignoreCase = true
                            )
                        }

                    if (usuarioActual != null) {
                        val uActualizado = usuarioActual.copy(
                            fotoPerfilUrl = imagenLocal
                        )

                        AuthRepository.guardarOActualizarUsuario(uActualizado)
                        fotoUrl = imagenLocal
                    } else {
                        errorValidacion = "No se encontró el usuario."
                    }
                } else {
                    errorValidacion = "No se pudo guardar la fotografía de perfil."
                }
            }
        }
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }

                    // Solo el usuario TI (blorex) puede editar directamente los datos
                    if (esTI) {
                        IconButton(
                            onClick = {
                                errorValidacion = null

                                if (modoEdicion) {
                                    val usuarioActual = AuthRepository.obtenerUsuarios()
                                        .firstOrNull {
                                            it.username.equals(usuario.username, ignoreCase = true)
                                        } ?: usuario

                                    nombreCompleto = usuarioActual.nombreCompleto
                                    telefono = usuarioActual.telefono
                                    direccion = usuarioActual.direccion
                                    bodega = usuarioActual.ubicacionBodega
                                }

                                modoEdicion = !modoEdicion
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar Perfil",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Photo Avatar
                Box(contentAlignment = Alignment.BottomEnd) {
                    if (fotoUrl.isNotBlank()) {
                        CargarImagenProducto(
                            uriString = fotoUrl,
                            modifier = Modifier
                                .size(90.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape
                                )
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(90.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = usuario.username.take(2).uppercase(),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Permitir actualizar foto EXCLUSIVAMENTE para TI (blorex)
                    if (esTI) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(32.dp)
                                .clickable { galleryLauncher.launch("image/*") }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = "Cambiar Foto",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = nombreCompleto,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "@${usuario.username}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Role & Category Badges
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = usuario.rol,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = categoriaCargo,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Session Active Time Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Estado y Horario de Activación",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (usuario.horaInicioSesion.isBlank()) "Sesión Activa Ahora" else "Sesión activa: ${usuario.horaInicioSesion}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Mensaje de éxito si envió solicitud
                mensajeConfirmacionSolicitud?.let { msg ->
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = msg,
                            color = Color(0xFF2E7D32),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                errorValidacion?.let { error ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Profile Fields
                if (modoEdicion && esTI) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = nombreCompleto,
                            onValueChange = { nombreCompleto = it },
                            label = { Text("Nombre Completo") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = telefono,
                            onValueChange = { telefono = it },
                            label = { Text("Teléfono de Contacto") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = direccion,
                            onValueChange = { direccion = it },
                            label = { Text("Dirección") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = bodega,
                            onValueChange = { bodega = it },
                            label = { Text("Ubicación de Bodega") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                errorValidacion = ValidadorPerfil.validar(
                                    nombre = nombreCompleto,
                                    telefono = telefono,
                                    direccion = direccion,
                                    bodega = bodega
                                )

                                if (errorValidacion != null) {
                                    return@Button
                                }

                                val uActualizado = usuario.copy(
                                    nombreCompleto = nombreCompleto.trim(),
                                    telefono = telefono.trim(),
                                    direccion = direccion.trim(),
                                    ubicacionBodega = bodega.trim(),
                                    fotoPerfilUrl = fotoUrl,
                                    categoriaCargo = categoriaCargo
                                )

                                AuthRepository.guardarOActualizarUsuario(uActualizado)
                                modoEdicion = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Guardar Cambios de Perfil")
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilaPerfilInfo(
                            icon = Icons.Default.Email,
                            titulo = "Correo Electrónico",
                            valor = usuario.email
                        )
                        FilaPerfilInfo(
                            icon = Icons.Default.Phone,
                            titulo = "Teléfono",
                            valor = telefono
                        )
                        FilaPerfilInfo(
                            icon = Icons.Default.Home,
                            titulo = "Dirección",
                            valor = direccion
                        )
                        FilaPerfilInfo(
                            icon = Icons.Default.Business,
                            titulo = "Ubicación Bodega",
                            valor = bodega
                        )
                        FilaPerfilInfo(
                            icon = Icons.Default.Badge,
                            titulo = "Fecha de Registro",
                            valor = usuario.fechaRegistro
                        )

                        // Si no es TI, ofrecer el botón de solicitar cambios
                        if (!esTI) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { mostrarModalSolicitud = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Enviar Solicitud de Cambio a TI")
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal para registrar solicitudes de modificación de datos dirigidas a TI
    if (mostrarModalSolicitud) {
        var asuntoInput by remember { mutableStateOf("Solicitud de actualización de datos") }
        var detalleInput by remember { mutableStateOf("") }
        var errorSolicitud by remember { mutableStateOf<String?>(null) }
        var guardandoSolicitud by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                if (!guardandoSolicitud) {
                    mostrarModalSolicitud = false
                }
            },
            title = { Text("Solicitar Modificación de Datos a TI") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "La modificación de datos de trabajadores es gestionada por el departamento de TI. La solicitud quedará registrada en el sistema local para su revisión.",
                        fontSize = 12.sp
                    )

                    errorSolicitud?.let { error ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = asuntoInput,
                        onValueChange = { asuntoInput = it },
                        label = { Text("Asunto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = detalleInput,
                        onValueChange = { detalleInput = it },
                        label = { Text("Detalle de la modificación requerida") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !guardandoSolicitud,
                    onClick = {
                        errorSolicitud = ValidadorSolicitud.validar(
                            asunto = asuntoInput,
                            detalle = detalleInput
                        )

                        if (errorSolicitud != null) {
                            return@Button
                        }

                        val nuevaSol = SolicitudModificacion(
                            usernameEmpleado = usuario.username,
                            nombreEmpleado = usuario.nombreCompleto,
                            rolEmpleado = usuario.rol,
                            asunto = asuntoInput.trim(),
                            detalle = detalleInput.trim()
                        )

                        guardandoSolicitud = true

                        scope.launch {
                            try {
                                val guardada =
                                    SolicitudesRepository.crearSolicitud(nuevaSol)

                                if (guardada) {
                                    mostrarModalSolicitud = false
                                    mensajeConfirmacionSolicitud =
                                        "Solicitud registrada correctamente en el sistema local."
                                } else {
                                    errorSolicitud =
                                        "No se pudo guardar la solicitud. Inténtalo nuevamente."
                                }
                            } finally {
                                guardandoSolicitud = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (guardandoSolicitud) "Guardando..."
                        else "Enviar Solicitud"
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    enabled = !guardandoSolicitud,
                    onClick = { mostrarModalSolicitud = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun FilaPerfilInfo(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    titulo: String,
    valor: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = titulo,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
