package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.security.MessageDigest

enum class LicenseStatusType {
    LOADING,
    TRIAL,
    ACTIVE,
    EXPIRED
}

data class LicenseState(
    val status: LicenseStatusType = LicenseStatusType.LOADING,
    val deviceCode: String = "",
    val remainingMillis: Long = 0L,
    val savedKey: String = ""
) {
    val isLocked: Boolean get() = status == LicenseStatusType.EXPIRED
    val isTrial: Boolean get() = status == LicenseStatusType.TRIAL
    val isActive: Boolean get() = status == LicenseStatusType.ACTIVE

    val remainingText: String
        get() {
            if (remainingMillis <= 0L) return "Prueba finalizada"
            val totalMinutes = (remainingMillis + 59_999L) / 60_000L
            val days = totalMinutes / (24L * 60L)
            val hours = (totalMinutes % (24L * 60L)) / 60L
            val minutes = totalMinutes % 60L
            return when {
                days >= 1L -> "${days}d ${hours}h restantes"
                hours >= 1L -> "${hours}h ${minutes}m restantes"
                else -> "${minutes}m restantes"
            }
        }
}

object LicenseManager {
    const val TRIAL_DURATION_MILLIS: Long = 3L * 24L * 60L * 60L * 1000L // 3 días exactos

    // Must match SECRET_SALT in generador_licencias_fc60836f.py
    private const val SECRET_SALT = "H-SERVIAUTOZ-PITWALL-2026-CLAVE-MAESTRA"

    @SuppressLint("HardwareIds")
    fun computeDeviceCode(context: Context, fallbackId: String): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().trim()

        val rawSeed = if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            "AID:$androidId"
        } else {
            "FB:$fallbackId"
        }
        val hex = sha256Hex(rawSeed)
        return "${hex.substring(0, 4)}-${hex.substring(4, 8)}-${hex.substring(8, 12)}"
    }

    /**
     * Exact Kotlin equivalent of `generar_llave(codigo_equipo)` in generador_licencias_fc60836f.py:
     *   codigo_limpio = codigo_equipo.strip().upper().replace("-", "")
     *   raw = f"{codigo_limpio}:{SECRET_SALT}".encode("utf-8")
     *   hash_hex = hashlib.sha256(raw).hexdigest().upper()
     *   return f"{hash_hex[:4]}-{hash_hex[4:8]}-{hash_hex[8:12]}-{hash_hex[12:16]}"
     */
    fun computeExpectedKey(deviceCode: String): String {
        val cleanCode = normalizeCode(deviceCode)
        val hex = sha256Hex("$cleanCode:$SECRET_SALT")
        return "${hex.substring(0, 4)}-${hex.substring(4, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}"
    }

    fun normalizeCode(value: String): String =
        value.trim().uppercase().replace("-", "").replace(" ", "")

    fun verifyKey(deviceCode: String, enteredKey: String): Boolean {
        val cleanCode = normalizeCode(deviceCode)
        val cleanInput = normalizeCode(enteredKey)
        if (cleanCode.isBlank() || cleanInput.length != 16) return false
        val expectedClean = normalizeCode(computeExpectedKey(deviceCode))
        return MessageDigest.isEqual(
            expectedClean.toByteArray(Charsets.UTF_8),
            cleanInput.toByteArray(Charsets.UTF_8)
        )
    }

    fun formatKeyDisplay(enteredKey: String): String {
        val clean = normalizeCode(enteredKey).take(16)
        return clean.chunked(4).joinToString("-")
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                append(String.format("%02X", b))
            }
        }
    }
}
