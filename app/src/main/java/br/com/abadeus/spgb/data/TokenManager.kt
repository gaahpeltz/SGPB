
package br.com.abadeus.spgb.data

import android.content.Context

class TokenManager(context: Context) {

    private val preferences = context.getSharedPreferences(
        "sgpb_auth",
        Context.MODE_PRIVATE
    )

    fun salvarToken(token: String) {
        preferences.edit()
            .putString("token", token)
            .apply()
    }

    fun obterToken(): String? {
        return preferences.getString("token", null)
    }

    fun salvarUsuario(
        id: String,
        nome: String,
        email: String,
        perfil: String
    ) {
        preferences.edit()
            .putString("usuario_id", id)
            .putString("usuario_nome", nome)
            .putString("usuario_email", email)
            .putString("usuario_perfil", perfil)
            .apply()
    }

    fun obterPerfil(): String? {
        return preferences.getString("usuario_perfil", null)
    }

    fun limparDados() {
        preferences.edit().clear().apply()
    }
}
