package com.gestor.clientes.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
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
            put("creditos", cliente.creditos)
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

    fun excluirClientes(ids: List<Long>) {
        if (ids.isEmpty()) return
        val banco = db
        banco.beginTransaction()
        try {
            ids.forEach { id ->
                banco.delete("clientes", "id = ?", arrayOf(id.toString()))
            }
            banco.setTransactionSuccessful()
        } finally {
            banco.endTransaction()
        }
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

    fun atualizarConsumoCreditos(id: Long, creditos: Int) {
        if (creditos <= 0) {
            db.delete("consumos_creditos", "id = ?", arrayOf(id.toString()))
        } else {
            db.update(
                "consumos_creditos",
                ContentValues().apply { put("creditos", creditos) },
                "id = ?",
                arrayOf(id.toString())
            )
        }
    }

    fun listarGanhosExtras(): List<GanhoExtra> {
        val lista = mutableListOf<GanhoExtra>()
        db.query(
            "ganhos_extras", null, null, null, null, null, "data DESC, id DESC"
        ).use { c ->
            while (c.moveToNext()) {
                lista.add(
                    GanhoExtra(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        data = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("data"))),
                        valorCentavos = c.getLong(c.getColumnIndexOrThrow("valor")),
                        descricao = c.getString(c.getColumnIndexOrThrow("descricao")) ?: ""
                    )
                )
            }
        }
        return lista
    }

    fun adicionarGanhoExtra(ganho: GanhoExtra): Long {
        return db.insert("ganhos_extras", null, ContentValues().apply {
            put("data", ganho.data.toString())
            put("valor", ganho.valorCentavos)
            put("descricao", ganho.descricao)
        })
    }

    fun excluirGanhoExtra(id: Long) {
        db.delete("ganhos_extras", "id = ?", arrayOf(id.toString()))
    }

    fun listarSaldosCreditos(): List<SaldoCredito> {
        val adquiridos = mutableMapOf<String, Int>()
        db.query(
            "custos", arrayOf("painel", "creditos"),
            "painel <> '' AND creditos > 0", null, null, null, null
        ).use { c ->
            while (c.moveToNext()) {
                val painel = c.getString(0)?.trim().orEmpty()
                if (painel.isNotEmpty()) {
                    adquiridos[painel] = (adquiridos[painel] ?: 0) + c.getInt(1)
                }
            }
        }
        val consumidos = mutableMapOf<String, Int>()
        db.query(
            "consumos_creditos", arrayOf("painel", "creditos"),
            "painel <> '' AND creditos > 0", null, null, null, null
        ).use { c ->
            while (c.moveToNext()) {
                val painel = c.getString(0)?.trim().orEmpty()
                if (painel.isNotEmpty()) {
                    consumidos[painel] = (consumidos[painel] ?: 0) + c.getInt(1)
                }
            }
        }
        val ajustes = mutableMapOf<String, Int>()
        db.query(
            "ajustes_creditos", arrayOf("painel", "creditos", "tipo"),
            "painel <> ''", null, null, null, null
        ).use { c ->
            while (c.moveToNext()) {
                val painel = c.getString(0)?.trim().orEmpty()
                val creditos = c.getInt(1)
                val tipo = c.getString(2) ?: "saldo"
                if (painel.isNotEmpty()) {
                    when (tipo) {
                        "adquiridos" -> adquiridos[painel] =
                            (adquiridos[painel] ?: 0) + creditos
                        "consumidos" -> consumidos[painel] =
                            (consumidos[painel] ?: 0) + creditos
                        else -> ajustes[painel] = (ajustes[painel] ?: 0) + creditos
                    }
                }
            }
        }
        val paineis = java.util.TreeSet<String>(String.CASE_INSENSITIVE_ORDER)
        paineis.addAll(adquiridos.keys)
        paineis.addAll(consumidos.keys)
        paineis.addAll(ajustes.keys)
        return paineis.map { painel ->
            SaldoCredito(
                painel = painel,
                adquiridos = adquiridos[painel] ?: 0,
                consumidos = consumidos[painel] ?: 0,
                ajustes = ajustes[painel] ?: 0
            )
        }
    }

    fun listarConsumos(): List<ConsumoCredito> {
        val lista = mutableListOf<ConsumoCredito>()
        db.query(
            "consumos_creditos", null, null, null, null, null, "data DESC, id DESC"
        ).use { c ->
            while (c.moveToNext()) {
                lista.add(
                    ConsumoCredito(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        clienteId = c.getLong(c.getColumnIndexOrThrow("cliente_id")),
                        painel = c.getString(c.getColumnIndexOrThrow("painel")) ?: "",
                        creditos = c.getInt(c.getColumnIndexOrThrow("creditos")),
                        data = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("data")))
                    )
                )
            }
        }
        return lista
    }

    fun listarAjustes(): List<AjusteCredito> {
        val lista = mutableListOf<AjusteCredito>()
        db.query(
            "ajustes_creditos", null, null, null, null, null, "data DESC, id DESC"
        ).use { c ->
            while (c.moveToNext()) {
                lista.add(
                    AjusteCredito(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        painel = c.getString(c.getColumnIndexOrThrow("painel")) ?: "",
                        creditos = c.getInt(c.getColumnIndexOrThrow("creditos")),
                        data = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("data"))),
                        descricao = c.getString(c.getColumnIndexOrThrow("descricao")) ?: "",
                        tipo = c.getString(c.getColumnIndexOrThrow("tipo")) ?: "saldo"
                    )
                )
            }
        }
        return lista
    }

    fun listarCustosCreditos(): Map<String, Long> {
        val mapa = mutableMapOf<String, Long>()
        db.query(
            "custos_creditos", arrayOf("painel", "custo_centavos"),
            null, null, null, null, null
        ).use { c ->
            while (c.moveToNext()) {
                val painel = c.getString(0)?.trim().orEmpty()
                if (painel.isNotEmpty()) {
                    mapa[painel] = c.getLong(1)
                }
            }
        }
        return mapa
    }

    fun listarPaineis(): List<Painel> {
        val lista = mutableListOf<Painel>()
        db.query(
            "custos_creditos", arrayOf("painel", "custo_centavos", "url"),
            null, null, null, null, "painel COLLATE NOCASE"
        ).use { c ->
            while (c.moveToNext()) {
                val nome = c.getString(0)?.trim().orEmpty()
                if (nome.isNotEmpty()) {
                    lista.add(
                        Painel(
                            nome = nome,
                            custoCentavos = c.getLong(1),
                            url = c.getString(2)?.trim().orEmpty()
                        )
                    )
                }
            }
        }
        return lista
    }

    fun listarUrlsPaineis(): Map<String, String> =
        listarPaineis()
            .filter { it.url.isNotBlank() }
            .associate { it.nome.trim().lowercase() to it.url }

    fun salvarPainel(painel: String, custoCentavos: Long, url: String) {
        val nome = painel.trim()
        if (nome.isEmpty()) return
        db.insertWithOnConflict(
            "custos_creditos",
            null,
            ContentValues().apply {
                put("painel", nome)
                put("custo_centavos", custoCentavos.coerceAtLeast(0L))
                put("url", url.trim())
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun salvarCustoCredito(painel: String, custoCentavos: Long) {
        val nome = painel.trim()
        if (nome.isEmpty()) return
        val url = listarUrlsPaineis()[nome.lowercase()] ?: ""
        salvarPainel(nome, custoCentavos, url)
    }

    fun ajustarSaldoCreditos(painel: String, novoSaldo: Int, data: LocalDate): Int {
        val atual = listarSaldosCreditos()
            .firstOrNull { it.painel.equals(painel, ignoreCase = true) }?.saldo ?: 0
        val delta = novoSaldo - atual
        if (delta != 0) {
            inserirAjuste(painel, delta, data, "saldo", "Ajuste de saldo")
        }
        return delta
    }

    fun adicionarCreditosAdquiridos(painel: String, creditos: Int, data: LocalDate) {
        val nome = painel.trim()
        if (nome.isEmpty() || creditos <= 0) return
        inserirAjuste(nome, creditos, data, "adquiridos", "Créditos adicionados")
    }

    fun ajustarCreditosAdquiridos(painel: String, novoTotal: Int, data: LocalDate): Int {
        val atual = listarSaldosCreditos()
            .firstOrNull { it.painel.equals(painel, ignoreCase = true) }?.adquiridos ?: 0
        val delta = novoTotal - atual
        if (delta != 0) {
            inserirAjuste(painel, delta, data, "adquiridos", "Ajuste de créditos adquiridos")
        }
        return delta
    }

    fun ajustarCreditosConsumidos(painel: String, novoTotal: Int, data: LocalDate): Int {
        val atual = listarSaldosCreditos()
            .firstOrNull { it.painel.equals(painel, ignoreCase = true) }?.consumidos ?: 0
        val delta = novoTotal - atual
        if (delta != 0) {
            inserirAjuste(painel, delta, data, "consumidos", "Ajuste de créditos consumidos")
        }
        return delta
    }

    private fun inserirAjuste(
        painel: String,
        creditos: Int,
        data: LocalDate,
        tipo: String,
        descricao: String
    ) {
        db.insert("ajustes_creditos", null, ContentValues().apply {
            put("painel", painel)
            put("creditos", creditos)
            put("data", data.toString())
            put("descricao", descricao)
            put("tipo", tipo)
        })
    }

    fun registrarPagamento(
        clienteId: Long,
        dataPagamento: LocalDate,
        valorCentavos: Long,
        mesesRenovacao: Int
    ) {
        val banco = db
        banco.beginTransaction()
        try {
            var vencimento = LocalDate.now()
            var painel = ""
            var creditosCliente = 0
            banco.query(
                "clientes", arrayOf("vencimento", "painel", "creditos"), "id = ?",
                arrayOf(clienteId.toString()), null, null, null
            ).use { c ->
                if (c.moveToFirst()) {
                    vencimento = LocalDate.parse(c.getString(0))
                    painel = c.getString(1)?.trim().orEmpty()
                    creditosCliente = c.getInt(2)
                }
            }

            banco.insert("pagamentos", null, ContentValues().apply {
                put("cliente_id", clienteId)
                put("data", dataPagamento.toString())
                put("valor", valorCentavos)
                put("desconto", 0L)
            })

            val meses = mesesRenovacao.coerceIn(1, 36)

            if (painel.isNotEmpty() && creditosCliente > 0) {
                banco.insert("consumos_creditos", null, ContentValues().apply {
                    put("cliente_id", clienteId)
                    put("painel", painel)
                    put("creditos", creditosCliente * meses)
                    put("data", dataPagamento.toString())
                })
            }

            // Cliente já vencido: conta a partir da data do pagamento.
            // Renovação em dia: conta a partir do vencimento atual.
            val baseVencimento = if (vencimento.isBefore(dataPagamento)) {
                dataPagamento
            } else {
                vencimento
            }
            val proximoVencimento = baseVencimento.plusMonths(meses.toLong())

            banco.update(
                "clientes",
                ContentValues().apply {
                    put("vencimento", proximoVencimento.toString())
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
        creditos = c.getInt(c.getColumnIndexOrThrow("creditos")),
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
