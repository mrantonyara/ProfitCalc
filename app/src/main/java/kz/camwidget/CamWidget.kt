package kz.camwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CamWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(context))
    }

    companion object {
        fun refreshAll(context: Context) {
            AppWidgetManager.getInstance(context)
                .updateAppWidget(ComponentName(context, CamWidget::class.java), views(context))
        }

        private fun views(context: Context): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.cam_widget)
            val bmp = Store.frame(context)
            if (bmp != null) {
                val taken = Date(Store.frameFile(context).lastModified())
                v.setImageViewBitmap(R.id.frame, bmp)
                v.setTextViewText(
                    R.id.time,
                    SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(taken)
                )
            }
            v.setViewVisibility(R.id.hint, if (bmp == null) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.time, if (bmp == null) View.GONE else View.VISIBLE)

            val open = Intent(context, PlayerActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            // MUTABLE нужен, чтобы лаунчер смог передать координаты виджета (sourceBounds)
            val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            v.setOnClickPendingIntent(
                android.R.id.background,
                PendingIntent.getActivity(
                    context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or mutable
                )
            )
            return v
        }
    }
}
