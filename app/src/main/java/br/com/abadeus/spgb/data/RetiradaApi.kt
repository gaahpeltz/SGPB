
package br.com.abadeus.spgb.data

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class RetiradaResponse(
    val id: String,
    val pedido_id: String,
    val codigo_retirada: String?,
    val codigo_pedido: String?,
    val nome_comprador: String?,
    val telefone_comprador: String?,
    val valor_total: Double?,
    val status: String
)

data class RetiradasListaResponse(
    val total: Int,
    val retiradas: List<RetiradaResponse>
)

data class ConfirmarRetiradaResponse(
    val mensagem: String?,
    val status: String?,
    val pedido_status: String?
)

interface RetiradaApi {

    @GET("retiradas/responsavel/pendentes")
    suspend fun listarPendentes(): Response<RetiradasListaResponse>

    @POST("retiradas/{id}/confirmar")
    suspend fun confirmarRetirada(
        @Path("id") id: String
    ): Response<ConfirmarRetiradaResponse>
}
