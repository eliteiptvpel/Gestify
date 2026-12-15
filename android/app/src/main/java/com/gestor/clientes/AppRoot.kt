package com.gestor.clientes

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.data.Preferencias
import com.gestor.clientes.data.Repositorio
import com.gestor.clientes.notifications.abrirConfigAlarmesExatos
import com.gestor.clientes.notifications.abrirConfigNotificacoes
import com.gestor.clientes.notifications.agendarLembretes
import com.gestor.clientes.notifications.alarmesExatosPermitidos
import com.gestor.clientes.notifications.cancelarLembretes
import com.gestor.clientes.notifications.canalLembretesAtivo
import com.gestor.clientes.notifications.criarCanalLembretes
import com.gestor.clientes.notifications.enviarNotificacaoVencimentos
import com.gestor.clientes.notifications.permissaoNotificacaoConcedida
import com.gestor.clientes.notifications.permissaoRuntimeNotificacaoConcedida
import com.gestor.clientes.ui.FolhaAjustes
import com.gestor.clientes.ui.FolhaEnvioMassa
import com.gestor.clientes.ui.FolhaPagamento
import com.gestor.clientes.ui.FormularioCliente
import com.gestor.clientes.ui.GestorTheme
import com.gestor.clientes.ui.TelaDetalhe
import com.gestor.clientes.ui.TelaPrincipal
import com.gestor.clientes.ui.TelaRelatorio
import com.gestor.clientes.update.AtualizacaoInfo
import com.gestor.clientes.update.baixarApk
import com.gestor.clientes.update.buscarUltimaVersao
import com.gestor.clientes.update.instalarApk
import com.gestor.clientes.update.versaoRemotaMaior
import com.gestor.clientes.util.abrirWhatsApp
import com.gestor.clientes.util.mensagemWhatsApp
import kotlinx.coroutines.launch
import java.io.File

private sealed interface Tela {
    data object Principal : Tela
    data class Detalhe(val id: Long) : Tela
    data object Relatorio : Tela
}

private sealed interface Folha {
    data class Formulario(val cliente: Cliente?) : Folha
    data class Pagamento(val cliente: Cliente) : Folha
    data object Ajustes : Folha
    data object EnvioMassa : Folha
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val contexto = LocalContext.current
    val repositorio = remember { Repositorio(contexto) }
    val prefs = remember { Preferencias(contexto) }
    val sistemaEscuro = isSystemInDarkTheme()

    var tema by remember { mutableStateOf(prefs.tema) }
    var notasAtualizacao by remember {
        mutableStateOf(
            notasParaAtualizacao(
                BuildConfig.VERSION_NAME,
                prefs.ultimaVersaoVista
            )
        )
    }
    var mostrarNovidades by remember { mutableStateOf(notasAtualizacao.isNotEmpty()) }
    var clientes by remember { mutableStateOf(repositorio.listarClientes()) }
    var saldosCreditos by remember { mutableStateOf(repositorio.listarSaldosCreditos()) }
    var urlsPaineis by remember { mutableStateOf(repositorio.listarUrlsPaineis()) }
    var filtroPrincipal by rememberSaveable { mutableStateOf("todos") }
    var paginaClientes by rememberSaveable { mutableStateOf(1) }
    var clientesPorPagina by remember { mutableStateOf(prefs.clientesPorPagina) }
    var refreshKey by remember { mutableStateOf(0) }
    var tela by remember { mutableStateOf<Tela>(Tela.Principal) }
    var folha by remember { mutableStateOf<Folha?>(null) }
    var modoSelecao by remember { mutableStateOf(false) }
    var selecionados by remember { mutableStateOf(setOf<Long>()) }
    var renovacaoConcluida by remember { mutableStateOf(false) }
    val escopoAtualizacao = rememberCoroutineScope()
    var atualizacaoInfo by remember { mutableStateOf<AtualizacaoInfo?>(null) }
    var verificandoAtualizacao by remember { mutableStateOf(false) }
    var baixandoAtualizacao by remember { mutableStateOf(false) }
    var progressoAtualizacao by remember { mutableStateOf(0f) }
    var apkBaixado by remember { mutableStateOf<File?>(null) }
    var erroAtualizacao by remember { mutableStateOf<String?>(null) }
    var avisoAtualizado by remember { mutableStateOf(false) }
    var avisoNotificacoesTipo by remember { mutableStateOf<String?>(null) }
    var avisoNotificacoesMostrado by remember { mutableStateOf(false) }

    val escuro = when (tema) {
        "dark" -> true
        "light" -> false
        else -> sistemaEscuro
    }

    fun atualizarClientes() {
        clientes = repositorio.listarClientes()
        saldosCreditos = repositorio.listarSaldosCreditos()
        urlsPaineis = repositorio.listarUrlsPaineis()
        refreshKey += 1
    }

    fun aviso(mensagem: String) {
        Toast.makeText(contexto, mensagem, Toast.LENGTH_SHORT).show()
    }

    fun fecharNovidades() {
        prefs.ultimaVersaoVista = BuildConfig.VERSION_NAME
        mostrarNovidades = false
    }

    fun abrirFormulario(cliente: Cliente?) {
        saldosCreditos = repositorio.listarSaldosCreditos()
        folha = Folha.Formulario(cliente)
    }

    fun concluirRenovacao() {
        renovacaoConcluida = false
        modoSelecao = false
        selecionados = emptySet()
        tela = Tela.Principal
    }

    fun verificarAtualizacoes(manual: Boolean) {
        if (verificandoAtualizacao || baixandoAtualizacao) return
        verificandoAtualizacao = true
        if (manual) aviso("Verificando atualizações...")
        escopoAtualizacao.launch {
            val info = buscarUltimaVersao()
            verificandoAtualizacao = false
            when {
                info == null -> if (manual) {
                    erroAtualizacao = "Não foi possível verificar agora. Confira sua conexão com a internet."
                }
                versaoRemotaMaior(info.versao, BuildConfig.VERSION_NAME) -> {
                    atualizacaoInfo = info
                    apkBaixado = null
                    erroAtualizacao = null
                }
                else -> if (manual) {
                    avisoAtualizado = true
                }
            }
        }
    }

    fun baixarAtualizacao() {
        val info = atualizacaoInfo ?: return
        if (baixandoAtualizacao) return
        baixandoAtualizacao = true
        progressoAtualizacao = 0f
        erroAtualizacao = null
        escopoAtualizacao.launch {
            val arquivo = baixarApk(contexto, info) { progresso ->
                progressoAtualizacao = progresso
            }
            baixandoAtualizacao = false
            if (arquivo != null) {
                apkBaixado = arquivo
            } else {
                erroAtualizacao = "Falha ao baixar a atualização. Verifique sua conexão e tente novamente."
            }
        }
    }

    LaunchedEffect(Unit) {
        verificarAtualizacoes(false)
    }

    val launcherNotificacao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedida ->
        criarCanalLembretes(contexto)
        if (concedida) {
            agendarLembretes(contexto)
        } else {
            avisoNotificacoesMostrado = true
            avisoNotificacoesTipo = "notificacoes"
            aviso("Ative as notificações para receber os avisos de vencimentos.")
        }
    }

    LaunchedEffect(Unit) {
        criarCanalLembretes(contexto)
        if (prefs.lembretes) {
            agendarLembretes(contexto)
            if (Build.VERSION.SDK_INT >= 33 &&
                !permissaoRuntimeNotificacaoConcedida(contexto)
            ) {
                launcherNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (!avisoNotificacoesMostrado) {
                avisoNotificacoesMostrado = true
                avisoNotificacoesTipo = when {
                    !permissaoNotificacaoConcedida(contexto) ||
                        !canalLembretesAtivo(contexto) -> "notificacoes"
                    !alarmesExatosPermitidos(contexto) -> "alarmes"
                    else -> null
                }
            }
        } else {
            cancelarLembretes(contexto)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                criarCanalLembretes(contexto)
                if (prefs.lembretes) {
                    agendarLembretes(contexto)
                } else {
                    cancelarLembretes(contexto)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val atividade = contexto as? Activity
    SideEffect {
        atividade?.window?.let { janela ->
            janela.statusBarColor = 0xFF050B1A.toInt()
            janela.navigationBarColor =
                if (escuro) 0xFF0A111D.toInt() else 0xFFEEF2F6.toInt()
            WindowCompat.getInsetsController(janela, janela.decorView).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = !escuro
            }
        }
    }

    BackHandler(enabled = folha != null || tela is Tela.Detalhe || tela is Tela.Relatorio || modoSelecao) {
        when {
            folha != null -> folha = null
            tela is Tela.Detalhe -> tela = Tela.Principal
            tela is Tela.Relatorio -> {
                saldosCreditos = repositorio.listarSaldosCreditos()
                tela = Tela.Principal
            }
            modoSelecao -> {
                modoSelecao = false
                selecionados = emptySet()
            }
        }
    }

    GestorTheme(tema = tema) {
        Surface(
            modifier = Modifier,
            color = MaterialTheme.colorScheme.background
        ) {
            when (val atual = tela) {
                is Tela.Principal -> {
                    TelaPrincipal(
                        clientes = clientes,
                        urlsPaineis = urlsPaineis,
                        modoSelecao = modoSelecao,
                        selecionados = selecionados,
                        filtro = filtroPrincipal,
                        onFiltro = { filtroPrincipal = it },
                        pagina = paginaClientes,
                        onPagina = { paginaClientes = it },
                        clientesPorPagina = clientesPorPagina,
                        onClientesPorPagina = { valor ->
                            prefs.clientesPorPagina = valor
                            clientesPorPagina = valor
                            paginaClientes = 1
                        },
                        tema = tema,
                        onAlternarTema = {
                            tema = if (escuro) "light" else "dark"
                            prefs.tema = tema
                        },
                        onAjustes = { folha = Folha.Ajustes },
                        onRelatorio = { tela = Tela.Relatorio },
                        onNovoCliente = { abrirFormulario(null) },
                        onAbrirCliente = { id -> tela = Tela.Detalhe(id) },
                        onWhatsApp = { cliente ->
                            abrirWhatsApp(
                                contexto,
                                cliente.whatsapp,
                                mensagemWhatsApp(cliente, prefs)
                            )
                        },
                        onEntrarSelecao = {
                            modoSelecao = true
                            selecionados = emptySet()
                        },
                        onSairSelecao = {
                            modoSelecao = false
                            selecionados = emptySet()
                        },
                        onAlternarSelecionado = { id ->
                            selecionados = if (id in selecionados) selecionados - id
                            else selecionados + id
                        },
                        onSelecionarTodos = { ids ->
                            val todos = ids.isNotEmpty() && ids.all { it in selecionados }
                            selecionados = if (todos) selecionados - ids.toSet()
                            else selecionados + ids
                        },
                        onEnviarMassa = {
                            if (selecionados.isNotEmpty()) folha = Folha.EnvioMassa
                        },
                        onExcluirSelecionados = {
                            if (selecionados.isNotEmpty()) {
                                repositorio.excluirClientes(selecionados.toList())
                                atualizarClientes()
                                modoSelecao = false
                                selecionados = emptySet()
                                aviso("Clientes excluídos")
                            }
                        }
                    )
                }

                is Tela.Detalhe -> {
                    val cliente = clientes.find { it.id == atual.id }
                    if (cliente != null) {
                        TelaDetalhe(
                            cliente = cliente,
                            repositorio = repositorio,
                            refreshKey = refreshKey,
                            onVoltar = { tela = Tela.Principal },
                            onEditar = { abrirFormulario(cliente) },
                            onPagar = { folha = Folha.Pagamento(cliente) },
                            onWhatsApp = {
                                abrirWhatsApp(
                                    contexto,
                                    cliente.whatsapp,
                                    mensagemWhatsApp(cliente, prefs)
                                )
                            }
                        )
                    } else {
                        LaunchedEffect(atual.id) { tela = Tela.Principal }
                    }
                }

                is Tela.Relatorio -> {
                    TelaRelatorio(
                        clientes = clientes,
                        repositorio = repositorio,
                        onVoltar = {
                            saldosCreditos = repositorio.listarSaldosCreditos()
                            urlsPaineis = repositorio.listarUrlsPaineis()
                            tela = Tela.Principal
                        }
                    )
                }
            }
        }

        if (folha != null) {
            val estadoFolha = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { folha = null },
                sheetState = estadoFolha,
                containerColor = MaterialTheme.colorScheme.surface,
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                when (val f = folha) {
                    is Folha.Formulario -> FormularioCliente(
                        cliente = f.cliente,
                        onSalvar = { cliente ->
                            val novo = cliente.id == 0L
                            repositorio.salvarCliente(cliente)
                            atualizarClientes()
                            folha = null
                            aviso(if (novo) "Cliente adicionado" else "Cliente atualizado")
                        },
                        onExcluir = { id ->
                            repositorio.excluirCliente(id)
                            atualizarClientes()
                            if ((tela as? Tela.Detalhe)?.id == id) tela = Tela.Principal
                            folha = null
                            aviso("Cliente excluído")
                        },
                        onFechar = { folha = null },
                        saldosCreditos = saldosCreditos.associate { it.painel to it.saldo },
                        clientes = clientes
                    )

                    is Folha.Pagamento -> FolhaPagamento(
                        cliente = f.cliente,
                        onConfirmar = { data, valor, meses ->
                            repositorio.registrarPagamento(
                                clienteId = f.cliente.id,
                                dataPagamento = data,
                                valorCentavos = valor,
                                mesesRenovacao = meses
                            )
                            atualizarClientes()
                            folha = null
                            renovacaoConcluida = true
                        },
                        onFechar = { folha = null }
                    )

                    Folha.Ajustes -> FolhaAjustes(
                        prefs = prefs,
                        tema = tema,
                        onTema = {
                            tema = it
                            prefs.tema = it
                        },
                        onLembretes = { ativo ->
                            prefs.lembretes = ativo
                            if (ativo) {
                                agendarLembretes(contexto)
                                if (Build.VERSION.SDK_INT >= 33 &&
                                    !permissaoRuntimeNotificacaoConcedida(contexto)
                                ) {
                                    launcherNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else if (!permissaoNotificacaoConcedida(contexto) ||
                                    !canalLembretesAtivo(contexto)
                                ) {
                                    avisoNotificacoesTipo = "notificacoes"
                                } else if (!alarmesExatosPermitidos(contexto)) {
                                    avisoNotificacoesTipo = "alarmes"
                                }
                                aviso("Notificações ativadas")
                            } else {
                                cancelarLembretes(contexto)
                                aviso("Notificações desativadas")
                            }
                        },
                        onHorariosLembretes = { horarios ->
                            prefs.horariosLembretes = horarios
                            if (prefs.lembretes) {
                                agendarLembretes(contexto)
                                aviso("Horários das notificações atualizados")
                            }
                        },
                        onReagendarNotificacoes = {
                            criarCanalLembretes(contexto)
                            if (prefs.lembretes) {
                                agendarLembretes(contexto)
                                aviso("Notificações reagendadas")
                            } else {
                                cancelarLembretes(contexto)
                                aviso("Notificações desativadas")
                            }
                        },
                        onTestarNotificacao = {
                            if (enviarNotificacaoVencimentos(contexto)) {
                                aviso("Notificação de teste enviada")
                            } else {
                                aviso("Ative as notificações para testar")
                            }
                        },
                        onAbrirRelatorio = {
                            folha = null
                            tela = Tela.Relatorio
                        },
                        onVerificarAtualizacoes = {
                            folha = null
                            verificarAtualizacoes(true)
                        },
                        onFechar = { folha = null }
                    )

                    Folha.EnvioMassa -> {
                        val lista = clientes
                            .filter { it.id in selecionados }
                            .sortedWith(compareBy({ it.vencimento }, { it.nome.lowercase() }))
                        FolhaEnvioMassa(
                            clientes = lista,
                            prefs = prefs,
                            onAbrirWhatsApp = { cliente, mensagem ->
                                abrirWhatsApp(contexto, cliente.whatsapp, mensagem)
                            },
                            onConcluir = {
                                folha = null
                                modoSelecao = false
                                selecionados = emptySet()
                                aviso("Envio concluído")
                            },
                            onFechar = { folha = null }
                        )
                    }

                    null -> Unit
                }
            }
        }

        if (mostrarNovidades) {
            AlertDialog(
                onDismissRequest = { fecharNovidades() },
                title = { Text("Novidades do Gestify") },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        notasAtualizacao.forEachIndexed { indice, nota ->
                            if (indice > 0) Spacer(Modifier.height(12.dp))
                            Text(
                                "Versão ${nota.versao}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            nota.itens.forEach { item ->
                                Row(modifier = Modifier.padding(bottom = 5.dp)) {
                                    Text(
                                        "• ",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        item,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { fecharNovidades() }) {
                        Text("Entendi")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        } else if (baixandoAtualizacao) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Baixando atualização") },
                text = {
                    Column {
                        Text("Versão ${atualizacaoInfo?.versao ?: ""}")
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progressoAtualizacao },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("${(progressoAtualizacao * 100).toInt()}%")
                    }
                },
                confirmButton = {},
                containerColor = MaterialTheme.colorScheme.surface
            )
        } else if (apkBaixado != null) {
            AlertDialog(
                onDismissRequest = {
                    apkBaixado = null
                    atualizacaoInfo = null
                },
                title = { Text("Atualização pronta") },
                text = {
                    Text(
                        "O download foi concluído. Toque em Atualizar para instalar a versão " +
                            "${atualizacaoInfo?.versao ?: ""}."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            apkBaixado?.let { instalarApk(contexto, it) }
                        }
                    ) {
                        Text("Atualizar")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            apkBaixado = null
                            atualizacaoInfo = null
                        }
                    ) {
                        Text("Depois")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        } else if (erroAtualizacao != null) {
            AlertDialog(
                onDismissRequest = { erroAtualizacao = null },
                title = { Text("Atualização") },
                text = { Text(erroAtualizacao ?: "") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val tentarNovamente = atualizacaoInfo != null
                            erroAtualizacao = null
                            if (tentarNovamente) baixarAtualizacao()
                        }
                    ) {
                        Text(if (atualizacaoInfo != null) "Tentar novamente" else "OK")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        } else if (atualizacaoInfo != null) {
            AlertDialog(
                onDismissRequest = { atualizacaoInfo = null },
                title = { Text("Nova versão disponível") },
                text = {
                    Text(
                        "A versão ${atualizacaoInfo!!.versao} está disponível. " +
                            "Você está na ${BuildConfig.VERSION_NAME}. " +
                            "Deseja baixar e instalar agora?"
                    )
                },
                confirmButton = {
                    TextButton(onClick = { baixarAtualizacao() }) {
                        Text("Baixar atualização")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { atualizacaoInfo = null }) {
                        Text("Agora não")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        } else if (avisoAtualizado) {
            AlertDialog(
                onDismissRequest = { avisoAtualizado = false },
                title = { Text("Tudo atualizado") },
                text = {
                    Text("Você já está na versão mais recente (${BuildConfig.VERSION_NAME}).")
                },
                confirmButton = {
                    TextButton(onClick = { avisoAtualizado = false }) {
                        Text("OK")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        } else if (avisoNotificacoesTipo != null) {
            val tipo = avisoNotificacoesTipo ?: ""
            val alarmeExato = tipo == "alarmes"
            AlertDialog(
                onDismissRequest = { avisoNotificacoesTipo = null },
                title = {
                    Text(if (alarmeExato) "Alarmes exatos bloqueados"
                    else "Notificações bloqueadas")
                },
                text = {
                    Text(
                        if (alarmeExato) {
                            "O Android está impedindo o Gestify de usar alarmes exatos. " +
                                "Sem isso, as notificações podem atrasar ou não tocar nos horários configurados. " +
                                "Toque em Abrir configurações e permita Alarmes e lembretes para o Gestify."
                        } else {
                            "O Android está bloqueando as notificações do Gestify. " +
                                "Para receber os avisos de vencimentos, toque em Abrir configurações e permita as notificações do app."
                        }
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            avisoNotificacoesTipo = null
                            if (alarmeExato) {
                                abrirConfigAlarmesExatos(contexto)
                            } else {
                                abrirConfigNotificacoes(contexto)
                            }
                        }
                    ) {
                        Text("Abrir configurações")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { avisoNotificacoesTipo = null }) {
                        Text("Depois")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }

        if (renovacaoConcluida) {
            AlertDialog(
                onDismissRequest = { concluirRenovacao() },
                title = { Text("Renovado com sucesso") },
                text = { Text("O pagamento foi registrado e o cliente foi renovado.") },
                confirmButton = {
                    TextButton(onClick = { concluirRenovacao() }) {
                        Text("OK")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}
