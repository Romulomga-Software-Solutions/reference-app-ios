package com.romulomga.referenceapp.domain.items

import java.time.Instant

/**
 * Um item como o negócio o conhece: o que o repositório entrega, o que as telas mostram e o que as regras usam. Não sabe
 * como é guardado (o `ItemRecord`, em `data/`).
 */
data class Item(val id: String, val title: String, val note: String, val createdAt: Instant)
