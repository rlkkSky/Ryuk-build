package com.ryuk.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private val messages = mutableListOf<Msg>()
    private lateinit var adapter: ChatAdapter
    private lateinit var list: RecyclerView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var subtitle: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        list = findViewById(R.id.chatList)
        input = findViewById(R.id.inputText)
        status = findViewById(R.id.statusText)
        subtitle = findViewById(R.id.subtitleText)
        val btnSend = findViewById<ImageButton>(R.id.btnSend)
        val btnSettings = findViewById<Button>(R.id.btnSettings)

        adapter = ChatAdapter(messages, parseColor(prefs.fontColor, Color.WHITE), prefs.fontSize)
        list.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        list.adapter = adapter

        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        btnSend.setOnClickListener { send() }

        if (messages.isEmpty()) {
            messages.add(Msg("assistant", welcomeText()))
            adapter.notifyItemInserted(0)
        }
        applyPrefs()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) applyPrefs()
    }

    private fun applyPrefs() {
        subtitle.text = when (prefs.mode) {
            "SERVER" -> "Modo: Servidor OpenCode"
            "API" -> "Modo: API direta"
            else -> "Modo: Minha IA (${prefs.myAiName})"
        }
        val color = parseColor(prefs.fontColor, Color.WHITE)
        adapter.updateStyle(color, prefs.fontSize)
        val accent = parseColor(prefs.accentColor, Color.parseColor("#D43C5A"))
        findViewById<Button>(R.id.btnSettings).backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
        findViewById<ImageButton>(R.id.btnSend).backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
        status.setTextColor(parseColor(prefs.fontColor, Color.LTGRAY))
    }

    private fun welcomeText(): String {
        return "Olá. Eu sou o Ryuk (v1).\n\n" +
            "• Modo atual: ${modeLabel()}\n" +
            "• Em 'Minha IA' eu começo iniciante e aprendo com as regras que você colocar nas Configurações (ou mande 'aprenda: ...').\n" +
            "• Você também pode usar API direta ou servidor OpenCode nas Configurações.\n\n" +
            "Me diz o que você quer que eu faça."
    }

    private fun modeLabel(): String = when (prefs.mode) {
        "SERVER" -> "Servidor OpenCode"
        "API" -> "API direta"
        else -> "Minha IA (${prefs.myAiName})"
    }

    private fun send() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.setText("")
        messages.add(Msg("user", text))
        adapter.notifyItemInserted(messages.size - 1)
        list.scrollToPosition(messages.size - 1)

        // local quick commands for My AI
        val lower = text.lowercase()
        if (prefs.mode == "MY_AI" && (lower.startsWith("aprenda:") || lower.startsWith("aprenda ") || lower.startsWith("regra:") || lower.startsWith("regra ") || lower == "memoria" || lower == "memória" || lower == "regras")) {
            // handled by ChatApi local mode but we still show as chat reply; go through API for consistency
        }

        setBusy(true, "Ryuk está pensando...")
        val history = messages.toList()
        ChatApi.send(prefs, history, text) { result ->
            setBusy(false, "")
            result.onSuccess { reply ->
                messages.add(Msg("assistant", reply))
                adapter.notifyItemInserted(messages.size - 1)
                list.scrollToPosition(messages.size - 1)
            }.onFailure { e ->
                messages.add(Msg("assistant", "Erro: ${e.message}"))
                adapter.notifyItemInserted(messages.size - 1)
                list.scrollToPosition(messages.size - 1)
            }
        }
    }

    private fun setBusy(busy: Boolean, msg: String) {
        status.visibility = if (busy) View.VISIBLE else View.GONE
        status.text = msg
        findViewById<ImageButton>(R.id.btnSend).isEnabled = !busy
    }

    private fun parseColor(v: String, fallback: Int): Int = try { Color.parseColor(v.trim()) } catch (_: Exception) { fallback }
}
