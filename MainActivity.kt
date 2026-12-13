package com.lokisensi.v3

import android.content.Intent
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
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.currentSessionOrNull
import io.github.jan.supabase.auth.providers.Email
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.abs

private val Ink = Color(0xFF07110E)
private val Panel = Color(0xFF10231C)
private val Green = Color(0xFF22D39A)
private val Gold = Color(0xFFE4BD70)
private val Muted = Color(0xFF9AB0A5)

private val supabase = createSupabaseClient(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseKey = BuildConfig.SUPABASE_KEY
) {
    install(Auth) {
        scheme = "loki"
        host = "auth"
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supabase.handleDeeplinks(intent)
        setContent { LokiApp() }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        supabase.handleDeeplinks(intent)
    }
}

@Composable
fun LokiApp() {
    val scope = rememberCoroutineScope()
    var signedIn by remember { mutableStateOf(supabase.auth.currentSessionOrNull() != null) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("Player") }
    var page by remember { mutableStateOf("Home") }
    var message by remember { mutableStateOf("") }
    var device by remember { mutableStateOf("") }
    var sensitivity by remember { mutableStateOf<List<Int>?>(null) }
    var saved by remember { mutableStateOf(mapOf<String, List<Int>>()) }
    var darkMode by remember { mutableStateOf(true) }
    var notifications by remember { mutableStateOf(true) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Green, secondary = Gold,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            if (!signedIn) {
                AuthScreen(email, { email = it }, password, { password = it }, displayName, { displayName = it },
                    message, { message = it },
                    onLogin = { scope.launch { runCatching { supabase.auth.signInWith(Email) { this.email=email; this.password=password } }.onSuccess { signedIn=true; message="" }.onFailure { message=it.message ?: "Login failed" } } },
                    onSignup = { scope.launch { runCatching { supabase.auth.signUpWith(Email) { this.email=email; this.password=password; data = kotlinx.serialization.json.buildJsonObject { put("full_name", displayName) } } }.onSuccess { message="Check your email to verify your account." }.onFailure { message=it.message ?: "Sign-up failed" } } },
                    onGoogle = { scope.launch { runCatching { supabase.auth.signInWith(Google) }.onFailure { message=it.message ?: "Google sign-in failed" } } }
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    Header(displayName)
                    when (page) {
                        "Home" -> HomeScreen(saved.size, { page="Generate" }, { page="Profile" })
                        "Generate" -> GenerateScreen(device, { device=it }, sensitivity, { sensitivity=it; saved=saved + (device.trim() to it) })
                        "Players" -> PlayerScreen(displayName, saved.size)
                        "Saved" -> SavedScreen(saved, { device=it; sensitivity=saved[it]; page="Generate" }, { saved=saved - it })
                        "Profile" -> ProfileScreen(displayName, email, { displayName=it }, { scope.launch { runCatching { supabase.auth.signOut() }.onFailure { message=it.message ?: "Sign out failed" }; signedIn=false } }, { page="Settings" })
                        "Settings" -> SettingsScreen(darkMode, { darkMode=it }, notifications, { notifications=it }, { message="Account deletion requires a verified server-side deletion endpoint. No account data has been deleted." })
                    }
                    Spacer(Modifier.weight(1f))
                    NavigationBar(containerColor=Panel) {
                        listOf("Home" to Icons.Default.Home, "Generate" to Icons.Default.Bolt, "Players" to Icons.Default.Groups, "Saved" to Icons.Default.Bookmark, "Profile" to Icons.Default.Person).forEach { (name, icon) ->
                            NavigationBarItem(selected=page==name, onClick={page=name}, icon={Icon(icon, null)}, label={Text(name)}, colors=NavigationBarItemDefaults.colors(selectedIconColor=Green, selectedTextColor=Green, indicatorColor=Green.copy(alpha=.12f), unselectedTextColor=Muted))
                        }
                    }
                }
            }
            if (message.isNotBlank()) {
                SnackbarHost(hostState = remember { SnackbarHostState() }, modifier=Modifier.padding(12.dp))
                Text(message, Modifier.padding(12.dp).background(Panel, RoundedCornerShape(12.dp)).padding(12.dp), color=Gold)
            }
        }
    }
}

@Composable fun Header(name:String) {
    Row(Modifier.fillMaxWidth().padding(horizontal=20.dp, vertical=18.dp), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
        Column { Text("LOKI  SENSI", color=Green, fontSize=19.sp, fontWeight=FontWeight.Black); Text("ULTIMATE EDITION  •  V3", color=Muted, fontSize=10.sp, letterSpacing=2.sp) }
        Surface(color=Panel, shape=RoundedCornerShape(50)) { Text("  ${name.take(1).uppercase()}  ", Modifier.padding(8.dp), color=Gold, fontWeight=FontWeight.Bold) }
    }
}
@Composable fun AuthScreen(email:String,onEmail:(String)->Unit,password:String,onPassword:(String)->Unit,name:String,onName:(String)->Unit,msg:String,onMsg:(String)->Unit,onLogin:()->Unit,onSignup:()->Unit,onGoogle:()->Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement=Arrangement.Center) {
        Text("LOKI SENSI", color=Green, fontSize=34.sp, fontWeight=FontWeight.Black)
        Text("YOUR AIM. YOUR SETTINGS. YOUR EDGE.", color=Gold, fontSize=11.sp, letterSpacing=1.5.sp)
        Spacer(Modifier.height(28.dp))
        Text("Welcome back, player", fontSize=25.sp, fontWeight=FontWeight.Bold)
        Text("Sign in or create your player account.", color=Muted)
        Spacer(Modifier.height(20.dp))
        Field(name, onName, "Player name")
        Field(email,onEmail,"Email", KeyboardType.Email)
        Field(password,onPassword,"Password", password=true)
        Button(onClick=onLogin, modifier=Modifier.fillMaxWidth().height(52.dp), colors=ButtonDefaults.buttonColors(containerColor=Green, contentColor=Ink)) { Text("SIGN IN", fontWeight=FontWeight.Bold) }
        OutlinedButton(onClick=onSignup, modifier=Modifier.fillMaxWidth()) { Text("CREATE ACCOUNT") }
        OutlinedButton(onClick=onGoogle, modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.AccountCircle,null); Spacer(Modifier.width(8.dp)); Text("Continue with Google") }
        if(msg.isNotBlank()) Text(msg, color=Gold, modifier=Modifier.padding(top=12.dp))
        Text("By continuing, you agree to the app terms and privacy policy.", color=Muted, fontSize=11.sp, modifier=Modifier.padding(top=20.dp))
    }
}
@Composable fun Field(value:String,onChange:(String)->Unit,label:String,type:KeyboardType=KeyboardType.Text,password:Boolean=false) {
    OutlinedTextField(value,onChange,modifier=Modifier.fillMaxWidth().padding(bottom=10.dp),label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=type),visualTransformation=if(password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None)
}
@Composable fun CardBlock(title:String, subtitle:String, action:String?=null, onClick:(()->Unit)?=null) {
    Surface(color=Panel, shape=RoundedCornerShape(20.dp), modifier=Modifier.fillMaxWidth().padding(vertical=6.dp).then(if(onClick!=null) Modifier.clickable { onClick() } else Modifier)) {
        Column(Modifier.padding(18.dp)) { Text(title, color=Color.White, fontWeight=FontWeight.Bold, fontSize=17.sp); Spacer(Modifier.height(5.dp)); Text(subtitle, color=Muted, fontSize=13.sp); if(action!=null) Text(action, color=Green, fontWeight=FontWeight.Bold, modifier=Modifier.padding(top=12.dp)) }
    }
}
@Composable fun HomeScreen(count:Int,generate:()->Unit,profile:()->Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=18.dp)) {
        item { Text("READY TO DOMINATE?", color=Gold, fontSize=12.sp, letterSpacing=2.sp); Text("Welcome back.", fontSize=29.sp, fontWeight=FontWeight.Black); Spacer(Modifier.height(12.dp)) }
        item { CardBlock("Sensitivity Studio","Build a stable Free Fire sensitivity profile for your device.","OPEN GENERATOR  →",generate) }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(10.dp)) { StatCard("SAVED SETUPS",count.toString(),Modifier.weight(1f)); StatCard("PLAYER LEVEL","01",Modifier.weight(1f)) } }
        item { CardBlock("Player centre","Manage your identity, profile and security.","VIEW PROFILE  →",profile) }
        item { CardBlock("Quick tip","Keep your DPI and in-game HUD consistent when comparing sensitivity profiles.") }
    }
}
@Composable fun StatCard(label:String,value:String,modifier:Modifier=Modifier) { Surface(color=Panel,shape=RoundedCornerShape(18.dp),modifier=modifier.padding(vertical=6.dp)) { Column(Modifier.padding(16.dp)) { Text(value,color=Green,fontSize=25.sp,fontWeight=FontWeight.Black); Text(label,color=Muted,fontSize=10.sp) } } }
@Composable fun GenerateScreen(device:String,onDevice:(String)->Unit,result:List<Int>?,onResult:(List<Int>)->Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=18.dp)) {
        item { Text("SENSITIVITY LAB",color=Gold,fontSize=12.sp,letterSpacing=2.sp); Text("Build your setup",fontSize=27.sp,fontWeight=FontWeight.Black); Text("A repeatable starting profile for your phone.",color=Muted); Spacer(Modifier.height(18.dp)); Field(device,onDevice,"Phone brand and model") }
        item { Button(onClick={ if(device.isNotBlank()) onResult(makeSensitivity(device)) },modifier=Modifier.fillMaxWidth().height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=Green,contentColor=Ink)) { Text("GENERATE SENSITIVITY",fontWeight=FontWeight.Black) } }
        if(result!=null) item {
            CardBlock("YOUR DEVICE  •  ${device.uppercase()}","Generated profile is deterministic: the same model keeps the same values.")
            result.forEachIndexed { i,v -> SensRow(listOf("General","Red Dot","2X Scope","4X Scope","Sniper Scope","Free Look")[i],v) }
            OutlinedButton(onClick={onResult(result)},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.ContentCopy,null); Text("  SAVE / KEEP THIS PROFILE") }
        }
        item { Text("Sensitivity is a starting point, not a guaranteed competitive advantage. Adjust in training mode.",color=Muted,fontSize=11.sp,modifier=Modifier.padding(vertical=16.dp)) }
    }
}
fun makeSensitivity(model:String):List<Int> {
    val seed=model.trim().lowercase().hashCode()
    return listOf(200,190,180,170,160,150).mapIndexed { i,base -> (base - abs(seed shr (i*3) % 29)).coerceIn(80,200) }
}
@Composable fun SensRow(label:String,value:Int) { Row(Modifier.fillMaxWidth().padding(vertical=5.dp).background(Panel,RoundedCornerShape(12.dp)).padding(14.dp),horizontalArrangement=Arrangement.SpaceBetween) { Text(label,color=Muted); Text(value.toString(),color=Green,fontWeight=FontWeight.Black,fontSize=19.sp) } }
@Composable fun PlayerScreen(name:String,count:Int) { Column(Modifier.fillMaxSize().padding(18.dp)) { Text("PLAYER CENTRE",color=Gold,letterSpacing=2.sp); Text(name,fontSize=30.sp,fontWeight=FontWeight.Black); Spacer(Modifier.height(18.dp)); StatCard("SAVED DEVICE PROFILES",count.toString()); CardBlock("Achievements","Your player badges and milestones will appear here as you use the generator."); CardBlock("Activity","Your recent generator activity and saved devices.") } }
@Composable fun SavedScreen(items:Map<String,List<Int>>,open:(String)->Unit,delete:(String)->Unit) { LazyColumn(Modifier.fillMaxSize().padding(18.dp)) { item { Text("SAVED PROFILES",color=Gold,letterSpacing=2.sp); Text("Your devices",fontSize=27.sp,fontWeight=FontWeight.Black) }; if(items.isEmpty()) item { CardBlock("Nothing saved yet","Generate a profile and save it here.") }; items.forEach { (name,values) -> item { CardBlock(name,values.joinToString("  •  "),"OPEN PROFILE", { open(name) }); TextButton(onClick={delete(name)}) { Text("Remove",color=Gold) } } } } }
@Composable fun ProfileScreen(name:String,email:String,onName:(String)->Unit,logout:()->Unit,settings:()->Unit) { Column(Modifier.fillMaxSize().padding(18.dp)) { Text("ACCOUNT",color=Gold,letterSpacing=2.sp); Text("Player profile",fontSize=27.sp,fontWeight=FontWeight.Black); Spacer(Modifier.height(14.dp)); Field(name,onName,"Display name"); CardBlock("Email address",email); CardBlock("Account security","Manage sessions, password and account privacy.","OPEN SETTINGS",settings); Button(onClick=logout,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Panel)) { Text("SIGN OUT") } } }
@Composable fun SettingsScreen(dark:Boolean,onDark:(Boolean)->Unit,notifications:Boolean,onNotifications:(Boolean)->Unit,delete:()->Unit) { Column(Modifier.fillMaxSize().padding(18.dp)) { Text("PREFERENCES",color=Gold,letterSpacing=2.sp); Text("Settings",fontSize=27.sp,fontWeight=FontWeight.Black); Row(Modifier.fillMaxWidth().padding(vertical=18.dp),horizontalArrangement=Arrangement.SpaceBetween) { Text("Dark appearance"); Switch(dark,onDark) }; Row(Modifier.fillMaxWidth().padding(vertical=18.dp),horizontalArrangement=Arrangement.SpaceBetween) { Text("Notifications"); Switch(notifications,onNotifications) }; CardBlock("Sessions","This build signs out the current session. Remote-device session management requires the secure server endpoint."); CardBlock("Privacy","Review privacy policy and data controls."); CardBlock("Delete account","Permanent deletion must be completed by the authenticated server endpoint. This button does not delete data.","REQUEST ACCOUNT DELETION",delete) } }
