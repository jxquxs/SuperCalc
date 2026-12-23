package com.supercalc.app.core.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class FeedbackEngine(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_SYSTEM, 28)
    } catch (_: Throwable) {
        null
    }

    fun keyTap(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrateMs(10L, 65)
        if (sound) playTone(ToneGenerator.TONE_PROP_BEEP, 22)
    }

    fun equalsTap(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrateMs(18L, 140)
        if (sound) playTone(ToneGenerator.TONE_PROP_ACK, 38)
    }

    fun error(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrateMs(45L, 200)
        if (sound) playTone(ToneGenerator.TONE_SUP_ERROR, 70)
    }

    private fun vibrateMs(ms: Long, amp: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amp.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
        }
        toneGenerator = null
    }
}
