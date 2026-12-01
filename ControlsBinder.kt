package com.thorplayer.app

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import androidx.media3.common.Player

/**
 * Conecta la vista de controles (view_controls.xml) con el reproductor.
 * Se usa en la pantalla inferior y, si solo hay una pantalla, integrada en la principal.
 */
class ControlsBinder(private val act: Activity, root: View) {

    private val btnPlaylists: ImageButton = root.findViewById(R.id.btnPlaylists)
    private val cloud: TextView = root.findViewById(R.id.cloudLabel)
    private val btnSettings: ImageButton = root.findViewById(R.id.btnSettings)
    private val btnDownload: ImageButton = root.findViewById(R.id.btnDownload)
    private val title: TextView = root.findViewById(R.id.songTitle)
    private val artist: TextView = root.findViewById(R.id.songArtist)
    private val seek: SeekBar = root.findViewById(R.id.seek)
    private val elapsed: TextView = root.findViewById(R.id.elapsed)
    private val remaining: TextView = root.findViewById(R.id.remaining)
    private val btnMode: ImageButton = root.findViewById(R.id.btnMode)
    private val back10: ImageButton = root.findViewById(R.id.btnBack10)
    private val prev: ImageButton = root.findViewById(R.id.btnPrev)
    private val play: ImageButton = root.findViewById(R.id.btnPlay)
    private val next: ImageButton = root.findViewById(R.id.btnNext)
    private val fwd10: ImageButton = root.findViewById(R.id.btnFwd10)

    var player: Player? = null
        private set
    private var dragging = false
    private val handler = Handler(Looper.getMainLooper())

    private val tick = object : Runnable {
        override fun run() {
            refreshProgress()
            handler.postDelayed(this, 250)
        }
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refreshState()
        }
    }

    init {
        btnPlaylists.setOnClickListener { act.startActivity(Intent(act, PlaylistsActivity::class.java)) }
        cloud.setOnClickListener { act.startActivity(Intent(act, LibraryActivity::class.java)) }
        btnSettings.setOnClickListener { act.startActivity(Intent(act, SettingsActivity::class.java)) }
        btnDownload.setOnClickListener { PlayerActions.downloadCurrent(act, player) }
        btnMode.setOnClickListener { player?.let { PlayerActions.cycleMode(it) } }
        back10.setOnClickListener { player?.seekBack() }
        fwd10.setOnClickListener { player?.seekForward() }
        prev.setOnClickListener { player?.seekToPrevious() }
        next.setOnClickListener { player?.seekToNext() }
        play.setOnClickListener { PlayerActions.togglePlay(act, player) }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) elapsed.text = fmt(progress.toLong())
            }

            override fun onStartTrackingTouch(bar: SeekBar) {
                dragging = true
            }

            override fun onStopTrackingTouch(bar: SeekBar) {
                dragging = false
                player?.seekTo(bar.progress.toLong())
            }
        })
    }

    fun applyTheme() {
        val accent = Prefs.accent(act).color
        val bg = Prefs.bg(act)
        act.window.decorView.setBackgroundColor(bg.bg)
        val surface2 = ColorStateList.valueOf(bg.surface2)
        for (b in listOf(btnPlaylists, btnSettings, btnDownload, btnMode, back10, prev, next, fwd10)) {
            b.backgroundTintList = surface2
        }
        play.backgroundTintList = ColorStateList.valueOf(accent)
        seek.progressTintList = ColorStateList.valueOf(accent)
        seek.progressBackgroundTintList = surface2
        seek.thumbTintList = ColorStateList.valueOf(Color.parseColor("#F2F3F5"))
        val url = Prefs.url(act)
        cloud.text = if (url.isBlank()) "Biblioteca" else (Uri.parse(url).host ?: "Nube") + " · WebDAV"
        refreshState()
    }

    fun attach(p: Player) {
        player = p
        p.addListener(listener)
        refreshState()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    fun detach() {
        handler.removeCallbacks(tick)
        player?.removeListener(listener)
        player = null
    }

    fun handleKey(code: Int): Boolean = PlayerActions.handleKey(act, player, code)

    private fun refreshState() {
        val p = player
        val accent = Prefs.accent(act).color
        if (p == null) {
            btnMode.setImageResource(R.drawable.ic_repeat)
            btnMode.imageTintList = ColorStateList.valueOf(Color.parseColor("#A3A9B5"))
            return
        }
        val md = p.mediaMetadata
        title.text = md.title ?: p.currentMediaItem?.mediaMetadata?.title ?: "Nada en reproducción"
        artist.text = md.artist ?: ""
        play.setImageResource(if (p.isPlaying) R.drawable.ic_pause else R.drawable.ic_play)

        when (PlayerActions.mode(p)) {
            PlayerActions.Mode.OFF -> {
                btnMode.setImageResource(R.drawable.ic_repeat)
                btnMode.imageTintList = ColorStateList.valueOf(Color.parseColor("#A3A9B5"))
            }
            PlayerActions.Mode.ONE -> {
                btnMode.setImageResource(R.drawable.ic_repeat_one)
                btnMode.imageTintList = ColorStateList.valueOf(accent)
            }
            PlayerActions.Mode.SHUFFLE -> {
                btnMode.setImageResource(R.drawable.ic_shuffle)
                btnMode.imageTintList = ColorStateList.valueOf(accent)
            }
        }
    }

    private fun refreshProgress() {
        val p = player ?: return
        if (dragging) return
        val pos = p.currentPosition.coerceAtLeast(0)
        val dur = p.duration
        if (dur > 0) {
            seek.max = dur.toInt()
            seek.progress = pos.toInt().coerceAtMost(seek.max)
            remaining.text = "-" + fmt((dur - pos).coerceAtLeast(0))
        } else {
            seek.max = 1
            seek.progress = 0
            remaining.text = "--:--"
        }
        elapsed.text = fmt(pos)
    }

    private fun fmt(ms: Long): String {
        val total = ms / 1000
        return String.format("%02d:%02d", total / 60, total % 60)
    }
}
