package com.gestor.clientes.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.util.formatarData
import com.gestor.clientes.util.formatarMoeda
import com.gestor.clientes.util.formatarTelefone
import com.gestor.clientes.util.formatarValorEntrada
import com.gestor.clientes.util.parseCentavos
import com.gestor.clientes.util.somenteDigitos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaPagamento(
    cliente: Cliente,
    onConfirmar: (LocalDate, Long, Int) -> Unit,
    onFechar: () -> Unit
) {
    var valorRecebido by remember {
        val inicial = formatarValorEntrada(cliente.valorCentavos.toString())
        mutableStateOf(TextFieldValue(inicial, selection = TextRange(inicial.length)))
    }
    var meses by remember { mutableStateOf("1") }
    var data by remember { mutableStateOf(LocalDate.now()) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val plano = cliente.valorCentavos
    val mesesNumero = meses.toIntOrNull()?.coerceIn(1, 36) ?: 1
    val textoPrazo = if (mesesNumero == 1) "1 mês" else "$mesesNumero meses"
    val vencimentoVencido = cliente.vencimento.isBefore(data)
    val baseVencimento = if (vencimentoVencido) data else cliente.vencimento
    val proximoVencimento = baseVencimento.plusMonths(mesesNumero.toLong())
    val textoBase = if (vencimentoVencido) {
        "a partir da data do pagamento"
    } else {
        "a partir do vencimento atual"
    }
    val creditosTotais = cliente.creditos * mesesNumero
    val creditoTexto = if (cliente.painel.isNotBlank() && cliente.creditos > 0)
        " Também consome $creditosTotais créditos do painel ${cliente.painel} " +
            "(${cliente.creditos} × $mesesNumero)."
    else ""

    fun confirmar() {
        erro = null
        val recebido = parseCentavos(valorRecebido.text)
        val mesesInformados = meses.toIntOrNull()
        if (recebido <= 0L) {
            erro = "Informe o valor recebido."
            return
        }
        if (mesesInformados == null || mesesInformados !in 1..36) {
            erro = "Informe os meses de renovação (1 a 36)."
            return
        }
        onConfirmar(data, recebido, mesesInformados)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        CabecalhoFolha("Registrar pagamento", onFechar)
        Spacer(Modifier.height(2.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FormaMedia,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(cliente.nome, tamanho = 34.dp, fonte = 12.sp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        cliente.nome,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (cliente.vencimento.isBefore(LocalDate.now()))
                            "Venceu em ${formatarData(cliente.vencimento)}"
                        else "Vence em ${formatarData(cliente.vencimento)}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    formatarTelefone(cliente.whatsapp),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(13.dp))
        CaixaValor(
            rotulo = "Valor do plano",
            valor = formatarMoeda(plano),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(13.dp))
        TituloCampo("Valor recebido")
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = valorRecebido,
            onValueChange = { novo ->
                val digitos = somenteDigitos(novo.text).take(9)
                val formatado = formatarValorEntrada(digitos)
                valorRecebido = TextFieldValue(formatado, selection = TextRange(formatado.length))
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

        Spacer(Modifier.height(13.dp))
        TituloCampo("Meses de renovação")
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = meses,
            onValueChange = { meses = somenteDigitos(it).take(2) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("1", fontSize = 13.sp) },
            suffix = { Text("meses", fontSize = 11.sp) },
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
            "O vencimento avança $textoPrazo $textoBase. " +
                "Próximo vencimento: ${formatarData(proximoVencimento)}.",
            modifier = Modifier.padding(top = 5.dp),
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(13.dp))
        TituloCampo("Data do pagamento")
        Spacer(Modifier.height(6.dp))
        CampoData(data = data, onClick = { mostrarDatePicker = true })

        Spacer(Modifier.height(13.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(11.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "O vencimento passa para ${formatarData(proximoVencimento)} e o status volta para automático. O valor recebido entra nos relatórios do mês.$creditoTexto",
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (erro != null) {
            Spacer(Modifier.height(10.dp))
            ErroTexto(erro!!)
        }

        Spacer(Modifier.height(13.dp))
        Button(
            onClick = { confirmar() },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Confirmar pagamento", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
    }

    if (mostrarDatePicker) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = data.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { millis ->
                        data = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    mostrarDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) { Text("Cancelar") }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            DatePicker(state = estado)
        }
    }
}

@Composable
private fun CaixaValor(
    rotulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    corValor: androidx.compose.ui.graphics.Color? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                rotulo.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                valor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = corValor ?: MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
