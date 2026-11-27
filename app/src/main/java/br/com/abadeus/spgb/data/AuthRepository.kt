
package br.com.abadeus.spgb.data

import android.content.Context

class AuthRepository(context: Context) {

    private val tokenManager = TokenManager(context)

    private val authApi = ApiClient.criar(context)
        .create(AuthApi::class.java)

    // ==================================================
    // LOGIN
    // ==================================================

    suspend fun login(
        identificador: String,
        senha: String
    ): LoginResponse {

        val resposta = authApi.login(
            LoginRequest(
                identificador = identificador,
                senha = senha
            )
        )

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Erro ao realizar login."
            )
        }

        val resultado = resposta.body()
            ?: throw Exception("Resposta vazia do servidor.")

        tokenManager.salvarToken(resultado.token)

        tokenManager.salvarUsuario(
            id = resultado.usuario.id,
            nome = resultado.usuario.nome,
            email = resultado.usuario.email,
            perfil = resultado.usuario.perfil
        )

        return resultado
    }

    // ==================================================
    // CADASTRAR COMPRADOR
    // ==================================================

    suspend fun cadastrar(
        nome: String,
        email: String,
        login: String,
        senha: String
    ): CadastroResponse {

        val resposta = authApi.cadastrar(
            CadastroRequest(
                nome = nome,
                email = email,
                login = login,
                senha = senha
            )
        )

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Erro ao realizar cadastro."
            )
        }

        return resposta.body()
            ?: throw Exception("Resposta vazia do servidor.")
    }

    // ==================================================
    // SOLICITAR RECUPERAÇÃO DE SENHA
    // ==================================================

    suspend fun recuperarSenha(
        email: String
    ): MensagemResponse {

        val resposta = authApi.recuperarSenha(
            RecuperarSenhaRequest(email = email)
        )

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Erro ao solicitar recuperação de senha."
            )
        }

        return resposta.body()
            ?: throw Exception("Resposta vazia do servidor.")
    }

    // ==================================================
    // REDEFINIR SENHA
    // ==================================================

    suspend fun redefinirSenha(
        email: String,
        codigo: String,
        novaSenha: String
    ): MensagemResponse {

        val resposta = authApi.redefinirSenha(
            RedefinirSenhaRequest(
                email = email,
                codigo = codigo,
                novaSenha = novaSenha
            )
        )

        if (!resposta.isSuccessful) {
            throw Exception(
                resposta.errorBody()?.string()
                    ?: "Erro ao redefinir senha."
            )
        }

        return resposta.body()
            ?: throw Exception("Resposta vazia do servidor.")
    }
}
