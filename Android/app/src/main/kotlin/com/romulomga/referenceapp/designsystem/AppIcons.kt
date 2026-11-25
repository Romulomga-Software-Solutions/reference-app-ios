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

    val Previous: ImageVector get() = DSIcons.ChevronLeft

    val HolidaysTab: ImageVector get() = DSIcons.CalendarToday

    val BanksTab: ImageVector get() = DSIcons.AccountBalance

    val SettingsTab: ImageVector get() = DSIcons.Settings

    val NoHolidays: ImageVector by lazy {
        icon(
            "NoHolidays",
            "M9.31,17l2.44,-2.44L14.19,17l1.06,-1.06 -2.44,-2.44 2.44,-2.44L14.19,10l-2.44,2.44L9.31,10l-1.06,1.06 2.44,2.44 " +
                "-2.44,2.44L9.31,17zM19,3h-1V1h-2v2H8V1H6v2H5c-1.11,0 -1.99,0.9 -1.99,2L3,19c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 " +
                "2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,19H5V8h14v11z"
        )
    }

    private fun icon(name: String, path: String): ImageVector = ImageVector.Builder(
        name = "AppIcons.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)).build()
}
