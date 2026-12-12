package com.dexter.app

import android.app.ActivityManager
import android.content.*
import android.net.*
import android.os.*
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.crypto.tink.*
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.security.SecureRandom
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.serializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

@Serializable
data class ConversationEntity(val id: String, val title: String, val activeModelId: String, val isFavorite: Boolean = false, val updatedAt: Long = System.currentTimeMillis())

@Serializable
data class MessageEntity(
    val id: String, val conversationId: String, val role: String, val content: String,
    val modelId: String, val providerId: String, val isLocalExecution: Boolean, val latencyMs: Long = 0L,
    val isFavorite: Boolean = false, val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class ProviderConfigEntity(
    val id: String, val displayName: String, val baseUrl: String,
    val apiFormat: String, val isLocalProvider: Boolean, val defaultModelId: String
)

/** Small local JSON store. API keys remain in CryptoVault, separate from chat history. */
class DexterDao(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("dexter_local_data", Context.MODE_PRIVATE)
    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }
    private val _conversations = MutableStateFlow(loadRows<ConversationEntity>("conversations"))
    private val _messages = MutableStateFlow(loadRows<MessageEntity>("messages"))
    private val _providers = MutableStateFlow(loadRows<ProviderConfigEntity>("providers"))

    fun observeConversations(): Flow<List<ConversationEntity>> = _conversations
    fun observeConversationCount(): Flow<Int> = _conversations.map { it.size }
    fun observeMessages(cid: String): Flow<List<MessageEntity>> = _messages.map { rows -> rows.filter { it.conversationId == cid }.sortedBy { it.timestamp } }
    fun observeProviders(): Flow<List<ProviderConfigEntity>> = _providers

    suspend fun upsertConversation(conv: ConversationEntity) = synchronized(lock) {
        val rows = (_conversations.value.filterNot { it.id == conv.id } + conv).sortedByDescending { it.updatedAt }
        saveRows("conversations", rows); _conversations.value = rows
    }
    suspend fun insertMessage(msg: MessageEntity) = synchronized(lock) {
        val rows = (_messages.value.filterNot { it.id == msg.id } + msg).sortedBy { it.timestamp }
        saveRows("messages", rows); _messages.value = rows
    }
    suspend fun setMessageFavorite(id: String, fav: Boolean) = synchronized(lock) {
        val rows = _messages.value.map { if (it.id == id) it.copy(isFavorite = fav) else it }
        saveRows("messages", rows); _messages.value = rows
    }
    suspend fun upsertProvider(provider: ProviderConfigEntity) = synchronized(lock) {
        val rows = (_providers.value.filterNot { it.id == provider.id } + provider).sortedBy { it.displayName }
        saveRows("providers", rows); _providers.value = rows
    }
    suspend fun clearAllConversations() = synchronized(lock) {
        saveRows("conversations", emptyList<ConversationEntity>()); _conversations.value = emptyList()
        saveRows("messages", emptyList<MessageEntity>()); _messages.value = emptyList()
    }

    private inline fun <reified T> loadRows(key: String): List<T> = runCatching {
        preferences.getString(key, null)?.let { json.decodeFromString(ListSerializer(serializer<T>()), it) } ?: emptyList()
    }.getOrDefault(emptyList())

    private inline fun <reified T> saveRows(key: String, rows: List<T>) {
        preferences.edit().putString(key, json.encodeToString(ListSerializer(serializer<T>()), rows)).apply()
    }
}

class DexterDatabase(context: Context) {
    private val dao = DexterDao(context)
    fun dexterDao(): DexterDao = dao
}
