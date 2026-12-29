package com.pretair.launcher.system

import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Plays a gentle 3-chime alarm tone when the VR session timer fires.
 * Uses STREAM_ALARM via ToneGenerator so it is audible even while inside a VR game
 * with zero extra audio assets.
 */
object SessionAlarmPlayer {
    suspend fun playChime() = withContext(Dispatchers.IO) {
        var tg: ToneGenerator? = null
        try {
            tg = ToneGenerator(AudioManager.STREAM_ALARM, 75)
            repeat(3) { idx ->
                tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 260)
                if (idx < 2) delay(360L)
            }
            delay(320L)
        } catch (_: Throwable) {
            // Audio device unavailable or muted
        } finally {
            runCatching { tg?.release() }
        }
    }
}
