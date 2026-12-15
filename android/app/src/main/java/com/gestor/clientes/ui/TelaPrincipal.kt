package com.gestor.clientes.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestor.clientes.R
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.util.abrirUrlNoNavegador
import com.gestor.clientes.util.formatarMoeda
import com.gestor.clientes.util.formatarTelefone
import com.gestor.clientes.util.infoVencimento
import com.gestor.clientes.util.normalizarParaBusca
import com.gestor.clientes.util.somenteDigitos
import com.gestor.clientes.util.statusEfetivo
import java.time.LocalDate

@Composable
fun TelaPrincipal(
    clientes: List<Cliente>,
    urlsPaineis: Map<String, String>,
    modoSelecao: Boolean,
    selecionados: Set<Long>,
    filtro: String,
    onFiltro: (String) -> Unit,
    pagina: Int,
    onPagina: (Int) -> Unit,
    clientesPorPagina: Int,
    onClientesPorPagina: (Int) -> Unit,
    tema: String,
    onAlternarTema: () -> Unit,
    onAjustes: () -> Unit,
    onRelatorio: () -> Unit,
    onNovoCliente: () -> Unit,
    onAbrirCliente: (Long) -> Unit,
    onWhatsApp: (Cliente) -> Unit,
    onEntrarSelecao: () -> Unit,
    onSairSelecao: () -> Unit,
    onAlternarSelecionado: (Long) -> Unit,
    onSelecionarTodos: (List<Long>) -> Unit,
    onEnviarMassa: () -> Unit,
    onExcluirSelecionados: () -> Unit
) {
    val hoje = LocalDate.now()
    val contexto = LocalContext.current
    fun mudarFiltro(novo: String) {
        onFiltro(novo)
        onPagina(1)
    }
    fun abrirSitePainel(painel: String) {
        val url = urlsPaineis[painel.trim().lowercase()].orEmpty()
        if (url.isBlank()) {
            Toast.makeText(
                contexto,
                "Endereço do painel não configurado. Edite em Relatório → Créditos por painel.",
                Toast.LENGTH_LONG
            ).show()
        } else if (!abrirUrlNoNavegador(contexto, url)) {
            Toast.makeText(
                contexto,
                "Não foi possível abrir o endereço do painel.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    var busca by rememberSaveable { mutableStateOf("") }
    var ordem by rememberSaveable { mutableStateOf("vencimento") }
    var confirmarExclusaoLote by remember { mutableStateOf(false) }
    val escuro = temaEscuro()

    val ativos = clientes.count { statusEfetivo(it, hoje) == "ativo" }
    val vencidos = clientes.size - ativos
    val vencendoHoje = clientes.filter { it.vencimento == hoje }
    val totalHoje = vencendoHoje.sumOf { it.valorCentavos }
    val atraso = clientes.filter { statusEfetivo(it, hoje) == "vencido" }
        .sumOf { it.valorCentavos }

    val termo = busca.trim()
    val digitosBusca = somenteDigitos(termo)
    val termoNormalizado = normalizarParaBusca(termo)
    val palavrasBusca = termoNormalizado.split(" ").filter { it.isNotBlank() }
    val termoSemEspacos = termoNormalizado.replace(" ", "")
    val comparador = when (ordem) {
        "nome" -> compareBy<Cliente> { it.nome.lowercase() }
            .thenBy { it.vencimento }
        "painel" -> compareBy<Cliente> {
            if (it.painel.isBlank()) 1 else 0
        }
        .thenBy { it.painel.lowercase() }
        .thenBy { it.nome.lowercase() }
        else -> compareBy<Cliente> { it.vencimento }
            .thenBy { it.nome.lowercase() }
    }
    val filtrados = clientes
        .filter { c ->
            val st = statusEfetivo(c, hoje)
            val combinaFiltro = when (filtro) {
                "todos" -> true
                "hoje" -> c.vencimento == hoje
                else -> filtro == st
            }
            val nomeNormalizado = normalizarParaBusca(c.nome)
            val nomeSemEspacos = nomeNormalizado.replace(" ", "")
            val combinaNome = termoNormalizado.isNotBlank() && (
                nomeNormalizado.contains(termoNormalizado) ||
                    (palavrasBusca.isNotEmpty() &&
                        palavrasBusca.all { palavra -> nomeNormalizado.contains(palavra) }) ||
                    nomeSemEspacos.contains(termoSemEspacos)
                )
            val combinaTelefone = digitosBusca.isNotEmpty() &&
                somenteDigitos(c.whatsapp).contains(digitosBusca)
            val combinaBusca = termo.isBlank() || combinaNome || combinaTelefone
            combinaFiltro && combinaBusca
        }
        .sortedWith(comparador)

    val totalPaginas = if (clientesPorPagina <= 0) {
        1
    } else {
        ((filtrados.size + clientesPorPagina - 1) / clientesPorPagina).coerceAtLeast(1)
    }
    val paginaAtual = pagina.coerceIn(1, totalPaginas)
    val inicioPagina = if (clientesPorPagina <= 0) {
        0
    } else {
        (paginaAtual - 1) * clientesPorPagina
    }
    val clientesDaPagina = if (clientesPorPagina <= 0) {
        filtrados
    } else {
        filtrados.drop(inicioPagina).take(clientesPorPagina)
    }

    val todosVisiveisSelecionados =
        filtrados.isNotEmpty() && filtrados.all { it.id in selecionados }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!modoSelecao) {
                ExtendedFloatingActionButton(
                    onClick = onNovoCliente,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = {
                        Text(
                            "Novo cliente",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                )
            }
        },
        bottomBar = {
            if (modoSelecao) {
                BarraSelecao(
                    quantidade = selecionados.size,
                    todosVisiveis = todosVisiveisSelecionados,
                    onTodos = { onSelecionarTodos(filtrados.map { it.id }) },
                    onEnviar = onEnviarMassa,
                    onExcluir = { confirmarExclusaoLote = true }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            HeroPrincipal(
                escuro = escuro,
                onTema = onAlternarTema,
                onAjustes = onAjustes
            )

            Spacer(Modifier.height(14.dp))
            StatsRow(
                    ativos = ativos,
                    hoje = vencendoHoje.size,
                    vencidos = vencidos,
                    filtro = filtro,
                    onFiltro = { novo ->
                        mudarFiltro(if (filtro == novo) "todos" else novo)
                    }
                )
                Spacer(Modifier.height(12.dp))
                CartaoFinanceiro(
                    totalHoje = totalHoje,
                    quantidadeHoje = vencendoHoje.size,
                    atraso = atraso,
                    onRelatorio = onRelatorio
                )
                Spacer(Modifier.height(14.dp))

                BuscaCampo(
                    busca = busca,
                    onBusca = {
                        busca = it
                        onPagina(1)
                    }
                )
                Spacer(Modifier.height(13.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChipFiltro("Todos", clientes.size, filtro == "todos") { mudarFiltro("todos") }
                    ChipFiltro("Ativos", ativos, filtro == "ativo") { mudarFiltro("ativo") }
                    ChipFiltro("Hoje", vencendoHoje.size, filtro == "hoje") { mudarFiltro("hoje") }
                    ChipFiltro("Vencidos", vencidos, filtro == "vencido") { mudarFiltro("vencido") }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 16.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Clientes por página",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    BotaoPorPagina(
                        clientesPorPagina = clientesPorPagina,
                        onSelecionar = { valor ->
                            onClientesPorPagina(valor)
                            onPagina(1)
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 16.dp, top = 8.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Clientes",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    BotaoOrdenar(
                        ordem = ordem,
                        onSelecionar = {
                            ordem = it
                            onPagina(1)
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    BotaoSelecionar(
                        ativo = modoSelecao,
                        onClick = { if (modoSelecao) onSairSelecao() else onEntrarSelecao() }
                    )
                }

                if (filtrados.isEmpty()) {
                    CartaoVazio(
                        onLimpar = {
                            busca = ""
                            mudarFiltro("todos")
                        }
                    )
                } else {
                    clientesDaPagina.forEach { cliente ->
                        CartaoCliente(
                            cliente = cliente,
                            hoje = hoje,
                            modoSelecao = modoSelecao,
                            selecionado = cliente.id in selecionados,
                            urlPainel = urlsPaineis[cliente.painel.trim().lowercase()].orEmpty(),
                            onAbrir = { onAbrirCliente(cliente.id) },
                            onAbrirPainel = { abrirSitePainel(cliente.painel) },
                            onSelecionar = { onAlternarSelecionado(cliente.id) },
                            onWhatsApp = { onWhatsApp(cliente) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    if (totalPaginas > 1) {
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onPagina(paginaAtual - 1) },
                                enabled = paginaAtual > 1
                            ) {
                                Text("Anterior", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "Página $paginaAtual de $totalPaginas",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { onPagina(paginaAtual + 1) },
                                enabled = paginaAtual < totalPaginas
                            ) {
                                Text("Próxima", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            "Mostrando ${inicioPagina + 1} a ${inicioPagina + clientesDaPagina.size} de ${filtrados.size} clientes",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            textAlign = TextAlign.Center,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

            Rodape()
            Spacer(Modifier.height(100.dp))
        }
    }

    if (confirmarExclusaoLote) {
        AlertDialog(
            onDismissRequest = { confirmarExclusaoLote = false },
            title = { Text("Excluir selecionados?") },
            text = {
                Text(
                    if (selecionados.size == 1)
                        "1 cliente e todo o seu histórico serão removidos. Esta ação não pode ser desfeita."
                    else
                        "${selecionados.size} clientes e todo o histórico deles serão removidos. Esta ação não pode ser desfeita."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarExclusaoLote = false
                        onExcluirSelecionados()
                    }
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExclusaoLote = false }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun HeroPrincipal(
    escuro: Boolean,
    onTema: () -> Unit,
    onAjustes: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(Color(0xFF050B1A))
    ) {
        Image(
            painter = painterResource(R.drawable.header_gestify),
            contentDescription = "Gestify — sua gestão mais simples",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            HeaderIconButton(
                onClick = onTema,
                icone = if (escuro) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                descricao = "Alternar tema"
            )
            HeaderIconButton(
                onClick = onAjustes,
                icone = Icons.Outlined.Settings,
                descricao = "Ajustes"
            )
        }
    }
}

@Composable
private fun HeaderIconButton(
    onClick: () -> Unit,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    descricao: String
) {
    Surface(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        shape = RoundedCornerShape(11.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icone,
                contentDescription = descricao,
                tint = Color(0xFFE6FFF7),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun StatsRow(
    ativos: Int,
    hoje: Int,
    vencidos: Int,
    filtro: String,
    onFiltro: (String) -> Unit
) {
    val (okTexto, okFundo) = coresStatus("ativo")
    val (lateTexto, lateFundo) = coresStatus("vencido")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatCard(
            rotulo = "Ativos",
            numero = ativos,
            subtitulo = "em dia",
            icone = Icons.Outlined.Check,
            corIcone = okTexto,
            fundoIcone = okFundo,
            modifier = Modifier.weight(1f),
            selecionado = filtro == "ativo",
            onClick = { onFiltro("ativo") }
        )
        StatCard(
            rotulo = "Hoje",
            numero = hoje,
            subtitulo = "vencem hoje",
            icone = Icons.Outlined.CalendarMonth,
            corIcone = MaterialTheme.colorScheme.tertiary,
            fundoIcone = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.weight(1f),
            selecionado = filtro == "hoje",
            onClick = { onFiltro("hoje") }
        )
        StatCard(
            rotulo = "Vencidos",
            numero = vencidos,
            subtitulo = "precisam de atenção",
            icone = Icons.Outlined.Schedule,
            corIcone = lateTexto,
            fundoIcone = lateFundo,
            modifier = Modifier.weight(1f),
            selecionado = filtro == "vencido",
            onClick = { onFiltro("vencido") }
        )
    }
}

@Composable
private fun CartaoFinanceiro(
    totalHoje: Long,
    quantidadeHoje: Int,
    atraso: Long,
    onRelatorio: () -> Unit
) {
    val (lateTexto, _) = coresStatus("vencido")
    Surface(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(FormaGrande)
            .clickable(onClick = onRelatorio),
        shape = FormaGrande,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(35.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "TOTAL A RECEBER HOJE",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.45.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    formatarMoeda(totalHoje),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    when (quantidadeHoje) {
                        0 -> "Nenhum vencimento hoje"
                        1 -> "1 vencimento hoje"
                        else -> "$quantidadeHoje vencimentos hoje"
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "EM ATRASO",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    formatarMoeda(atraso),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = lateTexto
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = "Ver relatório",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun BuscaCampo(busca: String, onBusca: (String) -> Unit) {
    OutlinedTextField(
        value = busca,
        onValueChange = onBusca,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        placeholder = {
            Text("Buscar por nome ou WhatsApp", fontSize = 13.5.sp)
        },
        leadingIcon = {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        },
        trailingIcon = {
            if (busca.isNotEmpty()) {
                IconButton(onClick = { onBusca("") }) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Limpar busca",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = FormaMedia,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Verde,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun ChipFiltro(
    rotulo: String,
    contagem: Int,
    ativo: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (ativo) VerdeProfundo else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (ativo) VerdeProfundo else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                rotulo,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (ativo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (ativo) Color.White.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    contagem.toString(),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ativo) Color(0xFFD1FAE5)
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BotaoOrdenar(
    ordem: String,
    onSelecionar: (String) -> Unit
) {
    var aberto by remember { mutableStateOf(false) }
    val rotulo = when (ordem) {
        "nome" -> "Nome"
        "painel" -> "Painel"
        else -> "Vencimento"
    }
    Box {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .clickable { aberto = true },
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Outlined.Sort,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    rotulo,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        DropdownMenu(
            expanded = aberto,
            onDismissRequest = { aberto = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            listOf(
                "vencimento" to "Vencimento",
                "nome" to "Nome",
                "painel" to "Painel"
            ).forEach { (valor, rotuloItem) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            rotuloItem,
                            fontSize = 12.5.sp,
                            fontWeight = if (ordem == valor) FontWeight.Bold
                            else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        if (ordem == valor) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    onClick = {
                        onSelecionar(valor)
                        aberto = false
                    }
                )
            }
        }
    }
}

@Composable
private fun BotaoPorPagina(
    clientesPorPagina: Int,
    onSelecionar: (Int) -> Unit
) {
    var aberto by remember { mutableStateOf(false) }
    val rotulo = if (clientesPorPagina <= 0) "Todos" else "$clientesPorPagina/pág"
    Box {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .clickable { aberto = true },
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Outlined.ViewList,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    rotulo,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        DropdownMenu(
            expanded = aberto,
            onDismissRequest = { aberto = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            listOf(
                10 to "10 por página",
                15 to "15 por página",
                20 to "20 por página",
                30 to "30 por página",
                0 to "Todos na mesma página"
            ).forEach { (valor, rotuloItem) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            rotuloItem,
                            fontSize = 12.5.sp,
                            fontWeight = if (clientesPorPagina == valor) FontWeight.Bold
                            else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        if (clientesPorPagina == valor) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    onClick = {
                        onSelecionar(valor)
                        aberto = false
                    }
                )
            }
        }
    }
}

@Composable
private fun BotaoSelecionar(ativo: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (ativo) VerdeProfundo else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (ativo) VerdeProfundo else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                if (ativo) Icons.Outlined.Close else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = if (ativo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
            )
            Text(
                if (ativo) "Cancelar" else "Selecionar",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (ativo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CartaoCliente(
    cliente: Cliente,
    hoje: LocalDate,
    modoSelecao: Boolean,
    selecionado: Boolean,
    urlPainel: String,
    onAbrir: () -> Unit,
    onAbrirPainel: () -> Unit,
    onSelecionar: () -> Unit,
    onWhatsApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = statusEfetivo(cliente, hoje)
    val info = infoVencimento(cliente.vencimento, hoje)
    val (statusTexto, _) = coresStatus(status)
    val manual = cliente.statusModo != "auto"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { if (modoSelecao) onSelecionar() else onAbrir() },
        shape = RoundedCornerShape(16.dp),
        color = if (selecionado) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selecionado) 1.5.dp else 1.dp,
            if (selecionado) Verde else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (modoSelecao) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selecionado) Verde else MaterialTheme.colorScheme.surface)
                        .border(
                            1.5.dp,
                            if (selecionado) Verde else MaterialTheme.colorScheme.outline,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selecionado) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
            }

            Avatar(cliente.nome, tamanho = 43.dp, fonte = 14.sp)
            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        cliente.nome,
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.1).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (cliente.painel.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        SeloPainel(
                            painel = cliente.painel,
                            comLink = !modoSelecao && urlPainel.isNotBlank(),
                            onClick = if (modoSelecao) null else onAbrirPainel
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    SeloStatus(status)
                }

                Spacer(Modifier.height(5.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        IconeWhatsApp,
                        contentDescription = null,
                        tint = Color(0xFF1FAF54),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatarTelefone(cliente.whatsapp),
                        modifier = Modifier.weight(1f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatarMoeda(cliente.valorCentavos),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (cliente.periodoMeses > 1) {
                        Spacer(Modifier.width(3.dp))
                        SeloPlano(cliente.periodoMeses)
                    }
                    if (cliente.pontos > 0) {
                        Spacer(Modifier.width(3.dp))
                        SeloPontos(cliente.pontos)
                    }
                }

                Spacer(Modifier.height(5.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        info.texto,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (manual) "· manual" else "· ${info.relativo}",
                        modifier = Modifier.weight(1f, fill = false),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (manual) statusTexto else corRelativa(info.classe),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (cliente.observacoes.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Obs.: ${cliente.observacoes.trim()}",
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!modoSelecao) {
                Spacer(Modifier.width(10.dp))
                BotaoWhatsApp(onClick = onWhatsApp)
            }
        }
    }
}

@Composable
private fun CartaoVazio(onLimpar: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = FormaGrande,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Nenhum cliente encontrado",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Ajuste a busca ou o filtro selecionado.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onLimpar) {
                Text("Limpar filtros", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun Rodape() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "Seus dados ficam salvos somente neste aparelho",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BarraSelecao(
    quantidade: Int,
    todosVisiveis: Boolean,
    onTodos: () -> Unit,
    onEnviar: () -> Unit,
    onExcluir: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onTodos),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    if (todosVisiveis) "Limpar" else "Todos",
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                "$quantidade ${if (quantidade == 1) "selecionado" else "selecionados"}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.width(6.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .clickable(enabled = quantidade > 0, onClick = onExcluir),
                shape = RoundedCornerShape(11.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "Excluir",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onEnviar,
                enabled = quantidade > 0,
                modifier = Modifier.height(40.dp),
                shape = RoundedCornerShape(11.dp),
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp)
            ) {
                Text(
                    "Enviar ($quantidade)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
