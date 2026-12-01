package com.thorplayer.app

import android.content.Context
import android.net.Uri
import okhttp3.Request
import java.io.File

data class LrcLine(val timeMs: Long, val text: String)

/** Letras sincronizadas en formato .lrc ([mm:ss.xx] texto). */
object Lrc {
    private val tag = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")

    fun parse(text: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (raw in text.lineSequence()) {
            val matches = tag.findAll(raw).toList()
            if (matches.isEmpty()) continue
            val body = raw.substring(matches.last().range.last + 1).trim()
            for (m in matches) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.take(3).toLong()
                }
                out.add(LrcLine(min * 60000 + sec * 1000 + ms, body))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    /** Índice de la última línea cuyo tiempo ya pasó, o -1 si aún no empieza. */
    fun indexAt(lines: List<LrcLine>, posMs: Long): Int {
        var lo = 0
        var hi = lines.size - 1
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (lines[mid].timeMs <= posMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    fun load(ctx: Context, source: String): List<LrcLine> {
        return try {
            val text = if (source.startsWith("http")) {
                val builder = Request.Builder().url(source)
                val auth = Prefs.authFor(ctx, source)
                if (auth != null) builder.header("Authorization", auth)
                Net.client.newCall(builder.build()).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() ?: "" else ""
                }
            } else {
                File(Uri.parse(source).path ?: "").readText()
            }
            parse(text)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
