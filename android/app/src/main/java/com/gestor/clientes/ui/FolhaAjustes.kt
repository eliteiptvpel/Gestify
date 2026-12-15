package com.gestor.clientes.ui

import android.app.TimePickerDialog
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gestor.clientes.data.Preferencias
import com.gestor.clientes.BuildConfig
import com.gestor.clientes.notifications.abrirConfigAlarmesExatos
import com.gestor.clientes.notifications.abrirConfigBateria
import com.gestor.clientes.notifications.abrirConfigNotificacoes
import com.gestor.clientes.notifications.alarmesExatosPermitidos
import com.gestor.clientes.notifications.canalLembretesAtivo
import com.gestor.clientes.notifications.estaIgnorandoOtimizacaoBateria
import com.gestor.clientes.notifications.permissaoNotificacaoConcedida

@Composable
fun FolhaAjustes(
    prefs: Preferencias,
    tema: String,
    onTema: (String) -> Unit,
    onLembretes: (Boolean) -> Unit,
    onHorariosLembretes: (List<Int>) -> Unit,
    onTestarNotificacao: () -> Unit,
    onReagendarNotificacoes: () -> Unit,
    onAbrirRelatorio: () -> Unit,
    onVerificarAtualizacoes: () -> Unit,
    onFechar: () -> Unit
) {
    val contexto = LocalContext.current
    var tplLembrete by remember { mutableStateOf(prefs.tplLembrete) }
    var tplAtraso by remember { mutableStateOf(prefs.tplAtraso) }
    var lembretes by remember { mutableStateOf(prefs.lembretes) }
    var horarios by remember { mutableStateOf(prefs.horariosLembretes) }
    var statusRefresh by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) statusRefresh += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificacoesPermitidas = remember(statusRefresh, lembretes) {
        permissaoNotificacaoConcedida(contexto)
    }
    val canalAtivo = remember(statusRefresh, lembretes) {
        canalLembretesAtivo(contexto)
    }
    val alarmesExatos = remember(statusRefresh, lembretes) {
        alarmesExatosPermitidos(contexto)
    }
    val bateriaLivre = remember(statusRefresh, lembretes) {
        estaIgnorandoOtimizacaoBateria(contexto)
    }

    fun aplicarHorarios(novos: List<Int>) {
        val organizados = novos
            .distinct()
            .sorted()
            .take(Preferencias.MAX_HORARIOS_LEMBRETE)
        horarios = organizados
        onHorariosLembretes(organizados)
    }

    fun sugerirHorario(): Int {
        val sugestoes = listOf(
            9 * 60, 12 * 60, 19 * 60 + 30,
            8 * 60, 10 * 60, 11 * 60, 13 * 60, 14 * 60,
            15 * 60, 16 * 60, 17 * 60, 18 * 60, 20 * 60, 21 * 60
        )
        return sugestoes.firstOrNull { it !in horarios } ?: (9 * 60)
    }

    fun abrirSeletorHorario(indice: Int?, atual: Int) {
        TimePickerDialog(
            contexto,
            { _, hora, minuto ->
                val escolhido = hora * 60 + minuto
                val existente = horarios.indexOf(escolhido)
                if (existente >= 0 && existente != indice) {
                    Toast.makeText(
                        contexto,
                        "Este horário já está configurado.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val novos = if (indice == null) {
                        horarios + escolhido
                    } else {
                        horarios.toMutableList().also { it[indice] = escolhido }
                    }
                    aplicarHorarios(novos)
                }
            },
            atual / 60,
            atual % 60,
            DateFormat.is24HourFormat(contexto)
        ).show()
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
                .clickable { onVerificarAtualizacoes() },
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
                        "Baixe e instale a versão mais recente pelo app",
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
                    "Notificações de vencimentos",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Avisa a quantidade de vencimentos do dia nos horários configurados",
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

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Horários das notificações",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${horarios.size} ${if (horarios.size == 1) "vez" else "vezes"} ao dia",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Verde
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "A notificação toca em cada horário abaixo. Toque em Alterar para escolher outro horário.",
            fontSize = 9.5.sp,
            lineHeight = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        horarios.forEachIndexed { indice, horario ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        horarioEmTexto(horario),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { abrirSeletorHorario(indice, horario) }) {
                        Text(
                            "Alterar",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = {
                            aplicarHorarios(horarios.filterIndexed { i, _ -> i != indice })
                        },
                        enabled = horarios.size > 1,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Remover ${horarioEmTexto(horario)}",
                            tint = if (horarios.size > 1) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        TextButton(
            onClick = { abrirSeletorHorario(null, sugerirHorario()) },
            enabled = horarios.size < Preferencias.MAX_HORARIOS_LEMBRETE,
            modifier = Modifier.padding(start = 2.dp)
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                "Adicionar horário",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "Até ${Preferencias.MAX_HORARIOS_LEMBRETE} horários por dia. Mínimo de 1 horário.",
            fontSize = 9.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (lembretes) {
            TextButton(
                onClick = onTestarNotificacao,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(
                    "Enviar notificação de teste",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FormaMedia,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        "Diagnóstico das notificações",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    DiagnosticoLinha(
                        rotulo = "Permissão de notificações",
                        ok = notificacoesPermitidas,
                        acaoTexto = "Liberar",
                        onAcao = { abrirConfigNotificacoes(contexto) }
                    )
                    DiagnosticoLinha(
                        rotulo = "Canal Vencimentos diários",
                        ok = canalAtivo,
                        acaoTexto = "Abrir",
                        onAcao = { abrirConfigNotificacoes(contexto) }
                    )
                    DiagnosticoLinha(
                        rotulo = "Alarmes exatos",
                        ok = alarmesExatos,
                        acaoTexto = "Permitir",
                        onAcao = { abrirConfigAlarmesExatos(contexto) }
                    )
                    DiagnosticoLinha(
                        rotulo = "Bateria sem restrição",
                        ok = bateriaLivre,
                        acaoTexto = "Ajustar",
                        onAcao = { abrirConfigBateria(contexto) }
                    )
                    TextButton(
                        onClick = onReagendarNotificacoes,
                        modifier = Modifier.padding(top = 2.dp),
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                    ) {
                        Text(
                            "Reagendar notificações",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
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
}

@Composable
private fun DiagnosticoLinha(
    rotulo: String,
    ok: Boolean,
    acaoTexto: String,
    onAcao: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (ok) Verde else MaterialTheme.colorScheme.error)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            rotulo,
            modifier = Modifier.weight(1f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (ok) {
            Text(
                "OK",
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Verde
            )
        } else {
            TextButton(
                onClick = onAcao,
                modifier = Modifier.height(28.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text(
                    acaoTexto,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun horarioEmTexto(minutoDoDia: Int): String =
    "%02d:%02d".format(minutoDoDia / 60, minutoDoDia % 60)

@Composable
private fun TemplateCampo(
    rotulo: String,
    valor: String,
    onValor: (String) -> Unit
) {    TituloCampo(rotulo)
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
