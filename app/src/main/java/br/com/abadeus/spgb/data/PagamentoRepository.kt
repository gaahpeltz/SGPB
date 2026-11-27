package br.com.abadeus.spgb.data

import android.content.Context
import org.json.JSONObject

class PagamentoRepository(context: Context) {

    private val api = ApiClient.criar(context.applicationContext)
        .create(PagamentoApiService::class.java)

    suspend fun listarTodos(): List<PagamentoApi> {
        val resposta = api.listarTodos()
        if (!resposta.isSuccessful) {
            val corpo = resposta.errorBody()?.string()
            val mensagem = runCatching {
                JSONObject(corpo.orEmpty()).optString(
                    "mensagem",
                    "Não foi possível carregar os pagamentos."
                )
            }.getOrDefault("Não foi possível carregar os pagamentos.")
            throw Exception(mensagem)
        }
        return resposta.body()?.pagamentos ?: emptyList()
    }

    suspend fun atualizarStatus(id: String, status: String): String {
        require(id.isNotBlank()) { "Pagamento inválido." }
        require(status in setOf("APROVADO", "RECUSADO", "CANCELADO")) {
            "Status de pagamento inválido."
        }
        val resposta = api.atualizarStatus(id, AtualizarPagamentoRequest(status))
        if (!resposta.isSuccessful) {
            val corpo = resposta.errorBody()?.string()
            val mensagem = runCatching {
                JSONObject(corpo.orEmpty()).optString(
                    "mensagem",
                    "Não foi possível atualizar o pagamento."
                )
            }.getOrDefault("Não foi possível atualizar o pagamento.")
            throw Exception(mensagem)
        }
        return resposta.body()?.mensagem ?: "Pagamento atualizado com sucesso."
    }

    suspend fun cadastrar(pedidoId: String, metodo: String): PagamentoApi {
        require(pedidoId.isNotBlank()) { "Pedido inválido para pagamento." }
        require(metodo in setOf("PIX", "DINHEIRO", "CARTAO", "OUTRO")) {
            "Forma de pagamento inválida."
        }

        val resposta = api.cadastrar(CriarPagamentoRequest(pedidoId, metodo))
        if (!resposta.isSuccessful) {
            val corpo = resposta.errorBody()?.string()
            val mensagem = runCatching {
                JSONObject(corpo.orEmpty()).optString(
                    "mensagem",
                    "Não foi possível registrar o pagamento."
                )
            }.getOrDefault("Não foi possível registrar o pagamento.")
            throw Exception(mensagem)
        }

        return resposta.body()?.pagamento
            ?: throw Exception("A API não retornou os dados do pagamento.")
    }
}
