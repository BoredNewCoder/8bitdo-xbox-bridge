package com.vanzetta.gipbridge

import android.app.Activity
import android.content.Intent
import android.hardware.usb.UsbManager
import android.os.Bundle
import androidx.core.content.ContextCompat

/** Android opens this when a matching controller is plugged in. It has no screen: it starts the service and closes. */
class UsbAttachActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            val service = Intent(this, GipBridgeService::class.java).apply {
                action = intent.action
                putExtras(intent)
            }
            ContextCompat.startForegroundService(this, service)
        }
        finish()
    }
}
