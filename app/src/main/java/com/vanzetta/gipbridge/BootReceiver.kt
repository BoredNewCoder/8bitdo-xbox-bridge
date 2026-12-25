package com.vanzetta.gipbridge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Starts the bridge after a reboot or an app update, so a controller that was already plugged in works without opening the app. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        ContextCompat.startForegroundService(context, Intent(context, GipBridgeService::class.java))
    }
}
