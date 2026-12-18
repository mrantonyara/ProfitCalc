package kz.camwidget

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Rect
import android.os.Bundle
import android.view.Gravity
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource

/** Окошко с живым видео на месте виджета. Тап по видео: крупнее/мельче, мимо: закрыть. */
class PlayerActivity : Activity() {
    private lateinit var root: FrameLayout
    private lateinit var box: FrameLayout
    private lateinit var video: TextureView
    private lateinit var poster: ImageView
    private lateinit var status: TextView

    private var player: ExoPlayer? = null
    private var widgetBounds: Rect? = null
    private var aspect = 16f / 9f
    private var expanded = false
    private var hasFrame = false
    private var failed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Store.url(this).isEmpty()) {
            startActivity(
                Intent(this, SetupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        widgetBounds = intent.sourceBounds?.takeIf { it.width() > 0 && it.height() > 0 }
        buildViews()
    }

    private fun buildViews() {
        val density = resources.displayMetrics.density
        video = TextureView(this)
        poster = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.BLACK)
            Store.frame(this@PlayerActivity)?.let {
                setImageBitmap(it)
                aspect = it.width.toFloat() / it.height
            }
        }
        status = TextView(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(0x99000000.toInt())
            gravity = Gravity.CENTER
            val p = (8 * density).toInt()
            setPadding(p, p, p, p)
        }
        box = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, 16 * density)
                }
            }
            clipToOutline = true
            addView(video, FrameLayout.LayoutParams(-1, -1))
            addView(poster, FrameLayout.LayoutParams(-1, -1))
            addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
            setOnClickListener {
                if (failed) {
                    stopPlayer()
                    startPlayer()
                } else {
                    expanded = !expanded
                    place()
                }
            }
        }
        root = FrameLayout(this).apply {
            addView(box, FrameLayout.LayoutParams(1, 1))
            setOnClickListener { finish() }
            addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob ->
                if (r - l != or - ol || b - t != ob - ot) post { place() }
            }
        }
        setContentView(root)
    }

    /** Ставит окошко туда, где на экране находится виджет. */
    private fun place() {
        val rw = root.width
        val rh = root.height
        if (rw == 0 || rh == 0) return
        val origin = IntArray(2).also { root.getLocationOnScreen(it) }
        val b = widgetBounds

        var w = if (expanded || b == null) rw else minOf(b.width(), rw)
        var h = (w / aspect).toInt()
        if (h > rh) {
            h = rh
            w = minOf((h * aspect).toInt(), rw)
        }
        val cx = if (b == null) rw / 2 else b.centerX() - origin[0]
        val cy = if (b == null) rh / 2 else b.centerY() - origin[1]
        box.layoutParams = FrameLayout.LayoutParams(w, h, Gravity.TOP or Gravity.LEFT).apply {
            leftMargin = (cx - w / 2).coerceIn(0, rw - w)
            topMargin = (cy - h / 2).coerceIn(0, rh - h)
        }
        box.invalidateOutline()
    }

    override fun onStart() {
        super.onStart()
        if (!isFinishing) startPlayer()
    }

    override fun onPause() {
        saveSnapshot()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        stopPlayer()
        if (!isFinishing) finish()
    }

    private fun startPlayer() {
        failed = false
        showStatus("Подключаюсь…")
        val source = RtspMediaSource.Factory()
            .setForceUseRtpTcp(true)
            .setTimeoutMs(10_000)
            .createMediaSource(MediaItem.fromUri(Store.url(this)))
        val buffers = DefaultLoadControl.Builder()
            .setBufferDurationsMs(1_000, 5_000, 250, 500)
            .build()
        player = ExoPlayer.Builder(this).setLoadControl(buffers).build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, !Store.sound(this@PlayerActivity))
                .build()
            addListener(listener)
            setVideoTextureView(video)
            setMediaSource(source)
            playWhenReady = true
            prepare()
        }
    }

    private fun stopPlayer() {
        player?.release()
        player = null
    }

    private val listener = object : Player.Listener {
        override fun onRenderedFirstFrame() {
            hasFrame = true
            poster.visibility = View.GONE
            status.visibility = View.GONE
        }

        override fun onVideoSizeChanged(size: VideoSize) {
            if (size.width == 0 || size.height == 0) return
            aspect = size.width * size.pixelWidthHeightRatio / size.height
            place()
        }

        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) fail("поток завершился")
        }

        override fun onPlayerError(error: PlaybackException) {
            val cause = generateSequence<Throwable>(error) { it.cause }.last()
            fail(cause.message ?: error.errorCodeName)
        }
    }

    private fun fail(reason: String) {
        failed = true
        showStatus("Нет видео: $reason\nНажмите, чтобы повторить")
    }

    private fun showStatus(s: String) {
        status.text = s
        status.visibility = View.VISIBLE
    }

    /** Последний кадр уходит на виджет. */
    private fun saveSnapshot() {
        if (!hasFrame || !video.isAvailable) return
        val bmp = video.getBitmap(640, (640 / aspect).toInt().coerceIn(1, 1280)) ?: return
        Store.saveFrame(this, bmp)
        CamWidget.refreshAll(this)
    }
}
