package com.romulomga.referenceapp.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.romulomga.referenceapp.data.store.StoreLauncher
import com.romulomga.referenceapp.designsystem.AppTheme
import com.romulomga.referenceapp.di.LaunchOptions
import dagger.hilt.android.AndroidEntryPoint
import io.github.romulomga.corekit.analytics.AnalyticsSink
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var options: LaunchOptions

    @Inject lateinit var startup: AppStartup

    @Inject lateinit var launcher: StoreLauncher

    @Inject lateinit var analytics: AnalyticsSink

    /** O deep link a abrir, guardado até as abas existirem (o banco pode estar abrindo). */
    private var link by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        options.read(intent)
        startup.openStore()

        // Recriada (rotação, processo restaurado): o link da intent original já foi seguido.
        if (savedInstanceState == null) link = intent?.dataString

        setContent {
            val launch by launcher.state.collectAsStateWithLifecycle()

            AppTheme {
                AppRoot(launch = launch, analytics = analytics, link = link, onLinkConsumed = { link = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)
        link = intent.dataString
    }
}
