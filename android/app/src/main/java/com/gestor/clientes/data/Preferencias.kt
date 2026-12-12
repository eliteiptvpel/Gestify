package com.gestor.clientes.data

import android.content.Context

class Preferencias(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("gestor_prefs", Context.MODE_PRIVATE)

    var tema: String
        get() = sp.getString("tema", "system") ?: "system"
        set(value) = sp.edit().putString("tema", value).apply()

    var lembretes: Boolean
        get() = sp.getBoolean("lembretes", true)
        set(value) = sp.edit().putBoolean("lembretes", value).apply()

    var tplLembrete: String
        get() = sp.getString("tpl_lembrete", TEMPLATE_LEMBRETE) ?: TEMPLATE_LEMBRETE
        set(value) = sp.edit().putString("tpl_lembrete", value).apply()

    var tplAtraso: String
        get() = sp.getString("tpl_atraso", TEMPLATE_ATRASO) ?: TEMPLATE_ATRASO
        set(value) = sp.edit().putString("tpl_atraso", value).apply()

    companion object {
        const val TEMPLATE_LEMBRETE =
            "Olá, {nome}! Tudo bem? Passando para lembrar que seu pagamento de {valor} vence em {vencimento}. Qualquer dúvida, estou à disposição."
        const val TEMPLATE_ATRASO =
            "Olá, {nome}! Tudo bem? Passando para lembrar que o pagamento de {valor} está em atraso desde {vencimento}. Podemos regularizar?"
    }
}
