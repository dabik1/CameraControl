package ua.tehnodron.cameracontrol

import android.content.Context
import android.util.Log
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * API клієнт для взаємодії з Camera Control System.
 * Підтримує self-signed SSL, автологін, управління воротами.
 */
class ApiClient(private val context: Context) {

    private val prefs = PrefsManager(context)
    private val cookieJar = SimpleCookieJar()

    // OkHttp клієнт з підтримкою self-signed сертифікатів
    private val client: OkHttpClient by lazy {
        createUnsafeClient()
    }

    /**
     * Створює OkHttp клієнт що приймає будь-які SSL сертифікати.
     * Потрібно для self-signed сертифікатів на NanoPi.
     */
    private fun createUnsafeClient(): OkHttpClient {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })

        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, trustAllCerts, SecureRandom())

        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .cookieJar(cookieJar)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Авторизація на сервері.
     * POST /login з username та password.
     */
    fun login(): Boolean {
        if (!prefs.isConfigured) return false

        val url = "${prefs.serverUrl}/login"
        val formBody = FormBody.Builder()
            .add("username", prefs.login)
            .add("password", prefs.password)
            .build()

        return try {
            val request = Request.Builder()
                .url(url)
                .post(formBody)
                .build()

            val response = client.newCall(request).execute()
            val success = response.isSuccessful || response.code in 300..399

            // Зберігаємо cookie сесії
            val cookies = cookieJar.getCookiesString(prefs.serverUrl.toHttpUrl())
            if (cookies.isNotBlank()) {
                prefs.sessionCookie = cookies
            }

            Log.d(TAG, "Login result: $success (code: ${response.code})")
            response.close()
            success
        } catch (e: Exception) {
            Log.e(TAG, "Login error: ${e.message}")
            false
        }
    }

    /**
     * Отримати список кнопок з сервера.
     * GET /api/buttons → JSON.
     */
    fun fetchButtons(): List<GateButton>? {
        if (!prefs.isConfigured) return null

        if (!login()) {
            Log.e(TAG, "Cannot login to fetch buttons")
            return null
        }

        val url = "${prefs.serverUrl}/api/buttons"
        return try {
            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                Log.e(TAG, "Fetch buttons failed: ${response.code}")
                response.close()
                return null
            }

            val body = response.body?.string() ?: return null
            response.close()

            val json = JSONObject(body)
            val buttonsArray = json.getJSONArray("buttons")
            val buttons = mutableListOf<GateButton>()

            for (i in 0 until buttonsArray.length()) {
                val obj = buttonsArray.getJSONObject(i)
                buttons.add(
                    GateButton(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        icon = obj.optString("icon", "🚪")
                    )
                )
            }

            prefs.saveButtons(buttons)
            Log.d(TAG, "Fetched ${buttons.size} buttons")
            buttons
        } catch (e: Exception) {
            Log.e(TAG, "Fetch buttons error: ${e.message}")
            null
        }
    }

    /**
     * Надіслати команду керування воротами.
     * GET /control?action={actionId}
     */
    fun sendGateCommand(actionId: String): String? {
        if (!prefs.isConfigured) return null

        if (!login()) {
            return "Помилка авторизації"
        }

        val url = "${prefs.serverUrl}/control?action=$actionId"
        return try {
            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string()
            val ok = response.isSuccessful
            val code = response.code
            response.close()

            if (ok && body != null) {
                try {
                    JSONObject(body).optString("message", "OK")
                } catch (e: Exception) {
                    "OK"
                }
            } else {
                "Помилка: $code"
            }
        } catch (e: IOException) {
            Log.e(TAG, "Gate command error: ${e.message}")
            "Помилка з'єднання: ${e.message}"
        }
    }

    /**
     * Перевірка доступності сервера.
     */
    fun checkConnection(): Boolean {
        if (!prefs.isConfigured) return false
        return try {
            val request = Request.Builder()
                .url("${prefs.serverUrl}/login")
                .head()
                .build()
            val response = client.newCall(request).execute()
            response.close()
            true
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        private const val TAG = "ApiClient"
    }
}

/**
 * Простий CookieJar для збереження сесійних cookie.
 */
class SimpleCookieJar : CookieJar {
    private val cookieStore = mutableMapOf<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookieStore[url.host] = cookies.toMutableList()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return cookieStore[url.host] ?: emptyList()
    }

    fun getCookiesString(url: HttpUrl): String {
        return loadForRequest(url).joinToString("; ") { "${it.name}=${it.value}" }
    }
}
