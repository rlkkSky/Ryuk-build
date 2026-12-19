package com.ryuk.app

import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)

        val modeMyAi = findViewById<RadioButton>(R.id.modeMyAi)
        val modeApi = findViewById<RadioButton>(R.id.modeApi)
        val modeServer = findViewById<RadioButton>(R.id.modeServer)
        val etServerUrl = findViewById<EditText>(R.id.etServerUrl)
        val etApiBase = findViewById<EditText>(R.id.etApiBase)
        val etApiKey = findViewById<EditText>(R.id.etApiKey)
        val etApiModel = findViewById<EditText>(R.id.etApiModel)
        val etAiName = findViewById<EditText>(R.id.etAiName)
        val etRules = findViewById<EditText>(R.id.etRules)
        val etTeach = findViewById<EditText>(R.id.etTeach)
        val tvMemory = findViewById<TextView>(R.id.tvMemory)
        val etFontColor = findViewById<EditText>(R.id.etFontColor)
        val etAccentColor = findViewById<EditText>(R.id.etAccentColor)
        val etFontSize = findViewById<EditText>(R.id.etFontSize)
        val cbCloud = findViewById<CheckBox>(R.id.cbCloud)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etCloudEndpoint = findViewById<EditText>(R.id.etCloudEndpoint)
        val etCloudToken = findViewById<EditText>(R.id.etCloudToken)

        fun refreshMemory() {
            val mem = prefs.memory.trim()
            tvMemory.text = if (mem.isEmpty()) "Memória: (vazia)" else "Memória:\n$mem"
        }

        when (prefs.mode) {
            "SERVER" -> modeServer.isChecked = true
            "API" -> modeApi.isChecked = true
            else -> modeMyAi.isChecked = true
        }
        etServerUrl.setText(prefs.serverUrl)
        etApiBase.setText(prefs.apiBaseUrl)
        etApiKey.setText(prefs.apiKey)
        etApiModel.setText(prefs.apiModel)
        etAiName.setText(prefs.myAiName)
        etRules.setText(prefs.myAiRules)
        etFontColor.setText(prefs.fontColor)
        etAccentColor.setText(prefs.accentColor)
        etFontSize.setText(prefs.fontSize.toString())
        cbCloud.isChecked = prefs.cloudEnabled
        etEmail.setText(prefs.userEmail)
        etCloudEndpoint.setText(prefs.cloudEndpoint)
        etCloudToken.setText(prefs.cloudToken)
        refreshMemory()

        findViewById<Button>(R.id.btnTeach).setOnClickListener {
            val note = etTeach.text.toString().trim()
            if (note.isEmpty()) { Toast.makeText(this, "Escreva um ensinamento", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            prefs.appendMemory(note)
            etTeach.setText("")
            refreshMemory()
            Toast.makeText(this, "Ensinamento salvo na memória", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnClearMemory).setOnClickListener {
            prefs.memory = ""
            refreshMemory()
            Toast.makeText(this, "Memória limpa", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnSync).setOnClickListener {
            saveFromUi(modeMyAi, modeApi, modeServer, etServerUrl, etApiBase, etApiKey, etApiModel, etAiName, etRules, etFontColor, etAccentColor, etFontSize, cbCloud, etEmail, etCloudEndpoint, etCloudToken)
            Toast.makeText(this, "Sincronizando...", Toast.LENGTH_SHORT).show()
            ChatApi.syncToCloud(prefs) { r ->
                r.onSuccess { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
                    .onFailure { Toast.makeText(this, "Falha sync: ${it.message}", Toast.LENGTH_LONG).show() }
            }
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            saveFromUi(modeMyAi, modeApi, modeServer, etServerUrl, etApiBase, etApiKey, etApiModel, etAiName, etRules, etFontColor, etAccentColor, etFontSize, cbCloud, etEmail, etCloudEndpoint, etCloudToken)
            Toast.makeText(this, "Configurações salvas", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun saveFromUi(
        modeMyAi: RadioButton, modeApi: RadioButton, modeServer: RadioButton,
        etServerUrl: EditText, etApiBase: EditText, etApiKey: EditText, etApiModel: EditText,
        etAiName: EditText, etRules: EditText,
        etFontColor: EditText, etAccentColor: EditText, etFontSize: EditText,
        cbCloud: CheckBox, etEmail: EditText, etCloudEndpoint: EditText, etCloudToken: EditText
    ) {
        prefs.mode = when {
            modeServer.isChecked -> "SERVER"
            modeApi.isChecked -> "API"
            else -> "MY_AI"
        }
        prefs.serverUrl = etServerUrl.text.toString().trim()
        prefs.apiBaseUrl = etApiBase.text.toString().trim()
        prefs.apiKey = etApiKey.text.toString().trim()
        prefs.apiModel = etApiModel.text.toString().trim()
        prefs.myAiName = etAiName.text.toString().trim().ifBlank { "Ryuk AI" }
        prefs.myAiRules = etRules.text.toString().trim().ifBlank { prefs.myAiRules }
        val fc = etFontColor.text.toString().trim().ifBlank { "#F2F2F2" }
        val ac = etAccentColor.text.toString().trim().ifBlank { "#D43C5A" }
        prefs.fontColor = normalizeColor(fc, "#F2F2F2")
        prefs.accentColor = normalizeColor(ac, "#D43C5A")
        prefs.fontSize = etFontSize.text.toString().trim().toFloatOrNull()?.coerceIn(12f, 28f) ?: 16f
        prefs.cloudEnabled = cbCloud.isChecked
        prefs.userEmail = etEmail.text.toString().trim()
        prefs.cloudEndpoint = etCloudEndpoint.text.toString().trim()
        prefs.cloudToken = etCloudToken.text.toString().trim()
    }

    private fun normalizeColor(v: String, fallback: String): String {
        val s = if (v.startsWith("#")) v else "#$v"
        return try { Color.parseColor(s); s } catch (_: Exception) { fallback }
    }
}
