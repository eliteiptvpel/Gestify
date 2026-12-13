package com.gestor.clientes

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.data.Preferencias
import com.gestor.clientes.data.Repositorio
import com.gestor.clientes.notifications.agendarLembretes
import com.gestor.clientes.notifications.cancelarLembretes
import com.gestor.clientes.notifications.criarCanalLembretes
import com.gestor.clientes.notifications.permissaoNotificacaoConcedida
import com.gestor.clientes.ui.FolhaAjustes
import com.gestor.clientes.ui.FolhaEnvioMassa
import com.gestor.clientes.ui.FolhaPagamento
import com.gestor.clientes.ui.FormularioCliente
import com.gestor.clientes.ui.GestorTheme
import com.gestor.clientes.ui.TelaDetalhe
import com.gestor.clientes.ui.TelaPrincipal
import com.gestor.clientes.ui.TelaRelatorio
import com.gestor.clientes.util.abrirWhatsApp
import com.gestor.clientes.util.mensagemWhatsApp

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
    var clientes by remember { mutableStateOf(repositorio.listarClientes()) }
    var saldosCreditos by remember { mutableStateOf(repositorio.listarSaldosCreditos()) }
    var refreshKey by remember { mutableStateOf(0) }
    var tela by remember { mutableStateOf<Tela>(Tela.Principal) }
    var folha by remember { mutableStateOf<Folha?>(null) }
    var modoSelecao by remember { mutableStateOf(false) }
    var selecionados by remember { mutableStateOf(setOf<Long>()) }

    val escuro = when (tema) {
        "dark" -> true
        "light" -> false
        else -> sistemaEscuro
    }

    fun atualizarClientes() {
        clientes = repositorio.listarClientes()
        saldosCreditos = repositorio.listarSaldosCreditos()
        refreshKey += 1
    }

    fun aviso(mensagem: String) {
        Toast.makeText(contexto, mensagem, Toast.LENGTH_SHORT).show()
    }

    fun abrirFormulario(cliente: Cliente?) {
        saldosCreditos = repositorio.listarSaldosCreditos()
        folha = Folha.Formulario(cliente)
    }

    val launcherNotificacao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedida ->
        if (!concedida) {
            aviso("Ative as notificações para receber os lembretes.")
        }
    }

    LaunchedEffect(Unit) {
        criarCanalLembretes(contexto)
        if (prefs.lembretes) {
            agendarLembretes(contexto)
            if (Build.VERSION.SDK_INT >= 33 && !permissaoNotificacaoConcedida(contexto)) {
                launcherNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            cancelarLembretes(contexto)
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
                        modoSelecao = modoSelecao,
                        selecionados = selecionados,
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
                        saldosCreditos = saldosCreditos.associate { it.painel to it.saldo }
                    )

                    is Folha.Pagamento -> FolhaPagamento(
                        cliente = f.cliente,
                        onConfirmar = { data, valor, desconto ->
                            repositorio.registrarPagamento(
                                clienteId = f.cliente.id,
                                dataPagamento = data,
                                valorCentavos = valor,
                                descontoCentavos = desconto
                            )
                            atualizarClientes()
                            folha = null
                            aviso("Pagamento registrado")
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
                                    !permissaoNotificacaoConcedida(contexto)
                                ) {
                                    launcherNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                aviso("Lembretes ativados")
                            } else {
                                cancelarLembretes(contexto)
                                aviso("Lembretes desativados")
                            }
                        },
                        onAbrirRelatorio = {
                            folha = null
                            tela = Tela.Relatorio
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
    }
}
