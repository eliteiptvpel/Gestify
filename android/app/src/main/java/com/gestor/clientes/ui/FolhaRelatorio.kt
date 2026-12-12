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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestor.clientes.data.Cliente
import com.gestor.clientes.data.Repositorio
import com.gestor.clientes.util.formatarData
import com.gestor.clientes.util.formatarMoeda
import com.gestor.clientes.util.rotuloMesAno
import com.gestor.clientes.util.statusEfetivo
import java.time.LocalDate

@Composable
fun FolhaRelatorio(
    clientes: List<Cliente>,
    repositorio: Repositorio,
    onFechar: () -> Unit
) {
    val hoje = LocalDate.now()
    var mes by remember { mutableStateOf(hoje.monthValue) }
    var ano by remember { mutableStateOf(hoje.year) }
    val todos = remember { repositorio.listarTodosPagamentos() }

    val linhas = todos.filter {
        it.pagamento.data.year == ano && it.pagamento.data.monthValue == mes
    }
    val total = linhas.sumOf { it.pagamento.valorCentavos }
    val atraso = clientes.filter { statusEfetivo(it, hoje) == "vencido" }
        .sumOf { it.valorCentavos }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        CabecalhoFolha("Relatório de recebimentos", onFechar)
        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = {
                if (mes == 1) { mes = 12; ano -= 1 } else mes -= 1
            }) {
                Icon(
                    Icons.Outlined.ChevronLeft,
                    contentDescription = "Mês anterior",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                rotuloMesAno(mes, ano),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = {
                if (mes == 12) { mes = 1; ano += 1 } else mes += 1
            }) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Próximo mês",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CaixaResumo(
                rotulo = "Recebido no mês",
                valor = formatarMoeda(total),
                sub = "${linhas.size} ${if (linhas.size == 1) "pagamento" else "pagamentos"}",
                modifier = Modifier.weight(1f)
            )
            CaixaResumo(
                rotulo = "Em atraso hoje",
                valor = formatarMoeda(atraso),
                sub = "saldo atual",
                cor = corAtraso(),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        if (linhas.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "Nenhum pagamento em ${rotuloMesAno(mes, ano).lowercase()}.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 12.dp),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            linhas.forEachIndexed { index, item ->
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
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(item.cliente.nome, tamanho = 34.dp, fonte = 11.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.cliente.nome,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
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
                    Spacer(Modifier.width(8.dp))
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

@Composable
private fun CaixaResumo(
    rotulo: String,
    valor: String,
    sub: String,
    modifier: Modifier = Modifier,
    cor: androidx.compose.ui.graphics.Color? = null
) {
    Surface(
        modifier = modifier,
        shape = FormaMedia,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(
                rotulo.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                valor,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cor ?: MaterialTheme.colorScheme.onSurface
            )
            Text(
                sub,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
