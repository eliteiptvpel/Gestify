package com.gestor.clientes.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestor.clientes.util.formatarData
import com.gestor.clientes.util.iniciaisDe
import com.gestor.clientes.util.textoStatus
import java.time.LocalDate

@Composable
fun Avatar(
    nome: String,
    modifier: Modifier = Modifier,
    tamanho: Dp = 44.dp,
    fonte: TextUnit = 14.sp
) {
    val forma = RoundedCornerShape(tamanho * 0.30f)
    Box(
        modifier = modifier
            .size(tamanho)
            .clip(forma)
            .background(brushAvatar(nome))
            .border(1.dp, Color.White.copy(alpha = 0.14f), forma),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = iniciaisDe(nome),
            color = Color.White,
            fontSize = fonte,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp
        )
    }
}

@Composable
fun SeloStatus(status: String, modifier: Modifier = Modifier) {
    val (textoCor, fundo) = coresStatus(status)
    Surface(
        modifier = modifier,
        color = fundo,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(textoCor)
            )
            Text(
                text = textoStatus(status),
                color = textoCor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun SeloPlano(meses: Int, modifier: Modifier = Modifier) {
    if (meses <= 1) return
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(5.dp)
    ) {
        Text(
            text = "${meses}m",
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SeloPainel(
    painel: String,
    modifier: Modifier = Modifier,
    comLink: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    if (painel.isBlank()) return
    val cor = if (comLink) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .widthIn(max = if (comLink) 96.dp else 82.dp)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            ),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(
            1.dp,
            if (comLink) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = painel,
                modifier = Modifier.weight(1f, fill = false),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (comLink) {
                Icon(
                    Icons.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = cor,
                    modifier = Modifier.size(9.dp)
                )
            }
        }
    }
}

@Composable
fun SeloPontos(pontos: Int, modifier: Modifier = Modifier) {
    if (pontos <= 0) return
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(5.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                Icons.Outlined.Star,
                contentDescription = null,
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(8.dp)
            )
            Text(
                text = pontos.toString(),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatCard(
    rotulo: String,
    numero: Int,
    subtitulo: String,
    icone: ImageVector,
    corIcone: Color,
    fundoIcone: Color,
    modifier: Modifier = Modifier,
    selecionado: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val base = if (onClick != null) {
        modifier
            .clip(FormaGrande)
            .clickable(onClick = onClick)
    } else modifier
    Surface(
        modifier = base.height(96.dp),
        shape = FormaGrande,
        color = if (selecionado) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selecionado) 1.5.dp else 1.dp,
            if (selecionado) Verde else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rotulo.uppercase(),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(fundoIcone),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icone, contentDescription = null, tint = corIcone, modifier = Modifier.size(15.dp))
                }
            }
            Text(
                text = numero.toString(),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitulo,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CampoData(
    data: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(FormaMedia)
            .clickable(enabled = habilitado, onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = FormaMedia
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = formatarData(data),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun Segmentado(
    opcoes: List<Pair<String, String>>,
    selecionado: String,
    onSelecionar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(FormaMedia)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        opcoes.forEach { (valor, rotulo) ->
            val ativo = valor == selecionado
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onSelecionar(valor) },
                color = if (ativo) MaterialTheme.colorScheme.surface else Color.Transparent,
                shape = RoundedCornerShape(9.dp),
                shadowElevation = if (ativo) 1.dp else 0.dp
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = rotulo,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (ativo) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun BotaoWhatsApp(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tamanho: Dp = 38.dp
) {
    val escuro = temaEscuro()
    val fundo = if (escuro) Color(0x2610B981) else Color(0xFFE9F9EF)
    val borda = if (escuro) Color(0x4010B981) else Color(0xFFCBEFD9)
    val tinta = if (escuro) Color(0xFF34D399) else Color(0xFF12994A)
    Surface(
        modifier = modifier
            .size(tamanho)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = fundo,
        border = BorderStroke(1.dp, borda),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = IconeWhatsApp,
                contentDescription = "Abrir WhatsApp",
                tint = tinta,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun ErroTexto(texto: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = texto,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
fun TituloCampo(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto.uppercase(),
        modifier = modifier,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.45.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun CabecalhoFolha(titulo: String, onFechar: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = titulo,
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
}

@Composable
fun EspacadorVertical(altura: Dp) = Spacer(Modifier.height(altura))

@Composable
fun LinhaComDivisor() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline)
    )
    Spacer(Modifier.width(8.dp))
}
