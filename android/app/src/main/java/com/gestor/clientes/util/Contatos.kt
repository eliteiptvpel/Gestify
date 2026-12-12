package com.gestor.clientes.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

fun lerContatoDaAgenda(context: Context, uri: Uri): Pair<String, String>? {
    val projecao = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    return try {
        context.contentResolver.query(uri, projecao, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nome = cursor.getString(0) ?: ""
                val numero = cursor.getString(1) ?: ""
                if (nome.isNotBlank() || numero.isNotBlank()) nome to numero else null
            } else null
        }
    } catch (e: Exception) {
        null
    }
}
