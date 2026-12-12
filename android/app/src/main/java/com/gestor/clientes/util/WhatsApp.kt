package com.gestor.clientes.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

fun linkWhatsApp(telefone: String, mensagem: String): String {
    val digitos = somenteDigitos(telefone)
    val destino = if (digitos.length >= 12 && digitos.startsWith("55")) digitos else "55$digitos"
    return "https://wa.me/$destino?text=${Uri.encode(mensagem)}"
}

fun abrirWhatsApp(context: Context, telefone: String, mensagem: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(linkWhatsApp(telefone, mensagem)))
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "WhatsApp não encontrado neste aparelho.",
            Toast.LENGTH_LONG
        ).show()
    }
}
