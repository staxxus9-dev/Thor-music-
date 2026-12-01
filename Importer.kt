package com.thorplayer.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** Importa canciones (y sus .lrc) desde el almacenamiento interno a la biblioteca de la app. */
object Importer {

    fun import(ctx: Context, uris: List<Uri>) {
        val app = ctx.applicationContext
        Downloader.toast(app, "Importando…")
        Thread {
            var songs = 0
            try {
                for (uri in uris) {
                    val name = displayName(app, uri) ?: continue
                    val isAudio = WebDav.isAudio(name)
                    val isLrc = name.endsWith(".lrc", ignoreCase = true)
                    if (!isAudio && !isLrc) continue
                    val out = File(Downloader.dir(app), Downloader.cleanName(name))
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (isAudio) songs++
                }
                Downloader.toast(app, "Importadas $songs canciones")
            } catch (e: Exception) {
                Downloader.toast(app, "Error al importar: ${e.message}")
            }
        }.start()
    }

    private fun displayName(ctx: Context, uri: Uri): String? =
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
}
