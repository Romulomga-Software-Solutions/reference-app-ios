package com.romulomga.referenceapp.core.coroutines

import javax.inject.Qualifier

/**
 * O escopo do processo, no main imediato: o trabalho que sobrevive à tela (a busca de um cache, uma rodada de sync).
 * Os blocos do CoreKit (`KeyedResource`, `SyncEngine`) são chamados do main e não têm trava, então rodam aqui.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
