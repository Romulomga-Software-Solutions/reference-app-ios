package com.romulomga.referenceapp.di

import android.content.Context
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.BuildConfig
import com.romulomga.referenceapp.core.coroutines.ApplicationScope
import com.romulomga.referenceapp.core.settings.AppSettings
import com.romulomga.referenceapp.core.settings.AppVersion
import com.romulomga.referenceapp.core.settings.DeviceAppSettings
import com.romulomga.referenceapp.feature.items.navigation.ItemLinks
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.romulomga.corekit.AppDispatchers
import io.github.romulomga.corekit.SystemZoneClock
import io.github.romulomga.corekit.analytics.AnalyticsSink
import io.github.romulomga.corekit.analytics.CollectionPolicy
import io.github.romulomga.corekit.firebase.FirebaseMonitoring
import io.github.romulomga.corekit.navigation.DeepLinkInbox
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * As raízes do app: o escopo do processo, o relógio, os ajustes, o analytics e os links de fora. O único lugar que lê o
 * `BuildConfig`.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Um relógio só no app, que lê o fuso do aparelho a cada uso. Nada lê a hora sem ele. */
    @Provides
    fun clock(): Clock = SystemZoneClock

    @Provides
    @Singleton
    fun dispatchers(): AppDispatchers = AppDispatchers()

    @Provides
    @Singleton
    fun settings(@ApplicationContext context: Context): AppSettings =
        DeviceAppSettings(context.getSharedPreferences("settings", Context.MODE_PRIVATE))

    /**
     * O analytics do CoreKit: Firebase Analytics + Crashlytics, com a escolha salva do usuário. Loja coleta; debug só
     * com o DebugView ligado (`adb shell setprop debug.firebase.analytics.app com.romulomga.referenceapp`). Sem o
     * `google-services.json`, o Firebase não inicia e o destino é o nulo: nada sai do aparelho.
     */
    @Provides
    @Singleton
    fun analytics(@ApplicationContext context: Context, settings: AppSettings): AnalyticsSink = FirebaseMonitoring.start(
        context = context,
        collect = CollectionPolicy.shouldCollect(
            isDebugBuild = BuildConfig.DEBUG,
            debugOptIn = FirebaseMonitoring.isDebugViewEnabled(context)
        ),
        userEnabled = settings.analyticsEnabled.value
    )

    @Provides
    fun version(): AppVersion = AppVersion(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)

    /**
     * Os links de fora (`referenceapp://item/…`): a `MainActivity` os entrega aqui, eles esperam até as abas existirem
     * (o banco pode estar abrindo) e a casca os abre uma vez. Um assunto novo com link acrescenta o seu parser.
     */
    @Provides
    @Singleton
    fun links(): DeepLinkInbox<NavKey> = DeepLinkInbox(ItemLinks::keyFor)
}
