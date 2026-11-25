package com.romulomga.referenceapp.di

import android.content.Context
import com.romulomga.referenceapp.core.coroutines.ApplicationScope
import com.romulomga.referenceapp.data.banks.BankDao
import com.romulomga.referenceapp.data.banks.BanksEngine
import com.romulomga.referenceapp.data.banks.BanksSync
import com.romulomga.referenceapp.data.holidays.HolidaysRepository
import com.romulomga.referenceapp.data.items.ItemDao
import com.romulomga.referenceapp.data.network.BrasilApi
import com.romulomga.referenceapp.data.network.HttpBrasilApi
import com.romulomga.referenceapp.data.network.ServerFailures
import com.romulomga.referenceapp.data.store.AppDatabase
import com.romulomga.referenceapp.data.store.StoreFiles
import com.romulomga.referenceapp.data.sync.SyncDao
import com.romulomga.referenceapp.data.sync.SyncOutbox
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.romulomga.corekit.cache.SessionCache
import io.github.romulomga.corekit.cache.SessionCaches
import io.github.romulomga.corekit.network.AndroidNetworkMonitor
import io.github.romulomga.corekit.network.ConnectivityInterceptor
import io.github.romulomga.corekit.network.NetworkMonitor
import io.github.romulomga.corekit.network.offlineWhen
import io.github.romulomga.corekit.sync.SyncEngine
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient

/** O banco, a rede e o que pende deles: os repositórios e o motor de sync. */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase = AppDatabase.open(context)

    @Provides
    fun items(database: AppDatabase): ItemDao = database.items()

    @Provides
    fun banks(database: AppDatabase): BankDao = database.banks()

    @Provides
    fun sync(database: AppDatabase): SyncDao = database.sync()

    @Provides
    fun storeFiles(@ApplicationContext context: Context): StoreFiles = StoreFiles(context.getDatabasePath(AppDatabase.NAME))

    /**
     * O `offline` (debug) troca a rede do aparelho por "sem rede": as buscas e o sync veem o mesmo. A flag é lida a cada
     * pergunta, porque o monitor nasce na injeção, antes de a `MainActivity` ler a intent.
     */
    @Provides
    @Singleton
    fun networkMonitor(@ApplicationContext context: Context, options: LaunchOptions): NetworkMonitor =
        AndroidNetworkMonitor(context).offlineWhen { options.offline }

    @Provides
    @Singleton
    fun httpClient(monitor: NetworkMonitor): OkHttpClient = OkHttpClient.Builder().addInterceptor(ConnectivityInterceptor(monitor)).build()

    @Provides
    @Singleton
    fun brasilApi(client: OkHttpClient): BrasilApi = HttpBrasilApi(client)

    @Provides
    @Singleton
    fun banksEngine(@ApplicationScope scope: CoroutineScope, subject: BanksSync, outbox: SyncOutbox): BanksEngine =
        SyncEngine(scope, subject, outbox, ServerFailures::map)

    /** Os caches em memória de uma sessão. Este app não tem conta; um com conta esvazia todos no fim da sessão. */
    @Provides
    @Singleton
    fun sessionCaches(caches: Set<@JvmSuppressWildcards SessionCache>): SessionCaches = SessionCaches(caches)
}

/** Todo cache de dado do servidor em memória entra no conjunto do [SessionCaches]. */
@Module
@InstallIn(SingletonComponent::class)
interface SessionCacheModule {
    @Binds
    @IntoSet
    fun holidays(repository: HolidaysRepository): SessionCache
}
