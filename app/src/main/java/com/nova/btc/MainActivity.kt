package com.nova.btc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.security.MessageDigest
import kotlin.system.measureNanoTime

private val Navy = Color(0xFF07111F)
private val Panel = Color(0xFF111F31)
private val Cyan = Color(0xFF55E0D0)
private val Muted = Color(0xFF9AAFC3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NovaApp() }
    }
}

@Composable
private fun NovaApp() {
    var page by remember { mutableStateOf("Home") }
    var address by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("—") }
    var txCount by remember { mutableStateOf("—") }
    var status by remember { mutableStateOf("Add a public BTC address to check it") }
    var loading by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var hashesPerSecond by remember { mutableLongStateOf(0L) }
    var totalHashes by remember { mutableLongStateOf(0L) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(running) {
        if (running) {
            val digest = MessageDigest.getInstance("SHA-256")
            while (isActive && running) {
                var count = 0L
                val elapsed = measureNanoTime {
                    val until = System.nanoTime() + 1_000_000_000L
                    while (System.nanoTime() < until) {
                        digest.digest("NOVA-BTC-LOCAL-TEST-$count".toByteArray())
                        count++
                    }
                }
                hashesPerSecond = (count * 1_000_000_000L / elapsed.coerceAtLeast(1L))
                totalHashes += count
            }
        } else hashesPerSecond = 0L
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan, background = Navy, surface = Panel,
        onPrimary = Navy, onBackground = Color.White, onSurface = Color.White
    )) {
        Column(Modifier.fillMaxSize().background(Navy)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text("NOVA", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text("BITCOIN COMPANION", color = Cyan, fontSize = 11.sp, letterSpacing = 3.sp)
                Spacer(Modifier.height(24.dp))
                when (page) {
                    "Home" -> {
                        Text("Your Bitcoin overview", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("VERIFIED WALLET BALANCE", color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(balance, color = Cyan, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                            Text("BTC · Read-only address lookup", color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(12.dp))
                            Text("Transactions: $txCount", color = Color.White)
                        }
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("NOVA MINING LAB", color = Muted, fontSize = 11.sp)
                            Text("Local SHA-256 benchmark", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("Tests your phone's hashing speed. It is NOT Bitcoin mining and earns no BTC.", color = Muted, fontSize = 13.sp)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { page = "Mining" }, modifier = Modifier.fillMaxWidth()) { Text("Open Mining Lab") }
                        }
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("SECURITY FIRST", color = Cyan, fontWeight = FontWeight.Bold)
                            Text("Only use a public receiving address. Never enter a seed phrase or private key in NOVA BTC.", color = Muted, fontSize = 13.sp)
                        }
                    }
                    "Wallet" -> {
                        Text("Wallet tracker", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Paste your public Bitcoin receiving address. This app never asks for your recovery phrase.", color = Muted)
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(value = address, onValueChange = { address = it.trim() }, modifier = Modifier.fillMaxWidth(), label = { Text("Public BTC address") }, placeholder = { Text("bc1… or 1… or 3…") }, singleLine = true)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            if (address.length in 26..90 && address.all { it.isLetterOrDigit() }) {
                                loading = true
                                status = "Checking public blockchain data…"
                            } else status = "That address doesn't look valid. Check it and try again."
                        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Checking…" else "Check balance") }
                        LaunchedEffect(loading, address) {
                            if (loading) {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val connection = URL("https://blockchain.info/rawaddr/$address?limit=0").openConnection()
                                        connection.connectTimeout = 10000
                                        connection.readTimeout = 10000
                                        val json = JSONObject(connection.getInputStream().bufferedReader().use { it.readText() })
                                        val sats = json.optLong("final_balance", 0L)
                                        val txs = json.optInt("n_tx", 0)
                                        String.format(java.util.Locale.US, "%.8f", sats / 100_000_000.0) to txs.toString()
                                    }
                                }
                                result.onSuccess {
                                    balance = it.first
                                    txCount = it.second
                                    status = "Balance updated from public blockchain data."
                                }.onFailure {
                                    status = "Couldn't reach the public blockchain service. Check your connection and try again."
                                }
                                loading = false
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(status, color = Muted, fontSize = 13.sp)
                        if (address.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(address)) }) { Text("Copy address") }
                        }
                    }
                    else -> {
                        Text("Mining Lab", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        PanelCard {
                            Text("PHONE SHA-256 TEST", color = Cyan, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            Text(if (running) "Benchmark running" else "Ready to test", color = Muted)
                            Text("%,d".format(hashesPerSecond), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                            Text("hashes per second", color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Total test hashes: %,d".format(totalHashes), color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = { running = !running }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (running) "Stop benchmark" else "Start benchmark")
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("Important distinction", color = Cyan, fontWeight = FontWeight.Bold)
                            Text("This measures local SHA-256 calculations only. It does not connect to a mining pool, submit Bitcoin shares, or earn rewards. Real Bitcoin mining requires specialized ASIC hardware and a pool account.", color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(Panel).padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Home", "Wallet", "Mining").forEach { item ->
                    TextButton(onClick = { page = item }) {
                        Text(item, color = if (page == item) Cyan else Muted, fontWeight = if (page == item) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), content = content)
    }
}
