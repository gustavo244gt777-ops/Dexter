@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.dexter.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class DexterThemeConfig(
    val id: String = "dexter_cyber", val name: String = "Dexter Cyber Core", val author: String = "Dexter",
    val backgroundHex: Long = 0xFF050508, val surfaceHex: Long = 0xFF0D1017,
    val neonBlueHex: Long = 0xFF00F0FF, val neonRedHex: Long = 0xFFFF003C,
    val animationsEnabled: Boolean = true, val wallpaperUri: String? = null,
    val moduleOrder: List<String> = listOf("server", "telemetry", "network", "quick_ai"),
    val defaultProviderId: String = "gemini", val defaultModelId: String = "gemini-2.5-flash"
)

object BuiltInThemes {
    val presets = listOf(
        DexterThemeConfig(),
        DexterThemeConfig("crimson_overdrive", "Crimson Overdrive", "Dexter Labs", 0xFF070305, 0xFF14090E, 0xFF38BDF8, 0xFFFF1744),
        DexterThemeConfig("obsidian_ice", "Obsidian Ice", "Community", 0xFF03060A, 0xFF0B141E, 0xFF00FFFF, 0xFFFF4081)
    )
}

val LocalDexterConfig = staticCompositionLocalOf { DexterThemeConfig() }

@Composable
fun DexterTheme(config: DexterThemeConfig, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDexterConfig provides config) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = Color(config.neonBlueHex), secondary = Color(config.neonRedHex),
                background = Color(config.backgroundHex), surface = Color(config.surfaceHex),
                onBackground = Color(0xFFEAF6FF), onSurface = Color(0xFFEAF6FF), error = Color(config.neonRedHex)
            ),
            content = content
        )
    }
}

@Composable
fun NeonCard(modifier: Modifier = Modifier, accent: Color = MaterialTheme.colorScheme.primary, pulse: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val cfg = LocalDexterConfig.current
    val alpha by if (cfg.animationsEnabled && pulse) {
        rememberInfiniteTransition(label = "p").animateFloat(0.45f, 0.95f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "a")
    } else remember { mutableFloatStateOf(0.65f) }
    val border by animateColorAsState(accent.copy(alpha = alpha), label = "b")
    Surface(
        modifier = modifier.shadow(if (pulse) 10.dp else 4.dp, RoundedCornerShape(16.dp), ambientColor = accent, spotColor = accent),
        shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.2.dp, Brush.linearGradient(listOf(border, border.copy(0.25f), border)))
    ) {
        Column(Modifier.background(Brush.verticalGradient(listOf(accent.copy(0.06f), Color.Transparent))).padding(14.dp), content = content)
    }
}

@Composable
fun DashboardScreen(server: ServerStatusSnapshot, tel: DeviceTelemetry, net: NetworkState, convCount: Int, onChat: () -> Unit) {
    val ctx = LocalContext.current; val cfg = LocalDexterConfig.current
    val blue = MaterialTheme.colorScheme.primary; val red = MaterialTheme.colorScheme.secondary
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) DexterServerService.start(ctx) }
    val startSrv = {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else DexterServerService.start(ctx)
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(310.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text("DEXTER COMMAND", style = MaterialTheme.typography.headlineSmall, color = blue, fontWeight = FontWeight.Bold)
                    Text("IA Ativa: ${cfg.defaultModelId} (${cfg.defaultProviderId})", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                AssistChip(onClick = {}, label = { Text(if (server.isRunning) "CORE ONLINE" else "STANDBY", color = if (server.isRunning) blue else red) })
            }
        }
        items(cfg.moduleOrder, key = { it }) { mod ->
            when (mod) {
                "server" -> NeonCard(accent = if (server.isRunning) blue else red, pulse = server.isRunning) {
                    Text("SERVIDOR LOCAL ANDROID", style = MaterialTheme.typography.labelLarge, color = blue)
                    Text("Status: ${if (server.isRunning) "Ativo (${server.host}:${server.port})" else "Desligado"}")
                    Text("Uptime: ${server.uptimeSeconds}s • Req: ${server.activeConnections} • Token: ${server.authTokenPreview}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = startSrv, enabled = !server.isRunning, colors = ButtonDefaults.buttonColors(blue, Color.Black), modifier = Modifier.weight(1f)) { Text("Iniciar") }
                        Button(onClick = { DexterServerService.stop(ctx) }, enabled = server.isRunning, colors = ButtonDefaults.buttonColors(red, Color.White), modifier = Modifier.weight(1f)) { Text("Parar") }
                    }
                }
                "telemetry" -> NeonCard(accent = if ((tel.batteryTempCelsius ?: 0f) >= 42f) red else blue) {
                    Text("TELEMETRIA & HARDWARE", style = MaterialTheme.typography.labelLarge, color = blue)
                    Text("RAM: ${tel.usedRamMb}/${tel.totalRamMb} MB (${"%.1f".format(tel.ramPercent)}%)")
                    LinearProgressIndicator(progress = { (tel.ramPercent / 100f).coerceIn(0f, 1f) }, color = blue, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                    Text("CPU App (${tel.cpuCores} núcleos): ${"%.1f".format(tel.cpuAppLoadPercent)}%")
                    Text("Temp: ${tel.batteryTempCelsius?.let { "${it}°C" } ?: "Indisponível"} • Térmico: ${tel.thermalStatusLabel}")
                    Text("Conversas Salvas: $convCount", color = blue)
                }
                "network" -> NeonCard(accent = if (net.isConnected) blue else red) {
                    Text("CONEXÃO & DADOS", style = MaterialTheme.typography.labelLarge, color = blue)
                    val netLabel = when (net.transport) {
                        ConnectionTransport.WIFI -> "Wi-Fi"; ConnectionTransport.CELLULAR -> "Dados Móveis"
                        ConnectionTransport.SATELLITE -> "Via Satélite (Nativo)"; ConnectionTransport.ETHERNET -> "Ethernet"
                        ConnectionTransport.OTHER -> "Conectado"; ConnectionTransport.OFFLINE -> "Offline"
                    }
                    Text("Internet: $netLabel")
                    Text(if (net.satelliteHardwareReported) "Satélite ativo pelo dispositivo/operadora" else "Satélite: Indisponível neste enlace", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Text("Consumo sessão: ${"%.2f".format(tel.dataUsageBytesSession / 1048576f)} MB")
                }
                "quick_ai" -> NeonCard(accent = blue) {
                    Text("ACESSO RÁPIDO ÀS IAs", style = MaterialTheme.typography.labelLarge, color = blue)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onChat, modifier = Modifier.weight(1f)) { Text("Dexter AI", color = blue) }
                        OutlinedButton(onClick = onChat, modifier = Modifier.weight(1f)) { Text("Comparar IAs", color = red) }
                    }
                }
            }
        }
    }
}

class MultiAiViewModel(private val dao: DexterDao, private val orch: DexterOrchestrator, private val vault: CryptoVault) : ViewModel() {
    val providers = dao.observeProviders().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val conversations = dao.observeConversations().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    private val _convId = MutableStateFlow("dexter_main")
    val activeConvId: StateFlow<String> = _convId
    val messages = _convId.flatMapLatest { dao.observeMessages(it) }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val isLoading = MutableStateFlow(false)
    val comparison = MutableStateFlow<List<AiCompletionResult>>(emptyList())

    init {
        viewModelScope.launch {
            listOf(
                ProviderConfigEntity("gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta", "GEMINI", false, "gemini-2.5-flash"),
                ProviderConfigEntity("openai", "OpenAI", "https://api.openai.com/v1", "OPENAI", false, "gpt-4o-mini"),
                ProviderConfigEntity("anthropic", "Anthropic Claude", "https://api.anthropic.com/v1", "ANTHROPIC", false, "claude-sonnet-4-20250514"),
                ProviderConfigEntity("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "OPENAI", false, "meta-llama/llama-3.3-70b-instruct"),
                ProviderConfigEntity("ollama_local", "Local (Ollama)", "http://127.0.0.1:11434/v1", "OPENAI", true, "llama3.2:3b")
            ).forEach { dao.upsertProvider(it) }
        }
    }

    fun selectConv(id: String) { _convId.value = id }
    fun newConv(modelId: String) { viewModelScope.launch { UUID.randomUUID().toString().also { dao.upsertConversation(ConversationEntity(it, "Chat ${it.take(4)}", modelId)); _convId.value = it } } }
    fun toggleFav(m: MessageEntity) { viewModelScope.launch { dao.setMessageFavorite(m.id, !m.isFavorite) } }
    fun saveKey(pId: String, k: String) { viewModelScope.launch { vault.saveSecret("api_key_$pId", k.trim()) } }
    fun addProvider(name: String, url: String, model: String, local: Boolean) {
        viewModelScope.launch { dao.upsertProvider(ProviderConfigEntity("c_${System.currentTimeMillis()%10000}", name, url, "OPENAI", local, model)) }
    }
    fun send(p: ProviderConfigEntity, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            isLoading.value = true; val cid = _convId.value
            dao.upsertConversation(ConversationEntity(cid, text.take(26), p.defaultModelId))
            val u = MessageEntity(UUID.randomUUID().toString(), cid, "user", text, p.defaultModelId, p.id, p.isLocalProvider)
            dao.insertMessage(u)
            val res = orch.askDexter(p.id, p.defaultModelId, p.baseUrl, (messages.value + u).map { ChatTurn(it.role, it.content) })
            dao.insertMessage(MessageEntity(UUID.randomUUID().toString(), cid, "assistant", res.error?.let { "⚠ $it" } ?: res.text, res.modelId, res.providerId, res.isLocalExecution, res.latencyMs))
            isLoading.value = false
        }
    }
    fun compare(list: List<ProviderConfigEntity>, prompt: String) {
        if (prompt.isBlank() || list.isEmpty()) return
        viewModelScope.launch { isLoading.value = true; comparison.value = orch.compareModels(list.map { Triple(it.id, it.defaultModelId, it.baseUrl) }, prompt); isLoading.value = false }
    }
}

@Composable
fun MultiAiScreen(vm: MultiAiViewModel) {
    val providers by vm.providers.collectAsState(); val convs by vm.conversations.collectAsState()
    val activeCid by vm.activeConvId.collectAsState(); val msgs by vm.messages.collectAsState()
    val loading by vm.isLoading.collectAsState(); val comp by vm.comparison.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var selProv by remember(providers) { mutableStateOf(providers.firstOrNull()) }
    var input by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        TabRow(tab, containerColor = Color.Transparent) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Dexter Chat") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Comparar") })
            Tab(tab == 2, { tab = 2 }, text = { Text("Provedores") })
        }
        Spacer(Modifier.height(6.dp))
        when (tab) {
            0 -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { AssistChip(onClick = { vm.newConv(selProv?.defaultModelId ?: "dexter") }, label = { Text("+ Nova") }) }
                    items(convs.take(5)) { c -> FilterChip(c.id == activeCid, { vm.selectConv(c.id) }, label = { Text(c.title) }) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(providers) { p ->
                        FilterChip(selProv?.id == p.id, { selProv = p }, label = { Text("${p.displayName} [${if (p.isLocalProvider) "LOCAL" else "REMOTO"}]") })
                    }
                }
                LazyColumn(Modifier.weight(1f).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(msgs, key = { it.id }) { m ->
                        NeonCard(accent = if (m.role == "user") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(if (m.role == "user") "VOCÊ" else "${m.modelId} • ${if (m.isLocalExecution) "LOCAL" else "REMOTO"} (${m.latencyMs}ms)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                if (m.role != "user") IconButton({ vm.toggleFav(m) }, Modifier.size(22.dp)) {
                                    Icon(if (m.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, null, tint = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Text(m.content)
                        }
                    }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(input, { input = it }, placeholder = { Text("Comando para Dexter...") }, modifier = Modifier.weight(1f))
                    IconButton({ selProv?.let { vm.send(it, input); input = "" } }) { Icon(Icons.AutoMirrored.Filled.Send, null, tint = MaterialTheme.colorScheme.primary) }
                }
            }
            1 -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(input, { input = it }, placeholder = { Text("Prompt para comparar modelos...") }, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(6.dp))
                    Button({ vm.compare(providers.take(3), input) }) { Text("Comparar") }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                LazyColumn(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(comp) { r ->
                        NeonCard(accent = if (r.error == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary) {
                            Text("${r.providerId.uppercase()} (${r.modelId}) • ${if (r.isLocalExecution) "LOCAL" else "REMOTO"} • ${r.latencyMs}ms", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            Text(r.error ?: r.text)
                        }
                    }
                }
            }
            2 -> {
                var keyTarget by remember { mutableStateOf("gemini") }; var keyTxt by remember { mutableStateOf("") }
                var cName by remember { mutableStateOf("") }; var cUrl by remember { mutableStateOf("") }; var cMod by remember { mutableStateOf("") }; var cLoc by remember { mutableStateOf(false) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        NeonCard {
                            Text("CHAVES API (COFRE TINK)", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(providers.filter { !it.isLocalProvider }) { p -> FilterChip(keyTarget == p.id, { keyTarget = p.id }, label = { Text(p.displayName) }) }
                            }
                            OutlinedTextField(keyTxt, { keyTxt = it }, label = { Text("API Key ($keyTarget)") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
                            Button({ if (keyTxt.isNotBlank()) { vm.saveKey(keyTarget, keyTxt); keyTxt = "" } }) { Text("Salvar Criptografado") }
                        }
                    }
                    item {
                        NeonCard(accent = MaterialTheme.colorScheme.secondary) {
                            Text("NOVO PROVEDOR / MODELO", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                            OutlinedTextField(cName, { cName = it }, label = { Text("Nome") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(cUrl, { cUrl = it }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(cMod, { cMod = it }, label = { Text("ID Modelo") }, modifier = Modifier.fillMaxWidth())
                            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(cLoc, { cLoc = it }); Text("Execução Local") }
                            Button({ if (cName.isNotBlank() && cUrl.isNotBlank() && cMod.isNotBlank()) { vm.addProvider(cName, cUrl, cMod, cLoc); cName = ""; cUrl = ""; cMod = "" } }) { Text("Adicionar") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonalizationScreen(cfg: DexterThemeConfig, onUpdate: (DexterThemeConfig) -> Unit, onWipe: () -> Unit) {
    val wallPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) onUpdate(cfg.copy(wallpaperUri = u.toString())) }
    var importTxt by remember { mutableStateOf("") }; var exportTxt by remember { mutableStateOf<String?>(null) }; var wipeDlg by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("PERSONALIZAÇÃO & TEMAS", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) }
        items(BuiltInThemes.presets) { t ->
            NeonCard(accent = Color(t.neonBlueHex)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column { Text(t.name, style = MaterialTheme.typography.titleMedium); Text("Autor: ${t.author}", style = MaterialTheme.typography.bodySmall, color = Color.Gray) }
                    Button({ onUpdate(t.copy(moduleOrder = cfg.moduleOrder, wallpaperUri = cfg.wallpaperUri)) }) { Text("Aplicar") }
                }
            }
        }
        item {
            NeonCard {
                Text("CORES, ANIMAÇÕES & PAPEL DE PAREDE", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Animações Fluidas"); Switch(cfg.animationsEnabled, { onUpdate(cfg.copy(animationsEnabled = it)) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip({ onUpdate(cfg.copy(neonBlueHex = 0xFF00F0FF)) }, label = { Text("Azul Neon") })
                    AssistChip({ onUpdate(cfg.copy(neonBlueHex = 0xFF00FFA3)) }, label = { Text("Ciber Verde") })
                    AssistChip({ onUpdate(cfg.copy(neonRedHex = 0xFFFF003C)) }, label = { Text("Vermelho Neon") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ wallPicker.launch(arrayOf("image/*")) }) { Text("Papel de Parede") }
                    if (cfg.wallpaperUri != null) TextButton({ onUpdate(cfg.copy(wallpaperUri = null)) }) { Text("Remover", color = MaterialTheme.colorScheme.secondary) }
                }
            }
        }
        item {
            NeonCard {
                Text("ORDEM DOS MÓDULOS", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                cfg.moduleOrder.forEachIndexed { idx, mod ->
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("${idx + 1}. $mod")
                        if (idx > 0) TextButton({ val l = cfg.moduleOrder.toMutableList(); val it = l.removeAt(idx); l.add(idx - 1, it); onUpdate(cfg.copy(moduleOrder = l)) }) { Text("Subir") }
                    }
                }
            }
        }
        item {
            NeonCard {
                Text("GALERIA COMPARTILHÁVEL (JSON)", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Button({ exportTxt = Json.encodeToString(DexterThemeConfig.serializer(), cfg) }) { Text("Exportar JSON") }
                exportTxt?.let { OutlinedTextField(it, {}, readOnly = true, modifier = Modifier.fillMaxWidth()) }
                OutlinedTextField(importTxt, { importTxt = it }, label = { Text("Colar JSON de Tema") }, modifier = Modifier.fillMaxWidth())
                Button({ runCatching { Json.decodeFromString(DexterThemeConfig.serializer(), importTxt) }.onSuccess { onUpdate(it); importTxt = "" } }) { Text("Importar") }
            }
        }
        item {
            NeonCard(accent = MaterialTheme.colorScheme.secondary) {
                Button({ wipeDlg = true }, colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.secondary)) { Text("Apagar Histórico, Chaves e Dados") }
            }
        }
    }
    if (wipeDlg) AlertDialog({ wipeDlg = false }, confirmButton = { Button({ wipeDlg = false; onWipe() }) { Text("Confirmar") } },
        dismissButton = { TextButton({ wipeDlg = false }) { Text("Cancelar") } }, title = { Text("Apagar tudo?") }, text = { Text("Remove conversas, chaves API e temas.") })
}
