package com.gestor.clientes.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.data.ConsumoCredito
import com.gestor.clientes.data.AjusteCredito
import com.gestor.clientes.data.Custo
import com.gestor.clientes.data.GanhoExtra
import com.gestor.clientes.data.PagamentoComCliente
import com.gestor.clientes.data.Repositorio
import com.gestor.clientes.data.SaldoCredito
import com.gestor.clientes.util.formatarData
import com.gestor.clientes.util.formatarMoeda
import com.gestor.clientes.util.formatarValorEntrada
import com.gestor.clientes.util.normalizarUrl
import com.gestor.clientes.util.parseCentavos
import com.gestor.clientes.util.rotuloMesAno
import com.gestor.clientes.util.somenteDigitos
import com.gestor.clientes.util.statusEfetivo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val PAINEIS_CUSTO = listOf("Spark", "Supercine", "Fast", "Upplay")

private fun custoDosCreditos(
    lista: List<ConsumoCredito>,
    custos: Map<String, Long>
): Long = lista.sumOf { consumo ->
    consumo.creditos.toLong() * (custos[consumo.painel.trim().lowercase()] ?: 0L)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaRelatorio(
    clientes: List<Cliente>,
    repositorio: Repositorio,
    onVoltar: () -> Unit
) {
    val contexto = LocalContext.current
    val hoje = LocalDate.now()
    var mes by rememberSaveable { mutableStateOf(hoje.monthValue) }
    var ano by rememberSaveable { mutableStateOf(hoje.year) }
    var refreshKey by remember { mutableStateOf(0) }
    val pagamentos = remember(refreshKey) { repositorio.listarTodosPagamentos() }
    val custos = remember(refreshKey) { repositorio.listarCustos() }
    val consumos = remember(refreshKey) { repositorio.listarConsumos() }
    val ajustes = remember(refreshKey) { repositorio.listarAjustes() }
    val ganhos = remember(refreshKey) { repositorio.listarGanhosExtras() }
    val custosCreditos = remember(refreshKey) { repositorio.listarCustosCreditos() }
    val custosCreditoPorPainel = remember(custosCreditos) {
        custosCreditos.entries.associate { it.key.trim().lowercase() to it.value }
    }
    val paineis = remember(refreshKey) { repositorio.listarPaineis() }
    val urlsPaineis = remember(paineis) {
        paineis
            .filter { it.url.isNotBlank() }
            .associate { it.nome.trim().lowercase() to it.url }
    }
    val saldosCreditos = remember(refreshKey) { repositorio.listarSaldosCreditos() }
    val paineisCreditos = remember(saldosCreditos, paineis) {
        val extras = (saldosCreditos.map { it.painel } + paineis.map { it.nome })
            .filter { it.isNotBlank() && PAINEIS_CUSTO.none { p -> p.equals(it, ignoreCase = true) } }
            .distinct()
            .sorted()
        (PAINEIS_CUSTO + extras).map { nome ->
            val saldo = saldosCreditos.firstOrNull { it.painel.equals(nome, ignoreCase = true) }
            SaldoCredito(
                painel = nome,
                adquiridos = saldo?.adquiridos ?: 0,
                consumidos = saldo?.consumidos ?: 0,
                ajustes = saldo?.ajustes ?: 0
            )
        }
    }
    val opcoesPainelCusto = remember(saldosCreditos, paineis) {
        val extras = (saldosCreditos.map { it.painel } + paineis.map { it.nome })
            .filter { it.isNotBlank() && PAINEIS_CUSTO.none { p -> p.equals(it, ignoreCase = true) } }
            .distinct()
            .sorted()
        PAINEIS_CUSTO + extras + "Personalizado"
    }
    val totalSaldosPaineis = paineisCreditos.sumOf { it.saldo }
    fun saldoDoPainel(nome: String): Int =
        saldosCreditos.firstOrNull { it.painel.equals(nome, ignoreCase = true) }?.saldo ?: 0

    var aba by rememberSaveable { mutableStateOf("diario") }
    var diaDiarioEpoch by rememberSaveable { mutableStateOf(hoje.toEpochDay()) }
    val diaDiario = LocalDate.ofEpochDay(diaDiarioEpoch)
    var anoAnual by rememberSaveable { mutableStateOf(hoje.year) }
    var compMesA by rememberSaveable { mutableStateOf(hoje.monthValue) }
    var compAnoA by rememberSaveable { mutableStateOf(hoje.year) }
    var compMesB by rememberSaveable {
        mutableStateOf(if (hoje.monthValue == 1) 12 else hoje.monthValue - 1)
    }
    var compAnoB by rememberSaveable {
        mutableStateOf(if (hoje.monthValue == 1) hoje.year - 1 else hoje.year)
    }

    var mostrarCusto by remember { mutableStateOf(false) }
    var custoParaExcluir by remember { mutableStateOf<Custo?>(null) }
    var custoValor by remember { mutableStateOf(TextFieldValue("")) }
    var custoData by remember { mutableStateOf(hoje) }
    var custoDescricao by remember { mutableStateOf("") }
    var custoCreditos by remember { mutableStateOf("") }
    var custoPainelOpcao by remember { mutableStateOf("") }
    var custoPainelCustom by remember { mutableStateOf("") }
    var custoErro by remember { mutableStateOf<String?>(null) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var mostrarGanho by remember { mutableStateOf(false) }
    var ganhoValor by remember { mutableStateOf(TextFieldValue("")) }
    var ganhoDescricao by remember { mutableStateOf("") }
    var ganhoErro by remember { mutableStateOf<String?>(null) }
    var ganhoParaExcluir by remember { mutableStateOf<GanhoExtra?>(null) }
    var painelEdicao by remember { mutableStateOf<String?>(null) }
    var urlEdicao by remember { mutableStateOf("") }
    var painelCreditosAdd by remember { mutableStateOf<String?>(null) }
    var creditosAddTexto by remember { mutableStateOf("") }
    var erroCreditosAdd by remember { mutableStateOf<String?>(null) }
    var mostrarAdicionarPainel by remember { mutableStateOf(false) }
    var novoPainelNome by remember { mutableStateOf("") }
    var novoPainelUrl by remember { mutableStateOf("") }
    var erroNovoPainel by remember { mutableStateOf<String?>(null) }
    var consumoEdicao by remember { mutableStateOf<ConsumoCredito?>(null) }
    var consumoCreditosEdicao by remember { mutableStateOf("") }
    var erroConsumoEdicao by remember { mutableStateOf<String?>(null) }
    var saldoEdicao by remember { mutableStateOf("") }
    var custoCreditoEdicao by remember { mutableStateOf(TextFieldValue("")) }
    var erroSaldoEdicao by remember { mutableStateOf<String?>(null) }

    fun aviso(mensagem: String) {
        Toast.makeText(contexto, mensagem, Toast.LENGTH_SHORT).show()
    }

    fun abrirCusto(dataPadrao: LocalDate? = null) {
        custoValor = TextFieldValue("")
        custoDescricao = ""
        custoCreditos = ""
        custoPainelOpcao = ""
        custoPainelCustom = ""
        custoErro = null
        custoData = dataPadrao ?: if (hoje.year == ano && hoje.monthValue == mes) hoje
        else LocalDate.of(ano, mes, 1)
        mostrarCusto = true
    }

    fun salvarCusto() {
        custoErro = null
        val cents = parseCentavos(custoValor.text)
        if (cents <= 0L) {
            custoErro = "Informe o valor investido."
            return
        }
        val painelFinal = if (custoPainelOpcao == "Personalizado")
            custoPainelCustom.trim() else custoPainelOpcao
        if (custoPainelOpcao == "Personalizado" && painelFinal.isBlank()) {
            custoErro = "Informe o nome do painel."
            return
        }
        val creditos = custoCreditos.toIntOrNull()?.coerceAtLeast(0) ?: 0
        repositorio.adicionarCusto(
            Custo(
                data = custoData,
                valorCentavos = cents,
                descricao = custoDescricao.trim(),
                painel = painelFinal,
                creditos = creditos
            )
        )
        mes = custoData.monthValue
        ano = custoData.year
        refreshKey += 1
        mostrarCusto = false
        aviso("Custo adicionado")
    }

    fun abrirGanho() {
        ganhoValor = TextFieldValue("")
        ganhoDescricao = ""
        ganhoErro = null
        mostrarGanho = true
    }

    fun salvarGanho() {
        ganhoErro = null
        val cents = parseCentavos(ganhoValor.text)
        if (cents <= 0L) {
            ganhoErro = "Informe o valor do ganho."
            return
        }
        repositorio.adicionarGanhoExtra(
            GanhoExtra(
                data = diaDiario,
                valorCentavos = cents,
                descricao = ganhoDescricao.trim()
            )
        )
        refreshKey += 1
        mostrarGanho = false
        aviso("Ganho extra adicionado")
    }

    val aReceberMes = clientes
        .filter { it.vencimento.year == ano && it.vencimento.monthValue == mes }
        .sumOf { it.valorCentavos }
    val recebimentosDoMes = pagamentos.filter {
        it.pagamento.data.year == ano &&
            it.pagamento.data.monthValue == mes &&
            !it.pagamento.data.isAfter(hoje)
    }
    val recebidoMes = recebimentosDoMes.sumOf { it.pagamento.valorCentavos }
    val ganhosDoMes = ganhos
        .filter {
            it.data.year == ano && it.data.monthValue == mes &&
                !it.data.isAfter(hoje)
        }
    val ganhosMes = ganhosDoMes.sumOf { it.valorCentavos }
    val receitaMes = recebidoMes + ganhosMes
    val atrasoHoje = clientes
        .filter { statusEfetivo(it, hoje) == "vencido" }
        .sumOf { it.valorCentavos }
    val custosDoMes = custos
        .filter { it.data.year == ano && it.data.monthValue == mes }
        .sortedByDescending { it.data }
    val custoMes = custosDoMes.sumOf { it.valorCentavos }
    val consumosDoMes = consumos
        .filter { it.data.year == ano && it.data.monthValue == mes }
    val custoCreditosMes = custoDosCreditos(consumosDoMes, custosCreditoPorPainel)
    val custosTotaisMes = custoMes + custoCreditosMes
    val creditosMes = custosDoMes.sumOf { it.creditos } +
        ajustes.filter {
            it.tipo == "adquiridos" &&
                it.data.year == ano && it.data.monthValue == mes
        }.sumOf { it.creditos }
    val creditosConsumidosMes = consumosDoMes.sumOf { it.creditos } +
        ajustes.filter {
            it.tipo == "consumidos" &&
                it.data.year == ano && it.data.monthValue == mes
        }.sumOf { it.creditos }
    val liquidoAtual = receitaMes - custosTotaisMes
    val liquidoPossivel = receitaMes + aReceberMes + atrasoHoje - custosTotaisMes
    val clientesDoMes = clientes.filter {
        it.vencimento.year == ano && it.vencimento.monthValue == mes
    }
    val creditosPrevistosMes = clientesDoMes.sumOf { it.creditos }
    val pontosPrevistosMes = clientesDoMes.sumOf { it.pontos }
    val despesaCreditosPrevistaMes = clientesDoMes.sumOf { cliente ->
        cliente.creditos.toLong() *
            (custosCreditoPorPainel[cliente.painel.trim().lowercase()] ?: 0L)
    }
    val receitaLiquidaAReceber = aReceberMes - despesaCreditosPrevistaMes

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 16.dp, top = 13.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVoltar) {
                Icon(
                    Icons.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                "Relatório",
                modifier = Modifier.weight(1f),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
            Segmentado(
                opcoes = listOf(
                    "diario" to "Diário",
                    "mensal" to "Mensal",
                    "anual" to "Anual",
                    "comparar" to "Comparar"
                ),
                selecionado = aba,
                onSelecionar = { aba = it }
            )
        }
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp)
        ) {
            when (aba) {
                "mensal" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (mes == 1) { mes = 12; ano -= 1 } else mes -= 1
                    }
                ) {
                    Icon(
                        Icons.Outlined.ChevronLeft,
                        contentDescription = "Mês anterior",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    rotuloMesAno(mes, ano),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = {
                        if (mes == 12) { mes = 1; ano += 1 } else mes += 1
                    }
                ) {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = "Próximo mês",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaGrande,
                color = VerdeProfundo
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "TOTAL A RECEBER NO MÊS",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        formatarMoeda(aReceberMes),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        color = Color.White
                    )
                    Text(
                        "Vencimentos do mês selecionado",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResumoValor(
                    rotulo = "Receita até hoje",
                    valor = receitaMes,
                    sufixo = "no mês (com extras)",
                    cor = corSucesso(),
                    modifier = Modifier.weight(1f)
                )
                ResumoValor(
                    rotulo = "Em atraso",
                    valor = atrasoHoje,
                    sufixo = "hoje",
                    cor = corAtraso(),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaGrande,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(35.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "DESPESAS DO MÊS",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            formatarMoeda(custosTotaisMes),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            "Custos de recargas + custo dos créditos",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Recargas ${formatarMoeda(custoMes)} · Créditos ${formatarMoeda(custoCreditosMes)}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { abrirCusto() },
                        modifier = Modifier.height(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 10.dp, vertical = 0.dp
                        )
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Adicionar", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaGrande,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "CRÉDITOS DO MÊS",
                            modifier = Modifier.weight(1f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "saldo por painel no Diário",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinhaCreditos("Créditos adquiridos", creditosMes)
                    Divisor()
                    LinhaCreditos("Créditos consumidos", creditosConsumidosMes)
                    Divisor()
                    LinhaCreditos(
                        "Balanço do mês",
                        creditosMes - creditosConsumidosMes,
                        destaque = true
                    )
                    Divisor()
                    LinhaCreditos(
                        "Soma dos saldos por painel",
                        totalSaldosPaineis,
                        destaque = true
                    )
                    Divisor()
                    LinhaCreditos("Créditos previstos", creditosPrevistosMes)
                    Divisor()
                    LinhaCreditos("Pontos previstos", pontosPrevistosMes, sufixo = "pts")
                    Divisor()
                    LinhaResumo("Despesa prevista em créditos", despesaCreditosPrevistaMes)
                    Divisor()
                    LinhaResumo("Já gastos até hoje", custoCreditosMes)
                    Text(
                        "Base: créditos × meses de renovação × custo do crédito. Pontos são informativos.",
                        modifier = Modifier.padding(bottom = 8.dp, top = 2.dp),
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Resultado do mês",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResultadoValor(
                    rotulo = "Líquido atual",
                    valor = liquidoAtual,
                    descricao = "Recebido − custos",
                    modifier = Modifier.weight(1f)
                )
                ResultadoValor(
                    rotulo = "Possível líquido do mês",
                    valor = liquidoPossivel,
                    descricao = "Recebido + a receber + atrasos − custos",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Receita a receber",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)) {
                    LinhaResumo("Bruta a receber", aReceberMes)
                    Divisor()
                    LinhaResumo("Líquida a receber", receitaLiquidaAReceber)
                    Text(
                        "A líquida desconta a despesa prevista em créditos do mês.",
                        modifier = Modifier.padding(bottom = 8.dp),
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "Receita já recebida",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)) {
                    LinhaResumo("Bruta já recebida", receitaMes)
                    Divisor()
                    LinhaResumo("Ganhos extras incluídos", ganhosMes)
                    Divisor()
                    LinhaResumo("Líquida já recebida", liquidoAtual)
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Custos de recargas lançados",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${custosDoMes.size} ${if (custosDoMes.size == 1) "lançamento" else "lançamentos"}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))

            if (custosDoMes.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FormaMedia,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "Nenhum custo lançado neste mês.",
                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FormaMedia,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        custosDoMes.forEach { custo ->
                            val detalhe = buildList {
                                add(formatarData(custo.data))
                                if (custo.painel.isNotBlank()) add(custo.painel)
                                if (custo.creditos > 0) add("${custo.creditos} créditos")
                            }.joinToString(" · ")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        custo.descricao.ifBlank { "Custo de recarga" },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        detalhe,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    formatarMoeda(custo.valorCentavos),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { custoParaExcluir = custo },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Excluir custo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Recebimentos do mês",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${recebimentosDoMes.size} ${if (recebimentosDoMes.size == 1) "pagamento" else "pagamentos"}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))

            if (recebimentosDoMes.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FormaMedia,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "Nenhum pagamento em ${rotuloMesAno(mes, ano).lowercase()}.",
                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FormaMedia,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        recebimentosDoMes.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Avatar(item.cliente.nome, tamanho = 32.dp, fonte = 10.5.sp)
                                Spacer(Modifier.width(9.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.cliente.nome,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        formatarData(item.pagamento.data) +
                                            if (item.pagamento.descontoCentavos > 0)
                                                " · desconto ${formatarMoeda(item.pagamento.descontoCentavos)}"
                                            else "",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    formatarMoeda(item.pagamento.valorCentavos),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "O líquido atual usa o recebido no mês menos os custos. O possível líquido considera também os vencimentos do mês e os atrasos, sem garantia de recebimento.",
                fontSize = 9.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
                }
                "diario" -> ConteudoDiario(
                    dia = diaDiario,
                    hoje = hoje,
                    onDiaAnterior = { diaDiarioEpoch -= 1 },
                    onProximoDia = { diaDiarioEpoch += 1 },
                    onIrHoje = { diaDiarioEpoch = hoje.toEpochDay() },
                    pagamentos = pagamentos,
                    custos = custos,
                    consumos = consumos,
                    clientes = clientes,
                    custosCredito = custosCreditoPorPainel,
                    ganhos = ganhos,
                    paineisCreditos = paineisCreditos,
                    onEditarPainel = { item ->
                        painelEdicao = item.painel
                        saldoEdicao = item.saldo.toString()
                        urlEdicao = urlsPaineis[item.painel.trim().lowercase()] ?: ""
                        val custo = custosCreditoPorPainel[item.painel.trim().lowercase()] ?: 0L
                        val custoTexto = formatarValorEntrada(custo.toString())
                        custoCreditoEdicao = TextFieldValue(
                            custoTexto,
                            selection = TextRange(custoTexto.length)
                        )
                        erroSaldoEdicao = null
                    },
                    onAdicionarCreditosPainel = { item ->
                        painelCreditosAdd = item.painel
                        creditosAddTexto = ""
                        erroCreditosAdd = null
                    },
                    onAdicionarPainel = {
                        novoPainelNome = ""
                        novoPainelUrl = ""
                        erroNovoPainel = null
                        mostrarAdicionarPainel = true
                    },
                    onAdicionarCusto = { abrirCusto(diaDiario) },
                    onExcluirCusto = { custoParaExcluir = it },
                    onEditarConsumo = { consumo ->
                        consumoEdicao = consumo
                        consumoCreditosEdicao = consumo.creditos.toString()
                        erroConsumoEdicao = null
                    },
                    onAdicionarGanho = { abrirGanho() },
                    onExcluirGanho = { ganhoParaExcluir = it }
                )
                "anual" -> ConteudoAnual(
                    ano = anoAnual,
                    onAnoAnterior = { anoAnual -= 1 },
                    onProximoAno = { anoAnual += 1 },
                    clientes = clientes,
                    pagamentos = pagamentos,
                    custos = custos,
                    consumos = consumos,
                    ajustes = ajustes,
                    custosCredito = custosCreditoPorPainel,
                    ganhos = ganhos,
                    totalSaldosPaineis = totalSaldosPaineis,
                    hoje = hoje
                )
                else -> ConteudoComparacao(
                    mesA = compMesA,
                    anoA = compAnoA,
                    mesB = compMesB,
                    anoB = compAnoB,
                    onAnteriorA = {
                        if (compMesA == 1) { compMesA = 12; compAnoA -= 1 } else compMesA -= 1
                    },
                    onProximoA = {
                        if (compMesA == 12) { compMesA = 1; compAnoA += 1 } else compMesA += 1
                    },
                    onAnteriorB = {
                        if (compMesB == 1) { compMesB = 12; compAnoB -= 1 } else compMesB -= 1
                    },
                    onProximoB = {
                        if (compMesB == 12) { compMesB = 1; compAnoB += 1 } else compMesB += 1
                    },
                    clientes = clientes,
                    pagamentos = pagamentos,
                    custos = custos,
                    consumos = consumos,
                    custosCredito = custosCreditoPorPainel,
                    ganhos = ganhos,
                    hoje = hoje
                )
            }
        }
    }

    if (mostrarCusto) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { mostrarCusto = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
            ) {
                CabecalhoFolha("Adicionar custo", { mostrarCusto = false })
                Text(
                    "Valor investido em recargas neste mês.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(14.dp))
                TituloCampo("Valor investido")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = custoValor,
                    onValueChange = { novo ->
                        val digitos = somenteDigitos(novo.text).take(9)
                        val formatado = formatarValorEntrada(digitos)
                        custoValor = TextFieldValue(
                            formatado,
                            selection = TextRange(formatado.length)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("0,00", fontSize = 13.sp) },
                    leadingIcon = {
                        Text(
                            "R$",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = FormaMedia,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Verde,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )

                Spacer(Modifier.height(14.dp))
                TituloCampo("Créditos adquiridos")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = custoCreditos,
                    onValueChange = { custoCreditos = somenteDigitos(it).take(9) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("0", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = FormaMedia,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Verde,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
                Text(
                    "Quantidade personalizada de créditos.",
                    modifier = Modifier.padding(top = 5.dp),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(14.dp))
                TituloCampo("Painel")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    opcoesPainelCusto.forEach { opcao ->
                        val ativo = custoPainelOpcao == opcao
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    custoPainelOpcao = if (ativo) "" else opcao
                                },
                            shape = CircleShape,
                            color = if (ativo) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (ativo) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Text(
                                opcao,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (ativo) Color.White
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (custoPainelOpcao == "Personalizado") {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = custoPainelCustom,
                        onValueChange = { custoPainelCustom = it.take(30) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nome do painel", fontSize = 11.sp) },
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                }
                val painelEscolhido = if (custoPainelOpcao == "Personalizado")
                    custoPainelCustom.trim() else custoPainelOpcao
                val creditosInformados = custoCreditos.toIntOrNull()?.coerceAtLeast(0) ?: 0
                val saldoAtual = if (painelEscolhido.isBlank()) 0 else saldoDoPainel(painelEscolhido)
                Text(
                    when {
                        custoPainelOpcao == "Personalizado" && painelEscolhido.isBlank() ->
                            "Informe o nome do painel para ver o saldo de créditos."
                        painelEscolhido.isBlank() ->
                            "Opcional — toque em um painel para vincular o custo."
                        creditosInformados > 0 ->
                            "Saldo de $painelEscolhido: $saldoAtual créditos → após esta recarga: ${saldoAtual + creditosInformados}"
                        else ->
                            "Saldo de $painelEscolhido: $saldoAtual créditos"
                    },
                    modifier = Modifier.padding(top = 5.dp),
                    fontSize = 10.5.sp,
                    fontWeight = if (painelEscolhido.isBlank()) FontWeight.Normal
                    else FontWeight.SemiBold,
                    color = if (painelEscolhido.isBlank())
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.height(14.dp))
                TituloCampo("Data")
                Spacer(Modifier.height(6.dp))
                CampoData(data = custoData, onClick = { mostrarDatePicker = true })

                Spacer(Modifier.height(14.dp))
                TituloCampo("Descrição (opcional)")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = custoDescricao,
                    onValueChange = { custoDescricao = it.take(60) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Ex.: recarga de créditos", fontSize = 13.sp) },
                    singleLine = true,
                    shape = FormaMedia,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Verde,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )

                if (custoErro != null) {
                    Spacer(Modifier.height(10.dp))
                    ErroTexto(custoErro!!)
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { salvarCusto() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Salvar custo", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    if (mostrarDatePicker) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = custoData
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { millis ->
                        custoData = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                    }
                    mostrarDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) {
                    Text("Cancelar")
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            DatePicker(state = estado)
        }
    }

    custoParaExcluir?.let { custo ->
        AlertDialog(
            onDismissRequest = { custoParaExcluir = null },
            title = { Text("Excluir custo?") },
            text = {
                Text(
                    "${formatarMoeda(custo.valorCentavos)} de ${formatarData(custo.data)} serão removidos do relatório."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    repositorio.excluirCusto(custo.id)
                    custoParaExcluir = null
                    refreshKey += 1
                    aviso("Custo excluído")
                }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { custoParaExcluir = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    painelEdicao?.let { painel ->
        val saldoAtual = paineisCreditos
            .firstOrNull { it.painel.equals(painel, ignoreCase = true) }?.saldo ?: 0
        AlertDialog(
            onDismissRequest = { painelEdicao = null },
            title = { Text("Editar créditos") },
            text = {
                Column {
                    Text(
                        "Painel $painel · saldo atual $saldoAtual créditos",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = saldoEdicao,
                        onValueChange = { novo ->
                            if (novo.length <= 10 &&
                                (novo.isEmpty() || novo == "-" || novo.matches(Regex("-?\\d+")))
                            ) {
                                saldoEdicao = novo
                                erroSaldoEdicao = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Saldo atual (créditos)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = custoCreditoEdicao,
                        onValueChange = { novo ->
                            val digitos = somenteDigitos(novo.text).take(9)
                            val formatado = formatarValorEntrada(digitos)
                            custoCreditoEdicao = TextFieldValue(
                                formatado,
                                selection = TextRange(formatado.length)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Custo por 1 crédito", fontSize = 11.sp) },
                        leadingIcon = {
                            Text(
                                "R$",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Text(
                        "Esse valor é multiplicado pelos créditos consumidos nas renovações e entra nas despesas.",
                        modifier = Modifier.padding(top = 5.dp),
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = urlEdicao,
                        onValueChange = { novo ->
                            urlEdicao = novo.take(500)
                            erroSaldoEdicao = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Endereço do painel (URL)", fontSize = 11.sp) },
                        placeholder = { Text("https://site-do-painel.com", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Text(
                        "Esse endereço abre o site do painel ao tocar no nome do painel na tela inicial.",
                        modifier = Modifier.padding(top = 5.dp),
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (erroSaldoEdicao != null) {
                        Text(
                            erroSaldoEdicao!!,
                            modifier = Modifier.padding(top = 4.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val saldoFinal = saldoEdicao.trim().toIntOrNull()
                        if (saldoFinal == null) {
                            erroSaldoEdicao = "Informe um saldo válido."
                        } else {
                            val custoAnterior =
                                custosCreditoPorPainel[painel.trim().lowercase()] ?: 0L
                            val urlAnterior =
                                urlsPaineis[painel.trim().lowercase()] ?: ""
                            val custoCredito = parseCentavos(custoCreditoEdicao.text)
                            val urlFinal = normalizarUrl(urlEdicao)
                            repositorio.salvarPainel(painel, custoCredito, urlFinal)
                            val delta = repositorio.ajustarSaldoCreditos(
                                painel,
                                saldoFinal,
                                diaDiario
                            )
                            painelEdicao = null
                            refreshKey += 1
                            aviso(
                                if (delta == 0 &&
                                    custoAnterior == custoCredito &&
                                    urlAnterior == urlFinal
                                ) {
                                    "Painel mantido"
                                } else {
                                    "Painel $painel atualizado"
                                }
                            )
                        }
                    }
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { painelEdicao = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    painelCreditosAdd?.let { painel ->
        val adquiridosAtuais = paineisCreditos
            .firstOrNull { it.painel.equals(painel, ignoreCase = true) }?.adquiridos ?: 0
        AlertDialog(
            onDismissRequest = { painelCreditosAdd = null },
            title = { Text("Adicionar créditos") },
            text = {
                Column {
                    Text(
                        "Painel $painel · $adquiridosAtuais adquiridos",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = creditosAddTexto,
                        onValueChange = { novo ->
                            creditosAddTexto = somenteDigitos(novo).take(9)
                            erroCreditosAdd = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Créditos a adicionar", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Text(
                        "Os créditos serão somados ao total de adquiridos do painel.",
                        modifier = Modifier.padding(top = 5.dp),
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (erroCreditosAdd != null) {
                        Text(
                            erroCreditosAdd!!,
                            modifier = Modifier.padding(top = 4.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val quantidade = creditosAddTexto.toIntOrNull()
                        if (quantidade == null || quantidade <= 0) {
                            erroCreditosAdd = "Informe uma quantidade maior que zero."
                        } else {
                            repositorio.adicionarCreditosAdquiridos(
                                painel,
                                quantidade,
                                diaDiario
                            )
                            painelCreditosAdd = null
                            refreshKey += 1
                            aviso("$quantidade créditos adicionados em $painel")
                        }
                    }
                ) {
                    Text("Adicionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { painelCreditosAdd = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    if (mostrarAdicionarPainel) {
        AlertDialog(
            onDismissRequest = { mostrarAdicionarPainel = false },
            title = { Text("Adicionar painel") },
            text = {
                Column {
                    Text(
                        "Crie um painel para controlar os créditos e abrir o site dele pela tela inicial.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = novoPainelNome,
                        onValueChange = { novo ->
                            novoPainelNome = novo.take(60)
                            erroNovoPainel = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nome do painel", fontSize = 11.sp) },
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = novoPainelUrl,
                        onValueChange = {
                            novoPainelUrl = it.take(500)
                            erroNovoPainel = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Endereço do painel (URL)", fontSize = 11.sp) },
                        placeholder = { Text("https://site-do-painel.com", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Text(
                        "O endereço abre o site ao tocar no nome do painel na tela inicial.",
                        modifier = Modifier.padding(top = 5.dp),
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (erroNovoPainel != null) {
                        Text(
                            erroNovoPainel!!,
                            modifier = Modifier.padding(top = 5.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val nome = novoPainelNome.trim()
                        when {
                            nome.isEmpty() -> erroNovoPainel = "Informe o nome do painel."
                            paineisCreditos.any { it.painel.equals(nome, ignoreCase = true) } ->
                                erroNovoPainel = "Este painel já existe."
                            else -> {
                                repositorio.salvarPainel(
                                    nome,
                                    0L,
                                    normalizarUrl(novoPainelUrl)
                                )
                                mostrarAdicionarPainel = false
                                refreshKey += 1
                                aviso("Painel $nome adicionado")
                            }
                        }
                    }
                ) {
                    Text("Adicionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarAdicionarPainel = false }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    if (mostrarGanho) {
        AlertDialog(
            onDismissRequest = { mostrarGanho = false },
            title = { Text("Adicionar ganho extra") },
            text = {
                Column {
                    Text(
                        "Dia ${formatarData(diaDiario)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ganhoValor,
                        onValueChange = { novo ->
                            val digitos = somenteDigitos(novo.text).take(9)
                            val formatado = formatarValorEntrada(digitos)
                            ganhoValor = TextFieldValue(
                                formatado,
                                selection = TextRange(formatado.length)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Valor", fontSize = 11.sp) },
                        leadingIcon = {
                            Text(
                                "R$",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ganhoDescricao,
                        onValueChange = { ganhoDescricao = it.take(60) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Descrição (opcional)", fontSize = 11.sp) },
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    if (ganhoErro != null) {
                        Text(
                            ganhoErro!!,
                            modifier = Modifier.padding(top = 4.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { salvarGanho() }) {
                    Text("Adicionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarGanho = false }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    ganhoParaExcluir?.let { ganho ->
        AlertDialog(
            onDismissRequest = { ganhoParaExcluir = null },
            title = { Text("Excluir ganho extra?") },
            text = {
                Text(
                    "${formatarMoeda(ganho.valorCentavos)} de ${formatarData(ganho.data)} serão removidos da receita."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        repositorio.excluirGanhoExtra(ganho.id)
                        ganhoParaExcluir = null
                        refreshKey += 1
                        aviso("Ganho extra excluído")
                    }
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { ganhoParaExcluir = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    consumoEdicao?.let { consumo ->
        val cliente = clientes.firstOrNull { it.id == consumo.clienteId }
        AlertDialog(
            onDismissRequest = { consumoEdicao = null },
            title = { Text("Editar consumo de créditos") },
            text = {
                Column {
                    Text(
                        "${cliente?.nome ?: "Cliente"} · ${consumo.painel}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = consumoCreditosEdicao,
                        onValueChange = { novo ->
                            consumoCreditosEdicao = somenteDigitos(novo).take(9)
                            erroConsumoEdicao = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Créditos consumidos", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = FormaMedia,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Verde,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                    Text(
                        "Use 0 para remover este consumo do cálculo. O saldo do painel e a despesa serão atualizados.",
                        modifier = Modifier.padding(top = 5.dp),
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (erroConsumoEdicao != null) {
                        Text(
                            erroConsumoEdicao!!,
                            modifier = Modifier.padding(top = 4.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val novo = consumoCreditosEdicao.toIntOrNull()
                        if (novo == null || novo < 0) {
                            erroConsumoEdicao = "Informe um número válido."
                        } else {
                            repositorio.atualizarConsumoCreditos(consumo.id, novo)
                            consumoEdicao = null
                            refreshKey += 1
                            aviso(
                                if (novo == 0) "Consumo removido"
                                else "Consumo de créditos atualizado"
                            )
                        }
                    }
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { consumoEdicao = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun ConteudoDiario(
    dia: LocalDate,
    hoje: LocalDate,
    onDiaAnterior: () -> Unit,
    onProximoDia: () -> Unit,
    onIrHoje: () -> Unit,
    pagamentos: List<PagamentoComCliente>,
    custos: List<Custo>,
    consumos: List<ConsumoCredito>,
    clientes: List<Cliente>,
    custosCredito: Map<String, Long>,
    ganhos: List<GanhoExtra>,
    paineisCreditos: List<SaldoCredito>,
    onEditarPainel: (SaldoCredito) -> Unit,
    onAdicionarCreditosPainel: (SaldoCredito) -> Unit,
    onAdicionarPainel: () -> Unit,
    onAdicionarCusto: () -> Unit,
    onExcluirCusto: (Custo) -> Unit,
    onEditarConsumo: (ConsumoCredito) -> Unit,
    onAdicionarGanho: () -> Unit,
    onExcluirGanho: (GanhoExtra) -> Unit
) {
    val recebimentosDia = pagamentos
        .filter { it.pagamento.data == dia }
        .sortedByDescending { it.pagamento.id }
    val recebidoDia = recebimentosDia.sumOf { it.pagamento.valorCentavos }
    val custosDia = custos
        .filter { it.data == dia }
        .sortedByDescending { it.id }
    val consumosDia = consumos
        .filter { it.data == dia }
        .sortedByDescending { it.id }
    val ganhosDia = ganhos
        .filter { it.data == dia }
        .sortedByDescending { it.id }
    val ganhosDiaTotal = ganhosDia.sumOf { it.valorCentavos }
    val receitaDia = recebidoDia + ganhosDiaTotal
    val despesaManualDia = custosDia.sumOf { it.valorCentavos }
    val custoCreditosDia = custoDosCreditos(consumosDia, custosCredito)
    val despesaDia = despesaManualDia + custoCreditosDia
    val brutoDia = receitaDia - despesaManualDia
    val liquidoDia = receitaDia - despesaDia
    val ehHoje = dia == hoje

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDiaAnterior) {
                Icon(
                    Icons.Outlined.ChevronLeft,
                    contentDescription = "Dia anterior",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    formatarData(dia),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (ehHoje) {
                    Text(
                        "Hoje",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = corSucesso()
                    )
                }
            }
            IconButton(onClick = onProximoDia) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Próximo dia",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!ehHoje) {
            TextButton(
                onClick = onIrHoje,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Ir para hoje", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(6.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaGrande,
            color = VerdeProfundo
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        if (ehHoje) "LÍQUIDO DE HOJE" else "LÍQUIDO DO DIA",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    formatarMoeda(liquidoDia),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                    color = if (liquidoDia >= 0) Color.White else Color(0xFFFCA5A5)
                )
                Text(
                    "Receita ${formatarMoeda(receitaDia)} − despesas ${formatarMoeda(despesaDia)}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResumoValor(
                rotulo = "Despesa do dia",
                valor = despesaDia,
                sufixo = "custos do dia",
                cor = corAtraso(),
                modifier = Modifier.weight(1f)
            )
            ResultadoValor(
                rotulo = if (ehHoje) "Receita de hoje" else "Receita do dia",
                valor = receitaDia,
                descricao = "pagamentos + ganhos extras",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaMedia,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)) {
                LinhaResumo("Valor bruto (sem custo de créditos)", brutoDia)
                Divisor()
                LinhaResumo("Ganhos extras", ganhosDiaTotal)
                Divisor()
                LinhaResumo("Custo dos créditos", custoCreditosDia)
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaGrande,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "CRÉDITOS POR PAINEL",
                        modifier = Modifier.weight(1f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${paineisCreditos.sumOf { it.saldo }} disponíveis",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(2.dp))
                    IconButton(
                        onClick = onAdicionarPainel,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = "Adicionar painel",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    "Toque no lápis para ajustar saldo, custo e endereço. Use + para adicionar painel.",
                    modifier = Modifier.padding(top = 2.dp),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                paineisCreditos.forEachIndexed { index, item ->
                    if (index > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.painel,
                                    modifier = Modifier.weight(1f, fill = false),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(3.dp))
                                IconButton(
                                    onClick = { onAdicionarCreditosPainel(item) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Add,
                                        contentDescription = "Adicionar créditos em ${item.painel}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                buildList {
                                    add("${item.adquiridos} adquiridos")
                                    add("${item.consumidos} consumidos")
                                    if (item.ajustes != 0) add("${item.ajustes} ajustes")
                                }.joinToString(" · "),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            item.saldo.toString(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (item.saldo < 0) corAtraso()
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "créd.",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = { onEditarPainel(item) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Editar saldo de ${item.painel}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Recebimentos do dia",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${recebimentosDia.size} " +
                    if (recebimentosDia.size == 1) "pagamento" else "pagamentos",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))

        if (recebimentosDia.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "Nenhum pagamento neste dia.",
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    recebimentosDia.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(item.cliente.nome, tamanho = 32.dp, fonte = 10.5.sp)
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.cliente.nome,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    formatarData(item.pagamento.data) +
                                        if (item.pagamento.descontoCentavos > 0)
                                            " · desconto ${formatarMoeda(item.pagamento.descontoCentavos)}"
                                        else "",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatarMoeda(item.pagamento.valorCentavos),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Despesas do dia",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = onAdicionarCusto,
                modifier = Modifier.height(32.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 10.dp, vertical = 0.dp
                )
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Adicionar", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))

        if (custosDia.isEmpty() && consumosDia.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "Nenhuma despesa neste dia.",
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    consumosDia.forEach { consumo ->
                        val cliente = clientes.firstOrNull { it.id == consumo.clienteId }
                        val custoUnitario =
                            custosCredito[consumo.painel.trim().lowercase()] ?: 0L
                        val custo = consumo.creditos.toLong() * custoUnitario
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    cliente?.nome ?: "Créditos consumidos",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${consumo.painel} · ${consumo.creditos} créditos × " +
                                        formatarMoeda(custoUnitario),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatarMoeda(custo),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { onEditarConsumo(consumo) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = "Editar consumo de créditos",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (consumosDia.isNotEmpty() && custosDia.isNotEmpty()) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                    }
                    custosDia.forEach { custo ->
                        val detalhe = buildList {
                            add(formatarData(custo.data))
                            if (custo.painel.isNotBlank()) add(custo.painel)
                            if (custo.creditos > 0) add("${custo.creditos} créditos")
                        }.joinToString(" · ")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    custo.descricao.ifBlank { "Custo de recarga" },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    detalhe,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatarMoeda(custo.valorCentavos),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { onExcluirCusto(custo) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Excluir despesa",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onAdicionarGanho,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 10.dp, vertical = 0.dp
            )
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text("Adicionar ganho extra", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Ganhos extras",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${ganhosDia.size} " +
                    (if (ganhosDia.size == 1) "lançamento" else "lançamentos"),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))

        if (ganhosDia.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "Nenhum ganho extra neste dia.",
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    ganhosDia.forEach { ganho ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    ganho.descricao.ifBlank { "Ganho extra" },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    formatarData(ganho.data),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatarMoeda(ganho.valorCentavos),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = corSucesso()
                            )
                            IconButton(
                                onClick = { onExcluirGanho(ganho) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Excluir ganho extra",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Os valores do dia já entram no mensal e no anual. Líquido do dia = receita − despesas.",
            fontSize = 9.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConteudoAnual(
    ano: Int,
    onAnoAnterior: () -> Unit,
    onProximoAno: () -> Unit,
    clientes: List<Cliente>,
    pagamentos: List<PagamentoComCliente>,
    custos: List<Custo>,
    consumos: List<ConsumoCredito>,
    ajustes: List<AjusteCredito>,
    custosCredito: Map<String, Long>,
    ganhos: List<GanhoExtra>,
    totalSaldosPaineis: Int,
    hoje: LocalDate
) {
    val recebidoAno = pagamentos
        .filter { it.pagamento.data.year == ano && !it.pagamento.data.isAfter(hoje) }
        .sumOf { it.pagamento.valorCentavos }
    val ganhosAno = ganhos
        .filter { it.data.year == ano && !it.data.isAfter(hoje) }
        .sumOf { it.valorCentavos }
    val receitaAno = recebidoAno + ganhosAno
    val aReceberAno = clientes
        .filter { it.vencimento.year == ano }
        .sumOf { it.valorCentavos }
    val custosAno = custos
        .filter { it.data.year == ano && !it.data.isAfter(hoje) }
        .sumOf { it.valorCentavos }
    val atrasoAno = if (ano == hoje.year) {
        clientes.filter { statusEfetivo(it, hoje) == "vencido" }
            .sumOf { it.valorCentavos }
    } else 0L
    val consumosAno = consumos
        .filter { it.data.year == ano && !it.data.isAfter(hoje) }
    val custoCreditosAno = custoDosCreditos(consumosAno, custosCredito)
    val custosTotaisAno = custosAno + custoCreditosAno
    val liquidoAno = receitaAno - custosTotaisAno
    val possivelAno = receitaAno + aReceberAno + atrasoAno - custosTotaisAno
    val creditosAdquiridosAno = custos
        .filter { it.data.year == ano && !it.data.isAfter(hoje) }
        .sumOf { it.creditos } +
        ajustes.filter {
            it.tipo == "adquiridos" &&
                it.data.year == ano && !it.data.isAfter(hoje)
        }.sumOf { it.creditos }
    val creditosConsumidosAno = consumosAno.sumOf { it.creditos } +
        ajustes.filter {
            it.tipo == "consumidos" &&
                it.data.year == ano && !it.data.isAfter(hoje)
        }.sumOf { it.creditos }
    val clientesDoAno = clientes.filter { it.vencimento.year == ano }
    val creditosPrevistosAno = clientesDoAno.sumOf { it.creditos }
    val pontosPrevistosAno = clientesDoAno.sumOf { it.pontos }
    val despesaCreditosPrevistaAno = clientesDoAno.sumOf { cliente ->
        cliente.creditos.toLong() *
            (custosCredito[cliente.painel.trim().lowercase()] ?: 0L)
    }
    val receitaLiquidaAReceberAno = aReceberAno - despesaCreditosPrevistaAno

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onAnoAnterior) {
                Icon(
                    Icons.Outlined.ChevronLeft,
                    contentDescription = "Ano anterior",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                ano.toString(),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onProximoAno) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Próximo ano",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaGrande,
            color = VerdeProfundo
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text(
                    "POSSÍVEL LÍQUIDO NO ANO",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    formatarMoeda(possivelAno),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                    color = if (possivelAno >= 0) Color.White else Color(0xFFFCA5A5)
                )
                Text(
                    "Recebido + vencimentos do ano + atrasos − custos",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        ResultadoValor(
            rotulo = "Líquido até hoje",
            valor = liquidoAno,
            descricao = "Receita até hoje − custos",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))
        Text(
            "Receita a receber",
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaMedia,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)) {
                LinhaResumo("Bruta a receber", aReceberAno)
                Divisor()
                LinhaResumo("Líquida a receber", receitaLiquidaAReceberAno)
                if (ano == hoje.year) {
                    Divisor()
                    LinhaResumo("Em atraso hoje", atrasoAno)
                }
                Text(
                    "A líquida desconta a despesa prevista em créditos do ano.",
                    modifier = Modifier.padding(bottom = 8.dp, top = 2.dp),
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Receita já recebida",
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaMedia,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)) {
                LinhaResumo("Bruta já recebida", receitaAno)
                Divisor()
                LinhaResumo("Ganhos extras incluídos", ganhosAno)
                Divisor()
                LinhaResumo("Líquida já recebida", liquidoAno)
                Divisor()
                LinhaResumo("Custos de recargas", custosAno)
                Divisor()
                LinhaResumo("Custo dos créditos já gastos", custoCreditosAno)
                Divisor()
                LinhaResumo("Despesas do ano", custosTotaisAno)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Créditos do ano",
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaMedia,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)) {
                LinhaCreditos("Créditos adquiridos", creditosAdquiridosAno)
                Divisor()
                LinhaCreditos("Créditos consumidos", creditosConsumidosAno)
                Divisor()
                LinhaCreditos(
                    "Balanço do ano",
                    creditosAdquiridosAno - creditosConsumidosAno,
                    destaque = true
                )
                Divisor()
                LinhaCreditos(
                    "Soma dos saldos por painel",
                    totalSaldosPaineis,
                    destaque = true
                )
                Divisor()
                LinhaCreditos("Créditos previstos", creditosPrevistosAno)
                Divisor()
                LinhaCreditos("Pontos previstos", pontosPrevistosAno, sufixo = "pts")
                Divisor()
                LinhaResumo("Despesa prevista em créditos", despesaCreditosPrevistaAno)
                Divisor()
                LinhaResumo("Já gastos até hoje", custoCreditosAno)
                Text(
                    "Base: créditos × meses de renovação × custo do crédito. Pontos são informativos.",
                    modifier = Modifier.padding(bottom = 8.dp, top = 2.dp),
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "O possível no ano considera a receita até hoje, os vencimentos cadastrados no ano e os atrasos de hoje (quando o ano é o atual), menos os custos lançados até hoje.",
            fontSize = 9.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConteudoComparacao(
    mesA: Int,
    anoA: Int,
    mesB: Int,
    anoB: Int,
    onAnteriorA: () -> Unit,
    onProximoA: () -> Unit,
    onAnteriorB: () -> Unit,
    onProximoB: () -> Unit,
    clientes: List<Cliente>,
    pagamentos: List<PagamentoComCliente>,
    custos: List<Custo>,
    consumos: List<ConsumoCredito>,
    custosCredito: Map<String, Long>,
    ganhos: List<GanhoExtra>,
    hoje: LocalDate
) {
    fun totais(m: Int, a: Int): TotaisMes {
        val aReceber = clientes
            .filter { it.vencimento.year == a && it.vencimento.monthValue == m }
            .sumOf { it.valorCentavos }
        val recebido = pagamentos
            .filter {
                it.pagamento.data.year == a &&
                    it.pagamento.data.monthValue == m &&
                    !it.pagamento.data.isAfter(hoje)
            }
            .sumOf { it.pagamento.valorCentavos }
        val custosMes = custos
            .filter { it.data.year == a && it.data.monthValue == m }
            .sumOf { it.valorCentavos }
        val ganhosMes = ganhos
            .filter {
                it.data.year == a && it.data.monthValue == m &&
                    !it.data.isAfter(hoje)
            }
            .sumOf { it.valorCentavos }
        val receita = recebido + ganhosMes
        val custoCredito = custoDosCreditos(
            consumos.filter { it.data.year == a && it.data.monthValue == m },
            custosCredito
        )
        val custosTotais = custosMes + custoCredito
        return TotaisMes(
            aReceber = aReceber,
            recebido = recebido,
            ganhos = ganhosMes,
            receita = receita,
            custos = custosMes,
            custosCredito = custoCredito,
            liquido = receita - custosTotais,
            possivel = receita + aReceber - custosTotais
        )
    }

    val a = totais(mesA, anoA)
    val b = totais(mesB, anoB)
    val diferenca = a.liquido - b.liquido

    Column {
        Text(
            "Comparar meses",
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeletorMesComparacao(
                rotulo = "Mês A",
                mes = mesA,
                ano = anoA,
                onAnterior = onAnteriorA,
                onProximo = onProximoA,
                modifier = Modifier.weight(1f)
            )
            SeletorMesComparacao(
                rotulo = "Mês B",
                mes = mesB,
                ano = anoB,
                onAnterior = onAnteriorB,
                onProximo = onProximoB,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaGrande,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("", modifier = Modifier.weight(1.15f))
                    Text(
                        "%02d/%d".format(mesA, anoA),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "%02d/%d".format(mesB, anoB),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Divisor()
                LinhaComparacao("A receber", a.aReceber, b.aReceber)
                LinhaComparacao("Recebido", a.recebido, b.recebido)
                LinhaComparacao("Ganhos extras", a.ganhos, b.ganhos)
                LinhaComparacao("Receita", a.receita, b.receita)
                LinhaComparacao("Custos recargas", a.custos, b.custos)
                LinhaComparacao("Custo créditos", a.custosCredito, b.custosCredito)
                LinhaComparacao("Líquido", a.liquido, b.liquido)
                LinhaComparacao("Possível", a.possivel, b.possivel)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Diferença de líquido (A − B): ${formatarMoeda(diferenca)}",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (diferenca >= 0) corSucesso() else corAtraso()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "O possível de cada mês é receita + a receber − custos; não inclui atrasos.",
            fontSize = 9.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SeletorMesComparacao(
    rotulo: String,
    mes: Int,
    ano: Int,
    onAnterior: () -> Unit,
    onProximo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = FormaMedia,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)) {
            Text(
                rotulo,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onAnterior,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Outlined.ChevronLeft,
                        contentDescription = "Mês anterior",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "%02d/%d".format(mes, ano),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onProximo,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = "Próximo mês",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LinhaCreditos(
    rotulo: String,
    valor: Int,
    destaque: Boolean = false,
    sufixo: String = "créd."
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            rotulo,
            modifier = Modifier.weight(1f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            valor.toString(),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (destaque) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(3.dp))
        Text(
            sufixo,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LinhaResumo(rotulo: String, valor: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            rotulo,
            modifier = Modifier.weight(1f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            formatarMoeda(valor),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LinhaComparacao(rotulo: String, valorA: Long, valorB: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            rotulo,
            modifier = Modifier.weight(1.15f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            formatarMoeda(valorA),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            formatarMoeda(valorB),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun Divisor() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline)
    )
}

private data class TotaisMes(
    val aReceber: Long,
    val recebido: Long,
    val ganhos: Long,
    val receita: Long,
    val custos: Long,
    val custosCredito: Long,
    val liquido: Long,
    val possivel: Long
)

@Composable
private fun ResumoValor(
    rotulo: String,
    valor: Long,
    sufixo: String,
    cor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = FormaGrande,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp)) {
            Text(
                rotulo.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                formatarMoeda(valor),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sufixo,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ResultadoValor(
    rotulo: String,
    valor: Long,
    descricao: String,
    modifier: Modifier = Modifier
) {
    val cor = if (valor >= 0) corSucesso() else corAtraso()
    Surface(
        modifier = modifier,
        shape = FormaGrande,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp)) {
            Text(
                rotulo.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                formatarMoeda(valor),
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                descricao,
                fontSize = 9.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
