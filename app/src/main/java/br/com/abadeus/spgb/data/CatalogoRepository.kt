
package br.com.abadeus.spgb.data

import android.content.Context

class CatalogoRepository(context: Context) {

    private val api = ApiClient.criar(context.applicationContext)
        .create(CatalogoApi::class.java)

    // LISTAR EVENTOS
    suspend fun listarEventos(): List<EventoApi> {
        val resposta = api.listarEventos()

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Não foi possível carregar os eventos."
            )
        }

        return resposta.body()?.eventos ?: emptyList()
    }

    // CADASTRAR EVENTO
    suspend fun cadastrarEvento(evento: EventoCadastroRequest): EventoApi {
        val resposta = api.cadastrarEvento(evento)

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Não foi possível cadastrar o evento."
            )
        }

        return resposta.body()?.evento
            ?: throw Exception("Resposta inválida ao cadastrar evento.")
    }

    // EDITAR EVENTO
    suspend fun editarEvento(
        id: String,
        evento: EventoCadastroRequest
    ): EventoApi {
        val resposta = api.editarEvento(id, evento)

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Não foi possível editar o evento."
            )
        }

        return resposta.body()?.evento
            ?: throw Exception("Resposta inválida ao editar evento.")
    }

    // ALTERAR STATUS
    suspend fun atualizarStatusEvento(
        id: String,
        status: String
    ): EventoApi {
        val resposta = api.atualizarStatusEvento(
            id,
            EventoStatusRequest(status)
        )

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Não foi possível alterar o status do evento."
            )
        }

        return resposta.body()?.evento
            ?: throw Exception("Resposta inválida ao alterar status.")
    }

    // LISTAR LOTES
    suspend fun listarLotes(eventoId: String): List<LoteApi> {
        val resposta = api.listarLotes(eventoId)

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Não foi possível carregar os lotes."
            )
        }

        return resposta.body()?.lotes ?: emptyList()
    }

    // LISTAR PRODUTOS DO LOTE
    suspend fun listarProdutosDoLote(
        loteId: String
    ): List<ProdutoLoteApi> {
        val resposta = api.listarProdutosDoLote(loteId)

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Não foi possível carregar os produtos."
            )
        }

        return resposta.body()?.produtos ?: emptyList()
    }

    // CADASTRAR LOTE
    suspend fun cadastrarLote(lote: LoteCadastroRequest): LoteApi {
        val resposta = api.cadastrarLote(lote)
        if (!resposta.isSuccessful) {
            throw Exception(resposta.errorBody()?.string() ?: "Não foi possível cadastrar o lote.")
        }
        return resposta.body()?.lote
            ?: throw Exception("Resposta inválida ao cadastrar lote.")
    }

    // LISTAR PRODUTOS CADASTRADOS NO EVENTO
    suspend fun listarProdutosDoEvento(eventoId: String): List<ProdutoEventoApi> {
        val resposta = api.listarProdutosDoEvento(eventoId)
        if (!resposta.isSuccessful) {
            throw Exception(resposta.errorBody()?.string() ?: "Não foi possível carregar os produtos do evento.")
        }
        return resposta.body()?.produtos ?: emptyList()
    }

    // CADASTRAR PRODUTO NO EVENTO
    suspend fun cadastrarProduto(produto: ProdutoCadastroRequest): ProdutoEventoApi {
        val resposta = api.cadastrarProduto(produto)
        if (!resposta.isSuccessful) {
            throw Exception(resposta.errorBody()?.string() ?: "Não foi possível cadastrar o produto.")
        }
        return resposta.body()?.produto
            ?: throw Exception("Resposta inválida ao cadastrar produto.")
    }

    // ASSOCIAR PRODUTO AO LOTE COM PREÇO E ESTOQUE
    suspend fun associarProdutoAoLote(dados: LoteProdutoCadastroRequest) {
        val resposta = api.associarProdutoAoLote(dados)
        if (!resposta.isSuccessful) {
            throw Exception(resposta.errorBody()?.string() ?: "Não foi possível associar o produto ao lote.")
        }
    }

}
