package com.romulomga.referenceapp.data.network

import io.github.romulomga.corekit.sync.SyncedRecord
import java.io.IOException
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/**
 * A API pública que as telas de exemplo leem (sem conta, sem chave): feriados e bancos. Interface porque é a fronteira
 * de rede: o `HttpBrasilApi` no app, um dublê nos testes.
 */
interface BrasilApi {
    suspend fun holidays(year: Int): List<HolidayDto>

    suspend fun banks(): List<BankDto>
}

/** Um feriado como o servidor manda. */
@Serializable
data class HolidayDto(val date: String, val name: String, val type: String)

/** Um banco como o servidor manda. */
@Serializable
data class BankDto(val ispb: String = "", val code: Int? = null, val name: String = "", val fullName: String? = null) : SyncedRecord {
    override val entityId: String get() = ispb
}

/** O servidor respondeu, mas não com sucesso: um erro do lado dele, nunca "sem conexão". */
class ServerResponseException(val code: Int) : Exception("HTTP $code")

class HttpBrasilApi(private val client: OkHttpClient, private val baseUrl: HttpUrl = BASE_URL) : BrasilApi {
    override suspend fun holidays(year: Int): List<HolidayDto> = get("feriados/v1/$year")

    override suspend fun banks(): List<BankDto> = get("banks/v1")

    private suspend inline fun <reified T> get(path: String): T {
        val body = client.newCall(Request.Builder().url(baseUrl.resolve(path) ?: error("bad path $path")).build()).body()

        return JSON.decodeFromString(body)
    }

    companion object {
        val BASE_URL: HttpUrl = "https://brasilapi.com.br/api/".toHttpUrl()

        private val JSON = Json { ignoreUnknownKeys = true }
    }
}

/** A resposta como texto; sair da tela (a corrotina cancelada) cancela a chamada no ar. */
private suspend fun Call.body(): String = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }

    enqueue(
        object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                continuation.resumeWithException(e)
            }

            // A leitura do corpo também falha (a conexão caiu no meio): sem o `try`, a continuação nunca voltaria e a
            // busca ficaria pendurada, com o "Tentar de novo" esperando por ela.
            override fun onResponse(call: Call, response: Response) {
                val body = try {
                    response.use { if (it.isSuccessful) it.body.string() else throw ServerResponseException(it.code) }
                } catch (error: IOException) {
                    continuation.resumeWithException(error)
                    return
                } catch (error: ServerResponseException) {
                    continuation.resumeWithException(error)
                    return
                }

                continuation.resumeWith(Result.success(body))
            }
        }
    )
}
