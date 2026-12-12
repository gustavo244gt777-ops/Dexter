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
        val sys = if (dexterPersona) "Você é Dexter, uma IA assistente tática de alta precisão, objetiva e tecnicamente rigorosa." else null
        return adapter.complete(modelId, history, sys, apiKey, baseUrl).also { if (it.error == null && history.size <= 1) cache.put(key, it) }
    }

    suspend fun compareModels(targets: List<Triple<String, String, String>>, prompt: String): List<AiCompletionResult> = coroutineScope {
        targets.map { (p, m, u) -> async(Dispatchers.IO) { askDexter(p, m, u, listOf(ChatTurn("user", prompt)), dexterPersona = false, useCache = false) } }.awaitAll()
    }
}
