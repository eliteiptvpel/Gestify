package com.gestor.clientes.util

import com.gestor.clientes.data.Cliente
import com.gestor.clientes.data.Preferencias
import java.text.NumberFormat
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val LOCALE_BR = Locale("pt", "BR")
private val FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_BR)

fun formatarData(data: LocalDate): String = FORMATO_DATA.format(data)

fun formatarMoeda(centavos: Long): String =
    NumberFormat.getCurrencyInstance(LOCALE_BR).format(centavos / 100.0)

fun formatarValorEntrada(digitos: String): String {
    if (digitos.isBlank()) return ""
    val cents = digitos.toLongOrNull() ?: 0L
    val inteiro = cents / 100
    val resto = (cents % 100).toString().padStart(2, '0')
    val nf = NumberFormat.getIntegerInstance(LOCALE_BR)
    return "${nf.format(inteiro)},$resto"
}

fun parseCentavos(texto: String): Long =
    texto.filter { it.isDigit() }.toLongOrNull() ?: 0L

fun somenteDigitos(texto: String): String = texto.filter { it.isDigit() }

fun normalizarParaBusca(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

fun formatarTelefone(valor: String): String {
    val d = somenteDigitos(valor)
    val internacional = d.length >= 12 && d.startsWith("55")
    val nacional = if (internacional) d.substring(2) else d
    val prefixo = if (internacional) "+55 " else ""
    val corpo = when {
        nacional.length == 11 -> "(${nacional.substring(0, 2)}) ${nacional.substring(2, 7)}-${nacional.substring(7)}"
        nacional.length == 10 -> "(${nacional.substring(0, 2)}) ${nacional.substring(2, 6)}-${nacional.substring(6)}"
        nacional.length > 7 -> "(${nacional.substring(0, 2)}) ${nacional.substring(2, 7)}-${nacional.substring(7)}"
        nacional.length > 2 -> "(${nacional.substring(0, 2)}) ${nacional.substring(2)}"
        nacional.isNotEmpty() -> "($nacional"
        else -> ""
    }
    return prefixo + corpo
}

fun normalizarTelefone(valor: String): String {
    var d = somenteDigitos(valor)
    if (d.length == 14 && d.startsWith("0")) d = d.drop(1)
    if (d.startsWith("0") && (d.length == 11 || d.length == 12)) d = d.drop(1)
    return when {
        d.length >= 12 && d.startsWith("55") -> d
        d.length == 10 || d.length == 11 -> "55$d"
        else -> d
    }
}

fun mascararTelefone(entrada: String): String =
    formatarTelefone(somenteDigitos(entrada).take(13))

fun iniciaisDe(nome: String): String {
    val partes = nome.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (partes.isEmpty()) return "?"
    if (partes.size == 1) return partes[0].take(2).uppercase(LOCALE_BR)
    return (partes.first().first().toString() + partes.last().first().toString()).uppercase(LOCALE_BR)
}

fun statusEfetivo(cliente: Cliente, hoje: LocalDate = LocalDate.now()): String {
    if (cliente.statusModo == "ativo" || cliente.statusModo == "vencido") return cliente.statusModo
    return if (cliente.vencimento.isBefore(hoje)) "vencido" else "ativo"
}

fun diasAte(vencimento: LocalDate, hoje: LocalDate = LocalDate.now()): Long =
    ChronoUnit.DAYS.between(hoje, vencimento)

data class InfoVencimento(
    val texto: String,
    val relativo: String,
    val classe: String
)

fun infoVencimento(vencimento: LocalDate, hoje: LocalDate = LocalDate.now()): InfoVencimento {
    val diff = diasAte(vencimento, hoje)
    val texto = when {
        diff == 0L -> "Vence hoje"
        diff > 0L -> "Vence em ${formatarData(vencimento)}"
        else -> "Venceu em ${formatarData(vencimento)}"
    }
    val relativo = when {
        diff == 0L -> "hoje"
        diff == 1L -> "amanhã"
        diff > 1L -> "em $diff dias"
        diff == -1L -> "ontem"
        else -> "há ${-diff} dias"
    }
    val classe = when {
        diff < 0L -> "late"
        diff == 0L -> "today"
        else -> "ok"
    }
    return InfoVencimento(texto, relativo, classe)
}

fun rotuloPlano(meses: Int): String = when (meses) {
    1 -> "Mensal"
    2 -> "Bimestral"
    3 -> "Trimestral"
    6 -> "Semestral"
    12 -> "Anual"
    else -> "Personalizado"
}

fun textoPeriodo(meses: Int): String =
    if (meses == 1) "todo mês" else "a cada $meses meses"

fun textoPlanoDetalhe(meses: Int): String = "${rotuloPlano(meses)} · ${textoPeriodo(meses)}"

fun rotuloMesAno(mes: Int, ano: Int): String {
    val data = LocalDate.of(ano, mes, 1)
    val texto = data.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", LOCALE_BR))
    return texto.replaceFirstChar { if (it.isLowerCase()) it.titlecase(LOCALE_BR) else it.toString() }
}

fun mensagemWhatsApp(cliente: Cliente, prefs: Preferencias): String {
    val primeiro = cliente.nome.trim().split(Regex("\\s+")).firstOrNull() ?: cliente.nome
    val emAtraso = statusEfetivo(cliente) == "vencido"
    val bruto = if (emAtraso) prefs.tplAtraso else prefs.tplLembrete
    val template = bruto.ifBlank {
        if (emAtraso) Preferencias.TEMPLATE_ATRASO else Preferencias.TEMPLATE_LEMBRETE
    }
    return template
        .replace("{nome}", primeiro)
        .replace("{valor}", formatarMoeda(cliente.valorCentavos))
        .replace("{vencimento}", formatarData(cliente.vencimento))
}

fun textoStatus(status: String): String = if (status == "vencido") "Vencido" else "Ativo"
