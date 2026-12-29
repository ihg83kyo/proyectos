package com.example.service

import com.example.data.ItemType
import com.example.data.LineItem
import com.example.data.PriceTier
import com.example.util.roundUpToTen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class QuoteEstimateResult(
    val items: List<LineItem>,
    val sourceLabel: String, // "Gemini IA" or "Tabulador Blindado"
    val notice: String? = null
)

class GeminiQuoteService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun estimateQuote(
        apiKey: String,
        vehicleSummary: String,
        faultDescription: String,
        priceTier: PriceTier
    ): QuoteEstimateResult = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            return@withContext QuoteEstimateResult(
                items = buildLocalTabulador(vehicleSummary, faultDescription, priceTier),
                sourceLabel = "Tabulador Blindado",
                notice = "Sin API Key configurada. Se generó un estimado local con Tabulador Blindado (${priceTier.shortLabel})."
            )
        }

        val remoteResult = runCatching {
            callGeminiApi(trimmedKey, vehicleSummary, faultDescription, priceTier)
        }

        remoteResult.getOrElse { error ->
            QuoteEstimateResult(
                items = buildLocalTabulador(vehicleSummary, faultDescription, priceTier),
                sourceLabel = "Tabulador Blindado",
                notice = "No se pudo consultar Gemini (${error.message?.take(60) ?: "sin conexión"}). Se aplicó Tabulador Blindado local."
            )
        }
    }

    private fun callGeminiApi(
        apiKey: String,
        vehicleSummary: String,
        faultDescription: String,
        priceTier: PriceTier
    ): QuoteEstimateResult {
        val prompt = buildString {
            appendLine("Actúa como un Jefe de Taller Automotriz experto en costos reales en México (MXN, 2025-2026).")
            appendLine("Vehículo: ${vehicleSummary.ifBlank { "Vehículo genérico 4 cilindros" }}")
            appendLine("Falla / trabajo solicitado: $faultDescription")
            appendLine()
            appendLine("Instrucciones ESTRICTAS:")
            appendLine("1. Elabora un desglose exhaustivo y realista de precios actuales en México (gama media-alta/OEM confiable).")
            appendLine("2. Incluye SIEMPRE refacciones periféricas, consumibles y tornillería necesaria (empaques, retenes, silicón, anticongelante, aceites, limpiador de frenos, grapas/birlos si aplican).")
            appendLine("3. Separa claramente cada concepto con type exacto: \"Refacción\" o \"Mano de Obra\".")
            appendLine("4. No apliques IVA ni colchón porcentual extra (la app lo aplicará automáticamente a las refacciones).")
            appendLine("5. Devuelve EXCLUSIVAMENTE un objeto JSON válido con esta estructura:")
            appendLine("""{"items":[{"description":"...","type":"Refacción","quantity":1,"unitPrice":450}]}""")
        }

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.25)
                    put("responseMimeType", "application/json")
                }
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val root = JSONObject(rawBody)
            val candidates = root.getJSONArray("candidates")
            val text = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            val cleaned = text
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsedJson = JSONObject(cleaned)
            val itemsArray = parsedJson.getJSONArray("items")
            if (itemsArray.length() == 0) {
                error("Respuesta vacía")
            }

            val items = mutableListOf<LineItem>()
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.getJSONObject(i)
                val desc = obj.optString("description").trim()
                if (desc.isBlank()) continue
                val type = ItemType.fromLabel(obj.optString("type", ItemType.REFACCION.label))
                val qty = obj.optDouble("quantity", 1.0).coerceAtLeast(0.5)
                val basePrice = obj.optDouble("unitPrice", 0.0).coerceAtLeast(0.0)
                // Apply price tier multiplier ONLY to parts and round UP to multiples of $10
                val finalUnitPrice = if (type == ItemType.REFACCION) {
                    roundUpToTen(basePrice * priceTier.multiplier)
                } else {
                    basePrice
                }
                items.add(
                    LineItem(
                        description = desc,
                        type = type,
                        quantity = qty,
                        unitPrice = finalUnitPrice,
                        discountPercent = 0.0
                    )
                )
            }

            if (items.isEmpty()) error("Sin partidas válidas")

            return QuoteEstimateResult(
                items = items,
                sourceLabel = "Gemini IA",
                notice = "Estimado generado con Gemini 2.5 Flash (${priceTier.shortLabel} aplicado a refacciones, redondeo ↑$10)."
            )
        }
    }

    /**
     * Local Smart Fallback ("Tabulador Blindado") detecting 4-cyl vs V6/V8 and job category.
     */
    fun buildLocalTabulador(
        vehicleSummary: String,
        faultDescription: String,
        priceTier: PriceTier
    ): List<LineItem> {
        val combined = "$vehicleSummary $faultDescription".lowercase()

        val isV6V8 = Regex("\\b(v6|v8|6\\s*cil|8\\s*cil|3\\.0|3\\.5|3\\.6|3\\.8|4\\.0|4\\.6|4\\.7|5\\.0|5\\.3|5\\.4|5\\.7|6\\.0|6\\.2|ram|silverado|cheyenne|f-150|f150|lobo|suburban|tahoe|expedition|mustang|camaro|explorer|durango)\\b")
            .containsMatchIn(combined)
        val engineFactor = if (isV6V8) 1.38 else 1.0
        val cylLabel = if (isV6V8) "V6/V8" else "4 Cil."

        fun part(desc: String, qty: Double, basePrice: Double): LineItem = LineItem(
            description = desc,
            type = ItemType.REFACCION,
            quantity = qty,
            unitPrice = roundUpToTen(basePrice * engineFactor * priceTier.multiplier)
        )

        fun labor(desc: String, basePrice: Double): LineItem = LineItem(
            description = desc,
            type = ItemType.MANO_DE_OBRA,
            quantity = 1.0,
            unitPrice = roundUpToTen(basePrice * if (isV6V8) 1.30 else 1.0)
        )

        val result = mutableListOf<LineItem>()

        if (Regex("distribuci[oó]n|banda|cadena|bomba de agua|tiempo|polea|tensor").containsMatchIn(combined)) {
            result += part("Kit de distribución completo (banda/cadena, tensores y poleas) [$cylLabel]", 1.0, 2450.0)
            result += part("Bomba de agua OEM con junta/empaque", 1.0, 1250.0)
            result += part("Anticongelante concentrado / vida extendida (garrafa 4L)", 2.0, 320.0)
            result += part("Banda de accesorios / alternador", 1.0, 480.0)
            result += part("Retén delantero de cigüeñal y silicón RTV alta temperatura", 1.0, 360.0)
            result += part("Tornillería, abrazaderas y limpiador desengrasante", 1.0, 240.0)
            result += labor("Mano de obra cambio de distribución y bomba de agua ($cylLabel)", 2800.0)
        }

        if (Regex("freno|balata|disco|pastilla|caliper|pedal|rechina|chirr").containsMatchIn(combined)) {
            result += part("Juego de balatas cerámicas delanteras", 1.0, 890.0)
            result += part("Juego de balatas traseras / zapatas", 1.0, 720.0)
            result += part("Discos de freno ventilados delanteros (par)", 1.0, 1680.0)
            result += part("Líquido de frenos DOT 4 (botella 500ml)", 1.0, 180.0)
            result += part("Limpiador de frenos en aerosol + grasa sintética para pernos", 1.0, 210.0)
            result += part("Kit de herrajes, seguros y ligas de mordaza", 1.0, 280.0)
            result += labor("Mano de obra servicio integral de frenos y purga", 1100.0)
        }

        if (Regex("afinaci[oó]n|buj[ií]a|filtro|inyector|aceite|cuerpo de aceleraci[oó]n|tiron|consumo").containsMatchIn(combined)) {
            val sparkCount = if (isV6V8) 6.0 else 4.0
            val oilLiters = if (isV6V8) 6.0 else 5.0
            result += part("Aceite sintético 5W-30 / marca premium (litro)", oilLiters, 210.0)
            result += part("Filtro de aceite de alta retención", 1.0, 190.0)
            result += part("Filtro de aire de motor", 1.0, 260.0)
            result += part("Filtro de gasolina / cabina", 1.0, 320.0)
            result += part("Bujías de iridio OEM", sparkCount, 185.0)
            result += part("Limpiador de cuerpo de aceleración, empaque y arandela de cárter", 1.0, 260.0)
            result += labor("Mano de obra afinación mayor y limpieza de inyectores ($cylLabel)", 1200.0)
        }

        if (Regex("suspensi[oó]n|amortiguador|rotula|rótula|bieleta|buje|horquilla|ruido|golpe|bache|alinea").containsMatchIn(combined)) {
            result += part("Amortiguadores delanteros de gas (par)", 1.0, 2300.0)
            result += part("Bases de amortiguador con balero (par)", 1.0, 880.0)
            result += part("Rótulas / terminales de dirección (par)", 1.0, 740.0)
            result += part("Tornillos estabilizadores / bieletas (par)", 1.0, 560.0)
            result += part("Kit de cubrepolvos, topes de rebote y tornillería", 1.0, 420.0)
            result += labor("Mano de obra reemplazo de suspensión y ajuste", 1900.0)
        }

        if (Regex("clutch|embrague|collarin|collarín|velocidad|patina").containsMatchIn(combined)) {
            result += part("Kit de clutch completo (disco, plato y collarín) [$cylLabel]", 1.0, 3200.0)
            result += part("Retén trasero de cigüeñal y aceite de transmisión", 1.0, 850.0)
            result += part("Rectificado de volante motriz y tornillería", 1.0, 680.0)
            result += labor("Mano de obra bajada de transmisión e instalación de clutch ($cylLabel)", 3100.0)
        }

        if (Regex("calienta|sobrecalienta|radiador|termostato|manguera|fuga|anticongelante").containsMatchIn(combined) &&
            result.isEmpty()
        ) {
            result += part("Termostato OEM con toma/empaque", 1.0, 780.0)
            result += part("Anticongelante vida extendida (garrafa 4L)", 2.0, 320.0)
            result += part("Mangueras principales y abrazaderas reforzadas", 1.0, 690.0)
            result += part("Sellador de juntas y prueba de presión", 1.0, 250.0)
            result += labor("Mano de obra diagnóstico térmico, cambio y purga", 1250.0)
        }

        if (result.isEmpty()) {
            // General inspection / diagnosis & maintenance fallback
            result += part("Consumibles, limpiador dieléctrico y abrazaderas/tornillería menor", 1.0, 260.0)
            result += part("Refacción principal estimada (ajustar según diagnóstico) [$cylLabel]", 1.0, 1200.0)
            result += part("Empaques, sellos y fluidos de reposición", 1.0, 420.0)
            result += labor("Diagnóstico electrónico con escáner y revisión multipuntos", 650.0)
            result += labor("Mano de obra correctiva estimada ($cylLabel)", 1200.0)
        }

        return result
    }
}
