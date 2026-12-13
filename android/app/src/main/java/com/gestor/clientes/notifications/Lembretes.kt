package com.gestor.clientes.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.gestor.clientes.MainActivity
import com.gestor.clientes.R
import com.gestor.clientes.data.Preferencias
import com.gestor.clientes.data.Repositorio
import com.gestor.clientes.util.formatarMoeda
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

const val CANAL_LEMBRETES = "vencimentos_diarios_v2"
private const val CANAL_ANTIGO = "lembretes"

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

fun permissaoNotificacaoConcedida(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= 33) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else true
}

private val HORARIOS_NOTIFICACAO = listOf(9 to 0, 12 to 0, 19 to 30)

private fun nomeTrabalho(hora: Int, minuto: Int): String =
    "lembretes_vencimento_%02d%02d".format(hora, minuto)

fun agendarLembretes(context: Context) {
    val gerenciador = WorkManager.getInstance(context)
    // Remove o agendamento antigo de uma vez por dia, se existir.
    gerenciador.cancelUniqueWork("lembretes_vencimento")

    val agora = ZonedDateTime.now()
    HORARIOS_NOTIFICACAO.forEach { (hora, minuto) ->
        var proxima = agora.withHour(hora).withMinute(minuto).withSecond(0).withNano(0)
        if (!proxima.isAfter(agora)) proxima = proxima.plusDays(1)
        val atraso = Duration.between(agora, proxima).toMillis().coerceAtLeast(1_000L)

        val pedido = PeriodicWorkRequestBuilder<LembreteWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(atraso, TimeUnit.MILLISECONDS)
            .build()

        gerenciador.enqueueUniquePeriodicWork(
            nomeTrabalho(hora, minuto),
            ExistingPeriodicWorkPolicy.UPDATE,
            pedido
        )
    }
}

fun cancelarLembretes(context: Context) {
    val gerenciador = WorkManager.getInstance(context)
    gerenciador.cancelUniqueWork("lembretes_vencimento")
    HORARIOS_NOTIFICACAO.forEach { (hora, minuto) ->
        gerenciador.cancelUniqueWork(nomeTrabalho(hora, minuto))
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
        .setAutoCancel(true)
        .setContentIntent(pendente)
        .build()

    NotificationManagerCompat.from(ctx).notify(1001, notificacao)
    return true
}

class LembreteWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    override fun doWork(): Result {
        enviarNotificacaoVencimentos(applicationContext)
        return Result.success()
    }
}
