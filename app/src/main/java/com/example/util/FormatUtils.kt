package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

private val mexicoLocale = Locale.Builder().setLanguage("es").setRegion("MX").build()

fun formatMxn(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(mexicoLocale)
    nf.maximumFractionDigits = 2
    nf.minimumFractionDigits = 2
    return nf.format(amount)
}

fun formatNumberClean(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}

fun roundUpToTen(amount: Double): Double {
    if (amount <= 0.0) return 0.0
    return ceil(amount / 10.0) * 10.0
}

fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", mexicoLocale).format(Date())

fun formatTimestamp(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", mexicoLocale).format(Date(millis))

fun formatTimeOnly(millis: Long): String =
    SimpleDateFormat("HH:mm", mexicoLocale).format(Date(millis))

fun formatDateShort(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy", mexicoLocale).format(Date(millis))
