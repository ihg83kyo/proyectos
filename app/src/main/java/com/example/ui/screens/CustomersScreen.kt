package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomerVehicleEntity
import com.example.ui.components.CompactActionChip
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyTelemetryState
import com.example.ui.components.PitWallSearchBar
import com.example.ui.components.PitWallSectionCard
import com.example.ui.components.TelemetryHeroStrip
import com.example.ui.theme.BorderLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.PitCrimson
import com.example.ui.theme.PitCrimsonContainer
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitEmeraldContainer
import com.example.ui.theme.PitEmeraldOnContainer
import com.example.ui.theme.PitWallNavy
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomersScreen(
    customers: List<CustomerVehicleEntity>,
    onUpdateCustomer: (CustomerVehicleEntity) -> Unit,
    onDeleteCustomer: (CustomerVehicleEntity) -> Unit,
    onQuickNewOrder: (CustomerVehicleEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<CustomerVehicleEntity?>(null) }
    var deletingCustomer by remember { mutableStateOf<CustomerVehicleEntity?>(null) }

    val filtered = remember(customers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter {
            it.customerName.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.plates.lowercase().contains(q) ||
                it.brand.lowercase().contains(q) ||
                it.model.lowercase().contains(q) ||
                it.company.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TelemetryHeroStrip(
                title = "Clientes y Autos",
                subtitle = "Sincronizado automáticamente por placas",
                badgeLabel = "Registros",
                badgeValue = "${customers.size}",
                accentColor = PitAmber
            )
        }

        item {
            PitWallSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Buscar por cliente, teléfono, placas, marca...",
                testTag = "customers_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyTelemetryState(
                    icon = Icons.Rounded.People,
                    title = if (customers.isEmpty()) "Base de datos vacía" else "Sin resultados",
                    subtitle = if (customers.isEmpty()) {
                        "Cada orden de servicio registra o actualiza automáticamente al cliente y su unidad."
                    } else {
                        "Intenta con otro término de búsqueda."
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { customer ->
                val vehicleTitle = listOf(customer.brand, customer.model, customer.year)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                PitWallSectionCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = PitWallNavy,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = customer.plates,
                                    color = PitAmber,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "Últ. visita: ${customer.lastVisitDate}",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = buildString {
                                    append(customer.customerName)
                                    if (customer.company.isNotBlank()) append(" (${customer.company})")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = vehicleTitle.ifBlank { "Vehículo" } +
                                    if (customer.color.isNotBlank()) " · ${customer.color}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = listOfNotNull(
                                    customer.phone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
                                    customer.lastMileage.takeIf { it.isNotBlank() }?.let { "Odóm: $it km" },
                                    customer.vin.takeIf { it.isNotBlank() }?.let { "VIN: $it" }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactActionChip(
                                label = "Nueva Orden Rápida",
                                icon = Icons.Rounded.AddCircleOutline,
                                containerColor = PitEmeraldContainer,
                                contentColor = PitEmeraldOnContainer,
                                testTag = "customer_quick_order_${customer.id}",
                                onClick = { onQuickNewOrder(customer) }
                            )
                            CompactActionChip(
                                label = "Editar",
                                icon = Icons.Rounded.Edit,
                                containerColor = SurfaceMuted,
                                contentColor = PitWallNavy,
                                testTag = "customer_edit_${customer.id}",
                                onClick = { editingCustomer = customer }
                            )
                            CompactActionChip(
                                label = "Eliminar",
                                icon = Icons.Rounded.DeleteOutline,
                                containerColor = PitCrimsonContainer,
                                contentColor = PitCrimson,
                                testTag = "customer_delete_${customer.id}",
                                onClick = { deletingCustomer = customer }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    editingCustomer?.let { target ->
        EditCustomerDialog(
            customer = target,
            onDismiss = { editingCustomer = null },
            onSave = {
                onUpdateCustomer(it)
                editingCustomer = null
            }
        )
    }

    deletingCustomer?.let { target ->
        ConfirmDangerDialog(
            title = "Eliminar ${target.plates}",
            message = "Se eliminará el registro de ${target.customerName} (${target.plates}) de la base de datos.",
            confirmText = "Eliminar",
            onDismiss = { deletingCustomer = null },
            onConfirm = {
                onDeleteCustomer(target)
                deletingCustomer = null
            }
        )
    }
}

@Composable
private fun EditCustomerDialog(
    customer: CustomerVehicleEntity,
    onDismiss: () -> Unit,
    onSave: (CustomerVehicleEntity) -> Unit
) {
    var name by remember { mutableStateOf(customer.customerName) }
    var company by remember { mutableStateOf(customer.company) }
    var phone by remember { mutableStateOf(customer.phone) }
    var brand by remember { mutableStateOf(customer.brand) }
    var model by remember { mutableStateOf(customer.model) }
    var year by remember { mutableStateOf(customer.year) }
    var plates by remember { mutableStateOf(customer.plates) }
    var mileage by remember { mutableStateOf(customer.lastMileage) }
    var vin by remember { mutableStateOf(customer.vin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar Cliente / Auto", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Cliente") }, singleLine = true)
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Empresa / Flotilla") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Marca") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = year, onValueChange = { year = it.take(4) }, label = { Text("Año") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(value = plates, onValueChange = { plates = it.uppercase() }, label = { Text("Placas") }, singleLine = true, modifier = Modifier.weight(1.3f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mileage, onValueChange = { mileage = it }, label = { Text("Kilometraje") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = vin, onValueChange = { if (it.length <= 17) vin = it.uppercase() }, label = { Text("VIN") }, singleLine = true, modifier = Modifier.weight(1.2f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        customer.copy(
                            customerName = name.trim(),
                            company = company.trim(),
                            phone = phone.trim(),
                            brand = brand.trim(),
                            model = model.trim(),
                            year = year.trim(),
                            plates = plates.trim().uppercase(),
                            lastMileage = mileage.trim(),
                            vin = vin.trim().uppercase()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
