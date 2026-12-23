package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class FasynqQuickWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_fasynq_quick_bar)
            views.setOnClickPendingIntent(
                R.id.widget_btn_search,
                buildDeepLinkPendingIntent(context, 1001, "fasynq://home"),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_bg_remover,
                buildDeepLinkPendingIntent(context, 1002, "fasynq://image/bg-remover"),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_pdf_merge,
                buildDeepLinkPendingIntent(context, 1003, "fasynq://pdf/merge"),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_ocr,
                buildDeepLinkPendingIntent(context, 1004, "fasynq://pdf/ocr"),
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val mgr = AppWidgetManager.getInstance(context)
            if (!mgr.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, FasynqQuickWidgetProvider::class.java)
            return runCatching { mgr.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }

        private fun buildDeepLinkPendingIntent(
            context: Context,
            requestCode: Int,
            uriString: String,
        ): PendingIntent {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString), context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
