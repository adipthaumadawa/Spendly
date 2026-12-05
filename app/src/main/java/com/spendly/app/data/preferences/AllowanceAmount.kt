package com.spendly.app.data.preferences

internal fun allowanceAmount(raw: String): Long? {
    val parts = raw.trim().split('.')
    if (parts.size !in 1..2 || parts[0].isEmpty() ||
        parts.any { component -> component.any { it !in '0'..'9' } } ||
        (parts.size == 2 && parts[1].length !in 1..2)
    ) return null

    val whole = parts[0].toLongOrNull() ?: return null
    val fraction = parts.getOrNull(1)?.padEnd(2, '0')?.toLong() ?: 0
    if (whole > (Long.MAX_VALUE - fraction) / 100) return null
    return (whole * 100 + fraction).takeIf { it > 0 }
}

internal fun allowanceInput(minor: Long): String {
    val fraction = minor % 100
    return if (fraction == 0L) (minor / 100).toString()
    else "${minor / 100}.${fraction.toString().padStart(2, '0')}"
}
