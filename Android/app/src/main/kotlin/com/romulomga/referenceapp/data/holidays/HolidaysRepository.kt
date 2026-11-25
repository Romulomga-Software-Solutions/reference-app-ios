package com.romulomga.referenceapp.data.holidays

import com.romulomga.referenceapp.core.coroutines.ApplicationScope
import com.romulomga.referenceapp.data.network.BrasilApi
import com.romulomga.referenceapp.data.network.HolidayDto
import com.romulomga.referenceapp.data.network.ServerFailures
import com.romulomga.referenceapp.domain.holidays.Holiday
import com.romulomga.referenceapp.domain.server.ServerFailure
import io.github.romulomga.corekit.cache.KeyedResource
import io.github.romulomga.corekit.cache.Loadable
import io.github.romulomga.corekit.cache.SnapshotCache
import io.github.romulomga.corekit.cache.slice
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Os feriados lidos, por ano. */
data class HolidaysSnapshot(val years: Map<Int, Loadable<List<Holiday>, ServerFailure>> = emptyMap()) {
    fun year(year: Int): Loadable<List<Holiday>, ServerFailure> = years[year] ?: Loadable()
}

/**
 * Os feriados, lidos do servidor e guardados em memória por ano (o jeito online): o dado é do servidor e uma cópia
 * velha não vale nada. As regras (uma busca por ano, quantas telas pedirem; a busca sobrevive à tela; resposta velha
 * descartada) são do `KeyedResource` do CoreKit; este arquivo diz de onde o dado vem e como converte. Um por processo,
 * no conjunto do `SessionCaches` (`di/`).
 */
@Singleton
class HolidaysRepository @Inject constructor(private val api: BrasilApi, @ApplicationScope scope: CoroutineScope) :
    SnapshotCache<HolidaysSnapshot> {
    private val state = MutableStateFlow(HolidaysSnapshot())

    override val snapshot: StateFlow<HolidaysSnapshot> = state.asStateFlow()

    private val resource = KeyedResource(
        scope = scope,
        slice = state.slice(get = { it.years }, set = { snapshot, years -> snapshot.copy(years = years) }),
        mapError = ServerFailures::map
    ) { year: Int -> api.holidays(year).mapNotNull(HolidayDto::toHoliday).sortedBy { it.date } }

    /** A tela mostra [year]: buscado na primeira vez (ou depois de uma falha), nunca mais depois de carregado. */
    fun load(year: Int) = resource.load(year)

    /** Puxar para atualizar e "Tentar de novo"; a falha é para um aviso. */
    suspend fun refresh(year: Int): ServerFailure? = resource.refresh(year)

    override fun clear() = resource.clear()
}

/** Nulo para uma data que o app não lê: uma linha ruim nunca esconde as outras. */
internal fun HolidayDto.toHoliday(): Holiday? = try {
    Holiday(LocalDate.parse(date), name, if (type == "national") Holiday.Kind.NATIONAL else Holiday.Kind.OTHER)
} catch (_: DateTimeParseException) {
    null
}
