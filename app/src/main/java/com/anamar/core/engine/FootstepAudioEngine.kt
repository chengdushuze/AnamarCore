package com.anamar.core.engine

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.anamar.core.data.FootstepBoostLevel

object FootstepAudioEngine {
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    fun apply(level: FootstepBoostLevel) {
        release()
        if (level == FootstepBoostLevel.OFF) return

        // Global mix session 0 (supported on most Snapdragon/MediaTek/Exynos audio HALs)
        try {
            equalizer = Equalizer(0, 0).apply {
                enabled = true
                val bands = numberOfBands
                val maxLevel = bandLevelRange[1]
                for (b in 0 until bands) {
                    val centerHz = getCenterFreq(b.toShort()) / 1000 // mHz -> Hz
                    val boost = when {
                        centerHz in 1800..6500 -> (level.gainMb.coerceAtMost(maxLevel.toInt())).toShort()
                        centerHz < 250 -> (-300).toShort() // Slightly trim muddy sub-bass
                        else -> 0.toShort()
                    }
                    setBandLevel(b.toShort(), boost)
                }
            }
        } catch (_: Throwable) {
        }

        try {
            loudnessEnhancer = LoudnessEnhancer(0).apply {
                setTargetGain(level.gainMb / 2)
                enabled = true
            }
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            equalizer?.enabled = false
            equalizer?.release()
        } catch (_: Throwable) {
        }
        equalizer = null

        try {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        } catch (_: Throwable) {
        }
        loudnessEnhancer = null
    }
}
