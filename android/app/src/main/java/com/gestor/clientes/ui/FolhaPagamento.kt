package com.gestor.clientes.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.util.formatarData
import com.gestor.clientes.util.formatarMoeda
import com.gestor.clientes.util.formatarTelefone
import com.gestor.clientes.util.formatarValorEntrada
import com.gestor.clientes.util.parseCentavos
import com.gestor.clientes.util.rotuloPlano
import com.gestor.clientes.util.somenteDigitos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaPagamento(
    cliente: Cliente,
    onConfirmar: (LocalDate, Long, Long) -> Unit,
    onFechar: () -> Unit
) {
    var desconto by remember { mutableStateOf(TextFieldValue("")) }
    var data by remember { mutableStateOf(LocalDate.now()) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val plano = cliente.valorCentavos
    val descontoCents = parseCentavos(desconto.text).coerceAtMost(plano)
    val recebido = (plano - descontoCents).coerceAtLeast(0L)
    val meses = cliente.periodoMeses
    val textoPrazo = if (meses == 1) "1 mês" else "$meses meses"

    fun confirmar() {
        erro = null
        val d = parseCentavos(desconto.text)
        if (d > plano) {
            erro = "O desconto não pode ser maior que o valor do plano."
            return
        }
        onConfirmar(data, recebido, descontoCents)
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CaixaValor(
                rotulo = "Valor do plano",
                valor = formatarMoeda(plano),
                modifier = Modifier.weight(1f)
            )
            CaixaValor(
                rotulo = "Valor recebido",
                valor = formatarMoeda(recebido),
                corValor = corSucesso(),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(13.dp))
        TituloCampo("Desconto (opcional)")
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = desconto,
            onValueChange = { novo ->
                val digitos = somenteDigitos(novo.text).take(9)
                val formatado = formatarValorEntrada(digitos)
                desconto = TextFieldValue(formatado, selection = TextRange(formatado.length))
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
        Text(
            "O valor recebido é calculado com o desconto aplicado.",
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
                    "O vencimento avança $textoPrazo (plano ${rotuloPlano(meses).lowercase()}) e o status volta para automático. O pagamento fica salvo no histórico do cliente.",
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
