package com.gestor.clientes.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.gestor.clientes.MainActivity
import com.gestor.clientes.R
import com.gestor.clientes.data.Preferencias
import com.gestor.clientes.data.Repositorio
import com.gestor.clientes.util.formatarMoeda
import java.time.LocalDate
import java.time.ZonedDateTime

const val CANAL_LEMBRETES = "vencimentos_diarios_v2"
private const val CANAL_ANTIGO = "lembretes"
private const val ACAO_LEMBRETE = "com.gestor.clientes.LEMBRETE_VENCIMENTO"
private const val TRABALHO_LEGADO = "lembretes_vencimento"

fun criarCanalLembretes(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val gerenciador = context.getSystemService(NotificationManager::class.java)
        gerenciador?.deleteNotificationChannel(CANAL_ANTIGO)

        val som = Uri.parse(
            "android.resource://${context.packageName}/${R.raw.notificacao_vencimento}"
        )
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val canal = NotificationChannel(
            CANAL_LEMBRETES,
            "Vencimentos diários",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisa às 9h, 12h e 19h30 a quantidade de vencimentos do dia"
            setSound(som, atributos)
            enableVibration(true)
        }
        gerenciador?.createNotificationChannel(canal)
    }
}

fun permissaoRuntimeNotificacaoConcedida(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= 33) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else true
}

fun permissaoNotificacaoConcedida(context: Context): Boolean {
    val ctx = context.applicationContext
    return permissaoRuntimeNotificacaoConcedida(ctx) &&
        NotificationManagerCompat.from(ctx).areNotificationsEnabled()
}

fun alarmesExatosPermitidos(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val gerenciador = context.getSystemService(AlarmManager::class.java) ?: return false
    return gerenciador.canScheduleExactAlarms()
}

fun canalLembretesAtivo(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
    val ctx = context.applicationContext
    criarCanalLembretes(ctx)
    val gerenciador = ctx.getSystemService(NotificationManager::class.java) ?: return false
    val canal = gerenciador.getNotificationChannel(CANAL_LEMBRETES) ?: return false
    return canal.importance != NotificationManager.IMPORTANCE_NONE
}

fun notificacoesPodemTocar(context: Context): Boolean =
    permissaoNotificacaoConcedida(context) &&
        canalLembretesAtivo(context) &&
        alarmesExatosPermitidos(context)

fun estaIgnorandoOtimizacaoBateria(context: Context): Boolean {
    val gerenciador = context.getSystemService(PowerManager::class.java) ?: return false
    return gerenciador.isIgnoringBatteryOptimizations(context.packageName)
}

private fun iniciarConfiguracao(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Throwable) {
    }
}

fun abrirConfigNotificacoes(context: Context) {
    val ctx = context.applicationContext
    val principal = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    }
    try {
        principal.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(principal)
    } catch (_: Throwable) {
        iniciarConfiguracao(
            ctx,
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${ctx.packageName}")
            )
        )
    }
}

fun abrirConfigAlarmesExatos(context: Context) {
    val ctx = context.applicationContext
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        try {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${ctx.packageName}")
            )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
            return
        } catch (_: Throwable) {
        }
    }
    abrirConfigNotificacoes(ctx)
}

fun abrirConfigBateria(context: Context) {
    val ctx = context.applicationContext
    try {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    } catch (_: Throwable) {
        iniciarConfiguracao(
            ctx,
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${ctx.packageName}")
            )
        )
    }
}

private val HORARIOS_LEGADOS = listOf(9 to 0, 12 to 0, 19 to 30)

private fun nomeTrabalho(hora: Int, minuto: Int): String =
    "lembretes_vencimento_%02d%02d".format(hora, minuto)

private fun intentLembrete(context: Context, indice: Int): Intent =
    Intent(context, LembreteReceiver::class.java).apply {
        action = "$ACAO_LEMBRETE.$indice"
    }

private fun pendingIntentLembrete(
    context: Context,
    indice: Int,
    hora: Int,
    minuto: Int
): PendingIntent {
    val intent = intentLembrete(context, indice).apply {
        putExtra("hora", hora)
        putExtra("minuto", minuto)
    }
    return PendingIntent.getBroadcast(
        context,
        2000 + indice,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun proximoHorario(hora: Int, minuto: Int): Long {
    val agora = ZonedDateTime.now()
    var proxima = agora.withHour(hora).withMinute(minuto).withSecond(0).withNano(0)
    if (!proxima.isAfter(agora)) proxima = proxima.plusDays(1)
    return proxima.toInstant().toEpochMilli()
}

/**
 * Agenda um alarme exato para cada horário. Diferente do WorkManager, o
 * AlarmManager dispara no minuto configurado e o próprio receptor reagenda
 * o alarme para o dia seguinte.
 */
fun agendarLembretes(context: Context) {
    val ctx = context.applicationContext
    cancelarTrabalhosLegados(ctx)

    val gerenciador = ctx.getSystemService(AlarmManager::class.java) ?: return
    cancelarAlarmesExistentes(ctx, gerenciador)

    val horarios = Preferencias(ctx).horariosLembretes
        .take(Preferencias.MAX_HORARIOS_LEMBRETE)
    horarios.forEachIndexed { indice, horario ->
        val hora = horario / 60
        val minuto = horario % 60
        val pendente = pendingIntentLembrete(ctx, indice, hora, minuto)
        val disparo = proximoHorario(hora, minuto)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !gerenciador.canScheduleExactAlarms()
            ) {
                // Sem a permissão de alarme exato, mantém o lembrete funcionando
                // no modo mais próximo permitido pelo sistema.
                gerenciador.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    disparo,
                    pendente
                )
            } else {
                gerenciador.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    disparo,
                    pendente
                )
            }
        } catch (_: SecurityException) {
            try {
                gerenciador.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    disparo,
                    pendente
                )
            } catch (_: Throwable) {
            }
        } catch (_: Throwable) {
        }
    }
}

fun cancelarLembretes(context: Context) {
    val ctx = context.applicationContext
    cancelarTrabalhosLegados(ctx)

    val gerenciador = ctx.getSystemService(AlarmManager::class.java) ?: return
    cancelarAlarmesExistentes(ctx, gerenciador)
}

private fun cancelarAlarmesExistentes(context: Context, gerenciador: AlarmManager) {
    repeat(Preferencias.MAX_HORARIOS_LEMBRETE) { indice ->
        val pendente = pendingIntentLembrete(context, indice, 0, 0)
        gerenciador.cancel(pendente)
        pendente.cancel()
    }
}

private fun cancelarTrabalhosLegados(context: Context) {
    try {
        val gerenciador = WorkManager.getInstance(context)
        gerenciador.cancelUniqueWork(TRABALHO_LEGADO)
        HORARIOS_LEGADOS.forEach { (hora, minuto) ->
            gerenciador.cancelUniqueWork(nomeTrabalho(hora, minuto))
        }
    } catch (_: Throwable) {
        // A versão atual não usa mais WorkManager para os lembretes.
    }
}

@SuppressLint("MissingPermission")
fun enviarNotificacaoVencimentos(context: Context): Boolean {
    val ctx = context.applicationContext
    criarCanalLembretes(ctx)

    val prefs = Preferencias(ctx)
    if (!prefs.lembretes) return false
    if (!permissaoNotificacaoConcedida(ctx)) return false

    val clientes = Repositorio(ctx).listarClientes()
    val hoje = LocalDate.now()
    val vencendoHoje = clientes.filter { it.vencimento == hoje }
    val quantidade = vencendoHoje.size

    val mensagem = when (quantidade) {
        0 -> "Seu sistema não tem vencimentos nesta data."
        1 -> "Seu sistema tem 1 vencimento nesta data."
        else -> "Seu sistema tem $quantidade vencimentos nesta data."
    }
    val detalhes = vencendoHoje
        .take(8)
        .joinToString("\n") { "${it.nome} · ${formatarMoeda(it.valorCentavos)}" }
    val textoCompleto = if (detalhes.isBlank()) mensagem else "$mensagem\n\n$detalhes"

    val intent = Intent(ctx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendente = PendingIntent.getActivity(
        ctx, 0, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notificacao = NotificationCompat.Builder(ctx, CANAL_LEMBRETES)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle("Vencimentos de hoje")
        .setContentText(mensagem)
        .setStyle(NotificationCompat.BigTextStyle().bigText(textoCompleto))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setOnlyAlertOnce(false)
        .setAutoCancel(true)
        .setContentIntent(pendente)
        .build()

    val gerenciadorNotificacoes = NotificationManagerCompat.from(ctx)
    // Cancela a notificação anterior para que cada horário toque o som novamente.
    gerenciadorNotificacoes.cancel(1001)
    gerenciadorNotificacoes.notify(1001, notificacao)
    return true
}

class LembreteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        val prefs = Preferencias(ctx)
        if (!prefs.lembretes) {
            cancelarLembretes(ctx)
            return
        }
        try {
            enviarNotificacaoVencimentos(ctx)
        } catch (_: Throwable) {
        } finally {
            // SEMPRE reagenda, mesmo que a notificação falhe, para não parar
            // os avisos dos próximos dias.
            try {
                agendarLembretes(ctx)
            } catch (_: Throwable) {
            }
        }
    }
}

class ReinicioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val acao = intent.action ?: return
        if (acao == Intent.ACTION_BOOT_COMPLETED ||
            acao == Intent.ACTION_MY_PACKAGE_REPLACED ||
            acao == Intent.ACTION_TIME_CHANGED ||
            acao == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val ctx = context.applicationContext
            try {
                if (Preferencias(ctx).lembretes) {
                    agendarLembretes(ctx)
                } else {
                    cancelarLembretes(ctx)
                }
            } catch (_: Throwable) {
            }
        }
    }
}

/**
 * Mantido apenas para que agendamentos antigos do WorkManager possam ser
 * cancelados sem erro de classe. Não envia mais notificações: o envio agora
 * é feito pelo alarme exato em LembreteReceiver.
 */
class LembreteWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    override fun doWork(): Result = Result.success()
}
