package com.romulomga.referenceapp.support

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** Uma tela olhando: o `stateInScreen` só coleta com alguém inscrito. Cancele o `Job` para a tela sair. */
fun TestScope.collecting(flow: Flow<*>): Job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }

/** O escopo do processo nos testes: roda na hora, no relógio virtual, e acaba com o teste. */
fun TestScope.appScope(): CoroutineScope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
