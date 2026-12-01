package com.thorplayer.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import java.io.File
import java.util.concurrent.Executors

/** Canción guardada en el dispositivo (descargada o importada). */
data class LocalSong(val file: File, val title: String, val artist: String, val lrc: String?) {
    fun track() = Track(Uri.fromFile(file).toString(), title, lrc)
}

object LocalLibrary {

    /** Lee título y artista de cada archivo. Hace trabajo de disco: llamar fuera del hilo principal. */
    fun scan(ctx: Context): List<LocalSong> {
        val files = Downloader.dir(ctx).listFiles()
            ?.filter { WebDav.isAudio(it.name) }
            ?.sortedBy { it.name.lowercase() }
            ?: return emptyList()

        return files.map { f ->
            var title = f.nameWithoutExtension
            var artist = ""
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(f.path)
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST))
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
            } catch (_: Exception) {
            } finally {
                try {
                    r.release()
                } catch (_: Exception) {
                }
            }
            val lrc = File(f.parentFile, f.nameWithoutExtension + ".lrc")
            LocalSong(f, title, artist, if (lrc.exists()) Uri.fromFile(lrc).toString() else null)
        }
    }
}

/** Portadas incrustadas en los archivos de audio, cargadas en segundo plano con caché. */
object Covers {
    private val cache = LruCache<String, Bitmap>(40)
    private val pool = Executors.newFixedThreadPool(2)
    private val main = Handler(Looper.getMainLooper())

    /** Llama a [onDone] en el hilo principal; recibe null si el archivo no tiene portada. */
    fun load(file: File, onDone: (Bitmap?) -> Unit) {
        val key = file.path
        val hit = cache.get(key)
        if (hit != null) {
            onDone(hit)
            return
        }
        pool.execute {
            val bmp = decode(file)
            if (bmp != null) cache.put(key, bmp)
            main.post { onDone(bmp) }
        }
    }

    private fun decode(file: File): Bitmap? {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(file.path)
            val bytes = r.embeddedPicture ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 600) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: Exception) {
            return null
        } finally {
            try {
                r.release()
            } catch (_: Exception) {
            }
        }
    }
}
