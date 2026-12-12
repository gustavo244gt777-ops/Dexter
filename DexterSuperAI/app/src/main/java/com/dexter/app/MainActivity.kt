package com.dexter.app

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.*
import androidx.glance.appwidget.*
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import androidx.lifecycle.*
import androidx.room.Room
import coil3.compose.AsyncImage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Application.uiPrefs by preferencesDataStore("dexter_ui_settings")

class DexterApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val vault by lazy { CryptoVault(this) }
    val httpClient by lazy { DexterHttpClientFactory.create() }
    val database by lazy { Room.databaseBuilder(this, DexterDatabase::class.java, "dexter.db").build() }
    val orchestrator by lazy { DexterOrchestrator(vault, httpClient) }
    val telemetryMonitor by lazy { SystemTelemetryMonitor(this, appScope) }
    override fun onCreate() {
        super.onCreate()
        DexterServerService.orchestratorProvider = { orchestrator }
        DexterServerService.telemetryProvider = { telemetryMonitor }
    }
}

class DexterStatusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val s = ServerStateRegistry.status.value
        provideContent {
            androidx.glance.layout.Column(GlanceModifier.fillMaxSize().background(Color(0xFF050508)).padding(12.dp)) {
                Text("DEXTER CORE", style = TextStyle(color = ColorProvider(Color(0xFF00F0FF))))
                Text(if (s.isRunning) "ONLINE (${s.port})" else "STANDBY", style = TextStyle(color = ColorProvider(if (s.isRunning) Color(0xFF00F0FF) else Color(0xFFFF003C))))
            }
        }
    }
}

class DexterStatusWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = DexterStatusWidget() }

class MainActivity : ComponentActivity() {
    private val chatVm: MultiAiViewModel by viewModels {
        val a = application as DexterApplication
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(c: Class<T>) = MultiAiViewModel(a.database.dexterDao(), a.orchestrator, a.vault) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DexterApplication
        val key = stringPreferencesKey("theme_json")
        setContent {
            val scope = rememberCoroutineScope()
            val cfg by app.uiPrefs.data.map { p -> p[key]?.let { runCatching { Json.decodeFromString(DexterThemeConfig.serializer(), it) }.getOrNull() } ?: DexterThemeConfig() }.collectAsState(DexterThemeConfig())
            val srv by ServerStateRegistry.status.collectAsState()
            val tel by app.telemetryMonitor.telemetry.collectAsState()
            val net by app.telemetryMonitor.networkState.collectAsState()
            val cnt by app.database.dexterDao().observeConversationCount().collectAsState(0)
            var route by remember { mutableIntStateOf(0) }

            DexterTheme(cfg) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val rail = maxWidth >= 600.dp
                    cfg.wallpaperUri?.let { AsyncImage(Uri.parse(it), null, Modifier.fillMaxSize().alpha(0.18f), contentScale = ContentScale.Crop) }
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = if (cfg.wallpaperUri != null) 0.80f else 1f),
                        bottomBar = {
                            if (!rail) NavigationBar {
                                NavigationBarItem(route == 0, { route = 0 }, { Icon(Icons.Default.Dashboard, null) }, label = { Text("Painel") })
                                NavigationBarItem(route == 1, { route = 1 }, { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("Multi-IA") })
                                NavigationBarItem(route == 2, { route = 2 }, { Icon(Icons.Default.Tune, null) }, label = { Text("Temas") })
                            }
                        }
                    ) { pad ->
                        Row(Modifier.padding(pad).fillMaxSize()) {
                            if (rail) NavigationRail {
                                NavigationRailItem(route == 0, { route = 0 }, { Icon(Icons.Default.Dashboard, null) }, label = { Text("Painel") })
                                NavigationRailItem(route == 1, { route = 1 }, { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("Multi-IA") })
                                NavigationRailItem(route == 2, { route = 2 }, { Icon(Icons.Default.Tune, null) }, label = { Text("Temas") })
                            }
                            Box(Modifier.weight(1f)) {
                                when (route) {
                                    0 -> DashboardScreen(srv, tel, net, cnt) { route = 1 }
                                    1 -> MultiAiScreen(chatVm)
                                    2 -> PersonalizationScreen(cfg, { nc -> scope.launch { app.uiPrefs.edit { it[key] = Json.encodeToString(DexterThemeConfig.serializer(), nc) } } }) {
                                        scope.launch(Dispatchers.IO) { app.database.dexterDao().clearAllConversations(); app.vault.wipeAllSecrets(); app.uiPrefs.edit { it.clear() } }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
