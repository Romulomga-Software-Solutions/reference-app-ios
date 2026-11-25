package com.romulomga.referenceapp.app

import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.feature.banks.navigation.BanksKey
import com.romulomga.referenceapp.feature.holidays.navigation.HolidaysKey
import com.romulomga.referenceapp.feature.items.navigation.ItemEditorKey
import com.romulomga.referenceapp.feature.items.navigation.ItemListKey
import com.romulomga.referenceapp.feature.settings.navigation.SettingsKey

/**
 * O nome fixo de cada tela, sem dado (o `routeName` do iOS), lido pelo analytics: a casca relata cada tela que aparece,
 * e nenhuma tela se relata. Chave nova de `navigation/` entra aqui (o `ScreenNamesTest` lê as chaves e confere).
 */
fun screenName(key: NavKey): String = when (key) {
    ItemListKey -> "items"
    is ItemEditorKey -> "item_editor"
    HolidaysKey -> "holidays"
    BanksKey -> "banks"
    SettingsKey -> "settings"
    else -> UNNAMED
}

const val UNNAMED = "unnamed"
