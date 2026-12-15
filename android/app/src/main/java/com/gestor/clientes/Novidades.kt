package com.gestor.clientes

data class NotaAtualizacao(
    val versao: String,
    val itens: List<String>
)

private val NOTAS_ATUALIZACAO = listOf(
    // Adicione uma entrada para cada nova versão publicada.
    NotaAtualizacao(
        versao = "1.2.6",
        itens = listOf(
            "Busca de clientes corrigida para funcionar de modo geral.",
            "Ignora acentos, maiúsculas/minúsculas, espaços extras e pontuação no nome.",
            "Encontra por qualquer parte do nome, palavras em qualquer ordem, nome sem espaços e também pelo telefone."
        )
    ),
    NotaAtualizacao(
        versao = "1.2.5",
        itens = listOf(
            "Correção preventiva: o alarme é sempre reagendado mesmo que a notificação falhe.",
            "Alarmes de vencimento são reagendados sempre que o app é aberto ou volta ao primeiro plano.",
            "Diagnóstico das notificações nos Ajustes: permissão, canal, alarmes exatos e bateria.",
            "Aviso no app quando o Android bloqueia notificações ou alarmes exatos, com atalho para as configurações.",
            "Botão Reagendar notificações nos Ajustes."
        )
    ),
    NotaAtualizacao(
        versao = "1.2.4",
        itens = listOf(
            "Cliente vencido: ao renovar, o próximo vencimento conta a partir da data do pagamento.",
            "Cliente em dia: o próximo vencimento continua contando a partir do vencimento atual.",
            "A tela de registrar pagamento mostra a prévia do próximo vencimento antes de confirmar."
        )
    ),
    NotaAtualizacao(
        versao = "1.2.3",
        itens = listOf(
            "Observações escritas no cliente agora aparecem na linha do cliente na tela inicial.",
            "Botão + ao lado de cada painel em Créditos por painel para adicionar créditos somando aos adquiridos.",
            "Edição do painel simplificada: apenas saldo atual, custo por 1 crédito e endereço (URL).",
            "Mensal e anual agora mostram a soma dos saldos por painel.",
            "Despesas do mês com ícone de gráfico e valor em vermelho."
        )
    ),
    NotaAtualizacao(
        versao = "1.2.2",
        itens = listOf(
            "Relatório mensal agora mostra Despesas do mês somando custos de recargas e custo dos créditos.",
            "Relatório anual agora mostra Despesas do ano com a mesma soma.",
            "Lista de clientes com paginação: 10 clientes por página por padrão e botões Anterior e Próxima.",
            "Opção de exibir 10, 15, 20, 30 ou todos os clientes por página; a escolha fica salva.",
            "O filtro Ativos, Hoje ou Vencidos permanece selecionado ao abrir um cliente e voltar para a tela inicial."
        )
    ),
    NotaAtualizacao(
        versao = "1.2.1",
        itens = listOf(
            "Novo cliente agora começa com a data de vencimento de hoje.",
            "A data pode ser alterada manualmente pelo calendário no momento do cadastro."
        )
    ),
    NotaAtualizacao(
        versao = "1.2.0",
        itens = listOf(
            "Aviso de cliente duplicado por nome ou telefone, com opção de adicionar mesmo assim.",
            "Aviso imediato enquanto você digita um nome ou telefone já cadastrado.",
            "Botão + em Créditos por painel para cadastrar novos painéis.",
            "Endereço (URL) por painel; toque no nome do painel na tela inicial para abrir o site no navegador.",
            "Notificações diárias com horários e quantidade personalizáveis, até 8 vezes ao dia.",
            "Notificações em horários exatos, com som próprio do app.",
            "Confirmação “Renovado com sucesso” e retorno automático para a tela inicial.",
            "Correção do consumo de créditos: usa apenas os créditos do cliente, sem somar pontos.",
            "Consumos de créditos podem ser editados no Diário.",
            "Relatórios Diário, Mensal, Anual e Comparar com receita bruta/líquida, custos por crédito e ganhos extras."
        )
    )
)

private fun codigoVersao(versao: String): Int {
    val partes = versao.trim().split(".")
    val maior = partes.getOrNull(0)?.toIntOrNull() ?: 0
    val menor = partes.getOrNull(1)?.toIntOrNull() ?: 0
    val correcao = partes.getOrNull(2)?.toIntOrNull() ?: 0
    return maior * 1_000_000 + menor * 1_000 + correcao
}

fun notasParaAtualizacao(
    versaoAtual: String,
    ultimaVersaoVista: String
): List<NotaAtualizacao> {
    val atual = codigoVersao(versaoAtual)
    val ultima = codigoVersao(ultimaVersaoVista)
    if (ultimaVersaoVista.isBlank()) {
        return NOTAS_ATUALIZACAO
            .filter { codigoVersao(it.versao) <= atual }
            .sortedBy { codigoVersao(it.versao) }
    }
    return NOTAS_ATUALIZACAO
        .filter { nota ->
            val codigo = codigoVersao(nota.versao)
            codigo > ultima && codigo <= atual
        }
        .sortedBy { codigoVersao(it.versao) }
}
