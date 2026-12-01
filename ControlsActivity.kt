package com.thorplayer.app

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import androidx.media3.session.MediaController
import com.google.common.util.concurrent.ListenableFuture

/** Pantalla inferior del Thor: playlists, nube, ajustes, descarga, tiempo y botones de reproducción. */
class ControlsActivity : Activity() {

    private var controls: ControlsBinder? = null
    private var future: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_controls)
        controls = ControlsBinder(this, findViewById(R.id.controlsRoot))
    }

    override fun onStart() {
        super.onStart()
        controls?.applyTheme()
        future = PlayerConn.connect(this) { controls?.attach(it) }
    }

    override fun onStop() {
        controls?.detach()
        future?.let { MediaController.releaseFuture(it) }
        future = null
        super.onStop()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 &&
            controls?.handleKey(event.keyCode) == true
        ) return true
        return super.dispatchKeyEvent(event)
    }
}
