
$root = Join-Path (Get-Location) "DexterSuperAI"
function Put($p, $c) {
    $f = Join-Path $root $p
    New-Item -ItemType Directory -Path (Split-Path $f -Parent) -Force | Out-Null
    [System.IO.File]::WriteAllText($f, $c, [System.Text.UTF8Encoding]::new($false))
}

Put "settings.gradle.kts" @'
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "DexterSuperAI"
include(":app")
'@

Put "build.gradle.kts" @'
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.1.20" apply false
    id("com.google.devtools.ksp") version "2.1.20-1.0.31" apply false
}
'@

Put "gradle.properties" @'
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
'@

Put "app\build.gradle.kts" @'
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}
android {
    namespace = "com.dexter.app"
    compileSdk = 35
    defaultConfig { applicationId = "com.dexter.app"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "1.0.0" }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources { excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "META-INF/INDEX.LIST", "META-INF/io.netty.versions.properties") } }
}
dependencies {
    val ktor = "3.1.2"; val room = "2.7.1"
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("io.ktor:ktor-server-core:$ktor")
    implementation("io.ktor:ktor-server-cio:$ktor")
    implementation("io.ktor:ktor-server-content-negotiation:$ktor")
    implementation("io.ktor:ktor-server-auth:$ktor")
    implementation("io.ktor:ktor-client-core:$ktor")
    implementation("io.ktor:ktor-client-okhttp:$ktor")
    implementation("io.ktor:ktor-client-content-negotiation:$ktor")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktor")
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")
    implementation("androidx.datastore:datastore-preferences:1.1.4")
    implementation("com.google.crypto.tink:tink-android:1.16.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("io.coil-kt.coil3:coil-compose:3.1.0")
}
'@

Put "app\src\main\AndroidManifest.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <application
        android:name=".DexterApplication"
        android:allowBackup="false"
        android:icon="@drawable/ic_launcher"
        android:label="Dexter♧♧"
        android:networkSecurityConfig="@xml/network_security_config"
        android:supportsRtl="true"
        android:theme="@style/Theme.Dexter">
        <activity android:name=".MainActivity" android:exported="true" android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <service android:name=".DexterServerService" android:exported="false" android:foregroundServiceType="dataSync" />
        <receiver android:name=".DexterStatusWidgetReceiver" android:exported="true">
            <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/dexter_widget_info" />
        </receiver>
    </application>
</manifest>
'@

Put "app\src\main\res\drawable\ic_launcher.xml" @'
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#050508" android:pathData="M0,0h108v108h-108z" />
    <path android:fillColor="#00000000" android:strokeColor="#00F0FF" android:strokeWidth="4" android:pathData="M54,14 L88,34 L88,74 L54,94 L20,74 L20,34 Z" />
    <path android:fillColor="#FF003C" android:pathData="M54,32 L72,54 L54,76 L36,54 Z" />
</vector>
'@

Put "app\src\main\res\xml\network_security_config.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">127.0.0.1</domain>
        <domain includeSubdomains="false">localhost</domain>
    </domain-config>
</network-security-config>
'@

Put "app\src\main\res\xml\dexter_widget_info.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="180dp" android:minHeight="60dp" android:targetCellWidth="3" android:targetCellHeight="1"
    android:updatePeriodMillis="1800000" android:resizeMode="horizontal|vertical" android:widgetCategory="home_screen" />
'@

Put "app\src\main\res\values\themes.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<resources><style name="Theme.Dexter" parent="android:Theme.Material.NoActionBar" /></resources>
'@

# --- ARQUIVO KOTLIN 1: Segurança + Telemetria + Banco Room ---
Put "app\src\main\java\com\dexter\app\DexterCore.kt" @'
package com.dexter.app

import android.app.ActivityManager
import android.content.*
import android.net.*
import android.os.*
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import com.google.crypto.tink.*
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.security.SecureRandom

private val Context.vaultStore by preferencesDataStore("dexter_secure_vault")

class CryptoVault(private val context: Context) {
    private val aead: Aead by lazy {
        AeadConfig.register()
        AndroidKeysetManager.Builder()
            .withSharedPref(context, "dexter_master_keyset", "dexter_keyset_prefs")
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://dexter_master_key")
            .build().keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    suspend fun saveSecret(alias: String, value: String) = withContext(Dispatchers.IO) {
        val enc = Base64.encodeToString(aead.encrypt(value.toByteArray(), alias.toByteArray()), Base64.NO_WRAP)
        context.vaultStore.edit { it[stringPreferencesKey("sec_$alias")] = enc }
    }

    suspend fun getSecret(alias: String): String? = withContext(Dispatchers.IO) {
        val enc = context.vaultStore.data.first()[stringPreferencesKey("sec_$alias")] ?: return@withContext null
        runCatching { String(aead.decrypt(Base64.decode(enc, Base64.NO_WRAP), alias.toByteArray())) }.getOrNull()
    }

    suspend fun wipeAllSecrets() = withContext(Dispatchers.IO) { context.vaultStore.edit { it.clear() } }

    companion object {
        fun generateEphemeralToken(): String = ByteArray(32).also { SecureRandom().nextBytes(it) }
            .let { Base64.encodeToString(it, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING) }
    }
}

enum class ConnectionTransport { OFFLINE, WIFI, CELLULAR, SATELLITE, ETHERNET, OTHER }

data class NetworkState(
    val isConnected: Boolean = false,
    val transport: ConnectionTransport = ConnectionTransport.OFFLINE,
    val isBandwidthConstrained: Boolean = false,
    val satelliteHardwareReported: Boolean = false
)

data class DeviceTelemetry(
    val usedRamMb: Long = 0, val totalRamMb: Long = 0, val ramPercent: Float = 0f,
    val cpuAppLoadPercent: Float = 0f, val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val batteryTempCelsius: Float? = null, val thermalStatusLabel: String = "Indisponível",
    val dataUsageBytesSession: Long = 0L
)

class SystemTelemetryMonitor(private val context: Context, scope: CoroutineScope) {
    private val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()
    private val _networkState = MutableStateFlow(NetworkState())
    val networkState: StateFlow<NetworkState> = _networkState.asStateFlow()

    private val uid = Process.myUid()
    private val baseTraffic = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L) + TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
    private var prevCpu = Process.getElapsedCpuTime()
    private var prevWall = SystemClock.elapsedRealtime()

    private val netCb = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, nc: NetworkCapabilities) = updateNet(nc)
        override fun onLost(n: Network) = refreshNet()
    }

    init {
        refreshNet()
        cm.registerDefaultNetworkCallback(netCb)
        scope.launch(Dispatchers.Default) { while (isActive) { sample(); delay(2000L) } }
    }

    private fun refreshNet() {
        val nc = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        if (nc == null) _networkState.value = NetworkState() else updateNet(nc)
    }

    private fun updateNet(nc: NetworkCapabilities) {
        val online = nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val sat = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && nc.hasTransport(NetworkCapabilities.TRANSPORT_SATELLITE)
        val constrained = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && !nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_BANDWIDTH_CONSTRAINED)
        val tr = when {
            !online -> ConnectionTransport.OFFLINE
            sat -> ConnectionTransport.SATELLITE
            nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionTransport.WIFI
            nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionTransport.CELLULAR
            nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionTransport.ETHERNET
            else -> ConnectionTransport.OTHER
        }
        _networkState.value = NetworkState(online, tr, constrained || sat, sat)
    }

    private fun sample() {
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val tot = mi.totalMem / 1048576L; val used = (tot - mi.availMem / 1048576L).coerceAtLeast(0L)
        val nowW = SystemClock.elapsedRealtime(); val nowC = Process.getElapsedCpuTime()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val cpu = (((nowC - prevCpu).coerceAtLeast(0L).toFloat() / ((nowW - prevWall).coerceAtLeast(1L) * cores)) * 100f).coerceIn(0f, 100f)
        prevWall = nowW; prevCpu = nowC
        val tempRaw = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "Normal"; PowerManager.THERMAL_STATUS_LIGHT -> "Morno"
            PowerManager.THERMAL_STATUS_MODERATE -> "Moderado"; PowerManager.THERMAL_STATUS_SEVERE -> "Elevado"
            PowerManager.THERMAL_STATUS_CRITICAL, PowerManager.THERMAL_STATUS_EMERGENCY, PowerManager.THERMAL_STATUS_SHUTDOWN -> "Crítico"
            else -> "Desconhecido"
        } else "API < 29"
        val rxTx = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L) + TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
        _telemetry.value = DeviceTelemetry(used, tot, if (tot > 0) used * 100f / tot else 0f, cpu, cores, if (tempRaw > 0) tempRaw / 10f else null, thermal, (rxTx - baseTraffic).coerceAtLeast(0L))
    }
}

@Entity(tableName = "conversations")
data class ConversationEntity(@PrimaryKey val id: String, val title: String, val activeModelId: String, val isFavorite: Boolean = false, val updatedAt: Long = System.currentTimeMillis())

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(entity = ConversationEntity::class, parentColumns = ["id"], childColumns = ["conversationId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey val id: String, val conversationId: String, val role: String, val content: String,
    val modelId: String, val providerId: String, val isLocalExecution: Boolean, val latencyMs: Long = 0L,
    val isFavorite: Boolean = false, val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_providers")
data class ProviderConfigEntity(
    @PrimaryKey val id: String, val displayName: String, val baseUrl: String,
    val apiFormat: String, val isLocalProvider: Boolean, val defaultModelId: String
)

@Dao
interface DexterDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC") fun observeConversations(): Flow<List<ConversationEntity>>
    @Query("SELECT COUNT(*) FROM conversations") fun observeConversationCount(): Flow<Int>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertConversation(conv: ConversationEntity)
    @Query("SELECT * FROM messages WHERE conversationId = :cid ORDER BY timestamp ASC") fun observeMessages(cid: String): Flow<List<MessageEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMessage(msg: MessageEntity)
    @Query("UPDATE messages SET isFavorite = :fav WHERE id = :id") suspend fun setMessageFavorite(id: String, fav: Boolean)
    @Query("SELECT * FROM ai_providers") fun observeProviders(): Flow<List<ProviderConfigEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProvider(provider: ProviderConfigEntity)
    @Query("DELETE FROM conversations") suspend fun clearAllConversations()
}

@Database(entities = [ConversationEntity::class, MessageEntity::class, ProviderConfigEntity::class], version = 1, exportSchema = false)
abstract class DexterDatabase : RoomDatabase() { abstract fun dexterDao(): DexterDao }
'@

# --- ARQUIVO KOTLIN 2: Central Multi-IA + Provedores Oficiais + Orquestrador ---
Put "app\src\main\java\com\dexter\app\DexterAi.kt" @'
package com.dexter.app

import android.util.LruCache
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

data class ChatTurn(val role: String, val content: String)
data class AiCompletionResult(val modelId: String, val providerId: String, val text: String, val isLocalExecution: Boolean, val latencyMs: Long, val fromCache: Boolean = false, val error: String? = null)

interface AiProviderAdapter {
    val providerId: String; val isLocal: Boolean
    suspend fun complete(modelId: String, messages: List<ChatTurn>, systemPrompt: String?, apiKey: String?, baseUrl: String): AiCompletionResult
}

interface OnDeviceLlmEngine {
    val isModelLoaded: Boolean
    suspend fun generate(prompt: String): Result<String>
}

object DexterHttpClientFactory {
    fun create() = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; encodeDefaults = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 60_000; connectTimeoutMillis = 15_000 }
    }
}

class OpenAiCompatibleAdapter(private val client: HttpClient, override val providerId: String, override val isLocal: Boolean) : AiProviderAdapter {
    override suspend fun complete(modelId: String, messages: List<ChatTurn>, systemPrompt: String?, apiKey: String?, baseUrl: String): AiCompletionResult {
        val t0 = System.currentTimeMillis()
        if (!isLocal && apiKey.isNullOrBlank()) return AiCompletionResult(modelId, providerId, "", isLocal, 0, error = "Chave API ausente para $providerId")
        return runCatching {
            val body = buildJsonObject {
                put("model", modelId)
                putJsonArray("messages") {
                    if (!systemPrompt.isNullOrBlank()) addJsonObject { put("role", "system"); put("content", systemPrompt) }
                    messages.forEach { addJsonObject { put("role", it.role); put("content", it.content) } }
                }
            }
            val res = client.post("${baseUrl.trimEnd('/')}/chat/completions") {
                contentType(ContentType.Application.Json)
                if (!apiKey.isNullOrBlank()) header(HttpHeaders.Authorization, "Bearer $apiKey")
                setBody(body)
            }
            val raw = res.bodyAsText()
            if (!res.status.isSuccess()) error("HTTP ${res.status.value}: $raw")
            val txt = Json.parseToJsonElement(raw).jsonObject["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content ?: error("Resposta vazia")
            AiCompletionResult(modelId, providerId, txt, isLocal, System.currentTimeMillis() - t0)
        }.getOrElse { AiCompletionResult(modelId, providerId, "", isLocal, System.currentTimeMillis() - t0, error = it.message) }
    }
}

class GeminiAdapter(private val client: HttpClient) : AiProviderAdapter {
    override val providerId = "gemini"; override val isLocal = false
    override suspend fun complete(modelId: String, messages: List<ChatTurn>, systemPrompt: String?, apiKey: String?, baseUrl: String): AiCompletionResult {
        val t0 = System.currentTimeMillis()
        if (apiKey.isNullOrBlank()) return AiCompletionResult(modelId, providerId, "", false, 0, error = "Chave API do Gemini ausente")
        return runCatching {
            val body = buildJsonObject {
                if (!systemPrompt.isNullOrBlank()) putJsonObject("systemInstruction") { putJsonArray("parts") { addJsonObject { put("text", systemPrompt) } } }
                putJsonArray("contents") {
                    messages.forEach { addJsonObject { put("role", if (it.role == "assistant") "model" else "user"); putJsonArray("parts") { addJsonObject { put("text", it.content) } } } }
                }
            }
            val res = client.post("${baseUrl.trimEnd('/')}/models/$modelId:generateContent") {
                contentType(ContentType.Application.Json); header("x-goog-api-key", apiKey); setBody(body)
            }
            val raw = res.bodyAsText()
            if (!res.status.isSuccess()) error("HTTP ${res.status.value}: $raw")
            val txt = Json.parseToJsonElement(raw).jsonObject["candidates"]?.jsonArray?.firstOrNull()?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content ?: error("Resposta vazia")
            AiCompletionResult(modelId, providerId, txt, false, System.currentTimeMillis() - t0)
        }.getOrElse { AiCompletionResult(modelId, providerId, "", false, System.currentTimeMillis() - t0, error = it.message) }
    }
}

class AnthropicAdapter(private val client: HttpClient) : AiProviderAdapter {
    override val providerId = "anthropic"; override val isLocal = false
    override suspend fun complete(modelId: String, messages: List<ChatTurn>, systemPrompt: String?, apiKey: String?, baseUrl: String): AiCompletionResult {
        val t0 = System.currentTimeMillis()
        if (apiKey.isNullOrBlank()) return AiCompletionResult(modelId, providerId, "", false, 0, error = "Chave API da Anthropic ausente")
        return runCatching {
            val body = buildJsonObject {
                put("model", modelId); put("max_tokens", 2048)
                if (!systemPrompt.isNullOrBlank()) put("system", systemPrompt)
                putJsonArray("messages") { messages.filter { it.role != "system" }.forEach { addJsonObject { put("role", it.role); put("content", it.content) } } }
            }
            val res = client.post("${baseUrl.trimEnd('/')}/messages") {
                contentType(ContentType.Application.Json); header("x-api-key", apiKey); header("anthropic-version", "2023-06-01"); setBody(body)
            }
            val raw = res.bodyAsText()
            if (!res.status.isSuccess()) error("HTTP ${res.status.value}: $raw")
            val txt = Json.parseToJsonElement(raw).jsonObject["content"]?.jsonArray?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content ?: error("Resposta vazia")
            AiCompletionResult(modelId, providerId, txt, false, System.currentTimeMillis() - t0)
        }.getOrElse { AiCompletionResult(modelId, providerId, "", false, System.currentTimeMillis() - t0, error = it.message) }
    }
}

class DexterOrchestrator(private val vault: CryptoVault, client: HttpClient, private val onDevice: OnDeviceLlmEngine? = null) {
    private val adapters = mutableMapOf<String, AiProviderAdapter>(
        "openai" to OpenAiCompatibleAdapter(client, "openai", false),
        "openrouter" to OpenAiCompatibleAdapter(client, "openrouter", false),
        "gemini" to GeminiAdapter(client),
        "anthropic" to AnthropicAdapter(client),
        "ollama_local" to OpenAiCompatibleAdapter(client, "ollama_local", true)
    )
    private val cache = LruCache<String, AiCompletionResult>(32)

    suspend fun askDexter(providerId: String, modelId: String, baseUrl: String, history: List<ChatTurn>, dexterPersona: Boolean = true, useCache: Boolean = true): AiCompletionResult {
        val prompt = history.lastOrNull { it.role == "user" }?.content.orEmpty()
        val key = "$providerId:$modelId:${prompt.hashCode()}"
        if (useCache && history.size <= 1) cache.get(key)?.let { return it.copy(fromCache = true, latencyMs = 0) }
        if (providerId == "on_device") {
            val t0 = System.currentTimeMillis()
            if (onDevice == null || !onDevice.isModelLoaded) return AiCompletionResult(modelId, providerId, "", true, 0, error = "Nenhum modelo local carregado.")
            return onDevice.generate(prompt).fold(
                { AiCompletionResult(modelId, providerId, it, true, System.currentTimeMillis() - t0) },
                { AiCompletionResult(modelId, providerId, "", true, System.currentTimeMillis() - t0, error = it.message) }
            )
        }
        val adapter = adapters[providerId] ?: adapters["openai"]!!
        val apiKey = if (adapter.isLocal) null else vault.getSecret("api_key_$providerId")
        val sys = if (dexterPersona) "Você é Dexter♧♧, uma IA assistente tática de alta precisão, objetiva e tecnicamente rigorosa." else null
        return adapter.complete(modelId, history, sys, apiKey, baseUrl).also { if (it.error == null && history.size <= 1) cache.put(key, it) }
    }

    suspend fun compareModels(targets: List<Triple<String, String, String>>, prompt: String): List<AiCompletionResult> = coroutineScope {
        targets.map { (p, m, u) -> async(Dispatchers.IO) { askDexter(p, m, u, listOf(ChatTurn("user", prompt)), dexterPersona = false, useCache = false) } }.awaitAll()
    }
}
'@

# --- ARQUIVO KOTLIN 3: Servidor Ktor Embarcado em ForegroundService ---
Put "app\src\main\java\com\dexter\app\DexterServer.kt" @'
package com.dexter.app

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import androidx.core.app.NotificationCompat
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable

@Serializable
data class LocalChatRequest(val providerId: String, val modelId: String, val baseUrl: String, val prompt: String)

data class ServerStatusSnapshot(
    val isRunning: Boolean = false, val host: String = "127.0.0.1", val port: Int = 8448,
    val activeConnections: Long = 0L, val uptimeSeconds: Long = 0L, val authTokenPreview: String = "••••"
)

object ServerStateRegistry {
    private val _status = MutableStateFlow(ServerStatusSnapshot())
    val status: StateFlow<ServerStatusSnapshot> = _status.asStateFlow()
    @Volatile var currentToken: String? = null
    fun update(s: ServerStatusSnapshot) { _status.value = s }
}

class DexterServerService : Service() {
    companion object {
        lateinit var orchestratorProvider: () -> DexterOrchestrator
        lateinit var telemetryProvider: () -> SystemTelemetryMonitor
        fun start(ctx: Context) {
            val i = Intent(ctx, DexterServerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i) else ctx.startService(i)
        }
        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, DexterServerService::class.java)) }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engine: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null
    private var startTs = 0L; private var reqs = 0L

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("dexter_srv", "Dexter♧♧ Server", NotificationManager.IMPORTANCE_LOW))
        }
        val notif = NotificationCompat.Builder(this, "dexter_srv")
            .setContentTitle("Dexter♧♧ Super AI Core").setContentText("Servidor Local Ativo • 127.0.0.1:8448")
            .setSmallIcon(android.R.drawable.stat_notify_sync).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) startForeground(7701, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else startForeground(7701, notif)

        if (engine == null) {
            val token = CryptoVault.generateEphemeralToken().also { ServerStateRegistry.currentToken = it }
            startTs = System.currentTimeMillis()
            val orch = orchestratorProvider(); val tel = telemetryProvider()
            scope.launch {
                engine = embeddedServer(CIO, host = "127.0.0.1", port = 8448) {
                    install(ContentNegotiation) { json() }
                    install(Authentication) { bearer("dexter-auth") { authenticate { c -> if (c.token == token) UserIdPrincipal("ui") else null } } }
                    routing {
                        get("/health") { call.respond(mapOf("status" to "ONLINE", "platform" to "Dexter♧♧")) }
                        authenticate("dexter-auth") {
                            get("/telemetry") {
                                reqs++
                                call.respond(mapOf("ramMb" to tel.telemetry.value.usedRamMb.toString(), "net" to tel.networkState.value.transport.name))
                            }
                            post("/v1/chat") {
                                reqs++
                                val req = call.receive<LocalChatRequest>()
                                val res = orch.askDexter(req.providerId, req.modelId, req.baseUrl, listOf(ChatTurn("user", req.prompt)))
                                if (res.error != null) call.respond(HttpStatusCode.BadGateway, mapOf("error" to res.error))
                                else call.respond(mapOf("text" to res.text, "modelId" to res.modelId, "isLocal" to res.isLocalExecution.toString(), "latencyMs" to res.latencyMs.toString()))
                            }
                        }
                    }
                }.also { it.start(wait = false) }
                while (isActive && engine != null) {
                    ServerStateRegistry.update(ServerStatusSnapshot(true, "127.0.0.1", 8448, reqs, (System.currentTimeMillis() - startTs) / 1000L, token.take(6) + "••••"))
                    delay(1000L)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        engine?.stop(300, 1000); engine = null; ServerStateRegistry.currentToken = null
        ServerStateRegistry.update(ServerStatusSnapshot(false)); scope.cancel(); super.onDestroy()
    }
}
'@

# --- ARQUIVO KOTLIN 4: Identidade Visual Neon + Painel + Multi-IA + Personalização ---
Put "app\src\main\java\com\dexter\app\DexterUi.kt" @'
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
    val id: String = "dexter_cyber", val name: String = "Dexter Cyber Core", val author: String = "Dexter♧♧",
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

    LazyVerticalGrid(GridCells.Adaptive(310.dp), Modifier.fillMaxSize(), PaddingValues(16.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(12.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text("DEXTER♧♧ COMMAND", style = MaterialTheme.typography.headlineSmall, color = blue, fontWeight = FontWeight.Bold)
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
                    OutlinedTextField(input, { input = it }, placeholder = { Text("Comando para Dexter♧♧...") }, modifier = Modifier.weight(1f))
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
                            OutlinedTextField(keyTxt, { keyTxt = it }, label = { Text("API Key ($keyTarget)") }, modifier = Modifier.fillMaxWidth())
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
'@

# --- ARQUIVO KOTLIN 5: Application + Widget + Activity Adaptativa ---
Put "app\src\main\java\com\dexter\app\MainActivity.kt" @'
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
                Text("DEXTER♧♧ CORE", style = TextStyle(color = ColorProvider(Color(0xFF00F0FF))))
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
'@

Write-Host "Pronto! Pasta criada em: $root" -ForegroundColor Green
