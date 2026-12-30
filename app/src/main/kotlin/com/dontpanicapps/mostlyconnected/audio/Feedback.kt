package com.dontpanicapps.mostlyconnected.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.dontpanicapps.mostlyconnected.R

enum class Cue { TAP, LINK, UNLINK, BLOCKED, FAIL, WIN, STAR }

/** Suoni e vibrazione, disattivabili separatamente. */
interface Feedback {
    fun play(cue: Cue, sound: Boolean, haptics: Boolean)
}

object SilentFeedback : Feedback {
    override fun play(cue: Cue, sound: Boolean, haptics: Boolean) = Unit
}

class DeviceFeedback(context: Context) : Feedback {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val sounds = mapOf(
        Cue.TAP to R.raw.tap, Cue.LINK to R.raw.link, Cue.UNLINK to R.raw.unlink,
        Cue.FAIL to R.raw.fail, Cue.WIN to R.raw.win, Cue.STAR to R.raw.star,
    ).mapValues { pool.load(context, it.value, 1) }

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)

    override fun play(cue: Cue, sound: Boolean, haptics: Boolean) {
        if (sound) sounds[cue]?.let { pool.play(it, 0.7f, 0.7f, 1, 0, 1f) }
        if (haptics && vibrator?.hasVibrator() == true) pattern(cue)?.let { vibrator.vibrate(it) }
    }

    private fun pattern(cue: Cue): VibrationEffect? = when (cue) {
        Cue.TAP -> VibrationEffect.createOneShot(8, 60)
        Cue.LINK -> VibrationEffect.createOneShot(18, 140)
        Cue.UNLINK -> VibrationEffect.createWaveform(longArrayOf(0, 8, 24, 8), intArrayOf(0, 90, 0, 60), -1)
        Cue.BLOCKED -> VibrationEffect.createWaveform(longArrayOf(0, 20, 40, 20), intArrayOf(0, 120, 0, 120), -1)
        Cue.FAIL -> VibrationEffect.createOneShot(90, 120)
        Cue.WIN -> VibrationEffect.createWaveform(longArrayOf(0, 20, 60, 20, 60, 50), intArrayOf(0, 100, 0, 140, 0, 200), -1)
        Cue.STAR -> null
    }
}
