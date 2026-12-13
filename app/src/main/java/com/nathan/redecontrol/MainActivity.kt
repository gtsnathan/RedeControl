package com.nathan.redecontrol

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeviceUnknown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            ) {
                ScanScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(vm: ScanViewModel = viewModel()) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RedeControl") },
                actions = {
                    IconButton(onClick = { vm.resetKnown() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Zerar conhecidos")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.start() },
                icon = {
                    if (vm.scanning) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null)
                    }
                },
                text = { Text(if (vm.scanning) "Escaneando..." else "Escanear rede") }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            vm.subnet?.let { sub ->
                Text(
                    "Sub-rede: $sub.0/24   •   ${vm.devices.size} aparelho(s)",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (vm.newCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                ) {
                    Text(
                        "⚠  ${vm.newCount} aparelho(s) novo(s) na rede",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp)
            ) {
                items(vm.devices) { dev -> DeviceCard(dev, ctx, scope) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceCard(dev: Device, ctx: Context, scope: CoroutineScope) {
    ElevatedCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(iconFor(dev.type), contentDescription = null, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            dev.ip,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (dev.isNew) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "● NOVO",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    if (dev.hostname.isNotBlank()) {
                        Text(dev.hostname, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (dev.vendor.isNotBlank()) {
                Text("Fabricante: ${dev.vendor}", style = MaterialTheme.typography.bodySmall)
            }
            if (dev.mac.isNotBlank()) {
                Text(
                    "MAC: ${dev.mac}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
            if (dev.openPorts.isNotEmpty()) {
                Text(
                    "Portas: ${dev.openPorts.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            dev.services.forEach { s ->
                Text("• $s", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val webPort = dev.openPorts.firstOrNull { it in listOf(80, 8080, 443) }
                if (webPort != null) {
                    TextButton(onClick = { DeviceActions.openWeb(ctx, dev.ip, webPort) }) {
                        Icon(Icons.Default.Language, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("Abrir web")
                    }
                }
                if (554 in dev.openPorts) {
                    TextButton(onClick = { DeviceActions.openRtsp(ctx, dev.ip) }) {
                        Icon(Icons.Default.Videocam, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("Ver câmera")
                    }
                }
                if (5555 in dev.openPorts) {
                    TextButton(onClick = { DeviceActions.adbHint(ctx, dev.ip) }) {
                        Icon(Icons.Default.PhoneAndroid, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("ADB")
                    }
                }
                if (dev.mac.isNotBlank()) {
                    TextButton(onClick = { scope.launch { DeviceActions.wakeOnLan(ctx, dev.mac) } }) {
                        Icon(Icons.Default.Power, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("Ligar (WoL)")
                    }
                }
                TextButton(onClick = { DeviceActions.copyIp(ctx, dev.ip) }) {
                    Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp)); Text("Copiar IP")
                }
            }
        }
    }
}

fun iconFor(type: DeviceType): ImageVector = when (type) {
    DeviceType.CAMERA -> Icons.Default.Videocam
    DeviceType.ANDROID -> Icons.Default.PhoneAndroid
    DeviceType.PRINTER -> Icons.Default.Print
    DeviceType.IOT -> Icons.Default.Memory
    DeviceType.COMPUTER -> Icons.Default.Computer
    DeviceType.WEB -> Icons.Default.Language
    DeviceType.UNKNOWN -> Icons.Default.DeviceUnknown
}
