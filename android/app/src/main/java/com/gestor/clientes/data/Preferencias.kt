package com.gestor.clientes.data

import android.content.Context

class Preferencias(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("gestor_prefs", Context.MODE_PRIVATE)

    var tema: String
        get() = sp.getString("tema", "system") ?: "system"
        set(value) = sp.edit().putString("tema", value).apply()

    var ultimaVersaoVista: String
        get() = sp.getString("ultima_versao_vista", "") ?: ""
        set(value) = sp.edit().putString("ultima_versao_vista", value).apply()

    var clientesPorPagina: Int
        get() {
            val valor = sp.getInt("clientes_por_pagina", 10)
            return if (valor in OPCOES_CLIENTES_POR_PAGINA) valor else 10
        }
        set(value) {
            val seguro = if (value in OPCOES_CLIENTES_POR_PAGINA) value else 10
            sp.edit().putInt("clientes_por_pagina", seguro).apply()
        }

    var lembretes: Boolean
        get() = sp.getBoolean("lembretes", true)
        set(value) = sp.edit().putBoolean("lembretes", value).apply()

    var horariosLembretes: List<Int>
        get() {
            val bruto = sp.getString("lembretes_horarios", null)
                ?: return HORARIOS_LEMBRETE_PADRAO
            return bruto
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 0..1439 }
                .distinct()
                .sorted()
                .take(MAX_HORARIOS_LEMBRETE)
                .ifEmpty { HORARIOS_LEMBRETE_PADRAO }
        }
        set(value) {
            val normalizados = value
                .filter { it in 0..1439 }
                .distinct()
                .sorted()
                .take(MAX_HORARIOS_LEMBRETE)
            sp.edit()
                .putString("lembretes_horarios", normalizados.joinToString(","))
                .apply()
        }

    var tplLembrete: String
        get() = sp.getString("tpl_lembrete", TEMPLATE_LEMBRETE) ?: TEMPLATE_LEMBRETE
        set(value) = sp.edit().putString("tpl_lembrete", value).apply()

    var tplAtraso: String
        get() = sp.getString("tpl_atraso", TEMPLATE_ATRASO) ?: TEMPLATE_ATRASO
        set(value) = sp.edit().putString("tpl_atraso", value).apply()

    companion object {
        val HORARIOS_LEMBRETE_PADRAO = listOf(9 * 60, 12 * 60, 19 * 60 + 30)
        const val MAX_HORARIOS_LEMBRETE = 8
        val OPCOES_CLIENTES_POR_PAGINA = setOf(0, 10, 15, 20, 30)

        const val TEMPLATE_LEMBRETE =
            "Olá, {nome}! Tudo bem? Passando para lembrar que seu pagamento de {valor} vence em {vencimento}. Qualquer dúvida, estou à disposição."
        const val TEMPLATE_ATRASO =
            "Olá, {nome}! Tudo bem? Passando para lembrar que o pagamento de {valor} está em atraso desde {vencimento}. Podemos regularizar?"
    }
}
