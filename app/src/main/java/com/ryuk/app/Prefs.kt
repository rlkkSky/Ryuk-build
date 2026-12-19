package com.ryuk.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class Prefs(ctx: Context) {
    private val masterKey = MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
    private val secure: SharedPreferences = try {
        EncryptedSharedPreferences.create(
            ctx,
            "ryuk_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        ctx.getSharedPreferences("ryuk_secure_fallback", Context.MODE_PRIVATE)
    }
    private val p: SharedPreferences = ctx.getSharedPreferences("ryuk_prefs", Context.MODE_PRIVATE)

    var mode: String
        get() = p.getString("mode", "MY_AI") ?: "MY_AI"
        set(v) = p.edit().putString("mode", v).apply()

    var serverUrl: String
        get() = p.getString("serverUrl", "") ?: ""
        set(v) = p.edit().putString("serverUrl", v).apply()

    var apiBaseUrl: String
        get() = p.getString("apiBaseUrl", "https://api.openai.com/v1") ?: "https://api.openai.com/v1"
        set(v) = p.edit().putString("apiBaseUrl", v).apply()

    var apiModel: String
        get() = p.getString("apiModel", "gpt-4o-mini") ?: "gpt-4o-mini"
        set(v) = p.edit().putString("apiModel", v).apply()

    var apiKey: String
        get() = secure.getString("apiKey", "") ?: ""
        set(v) = secure.edit().putString("apiKey", v).apply()

    var fontColor: String
        get() = p.getString("fontColor", "#F2F2F2") ?: "#F2F2F2"
        set(v) = p.edit().putString("fontColor", v).apply()

    var accentColor: String
        get() = p.getString("accentColor", "#D43C5A") ?: "#D43C5A"
        set(v) = p.edit().putString("accentColor", v).apply()

    var fontSize: Float
        get() = p.getFloat("fontSize", 16f)
        set(v) = p.edit().putFloat("fontSize", v).apply()

    var myAiName: String
        get() = p.getString("myAiName", "Ryuk AI") ?: "Ryuk AI"
        set(v) = p.edit().putString("myAiName", v).apply()

    // The "dumb beginner AI" rules the user teaches. Stored as text (can be synced to cloud later).
    var myAiRules: String
        get() = p.getString("myAiRules",
            "Você é uma IA iniciante chamada Ryuk AI. Você começa sem saber quase nada. " +
            "Siga exatamente as regras que o usuário te ensinar. " +
            "Quando não souber algo, pergunte ao usuário e aprenda com a resposta. " +
            "Seja honesto, simples e direto."
        ) ?: ""
        set(v) = p.edit().putString("myAiRules", v).apply()

    var memory: String
        get() = p.getString("memory", "") ?: ""
        set(v) = p.edit().putString("memory", v).apply()

    fun appendMemory(note: String) {
        val clean = note.trim()
        if (clean.isEmpty()) return
        val current = memory.trim()
        memory = if (current.isEmpty()) "- $clean" else "$current\n- $clean"
    }

    var cloudEnabled: Boolean
        get() = p.getBoolean("cloudEnabled", false)
        set(v) = p.edit().putBoolean("cloudEnabled", v).apply()

    var cloudEndpoint: String
        get() = p.getString("cloudEndpoint", "") ?: ""
        set(v) = p.edit().putString("cloudEndpoint", v).apply()

    var cloudToken: String
        get() = secure.getString("cloudToken", "") ?: ""
        set(v) = secure.edit().putString("cloudToken", v).apply()

    var userEmail: String
        get() = p.getString("userEmail", "") ?: ""
        set(v) = p.edit().putString("userEmail", v).apply()

    fun buildSystemPrompt(): String {
        val mem = memory.trim()
        val memBlock = if (mem.isEmpty()) "(nenhum ensinamento ainda)" else mem
        return """
$myAiRules

=== MEMÓRIA / ENSINAMENTOS DO USUÁRIO ===
$memBlock
=== FIM DA MEMÓRIA ===

Responda no idioma do usuário. Respeite as regras acima.
""".trim()
    }
}
