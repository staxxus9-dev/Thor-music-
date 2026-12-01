package com.thorplayer.app

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import okhttp3.Request
import java.io.File
import java.io.IOException

/** Descarga canciones (y su .lrc) a la carpeta de música propia de la app. */
object Downloader {

    fun dir(ctx: Context): File {
        val d = ctx.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: ctx.filesDir
        d.mkdirs()
        return d
    }

    fun download(ctx: Context, url: String, lrcUrl: String?, nameOverride: String? = null) {
        val app = ctx.applicationContext
        toast(app, "Descargando…")
        Thread {
            try {
                val name = cleanName(nameOverride ?: Uri.parse(url).lastPathSegment ?: "cancion.mp3")
                fetch(app, url, File(dir(app), name))
                if (lrcUrl != null) {
                    try {
                        val lrcName = cleanName(
                            Uri.parse(lrcUrl).lastPathSegment
                                ?: (name.substringBeforeLast('.') + ".lrc")
                        )
                        fetch(app, lrcUrl, File(dir(app), lrcName))
                    } catch (_: Exception) {
                        // La letra es opcional.
                    }
                }
                toast(app, "Descargada: $name")
            } catch (e: Exception) {
                toast(app, "Error al descargar: ${e.message}")
            }
        }.start()
    }

    private fun fetch(ctx: Context, url: String, out: File) {
        val builder = Request.Builder().url(url)
        val auth = Prefs.authFor(ctx, url)
        if (auth != null) builder.header("Authorization", auth)

        Net.client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val tmp = File(out.parentFile, out.name + ".part")
            resp.body!!.byteStream().use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (out.exists()) out.delete()
            tmp.renameTo(out)
        }
    }

    fun cleanName(s: String): String = s.replace(Regex("[\\\\/:*?\"<>|]"), "_")

    fun toast(ctx: Context, msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
        }
    }
}
