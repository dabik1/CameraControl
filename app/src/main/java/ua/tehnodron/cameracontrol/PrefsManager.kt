package ua.tehnodron.cameracontrol

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

/**
 * Менеджер налаштувань.
 * Зберігає URL, логін, пароль (зашифровано), кеш кнопок.
 */
class PrefsManager(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val prefs: SharedPreferences =
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    // ===== URL сервера =====
    var serverUrl: String
        get() = prefs.getString(KEY_SERVER_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SERVER_URL, value.trimEnd('/')).apply()

    // ===== Логін =====
    var login: String
        get() = securePrefs.getString(KEY_LOGIN, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_LOGIN, value).apply()

    // ===== Пароль =====
    var password: String
        get() = securePrefs.getString(KEY_PASSWORD, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_PASSWORD, value).apply()

    // ===== Сесійна cookie =====
    var sessionCookie: String
        get() = prefs.getString(KEY_SESSION_COOKIE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SESSION_COOKIE, value).apply()

    // ===== Перевірка налаштувань =====
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && login.isNotBlank() && password.isNotBlank()

    // ===== Кеш кнопок для віджету =====
    fun saveButtons(buttons: List<GateButton>) {
        val jsonArray = JSONArray()
        buttons.forEach { btn ->
            jsonArray.put(JSONObject().apply {
                put("id", btn.id)
                put("name", btn.name)
                put("icon", btn.icon)
            })
        }
        prefs.edit().putString(KEY_BUTTONS_CACHE, jsonArray.toString()).apply()
    }

    fun loadButtons(): List<GateButton> {
        val json = prefs.getString(KEY_BUTTONS_CACHE, null) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                GateButton(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    icon = obj.optString("icon", "🚪")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_LOGIN = "login"
        private const val KEY_PASSWORD = "password"
        private const val KEY_SESSION_COOKIE = "session_cookie"
        private const val KEY_BUTTONS_CACHE = "buttons_cache"
    }
}

data class GateButton(
    val id: String,
    val name: String,
    val icon: String = "🚪"
)
