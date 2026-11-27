package br.com.abadeus.spgb.data

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

data class CriarPedidoRequest(
    @SerializedName("lote_produto_id")
    val loteProdutoId: String,
    val quantidade: Int
)

data class AtualizarStatusRequest(
    val status: String,
    val observacao: String? = null
)

data class PedidoApi(
    val id: String,
    @SerializedName("evento_id")
    val eventoId: String?,
    val codigo: String,
    val status: String,
    @SerializedName("valor_total")
    val valorTotal: Double,
    @SerializedName("nome_comprador")
    val nomeComprador: String?,
    @SerializedName("telefone_comprador")
    val telefoneComprador: String?,
    val produto: String? = null,
    val quantidade: Int? = null,
    @SerializedName("preco_unitario")
    val precoUnitario: Double? = null,
    val subtotal: Double? = null
)

data class PedidosResponse(
    val total: Int,
    val pedidos: List<PedidoApi>
)

data class CriarPedidoResponse(
    val mensagem: String,
    val pedido: PedidoApi,
    val produto: String,
    val quantidade: Int,
    @SerializedName("preco_unitario")
    val precoUnitario: Double,
    val subtotal: Double
)

data class AtualizarStatusResponse(
    val mensagem: String,
    val pedido: PedidoApi
)

interface PedidosApi {
    @GET("pedidos")
    suspend fun listarPedidos(): Response<PedidosResponse>

    @GET("pedidos/admin")
    suspend fun listarTodosPedidos(): Response<PedidosResponse>

    @POST("pedidos")
    suspend fun criarPedido(
        @Body pedido: CriarPedidoRequest
    ): Response<CriarPedidoResponse>

    @PATCH("pedidos/{id}/status")
    suspend fun atualizarStatus(
        @Path("id") id: String,
        @Body dados: AtualizarStatusRequest
    ): Response<AtualizarStatusResponse>
}
