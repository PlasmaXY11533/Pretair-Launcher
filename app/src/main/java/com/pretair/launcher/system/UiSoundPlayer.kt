package com.pretair.launcher.system

import android.content.Context
import android.media.AudioManager
import android.view.SoundEffectConstants

/**
 * Lightweight zero-asset UI sound player using Android system sound effects.
 */
object UiSoundPlayer {
    fun playClick(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audio?.playSoundEffect(SoundEffectConstants.CLICK, 0.35f)
        }
    }

    fun playNavigate(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audio?.playSoundEffect(SoundEffectConstants.NAVIGATION_RIGHT, 0.25f)
        }
    }
}
