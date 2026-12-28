package com.flashbulb.liquidglass.engine

import android.media.AudioManager
import android.media.ToneGenerator

class SoundFeedback {
    private var toneGenerator: ToneGenerator? = null

    private fun generator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 55)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun playCountdownTick(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            generator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
        }
    }

    fun playShutter(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            generator()?.startTone(ToneGenerator.TONE_PROP_ACK, 95)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
