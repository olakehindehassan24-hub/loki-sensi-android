package com.lokisensi.v3

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

private val Ink = Color(0xFF07110E)
private val Panel = Color(0xFF10231C)
private val Green = Color(0xFF22D39A)
private val Gold = Color(0xFFE4BD70)
private val Muted = Color(0xFF9AB0A5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LokiApp { url -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
    }
}

private suspend fun supabaseAuth(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
    val conn = (URL("${BuildConfig.SUPABASE_URL}/auth/v1/$path").openConnection() as HttpURLConnection)
    try {
        conn.requestMethod = "POST"
        conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val result = stream.bufferedReader().use { it.readText() }
        if (conn.responseCode !in 200..299) throw IllegalStateException(JSONObject(result).optString("msg", JSONObject(result).optString("message", "Authentication failed (${conn.responseCode})")))
        JSONObject(result)
    } finally { conn.disconnect() }
}

@Composable
fun LokiApp(openUrl: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("loki_sensi", 0) }
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf(prefs.getString("access_token", null)) }
    var email by remember { mutableStateOf(prefs.getString("email", "") ?: "") }
    var password by remember { mutableStateOf("") }
    var playerName by remember { mutableStateOf(prefs.getString("player_name", "Player") ?: "Player") }
    var page by remember { mutableStateOf("Home") }
    var device by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<List<Int>?>(null) }
    var saved by remember { mutableStateOf<Map<String, List<Int>>>(emptyMap()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Green, secondary = Gold, background = Ink, surface = Panel)) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            if (token.isNullOrBlank()) {
                Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                    Text("LOKI SENSI", color = Green, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text("YOUR AIM. YOUR SETTINGS. YOUR EDGE.", color = Gold, fontSize = 11.sp)
                    Spacer(Modifier.height(26.dp))
                    Text("Welcome, player", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Field(playerName, { playerName = it }, "Player name")
                    Field(email, { email = it }, "Email", KeyboardType.Email)
                    Field(password, { password = it }, "Password", password = true)
                    Button(
                        onClick = {
                            if (email.isBlank() || password.length < 6) { message = "Enter a valid email and password (6+ characters)." }
                            else scope.launch {
                                busy = true
                                runCatching { supabaseAuth("token?grant_type=password", JSONObject().put("email", email).put("password", password)) }
                                    .onSuccess { data ->
                                        token = data.optString("access_token")
                                        prefs.edit().putString("access_token", token).putString("email", email).putString("player_name", playerName).apply()
                                        message = if (token.isNullOrBlank()) "Check your email to verify your account." else ""
                                    }.onFailure { message = it.message ?: "Sign in failed" }
                                busy = false
                            }
                        }, modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Ink)
                    ) { Text(if (busy) "PLEASE WAIT…" else "SIGN IN", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            if (email.isBlank() || password.length < 6) message = "Enter a valid email and password (6+ characters)."
                            else scope.launch {
                                busy = true
                                runCatching { supabaseAuth("signup", JSONObject().put("email", email).put("password", password).put("data", JSONObject().put("full_name", playerName))) }
                                    .onSuccess { data ->
                                        val access = data.optString("access_token")
                                        if (access.isNotBlank() && access != "null") {
                                            token = access
                                            prefs.edit().putString("access_token", access).putString("email", email).putString("player_name", playerName).apply()
                                            message = ""
                                        } else message = "Account created. Check your email to confirm your address."
                                    }.onFailure { message = it.message ?: "Sign up failed" }
                                busy = false
                            }
                        }, modifier = Modifier.fillMaxWidth(), enabled = !busy
                    ) { Text("CREATE ACCOUNT") }
                    OutlinedButton(onClick = {
                        openUrl("${BuildConfig.SUPABASE_URL}/auth/v1/authorize?provider=google&redirect_to=loki://auth")
                    }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AccountCircle, null); Text("  Continue with Google") }
                    if (message.isNotBlank()) Text(message, color = Gold, modifier = Modifier.padding(top = 12.dp))
                    Text("Email confirmation may be required by your Supabase settings.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 18.dp))
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column { Text("LOKI SENSI", color = Green, fontSize = 20.sp, fontWeight = FontWeight.Black); Text("ULTIMATE EDITION • V3", color = Muted, fontSize = 10.sp) }
                        Text(playerName.take(1).uppercase(), color = Gold, fontWeight = FontWeight.Bold)
                    }
                    when (page) {
                        "Home" -> LazyColumn(Modifier.weight(1f).padding(horizontal = 18.dp)) {
                            item { Text("READY TO DOMINATE?", color = Gold); Text("Welcome back.", fontSize = 29.sp, fontWeight = FontWeight.Black) }
                            item { CardBlock("Sensitivity Studio", "Build a repeatable Free Fire sensitivity profile.", "OPEN GENERATOR") { page = "Generate" } }
                            item { CardBlock("Saved setups", "${saved.size} device profile(s) saved on this device.") }
                            item { CardBlock("Player centre", "Manage your player profile.", "VIEW PROFILE") { page = "Profile" } }
                        }
                        "Generate" -> LazyColumn(Modifier.weight(1f).padding(18.dp)) {
                            item { Text("SENSITIVITY LAB", color = Gold); Text("Build your setup", fontSize = 27.sp, fontWeight = FontWeight.Black); Field(device, { device = it }, "Phone brand and model") }
                            item { Button(onClick = { if (device.isNotBlank()) result = makeSensitivity(device) }, modifier = Modifier.fillMaxWidth()) { Text("GENERATE SENSITIVITY") } }
                            result?.let { values ->
                                item { CardBlock("YOUR DEVICE", device.uppercase()) }
                                items(values.size) { i -> SensRow(listOf("General", "Red Dot", "2X Scope", "4X Scope", "Sniper Scope", "Free Look")[i], values[i]) }
                                item { Button(onClick = { saved = saved + (device.trim() to values); message = "Profile saved on this device." }, modifier = Modifier.fillMaxWidth()) { Text("SAVE PROFILE") } }
                                item { TextButton(onClick = { val text = "LOKI SENSI • $device\n" + values.mapIndexed { i,v -> "${listOf("General","Red Dot","2X Scope","4X Scope","Sniper Scope","Free Look")[i]}: $v" }.joinToString("\n"); val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text); context.startActivity(Intent.createChooser(send, "Copy or share sensitivity")) }) { Text("SHARE / COPY PROFILE") } }
                            }
                        }
                        "Saved" -> LazyColumn(Modifier.weight(1f).padding(18.dp)) {
                            item { Text("SAVED PROFILES", color = Gold, fontSize = 12.sp); Text("Your devices", fontSize = 27.sp, fontWeight = FontWeight.Black) }
                            if (saved.isEmpty()) item { CardBlock("Nothing saved yet", "Generate and save a profile first.") }
                            saved.forEach { (name, values) -> item { CardBlock(name, values.joinToString(" • "), "OPEN PROFILE") { device = name; result = values; page = "Generate" }; TextButton(onClick = { saved = saved - name }) { Text("Remove", color = Gold) } } }
                        }
                        "Profile" -> Column(Modifier.weight(1f).padding(18.dp)) {
                            Text("PLAYER CENTRE", color = Gold); Text(playerName, fontSize = 28.sp, fontWeight = FontWeight.Black)
                            Text(email, color = Muted)
                            Field(playerName, { playerName = it; prefs.edit().putString("player_name", it).apply() }, "Display name")
                            CardBlock("WhatsApp community", "Join the LOKI SENSI community.")
                            Button(onClick = { openUrl("https://whatsapp.com/channel/0029VbDT0yo6rsQlzTHStn0V") }, modifier = Modifier.fillMaxWidth()) { Text("JOIN WHATSAPP CHANNEL") }
                            OutlinedButton(onClick = { prefs.edit().remove("access_token").apply(); token = null }, modifier = Modifier.fillMaxWidth()) { Text("SIGN OUT") }
                        }
                    }
                    NavigationBar(containerColor = Panel) {
                        listOf("Home" to Icons.Default.Home, "Generate" to Icons.Default.Bolt, "Saved" to Icons.Default.Bookmark, "Profile" to Icons.Default.Person).forEach { (label, icon) ->
                            NavigationBarItem(selected = page == label, onClick = { page = label }, icon = { Icon(icon, null) }, label = { Text(label) })
                        }
                    }
                    if (message.isNotBlank()) Text(message, color = Gold, modifier = Modifier.padding(10.dp))
                }
            }
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, type: KeyboardType = KeyboardType.Text, password: Boolean = false) {
    OutlinedTextField(value, onChange, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None)
}

@Composable
private fun CardBlock(title: String, subtitle: String, action: String? = null, onClick: (() -> Unit)? = null) {
    Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)) {
        Column(Modifier.padding(18.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(5.dp)); Text(subtitle, color = Muted, fontSize = 13.sp)
            if (action != null) Text(action, color = Green, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun SensRow(label: String, value: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(Panel, RoundedCornerShape(12.dp)).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted); Text(value.toString(), color = Green, fontWeight = FontWeight.Black, fontSize = 19.sp)
    }
}

private fun makeSensitivity(model: String): List<Int> {
    val seed = model.trim().lowercase().hashCode()
    return listOf(200, 190, 180, 170, 160, 150).mapIndexed { i, base ->
        (base - abs(seed shr (i * 3) % 29)).coerceIn(80, 200)
    }
}
