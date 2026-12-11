package com.example.amlichwidget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MidnightUpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        LunarWidgetProvider.updateAllWidgets(context)
        LunarWidgetProvider.scheduleMidnightUpdate(context)
    }

    companion object {
        const val ACTION_MIDNIGHT_UPDATE = "com.example.amlichwidget.ACTION_MIDNIGHT_UPDATE"
    }
}
