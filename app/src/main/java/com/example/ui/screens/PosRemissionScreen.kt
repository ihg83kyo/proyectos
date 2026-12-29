package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LineItem
import com.example.data.PaymentMethod
import com.example.data.calculateBreakdown
import com.example.ui.RemissionDraftState
import com.example.ui.components.AddPartButton
import com.example.ui.components.LineItemEditorDialog
import com.example.ui.components.LineItemRowCard
import com.example.ui.components.PitWallSectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryHeroStrip
import com.example.ui.components.TotalsBreakdownCard
import com.example.ui.theme.BorderLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.PitAmberContainer
import com.example.ui.theme.PitAmberOnContainer
import com.example.ui.theme.PitCrimson
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitEmeraldContainer
import com.example.ui.theme.PitEmeraldOnContainer
import com.example.ui.theme.PitWallNavy
import com.example.ui.theme.PitWallSlate
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.TextOnDarkMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PdfFormat
import com.example.util.PdfPrintHelper
import com.example.util.PrintableDocumentData
import com.example.util.formatMxn
import com.example.util.formatTimestamp

@Composable
fun PosRemissionScreen(
    workshopName: String,
    effectiveFolio: String,
    draft: RemissionDraftState,
    onUpdateDraft: ((RemissionDraftState) -> RemissionDraftState) -> Unit,
    onAddItem: (LineItem) -> Unit,
    onUpdateItem: (LineItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onCollectAndRegister: () -> Unit,
    onNewRemission: () -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<LineItem?>(null) }

    val breakdown = remember(draft.items, draft.includeIva) {
        calculateBreakdown(draft.items, draft.includeIva)
    }

    val cashReceived = draft.cashReceivedText.toDoubleOrNull() ?: 0.0
    val changeDue = if (draft.paymentMethod == PaymentMethod.EFECTIVO && cashReceived > breakdown.grandTotal) {
        cashReceived - breakdown.grandTotal
    } else 0.0
    val cashShort = if (draft.paymentMethod == PaymentMethod.EFECTIVO && cashReceived > 0 && cashReceived < breakdown.grandTotal) {
        breakdown.grandTotal - cashReceived
    } else 0.0

    val printableData = remember(workshopName, effectiveFolio, draft, breakdown) {
        PrintableDocumentData(
            workshopName = workshopName,
            docTitle = "REMISIÓN DE SERVICIO",
            folio = effectiveFolio,
            dateText = formatTimestamp(draft.paidAtMillis ?: System.currentTimeMillis()),
            customerName = draft.customerName.ifBlank { "Cliente Mostrador" },
            phone = draft.phone,
            vehicleSummary = draft.vehicleSummary,
            plates = draft.plates,
            items = draft.items,
            includeIva = draft.includeIva,
            paymentMethod = draft.paymentMethod.label,
            cashReceived = if (draft.paymentMethod == PaymentMethod.EFECTIVO) cashReceived else null,
            changeGiven = if (draft.paymentMethod == PaymentMethod.EFECTIVO) changeDue else null,
            paid = draft.paid,
            footerNote = if (draft.paid) "Comprobante pagado. ¡Gracias por su preferencia!" else "Vista previa de remisión."
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TelemetryHeroStrip(
                title = "Remisión y Cobro (POS)",
                subtitle = when {
                    draft.isReprintMode -> "Modo Reimpresión (Bloqueado)"
                    draft.paid -> "Folio cobrado y bloqueado"
                    draft.linkedOrderId != null -> "Vinculada a orden activa"
                    else -> "Lista para registrar cobro"
                },
                badgeLabel = "Folio Fijo",
                badgeValue = effectiveFolio,
                accentColor = if (draft.paid) PitEmerald else PitAmber
            )
        }

        // Paid Lock Banner
        if (draft.paid) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PitEmeraldContainer,
                    border = BorderStroke(1.dp, PitEmerald)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = PitEmeraldOnContainer)
                            Column {
                                Text(
                                    text = "Folio Ya Cobrado ($effectiveFolio)",
                                    fontWeight = FontWeight.Bold,
                                    color = PitEmeraldOnContainer,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Bloqueado contra doble cobro. Puedes reimprimir o iniciar nueva remisión.",
                                    color = PitEmeraldOnContainer,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Non-editable folio + customer/vehicle data
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Datos de Remisión", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        OutlinedButton(
                            onClick = onNewRemission,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("pos_new_remission_button")
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Nueva Remisión", fontSize = 12.sp)
                        }
                    }
                    OutlinedTextField(
                        value = effectiveFolio,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Folio (no editable)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.customerName,
                            onValueChange = { v -> onUpdateDraft { it.copy(customerName = v) } },
                            readOnly = draft.paid,
                            label = { Text("Cliente") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("pos_customer_input")
                        )
                        OutlinedTextField(
                            value = draft.plates,
                            onValueChange = { v -> onUpdateDraft { it.copy(plates = v.uppercase()) } },
                            readOnly = draft.paid,
                            label = { Text("Placas") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.vehicleSummary,
                            onValueChange = { v -> onUpdateDraft { it.copy(vehicleSummary = v) } },
                            readOnly = draft.paid,
                            label = { Text("Vehículo") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = draft.phone,
                            onValueChange = { v -> onUpdateDraft { it.copy(phone = v) } },
                            readOnly = draft.paid,
                            label = { Text("Teléfono") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
            }
        }

        // Line items editor
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Partidas (${draft.items.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        if (!draft.paid) {
                            AddPartButton(
                                onClick = { showAddDialog = true },
                                testTag = "pos_add_item_button"
                            )
                        }
                    }

                    if (draft.items.isEmpty()) {
                        Surface(
                            color = SurfaceSubtle,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Text(
                                text = "Agrega refacciones o mano de obra para generar el cobro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            )
                        }
                    } else {
                        draft.items.forEach { item ->
                            LineItemRowCard(
                                item = item,
                                readOnly = draft.paid,
                                onEdit = { editingItem = item },
                                onDelete = { onRemoveItem(item.id) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !draft.paid) {
                                onUpdateDraft { it.copy(includeIva = !it.includeIva) }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = draft.includeIva,
                            enabled = !draft.paid,
                            onCheckedChange = { checked -> onUpdateDraft { it.copy(includeIva = checked) } },
                            colors = CheckboxDefaults.colors(checkedColor = PitWallNavy)
                        )
                        Text("Incluir IVA (16%)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }

                    TotalsBreakdownCard(
                        subtotal = breakdown.subtotalBeforeDiscount,
                        discountTotal = breakdown.discountTotal,
                        ivaTotal = breakdown.ivaTotal,
                        includeIva = draft.includeIva,
                        grandTotal = breakdown.grandTotal
                    )
                }
            }
        }

        // Payment Method & Change Calculator
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Método de Pago", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            val selected = draft.paymentMethod == method
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !draft.paid) {
                                        onUpdateDraft { it.copy(paymentMethod = method) }
                                    }
                                    .testTag("pos_method_${method.name}"),
                                color = if (selected) PitWallNavy else SurfaceSubtle,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) PitAmber else BorderLight
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = method.label,
                                        color = if (selected) PitAmber else TextPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (draft.paymentMethod == PaymentMethod.CREDITO) {
                        Surface(
                            color = PitAmberContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PitAmber)
                        ) {
                            Text(
                                text = "Nota: El crédito se registra en Cuentas por Cobrar aparte y NO se suma al flujo real de caja.",
                                color = PitAmberOnContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Change calculator ONLY active for Efectivo
                    if (draft.paymentMethod == PaymentMethod.EFECTIVO) {
                        Surface(
                            color = SurfaceSubtle,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Calculadora de Cambio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                OutlinedTextField(
                                    value = draft.cashReceivedText,
                                    onValueChange = { v -> onUpdateDraft { it.copy(cashReceivedText = v) } },
                                    readOnly = draft.paid,
                                    label = { Text("Efectivo recibido (MXN)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pos_cash_received_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (cashShort > 0) "Falta por cubrir:" else "Cambio a entregar:",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (cashShort > 0) PitCrimson else TextPrimary
                                    )
                                    Text(
                                        text = formatMxn(if (cashShort > 0) cashShort else changeDue),
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = if (cashShort > 0) PitCrimson else PitEmeraldOnContainer
                                    )
                                }
                            }
                        }
                    }

                    // Main charge button with strict lock
                    Button(
                        onClick = onCollectAndRegister,
                        enabled = !draft.paid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitEmerald,
                            contentColor = PitWallNavy,
                            disabledContainerColor = SurfaceMuted,
                            disabledContentColor = TextSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("pos_collect_button")
                    ) {
                        Icon(
                            imageVector = if (draft.paid) Icons.Rounded.Lock else Icons.Rounded.PointOfSale,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (draft.paid) "Folio Ya Cobrado" else "Cobrar y Registrar",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // Printable Ticket Preview + Print / Share Actions
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vista Previa e Impresión", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        if (draft.paid) {
                            StatusPill(
                                label = "PAGADO",
                                containerColor = PitEmeraldContainer,
                                contentColor = PitEmeraldOnContainer
                            )
                        }
                    }

                    // Mini thermal preview
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = SurfaceSubtle,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(workshopName.uppercase(), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                            Text("REMISIÓN $effectiveFolio", fontFamily = MonoFontFamily, fontSize = 11.sp, color = TextSecondary)
                            Text(draft.customerName.ifBlank { "Cliente Mostrador" }, fontFamily = MonoFontFamily, fontSize = 11.sp, color = TextPrimary)
                            if (draft.vehicleSummary.isNotBlank() || draft.plates.isNotBlank()) {
                                Text("${draft.vehicleSummary} (${draft.plates.ifBlank { "S/P" }})", fontFamily = MonoFontFamily, fontSize = 10.sp, color = TextSecondary)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = BorderLight)
                            Text(
                                text = "TOTAL: ${formatMxn(breakdown.grandTotal)} · ${draft.paymentMethod.label}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = TextPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { PdfPrintHelper.printDocument(context, printableData, PdfFormat.TICKET_80MM) },
                            colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pos_print_ticket_button")
                        ) {
                            Icon(Icons.Rounded.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Ticket 80mm", fontSize = 12.sp, maxLines = 1)
                        }
                        Button(
                            onClick = { PdfPrintHelper.printDocument(context, printableData, PdfFormat.CARTA) },
                            colors = ButtonDefaults.buttonColors(containerColor = PitWallSlate),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pos_print_letter_button")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Hoja Carta", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { PdfPrintHelper.sharePdf(context, printableData, PdfFormat.TICKET_80MM) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("PDF 80mm", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { PdfPrintHelper.sharePdf(context, printableData, PdfFormat.CARTA) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("PDF Carta", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddDialog) {
        LineItemEditorDialog(
            initialItem = null,
            onDismiss = { showAddDialog = false },
            onConfirm = {
                onAddItem(it)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { target ->
        LineItemEditorDialog(
            initialItem = target,
            onDismiss = { editingItem = null },
            onConfirm = {
                onUpdateItem(it)
                editingItem = null
            }
        )
    }
}
