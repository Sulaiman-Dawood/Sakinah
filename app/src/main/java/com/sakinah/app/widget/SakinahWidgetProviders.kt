package com.sakinah.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseSakinahWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                SakinahWidgetUpdater.updateAllWidgetsSuspend(context.applicationContext)
            }
            pendingResult.finish()
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                SakinahWidgetUpdater.updateSingleWidget(context.applicationContext, appWidgetId)
            }
            pendingResult.finish()
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            SakinahWidgetUpdater.setPerWidgetStyleOverride(context, id, null)
        }
    }
}

class NextPrayerWidgetProvider : BaseSakinahWidgetProvider()

class PrayerScheduleWidgetProvider : BaseSakinahWidgetProvider()

class FullPrayerScheduleWidgetProvider : BaseSakinahWidgetProvider()

class DailyDuaWidgetProvider : BaseSakinahWidgetProvider()

class QuranProgressWidgetProvider : BaseSakinahWidgetProvider()

class TasbeehWidgetProvider : BaseSakinahWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SakinahWidgetUpdater.ACTION_TASBEEH_INCREMENT -> {
                SakinahWidgetUpdater.incrementTasbeeh(context)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { SakinahWidgetUpdater.updateAllWidgetsSuspend(context.applicationContext) }
                    pendingResult.finish()
                }
                return
            }
            SakinahWidgetUpdater.ACTION_TASBEEH_RESET -> {
                SakinahWidgetUpdater.resetTasbeeh(context)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { SakinahWidgetUpdater.updateAllWidgetsSuspend(context.applicationContext) }
                    pendingResult.finish()
                }
                return
            }
        }
        super.onReceive(context, intent)
    }
}

/**
 * Triggered at exact prayer transitions and midnight so Next Prayer, Prayer Schedule,
 * Dynamic Sky gradient, and Daily Dua widgets stay accurate with zero background polling.
 */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { SakinahWidgetUpdater.updateAllWidgetsSuspend(context.applicationContext) }
            pendingResult.finish()
        }
    }
}
