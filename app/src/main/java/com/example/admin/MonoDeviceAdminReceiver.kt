package com.example.admin

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import com.example.R

private const val TAG = "MonoDeviceAdmin"

class MonoDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.d(TAG, "Mono AI Chat Device Admin enabled.")
        Toast.makeText(
            context,
            context.getString(R.string.device_admin_enabled_toast),
            Toast.LENGTH_SHORT,
        ).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        Log.d(TAG, "Mono AI Chat Device Admin disable requested.")
        return context.getString(R.string.device_admin_disable_warning)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.d(TAG, "Mono AI Chat Device Admin disabled.")
        Toast.makeText(
            context,
            context.getString(R.string.device_admin_disabled_toast),
            Toast.LENGTH_SHORT,
        ).show()
    }

    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context, MonoDeviceAdminReceiver::class.java)
    }
}
