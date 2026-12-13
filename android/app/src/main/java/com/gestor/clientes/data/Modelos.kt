package com.gestor.clientes.data

import java.time.LocalDate

data class Cliente(
    val id: Long = 0L,
    val nome: String,
    val whatsapp: String,
    val vencimento: LocalDate,
    val valorCentavos: Long,
    val periodoMeses: Int = 1,
    val painel: String = "",
    val pontos: Int = 0,
    val creditos: Int = 0,
    val observacoes: String = "",
    val statusModo: String = "auto",
    val criadoEm: LocalDate = LocalDate.now()
)

data class Pagamento(
    val id: Long = 0L,
    val clienteId: Long,
    val data: LocalDate,
    val valorCentavos: Long,
    val descontoCentavos: Long = 0L
)

data class PagamentoComCliente(
    val pagamento: Pagamento,
    val cliente: Cliente
)

data class Custo(
    val id: Long = 0L,
    val data: LocalDate,
    val valorCentavos: Long,
    val descricao: String = "",
    val painel: String = "",
    val creditos: Int = 0
)

data class GanhoExtra(
    val id: Long = 0L,
    val data: LocalDate,
    val valorCentavos: Long,
    val descricao: String = ""
)

data class SaldoCredito(
    val painel: String,
    val adquiridos: Int,
    val consumidos: Int,
    val ajustes: Int = 0
) {
    val saldo: Int get() = adquiridos + ajustes - consumidos
}

data class Painel(
    val nome: String,
    val custoCentavos: Long = 0L,
    val url: String = ""
)

data class ConsumoCredito(
    val id: Long = 0L,
    val clienteId: Long,
    val painel: String,
    val creditos: Int,
    val data: LocalDate
)

data class AjusteCredito(
    val id: Long = 0L,
    val painel: String,
    val creditos: Int,
    val data: LocalDate,
    val descricao: String = "",
    val tipo: String = "saldo"
)
