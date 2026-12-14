package com.gestor.clientes.ui

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Toll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePickerDefaults
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.util.formatarTelefone
import com.gestor.clientes.util.formatarValorEntrada
import com.gestor.clientes.util.lerContatoDaAgenda
import com.gestor.clientes.util.mascararTelefone
import com.gestor.clientes.util.normalizarTelefone
import com.gestor.clientes.util.parseCentavos
import com.gestor.clientes.util.somenteDigitos
import com.gestor.clientes.util.formatarData
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val PAINEIS_PADRAO = listOf("Spark", "Supercine", "Fast", "Upplay")

private data class ClienteDuplicado(
    val cliente: Cliente,
    val mesmoNome: Boolean,
    val mesmoTelefone: Boolean
)

private fun normalizarNomeComparacao(valor: String): String =
    Normalizer.normalize(
        valor.trim().replace(Regex("\\s+"), " "),
        Normalizer.Form.NFD
    )
        .replace(Regex("\\p{M}+"), "")
        .lowercase()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioCliente(
    cliente: Cliente?,
    onSalvar: (Cliente) -> Unit,
    onExcluir: (Long) -> Unit,
    onFechar: () -> Unit,
    saldosCreditos: Map<String, Int> = emptyMap(),
    clientes: List<Cliente> = emptyList()
) {
    val contexto = LocalContext.current
    var nome by remember(cliente?.id) { mutableStateOf(cliente?.nome ?: "") }
    var whats by remember(cliente?.id) {
        val inicial = cliente?.let { formatarTelefone(normalizarTelefone(it.whatsapp)) } ?: ""
        mutableStateOf(TextFieldValue(inicial, selection = TextRange(inicial.length)))
    }
    var valor by remember(cliente?.id) {
        val inicial = cliente?.let { formatarValorEntrada(it.valorCentavos.toString()) } ?: ""
        mutableStateOf(TextFieldValue(inicial, selection = TextRange(inicial.length)))
    }
    var vencimento by remember(cliente?.id) {
        mutableStateOf(cliente?.vencimento ?: LocalDate.now().plusMonths(1))
    }
    var painelOpcao by remember(cliente?.id) {
        mutableStateOf(
            when (val p = cliente?.painel ?: "") {
                "Spark", "Supercine", "Fast", "Upplay" -> p
                "" -> ""
                else -> "Personalizado"
            }
        )
    }
    var painelCustom by remember(cliente?.id) {
        val p = cliente?.painel ?: ""
        mutableStateOf(if (p.isNotBlank() && p !in PAINEIS_PADRAO) p else "")
    }
    var pontos by remember(cliente?.id) {
        mutableStateOf(if ((cliente?.pontos ?: 0) > 0) cliente!!.pontos.toString() else "")
    }
    var creditos by remember(cliente?.id) {
        mutableStateOf(if ((cliente?.creditos ?: 0) > 0) cliente!!.creditos.toString() else "")
    }
    var statusModo by remember(cliente?.id) { mutableStateOf(cliente?.statusModo ?: "auto") }
    var observacoes by remember(cliente?.id) { mutableStateOf(cliente?.observacoes ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var duplicados by remember { mutableStateOf<List<ClienteDuplicado>>(emptyList()) }
    var clientePendente by remember { mutableStateOf<Cliente?>(null) }

    val launcherContato = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) {
            resultado.data?.data?.let { uri ->
                lerContatoDaAgenda(contexto, uri)?.let { (nomeContato, telefone) ->
                    if (nomeContato.isNotBlank()) nome = nomeContato
                    val telefoneFormatado = formatarTelefone(normalizarTelefone(telefone))
                    whats = TextFieldValue(
                        telefoneFormatado,
                        selection = TextRange(telefoneFormatado.length)
                    )
                    erro = null
                }
            }
        }
    }

    fun abrirAgenda() {
        try {
            launcherContato.launch(
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            )
        } catch (e: Exception) {
            erro = "Não foi possível abrir a agenda do celular."
        }
    }

    fun salvar() {
        erro = null
        val nomeLimpo = nome.trim().replace(Regex("\\s+"), " ")
        val digitos = somenteDigitos(whats.text)
        val nacional = if (digitos.length >= 12 && digitos.startsWith("55"))
            digitos.substring(2) else digitos
        val cents = parseCentavos(valor.text)

        if (nomeLimpo.length < 2) {
            erro = "Informe o nome do cliente."
            return
        }
        if (nacional.length !in 10..11) {
            erro = "Informe um WhatsApp válido com DDD."
            return
        }
        if (cents <= 0L) {
            erro = "Informe o valor do plano."
            return
        }

        val painelFinal = if (painelOpcao == "Personalizado") painelCustom.trim()
        else painelOpcao
        if (painelOpcao == "Personalizado" && painelFinal.isBlank()) {
            erro = "Informe o nome do painel personalizado."
            return
        }
        val pontosQtd = pontos.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val creditosQtd = creditos.toIntOrNull()?.coerceAtLeast(0) ?: 0
        if (creditosQtd > 0 && painelFinal.isBlank()) {
            erro = "Selecione o painel do cliente para consumir créditos na renovação."
            return
        }

        val candidato = Cliente(
            id = cliente?.id ?: 0L,
            nome = nomeLimpo,
            whatsapp = normalizarTelefone(digitos),
            vencimento = vencimento,
            valorCentavos = cents,
            periodoMeses = 1,
            painel = painelFinal,
            pontos = pontosQtd,
            creditos = creditosQtd,
            observacoes = observacoes.trim(),
            statusModo = statusModo,
            criadoEm = cliente?.criadoEm ?: LocalDate.now()
        )

        if (cliente == null) {
            val nomeComparado = normalizarNomeComparacao(nomeLimpo)
            val telefoneComparado = normalizarTelefone(candidato.whatsapp)
            val encontrados = clientes.mapNotNull { existente ->
                val mesmoNome =
                    normalizarNomeComparacao(existente.nome) == nomeComparado
                val mesmoTelefone =
                    normalizarTelefone(existente.whatsapp) == telefoneComparado
                if (mesmoNome || mesmoTelefone) {
                    ClienteDuplicado(existente, mesmoNome, mesmoTelefone)
                } else {
                    null
                }
            }
            if (encontrados.isNotEmpty()) {
                duplicados = encontrados
                clientePendente = candidato
                return
            }
        }

        onSalvar(candidato)
    }

    val statusCalculado = when {
        statusModo == "ativo" || statusModo == "vencido" -> statusModo
        vencimento.isBefore(LocalDate.now()) -> "vencido"
        else -> "ativo"
    }
    val (statusCor, statusFundo) = coresStatus(statusCalculado)
    val painelAtual = if (painelOpcao == "Personalizado") painelCustom.trim() else painelOpcao
    val saldoPainelAtual = if (painelAtual.isNotBlank()) saldosCreditos[painelAtual] ?: 0 else null
    val creditosPreview = creditos.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val duplicadosDigitacao = if (cliente == null) {
        val nomeComparado = normalizarNomeComparacao(nome)
        val digitosTelefone = somenteDigitos(whats.text)
        val telefoneComparado = normalizarTelefone(digitosTelefone)
        clientes.filter { existente ->
            val mesmoNome = nomeComparado.length >= 2 &&
                normalizarNomeComparacao(existente.nome) == nomeComparado
            val mesmoTelefone = digitosTelefone.length in 10..13 &&
                normalizarTelefone(existente.whatsapp) == telefoneComparado
            mesmoNome || mesmoTelefone
        }
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (cliente == null) "Novo cliente" else "Editar cliente",
                modifier = Modifier.weight(1f),
                fontSize = 17.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onFechar) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Fechar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        OutlinedButton(
            onClick = { abrirAgenda() },
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Icon(
                Icons.Outlined.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                "Importar da agenda",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(14.dp))

        CampoTexto(
            rotulo = "Nome do cliente",
            valor = nome,
            onValor = { nome = it },
            placeholder = "Ex.: Ana Beatriz Souza",
            leading = {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        )

        CampoTextoFormatado(
            rotulo = "Número do WhatsApp",
            valor = whats,
            onValor = { novo ->
                whats = formatarTelefoneComCursor(novo)
            },
            placeholder = "(11) 98765-4321",
            keyboardType = KeyboardType.Phone,
            leading = {
                Icon(
                    IconeWhatsApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        )

        if (duplicadosDigitacao.isNotEmpty()) {
            Text(
                "Já existe um cliente com este nome ou telefone. Ao salvar, você poderá confirmar se deseja adicionar mesmo assim.",
                modifier = Modifier.padding(bottom = 12.dp),
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
        }

        CampoTextoFormatado(
            rotulo = "Valor do plano",
            valor = valor,
            onValor = { novo ->
                val digitos = somenteDigitos(novo.text).take(9)
                val formatado = formatarValorEntrada(digitos)
                valor = TextFieldValue(formatado, selection = TextRange(formatado.length))
            },
            placeholder = "0,00",
            keyboardType = KeyboardType.Number,
            leading = {
                Text(
                    "R$",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )

        TituloCampo("Painel do cliente")
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (PAINEIS_PADRAO + "Personalizado").forEach { opcao ->
                val ativo = painelOpcao == opcao
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            painelOpcao = if (ativo) "" else opcao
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
        if (painelOpcao == "Personalizado") {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = painelCustom,
                onValueChange = { painelCustom = it.take(30) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nome do painel", fontSize = 11.sp) },
                singleLine = true,
                shape = FormaMedia,
                colors = coresCampo()
            )
        }

        Spacer(Modifier.height(14.dp))
        TituloCampo("Custo de crédito (por mês)")
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = creditos,
            onValueChange = { creditos = somenteDigitos(it).take(9) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("0", fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Toll,
                    contentDescription = null,
                    tint = Color(0xFF0EA5E9),
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            shape = FormaMedia,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = coresCampo()
        )
        Text(
            "Créditos consumidos do painel por mês renovado.",
            modifier = Modifier.padding(top = 5.dp),
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (saldoPainelAtual != null) {
            val saldoDepois = saldoPainelAtual - creditosPreview
            Text(
                if (creditosPreview > 0)
                    "Saldo de $painelAtual: $saldoPainelAtual créditos → após renovar: $saldoDepois"
                else
                    "Saldo de $painelAtual: $saldoPainelAtual créditos",
                modifier = Modifier.padding(top = 3.dp),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (saldoDepois < 0) corAtraso() else MaterialTheme.colorScheme.primary
            )
            Text(
                "O cálculo considera os créditos por mês renovado. Os pontos são exibidos separadamente.",
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (creditosPreview > 0 && saldoDepois < 0) {
                Text(
                    "O saldo ficará negativo. Adicione créditos no relatório.",
                    modifier = Modifier.padding(top = 2.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = corAtraso()
                )
            }
        } else {
            Text(
                "Selecione um painel para ver o saldo de créditos.",
                modifier = Modifier.padding(top = 3.dp),
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(14.dp))
        TituloCampo("Pontos do cliente")
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = pontos,
            onValueChange = { pontos = somenteDigitos(it).take(9) },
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
            colors = coresCampo()
        )
        Text(
            "Quantidade personalizada de pontos.",
            modifier = Modifier.padding(top = 5.dp),
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))
        TituloCampo("Data de vencimento")
        Spacer(Modifier.height(6.dp))
        CampoData(data = vencimento, onClick = { mostrarDatePicker = true })
        Text(
            "Usada para calcular o status automático.",
            modifier = Modifier.padding(top = 5.dp),
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))
        TituloCampo("Status do cliente")
        Spacer(Modifier.height(6.dp))
        Segmentado(
            opcoes = listOf("auto" to "Automático", "ativo" to "Ativo", "vencido" to "Vencido"),
            selecionado = statusModo,
            onSelecionar = { statusModo = it }
        )

        Spacer(Modifier.height(9.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaMedia,
            color = statusFundo,
            border = BorderStroke(
                1.dp,
                statusCor.copy(alpha = 0.32f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusCor)
                )
                Column {
                    Text(
                        (if (statusModo == "auto") "Status automático: " else "Status manual: ") +
                            (if (statusCalculado == "vencido") "Vencido" else "Ativo"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (statusModo == "auto")
                            "Atualizado pela data de vencimento."
                        else
                            "Definido manualmente; a data não altera o status.",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        CampoTexto(
            rotulo = "Observações (opcional)",
            valor = observacoes,
            onValor = { observacoes = it.take(300) },
            placeholder = "Ex.: prefere contato pela manhã, paga via Pix...",
            singleLine = false,
            minLines = 2
        )

        if (erro != null) {
            Spacer(Modifier.height(4.dp))
            ErroTexto(erro!!)
        }

        Button(
            onClick = { salvar() },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Salvar cliente", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }

        if (cliente != null) {
            TextButton(
                onClick = { confirmarExclusao = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text(
                    "Excluir cliente",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    if (mostrarDatePicker) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = vencimento
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { millis ->
                        vencimento = Instant.ofEpochMilli(millis)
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

    if (clientePendente != null && duplicados.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {
                clientePendente = null
                duplicados = emptyList()
            },
            title = { Text("Cliente já existe") },
            text = {
                Column {
                    Text(
                        "Já existe um cliente com o mesmo nome ou telefone:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    duplicados.take(3).forEach { duplicado ->
                        val motivos = buildList {
                            if (duplicado.mesmoNome) add("mesmo nome")
                            if (duplicado.mesmoTelefone) add("mesmo telefone")
                        }.joinToString(" e ")
                        Text(
                            "• ${duplicado.cliente.nome}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${formatarTelefone(duplicado.cliente.whatsapp)} · $motivos",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(5.dp))
                    }
                    if (duplicados.size > 3) {
                        Text(
                            "+ ${duplicados.size - 3} outro(s) cliente(s) parecido(s)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(5.dp))
                    }
                    Text(
                        "Deseja adicionar mesmo assim?",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pendente = clientePendente
                        clientePendente = null
                        duplicados = emptyList()
                        if (pendente != null) onSalvar(pendente)
                    }
                ) {
                    Text("Adicionar mesmo assim")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        clientePendente = null
                        duplicados = emptyList()
                    }
                ) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    if (confirmarExclusao && cliente != null) {
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text("Excluir cliente?") },
            text = { Text("O cadastro e o histórico de pagamentos de ${cliente.nome} serão removidos.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarExclusao = false
                    onExcluir(cliente.id)
                }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExclusao = false }) {
                    Text("Cancelar")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

private fun formatarTelefoneComCursor(
    valor: TextFieldValue,
    maxDigitos: Int = 13
): TextFieldValue {
    val texto = valor.text
    val cursor = valor.selection.end.coerceIn(0, texto.length)
    val digitosAntes = somenteDigitos(texto.substring(0, cursor)).length
    val digitos = somenteDigitos(texto).take(maxDigitos)
    val formatado = formatarTelefone(digitos)
    if (digitosAntes == 0) {
        val inicio = if (formatado.startsWith("+55 ")) 4 else 0
        return TextFieldValue(formatado, selection = TextRange(inicio))
    }
    var cont = 0
    var pos = formatado.length
    for (i in formatado.indices) {
        if (formatado[i].isDigit()) {
            cont++
            if (cont == digitosAntes) {
                pos = i + 1
                while (pos < formatado.length && !formatado[pos].isDigit()) pos++
                break
            }
        }
    }
    return TextFieldValue(
        formatado,
        selection = TextRange(pos.coerceIn(0, formatado.length))
    )
}

@Composable
private fun CampoTexto(
    rotulo: String,
    valor: String,
    onValor: (String) -> Unit,
    placeholder: String,
    leading: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    TituloCampo(rotulo)
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, fontSize = 13.sp) },
        leadingIcon = leading,
        singleLine = singleLine,
        minLines = minLines,
        shape = FormaMedia,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
        colors = coresCampo()
    )
    Spacer(Modifier.height(13.dp))
}

@Composable
private fun CampoTextoFormatado(
    rotulo: String,
    valor: TextFieldValue,
    onValor: (TextFieldValue) -> Unit,
    placeholder: String,
    leading: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    TituloCampo(rotulo)
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, fontSize = 13.sp) },
        leadingIcon = leading,
        singleLine = true,
        shape = FormaMedia,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
        colors = coresCampo()
    )
    Spacer(Modifier.height(13.dp))
}

@Composable
private fun coresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Verde,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
)
