package com.romulomga.referenceapp.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import io.github.romulomga.dskit.DSBrand
import io.github.romulomga.dskit.DSTheme
import io.github.romulomga.dskit.fromSeed

/** O tema do app: o do DSKit com a cor do app (o `Accent` do iOS, #3366CC, também o fundo do ícone). */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val brand = remember { DSBrand.fromSeed(AccentColor) }

    DSTheme(brand = brand, content = content)
}

/** A cor do app, a do fundo do ícone e da tela de abertura. */
val AccentColor: Color = Color(0xFF3366CC)
