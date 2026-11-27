
package br.com.abadeus.spgb.data

import android.os.Build

object ApiConfig {

    // Android Studio Emulator
    private const val URL_EMULADOR =
        "http://10.0.2.2:3000/api/"

    // Celular físico conectado à mesma rede Wi-Fi do computador
    private const val URL_CELULAR =
        "http://192.168.100.4:3000/api/"

    private fun estaNoEmulador(): Boolean {
        return (
                Build.FINGERPRINT.startsWith("generic") ||
                        Build.FINGERPRINT.startsWith("unknown") ||
                        Build.MODEL.contains("google_sdk", ignoreCase = true) ||
                        Build.MODEL.contains("Emulator", ignoreCase = true) ||
                        Build.MODEL.contains("Android SDK built for", ignoreCase = true)
                )
    }

    val BASE_URL: String
        get() = if (estaNoEmulador()) {
            URL_EMULADOR
        } else {
            URL_CELULAR
        }
}
