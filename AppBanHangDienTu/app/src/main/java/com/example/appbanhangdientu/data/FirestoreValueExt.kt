package com.example.appbanhangdientu.data

import com.google.firebase.firestore.DocumentSnapshot

internal fun parseLongSafe(raw: Any?): Long? {
    return when (raw) {
        is Number -> raw.toLong()
        is String -> raw.trim().toLongOrNull() ?: raw.trim().toDoubleOrNull()?.toLong()
        else -> null
    }
}

internal fun parseDoubleSafe(raw: Any?): Double? {
    return when (raw) {
        is Number -> raw.toDouble()
        is String -> raw.trim().toDoubleOrNull()
        else -> null
    }
}

internal fun parseBooleanSafe(raw: Any?): Boolean? {
    return when (raw) {
        is Boolean -> raw
        is String -> when (raw.trim().lowercase()) {
            "true" -> true
            "false" -> false
            else -> null
        }
        else -> null
    }
}

internal fun DocumentSnapshot.getLongSafe(field: String): Long? = parseLongSafe(get(field))

internal fun DocumentSnapshot.getDoubleSafe(field: String): Double? = parseDoubleSafe(get(field))

internal fun DocumentSnapshot.getBooleanSafe(field: String): Boolean? = parseBooleanSafe(get(field))

internal fun DocumentSnapshot.getStringSafe(field: String): String? {
    return when (val raw = get(field)) {
        is String -> raw
        is Number, is Boolean -> raw.toString()
        else -> null
    }
}

