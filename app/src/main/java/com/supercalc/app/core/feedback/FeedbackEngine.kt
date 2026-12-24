package com.supercalc.app.core.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.supercalc.app.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Haptics and short interface sounds. Sounds are bundled audio clips played through
 * SoundPool, so they follow the system sound volume and silent mode.
 */
class FeedbackEngine(context: Context) {
    private val appContext = context.applicationContext

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val ready: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    private var pool: SoundPool? = try {
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    } catch (_: Throwable) {
        null
    }

    private val tapId: Int
    private val uiId: Int
    private val equalsId: Int
    private val errorId: Int

    init {
        pool?.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) ready.add(id)
        }
        tapId = load(R.raw.sfx_tap)
        uiId = load(R.raw.sfx_ui)
        equalsId = load(R.raw.sfx_equals)
        errorId = load(R.raw.sfx_error)
    }

    private fun load(resId: Int): Int = try {
        pool?.load(appContext, resId, 1) ?: 0
    } catch (_: Throwable) {
        0
    }

    fun keyTap(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrateMs(10L, 65)
        if (sound) play(tapId, 0.9f)
    }

    fun equalsTap(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrateMs(18L, 140)
        if (sound) play(equalsId, 1f)
    }

    fun error(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrateMs(45L, 200)
        if (sound) play(errorId, 1f)
    }

    fun uiTap(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrateMs(8L, 45)
        if (sound) play(uiId, 0.8f)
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

    private fun play(id: Int, volume: Float) {
        if (id == 0 || id !in ready) return
        try {
            pool?.play(id, volume, volume, 1, 0, 1f)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            pool?.release()
        } catch (_: Throwable) {
        }
        pool = null
    }
}

/** Lets shared controls trigger feedback without knowing about the view model. */
class UiFeedback(val tap: () -> Unit)

val LocalUiFeedback = staticCompositionLocalOf { UiFeedback(tap = {}) }
