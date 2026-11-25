package com.romulomga.referenceapp.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import io.github.romulomga.dskit.DSEmptyState
import io.github.romulomga.dskit.DSIcons
import io.github.romulomga.dskit.DSTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            DSTheme {
                DSEmptyState(icon = DSIcons.Inbox, title = "Nenhum item", message = "Toque em + para criar o primeiro.")
            }
        }
    }
}
