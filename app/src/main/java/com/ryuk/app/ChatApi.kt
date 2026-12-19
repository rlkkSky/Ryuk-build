package com.ryuk.app

import android.os.Handler
import android.os.Looper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class Msg(val role: String, val content: String)

object ChatApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    private val main = Handler(Looper.getMainLooper())
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun send(prefs: Prefs, history: List<Msg>, userText: String, cb: (Result<String>) -> Unit) {
        when (prefs.mode) {
            "SERVER" -> sendServer(prefs, history, userText, cb)
            "API" -> sendOpenAiCompat(prefs, history, userText, cb)
            else -> sendMyAi(prefs, history, userText, cb)
        }
    }

    private fun sendMyAi(prefs: Prefs, history: List<Msg>, userText: String, cb: (Result<String>) -> Unit) {
        // "My AI" uses the configured API if present, otherwise runs in local rule-based mode.
        if (prefs.apiKey.isNotBlank() && prefs.apiBaseUrl.isNotBlank()) {
            sendOpenAiCompat(prefs, history, userText, cb, systemOverride = prefs.buildSystemPrompt())
        } else {
            val reply = localMyAi(prefs, userText)
            main.post { cb(Result.success(reply)) }
        }
    }

    private fun localMyAi(prefs: Prefs, userText: String): String {
        val t = userText.trim()
        val lower = t.lowercase()

        // simple teaching commands in local mode
        if (lower.startsWith("aprenda:") || lower.startsWith("aprenda ")) {
            val note = t.substringAfter(":").ifBlank { t.substringAfter(" ") }.trim()
            if (note.isNotBlank()) {
                prefs.appendMemory(note)
                return "Aprendi. Guardei na memória: \"$note\". (Modo local, sem API configurada.)"
            }
        }
        if (lower.startsWith("regra:") || lower.startsWith("regra ")) {
            val rule = t.substringAfter(":").ifBlank { t.substringAfter(" ") }.trim()
            if (rule.isNotBlank()) {
                prefs.myAiRules = prefs.myAiRules.trim() + "\n- " + rule
                return "Regra adicionada. Vou seguir: \"$rule\". (Modo local.)"
            }
        }
        if (lower == "memoria" || lower == "memória" || lower == "mostrar memoria" || lower == "mostrar memória") {
            val mem = prefs.memory.ifBlank { "(vazia)" }
            return "Minha memória atual:\n$mem"
        }
        if (lower == "regras" || lower == "mostrar regras") {
            return "Minhas regras atuais:\n${prefs.myAiRules}"
        }

        val memCount = prefs.memory.lines().count { it.trim().startsWith("-") }
        return "Sou a ${prefs.myAiName} (modo iniciante/local). Ainda não tenho uma API configurada, então respondo de forma simples.\n\n" +
            "Você disse: \"$t\"\n\n" +
            "O que eu sei fazer agora: guardar o que você me ensinar.\n" +
            "- Para ensinar: escreva `aprenda: ...`\n" +
            "- Para nova regra: escreva `regra: ...`\n" +
            "- Para ver memória: `memoria`\n" +
            "- Para ver regras: `regras`\n" +
            "Memória aprendida: $memCount item(ns).\n\n" +
            "Dica: em Configurações > API, coloque uma Base URL + chave + modelo para eu responder de verdade usando suas regras."
    }

    private fun sendOpenAiCompat(prefs: Prefs, history: List<Msg>, userText: String, cb: (Result<String>) -> Unit, systemOverride: String? = null) {
        val base = prefs.apiBaseUrl.trim().trimEnd('/')
        val key = prefs.apiKey.trim()
        val model = prefs.apiModel.trim().ifBlank { "gpt-4o-mini" }
        if (base.isBlank() || key.isBlank()) {
            main.post { cb(Result.failure(IllegalStateException("Configure a Base URL e a API key nas Configurações."))) }
            return
        }
        val messages = JSONArray()
        val sys = systemOverride ?: "Você é Ryuk, um assistente útil. Responda de forma clara e direta."
        messages.put(JSONObject().put("role", "system").put("content", sys))
        val tail = if (history.size > 20) history.takeLast(20) else history
        for (m in tail) {
            messages.put(JSONObject().put("role", m.role).put("content", m.content))
        }
        messages.put(JSONObject().put("role", "user").put("content", userText))

        val bodyJson = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.7)
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonType))
            .build()

        client.newCall(req).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                main.post { cb(Result.failure(e)) }
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        main.post { cb(Result.failure(IOException("HTTP ${it.code}: ${raw.take(500)}"))) }
                        return
                    }
                    try {
                        val root = JSONObject(raw)
                        val content = root.getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")
                        main.post { cb(Result.success(content.trim())) }
                    } catch (e: Exception) {
                        main.post { cb(Result.failure(IOException("Resposta inesperada da API: ${raw.take(500)}"))) }
                    }
                }
            }
        })
    }

    private fun sendServer(prefs: Prefs, history: List<Msg>, userText: String, cb: (Result<String>) -> Unit) {
        val base = prefs.serverUrl.trim().trimEnd('/')
        if (base.isBlank()) {
            main.post { cb(Result.failure(IllegalStateException("Configure a URL do servidor OpenCode nas Configurações."))) }
            return
        }
        // Minimal compatible call: POST {base}/v1/chat with {message} (best-effort; server mode is configurable)
        val payload = JSONObject()
            .put("message", userText)
            .put("system", prefs.buildSystemPrompt())
        val url = "$base/v1/chat"
        val req = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        client.newCall(req).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                main.post { cb(Result.failure(IOException("Falha ao conectar no servidor: ${e.message}. Confira a URL/pareamento.", e))) }
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        main.post { cb(Result.failure(IOException("Servidor HTTP ${it.code}: ${raw.take(500)}"))) }
                        return
                    }
                    val reply = try {
                        val root = JSONObject(raw)
                        when {
                            root.has("reply") -> root.getString("reply")
                            root.has("content") -> root.getString("content")
                            root.has("message") -> root.getString("message")
                            else -> raw
                        }
                    } catch (_: Exception) { raw }
                    main.post { cb(Result.success(reply.trim().ifBlank { "(resposta vazia do servidor)" })) }
                }
            }
        })
    }

    fun syncToCloud(prefs: Prefs, cb: (Result<String>) -> Unit) {
        if (!prefs.cloudEnabled) { main.post { cb(Result.failure(IllegalStateException("Nuvem desativada."))) }; return }
        val endpoint = prefs.cloudEndpoint.trim()
        val token = prefs.cloudToken.trim()
        if (endpoint.isBlank()) { main.post { cb(Result.failure(IllegalStateException("Configure o endpoint da nuvem."))) }; return }
        val payload = JSONObject()
            .put("email", prefs.userEmail)
            .put("myAiName", prefs.myAiName)
            .put("myAiRules", prefs.myAiRules)
            .put("memory", prefs.memory)
            .put("mode", prefs.mode)
            .put("updatedAt", System.currentTimeMillis())
        val reqBuilder = Request.Builder().url(endpoint).addHeader("Content-Type", "application/json")
        if (token.isNotBlank()) reqBuilder.addHeader("Authorization", "Bearer $token")
        val req = reqBuilder.post(payload.toString().toRequestBody(jsonType)).build()
        client.newCall(req).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) { main.post { cb(Result.failure(e)) } }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) main.post { cb(Result.failure(IOException("HTTP ${it.code}: ${raw.take(300)}"))) }
                    else main.post { cb(Result.success("Sincronizado na nuvem.")) }
                }
            }
        })
    }
}
