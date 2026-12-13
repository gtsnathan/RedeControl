package com.nathan.redecontrol

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Ações sobre aparelhos que EXPÕEM um serviço controlável.
 * Nada aqui "invade": tudo usa protocolos/endereços públicos do aparelho na sua rede.
 */
object DeviceActions {

    fun openWeb(ctx: Context, ip: String, port: Int) {
        val scheme = if (port == 443) "https" else "http"
        val url = if (port == 80 || port == 443) "$scheme://$ip" else "$scheme://$ip:$port"
        openUri(ctx, url, "Nenhum navegador disponível")
    }

    /** Abre o stream RTSP da câmera num player externo (VLC, etc.). */
    fun openRtsp(ctx: Context, ip: String) {
        openUri(ctx, "rtsp://$ip:554", "Instale um player RTSP (ex: VLC) para abrir a câmera")
    }

    fun copyIp(ctx: Context, ip: String) {
        val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
        cb.setPrimaryClip(android.content.ClipData.newPlainText("IP", ip))
        toast(ctx, "IP copiado: $ip")
    }

    fun adbHint(ctx: Context, ip: String) {
        toast(ctx, "ADB Wi-Fi ativo. No PC: adb connect $ip:5555")
    }

    /** Envia o "magic packet" de Wake-on-LAN para ligar um PC pelo MAC. */
    suspend fun wakeOnLan(ctx: Context, mac: String, broadcast: String = "255.255.255.255") {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val macBytes = mac.split(Regex("[:-]")).map { it.toInt(16).toByte() }.toByteArray()
                require(macBytes.size == 6)
                val packet = ByteArray(6 + 16 * macBytes.size)
                for (i in 0 until 6) packet[i] = 0xFF.toByte()
                var i = 6
                while (i < packet.size) {
                    System.arraycopy(macBytes, 0, packet, i, macBytes.size)
                    i += macBytes.size
                }
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.send(
                        DatagramPacket(packet, packet.size, InetAddress.getByName(broadcast), 9)
                    )
                }
                true
            }.getOrDefault(false)
        }
        toast(ctx, if (ok) "Magic packet enviado" else "Falha ao enviar WoL")
    }

    private fun openUri(ctx: Context, uri: String, errorMsg: String) {
        runCatching {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure { toast(ctx, errorMsg) }
    }

    private fun toast(ctx: Context, msg: String) =
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}
