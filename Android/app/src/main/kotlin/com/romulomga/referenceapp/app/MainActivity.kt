package com.romulomga.referenceapp.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.core.locale.useAppLocale
import com.romulomga.referenceapp.data.store.StoreLauncher
import com.romulomga.referenceapp.designsystem.AppTheme
import com.romulomga.referenceapp.di.LaunchOptions
import dagger.hilt.android.AndroidEntryPoint
import io.github.romulomga.corekit.navigation.DeepLinkInbox
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var options: LaunchOptions

    @Inject lateinit var startup: AppStartup

    @Inject lateinit var launcher: StoreLauncher

    @Inject lateinit var links: DeepLinkInbox<NavKey>

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        useAppLocale()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        options.read(intent)
        startup.openStore()

        // Recriada (rotação, processo restaurado): o link da intent original já foi entregue.
        if (savedInstanceState == null) intent.dataString?.let(links::open)

        setContent {
            val launch by launcher.state.collectAsStateWithLifecycle()

            AppTheme {
                AppRoot(launch = launch, links = links)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)
        intent.dataString?.let(links::open)
    }
}
