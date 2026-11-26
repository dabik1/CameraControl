package ua.tehnodron.cameracontrol

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import kotlin.concurrent.thread

/**
 * Провайдер віджету для робочого столу.
 * Показує динамічні кнопки воріт + кнопку відкриття додатку.
 */
class GateWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Оновити кнопки з сервера у фоні, потім перемалювати
        val appContext = context.applicationContext
        thread {
            val buttons = ApiClient(appContext).fetchButtons()
            if (buttons != null) {
                val mgr = AppWidgetManager.getInstance(appContext)
                for (id in appWidgetIds) {
                    mgr.notifyAppWidgetViewDataChanged(id, R.id.listButtons)
                }
            }
        }

        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_GATE_RESULT) {
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_GATE_RESULT = "ua.tehnodron.cameracontrol.ACTION_GATE_RESULT"

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_gate)

            // Кнопка відкриття додатку
            val launchIntent = Intent(context, MainActivity::class.java)
            val launchPending = PendingIntent.getActivity(
                context, 0, launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btnLaunchApp, launchPending)

            // ListView з кнопками
            val serviceIntent = Intent(context, GateWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.listButtons, serviceIntent)
            views.setEmptyView(R.id.listButtons, R.id.tvEmptyWidget)

            // Шаблон кліку по кнопках списку
            val clickIntent = Intent(context, ConfirmActionActivity::class.java)
            val clickPending = PendingIntent.getActivity(
                context, 1, clickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.listButtons, clickPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
            @Suppress("DEPRECATION")
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.listButtons)
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, GateWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(componentName)
            for (id in ids) {
                updateWidget(context, appWidgetManager, id)
            }
        }
    }
}
