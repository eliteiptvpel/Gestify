package com.gestor.clientes.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.gestor.clientes.util.diasAte
import com.gestor.clientes.util.formatarData
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

const val CANAL_LEMBRETES = "lembretes"

fun criarCanalLembretes(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val canal = NotificationChannel(
            CANAL_LEMBRETES,
            "Lembretes de vencimento",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos de clientes a vencer e em atraso"
        }
        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(canal)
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

fun agendarLembretes(context: Context) {
    val agora = ZonedDateTime.now()
    var proxima = agora.withHour(9).withMinute(0).withSecond(0).withNano(0)
    if (!proxima.isAfter(agora)) proxima = proxima.plusDays(1)
    val atraso = Duration.between(agora, proxima).toMillis().coerceAtLeast(1_000L)

    val pedido = PeriodicWorkRequestBuilder<LembreteWorker>(1, TimeUnit.DAYS)
        .setInitialDelay(atraso, TimeUnit.MILLISECONDS)
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "lembretes_vencimento",
        ExistingPeriodicWorkPolicy.UPDATE,
        pedido
    )
}

fun cancelarLembretes(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork("lembretes_vencimento")
}

class LembreteWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    @SuppressLint("MissingPermission")
    override fun doWork(): Result {
        val ctx = applicationContext
        criarCanalLembretes(ctx)

        val prefs = Preferencias(ctx)
        if (!prefs.lembretes) return Result.success()
        if (!permissaoNotificacaoConcedida(ctx)) return Result.success()

        val clientes = Repositorio(ctx).listarClientes()
        val hoje = LocalDate.now()
        val atrasados = clientes.filter { diasAte(it.vencimento, hoje) < 0 }
        val vencendo = clientes.filter { diasAte(it.vencimento, hoje) in 0..3 }

        if (atrasados.isEmpty() && vencendo.isEmpty()) return Result.success()

        val titulo = when {
            atrasados.isNotEmpty() && vencendo.isNotEmpty() -> "Clientes em atraso e a vencer"
            atrasados.isNotEmpty() -> "Clientes em atraso"
            else -> "Vencimentos próximos"
        }

        val detalhes = buildList {
            atrasados.take(3).forEach {
                add("${it.nome}: atrasado desde ${formatarData(it.vencimento)}")
            }
            vencendo.take(3).forEach {
                add("${it.nome}: vence ${formatarData(it.vencimento)}")
            }
            if (atrasados.size + vencendo.size > 6) add("e mais clientes...")
        }

        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendente = PendingIntent.getActivity(
            ctx, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacao = NotificationCompat.Builder(ctx, CANAL_LEMBRETES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(titulo)
            .setContentText(detalhes.firstOrNull() ?: "")
            .setStyle(NotificationCompat.BigTextStyle().bigText(detalhes.joinToString("\n")))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendente)
            .build()

        NotificationManagerCompat.from(ctx).notify(1001, notificacao)
        return Result.success()
    }
}
