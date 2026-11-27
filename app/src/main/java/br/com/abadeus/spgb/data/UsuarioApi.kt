
package br.com.abadeus.spgb.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.PATCH
import retrofit2.http.Path

data class PerfilUsuarioApi(
    val id: Int,
    val nome: String
)

data class PerfisUsuarioResponse(
    val perfis: List<PerfilUsuarioApi>
)

data class UsuarioAdminApi(
    val id: String,
    val nome: String,
    val email: String,
    val login: String,
    val ativo: Boolean,
    val perfil: String
)

data class UsuariosAdminResponse(
    val usuarios: List<UsuarioAdminApi>
)

data class CadastrarUsuarioAdminRequest(
    val nome: String,
    val email: String,
    val login: String,
    val senha: String,
    val perfil: String
)

data class EditarUsuarioAdminRequest(
    val nome: String,
    val email: String,
    val login: String,
    val perfil: String
)

data class AlterarStatusUsuarioRequest(
    val ativo: Boolean
)

data class UsuarioAdminResponse(
    val mensagem: String,
    val usuario: UsuarioAdminApi
)

// Modelo específico para a resposta de ativação/desativação
data class UsuarioStatusApi(
    val id: String,
    val nome: String,
    val email: String,
    val login: String,
    val ativo: Boolean
)

data class AlterarStatusUsuarioResponse(
    val mensagem: String,
    val usuario: UsuarioStatusApi
)

interface UsuarioApi {

    @GET("auth/admin/perfis")
    suspend fun listarPerfis(): Response<PerfisUsuarioResponse>

    @GET("auth/admin/usuarios")
    suspend fun listarUsuarios(): Response<UsuariosAdminResponse>

    @POST("auth/admin/usuarios")
    suspend fun cadastrarUsuario(
        @Body dados: CadastrarUsuarioAdminRequest
    ): Response<UsuarioAdminResponse>

    @PUT("auth/admin/usuarios/{id}")
    suspend fun editarUsuario(
        @Path("id") id: String,
        @Body dados: EditarUsuarioAdminRequest
    ): Response<UsuarioAdminResponse>

    @PATCH("auth/admin/usuarios/{id}/status")
    suspend fun alterarStatus(
        @Path("id") id: String,
        @Body dados: AlterarStatusUsuarioRequest
    ): Response<AlterarStatusUsuarioResponse>
}
