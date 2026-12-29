package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.LineItem
import com.example.data.LineItemJsonCodec
import com.example.data.PriceTier
import com.example.data.QuoteEntity
import com.example.data.calculateBreakdown
import com.example.ui.QuoteDraftState
import com.example.ui.components.AddPartButton
import com.example.ui.components.CompactActionChip
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyTelemetryState
import com.example.ui.components.FolioBadge
import com.example.ui.components.LineItemEditorDialog
import com.example.ui.components.LineItemRowCard
import com.example.ui.components.PitWallSearchBar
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
import com.example.ui.theme.PitCrimsonContainer
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitEmeraldContainer
import com.example.ui.theme.PitEmeraldOnContainer
import com.example.ui.theme.PitWallNavy
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PdfFormat
import com.example.util.PdfPrintHelper
import com.example.util.PrintableDocumentData
import com.example.util.formatMxn
import com.example.util.formatTimestamp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiQuoterScreen(
    workshopName: String,
    apiKey: String,
    effectiveFolio: String,
    draft: QuoteDraftState,
    savedQuotes: List<QuoteEntity>,
    onSaveApiKey: (String) -> Unit,
    onUpdateDraft: ((QuoteDraftState) -> QuoteDraftState) -> Unit,
    onAddItem: (LineItem) -> Unit,
    onUpdateItem: (LineItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onEstimateWithAi: () -> Unit,
    onSaveQuote: () -> Unit,
    onNewQuote: () -> Unit,
    onLoadQuote: (QuoteEntity) -> Unit,
    onDeleteQuote: (QuoteEntity) -> Unit,
    onSendToPos: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<LineItem?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var historySearch by remember { mutableStateOf("") }
    var deletingQuote by remember { mutableStateOf<QuoteEntity?>(null) }
    var pdfDialogData by remember { mutableStateOf<PrintableDocumentData?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val dictated = matches?.firstOrNull().orEmpty().trim()
            if (dictated.isNotEmpty()) {
                onUpdateDraft { d ->
                    val merged = if (d.faultDescription.isBlank()) dictated else "${d.faultDescription}. $dictated"
                    d.copy(faultDescription = merged)
                }
            }
        }
    }

    val launchVoice = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe la falla o servicio requerido...")
        }
        runCatching { speechLauncher.launch(intent) }
            .onFailure { onShowMessage("El reconocimiento de voz no está disponible en este dispositivo.") }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchVoice()
        else onShowMessage("Permiso de micrófono denegado. Puedes escribir la falla manualmente.")
    }

    val breakdown = remember(draft.items, draft.includeIva) {
        calculateBreakdown(draft.items, draft.includeIva)
    }

    val filteredHistory = remember(savedQuotes, historySearch) {
        val q = historySearch.trim().lowercase()
        if (q.isEmpty()) savedQuotes
        else savedQuotes.filter {
            it.folio.lowercase().contains(q) ||
                it.customerName.lowercase().contains(q) ||
                it.vehicleSummary.lowercase().contains(q) ||
                it.plates.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TelemetryHeroStrip(
                title = "Cotizador IA + Voz",
                subtitle = if (apiKey.isBlank()) "Modo local: Tabulador Blindado" else "Gemini 2.5 Flash activo",
                badgeLabel = "Folio Actual",
                badgeValue = effectiveFolio,
                accentColor = if (apiKey.isBlank()) PitAmber else PitEmerald
            )
        }

        // Top toolbar: API Key + New quote
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showApiKeyDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quoter_api_key_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (apiKey.isBlank()) PitAmber else PitEmerald)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = stringResource(R.string.cd_api_key_config),
                        tint = if (apiKey.isBlank()) PitAmberOnContainer else PitEmeraldOnContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (apiKey.isBlank()) "Configurar API Key" else "API Key Guardada",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onNewQuote,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("quoter_new_button")
                ) {
                    Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nueva", fontSize = 12.sp)
                }
            }
        }

        // Input & AI Generation Card
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Datos y Diagnóstico",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.customerName,
                            onValueChange = { v -> onUpdateDraft { it.copy(customerName = v) } },
                            label = { Text("Cliente") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = draft.plates,
                            onValueChange = { v -> onUpdateDraft { it.copy(plates = v.uppercase()) } },
                            label = { Text("Placas") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.vehicleSummary,
                            onValueChange = { v -> onUpdateDraft { it.copy(vehicleSummary = v) } },
                            label = { Text("Vehículo (marca, modelo, año, motor)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("quoter_vehicle_input")
                        )
                        OutlinedTextField(
                            value = draft.phone,
                            onValueChange = { v -> onUpdateDraft { it.copy(phone = v) } },
                            label = { Text("Teléfono") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    OutlinedTextField(
                        value = draft.faultDescription,
                        onValueChange = { v -> onUpdateDraft { it.copy(faultDescription = v) } },
                        label = { Text("Falla o servicio (escribe o dicta en es-MX)") },
                        minLines = 3,
                        maxLines = 5,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) launchVoice()
                                    else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                modifier = Modifier.testTag("quoter_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = stringResource(R.string.cd_voice_dictation),
                                    tint = PitAmber
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quoter_fault_input")
                    )

                    Text(
                        text = "Nivel de Precio / Colchón (solo refacciones, redondeo ↑\$10)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PriceTier.entries.forEach { tier ->
                            val selected = draft.priceTier == tier
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateDraft { it.copy(priceTier = tier) } }
                                    .testTag("price_tier_${tier.name}"),
                                color = if (selected) PitWallNavy else SurfaceSubtle,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) PitAmber else BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = tier.label,
                                        color = if (selected) TextOnDark else TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    StatusPill(
                                        label = tier.badgeText,
                                        containerColor = if (selected) PitAmber else SurfaceMuted,
                                        contentColor = if (selected) PitWallNavy else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onEstimateWithAi,
                        enabled = !draft.isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitAmber,
                            contentColor = PitWallNavy
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quoter_estimate_button")
                    ) {
                        if (draft.isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = PitWallNavy
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Calculando desglose...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (apiKey.isBlank()) "Estimar con Tabulador Blindado" else "Estimar con Gemini IA",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    draft.statusNotice?.let { notice ->
                        Surface(
                            color = PitEmeraldContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PitEmerald.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = notice,
                                color = PitEmeraldOnContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Editable Breakdown Card
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Desglose Editable",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Origen: ${draft.sourceLabel} · ${draft.items.size} partida(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        AddPartButton(
                            onClick = { showAddItemDialog = true },
                            testTag = "quoter_add_manual_item"
                        )
                    }

                    if (draft.items.isEmpty()) {
                        Surface(
                            color = SurfaceSubtle,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Text(
                                text = "Sin conceptos todavía. Presiona Estimar o agrega conceptos manuales.",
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
                                readOnly = false,
                                onEdit = { editingItem = item },
                                onDelete = { onRemoveItem(item.id) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateDraft { it.copy(includeIva = !it.includeIva) } },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = draft.includeIva,
                            onCheckedChange = { checked -> onUpdateDraft { it.copy(includeIva = checked) } },
                            colors = CheckboxDefaults.colors(checkedColor = PitWallNavy)
                        )
                        Text(
                            text = "Agregar IVA (16%)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }

                    TotalsBreakdownCard(
                        subtotal = breakdown.subtotalBeforeDiscount,
                        discountTotal = breakdown.discountTotal,
                        ivaTotal = breakdown.ivaTotal,
                        includeIva = draft.includeIva,
                        grandTotal = breakdown.grandTotal
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSaveQuote,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quoter_save_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar $effectiveFolio", maxLines = 1, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onSendToPos,
                            colors = ButtonDefaults.buttonColors(containerColor = PitEmerald, contentColor = PitWallNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quoter_send_pos_button")
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pasar a Cobro", fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Saved Quotes History
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Historial de Cotizaciones (${savedQuotes.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                PitWallSearchBar(
                    query = historySearch,
                    onQueryChange = { historySearch = it },
                    placeholder = "Buscar por folio, cliente, vehículo o placas...",
                    testTag = "quotes_history_search"
                )
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                EmptyTelemetryState(
                    icon = Icons.Rounded.PictureAsPdf,
                    title = "Sin cotizaciones guardadas",
                    subtitle = "Las cotizaciones que guardes aparecerán aquí con folio COT-XXX."
                )
            }
        } else {
            items(filteredHistory, key = { it.id }) { quote ->
                PitWallSectionCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FolioBadge(folio = quote.folio, accentColor = PitAmber)
                                StatusPill(
                                    label = quote.source,
                                    containerColor = SurfaceMuted,
                                    contentColor = PitWallNavy
                                )
                            }
                            Text(
                                text = formatMxn(quote.total),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = PitEmeraldOnContainer
                            )
                        }
                        Text(
                            text = "${quote.customerName.ifBlank { "Cliente Mostrador" }} · ${quote.vehicleSummary} (${quote.plates.ifBlank { "S/P" }})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatTimestamp(quote.createdAt),
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactActionChip(
                                label = "Cargar",
                                icon = Icons.Rounded.FolderOpen,
                                containerColor = PitAmberContainer,
                                contentColor = PitAmberOnContainer,
                                testTag = "quote_load_${quote.id}",
                                onClick = { onLoadQuote(quote) }
                            )
                            CompactActionChip(
                                label = "PDF / Imprimir",
                                icon = Icons.Rounded.Print,
                                containerColor = PitEmeraldContainer,
                                contentColor = PitEmeraldOnContainer,
                                testTag = "quote_pdf_${quote.id}",
                                onClick = {
                                    pdfDialogData = PrintableDocumentData(
                                        workshopName = workshopName,
                                        docTitle = "COTIZACIÓN DE SERVICIO",
                                        folio = quote.folio,
                                        dateText = formatTimestamp(quote.createdAt),
                                        customerName = quote.customerName,
                                        phone = quote.phone,
                                        vehicleSummary = quote.vehicleSummary,
                                        plates = quote.plates,
                                        items = LineItemJsonCodec.decode(quote.itemsJson),
                                        includeIva = quote.includeIva,
                                        footerNote = "Precios estimados sujetos a revisión final en taller."
                                    )
                                }
                            )
                            CompactActionChip(
                                label = "Eliminar",
                                icon = Icons.Rounded.DeleteOutline,
                                containerColor = PitCrimsonContainer,
                                contentColor = PitCrimson,
                                testTag = "quote_delete_${quote.id}",
                                onClick = { deletingQuote = quote }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showApiKeyDialog) {
        ApiKeyConfigDialog(
            currentKey = apiKey,
            onDismiss = { showApiKeyDialog = false },
            onSave = {
                onSaveApiKey(it)
                showApiKeyDialog = false
            }
        )
    }

    if (showAddItemDialog) {
        LineItemEditorDialog(
            initialItem = null,
            onDismiss = { showAddItemDialog = false },
            onConfirm = {
                onAddItem(it)
                showAddItemDialog = false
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

    deletingQuote?.let { target ->
        ConfirmDangerDialog(
            title = "Eliminar cotización ${target.folio}",
            message = "Esta acción eliminará la cotización guardada del historial.",
            confirmText = "Eliminar",
            onDismiss = { deletingQuote = null },
            onConfirm = {
                onDeleteQuote(target)
                deletingQuote = null
            }
        )
    }

    pdfDialogData?.let { data ->
        AlertDialog(
            onDismissRequest = { pdfDialogData = null },
            title = { Text("Exportar ${data.folio}", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Selecciona el formato para imprimir o compartir por WhatsApp:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = {
                            PdfPrintHelper.printDocument(context, data, PdfFormat.CARTA)
                            pdfDialogData = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Imprimir Tamaño Carta")
                    }
                    Button(
                        onClick = {
                            PdfPrintHelper.printDocument(context, data, PdfFormat.TICKET_80MM)
                            pdfDialogData = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Imprimir Ticket 80mm")
                    }
                    OutlinedButton(
                        onClick = {
                            PdfPrintHelper.sharePdf(context, data, PdfFormat.CARTA)
                            pdfDialogData = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir PDF (WhatsApp)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pdfDialogData = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun ApiKeyConfigDialog(
    currentKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var keyText by remember { mutableStateOf(currentKey) }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("API Key de Google Gemini", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Pega tu clave gratuita de Google AI Studio. Se guarda únicamente en este dispositivo (DataStore local). Si la dejas vacía, la app usa automáticamente el Tabulador Blindado local.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = keyText,
                    onValueChange = { keyText = it },
                    label = { Text("AIza...") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { visible = !visible }) {
                            Text(if (visible) "Ocultar" else "Ver", fontSize = 11.sp)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_dialog_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(keyText.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy),
                modifier = Modifier.testTag("api_key_save_button")
            ) {
                Text("Guardar Clave")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
