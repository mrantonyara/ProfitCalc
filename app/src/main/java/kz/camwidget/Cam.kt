package kz.camwidget

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource

/** Плеер, настроенный на RTSP-ссылку из настроек. Общий для окна и кнопки обновления. */
object Cam {
    fun player(context: Context, sound: Boolean): ExoPlayer {
        val source = RtspMediaSource.Factory()
            .setForceUseRtpTcp(true)
            .setTimeoutMs(10_000)
            .createMediaSource(MediaItem.fromUri(Store.url(context)))
        val buffers = DefaultLoadControl.Builder()
            .setBufferDurationsMs(1_000, 5_000, 250, 500)
            .build()
        return ExoPlayer.Builder(context).setLoadControl(buffers).build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, !sound)
                .build()
            setMediaSource(source)
            playWhenReady = true
        }
    }
}
