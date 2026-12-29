package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class OrderStatus(val label: String) {
    EN_FILA("En fila"),
    EN_PROCESO("En proceso"),
    LISTO("Listo para entrega");

    companion object {
        fun fromLabel(value: String): OrderStatus =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: EN_FILA
    }
}

enum class PaymentMethod(val label: String) {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    SPEI("SPEI"),
    CREDITO("Crédito");

    companion object {
        fun fromLabel(value: String): PaymentMethod =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: EFECTIVO

        val cashFlowMethods: List<PaymentMethod> = listOf(EFECTIVO, TARJETA, SPEI)
    }
}

enum class ItemType(val label: String) {
    REFACCION("Refacción"),
    MANO_DE_OBRA("Mano de Obra");

    companion object {
        fun fromLabel(value: String): ItemType =
            if (value.contains("mano", ignoreCase = true) || value.contains("obra", ignoreCase = true)) {
                MANO_DE_OBRA
            } else {
                REFACCION
            }
    }
}

enum class PriceTier(
    val label: String,
    val shortLabel: String,
    val multiplier: Double,
    val badgeText: String
) {
    MEDIA("Media de Internet (1.0x)", "1.0x Media", 1.00, "Base"),
    SEGURO("Arriba de la Media (+20% Seguro)", "+20% Seguro", 1.20, "Sugerido"),
    AGENCIA("Gama Alta / Agencia (+35% Blindado)", "+35% Blindado", 1.35, "OEM");

    companion object {
        fun fromName(value: String): PriceTier =
            entries.firstOrNull { it.name == value || it.label == value } ?: SEGURO
    }
}

data class LineItem(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val type: ItemType = ItemType.REFACCION,
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val discountPercent: Double = 0.0
) {
    val grossSubtotal: Double get() = quantity * unitPrice
    val discountAmount: Double get() = grossSubtotal * (discountPercent.coerceIn(0.0, 100.0) / 100.0)
    val netSubtotal: Double get() = (grossSubtotal - discountAmount).coerceAtLeast(0.0)
}

object LineItemJsonCodec {
    fun encode(items: List<LineItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("description", item.description)
                put("type", item.type.label)
                put("quantity", item.quantity)
                put("unitPrice", item.unitPrice)
                put("discountPercent", item.discountPercent)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(json: String): List<LineItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                LineItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    description = obj.optString("description", ""),
                    type = ItemType.fromLabel(obj.optString("type", ItemType.REFACCION.label)),
                    quantity = obj.optDouble("quantity", 1.0),
                    unitPrice = obj.optDouble("unitPrice", 0.0),
                    discountPercent = obj.optDouble("discountPercent", 0.0)
                )
            }
        }.getOrDefault(emptyList())
    }
}

data class MoneyBreakdown(
    val subtotalBeforeDiscount: Double = 0.0,
    val discountTotal: Double = 0.0,
    val taxableBase: Double = 0.0,
    val ivaTotal: Double = 0.0,
    val grandTotal: Double = 0.0
)

fun calculateBreakdown(items: List<LineItem>, includeIva: Boolean): MoneyBreakdown {
    val gross = items.sumOf { it.grossSubtotal }
    val discount = items.sumOf { it.discountAmount }
    val base = (gross - discount).coerceAtLeast(0.0)
    val iva = if (includeIva) base * 0.16 else 0.0
    return MoneyBreakdown(
        subtotalBeforeDiscount = gross,
        discountTotal = discount,
        taxableBase = base,
        ivaTotal = iva,
        grandTotal = base + iva
    )
}

@Entity(
    tableName = "customers_vehicles",
    indices = [Index(value = ["plates"], unique = true)]
)
data class CustomerVehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerName: String,
    val phone: String,
    val company: String,
    val brand: String,
    val model: String,
    val year: String,
    val plates: String,
    val color: String,
    val lastMileage: String,
    val vin: String,
    val lastVisitDate: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "service_orders")
data class ServiceOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folio: String,
    val entryDate: String,
    val customerName: String,
    val phone: String,
    val company: String,
    val brand: String,
    val model: String,
    val year: String,
    val plates: String,
    val color: String,
    val mileage: String,
    val vin: String,
    val reportedIssue: String,
    val mechanic: String,
    val status: String,
    val quickServicesCsv: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folio: String,
    val customerName: String,
    val phone: String,
    val vehicleSummary: String,
    val plates: String,
    val faultDescription: String,
    val priceTier: String,
    val source: String,
    val includeIva: Boolean,
    val itemsJson: String,
    val subtotal: Double,
    val discountTotal: Double,
    val ivaTotal: Double,
    val total: Double,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "remissions")
data class RemissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folio: String,
    val linkedOrderId: Long?,
    val customerName: String,
    val phone: String,
    val vehicleSummary: String,
    val plates: String,
    val itemsJson: String,
    val includeIva: Boolean,
    val subtotal: Double,
    val discountTotal: Double,
    val ivaTotal: Double,
    val total: Double,
    val paymentMethod: String,
    val cashReceived: Double,
    val changeGiven: Double,
    val paid: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cash_movements")
data class CashMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String, // "INGRESO" or "GASTO"
    val concept: String,
    val folioRef: String?,
    val linkedRemissionId: Long?,
    val paymentMethod: String,
    val amount: Double
)
