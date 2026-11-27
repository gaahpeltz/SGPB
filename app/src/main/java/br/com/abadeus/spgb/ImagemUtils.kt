package br.com.abadeus.spgb

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

/** Converte a foto escolhida na galeria em JPEG reduzido para envio à API. */
fun codificarImagem(context: Context, uri: Uri): String? {
    return try {
        val original = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: return null

        val maiorLado = maxOf(original.width, original.height)
        val escala = if (maiorLado > 1280) 1280f / maiorLado else 1f
        val largura = (original.width * escala).toInt().coerceAtLeast(1)
        val altura = (original.height * escala).toInt().coerceAtLeast(1)
        val reduzida = if (escala < 1f) {
            Bitmap.createScaledBitmap(original, largura, altura, true)
        } else original

        val saida = ByteArrayOutputStream()
        reduzida.compress(Bitmap.CompressFormat.JPEG, 78, saida)
        "data:image/jpeg;base64," + Base64.encodeToString(saida.toByteArray(), Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}

fun decodificarImagem(dataUrl: String?): ImageBitmap? {
    if (dataUrl.isNullOrBlank() || !dataUrl.startsWith("data:image/")) return null
    return try {
        val base64 = dataUrl.substringAfter(',', "")
        if (base64.isBlank()) null
        else Base64.decode(base64, Base64.DEFAULT)
            .let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    } catch (_: Exception) {
        null
    }
}
