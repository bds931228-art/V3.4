package com.chery.eq7cockpit.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chery.eq7cockpit.MainActivity

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val prefs = context.getSharedPreferences("chery_eq7_prefs", Context.MODE_PRIVATE)
            val autoLaunchEnabled = prefs.getBoolean("auto_launch_enabled", true)
            if (autoLaunchEnabled) {
                try {
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    context.startActivity(launchIntent)
                } catch (_: Throwable) {
                }
            }
        }
    }
}
