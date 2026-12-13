package com.gestor.clientes.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import java.time.LocalDate

class Repositorio(context: Context) {

    private val helper = DBHelper(context.applicationContext)
    private val db get() = helper.writableDatabase

    fun listarClientes(): List<Cliente> {
        val lista = mutableListOf<Cliente>()
        db.query(
            "clientes", null, null, null, null, null,
            "vencimento ASC, nome COLLATE NOCASE ASC"
        ).use { c ->
            while (c.moveToNext()) lista.add(paraCliente(c))
        }
        return lista
    }

    fun salvarCliente(cliente: Cliente): Long {
        val valores = ContentValues().apply {
            put("nome", cliente.nome)
            put("whatsapp", cliente.whatsapp)
            put("vencimento", cliente.vencimento.toString())
            put("valor", cliente.valorCentavos)
            put("periodo", cliente.periodoMeses)
            put("painel", cliente.painel)
            put("pontos", cliente.pontos)
            put("observacoes", cliente.observacoes)
            put("status_modo", cliente.statusModo)
            put("criado_em", cliente.criadoEm.toString())
        }
        return if (cliente.id == 0L) {
            db.insert("clientes", null, valores)
        } else {
            db.update("clientes", valores, "id = ?", arrayOf(cliente.id.toString()))
            cliente.id
        }
    }

    fun excluirCliente(id: Long) {
        db.delete("clientes", "id = ?", arrayOf(id.toString()))
    }

    fun listarPagamentos(clienteId: Long): List<Pagamento> {
        val lista = mutableListOf<Pagamento>()
        db.query(
            "pagamentos", null, "cliente_id = ?", arrayOf(clienteId.toString()),
            null, null, "data DESC, id DESC"
        ).use { c ->
            while (c.moveToNext()) lista.add(paraPagamento(c))
        }
        return lista
    }

    fun listarTodosPagamentos(): List<PagamentoComCliente> {
        val clientes = listarClientes().associateBy { it.id }
        val lista = mutableListOf<PagamentoComCliente>()
        db.query("pagamentos", null, null, null, null, null, "data DESC, id DESC").use { c ->
            while (c.moveToNext()) {
                val pagamento = paraPagamento(c)
                clientes[pagamento.clienteId]?.let { cliente ->
                    lista.add(PagamentoComCliente(pagamento, cliente))
                }
            }
        }
        return lista
    }

    fun listarCustos(): List<Custo> {
        val lista = mutableListOf<Custo>()
        db.query("custos", null, null, null, null, null, "data DESC, id DESC").use { c ->
            while (c.moveToNext()) {
                lista.add(
                    Custo(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        data = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("data"))),
                        valorCentavos = c.getLong(c.getColumnIndexOrThrow("valor")),
                        descricao = c.getString(c.getColumnIndexOrThrow("descricao")) ?: "",
                        painel = c.getString(c.getColumnIndexOrThrow("painel")) ?: "",
                        creditos = c.getInt(c.getColumnIndexOrThrow("creditos"))
                    )
                )
            }
        }
        return lista
    }

    fun adicionarCusto(custo: Custo): Long {
        return db.insert("custos", null, ContentValues().apply {
            put("data", custo.data.toString())
            put("valor", custo.valorCentavos)
            put("descricao", custo.descricao)
            put("painel", custo.painel)
            put("creditos", custo.creditos)
        })
    }

    fun excluirCusto(id: Long) {
        db.delete("custos", "id = ?", arrayOf(id.toString()))
    }

    fun registrarPagamento(
        clienteId: Long,
        dataPagamento: LocalDate,
        valorCentavos: Long,
        descontoCentavos: Long
    ) {
        val banco = db
        banco.beginTransaction()
        try {
            var vencimento = LocalDate.now()
            var periodo = 1
            banco.query(
                "clientes", arrayOf("vencimento", "periodo"), "id = ?",
                arrayOf(clienteId.toString()), null, null, null
            ).use { c ->
                if (c.moveToFirst()) {
                    vencimento = LocalDate.parse(c.getString(0))
                    periodo = c.getInt(1).coerceAtLeast(1)
                }
            }

            banco.insert("pagamentos", null, ContentValues().apply {
                put("cliente_id", clienteId)
                put("data", dataPagamento.toString())
                put("valor", valorCentavos)
                put("desconto", descontoCentavos)
            })

            banco.update(
                "clientes",
                ContentValues().apply {
                    put("vencimento", vencimento.plusMonths(periodo.toLong()).toString())
                    put("status_modo", "auto")
                },
                "id = ?", arrayOf(clienteId.toString())
            )
            banco.setTransactionSuccessful()
        } finally {
            banco.endTransaction()
        }
    }

    private fun paraCliente(c: Cursor) = Cliente(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        nome = c.getString(c.getColumnIndexOrThrow("nome")),
        whatsapp = c.getString(c.getColumnIndexOrThrow("whatsapp")),
        vencimento = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("vencimento"))),
        valorCentavos = c.getLong(c.getColumnIndexOrThrow("valor")),
        periodoMeses = c.getInt(c.getColumnIndexOrThrow("periodo")).coerceAtLeast(1),
        painel = c.getString(c.getColumnIndexOrThrow("painel")) ?: "",
        pontos = c.getInt(c.getColumnIndexOrThrow("pontos")),
        observacoes = c.getString(c.getColumnIndexOrThrow("observacoes")) ?: "",
        statusModo = c.getString(c.getColumnIndexOrThrow("status_modo")) ?: "auto",
        criadoEm = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("criado_em")))
    )

    private fun paraPagamento(c: Cursor) = Pagamento(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        clienteId = c.getLong(c.getColumnIndexOrThrow("cliente_id")),
        data = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("data"))),
        valorCentavos = c.getLong(c.getColumnIndexOrThrow("valor")),
        descontoCentavos = c.getLong(c.getColumnIndexOrThrow("desconto"))
    )
}
