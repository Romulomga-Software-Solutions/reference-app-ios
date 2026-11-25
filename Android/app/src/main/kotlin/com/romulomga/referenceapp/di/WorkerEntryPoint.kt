package com.romulomga.referenceapp.di

import com.romulomga.referenceapp.data.banks.BanksEngine
import com.romulomga.referenceapp.data.store.StoreLauncher
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.romulomga.corekit.AppDispatchers

/** O que o Worker do sync pega do grafo: o WorkManager cria o Worker pela classe, sem injeção. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerEntryPoint {
    fun launcher(): StoreLauncher

    fun banksEngine(): BanksEngine

    fun dispatchers(): AppDispatchers
}
