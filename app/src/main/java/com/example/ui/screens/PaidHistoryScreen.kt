package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaymentMethod
import com.example.data.RemissionEntity
import com.example.ui.components.CompactActionChip
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyTelemetryState
import com.example.ui.components.FolioBadge
import com.example.ui.components.PitWallSearchBar
import com.example.ui.components.PitWallSectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryHeroStrip
import com.example.ui.theme.BorderLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.PitAmberContainer
import com.example.ui.theme.PitAmberOnContainer
import com.example.ui.theme.PitCrimson
import com.example.ui.theme.PitCrimsonContainer
import com.example.ui.theme.PitCyanContainer
import com.example.ui.theme.PitCyanOnContainer
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitEmeraldContainer
import com.example.ui.theme.PitEmeraldOnContainer
import com.example.ui.theme.PitVioletContainer
import com.example.ui.theme.PitVioletOnContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.formatMxn
import com.example.util.formatTimestamp

@Composable
fun PaidHistoryScreen(
    remissions: List<RemissionEntity>,
    onReprint: (RemissionEntity) -> Unit,
    onDeleteAndRevert: (RemissionEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var deletingRemission by remember { mutableStateOf<RemissionEntity?>(null) }

    val filtered = remember(remissions, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) remissions
        else remissions.filter {
            it.folio.lowercase().contains(q) ||
                it.customerName.lowercase().contains(q) ||
                it.vehicleSummary.lowercase().contains(q) ||
                it.plates.lowercase().contains(q)
        }
    }

    val totalVolume = remember(filtered) { filtered.sumOf { it.total } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TelemetryHeroStrip(
                title = "Remisiones Cobradas",
                subtitle = "${filtered.size} comprobante(s) registrados",
                badgeLabel = "Total Histórico",
                badgeValue = formatMxn(totalVolume),
                accentColor = PitEmerald
            )
        }

        item {
            PitWallSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Buscar por folio, cliente, vehículo o placas...",
                testTag = "history_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyTelemetryState(
                    icon = Icons.Rounded.History,
                    title = if (remissions.isEmpty()) "Sin remisiones cobradas" else "Sin coincidencias",
                    subtitle = if (remissions.isEmpty()) {
                        "Al cobrar una remisión en POS, quedará archivada aquí para reimpresión o auditoría."
                    } else {
                        "Prueba otro folio, cliente o placa."
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { rem ->
                val (badgeBg, badgeFg) = when (PaymentMethod.fromLabel(rem.paymentMethod)) {
                    PaymentMethod.EFECTIVO -> PitEmeraldContainer to PitEmeraldOnContainer
                    PaymentMethod.TARJETA -> PitCyanContainer to PitCyanOnContainer
                    PaymentMethod.SPEI -> PitVioletContainer to PitVioletOnContainer
                    PaymentMethod.CREDITO -> PitAmberContainer to PitAmberOnContainer
                }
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
                                FolioBadge(folio = rem.folio, accentColor = PitEmerald)
                                StatusPill(
                                    label = rem.paymentMethod,
                                    containerColor = badgeBg,
                                    contentColor = badgeFg
                                )
                            }
                            Text(
                                text = formatMxn(rem.total),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = TextPrimary
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = rem.customerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${rem.vehicleSummary.ifBlank { "Servicio general" }}" +
                                    if (rem.plates.isNotBlank()) " · ${rem.plates}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = formatTimestamp(rem.createdAt),
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompactActionChip(
                                label = "Ver / Reimprimir",
                                icon = Icons.Rounded.Print,
                                containerColor = PitAmberContainer,
                                contentColor = PitAmberOnContainer,
                                testTag = "history_reprint_${rem.id}",
                                onClick = { onReprint(rem) }
                            )
                            CompactActionChip(
                                label = "Borrar y Revertir",
                                icon = Icons.Rounded.DeleteOutline,
                                containerColor = PitCrimsonContainer,
                                contentColor = PitCrimson,
                                testTag = "history_delete_${rem.id}",
                                onClick = { deletingRemission = rem }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    deletingRemission?.let { target ->
        ConfirmDangerDialog(
            title = "Borrar ${target.folio}",
            message = "Se eliminará esta remisión cobrada (${formatMxn(target.total)}) y se REVERTIRÁ automáticamente su ingreso vinculado en Cierre de Caja para mantener las cuentas cuadradas.",
            confirmText = "Borrar y Revertir",
            onDismiss = { deletingRemission = null },
            onConfirm = {
                onDeleteAndRevert(target)
                deletingRemission = null
            }
        )
    }
}
