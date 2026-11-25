package com.romulomga.referenceapp.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.romulomga.dskit.DSIcons

/**
 * Todo ícone que o app mostra, com nome pelo que significa, não pela aparência (o `Symbol` do iOS): a tela pede
 * `AppIcons.Add`, e trocar o ícone de "adicionar" é uma linha aqui. Os do DSKit primeiro; os que ele não tem são os
 * caminhos do Material Symbols, desenhados aqui.
 */
object AppIcons {
    val ItemsTab: ImageVector get() = DSIcons.Inbox

    val Add: ImageVector get() = DSIcons.Add

    val NoItems: ImageVector get() = DSIcons.Inbox

    val Close: ImageVector get() = DSIcons.Close

    val Delete: ImageVector get() = DSIcons.Delete

    val MissingItem: ImageVector get() = DSIcons.Warning

    val StoreUnavailable: ImageVector get() = DSIcons.Error

    val Retry: ImageVector get() = DSIcons.Refresh

    val Offline: ImageVector get() = DSIcons.CloudOff

    val Search: ImageVector get() = DSIcons.Search

    val Next: ImageVector get() = DSIcons.ChevronRight

    val Previous: ImageVector by lazy { icon("Previous", "M15.41,7.41L14,6l-6,6 6,6 1.41,-1.41L10.83,12z", autoMirror = true) }

    val HolidaysTab: ImageVector by lazy {
        icon(
            "HolidaysTab",
            "M20,3h-1V1h-2v2H7V1H5v2H4c-1.1,0 -2,0.9 -2,2v16c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM20,21H4V8h16v13z"
        )
    }

    val NoHolidays: ImageVector by lazy {
        icon(
            "NoHolidays",
            "M9.31,17l2.44,-2.44L14.19,17l1.06,-1.06 -2.44,-2.44 2.44,-2.44L14.19,10l-2.44,2.44L9.31,10l-1.06,1.06 2.44,2.44 " +
                "-2.44,2.44L9.31,17zM19,3h-1V1h-2v2H8V1H6v2H5c-1.11,0 -1.99,0.9 -1.99,2L3,19c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 " +
                "2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,19H5V8h14v11z"
        )
    }

    val BanksTab: ImageVector by lazy {
        icon("BanksTab", "M4,10v7h3v-7H4zM10,10v7h3v-7h-3zM2,22h19v-3H2v3zM16,10v7h3v-7h-3zM11.5,1L2,6v2h19V6l-9.5,-5z")
    }

    val SettingsTab: ImageVector by lazy {
        icon(
            "SettingsTab",
            "M19.14,12.94c0.04,-0.3 0.06,-0.61 0.06,-0.94c0,-0.32 -0.02,-0.64 -0.07,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 " +
                "0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4," +
                "2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 " +
                "7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84," +
                "11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 " +
                "0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24," +
                "0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92," +
                "-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61L19.14,12.94zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6," +
                "-3.6s3.6,1.62 3.6,3.6S13.98,15.6 12,15.6z"
        )
    }

    private fun icon(name: String, path: String, autoMirror: Boolean = false): ImageVector = ImageVector.Builder(
        name = "AppIcons.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)).build()
}
