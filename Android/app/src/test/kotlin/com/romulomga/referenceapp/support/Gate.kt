package com.romulomga.referenceapp.support

import kotlinx.coroutines.CompletableDeferred

/**
 * O portão de um dublê: com [hold], as chamadas param aqui até [release]. É como o teste de dois toques segura o pedido
 * no ar, nunca com um atraso (com atraso o teste passa sem trava numa máquina lenta).
 */
class Gate {
    private var held: CompletableDeferred<Unit>? = null

    /** Quantas chamadas estão paradas no portão. */
    var waitingCount: Int = 0
        private set

    fun hold() {
        held = CompletableDeferred()
    }

    fun release() {
        held?.complete(Unit)
        held = null
    }

    suspend fun pass() {
        val gate = held ?: return

        waitingCount += 1

        try {
            gate.await()
        } finally {
            waitingCount -= 1
        }
    }
}
