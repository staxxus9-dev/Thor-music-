package com.thorplayer.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.widget.EditText
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Playlist(val name: String, val tracks: MutableList<Track>)

/** Playlists locales guardadas en un archivo JSON dentro de la app. */
object Playlists {

    private fun file(c: Context) = File(c.filesDir, "playlists.json")

    @Synchronized
    fun all(c: Context): MutableList<Playlist> {
        val out = ArrayList<Playlist>()
        try {
            val f = file(c)
            if (!f.exists()) return out
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ts = o.optJSONArray("tracks") ?: JSONArray()
                val tracks = ArrayList<Track>()
                for (k in 0 until ts.length()) {
                    val t = ts.getJSONObject(k)
                    tracks.add(Track(t.getString("url"), t.optString("title"), t.optString("lrc").ifBlank { null }))
                }
                out.add(Playlist(o.getString("name"), tracks))
            }
        } catch (_: Exception) {
        }
        return out
    }

    @Synchronized
    private fun save(c: Context, list: List<Playlist>) {
        val arr = JSONArray()
        for (p in list) {
            val ts = JSONArray()
            for (t in p.tracks) {
                ts.put(JSONObject().put("url", t.url).put("title", t.title).put("lrc", t.lrc ?: ""))
            }
            arr.put(JSONObject().put("name", p.name).put("tracks", ts))
        }
        file(c).writeText(arr.toString())
    }

    private fun uniqueName(existing: List<Playlist>, wanted: String): String {
        var name = wanted
        var n = 2
        while (existing.any { it.name.equals(name, ignoreCase = true) }) {
            name = "$wanted $n"
            n++
        }
        return name
    }

    /** Crea una playlist vacía y devuelve el nombre final (se evita repetir nombres). */
    @Synchronized
    fun create(c: Context, wanted: String): String {
        val list = all(c)
        val name = uniqueName(list, wanted)
        list.add(Playlist(name, ArrayList()))
        save(c, list)
        return name
    }

    @Synchronized
    fun saveAs(c: Context, wanted: String, tracks: List<Track>): String {
        val list = all(c)
        val name = uniqueName(list, wanted)
        list.add(Playlist(name, tracks.toMutableList()))
        save(c, list)
        return name
    }

    @Synchronized
    fun addTrack(c: Context, name: String, track: Track) {
        val list = all(c)
        val pl = list.firstOrNull { it.name == name } ?: return
        if (pl.tracks.none { it.url == track.url }) pl.tracks.add(track)
        save(c, list)
    }

    @Synchronized
    fun removeTrack(c: Context, name: String, index: Int) {
        val list = all(c)
        val pl = list.firstOrNull { it.name == name } ?: return
        if (index in pl.tracks.indices) pl.tracks.removeAt(index)
        save(c, list)
    }

    @Synchronized
    fun delete(c: Context, name: String) {
        val list = all(c)
        list.removeAll { it.name == name }
        save(c, list)
    }
}

/** Diálogos para crear playlists y agregar canciones. */
object PlaylistUi {

    private fun builder(act: Activity) =
        AlertDialog.Builder(act, android.R.style.Theme_Material_Dialog_Alert)

    fun askName(act: Activity, title: String, onName: (String) -> Unit) {
        val input = EditText(act).apply {
            hint = "Nombre de la playlist"
            isSingleLine = true
        }
        builder(act)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Crear") { _, _ ->
                val n = input.text.toString().trim()
                if (n.isNotEmpty()) onName(n)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    fun pick(act: Activity, track: Track, onDone: () -> Unit = {}) {
        val lists = Playlists.all(act)
        val names = lists.map { it.name } + "Nueva playlist…"
        builder(act)
            .setTitle("Agregar a playlist")
            .setItems(names.toTypedArray()) { _, which ->
                if (which == lists.size) {
                    askName(act, "Nueva playlist") { n ->
                        val real = Playlists.create(act, n)
                        Playlists.addTrack(act, real, track)
                        Toast.makeText(act, "Agregada a \"$real\"", Toast.LENGTH_SHORT).show()
                        onDone()
                    }
                } else {
                    val target = lists[which].name
                    Playlists.addTrack(act, target, track)
                    Toast.makeText(act, "Agregada a \"$target\"", Toast.LENGTH_SHORT).show()
                    onDone()
                }
            }
            .show()
    }

    fun confirm(act: Activity, message: String, onYes: () -> Unit) {
        builder(act)
            .setMessage(message)
            .setPositiveButton("Sí") { _, _ -> onYes() }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
