package com.thorplayer.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.media3.session.MediaController
import com.google.common.util.concurrent.ListenableFuture

/** Lista de playlists; al abrir una se ven sus canciones. */
class PlaylistsActivity : Activity() {

    private companion object {
        const val NEW = 0
        const val ADD_CURRENT = 1
        const val LIST = 2
        const val TRACK = 3
        const val PLAY_ALL = 4
    }

    private data class Row(val label: String, val kind: Int, val idx: Int = -1)

    private lateinit var header: TextView
    private lateinit var list: ListView
    private var rows: List<Row> = emptyList()
    private var openName: String? = null
    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = Prefs.bg(this)
        window.decorView.setBackgroundColor(bg.bg)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg.bg)
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        header = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(4), dp(4), dp(4), dp(10))
        }
        list = ListView(this).apply {
            divider = null
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(header)
        root.addView(list)
        setContentView(root)

        list.setOnItemClickListener { _, _, pos, _ -> onRowClick(rows[pos]) }
        list.setOnItemLongClickListener { _, _, pos, _ -> onRowLongClick(rows[pos]) }
        render()
    }

    override fun onStart() {
        super.onStart()
        future = PlayerConn.connect(this) {
            controller = it
            if (openName == null) render()
        }
    }

    override fun onStop() {
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        future = null
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (openName != null) {
            openName = null
            render()
        } else {
            super.onBackPressed()
        }
    }

    private fun render() {
        val lists = Playlists.all(this)
        val name = openName
        val built = ArrayList<Row>()

        if (name == null) {
            header.text = "Playlists"
            built.add(Row("Nueva playlist", NEW))
            if (controller?.currentMediaItem != null) built.add(Row("Agregar la canción actual…", ADD_CURRENT))
            lists.forEachIndexed { i, p -> built.add(Row("${p.name}  (${p.tracks.size})", LIST, i)) }
        } else {
            val pl = lists.firstOrNull { it.name == name }
            if (pl == null) {
                openName = null
                render()
                return
            }
            header.text = pl.name
            built.add(Row("Reproducir todo", PLAY_ALL))
            pl.tracks.forEachIndexed { i, t -> built.add(Row(t.title, TRACK, i)) }
        }

        rows = built
        list.adapter = object : ArrayAdapter<String>(
            this, android.R.layout.simple_list_item_1, built.map { it.label }
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                val accent = built[position].kind == NEW || built[position].kind == ADD_CURRENT ||
                    built[position].kind == PLAY_ALL
                v.setTextColor(if (accent) Prefs.accent(this@PlaylistsActivity).color else Color.parseColor("#F2F3F5"))
                v.textSize = 16f
                v.gravity = Gravity.CENTER_VERTICAL
                v.setPadding(dp(8), dp(12), dp(8), dp(12))
                return v
            }
        }
    }

    private fun onRowClick(r: Row) {
        when (r.kind) {
            NEW -> PlaylistUi.askName(this, "Nueva playlist") {
                Playlists.create(this, it)
                render()
            }
            ADD_CURRENT -> controller?.currentMediaItem?.let {
                PlaylistUi.pick(this, Tracks.fromItem(it)) { render() }
            }
            LIST -> {
                openName = Playlists.all(this).getOrNull(r.idx)?.name
                render()
            }
            PLAY_ALL -> playFrom(0)
            TRACK -> playFrom(r.idx)
        }
    }

    private fun onRowLongClick(r: Row): Boolean {
        val name = openName
        return when (r.kind) {
            LIST -> {
                val target = Playlists.all(this).getOrNull(r.idx)?.name ?: return true
                PlaylistUi.confirm(this, "¿Eliminar la playlist \"$target\"?") {
                    Playlists.delete(this, target)
                    render()
                }
                true
            }
            TRACK -> {
                if (name != null) {
                    PlaylistUi.confirm(this, "¿Quitar \"${r.label}\" de la playlist?") {
                        Playlists.removeTrack(this, name, r.idx)
                        render()
                    }
                }
                true
            }
            else -> false
        }
    }

    private fun playFrom(index: Int) {
        val c = controller
        if (c == null) {
            Toast.makeText(this, "Conectando con el reproductor…", Toast.LENGTH_SHORT).show()
            return
        }
        val pl = Playlists.all(this).firstOrNull { it.name == openName } ?: return
        if (pl.tracks.isEmpty()) {
            Toast.makeText(this, "La playlist está vacía", Toast.LENGTH_SHORT).show()
            return
        }
        Tracks.play(c, pl.tracks, index)
        finish()
    }
}
