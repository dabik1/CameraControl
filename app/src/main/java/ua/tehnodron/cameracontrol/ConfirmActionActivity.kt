package ua.tehnodron.cameracontrol

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.concurrent.thread

/**
 * Прозорий діалог підтвердження дії з віджету.
 * Потрібно утримувати кнопку 1.5 сек — тоді відправляється команда.
 */
class ConfirmActionActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvHint: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnHold: View

    private var actionId: String = ""
    private var actionName: String = ""
    private var isHolding = false
    private var executed = false
    private var holdStartTime = 0L
    private val holdDuration = 1500L
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_confirm)

        actionId = intent.getStringExtra(EXTRA_ACTION_ID) ?: ""
        actionName = intent.getStringExtra(EXTRA_ACTION_NAME) ?: "Ворота"

        if (actionId.isBlank()) {
            finish()
            return
        }

        tvTitle = findViewById(R.id.tvConfirmTitle)
        tvHint = findViewById(R.id.tvConfirmHint)
        progressBar = findViewById(R.id.holdProgress)
        btnHold = findViewById(R.id.btnHold)

        tvTitle.text = actionName
        tvHint.text = "Утримуйте кнопку для активації"
        progressBar.max = holdDuration.toInt()
        progressBar.progress = 0

        setupHoldButton()

        findViewById<View>(R.id.rootConfirm).setOnClickListener { finish() }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupHoldButton() {
        btnHold.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (executed) return@setOnTouchListener true
                    isHolding = true
                    holdStartTime = System.currentTimeMillis()
                    tvHint.text = "Утримуйте..."
                    btnHold.isPressed = true
                    startProgressUpdate()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isHolding = false
                    btnHold.isPressed = false
                    if (!executed) {
                        handler.removeCallbacksAndMessages(null)
                        progressBar.progress = 0
                        tvHint.text = "Утримуйте довше!"
                        handler.postDelayed({
                            if (!executed) tvHint.text = "Утримуйте кнопку для активації"
                        }, 1000)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun startProgressUpdate() {
        handler.post(object : Runnable {
            override fun run() {
                if (!isHolding || executed) return
                val elapsed = System.currentTimeMillis() - holdStartTime
                progressBar.progress = elapsed.toInt().coerceAtMost(holdDuration.toInt())

                if (elapsed >= holdDuration) {
                    isHolding = false
                    executeAction()
                } else {
                    handler.postDelayed(this, 50)
                }
            }
        })
    }

    private fun executeAction() {
        if (executed) return
        executed = true
        tvHint.text = "⏳ Виконання..."
        btnHold.isEnabled = false

        thread {
            val api = ApiClient(this@ConfirmActionActivity)
            val result = api.sendGateCommand(actionId)

            runOnUiThread {
                val message = result ?: "Помилка з'єднання"
                Toast.makeText(this, "$actionName: $message", Toast.LENGTH_LONG).show()
                GateWidgetProvider.updateAllWidgets(this)
                handler.postDelayed({ finish() }, 500)
            }
        }
    }

    companion object {
        const val EXTRA_ACTION_ID = "action_id"
        const val EXTRA_ACTION_NAME = "action_name"
    }
}
