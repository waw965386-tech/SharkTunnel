package com.sharktunnel.app

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.net.URL

data class Server(
    val name: String,
    val type: String,
    val host: String = "",
    val port: Int = 0,
    val config: String = ""
)

class MainActivity : ComponentActivity() {
    private var selected: Server? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var servers by remember { mutableStateOf<List<Server>>(emptyList()) }
                var status by remember { mutableStateOf("Loading servers...") }

                LaunchedEffect(Unit) {
                    Thread {
                        try {
                            val text = URL(SERVERS_URL).readText()
                            val arr = JSONObject(text).getJSONArray("servers")
                            val list = mutableListOf<Server>()
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                list.add(
                                    Server(
                                        o.optString("name"),
                                        o.optString("type"),
                                        o.optString("host"),
                                        o.optInt("port"),
                                        o.optString("config")
                                    )
                                )
                            }
                            runOnUiThread {
                                servers = list
                                status = "Choose a server"
                            }
                        } catch (e: Exception) {
                            runOnUiThread { status = "Error: " + e.message }
                        }
                    }.start()
                }

                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Shark Tunnel", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(status)
                    Spacer(Modifier.height(16.dp))
                    LazyColumn {
                        items(servers) { server ->
                            Card(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF12202E))
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(server.name, color = Color.White)
                                    Text(server.type.uppercase(), color = Color(0xFF00E5FF))
                                    Spacer(Modifier.height(8.dp))
                                    Button(onClick = {
                                        selected = server
                                        status = "Connecting: " + server.name
                                        val prepare = VpnService.prepare(this@MainActivity)
                                        if (prepare != null) {
                                            startActivityForResult(prepare, 1)
                                        } else {
                                            startVpn()
                                        }
                                    }) { Text("CONNECT") }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            startService(Intent(this@MainActivity, SharkVpnService::class.java).setAction("STOP"))
                            status = "Disconnected"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) { Text("DISCONNECT") }
                }
            }
        }
    }

    private fun startVpn() {
        val s = selected ?: return
        val i = Intent(this, SharkVpnService::class.java)
        i.putExtra("name", s.name)
        i.putExtra("type", s.type)
        i.putExtra("host", s.host)
        i.putExtra("port", s.port)
        i.putExtra("config", s.config)
        startService(i)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1 && resultCode == Activity.RESULT_OK) startVpn()
    }

    companion object {
        const val SERVERS_URL = "PUT-YOUR-RAW-SERVERS-URL-HERE"
    }
}
