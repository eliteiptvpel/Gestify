package com.gestor.clientes.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AtualizacaoInfo(
    val versao: String,
    val apkUrl: String,
    val releaseUrl: String
)

suspend fun buscarUltimaVersao(): AtualizacaoInfo? = withContext(Dispatchers.IO) {
    var conexao: HttpURLConnection? = null
    try {
        conexao = (URL("https://api.github.com/repos/eliteiptvpel/Gestify/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Gestify")
        }
        if (conexao.responseCode !in 200..299) return@withContext null
        val texto = conexao.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(texto)
        val versao = json.optString("tag_name").removePrefix("v").trim()
        val releaseUrl = json.optString("html_url").ifBlank {
            "https://github.com/eliteiptvpel/Gestify/releases/latest"
        }
        var apkUrl = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val nome = asset.optString("name")
                if (nome.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url")
                    if (apkUrl.isNotBlank()) break
                }
            }
        }
        if (versao.isBlank() || apkUrl.isBlank()) {
            null
        } else {
            AtualizacaoInfo(versao, apkUrl, releaseUrl)
        }
    } catch (e: Exception) {
        null
    } finally {
        conexao?.disconnect()
    }
}

fun versaoRemotaMaior(remota: String, atual: String): Boolean {
    val a = remota.split(".").map { it.toIntOrNull() ?: 0 }
    val b = atual.split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

suspend fun baixarApk(
    context: Context,
    info: AtualizacaoInfo,
    onProgress: suspend (Float) -> Unit
): File? = withContext(Dispatchers.IO) {
    val pasta = File(context.cacheDir, "updates").apply { mkdirs() }
    val nomeSeguro = info.versao.replace(Regex("[^0-9A-Za-z._-]"), "_")
    val destino = File(pasta, "Gestify-$nomeSeguro.apk")
    if (destino.exists()) destino.delete()
    var conexao: HttpURLConnection? = null
    try {
        conexao = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "Gestify")
        }
        if (conexao.responseCode !in 200..299) return@withContext null
        val total = conexao.contentLengthLong
        var baixado = 0L
        var ultimoPercentual = -1
        conexao.inputStream.use { entrada ->
            destino.outputStream().use { saida ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val lido = entrada.read(buffer)
                    if (lido <= 0) break
                    saida.write(buffer, 0, lido)
                    baixado += lido
                    if (total > 0) {
                        val percentual = ((baixado * 100) / total).toInt().coerceIn(0, 100)
                        if (percentual != ultimoPercentual) {
                            ultimoPercentual = percentual
                            withContext(Dispatchers.Main) {
                                onProgress(percentual / 100f)
                            }
                        }
                    }
                }
            }
        }
        if (destino.length() <= 0L) {
            destino.delete()
            null
        } else {
            destino
        }
    } catch (e: Exception) {
        destino.delete()
        null
    } finally {
        conexao?.disconnect()
    }
}

fun instalarApk(context: Context, arquivo: File) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        Toast.makeText(
            context,
            "Permita a instalação de apps desconhecidos para o Gestify e toque em Atualizar novamente.",
            Toast.LENGTH_LONG
        ).show()
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
        return
    }
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            arquivo
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Não foi possível abrir o instalador. Tente novamente.",
            Toast.LENGTH_LONG
        ).show()
    }
}
