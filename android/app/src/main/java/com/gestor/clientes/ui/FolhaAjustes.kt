package com.gestor.clientes.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestor.clientes.data.Preferencias
import com.gestor.clientes.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class AtualizacaoInfo(val versao: String, val url: String)

private sealed interface ResultadoAtualizacao {
    data class Disponivel(val info: AtualizacaoInfo) : ResultadoAtualizacao
    data object Atualizado : ResultadoAtualizacao
    data object Erro : ResultadoAtualizacao
}

private suspend fun buscarUltimaVersao(): AtualizacaoInfo? = withContext(Dispatchers.IO) {
    var conexao: HttpURLConnection? = null
    try {
        conexao = (URL("https://api.github.com/repos/eliteiptvpel/Gestify/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Gestify")
        }
        if (conexao.responseCode !in 200..299) return@withContext null
        val texto = conexao.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(texto)
        val versao = json.optString("tag_name").removePrefix("v").trim()
        val url = json.optString("html_url").ifBlank {
            "https://github.com/eliteiptvpel/Gestify/releases/latest"
        }
        if (versao.isBlank()) null else AtualizacaoInfo(versao, url)
    } catch (e: Exception) {
        null
    } finally {
        conexao?.disconnect()
    }
}

private fun versaoRemotaMaior(remota: String, atual: String): Boolean {
    val a = remota.split(".").map { it.toIntOrNull() ?: 0 }
    val b = atual.split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

@Composable
fun FolhaAjustes(
    prefs: Preferencias,
    tema: String,
    onTema: (String) -> Unit,
    onLembretes: (Boolean) -> Unit,
    onAbrirRelatorio: () -> Unit,
    onFechar: () -> Unit
) {
    var tplLembrete by remember { mutableStateOf(prefs.tplLembrete) }
    var tplAtraso by remember { mutableStateOf(prefs.tplAtraso) }
    var lembretes by remember { mutableStateOf(prefs.lembretes) }
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var verificandoAtualizacao by remember { mutableStateOf(false) }
    var resultadoAtualizacao by remember { mutableStateOf<ResultadoAtualizacao?>(null) }

    fun verificarAtualizacao() {
        if (verificandoAtualizacao) return
        verificandoAtualizacao = true
        escopo.launch {
            val info = buscarUltimaVersao()
            verificandoAtualizacao = false
            resultadoAtualizacao = when {
                info == null -> ResultadoAtualizacao.Erro
                versaoRemotaMaior(info.versao, BuildConfig.VERSION_NAME) ->
                    ResultadoAtualizacao.Disponivel(info)
                else -> ResultadoAtualizacao.Atualizado
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        CabecalhoFolha("Ajustes", onFechar)
        Spacer(Modifier.height(2.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FormaMedia)
                .clickable(onClick = onAbrirRelatorio),
            shape = FormaMedia,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Relatório de recebimentos",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Veja o total recebido em cada mês",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FormaMedia)
                .clickable(enabled = !verificandoAtualizacao) { verificarAtualizacao() },
            shape = FormaMedia,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.SystemUpdateAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Verificar atualizações",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (verificandoAtualizacao) "Consultando o GitHub..."
                        else "Veja se há uma versão nova disponível",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (verificandoAtualizacao) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        TituloCampo("Tema do app")
        Spacer(Modifier.height(7.dp))
        Segmentado(
            opcoes = listOf(
                "light" to "Claro",
                "dark" to "Escuro",
                "system" to "Sistema"
            ),
            selecionado = tema,
            onSelecionar = onTema
        )

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Lembretes de vencimento",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Avisa 3 dias antes e no dia do vencimento",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = lembretes,
                onCheckedChange = {
                    lembretes = it
                    onLembretes(it)
                }
            )
        }

        Spacer(Modifier.height(16.dp))
        TituloCampo("Mensagem de WhatsApp")
        Spacer(Modifier.height(10.dp))
        TemplateCampo(
            rotulo = "Lembrete (antes de vencer)",
            valor = tplLembrete,
            onValor = {
                tplLembrete = it
                prefs.tplLembrete = it
            }
        )
        Spacer(Modifier.height(11.dp))
        TemplateCampo(
            rotulo = "Cobrança (em atraso)",
            valor = tplAtraso,
            onValor = {
                tplAtraso = it
                prefs.tplAtraso = it
            }
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Use {nome}, {valor} e {vencimento}. As mensagens são salvas automaticamente; se ficarem em branco, usamos o texto padrão.",
            fontSize = 9.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Seus dados ficam salvos somente neste aparelho.",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Gestify · versão ${BuildConfig.VERSION_NAME}",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    resultadoAtualizacao?.let { resultado ->
        when (resultado) {
            is ResultadoAtualizacao.Disponivel -> AlertDialog(
                onDismissRequest = { resultadoAtualizacao = null },
                title = { Text("Nova versão disponível") },
                text = {
                    Text(
                        "A versão ${resultado.info.versao} está disponível. " +
                            "Você está na ${BuildConfig.VERSION_NAME}."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            resultadoAtualizacao = null
                            try {
                                contexto.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(resultado.info.url))
                                )
                            } catch (_: Exception) {
                                // Sem navegador disponível.
                            }
                        }
                    ) {
                        Text("Abrir atualização")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { resultadoAtualizacao = null }) {
                        Text("Agora não")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )

            ResultadoAtualizacao.Atualizado -> AlertDialog(
                onDismissRequest = { resultadoAtualizacao = null },
                title = { Text("Tudo atualizado") },
                text = {
                    Text("Você já está na versão mais recente (${BuildConfig.VERSION_NAME}).")
                },
                confirmButton = {
                    TextButton(onClick = { resultadoAtualizacao = null }) {
                        Text("OK")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )

            ResultadoAtualizacao.Erro -> AlertDialog(
                onDismissRequest = { resultadoAtualizacao = null },
                title = { Text("Não foi possível verificar") },
                text = {
                    Text("Confira sua conexão com a internet e tente novamente.")
                },
                confirmButton = {
                    TextButton(onClick = { resultadoAtualizacao = null }) {
                        Text("OK")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
private fun TemplateCampo(
    rotulo: String,
    valor: String,
    onValor: (String) -> Unit
) {
    TituloCampo(rotulo)
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
        maxLines = 4,
        shape = FormaMedia,
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Verde,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}
