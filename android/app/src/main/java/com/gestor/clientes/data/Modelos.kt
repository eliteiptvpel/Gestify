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

data class SaldoCredito(
    val painel: String,
    val adquiridos: Int,
    val consumidos: Int
) {
    val saldo: Int get() = adquiridos - consumidos
}
