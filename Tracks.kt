package com.thorplayer.app

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player

/** Una canción reproducible: archivo local, WebDAV o SoundCloud. */
data class Track(val url: String, val title: String, val lrc: String? = null)

object Tracks {
    fun mediaItem(t: Track): MediaItem {
        val extras = Bundle()
        if (t.lrc != null) extras.putString("lrc", t.lrc)
        return MediaItem.Builder()
            .setMediaId(t.url)
            .setUri(t.url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.title)
                    .setExtras(extras)
                    .build()
            )
            .build()
    }

    fun fromItem(item: MediaItem): Track = Track(
        item.mediaId,
        item.mediaMetadata.title?.toString() ?: item.mediaId,
        item.mediaMetadata.extras?.getString("lrc")
    )

    fun play(p: Player, tracks: List<Track>, index: Int) {
        if (tracks.isEmpty()) return
        p.setMediaItems(tracks.map { mediaItem(it) }, index.coerceIn(0, tracks.lastIndex), 0L)
        p.prepare()
        p.play()
    }
}
