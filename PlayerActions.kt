package com.thorplayer.app

import android.app.Activity
import android.content.Intent
import android.view.KeyEvent
import android.widget.Toast
import androidx.media3.common.Player

/** Acciones del reproductor compartidas por los botones en pantalla y los botones físicos. */
object PlayerActions {

    enum class Mode { OFF, ONE, SHUFFLE }

    fun mode(p: Player): Mode = when {
        p.shuffleModeEnabled -> Mode.SHUFFLE
        p.repeatMode == Player.REPEAT_MODE_ONE -> Mode.ONE
        else -> Mode.OFF
    }

    /** Normal → repetir 1 → aleatorio → normal. */
    fun cycleMode(p: Player) {
        when (mode(p)) {
            Mode.OFF -> {
                p.shuffleModeEnabled = false
                p.repeatMode = Player.REPEAT_MODE_ONE
            }
            Mode.ONE -> {
                p.shuffleModeEnabled = true
                p.repeatMode = Player.REPEAT_MODE_ALL
            }
            Mode.SHUFFLE -> {
                p.shuffleModeEnabled = false
                p.repeatMode = Player.REPEAT_MODE_OFF
            }
        }
    }

    fun togglePlay(act: Activity, p: Player?) {
        if (p == null) return
        if (p.mediaItemCount == 0) {
            act.startActivity(Intent(act, LibraryActivity::class.java))
        } else if (p.isPlaying) {
            p.pause()
        } else {
            p.play()
        }
    }

    fun downloadCurrent(act: Activity, p: Player?) {
        val item = p?.currentMediaItem ?: return
        val url = item.mediaId
        val title = item.mediaMetadata.title?.toString() ?: "cancion"
        val lrc = item.mediaMetadata.extras?.getString("lrc")

        when {
            url.contains("soundcloud.com") -> {
                Toast.makeText(act, "Buscando descarga…", Toast.LENGTH_SHORT).show()
                Thread {
                    val link = try {
                        SoundCloud.downloadUrl(act, url)
                    } catch (e: Exception) {
                        null
                    }
                    act.runOnUiThread {
                        if (link == null) {
                            Toast.makeText(
                                act, "El artista no permite descargar esta canción", Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Downloader.download(act, link, null, Downloader.cleanName("$title.mp3"))
                        }
                    }
                }.start()
            }
            url.startsWith("http") -> Downloader.download(act, url, lrc)
            else -> Toast.makeText(act, "Esta canción ya está en tu dispositivo", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Atajos: L1 anterior · R1 siguiente · A pausa · X descargar · L2/R2 ∓10 s · Y repetir/aleatorio.
     * La cruceta izquierda/derecha también retrocede/adelanta 10 s mientras suena algo.
     */
    fun handleKey(act: Activity, p: Player?, code: Int): Boolean {
        if (p == null) return false
        return when (code) {
            KeyEvent.KEYCODE_BUTTON_L1 -> { p.seekToPrevious(); true }
            KeyEvent.KEYCODE_BUTTON_R1 -> { p.seekToNext(); true }
            KeyEvent.KEYCODE_BUTTON_A -> { togglePlay(act, p); true }
            KeyEvent.KEYCODE_BUTTON_X -> { downloadCurrent(act, p); true }
            KeyEvent.KEYCODE_BUTTON_Y -> { cycleMode(p); true }
            KeyEvent.KEYCODE_BUTTON_L2 -> { p.seekBack(); true }
            KeyEvent.KEYCODE_BUTTON_R2 -> { p.seekForward(); true }
            KeyEvent.KEYCODE_DPAD_LEFT -> if (p.mediaItemCount > 0) { p.seekBack(); true } else false
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (p.mediaItemCount > 0) { p.seekForward(); true } else false
            else -> false
        }
    }
}
