package com.vanzetta.gipbridge

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Parcel
import android.util.Log
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

/**
 * Keeps the USB permission box from coming back for a controller the user already approved.
 * The first time, Android's own box is shown as usual. Once this app has had access to a
 * controller model, it can restore that access through Shizuku (after a reboot, for example).
 * Without Shizuku nothing changes: the normal box is shown.
 */
object UsbAccess {
    private const val TAG = "UsbAccess"
    private const val PREFS = "usb_approved"

    private fun key(device: UsbDevice) = "${device.vendorId}:${device.productId}"

    fun remember(context: Context, device: UsbDevice) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(key(device), true).apply()
    }

    fun approved(context: Context, device: UsbDevice): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key(device), false)

    /** True if access was restored silently. */
    fun restore(context: Context, usbManager: UsbManager, device: UsbDevice): Boolean {
        if (!approved(context, device) || android.os.Build.VERSION.SDK_INT != 30) return false
        return runCatching {
            if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return false
            // IUsbManager.grantDevicePermission(device, myUid) on Android 11; transaction 20 on the Shield.
            val code = runCatching {
                Class.forName("android.hardware.usb.IUsbManager\$Stub")
                    .getDeclaredField("TRANSACTION_grantDevicePermission").also { it.isAccessible = true }.getInt(null)
            }.getOrDefault(20)
            val usb = ShizukuBinderWrapper(SystemServiceHelper.getSystemService("usb") ?: return false)
            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            try {
                data.writeInterfaceToken("android.hardware.usb.IUsbManager")
                data.writeInt(1)
                device.writeToParcel(data, 0)
                data.writeInt(android.os.Process.myUid())
                usb.transact(code, data, reply, 0)
                reply.readException()
            } finally {
                data.recycle()
                reply.recycle()
            }
            usbManager.hasPermission(device)
        }.onFailure { Log.w(TAG, "silent USB grant failed: ${it.message}") }.getOrDefault(false)
    }
}
