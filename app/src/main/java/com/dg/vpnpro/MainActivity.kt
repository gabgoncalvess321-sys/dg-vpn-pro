package com.dg.vpnpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DgVpnApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DgVpnApp() {
    var selectedTab by remember { mutableStateOf(0) }
    val countries = listOf("Brasil", "Estados Unidos", "Alemanha", "Reino Unido", "Japão", "Canadá")

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("DG VPN PRO") }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Text("⌂") },
                        label = { Text("Início") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Text("◎") },
                        label = { Text("Servidores") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Text("⚙") },
                        label = { Text("Ajustes") }
                    )
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("DG VPN PRO", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(12.dp))
                    Text("Sua interface VPN está pronta para configuração.")
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = {}, enabled = false) { Text("Conectar") }
                    Spacer(Modifier.height(12.dp))
                    Text("Conexão indisponível: configure um protocolo e servidores autorizados.")
                }
                1 -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    items(countries) { country ->
                        ListItem(
                            headlineContent = { Text(country) },
                            supportingContent = { Text("Servidor demonstrativo — ainda não conectado") }
                        )
                        HorizontalDivider()
                    }
                }
                else -> Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
                    Text("Configurações", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    Text("Versão 1.0")
                    Text("A conexão real será ativada após integrar um motor VPN e endpoints autorizados.")
                }
            }
        }
    }
}
