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
            getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("dexter_srv", "Dexter Server", NotificationManager.IMPORTANCE_LOW))
        }
        val notif = NotificationCompat.Builder(this, "dexter_srv")
            .setContentTitle("Dexter Super AI Core").setContentText("Servidor Local Ativo • 127.0.0.1:8448")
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
                        get("/health") { call.respond(mapOf("status" to "ONLINE", "platform" to "Dexter")) }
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
