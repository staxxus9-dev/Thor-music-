package com.thorplayer.app

import android.content.Context
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

/**
 * SoundCloud mediante su API oficial. Necesita las credenciales (Client ID y Client Secret)
 * de una aplicación registrada por ti en SoundCloud. Se reproducen enlaces de canciones y
 * playlists; la descarga solo funciona en canciones que el artista permite descargar.
 */
object SoundCloud {

    data class Resolved(val title: String, val isPlaylist: Boolean, val tracks: List<Track>)

    private var cachedToken: String? = null
    private var cachedFor: String? = null
    private var expiresAt = 0L

    fun configured(ctx: Context): Boolean =
        Prefs.scId(ctx).isNotBlank() && Prefs.scSecret(ctx).isNotBlank()

    @Synchronized
    private fun token(ctx: Context): String? {
        val id = Prefs.scId(ctx)
        val secret = Prefs.scSecret(ctx)
        if (id.isBlank() || secret.isBlank()) return null

        val now = System.currentTimeMillis()
        val cached = cachedToken
        if (cached != null && cachedFor == id && now < expiresAt) return cached

        val request = Request.Builder()
            .url("https://secure.soundcloud.com/oauth/token")
            .header("Authorization", Credentials.basic(id, secret))
            .header("Accept", "application/json; charset=utf-8")
            .post(FormBody.Builder().add("grant_type", "client_credentials").build())
            .build()
        Net.client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("SoundCloud rechazó las credenciales (HTTP ${resp.code})")
            }
            val json = JSONObject(resp.body?.string() ?: "{}")
            cachedToken = json.getString("access_token")
            cachedFor = id
            expiresAt = now + (json.optLong("expires_in", 3600L) - 60L) * 1000L
        }
        return cachedToken
    }

    fun headerValue(ctx: Context): String? = token(ctx)?.let { "OAuth $it" }

    private fun getJson(ctx: Context, url: String): JSONObject {
        val auth = headerValue(ctx)
            ?: throw IOException("Escribe tu Client ID y Client Secret de SoundCloud en Ajustes")
        val request = Request.Builder().url(url)
            .header("Authorization", auth)
            .header("Accept", "application/json; charset=utf-8")
            .build()
        Net.client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("SoundCloud respondió HTTP ${resp.code}")
            return JSONObject(resp.body?.string() ?: "{}")
        }
    }

    private fun toTrack(j: JSONObject): Track {
        val id = j.optLong("id")
        val stream = j.optString("stream_url").ifBlank { "https://api.soundcloud.com/tracks/$id/stream" }
        val artist = j.optJSONObject("user")?.optString("username").orEmpty()
        val name = j.optString("title", "Canción")
        return Track(stream, if (artist.isBlank()) name else "$artist - $name")
    }

    /** Resuelve el enlace de una canción o de una playlist de SoundCloud. */
    fun resolve(ctx: Context, link: String): Resolved {
        val url = "https://api.soundcloud.com/resolve".toHttpUrl().newBuilder()
            .addQueryParameter("url", link)
            .build()
            .toString()
        val json = getJson(ctx, url)
        return if (json.optString("kind") == "playlist") {
            val arr = json.optJSONArray("tracks")
            val tracks = ArrayList<Track>()
            if (arr != null) {
                for (i in 0 until arr.length()) tracks.add(toTrack(arr.getJSONObject(i)))
            }
            if (tracks.isEmpty()) throw IOException("La playlist no tiene canciones disponibles")
            Resolved(json.optString("title", "SoundCloud"), true, tracks)
        } else {
            val t = toTrack(json)
            Resolved(t.title, false, listOf(t))
        }
    }

    /** URL de descarga oficial, o null si el artista no permite descargar la canción. */
    fun downloadUrl(ctx: Context, streamUrl: String): String? {
        val id = Regex("/tracks/(\\d+)").find(streamUrl)?.groupValues?.get(1) ?: return null
        val json = getJson(ctx, "https://api.soundcloud.com/tracks/$id")
        if (!json.optBoolean("downloadable", false)) return null
        return json.optString("download_url").ifBlank { null }
    }
}
