package com.example.donaciones

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
// --- ESTOS IMPORTS SON LOS QUE ARREGLAN LOS ERRORES DE PARAMETERS ---
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
// -----------------------------------------------------------------
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val client = HttpClient(Android) {
        install(ContentNegotiation) { json() }
    }

    private val MetepecVino = Color(0xFF611232)
    private val MetepecAzul = Color(0xFF003366)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkMode by remember { mutableStateOf(false) }
            val colors = if (isDarkMode) darkColorScheme() else lightColorScheme(
                primary = MetepecVino,
                secondary = MetepecAzul,
                background = Color(0xFFF5F5F5)
            )

            MaterialTheme(colorScheme = colors) {
                var screen by remember { mutableStateOf("login") }
                var userName by remember { mutableStateOf("") }
                var userId by remember { mutableStateOf("") }

                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when (screen) {
                        "login" -> VistaLogin(onLoginSuccess = { id, nom ->
                            userId = id
                            userName = nom
                            screen = "menu"
                        }, onGoToRegister = { screen = "registro" })

                        "registro" -> VistaRegistro(onBack = { screen = "login" })

                        "menu" -> VistaMenu(
                            userName,
                            onNav = { screen = it },
                            onLogout = { screen = "login" },
                            isDarkMode,
                            onToggleTheme = { isDarkMode = !isDarkMode }
                        )

                        "solicitar" -> VistaSolicitud(userId, onBack = { screen = "menu" })
                        "donar" -> VistaDonacion(userId, onBack = { screen = "menu" })
                    }
                }
            }
        }
    }

    @Composable
    fun VistaLogin(onLoginSuccess: (String, String) -> Unit, onGoToRegister: () -> Unit) {
        var u by remember { mutableStateOf("") }
        var p by remember { mutableStateOf("") }
        var cargando by remember { mutableStateOf(false) }

        Box(modifier = Modifier.fillMaxSize().background(MetepecVino), contentAlignment = Alignment.Center) {
            Card(
                modifier = Modifier.fillMaxWidth(0.85f).padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)).background(MetepecVino), contentAlignment = Alignment.Center) {
                        Text("DIF", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Sistema de Gestión", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.Black)
                    Text("Metepec, Hidalgo", fontSize = 12.sp, color = Color.Gray)
                    Spacer(Modifier.height(24.dp))

                    OutlinedTextField(value = u, onValueChange = { u = it }, label = { Text("Correo") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = p, onValueChange = { p = it }, label = { Text("Contraseña") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (u.isEmpty() || p.isEmpty()) return@Button
                            cargando = true
                            CoroutineScope(Dispatchers.Main).launch {
                                try {
                                    val res: Map<String, String> = client.post("http://10.0.2.2:8080/login") {
                                        setBody(FormDataContent(Parameters.build {
                                            append("correo", u)
                                            append("password", p)
                                        }))
                                    }.body()

                                    if (res.containsKey("id")) {
                                        onLoginSuccess(res["id"].toString(), res["nombre"].toString())
                                    } else {
                                        Toast.makeText(this@MainActivity, "Datos incorrectos", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(this@MainActivity, "Error de red", Toast.LENGTH_SHORT).show()
                                } finally { cargando = false }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MetepecVino),
                        enabled = !cargando
                    ) {
                        if (cargando) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        else Text("Iniciar Sesión")
                    }
                    TextButton(onClick = onGoToRegister) { Text("Crear cuenta", color = MetepecVino) }
                }
            }
        }
    }

    @Composable
    fun VistaMenu(name: String, onNav: (String) -> Unit, onLogout: () -> Unit, isDark: Boolean, onToggleTheme: () -> Unit) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text("Bienvenido,", fontSize = 14.sp, color = Color.Gray)
                    Text(name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MetepecAzul)
                }
                Row {
                    IconButton(onClick = onToggleTheme) { Icon(if(isDark) Icons.Default.WbSunny else Icons.Default.Bedtime, null) }
                    IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = Color.Red) }
                }
            }
            Spacer(Modifier.height(50.dp))
            Button(onClick = { onNav("solicitar") }, Modifier.fillMaxWidth().height(100.dp), shape = RoundedCornerShape(15.dp)) {
                Text("SOLICITAR APOYO", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = { onNav("donar") }, Modifier.fillMaxWidth().height(100.dp), shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = MetepecVino)) {
                Text("REALIZAR DONACIÓN", fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    fun VistaSolicitud(uId: String, onBack: () -> Unit) {
        var d by remember { mutableStateOf("") }
        var tipo by remember { mutableStateOf("Medicamento") }
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { }
        Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
            Text("Nueva Solicitud", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Usuario ID: $uId", fontSize = 10.sp, color = Color.Gray)
            Spacer(Modifier.height(10.dp))
            listOf("Medicamento", "Estudios", "Ayuda Técnica").forEach { op ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = (tipo == op), onClick = { tipo = op })
                    Text(op)
                }
            }
            if (tipo != "Ayuda Técnica") {
                Button(onClick = { launcher.launch("image/*") }, Modifier.fillMaxWidth()) { Text("SUBIR FOTO") }
            }
            OutlinedTextField(value = d, onValueChange = { d = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth().height(100.dp))
            Button(onClick = { onBack() }, Modifier.fillMaxWidth().padding(top = 20.dp)) { Text("ENVIAR") }
            TextButton(onClick = onBack) { Text("Volver") }
        }
    }

    @Composable
    fun VistaDonacion(uId: String, onBack: () -> Unit) {
        var art by remember { mutableStateOf("") }
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("Realizar Donación", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Donante ID: $uId", fontSize = 10.sp, color = Color.Gray)
            OutlinedTextField(art, { art = it }, label = { Text("¿Qué donará?") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { onBack() }, Modifier.fillMaxWidth().padding(top = 20.dp)) { Text("FINALIZAR") }
            TextButton(onClick = onBack) { Text("Volver") }
        }
    }

    @Composable
    fun VistaRegistro(onBack: () -> Unit) {
        var n by remember { mutableStateOf("") }
        var c by remember { mutableStateOf("") }
        var p by remember { mutableStateOf("") }
        Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center) {
            Text("Registro", style = MaterialTheme.typography.headlineMedium, color = MetepecVino, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(n, { n = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(c, { c = it }, label = { Text("Correo") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(p, { p = it }, label = { Text("Contraseña") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            Button(onClick = {
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        client.post("http://10.0.2.2:8080/register") {
                            setBody(FormDataContent(Parameters.build {
                                append("nombre", n); append("correo", c); append("password", p)
                            }))
                        }
                        onBack()
                    } catch (e: Exception) { }
                }
            }, Modifier.fillMaxWidth()) { Text("REGISTRARSE") }
            TextButton(onClick = onBack) { Text("Cancelar") }
        }
    }
}