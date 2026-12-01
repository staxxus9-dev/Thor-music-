package com.thorplayer.app

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

object PlayerConn {
    /** Conecta con el servicio de reproducción. Libera el futuro con MediaController.releaseFuture. */
    fun connect(ctx: Context, onReady: (MediaController) -> Unit): ListenableFuture<MediaController> {
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                onReady(future.get())
            } catch (_: Exception) {
                // Cancelado al salir de la pantalla.
            }
        }, ContextCompat.getMainExecutor(ctx))
        return future
    }
}
