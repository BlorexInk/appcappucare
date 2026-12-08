package com.blorex.appcappucare.ui.openfda

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blorex.appcappucare.viewmodel.OpenFDAViewModel

@Composable
fun OpenFDADialog(
    onDismiss: () -> Unit,
    vm: OpenFDAViewModel = viewModel()
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Consulta de medicamentos")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "Información externa proporcionada por openFDA.",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = vm.busqueda,
                    onValueChange = vm::actualizarBusqueda,
                    label = { Text("Nombre del medicamento") },
                    placeholder = { Text("Ej: Paracetamol") },
                    singleLine = true,
                    enabled = !vm.cargando,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = vm::buscarMedicamento,
                    enabled = !vm.cargando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Consultar medicamento")
                }

                if (vm.cargando) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                vm.mensajeError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (vm.medicamentos.isNotEmpty()) {

                    Text(
                        text = "Resultados (${vm.medicamentos.size})",
                        style = MaterialTheme.typography.titleMedium
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        items(vm.medicamentos) { medicamento ->

                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = medicamento.nombreComercial
                                            ?.joinToString(", ")
                                            ?: "Sin nombre comercial",
                                        style = MaterialTheme.typography.titleSmall
                                    )

                                    Text(
                                        "Principio activo: " +
                                                (medicamento.nombreGenerico
                                                    ?.joinToString(", ")
                                                    ?: "No informado")
                                    )

                                    Text(
                                        "Fabricante: " +
                                                (medicamento.fabricante
                                                    ?.joinToString(", ")
                                                    ?: "No informado")
                                    )

                                    Text(
                                        "Tipo: " +
                                                (medicamento.tipoProducto
                                                    ?.joinToString(", ")
                                                    ?: "No informado")
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Fuente: openFDA (Estados Unidos). " +
                            "Información exclusivamente referencial. " +
                            "No utilizar para tomar decisiones médicas " +
                            "ni verificar autorizaciones sanitarias en Chile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = vm::limpiarBusqueda,
                enabled = !vm.cargando
            ) {
                Text("Limpiar")
            }
        }
    )
}
