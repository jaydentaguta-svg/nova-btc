package com.nova.btc

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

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
    var status by remember { mutableStateOf("Your balance has not been checked yet.") }
    var loading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    fun openExternal(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            // Keep the app usable if no browser is installed.
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan,
        background = Navy,
        surface = Panel,
        onPrimary = Navy,
        onBackground = Color.White,
        onSurface = Color.White
    )) {
        Column(Modifier.fillMaxSize().background(Navy)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text("NOVA", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text("BITCOIN REWARDS COMPANION", color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(22.dp))

                when (page) {
                    "Home" -> {
                        Text("Your Bitcoin hub", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("YOUR TRACKED BTC", color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(balance, color = Cyan, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                            Text("Read-only balance from the public Bitcoin network", color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Transactions: $txCount", color = Color.White)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { page = "Wallet" }, modifier = Modifier.fillMaxWidth()) { Text("Track my wallet") }
                        }
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("EARN REAL REWARDS", color = Cyan, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("Earn through third-party tasks and surveys, then withdraw to your own BTC wallet if Bitcoin cash-out is available for your account.", color = Muted, fontSize = 14.sp)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { page = "Earn" }, modifier = Modifier.fillMaxWidth()) { Text("Open earning options") }
                        }
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("NO FAKE MINING", color = Cyan, fontWeight = FontWeight.Bold)
                            Text("A phone cannot mine Bitcoin profitably. NOVA does not invent balances, promise daily income, or ask for your wallet recovery phrase.", color = Muted, fontSize = 13.sp)
                        }
                    }
                    "Earn" -> {
                        Text("Earning options", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("These are independent reward platforms, not NOVA-owned jobs. Check the offers and Bitcoin withdrawal option shown in your own account before spending time.", color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("FREECASH", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Games, surveys and product offers", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Freecash advertises BTC withdrawals, but the available tasks, payout methods and minimum depend on your region. Check the Cashout page first.", color = Muted, fontSize = 13.sp)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { openExternal("https://freecash.com/") }, modifier = Modifier.fillMaxWidth()) { Text("Open Freecash") }
                        }
                        Spacer(Modifier.height(12.dp))
                        PanelCard {
                            Text("COINTIPLY", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Surveys, games and partner offers", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Cointiply supports Bitcoin withdrawals for eligible accounts. Offer availability depends on country and partner inventory. Its published Bitcoin minimum is 50,000 Coins ($5).", color = Muted, fontSize = 13.sp)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { openExternal("https://www.cointiply.com/") }, modifier = Modifier.fillMaxWidth()) { Text("Open Cointiply") }
                        }
                        Spacer(Modifier.height(12.dp))
                        PanelCard {
                            Text("Protect your time and money", color = Cyan, fontWeight = FontWeight.Bold)
                            Text("Do not pay to unlock tasks, buy a package, or use a VPN to pretend you are in another country. A task only counts after the provider confirms it.", color = Muted, fontSize = 13.sp)
                        }
                    }
                    else -> {
                        Text("Bitcoin wallet", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Enter only your public BTC receiving address. Never enter a seed phrase or private key.", color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(value = address, onValueChange = { address = it.trim() }, modifier = Modifier.fillMaxWidth(), label = { Text("Public BTC address") }, placeholder = { Text("bc1… or 1… or 3…") }, singleLine = true)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val clean = address.trim()
                                val looksValid = clean.length in 26..90 && clean.all { it.isLetterOrDigit() } &&
                                    (clean.startsWith("bc1", ignoreCase = true) || clean.startsWith("1") || clean.startsWith("3"))
                                if (!looksValid) {
                                    status = "That does not look like a standard Bitcoin address. Check it and try again."
                                } else {
                                    loading = true
                                    status = "Checking the public Bitcoin network…"
                                    scope.launch {
                                        try {
                                            val result = withContext(Dispatchers.IO) {
                                                val connection = URL("https://mempool.space/api/address/$clean").openConnection() as HttpURLConnection
                                                connection.requestMethod = "GET"
                                                connection.connectTimeout = 10000
                                                connection.readTimeout = 10000
                                                try {
                                                    if (connection.responseCode != 200) error("Blockchain service error")
                                                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                                                    val stats = json.getJSONObject("chain_stats")
                                                    val sats = stats.optLong("funded_txo_sum") - stats.optLong("spent_txo_sum")
                                                    val txs = stats.optInt("tx_count")
                                                    String.format(Locale.US, "%.8f", sats / 100_000_000.0) to txs.toString()
                                                } finally {
                                                    connection.disconnect()
                                                }
                                            }
                                            balance = result.first
                                            txCount = result.second
                                            status = "Balance refreshed from mempool.space."
                                        } catch (_: Exception) {
                                            status = "Could not fetch the balance. Check your connection and address, then try again."
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (loading) "Checking…" else "Check balance") }
                        Spacer(Modifier.height(12.dp))
                        Text(status, color = Muted, fontSize = 13.sp)
                        if (address.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(address)) }) { Text("Copy public address") }
                        }
                        Spacer(Modifier.height(14.dp))
                        PanelCard {
                            Text("Wallet safety", color = Cyan, fontWeight = FontWeight.Bold)
                            Text("NOVA only reads public blockchain information. It cannot spend your Bitcoin and will never request your recovery words.", color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 6.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Home", "Earn", "Wallet").forEach { item ->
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
