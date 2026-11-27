
package br.com.abadeus.spgb.data

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.PATCH
import retrofit2.http.Path

data class EventoApi(
    val id: String,
    val nome: String,
    val descricao: String?,
    @SerializedName("data_evento") val dataEvento: String?,
    val local: String?,
    val endereco: String?,
    @SerializedName("imagem_url") val imagemUrl: String?,
    val status: String
)

data class EventosResponse(
    val total: Int,
    val eventos: List<EventoApi>
)

data class EventoCadastroRequest(
    val nome: String,
    val descricao: String?,
    @SerializedName("data_evento") val dataEvento: String,
    val local: String,
    val endereco: String?,
    @SerializedName("imagem_url") val imagemUrl: String?
)

data class EventoCadastroResponse(
    val mensagem: String,
    val evento: EventoApi
)

data class EventoStatusRequest(
    val status: String
)

data class LoteApi(
    val id: String,
    @SerializedName("evento_id") val eventoId: String,
    val nome: String,
    @SerializedName("data_inicio") val dataInicio: String?,
    @SerializedName("data_fim") val dataFim: String?,
    val ativo: Boolean
)

data class LotesResponse(
    val total: Int,
    val lotes: List<LoteApi>
)

data class ProdutoLoteApi(
    val id: String,
    @SerializedName("lote_id") val loteId: String,
    @SerializedName("produto_id") val produtoId: String,
    val produto: String,
    val descricao: String?,
    @SerializedName("imagem_url") val imagemUrl: String? = null,
    val preco: Double,
    @SerializedName("quantidade_total") val quantidadeTotal: Int,
    @SerializedName("quantidade_disponivel") val quantidadeDisponivel: Int
)

data class ProdutosLoteResponse(
    val total: Int,
    val produtos: List<ProdutoLoteApi>
)


data class LoteCadastroRequest(
    @SerializedName("evento_id") val eventoId: String,
    val nome: String,
    @SerializedName("data_inicio") val dataInicio: String,
    @SerializedName("data_fim") val dataFim: String
)

data class LoteCadastroResponse(
    val mensagem: String,
    val lote: LoteApi
)

data class ProdutoEventoApi(
    val id: String,
    @SerializedName("evento_id") val eventoId: String,
    val nome: String,
    val descricao: String?,
    val preco: Double,
    @SerializedName("imagem_url") val imagemUrl: String? = null
)

data class ProdutosEventoResponse(
    val total: Int,
    val produtos: List<ProdutoEventoApi>
)

data class ProdutoCadastroRequest(
    @SerializedName("evento_id") val eventoId: String,
    val nome: String,
    val descricao: String?,
    val preco: Double,
    val unidade: String = "UNIDADE",
    @SerializedName("imagem_url") val imagemUrl: String? = null
)

data class ProdutoCadastroResponse(
    val mensagem: String,
    val produto: ProdutoEventoApi
)

data class LoteProdutoCadastroRequest(
    @SerializedName("lote_id") val loteId: String,
    @SerializedName("produto_id") val produtoId: String,
    val preco: Double,
    @SerializedName("quantidade_total") val quantidadeTotal: Int
)

data class LoteProdutoCadastroResponse(
    val mensagem: String
)

interface CatalogoApi {

    @GET("eventos")
    suspend fun listarEventos(): Response<EventosResponse>

    @POST("eventos")
    suspend fun cadastrarEvento(
        @Body evento: EventoCadastroRequest
    ): Response<EventoCadastroResponse>

    @PUT("eventos/{id}")
    suspend fun editarEvento(
        @Path("id") id: String,
        @Body evento: EventoCadastroRequest
    ): Response<EventoCadastroResponse>

    @PATCH("eventos/{id}/status")
    suspend fun atualizarStatusEvento(
        @Path("id") id: String,
        @Body status: EventoStatusRequest
    ): Response<EventoCadastroResponse>

    @GET("lotes/evento/{eventoId}")
    suspend fun listarLotes(
        @Path("eventoId") eventoId: String
    ): Response<LotesResponse>

    @POST("lotes")
    suspend fun cadastrarLote(
        @Body lote: LoteCadastroRequest
    ): Response<LoteCadastroResponse>

    @GET("produtos/evento/{eventoId}")
    suspend fun listarProdutosDoEvento(
        @Path("eventoId") eventoId: String
    ): Response<ProdutosEventoResponse>

    @POST("produtos")
    suspend fun cadastrarProduto(
        @Body produto: ProdutoCadastroRequest
    ): Response<ProdutoCadastroResponse>

    @POST("lote-produtos")
    suspend fun associarProdutoAoLote(
        @Body dados: LoteProdutoCadastroRequest
    ): Response<LoteProdutoCadastroResponse>

    @GET("lote-produtos/lote/{loteId}")
    suspend fun listarProdutosDoLote(
        @Path("loteId") loteId: String
    ): Response<ProdutosLoteResponse>
}