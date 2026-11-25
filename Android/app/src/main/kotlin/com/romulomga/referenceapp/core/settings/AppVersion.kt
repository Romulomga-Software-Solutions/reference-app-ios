package com.romulomga.referenceapp.core.settings

/** A versão instalada, entregue pelo `di/` (só ele lê o `BuildConfig`). */
data class AppVersion(val name: String, val code: Int) {
    /** "1.0 (1)", como no iOS. */
    val text: String get() = "$name ($code)"
}
