package com.narezany.prism

import android.media.AudioManager
import android.media.ToneGenerator

/** Soft, low-volume key click. Fails silently on devices without audio routing. */
class ClickSound {
    private var tone: ToneGenerator? = null
    private var failed = false

    private fun ensure(): ToneGenerator? {
        if (tone == null && !failed) {
            tone = try {
                ToneGenerator(AudioManager.STREAM_MUSIC, 22)
            } catch (_: Throwable) {
                failed = true
                null
            }
        }
        return tone
    }

    fun click() {
        try {
            ensure()?.startTone(ToneGenerator.TONE_PROP_BEEP, 14)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            tone?.release()
        } catch (_: Throwable) {
        }
        tone = null
    }
}
