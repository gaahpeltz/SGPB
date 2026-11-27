
package br.com.abadeus.spgb.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

// ======================================================
// LOGIN
// ======================================================

data class LoginRequest(
    val identificador: String,
    val senha: String
)

data class UsuarioResponse(
    val id: String,
    val nome: String,
    val email: String,
    val perfil: String
)

data class LoginResponse(
    val mensagem: String,
    val token: String,
    val usuario: UsuarioResponse
)

// ======================================================
// CADASTRO
// ======================================================

data class CadastroRequest(
    val nome: String,
    val email: String,
    val login: String,
    val senha: String
)

data class CadastroUsuarioResponse(
    val id: String,
    val nome: String,
    val email: String,
    val login: String
)

data class CadastroResponse(
    val mensagem: String,
    val usuario: CadastroUsuarioResponse
)

// ======================================================
// RECUPERAÇÃO DE SENHA
// ======================================================

data class RecuperarSenhaRequest(
    val email: String
)

data class RedefinirSenhaRequest(
    val email: String,
    val codigo: String,
    val novaSenha: String
)

data class MensagemResponse(
    val mensagem: String
)

// ======================================================
// API DE AUTENTICAÇÃO
// ======================================================

interface AuthApi {

    @POST("auth/login")
    suspend fun login(
        @Body dados: LoginRequest
    ): Response<LoginResponse>

    @POST("auth/cadastro")
    suspend fun cadastrar(
        @Body dados: CadastroRequest
    ): Response<CadastroResponse>

    @POST("auth/recuperar-senha")
    suspend fun recuperarSenha(
        @Body dados: RecuperarSenhaRequest
    ): Response<MensagemResponse>

    @POST("auth/redefinir-senha")
    suspend fun redefinirSenha(
        @Body dados: RedefinirSenhaRequest
    ): Response<MensagemResponse>
}
