package br.com.abadeus.spgb.data

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path

data class CriarPagamentoRequest(
    @SerializedName("pedido_id") val pedidoId: String,
    val metodo: String
)

data class PagamentoApi(
    val id: String,
    @SerializedName("pedido_id") val pedidoId: String,
    val metodo: String,
    val status: String,
    val valor: Double,
    @SerializedName("pedido_codigo") val pedidoCodigo: String? = null,
    @SerializedName("nome_comprador") val nomeComprador: String? = null,
    @SerializedName("telefone_comprador") val telefoneComprador: String? = null
)

data class PagamentosListaResponse(
    val total: Int,
    val pagamentos: List<PagamentoApi>
)

data class AtualizarPagamentoRequest(
    val status: String,
    @SerializedName("referencia_transacao") val referenciaTransacao: String? = null
)

data class AtualizarPagamentoResponse(
    val mensagem: String,
    val pagamento: PagamentoApi
)

data class CriarPagamentoResponse(
    val mensagem: String,
    val pagamento: PagamentoApi
)

interface PagamentoApiService {
    @GET("pagamentos")
    suspend fun listarTodos(): Response<PagamentosListaResponse>

    @PATCH("pagamentos/{id}/status")
    suspend fun atualizarStatus(
        @Path("id") id: String,
        @Body dados: AtualizarPagamentoRequest
    ): Response<AtualizarPagamentoResponse>

    @POST("pagamentos")
    suspend fun cadastrar(
        @Body dados: CriarPagamentoRequest
    ): Response<CriarPagamentoResponse>
}
