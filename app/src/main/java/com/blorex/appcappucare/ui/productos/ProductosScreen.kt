package com.blorex.appcappucare.ui.productos

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blorex.appcappucare.model.EstadoStock
import com.blorex.appcappucare.model.Producto
import com.blorex.appcappucare.repository.ProductosRepository
import com.blorex.appcappucare.ui.components.CargarImagenProducto
import com.blorex.appcappucare.utils.CompartirUtils
import com.blorex.appcappucare.viewmodel.ProductosViewModel
import java.io.File
import java.text.NumberFormat
import java.util.*
import com.blorex.appcappucare.utils.ImagenesLocalesUtils
import kotlinx.coroutines.launch
import com.blorex.appcappucare.repository.sync.SyncBackendRepository
import com.blorex.appcappucare.utils.ValidadorProducto

/**
 * Pantalla de Gestión de Productos / Inventario CRUD.
 *
 * Ofrece listado completo de insumos, generación automática de código por nombre,
 * captura de fotos con la cámara nativa mediante FileProvider, selección desde la Galería,
 * compartir por redes sociales y operaciones de edición y borrado.
 *
 * @param modifier Modificador composable de diseño.
 * @param vm ViewModel de gestión de inventario.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductosScreen(
    modifier: Modifier = Modifier, vm: ProductosViewModel = viewModel()
) {
    val productosList = vm.productos

    val estaSincronizando = SyncBackendRepository.estaSincronizando

    Scaffold(
        modifier = modifier, floatingActionButton = {
            if (!estaSincronizando) {
                FloatingActionButton(
                    onClick = { vm.abrirFormularioNuevo() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Default.Add, contentDescription = "Agregar Producto"
                    )
                }
            }
        }) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header & Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Inventario de Productos",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Total: ${productosList.size}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (estaSincronizando) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Sincronizando inventario. Espere un momento...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Search Bar
            OutlinedTextField(
                value = vm.busqueda,
                onValueChange = { vm.busqueda = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar por nombre o código...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Products List
            if (productosList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (vm.busqueda.isNotBlank()) "No se encontraron productos para \"${vm.busqueda}\""
                        else "No hay productos registrados",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = productosList, key = { it.codigo }) { producto ->
                        ProductoCard(
                            producto = producto,
                            onEditar = { vm.abrirFormularioEditar(producto) },
                            onEliminar = { vm.solicitarEliminacion(producto) },
                            accionesHabilitadas = !estaSincronizando
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    if (vm.mostrarDialogoFormulario && !estaSincronizando) {
        FormularioProductoDialog(
            productoEdicion = vm.productoEnEdicion,
            mensajeError = vm.mensajeError,
            onDismiss = { vm.cerrarFormulario() },
            onGuardar = { codigo, nombre, descripcion, valor, cantidad, unidad, min, imagenes ->
                val prod = Producto(
                    codigo = codigo,
                    nombre = nombre,
                    descripcion = descripcion,
                    valor = valor,
                    cantidadDisponible = cantidad,
                    unidadMedida = unidad,
                    nivelMinimo = min,
                    estadoStock = ProductosRepository.calcularEstadoStock(cantidad, min),
                    imagenes = imagenes
                )
                val guardado = if (vm.productoEnEdicion != null) {
                    ProductosRepository.actualizarProducto(prod)
                } else {
                    ProductosRepository.agregarProducto(prod)
                }

                if (guardado) {
                    vm.cerrarFormulario()
                }

                guardado
            })
    }

    if (vm.mostrarDialogoEliminar && !estaSincronizando) {
        vm.productoAEliminar?.let { prod ->
            AlertDialog(
                onDismissRequest = { vm.cancelarEliminacion() },
                title = { Text("Eliminar Producto") },
                text = { Text("¿Deseas eliminar permanentemente el producto '${prod.nombre}' (${prod.codigo})?") },
                confirmButton = {
                    Button(
                        onClick = { vm.confirmarEliminacion() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { vm.cancelarEliminacion() }) {
                        Text("Cancelar")
                    }
                })
        }
    }
}

/** Tarjeta individual de inventario con thumbnail de imagen y botón de compartir. */
@Composable
fun ProductoCard(
    producto: Producto,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    accionesHabilitadas: Boolean = true
) {
    val context = LocalContext.current
    val formatoMoneda = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = if (producto.valor % 1.0 == 0.0) 0 else 2
    }
    val primeraImagen = producto.imagenes.firstOrNull() ?: ""

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CargarImagenProducto(
                uriString = primeraImagen, modifier = Modifier
                    .size(52.dp)
                    .background(
                        MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = producto.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Código: ${producto.codigo}  |  Precio: ${formatoMoneda.format(producto.valor)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EstadoStockBadge(estado = producto.estadoStock)

                    Text(
                        text = "Stock: ${producto.cantidadDisponible} ${producto.unidadMedida} (Mín: ${producto.nivelMinimo})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Action Buttons (Share, Edit, Delete)
            Row {
                IconButton(onClick = { CompartirUtils.compartirProducto(context, producto) }) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Compartir Producto",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onEditar, enabled = accionesHabilitadas
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar Producto",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onEliminar, enabled = accionesHabilitadas
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar Producto",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/** Badge de estado de stock. */
@Composable
fun EstadoStockBadge(estado: EstadoStock) {
    val (bgColor, textColor, label) = when (estado) {
        EstadoStock.DISPONIBLE -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "Disponible")
        EstadoStock.STOCK_BAJO -> Triple(Color(0xFFFFF8E1), Color(0xFFF57F17), "Stock Bajo")
        EstadoStock.AGOTADO -> Triple(Color(0xFFFFEBEE), Color(0xFFC62828), "Agotado")
    }

    Box(
        modifier = Modifier
            .background(bgColor, shape = RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = label, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold
        )
    }
}

/** Formulario para agregar / editar producto con generación automática de código, captura de Cámara nativa y Galería. */
@Composable
fun FormularioProductoDialog(
    productoEdicion: Producto?,
    mensajeError: String?,
    onDismiss: () -> Unit,
    onGuardar: (codigo: String, nombre: String, descripcion: String, valor: Double, cantidad: Int, unidad: String, min: Int, imagenes: List<String>) -> Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nombre by remember { mutableStateOf(productoEdicion?.nombre ?: "") }
    var codigo by remember { mutableStateOf(productoEdicion?.codigo ?: "") }
    var descripcion by remember { mutableStateOf(productoEdicion?.descripcion ?: "") }
    var valorText by remember {
        mutableStateOf(
            productoEdicion?.valor?.toString() ?: "1500"
        )
    }
    var cantidadText by remember {
        mutableStateOf(
            productoEdicion?.cantidadDisponible?.toString() ?: "20"
        )
    }
    var unidadMedida by remember { mutableStateOf(productoEdicion?.unidadMedida ?: "un") }
    var nivelMinimoText by remember {
        mutableStateOf(
            productoEdicion?.nivelMinimo?.toString() ?: "10"
        )
    }
    var imagenesList by remember { mutableStateOf(productoEdicion?.imagenes ?: emptyList()) }

    var fotoTempUri by remember { mutableStateOf<Uri?>(null) }

    val esEdicion = productoEdicion != null

    var errorValidacion by remember { mutableStateOf<String?>(null) }


    // Launcher para Galería de fotos del teléfono
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && imagenesList.size < 4) {
            scope.launch {
                val imagenLocal = ImagenesLocalesUtils.guardarImagenLocal(
                    context = context, uriString = uri.toString()
                )

                if (imagenLocal != null && imagenesList.size < 4) {
                    imagenesList = imagenesList + imagenLocal
                } else if (imagenLocal == null) {
                    android.widget.Toast.makeText(
                        context,
                        "No se pudo guardar la fotografía",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Launcher para Cámara Nativa mediante FileProvider
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exitoso ->
        if (exitoso && fotoTempUri != null && imagenesList.size < 4) {
            imagenesList = imagenesList + fotoTempUri.toString()
        }
    }

    fun ejecutarAperturaCamara() {
        try {
            val imagenesDir =
                File(context.filesDir, "imagenes_productos").apply { if (!exists()) mkdirs() }
            val tempFile =
                File.createTempFile("prod_${System.currentTimeMillis()}_", ".jpg", imagenesDir)
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", tempFile
            )
            fotoTempUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            // Manejo silencioso
        }
    }

    // Launcher de Permiso de Cámara
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            ejecutarAperturaCamara()
        }
    }

    fun solicitarCamara() {
        val permisoCamara = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permisoCamara == PackageManager.PERMISSION_GRANTED) {
            ejecutarAperturaCamara()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (esEdicion) "Editar Producto" else "Nuevo Producto") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val errorActual = errorValidacion ?: mensajeError

                if (errorActual != null) {
                    Text(
                        text = errorActual,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Nombre
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { newNombre ->
                        nombre = newNombre
                        if (!esEdicion) {
                            codigo = ProductosRepository.generarCodigoPredefinido(newNombre)
                        }
                    },
                    label = { Text("Nombre del Producto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Código
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it },
                    label = { Text("Código Predefinido (Auto)") },
                    enabled = !esEdicion,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Descripción
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción Detallada") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Valor / Precio ($)
                OutlinedTextField(
                    value = valorText,
                    onValueChange = { valorText = it },
                    label = { Text("Precio / Valor ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cantidadText,
                        onValueChange = { cantidadText = it },
                        label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = unidadMedida,
                        onValueChange = { unidadMedida = it },
                        label = { Text("Unidad (ej: un)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = nivelMinimoText,
                    onValueChange = { nivelMinimoText = it },
                    label = { Text("Nivel Mínimo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Opciones de Captura simples: Cámara y Galería
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fotos (${imagenesList.size}/4):",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (imagenesList.size < 4) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Botón Cámara simple
                            Button(
                                onClick = { solicitarCamara() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tomar Foto", fontSize = 10.sp)
                            }

                            // Botón Galería simple
                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Galería", fontSize = 10.sp)
                            }
                        }
                    }
                }

                // Thumbnails de fotos elegidas
                if (imagenesList.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(imagenesList) { index, imgUri ->
                            Box {
                                CargarImagenProducto(
                                    uriString = imgUri, modifier = Modifier
                                        .size(54.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                )
                                Surface(
                                    color = Color.Red,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clickable {
                                            val mutable = imagenesList.toMutableList()
                                            mutable.removeAt(index)
                                            imagenesList = mutable
                                        }) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Quitar",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {

                val codigoDuplicado = ProductosRepository
                    .getProductosFicticios()
                    .any {
                        it.codigo.equals(codigo.trim(), ignoreCase = true) &&
                                !it.codigo.equals(productoEdicion?.codigo, ignoreCase = true)
                    }

                errorValidacion = ValidadorProducto.validar(
                    codigo = codigo,
                    nombre = nombre,
                    valor = valorText,
                    cantidad = cantidadText,
                    unidadMedida = unidadMedida,
                    nivelMinimo = nivelMinimoText,
                    codigoDuplicado = codigoDuplicado
                )

                if (errorValidacion == null) {
                    val guardado = onGuardar(
                        codigo.trim(),
                        nombre.trim(),
                        descripcion.trim(),
                        valorText.trim().toDouble(),
                        cantidadText.trim().toInt(),
                        unidadMedida.trim(),
                        nivelMinimoText.trim().toInt(),
                        imagenesList
                    )

                    if (!guardado) {
                        errorValidacion =
                            "No se pudo guardar el producto. Revise los datos e intente nuevamente."
                    }
                }
            }) {
                Text(if (esEdicion) "Actualizar" else "Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        })
}
