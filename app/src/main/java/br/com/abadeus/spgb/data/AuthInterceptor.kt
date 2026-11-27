
package br.com.abadeus.spgb.data

import android.content.Context
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(context: Context) : Interceptor {

    private val preferences = context.applicationContext
        .getSharedPreferences("sgpb_auth", Context.MODE_PRIVATE)

    override fun intercept(chain: Interceptor.Chain): Response {

        val token = preferences.getString("token", null)

        val requisicao = chain.request()
            .newBuilder()
            .apply {
                if (!token.isNullOrBlank()) {
                    addHeader("Authorization", "Bearer $token")
                }
            }
            .build()

        return chain.proceed(requisicao)
    }
}
