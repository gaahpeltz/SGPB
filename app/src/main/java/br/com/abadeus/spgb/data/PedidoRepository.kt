package br.com.abadeus.spgb.data

import android.content.Context
import org.json.JSONObject

class PedidoRepository(context: Context) {

    private val api = ApiClient.criar(
        context.applicationContext
    ).create(PedidosApi::class.java)

    suspend fun criarPedido(
        loteProdutoId: String,
        quantidade: Int
    ): CriarPedidoResponse {
        require(loteProdutoId.isNotBlank()) { "Produto inválido." }
        require(quantidade > 0) { "A quantidade deve ser maior que zero." }

        val resposta = api.criarPedido(
            CriarPedidoRequest(loteProdutoId, quantidade)
        )

        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }

        return resposta.body()
            ?: throw Exception("A API não retornou os dados do pedido.")
    }

    suspend fun listarPedidos(): List<PedidoApi> {
        val resposta = api.listarPedidos()
        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }
        return resposta.body()?.pedidos ?: emptyList()
    }

    suspend fun listarTodosPedidos(): List<PedidoApi> {
        val resposta = api.listarTodosPedidos()
        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }
        return resposta.body()?.pedidos ?: emptyList()
    }

    suspend fun atualizarStatus(
        id: String,
        status: String,
        observacao: String? = null
    ): AtualizarStatusResponse {
        require(id.isNotBlank()) { "Identificador do pedido inválido." }

        val resposta = api.atualizarStatus(
            id,
            AtualizarStatusRequest(status, observacao)
        )

        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }

        return resposta.body()
            ?: throw Exception("A API não retornou a atualização do pedido.")
    }

    private fun extrairMensagem(corpo: String?): String {
        if (corpo.isNullOrBlank()) {
            return "Não foi possível comunicar com o servidor."
        }
        return try {
            JSONObject(corpo).optString(
                "mensagem",
                "Ocorreu um erro ao processar o pedido."
            )
        } catch (_: Exception) {
            "Ocorreu um erro ao processar o pedido."
        }
    }
}
