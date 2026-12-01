package com.thorplayer.app

import android.content.Context
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer

/** Ecualizador de 5 bandas y refuerzo de volumen, aplicados a la sesión de audio del reproductor. */
object AudioFx {
    private var eq: Equalizer? = null
    private var loud: LoudnessEnhancer? = null
    private var appContext: Context? = null

    fun attach(ctx: Context, sessionId: Int) {
        appContext = ctx.applicationContext
        release()
        if (sessionId <= 0) return
        try {
            eq = Equalizer(0, sessionId).also { it.setEnabled(true) }
        } catch (_: Exception) {
        }
        try {
            loud = LoudnessEnhancer(sessionId)
        } catch (_: Exception) {
        }
        apply(ctx)
    }

    fun apply(ctx: Context) {
        val gains = Prefs.eq(ctx)
        eq?.let { e ->
            try {
                val bands = e.numberOfBands.toInt()
                val range = e.bandLevelRange
                val lo = range[0].toInt()
                val hi = range[1].toInt()
                for (b in 0 until bands) {
                    val gi = if (bands <= 1) 0 else b * (gains.size - 1) / (bands - 1)
                    val level = (gains[gi] * 100).coerceIn(lo, hi)
                    e.setBandLevel(b.toShort(), level.toShort())
                }
            } catch (_: Exception) {
            }
        }
        loud?.let { l ->
            try {
                val on = Prefs.boost(ctx)
                l.setTargetGain(if (on) 600 else 0)
                l.setEnabled(on)
            } catch (_: Exception) {
            }
        }
    }

    private fun release() {
        try {
            eq?.release()
        } catch (_: Exception) {
        }
        try {
            loud?.release()
        } catch (_: Exception) {
        }
        eq = null
        loud = null
    }
}
