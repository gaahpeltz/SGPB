
package br.com.abadeus.spgb.data

import android.content.Context
import org.json.JSONObject

class UsuarioRepository(context: Context) {

    private val api = ApiClient.criar(context.applicationContext)
        .create(UsuarioApi::class.java)

    // LISTAR PERFIS
    suspend fun listarPerfis(): List<PerfilUsuarioApi> {
        val resposta = api.listarPerfis()

        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }

        return resposta.body()?.perfis
            ?: throw Exception("Não foi possível carregar os perfis.")
    }

    // LISTAR USUÁRIOS
    suspend fun listarUsuarios(): List<UsuarioAdminApi> {
        val resposta = api.listarUsuarios()

        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }

        return resposta.body()?.usuarios
            ?: throw Exception("Não foi possível carregar os usuários.")
    }

    // CADASTRAR USUÁRIO
    suspend fun cadastrarUsuario(
        nome: String,
        email: String,
        login: String,
        senha: String,
        perfil: String
    ): UsuarioAdminResponse {

        require(nome.isNotBlank()) { "Informe o nome." }
        require(email.isNotBlank()) { "Informe o e-mail." }
        require(login.isNotBlank()) { "Informe o login." }
        require(senha.isNotBlank()) { "Informe a senha." }
        require(perfil.isNotBlank()) { "Selecione um perfil." }

        val dados = CadastrarUsuarioAdminRequest(
            nome = nome.trim(),
            email = email.trim(),
            login = login.trim(),
            senha = senha,
            perfil = perfil
        )

        val resposta = api.cadastrarUsuario(dados)

        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }

        return resposta.body()
            ?: throw Exception("Não foi possível cadastrar o usuário.")
    }

    // EDITAR USUÁRIO
    suspend fun editarUsuario(
        id: String,
        nome: String,
        email: String,
        login: String,
        perfil: String
    ): UsuarioAdminResponse {

        require(id.isNotBlank()) { "ID do usuário inválido." }
        require(nome.isNotBlank()) { "Informe o nome." }
        require(email.isNotBlank()) { "Informe o e-mail." }
        require(login.isNotBlank()) { "Informe o login." }
        require(perfil.isNotBlank()) { "Selecione um perfil." }

        val dados = EditarUsuarioAdminRequest(
            nome = nome.trim(),
            email = email.trim(),
            login = login.trim(),
            perfil = perfil
        )

        val resposta = api.editarUsuario(id, dados)

        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }

        return resposta.body()
            ?: throw Exception("Não foi possível editar o usuário.")
    }

    suspend fun alterarStatus(
        id: String,
        ativo: Boolean
    ): AlterarStatusUsuarioResponse {

        require(id.isNotBlank()) { "ID do usuário inválido." }

        val dados = AlterarStatusUsuarioRequest(ativo)

        val resposta = api.alterarStatus(id, dados)

        if (!resposta.isSuccessful) {
            throw Exception(extrairMensagem(resposta.errorBody()?.string()))
        }

        return resposta.body()
            ?: throw Exception("Não foi possível alterar o status do usuário.")
    }

    // EXTRAIR MENSAGEM DE ERRO DA API
    private fun extrairMensagem(corpo: String?): String {
        if (corpo.isNullOrBlank()) {
            return "Erro ao comunicar com o servidor."
        }

        return try {
            JSONObject(corpo).optString(
                "mensagem",
                "Ocorreu um erro na operação."
            )
        } catch (e: Exception) {
            "Ocorreu um erro na operação."
        }
    }
}


