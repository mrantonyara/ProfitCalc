package kz.camwidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Surface
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer

/** Берёт один кадр без окна на экране: подключился, взял кадр, отключился. */
class FrameGrabber(private val context: Context, private val done: (Bitmap?) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private val texture = SurfaceTexture(false)
    private val surface = Surface(texture)
    private val player: ExoPlayer = Cam.player(context, false)
    private var aspect = 16f / 9f
    private var finished = false

    fun start() {
        handler.postDelayed({ finish(null) }, 15_000)
        player.addListener(object : Player.Listener {
            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.width > 0 && size.height > 0) {
                    aspect = size.width * size.pixelWidthHeightRatio / size.height
                }
            }

            override fun onRenderedFirstFrame() {
                handler.postDelayed({ copy(5) }, 150)
            }

            override fun onPlayerError(error: PlaybackException) = finish(null)
        })
        player.setVideoSurface(surface)
        player.prepare()
    }

    private fun copy(attempts: Int) {
        if (finished) return
        val bmp = Bitmap.createBitmap(
            640, (640 / aspect).toInt().coerceIn(1, 1280), Bitmap.Config.ARGB_8888
        )
        try {
            PixelCopy.request(surface, bmp, { result ->
                if (result == PixelCopy.SUCCESS) finish(bmp) else retry(attempts)
            }, handler)
        } catch (e: IllegalArgumentException) {
            retry(attempts)
        }
    }

    private fun retry(attempts: Int) {
        if (attempts > 0) handler.postDelayed({ copy(attempts - 1) }, 200) else finish(null)
    }

    private fun finish(bmp: Bitmap?) {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        player.release()
        surface.release()
        texture.release()
        done(bmp)
    }
}
