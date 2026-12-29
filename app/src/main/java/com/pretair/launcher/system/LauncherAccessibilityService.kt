package com.pretair.launcher.system

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.pretair.launcher.MainActivity
import com.pretair.launcher.data.LauncherRepository

class LauncherAccessibilityService : AccessibilityService() {

    private lateinit var repository: LauncherRepository
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var pendingWakeLaunch: Boolean = false

    private var wakeReceiverRegistered: Boolean = false
    private var lastHijackLaunchElapsedMs: Long = 0L

    private val wakeLaunchRunnable = Runnable {
        launchMainActivity()
    }

    private val wakeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == Intent.ACTION_SCREEN_ON || action == Intent.ACTION_USER_PRESENT) {
                pendingWakeLaunch = true
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        repository = LauncherRepository(applicationContext)
        registerWakeReceiver()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val settings = if (::repository.isInitialized) {
            repository.loadStateSync().settings
        } else {
            LauncherRepository(applicationContext).loadStateSync().settings
        }

        // Track real-time active VR game state (even when launched/closed from Quest library!)
        if (pkg == OCULUS_VRSHELL_PACKAGE) {
            currentForegroundVrPackage = null
        } else {
            val isVr = runCatching {
                val vrIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory("com.oculus.intent.category.VR")
                    setPackage(pkg)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(
                        vrIntent,
                        android.content.pm.PackageManager.ResolveInfoFlags.of(0L)
                    ).isNotEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(vrIntent, 0).isNotEmpty()
                }
            }.getOrDefault(false)
            if (isVr) {
                currentForegroundVrPackage = pkg
            }
        }

        // Wake launch: only once after SCREEN_ON / USER_PRESENT when Quest shell appears
        if (pendingWakeLaunch && pkg == OCULUS_VRSHELL_PACKAGE) {
            pendingWakeLaunch = false
            if (settings.autoLaunchOnWake) {
                mainHandler.removeCallbacks(wakeLaunchRunnable)
                mainHandler.postDelayed(wakeLaunchRunnable, WAKE_LAUNCH_DELAY_MS)
            }
            return
        }

        // Shortcut hijack: open Pretair Launcher immediately when trigger package appears
        val triggerPkg = settings.hijackTriggerPackage
        if (!triggerPkg.isNullOrBlank() && pkg == triggerPkg) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastHijackLaunchElapsedMs >= HIJACK_COOLDOWN_MS) {
                lastHijackLaunchElapsedMs = now
                launchMainActivity()
            }
        }
    }

    override fun onInterrupt() {
        mainHandler.removeCallbacks(wakeLaunchRunnable)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        mainHandler.removeCallbacks(wakeLaunchRunnable)
        unregisterWakeReceiver()
        super.onDestroy()
    }

    private fun launchMainActivity() {
        runCatching {
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
        }
    }

    private fun registerWakeReceiver() {
        if (wakeReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(wakeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(wakeReceiver, filter)
        }
        wakeReceiverRegistered = true
    }

    private fun unregisterWakeReceiver() {
        if (!wakeReceiverRegistered) return
        runCatching { unregisterReceiver(wakeReceiver) }
        wakeReceiverRegistered = false
    }

    companion object {
        @Volatile
        var instance: LauncherAccessibilityService? = null
            private set

        @Volatile
        var currentForegroundVrPackage: String? = null
            internal set

        private const val OCULUS_VRSHELL_PACKAGE = "com.oculus.vrshell"
        private const val WAKE_LAUNCH_DELAY_MS = 1_500L
        private const val HIJACK_COOLDOWN_MS = 1_200L
    }
}
