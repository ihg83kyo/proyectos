package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CashMovementEntity
import com.example.data.PaymentMethod
import com.example.ui.CashSummary
import com.example.ui.components.EmptyTelemetryState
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
import com.example.ui.theme.PitCyan
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitEmeraldContainer
import com.example.ui.theme.PitEmeraldOnContainer
import com.example.ui.theme.PitViolet
import com.example.ui.theme.PitWallNavy
import com.example.ui.theme.PitWallSlate
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.TextOnDarkMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.formatMxn
import com.example.util.formatTimeOnly

@Composable
fun CashCloseScreen(
    summary: CashSummary,
    movements: List<CashMovementEntity>,
    onAddExpense: (String, PaymentMethod, Double) -> Unit,
    onDeleteExpense: (CashMovementEntity) -> Unit
) {
    var expenseDesc by remember { mutableStateOf("") }
    var expenseAmountText by remember { mutableStateOf("") }
    var expenseMethod by remember { mutableStateOf(PaymentMethod.EFECTIVO) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TelemetryHeroStrip(
                title = "Cierre de Caja",
                subtitle = "Flujo real (sin crédito por cobrar)",
                badgeLabel = "Balance Neto",
                badgeValue = formatMxn(summary.netRealBalance),
                accentColor = if (summary.netRealBalance >= 0) PitEmerald else PitCrimson
            )
        }

        // Balance Neto / Flujo Real Breakdown Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = PitWallNavy
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Balance Neto / Flujo Real",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextOnDarkMuted
                    )
                    Text(
                        text = formatMxn(summary.netRealBalance),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = if (summary.netRealBalance >= 0) PitEmerald else PitCrimson
                    )
                    HorizontalDivider(color = PitWallSlate)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NetMetricTile("Efectivo Neto", summary.netCash, PitEmerald, Modifier.weight(1f))
                        NetMetricTile("Tarjeta", summary.netCard, PitCyan, Modifier.weight(1f))
                        NetMetricTile("SPEI", summary.netSpei, PitViolet, Modifier.weight(1f))
                    }
                    Surface(
                        color = PitWallSlate,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PitAmber.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Crédito por Cobrar (aparte)",
                                color = PitAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatMxn(summary.creditReceivable),
                                color = TextOnDark,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Entradas vs Salidas by Method
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Entradas vs Salidas", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    MethodFlowRow("Efectivo", summary.cashIn, summary.cashOut)
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.5f))
                    MethodFlowRow("Tarjeta", summary.cardIn, summary.cardOut)
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.5f))
                    MethodFlowRow("SPEI", summary.speiIn, summary.speiOut)
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("TOTAL REAL", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("+${formatMxn(summary.totalRealIn)}", fontFamily = MonoFontFamily, fontSize = 12.sp, color = PitEmeraldOnContainer, fontWeight = FontWeight.Bold)
                            Text("-${formatMxn(summary.totalOut)}", fontFamily = MonoFontFamily, fontSize = 12.sp, color = PitCrimson, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Register Workshop Expense
        item {
            PitWallSectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Registrar Salida / Gasto de Taller", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    OutlinedTextField(
                        value = expenseDesc,
                        onValueChange = { expenseDesc = it },
                        label = { Text("Descripción (ej. Refacción, herramienta, insumo)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_desc_input")
                    )
                    OutlinedTextField(
                        value = expenseAmountText,
                        onValueChange = { expenseAmountText = it },
                        label = { Text("Monto (MXN)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_amount_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.cashFlowMethods.forEach { method ->
                            val selected = expenseMethod == method
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { expenseMethod = method },
                                color = if (selected) PitWallNavy else SurfaceSubtle,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) PitAmber else BorderLight)
                            ) {
                                Text(
                                    text = method.label,
                                    color = if (selected) PitAmber else TextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val amount = expenseAmountText.toDoubleOrNull() ?: 0.0
                            if (expenseDesc.isNotBlank() && amount > 0.0) {
                                onAddExpense(expenseDesc, expenseMethod, amount)
                                expenseDesc = ""
                                expenseAmountText = ""
                            } else {
                                onAddExpense(expenseDesc, expenseMethod, amount)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PitCrimson),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("expense_save_button")
                    ) {
                        Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Registrar Salida", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Chronological Log
        item {
            Text(
                text = "Bitácora de Movimientos (${movements.size})",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        }

        if (movements.isEmpty()) {
            item {
                EmptyTelemetryState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Sin movimientos en el turno",
                    subtitle = "Los cobros de remisiones y gastos registrados aparecerán aquí cronológicamente."
                )
            }
        } else {
            items(movements, key = { it.id }) { m ->
                val isIngreso = m.type.equals("INGRESO", ignoreCase = true)
                PitWallSectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (isIngreso) PitEmeraldContainer else PitCrimsonContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isIngreso) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = if (isIngreso) PitEmeraldOnContainer else PitCrimson,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = m.concept,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatTimeOnly(m.timestamp),
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.sp,
                                        color = TextSecondary
                                    )
                                    StatusPill(
                                        label = m.type,
                                        containerColor = if (isIngreso) PitEmeraldContainer else PitCrimsonContainer,
                                        contentColor = if (isIngreso) PitEmeraldOnContainer else PitCrimson
                                    )
                                    StatusPill(
                                        label = m.paymentMethod,
                                        containerColor = if (m.paymentMethod == PaymentMethod.CREDITO.label) PitAmberContainer else SurfaceSubtle,
                                        contentColor = if (m.paymentMethod == PaymentMethod.CREDITO.label) PitAmberOnContainer else TextSecondary
                                    )
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (isIngreso) "+" else "-") + formatMxn(m.amount),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (isIngreso) PitEmeraldOnContainer else PitCrimson
                            )
                            if (m.linkedRemissionId == null) {
                                IconButton(onClick = { onDeleteExpense(m) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = PitCrimson,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun NetMetricTile(
    label: String,
    amount: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = PitWallSlate,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, color = accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = formatMxn(amount),
                color = TextOnDark,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MethodFlowRow(
    method: String,
    income: Double,
    expense: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(method, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("+${formatMxn(income)}", fontFamily = MonoFontFamily, fontSize = 12.sp, color = PitEmeraldOnContainer)
            Text("-${formatMxn(expense)}", fontFamily = MonoFontFamily, fontSize = 12.sp, color = PitCrimson)
        }
    }
}
