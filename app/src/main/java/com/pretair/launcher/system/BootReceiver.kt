package com.pretair.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.pretair.launcher.MainActivity
import com.pretair.launcher.data.LauncherRepository

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val appContext = context.applicationContext
        val settings = LauncherRepository(appContext).loadStateSync().settings
        if (!settings.autoLaunchOnBoot) return

        val pendingResult = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                val launchIntent = Intent(appContext, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                appContext.startActivity(launchIntent)
            } finally {
                pendingResult.finish()
            }
        }, BOOT_LAUNCH_DELAY_MS)
    }

    companion object {
        private const val BOOT_LAUNCH_DELAY_MS = 7_000L
    }
}
