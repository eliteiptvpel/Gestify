package com.gestor.clientes.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

fun normalizarUrl(texto: String): String {
    val url = texto.trim()
    if (url.isEmpty()) return ""
    return if (url.startsWith("http://", ignoreCase = true) ||
        url.startsWith("https://", ignoreCase = true)
    ) {
        url
    } else {
        "https://$url"
    }
}

fun abrirUrlNoNavegador(context: Context, url: String): Boolean {
    val endereco = normalizarUrl(url)
    if (endereco.isEmpty()) return false
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(endereco))
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
