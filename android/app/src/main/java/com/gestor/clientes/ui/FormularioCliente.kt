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
import com.gestor.clientes.util.parseCentavos
import com.gestor.clientes.util.somenteDigitos
import com.gestor.clientes.util.formatarData
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val OPCOES_PLANO = listOf(
    1 to "Mensal",
    2 to "Bimestral",
    3 to "Trimestral",
    6 to "Semestral",
    12 to "Anual",
    -1 to "Personalizado"
)

private val PAINEIS_PADRAO = listOf("Spark", "Supercine", "Fast", "Upplay")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioCliente(
    cliente: Cliente?,
    onSalvar: (Cliente) -> Unit,
    onExcluir: (Long) -> Unit,
    onFechar: () -> Unit,
    saldosCreditos: Map<String, Int> = emptyMap()
) {
    val contexto = LocalContext.current
    var nome by remember(cliente?.id) { mutableStateOf(cliente?.nome ?: "") }
    var whats by remember(cliente?.id) {
        val inicial = cliente?.let { formatarTelefone(it.whatsapp) } ?: ""
        mutableStateOf(TextFieldValue(inicial, selection = TextRange(inicial.length)))
    }
    var valor by remember(cliente?.id) {
        val inicial = cliente?.let { formatarValorEntrada(it.valorCentavos.toString()) } ?: ""
        mutableStateOf(TextFieldValue(inicial, selection = TextRange(inicial.length)))
    }
    var vencimento by remember(cliente?.id) {
        mutableStateOf(cliente?.vencimento ?: LocalDate.now().plusMonths(1))
    }
    var periodo by remember(cliente?.id) { mutableStateOf(cliente?.periodoMeses ?: 1) }
    var planoCustom by remember(cliente?.id) {
        mutableStateOf((cliente?.periodoMeses ?: 1) !in listOf(1, 2, 3, 6, 12))
    }
    var customMeses by remember(cliente?.id) {
        mutableStateOf(
            if ((cliente?.periodoMeses ?: 1) !in listOf(1, 2, 3, 6, 12))
                (cliente?.periodoMeses ?: 2).toString()
            else "2"
        )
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

    val launcherContato = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) {
            resultado.data?.data?.let { uri ->
                lerContatoDaAgenda(contexto, uri)?.let { (nomeContato, telefone) ->
                    if (nomeContato.isNotBlank()) nome = nomeContato
                    val telefoneFormatado = formatarTelefone(telefone)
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
        val cents = parseCentavos(valor.text)
        val meses = if (planoCustom) customMeses.toIntOrNull() ?: 0 else periodo

        if (nomeLimpo.length < 2) {
            erro = "Informe o nome do cliente."
            return
        }
        if (digitos.length < 10) {
            erro = "Informe um WhatsApp válido com DDD."
            return
        }
        if (cents <= 0L) {
            erro = "Informe o valor do plano."
            return
        }
        if (meses !in 1..36) {
            erro = "Informe a periodicidade em meses (1 a 36)."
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

        onSalvar(
            Cliente(
                id = cliente?.id ?: 0L,
                nome = nomeLimpo,
                whatsapp = digitos,
                vencimento = vencimento,
                valorCentavos = cents,
                periodoMeses = meses,
                painel = painelFinal,
                pontos = pontosQtd,
                creditos = creditosQtd,
                observacoes = observacoes.trim(),
                statusModo = statusModo,
                criadoEm = cliente?.criadoEm ?: LocalDate.now()
            )
        )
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
                val digitos = somenteDigitos(novo.text).take(11)
                val formatado = formatarTelefone(digitos)
                whats = TextFieldValue(formatado, selection = TextRange(formatado.length))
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

        TituloCampo("Plano / periodicidade")
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OPCOES_PLANO.forEach { (meses, rotulo) ->
                val ativo = if (meses == -1) planoCustom else (!planoCustom && periodo == meses)
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            if (meses == -1) {
                                planoCustom = true
                            } else {
                                planoCustom = false
                                periodo = meses
                            }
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
                        rotulo,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (ativo) Color.White
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (planoCustom) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customMeses,
                onValueChange = { customMeses = somenteDigitos(it).take(2) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("A cada quantos meses?", fontSize = 11.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = FormaMedia,
                colors = coresCampo()
            )
        }

        Spacer(Modifier.height(14.dp))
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
        TituloCampo("Custo de crédito (por renovação)")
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
            "Créditos consumidos do painel a cada renovação.",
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
