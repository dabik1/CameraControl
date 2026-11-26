package ua.tehnodron.cameracontrol

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import kotlin.concurrent.thread

/**
 * Екран налаштувань — URL сервера, логін, пароль.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var etUrl: TextInputEditText
    private lateinit var etLogin: TextInputEditText
    private lateinit var etPassword: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings_title)

        prefs = PrefsManager(this)

        etUrl = findViewById(R.id.etServerUrl)
        etLogin = findViewById(R.id.etLogin)
        etPassword = findViewById(R.id.etPassword)

        etUrl.setText(prefs.serverUrl)
        etLogin.setText(prefs.login)
        etPassword.setText(prefs.password)

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.btnTestConnection).setOnClickListener { testConnection() }
        findViewById<Button>(R.id.btnRefreshButtons).setOnClickListener { refreshWidgetButtons() }
    }

    private fun normalizeUrl(url: String): String =
        if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url

    private fun saveSettings() {
        val url = etUrl.text.toString().trim()
        val login = etLogin.text.toString().trim()
        val password = etPassword.text.toString()

        if (url.isBlank()) {
            etUrl.error = "Введіть адресу сервера"
            return
        }
        if (login.isBlank()) {
            etLogin.error = "Введіть логін"
            return
        }
        if (password.isBlank()) {
            etPassword.error = "Введіть пароль"
            return
        }

        prefs.serverUrl = normalizeUrl(url)
        prefs.login = login
        prefs.password = password

        Toast.makeText(this, "✅ Налаштування збережено", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun testConnection() {
        val url = etUrl.text.toString().trim()
        if (url.isBlank()) {
            etUrl.error = "Введіть адресу сервера"
            return
        }

        prefs.serverUrl = normalizeUrl(url)
        prefs.login = etLogin.text.toString().trim()
        prefs.password = etPassword.text.toString()

        Toast.makeText(this, "⏳ Перевірка з'єднання...", Toast.LENGTH_SHORT).show()

        thread {
            val api = ApiClient(this@SettingsActivity)
            val connected = api.checkConnection()
            val loggedIn = if (connected) api.login() else false

            runOnUiThread {
                val msg = when {
                    !connected -> "❌ Сервер недоступний"
                    !loggedIn -> "⚠️ Сервер доступний, але логін невдалий"
                    else -> "✅ Підключення успішне!"
                }
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun refreshWidgetButtons() {
        if (!prefs.isConfigured) {
            Toast.makeText(this, "Спочатку збережіть налаштування", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "⏳ Завантаження кнопок...", Toast.LENGTH_SHORT).show()

        thread {
            val api = ApiClient(this@SettingsActivity)
            val buttons = api.fetchButtons()

            runOnUiThread {
                if (!buttons.isNullOrEmpty()) {
                    Toast.makeText(
                        this,
                        "✅ Завантажено ${buttons.size} кнопок:\n${buttons.joinToString { it.name }}",
                        Toast.LENGTH_LONG
                    ).show()
                    GateWidgetProvider.updateAllWidgets(this)
                } else {
                    Toast.makeText(
                        this,
                        "❌ Не вдалось завантажити кнопки.\nПеревірте endpoint /api/buttons на сервері.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
