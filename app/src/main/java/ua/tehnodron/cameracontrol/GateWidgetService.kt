package ua.tehnodron.cameracontrol

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/**
 * Сервіс для наповнення ListView у віджеті кнопками воріт.
 */
class GateWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return GateWidgetFactory(applicationContext)
    }
}

/**
 * Фабрика RemoteViews кнопок у віджеті. Читає кеш кнопок.
 */
class GateWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var buttons: List<GateButton> = emptyList()

    override fun onCreate() = loadButtons()

    override fun onDataSetChanged() = loadButtons()

    private fun loadButtons() {
        buttons = PrefsManager(context).loadButtons()
    }

    override fun getCount(): Int = buttons.size

    override fun getViewAt(position: Int): RemoteViews {
        val button = buttons[position]
        val views = RemoteViews(context.packageName, R.layout.widget_gate_item)

        views.setTextViewText(R.id.tvButtonName, "${button.icon} ${button.name}")

        val fillIntent = Intent().apply {
            putExtra(ConfirmActionActivity.EXTRA_ACTION_ID, button.id)
            putExtra(ConfirmActionActivity.EXTRA_ACTION_NAME, "${button.icon} ${button.name}")
        }
        views.setOnClickFillInIntent(R.id.widgetItemRoot, fillIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
    override fun onDestroy() {}
}
