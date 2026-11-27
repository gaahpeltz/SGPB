
package br.com.abadeus.spgb.data

import android.content.Context

class RetiradaRepository(context: Context) {

    private val api = ApiClient.criar(
        context.applicationContext
    ).create(RetiradaApi::class.java)

    suspend fun listarPendentes(): Result<List<RetiradaResponse>> {
        return try {
            val resposta = api.listarPendentes()

            if (resposta.isSuccessful) {
                val retiradas = resposta.body()?.retiradas ?: emptyList()
                Result.success(retiradas)
            } else {
                Result.failure(
                    Exception("Erro ao buscar retiradas: ${resposta.code()}")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun confirmarRetirada(id: String): Result<String> {
        return try {
            val resposta = api.confirmarRetirada(id)

            if (resposta.isSuccessful) {
                Result.success(
                    resposta.body()?.mensagem
                        ?: "Retirada confirmada com sucesso."
                )
            } else {
                Result.failure(
                    Exception("Erro ao confirmar retirada: ${resposta.code()}")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
