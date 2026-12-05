package com.dg.vpnpro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class VpnServer(
    val host: String, val ip: String, val country: String, val countryCode: String,
    val ping: Long, val speed: Long, val sessions: Int, val configBase64: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DgVpnApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DgVpnApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var servers by remember { mutableStateOf<List<VpnServer>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Toque em atualizar para consultar os servidores públicos.") }
    var selectedServer by remember { mutableStateOf<VpnServer?>(null) }

    fun loadServers() {
        scope.launch {
            loading = true
            message = "Consultando a lista pública VPN Gate..."
            try {
                val result = withContext(Dispatchers.IO) { fetchVpnGateServers() }
                servers = result
                message = if (result.isEmpty()) "Nenhum servidor OpenVPN disponível neste momento." else "${result.size} servidores encontrados. A disponibilidade pode mudar."
            } catch (_: Exception) {
                message = "Não foi possível carregar. Verifique sua internet e tente novamente."
            } finally { loading = false }
        }
    }

    MaterialTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("DG VPN PRO") }) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Text("⌂") }, label = { Text("Início") })
                    NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Text("◎") }, label = { Text("Servidores") })
                    NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Text("⚙") }, label = { Text("Ajustes") })
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> Column(Modifier.fillMaxSize().padding(padding).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("DG VPN PRO", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("Servidores públicos VPN Gate", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))
                    Text(selectedServer?.let { "Selecionado: ${it.country} (${it.ip})" } ?: "Escolha um servidor na aba Servidores.")
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = { selectedTab = 1; if (servers.isEmpty()) loadServers() }) { Text("Ver servidores") }
                    Spacer(Modifier.height(12.dp))
                    Text("A conexão é realizada pelo cliente OpenVPN instalado no aparelho. Esta tela não simula uma conexão ativa.", style = MaterialTheme.typography.bodySmall)
                }
                1 -> Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { loadServers() }, enabled = !loading) { Text(if (loading) "Carregando..." else "Atualizar lista") }
                        Text("VPN Gate", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(message, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    if (servers.isEmpty() && !loading) Text("A lista é fornecida por voluntários. Toque em Atualizar lista.")
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(servers, key = { it.host }) { server ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${server.country} • ${server.host}", style = MaterialTheme.typography.titleMedium)
                                    Text("IP: ${server.ip} | Ping: ${server.ping} ms | Sessões: ${server.sessions}", style = MaterialTheme.typography.bodySmall)
                                    Text("Velocidade anunciada: ${formatSpeed(server.speed)}", style = MaterialTheme.typography.bodySmall)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { selectedServer = server; selectedTab = 0 }) { Text("Selecionar") }
                                        Button(onClick = {
                                            selectedServer = server
                                            try {
                                                val bytes = Base64.decode(server.configBase64, Base64.DEFAULT)
                                                val file = File(context.cacheDir, "DG-VPN-${server.countryCode}-${server.host}.ovpn")
                                                file.writeBytes(bytes)
                                                val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/x-openvpn-profile")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Importar perfil OpenVPN"))
                                            } catch (_: Exception) {
                                                message = "Não foi possível abrir o perfil. Instale um cliente OpenVPN e tente novamente."
                                            }
                                        }) { Text("Importar perfil") }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
                    Text("Configurações", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    Text("Versão 2.0 — lista pública VPN Gate")
                    Spacer(Modifier.height(8.dp))
                    Text("Servidores operados por voluntários. Evite bancos, senhas e dados sensíveis.")
                    Spacer(Modifier.height(8.dp))
                    Text("Instale um cliente OpenVPN, importe o perfil e confirme a solicitação de VPN do Android.")
                    Spacer(Modifier.height(8.dp))
                    Text("O DG VPN PRO ainda não contém um motor OpenVPN próprio.")
                }
            }
        }
    }
}

private fun fetchVpnGateServers(): List<VpnServer> {
    val connection = (URL("https://www.vpngate.net/api/iphone/").openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 20000
        requestMethod = "GET"
        setRequestProperty("User-Agent", "DG-VPN-PRO-Android")
    }
    try {
        val csv = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return csv.lineSequence().filter { it.isNotBlank() && !it.startsWith("*") && !it.startsWith("#") }
            .mapNotNull { line ->
                val c = parseCsvLine(line)
                if (c.size < 15 || c[14].isBlank()) return@mapNotNull null
                VpnServer(c[0], c[1], c[5], c[6], c[3].toLongOrNull() ?: 9999L,
                    c[4].toLongOrNull() ?: 0L, c[7].toIntOrNull() ?: 0, c[14])
            }
            .filter { it.host.isNotBlank() && it.ip.isNotBlank() }
            .sortedWith(compareBy<VpnServer> { it.ping }.thenByDescending { it.speed })
            .take(80).toList()
    } finally { connection.disconnect() }
}

private fun parseCsvLine(line: String): List<String> {
    val values = mutableListOf<String>()
    val current = StringBuilder()
    var quoted = false
    var i = 0
    while (i < line.length) {
        val ch = line[i]
        when {
            ch == '"' && quoted && i + 1 < line.length && line[i + 1] == '"' -> { current.append('"'); i++ }
            ch == '"' -> quoted = !quoted
            ch == ',' && !quoted -> { values.add(current.toString()); current.setLength(0) }
            else -> current.append(ch)
        }
        i++
    }
    values.add(current.toString())
    return values
}

private fun formatSpeed(bitsPerSecond: Long): String =
    String.format(java.util.Locale.US, "%.1f Mbps", bitsPerSecond / 1_000_000.0)
