package com.thorplayer.app

import android.content.Context
import android.util.Xml
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.StringReader

object Net {
    val client: OkHttpClient = OkHttpClient()
}

data class Entry(val name: String, val url: String, val isDir: Boolean)

object WebDav {
    private val audioExt = setOf("mp3", "flac", "m4a", "ogg", "opus", "wav", "aac")

    fun isAudio(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in audioExt

    /** Lista el contenido de una carpeta WebDAV (PROPFIND, profundidad 1). */
    fun list(ctx: Context, folderUrl: String): List<Entry> {
        val xml = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<d:propfind xmlns:d=\"DAV:\"><d:prop><d:resourcetype/></d:prop></d:propfind>"
        val builder = Request.Builder()
            .url(folderUrl)
            .method("PROPFIND", xml.toRequestBody("application/xml".toMediaType()))
            .header("Depth", "1")
        val auth = Prefs.authFor(ctx, folderUrl)
        if (auth != null) builder.header("Authorization", auth)

        Net.client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            return parse(resp.body?.string() ?: "", folderUrl)
        }
    }

    private fun parse(xml: String, folderUrl: String): List<Entry> {
        val base = folderUrl.toHttpUrl()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(StringReader(xml))

        val out = ArrayList<Entry>()
        var href: String? = null
        var isDir = false
        var inResponse = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val tag = parser.name
                if (tag == "response") {
                    inResponse = true
                    href = null
                    isDir = false
                } else if (tag == "href" && inResponse) {
                    href = parser.nextText().trim()
                } else if (tag == "collection") {
                    isDir = true
                }
            } else if (event == XmlPullParser.END_TAG && parser.name == "response") {
                val h = href
                val resolved = if (h != null) base.resolve(h) else null
                if (resolved != null) {
                    val same = resolved.encodedPath.trimEnd('/') == base.encodedPath.trimEnd('/')
                    if (!same) {
                        val name = resolved.pathSegments.lastOrNull { it.isNotEmpty() } ?: ""
                        if (name.isNotEmpty()) out.add(Entry(name, resolved.toString(), isDir))
                    }
                }
                inResponse = false
            }
            event = parser.next()
        }
        return out
    }
}
