package com.boardinghousefinder.app.ui

import java.util.Locale

fun peso(amount: Double?): String = if (amount == null) "-" else "₱" + String.format(Locale.US, "%,.0f", amount)

fun distance(meters: Int?): String = when {
    meters == null -> ""
    meters < 1000 -> "$meters m"
    else -> String.format(Locale.US, "%.1f km", meters / 1000.0)
}

/** "2026-11-20T01:45:11Z" -> "2026-11-20" */
fun dateOnly(iso: String?): String = iso?.take(10) ?: ""

fun roomTypeLabel(type: String): String = type.lowercase(Locale.US).replaceFirstChar { it.uppercase() }

fun statusLabel(status: String): String = status.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
