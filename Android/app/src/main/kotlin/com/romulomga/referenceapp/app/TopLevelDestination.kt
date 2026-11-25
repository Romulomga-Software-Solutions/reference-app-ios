package com.romulomga.referenceapp.app

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.designsystem.AppIcons
import com.romulomga.referenceapp.feature.banks.navigation.BanksKey
import com.romulomga.referenceapp.feature.holidays.navigation.HolidaysKey
import com.romulomga.referenceapp.feature.items.navigation.ItemListKey
import com.romulomga.referenceapp.feature.settings.navigation.SettingsKey

/** As abas, na ordem da barra: a chave da raiz de cada uma, o rótulo e o ícone. */
enum class TopLevelDestination(val key: NavKey, @param:StringRes val label: Int, private val iconOf: () -> ImageVector) {
    ITEMS(ItemListKey, R.string.tab_items, { AppIcons.ItemsTab }),
    HOLIDAYS(HolidaysKey, R.string.tab_holidays, { AppIcons.HolidaysTab }),
    BANKS(BanksKey, R.string.tab_banks, { AppIcons.BanksTab }),
    SETTINGS(SettingsKey, R.string.tab_settings, { AppIcons.SettingsTab });

    val icon: ImageVector get() = iconOf()

    companion object {
        val keys: List<NavKey> = entries.map { it.key }

        fun of(key: NavKey): TopLevelDestination = entries.first { it.key == key }
    }
}
