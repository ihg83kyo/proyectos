package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OrderStatus
import com.example.data.ServiceOrderEntity
import com.example.ui.OrderDraftState
import com.example.ui.QUICK_SERVICES
import com.example.ui.components.CompactActionChip
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyTelemetryState
import com.example.ui.components.FolioBadge
import com.example.ui.components.PitWallSearchBar
import com.example.ui.components.PitWallSectionCard
import com.example.ui.components.TelemetryHeroStrip
import com.example.ui.theme.BorderLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.PitAmberContainer
import com.example.ui.theme.PitAmberOnContainer
import com.example.ui.theme.PitCrimson
import com.example.ui.theme.PitCrimsonContainer
import com.example.ui.theme.PitCyan
import com.example.ui.theme.PitCyanContainer
import com.example.ui.theme.PitCyanOnContainer
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitEmeraldContainer
import com.example.ui.theme.PitEmeraldOnContainer
import com.example.ui.theme.PitWallNavy
import com.example.ui.theme.PitWallSlate
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ServiceOrdersScreen(
    nextOrderFolio: String,
    draft: OrderDraftState,
    orders: List<ServiceOrderEntity>,
    onUpdateDraft: ((OrderDraftState) -> OrderDraftState) -> Unit,
    onResetDraft: () -> Unit,
    onSaveOrder: () -> Unit,
    onStatusChange: (Long, OrderStatus) -> Unit,
    onEditOrder: (ServiceOrderEntity) -> Unit,
    onDeleteOrder: (ServiceOrderEntity) -> Unit,
    onQuoteOrder: (ServiceOrderEntity) -> Unit,
    onRemissionOrder: (ServiceOrderEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingOrder by remember { mutableStateOf<ServiceOrderEntity?>(null) }
    var deletingOrder by remember { mutableStateOf<ServiceOrderEntity?>(null) }

    val filteredOrders = remember(orders, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) orders
        else orders.filter {
            it.plates.lowercase().contains(q) ||
                it.customerName.lowercase().contains(q) ||
                it.brand.lowercase().contains(q) ||
                it.model.lowercase().contains(q) ||
                it.folio.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TelemetryHeroStrip(
                title = "Recepción y Taller Activo",
                subtitle = "${orders.size} unidad(es) en bahía",
                badgeLabel = "Próximo Folio",
                badgeValue = nextOrderFolio,
                accentColor = PitAmber
            )
        }

        // 3-Step Wizard Card
        item {
            ReceptionStepperCard(
                draft = draft,
                onUpdateDraft = onUpdateDraft,
                onResetDraft = onResetDraft,
                onSaveOrder = onSaveOrder
            )
        }

        // Active Units Header + Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Unidades en Taller",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Surface(
                        color = PitWallNavy,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${filteredOrders.size}",
                            color = PitAmber,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                PitWallSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Buscar por placa, cliente, marca o modelo...",
                    testTag = "orders_search_input"
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                EmptyTelemetryState(
                    icon = Icons.Rounded.DirectionsCar,
                    title = if (orders.isEmpty()) "Sin unidades en taller" else "Sin coincidencias",
                    subtitle = if (orders.isEmpty()) {
                        "Completa la recepción en 3 pasos para ingresar tu primera orden."
                    } else {
                        "Prueba buscando otra placa, cliente o marca."
                    }
                )
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                ActiveOrderCard(
                    order = order,
                    onStatusChange = { onStatusChange(order.id, it) },
                    onEdit = { editingOrder = order },
                    onDelete = { deletingOrder = order },
                    onQuote = { onQuoteOrder(order) },
                    onRemission = { onRemissionOrder(order) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    editingOrder?.let { target ->
        EditOrderDialog(
            order = target,
            onDismiss = { editingOrder = null },
            onSave = { updated ->
                onEditOrder(updated)
                editingOrder = null
            }
        )
    }

    deletingOrder?.let { target ->
        ConfirmDangerDialog(
            title = "Retirar orden ${target.folio}",
            message = "Se eliminará esta orden de Unidades en Taller, pero el cliente y su vehículo (${target.plates}) se conservarán en la Base de Datos.",
            confirmText = "Eliminar / Posponer",
            onDismiss = { deletingOrder = null },
            onConfirm = {
                onDeleteOrder(target)
                deletingOrder = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceptionStepperCard(
    draft: OrderDraftState,
    onUpdateDraft: ((OrderDraftState) -> OrderDraftState) -> Unit,
    onResetDraft: () -> Unit,
    onSaveOrder: () -> Unit
) {
    val steps = listOf(
        Triple(0, "Cliente", Icons.Rounded.Person),
        Triple(1, "Vehículo", Icons.Rounded.DirectionsCar),
        Triple(2, "Servicio", Icons.Rounded.Build)
    )

    PitWallSectionCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Asistente de Recepción",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                TextButton(onClick = onResetDraft) {
                    Text("Limpiar", fontSize = 12.sp, color = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Step indicator pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                steps.forEach { (idx, label, icon) ->
                    val isSelected = draft.step == idx
                    val isDone = draft.step > idx
                    val bg = when {
                        isSelected -> PitWallNavy
                        isDone -> PitEmeraldContainer
                        else -> SurfaceSubtle
                    }
                    val fg = when {
                        isSelected -> PitAmber
                        isDone -> PitEmeraldOnContainer
                        else -> TextSecondary
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateDraft { it.copy(step = idx) } }
                            .testTag("order_step_$idx"),
                        color = bg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) PitAmber.copy(alpha = 0.6f) else BorderLight
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Rounded.Check else icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${idx + 1}. $label",
                                color = if (isSelected) TextOnDark else fg,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(targetState = draft.step, label = "order_step_content") { currentStep ->
                when (currentStep) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = draft.entryDate,
                                onValueChange = { v -> onUpdateDraft { it.copy(entryDate = v) } },
                                label = { Text("Fecha ingreso") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.phone,
                                onValueChange = { v -> onUpdateDraft { it.copy(phone = v) } },
                                label = { Text("Tel / WhatsApp") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("order_phone_input")
                            )
                        }
                        OutlinedTextField(
                            value = draft.customerName,
                            onValueChange = { v -> onUpdateDraft { it.copy(customerName = v) } },
                            label = { Text("Nombre del cliente *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_customer_input")
                        )
                        OutlinedTextField(
                            value = draft.company,
                            onValueChange = { v -> onUpdateDraft { it.copy(company = v) } },
                            label = { Text("Empresa / Flotilla (opcional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = draft.brand,
                                onValueChange = { v -> onUpdateDraft { it.copy(brand = v) } },
                                label = { Text("Marca *") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_brand_input")
                            )
                            OutlinedTextField(
                                value = draft.model,
                                onValueChange = { v -> onUpdateDraft { it.copy(model = v) } },
                                label = { Text("Modelo") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_model_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = draft.year,
                                onValueChange = { v -> onUpdateDraft { it.copy(year = v.take(4)) } },
                                label = { Text("Año") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.75f)
                            )
                            OutlinedTextField(
                                value = draft.plates,
                                onValueChange = { v -> onUpdateDraft { it.copy(plates = v.uppercase()) } },
                                label = { Text("Placas *") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("order_plates_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = draft.color,
                                onValueChange = { v -> onUpdateDraft { it.copy(color = v) } },
                                label = { Text("Color") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.mileage,
                                onValueChange = { v -> onUpdateDraft { it.copy(mileage = v) } },
                                label = { Text("Kilometraje") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = draft.vin,
                            onValueChange = { v ->
                                if (v.length <= 17) onUpdateDraft { it.copy(vin = v.uppercase()) }
                            },
                            label = { Text("VIN / Serie (${draft.vin.length}/17)") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draft.reportedIssue,
                            onValueChange = { v -> onUpdateDraft { it.copy(reportedIssue = v) } },
                            label = { Text("Falla reportada / notas") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_issue_input")
                        )
                        OutlinedTextField(
                            value = draft.mechanic,
                            onValueChange = { v -> onUpdateDraft { it.copy(mechanic = v) } },
                            label = { Text("Mecánico asignado") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Estado inicial",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OrderStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = draft.status == st,
                                    onClick = { onUpdateDraft { it.copy(status = st) } },
                                    label = { Text(st.label, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PitWallNavy,
                                        selectedLabelColor = PitAmber
                                    )
                                )
                            }
                        }

                        Text(
                            text = "Servicios rápidos",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            QUICK_SERVICES.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { service ->
                                        val checked = service in draft.quickServices
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onUpdateDraft { d ->
                                                        val updated = if (checked) d.quickServices - service else d.quickServices + service
                                                        d.copy(quickServices = updated)
                                                    }
                                                }
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { isChecked ->
                                                    onUpdateDraft { d ->
                                                        val updated = if (isChecked) d.quickServices + service else d.quickServices - service
                                                        d.copy(quickServices = updated)
                                                    }
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = PitEmerald)
                                            )
                                            Text(
                                                text = service,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (draft.step > 0) {
                    OutlinedButton(
                        onClick = { onUpdateDraft { it.copy(step = (it.step - 1).coerceAtLeast(0)) } },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("order_prev_step_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Anterior")
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                if (draft.step < 2) {
                    Button(
                        onClick = { onUpdateDraft { it.copy(step = (it.step + 1).coerceAtMost(2)) } },
                        colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("order_next_step_button")
                    ) {
                        Text("Siguiente")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Button(
                        onClick = onSaveOrder,
                        colors = ButtonDefaults.buttonColors(containerColor = PitEmerald, contentColor = PitWallNavy),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("order_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar Orden", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveOrderCard(
    order: ServiceOrderEntity,
    onStatusChange: (OrderStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuote: () -> Unit,
    onRemission: () -> Unit
) {
    val currentStatus = OrderStatus.fromLabel(order.status)
    val vehicleText = listOf(order.brand, order.model, order.year).filter { it.isNotBlank() }.joinToString(" ")

    PitWallSectionCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolioBadge(folio = order.folio, accentColor = PitAmber)
                    Surface(
                        color = SurfaceMuted,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = order.plates,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = order.entryDate,
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = vehicleText.ifBlank { "Vehículo registrado" },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = buildString {
                        append(order.customerName)
                        if (order.company.isNotBlank()) append(" · ${order.company}")
                        if (order.phone.isNotBlank()) append(" · ${order.phone}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (order.reportedIssue.isNotBlank()) {
                    Text(
                        text = order.reportedIssue,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (order.quickServicesCsv.isNotBlank() || order.mechanic.isNotBlank() || order.mileage.isNotBlank()) {
                    Text(
                        text = listOfNotNull(
                            order.quickServicesCsv.takeIf { it.isNotBlank() },
                            order.mechanic.takeIf { it.isNotBlank() }?.let { "Mec: $it" },
                            order.mileage.takeIf { it.isNotBlank() }?.let { "$it km" }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            // Quick status selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OrderStatus.entries.forEach { st ->
                    val selected = st == currentStatus
                    val (bg, fg) = when {
                        !selected -> SurfaceSubtle to TextSecondary
                        st == OrderStatus.EN_FILA -> PitAmberContainer to PitAmberOnContainer
                        st == OrderStatus.EN_PROCESO -> PitCyanContainer to PitCyanOnContainer
                        else -> PitEmeraldContainer to PitEmeraldOnContainer
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onStatusChange(st) },
                        color = bg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                !selected -> BorderLight
                                st == OrderStatus.EN_FILA -> PitAmber
                                st == OrderStatus.EN_PROCESO -> PitCyan
                                else -> PitEmerald
                            }
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (st == OrderStatus.LISTO) "Listo" else st.label,
                                color = fg,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactActionChip(
                    label = "Cotizar",
                    icon = Icons.Rounded.AutoAwesome,
                    containerColor = PitAmberContainer,
                    contentColor = PitAmberOnContainer,
                    testTag = "order_quote_${order.id}",
                    onClick = onQuote
                )
                CompactActionChip(
                    label = "Remisionar",
                    icon = Icons.Rounded.ReceiptLong,
                    containerColor = PitEmeraldContainer,
                    contentColor = PitEmeraldOnContainer,
                    testTag = "order_remission_${order.id}",
                    onClick = onRemission
                )
                CompactActionChip(
                    label = "Editar",
                    icon = Icons.Rounded.Edit,
                    containerColor = SurfaceMuted,
                    contentColor = PitWallNavy,
                    testTag = "order_edit_${order.id}",
                    onClick = onEdit
                )
                CompactActionChip(
                    label = "Posponer",
                    icon = Icons.Rounded.DeleteOutline,
                    containerColor = PitCrimsonContainer,
                    contentColor = PitCrimson,
                    testTag = "order_delete_${order.id}",
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun EditOrderDialog(
    order: ServiceOrderEntity,
    onDismiss: () -> Unit,
    onSave: (ServiceOrderEntity) -> Unit
) {
    var customerName by remember { mutableStateOf(order.customerName) }
    var phone by remember { mutableStateOf(order.phone) }
    var brand by remember { mutableStateOf(order.brand) }
    var model by remember { mutableStateOf(order.model) }
    var year by remember { mutableStateOf(order.year) }
    var plates by remember { mutableStateOf(order.plates) }
    var mileage by remember { mutableStateOf(order.mileage) }
    var reportedIssue by remember { mutableStateOf(order.reportedIssue) }
    var mechanic by remember { mutableStateOf(order.mechanic) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar ${order.folio}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Cliente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Marca") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Modelo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it.take(4) },
                        label = { Text("Año") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = plates,
                        onValueChange = { plates = it.uppercase() },
                        label = { Text("Placas") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mileage,
                        onValueChange = { mileage = it },
                        label = { Text("Kilometraje") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mechanic,
                        onValueChange = { mechanic = it },
                        label = { Text("Mecánico") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = reportedIssue,
                    onValueChange = { reportedIssue = it },
                    label = { Text("Falla reportada") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        order.copy(
                            customerName = customerName.trim(),
                            phone = phone.trim(),
                            brand = brand.trim(),
                            model = model.trim(),
                            year = year.trim(),
                            plates = plates.trim().uppercase(),
                            mileage = mileage.trim(),
                            reportedIssue = reportedIssue.trim(),
                            mechanic = mechanic.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy)
            ) {
                Text("Guardar Cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
