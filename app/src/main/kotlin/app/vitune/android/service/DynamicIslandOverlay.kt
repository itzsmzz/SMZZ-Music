package app.vitune.android.service

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.media3.common.Player
import app.vitune.android.preferences.PlayerPreferences

/** SMZZ Dynamic Island v1: service-owned overlay; playback actions stay delegated to PlayerService. */
internal object DynamicIslandOverlay {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var root: LinearLayout? = null
    private var artworkView: ImageView? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var progressView: ProgressBar? = null
    private var controls: LinearLayout? = null
    private var waveformAnimator: ObjectAnimator? = null
    private var expanded = false
    private var params: WindowManager.LayoutParams? = null
    private var activePlayer: Player? = null
    private var previousAction: (() -> Unit)? = null
    private var nextAction: (() -> Unit)? = null
    private var toggleAction: (() -> Unit)? = null

    private val progressTick = object : Runnable {
        override fun run() {
            val player = activePlayer
            if (root == null || player == null || !player.isPlaying) {
                hide()
                return
            }
            updateProgress(player)
            mainHandler.postDelayed(this, 500L)
        }
    }

    fun update(
        context: Context,
        player: Player,
        artwork: Bitmap?,
        onPlayPause: () -> Unit,
        onPrevious: () -> Unit,
        onNext: () -> Unit
    ) {
        mainHandler.post {
            if (!PlayerPreferences.dynamicIslandEnabled || !player.isPlaying ||
                !Settings.canDrawOverlays(context)
            ) {
                hide()
                return@post
            }

            activePlayer = player
            previousAction = onPrevious
            nextAction = onNext
            toggleAction = onPlayPause

            if (root == null && !createWindow(context.applicationContext)) return@post

            titleView?.text = player.mediaMetadata.title?.toString()
                ?.takeIf { it.isNotBlank() } ?: "Now playing"
            artistView?.text = player.mediaMetadata.artist?.toString().orEmpty()
            artworkView?.setImageBitmap(artwork)
            updateProgress(player)

            val view = root ?: return@post
            val layout = params ?: return@post
            if (view.parent == null) {
                runCatching { windowManager?.addView(view, layout) }
                    .onFailure { clearViews() }
            }
            mainHandler.removeCallbacks(progressTick)
            mainHandler.postDelayed(progressTick, 500L)
        }
    }

    private fun createWindow(context: Context): Boolean = runCatching {
        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val density = context.resources.displayMetrics.density
        val background = GradientDrawable().apply {
            setColor(Color.rgb(19, 19, 21))
            cornerRadius = 30f * density
            setStroke(density.toInt().coerceAtLeast(1), Color.argb(90, 255, 255, 255))
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt())
            this.background = background
            elevation = 18f * density
            isClickable = true
            setOnClickListener { setExpanded(!expanded) }
        }
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val cover = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            this.background = GradientDrawable().apply {
                setColor(Color.DKGRAY)
                cornerRadius = 10f * density
            }
        }
        topRow.addView(cover, LinearLayout.LayoutParams((42 * density).toInt(), (42 * density).toInt()))

        val textColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10 * density).toInt(), 0, (8 * density).toInt(), 0)
        }
        val title = TextView(context).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val artist = TextView(context).apply {
            setTextColor(Color.LTGRAY)
            textSize = 11f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        textColumn.addView(title)
        textColumn.addView(artist)
        topRow.addView(textColumn, LinearLayout.LayoutParams(0, (42 * density).toInt(), 1f))

        val wave = TextView(context).apply {
            text = "▂ ▅ ▃ ▇ ▄ ▂"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        topRow.addView(wave, LinearLayout.LayoutParams((76 * density).toInt(), (42 * density).toInt()))
        container.addView(topRow)

        val progress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.argb(55, 255, 255, 255))
        }
        container.addView(progress, LinearLayout.LayoutParams(-1, (3 * density).toInt()).apply {
            topMargin = (8 * density).toInt()
        })

        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, (8 * density).toInt(), 0, 0)
        }
        fun actionButton(symbol: String, action: () -> Unit) = TextView(context).apply {
            text = symbol
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            isClickable = true
            setPadding((18 * density).toInt(), (4 * density).toInt(), (18 * density).toInt(), (4 * density).toInt())
            setOnClickListener { action() }
        }
        actionRow.addView(actionButton("⏮") { previousAction?.invoke() })
        actionRow.addView(actionButton("Ⅱ") { toggleAction?.invoke() })
        actionRow.addView(actionButton("⏭") { nextAction?.invoke() })
        container.addView(actionRow)

        root = container
        artworkView = cover
        titleView = title
        artistView = artist
        progressView = progress
        controls = actionRow
        waveformAnimator = ObjectAnimator.ofFloat(wave, View.ALPHA, 0.45f, 1f).apply {
            duration = 650L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        params = WindowManager.LayoutParams(
            (context.resources.displayMetrics.widthPixels - (32 * density).toInt())
                .coerceAtMost((380 * density).toInt()),
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (28 * density).toInt()
        }
        true
    }.getOrElse {
        clearViews()
        false
    }

    private fun setExpanded(value: Boolean) {
        expanded = value
        controls?.visibility = if (value) View.VISIBLE else View.GONE
        val view = root ?: return
        val layout = params ?: return
        runCatching { windowManager?.updateViewLayout(view, layout) }
    }

    private fun updateProgress(player: Player) {
        val duration = player.duration
        val position = player.currentPosition
        progressView?.progress = if (duration > 0L) {
            ((position.toDouble() / duration.toDouble()) * 1000.0).toInt().coerceIn(0, 1000)
        } else 0
    }

    fun hide() {
        mainHandler.removeCallbacks(progressTick)
        activePlayer = null
        mainHandler.post {
            val view = root
            if (view != null && view.parent != null) {
                runCatching { windowManager?.removeView(view) }
            }
            clearViews()
        }
    }

    private fun clearViews() {
        waveformAnimator?.cancel()
        waveformAnimator = null
        root = null
        artworkView = null
        titleView = null
        artistView = null
        progressView = null
        controls = null
        params = null
        windowManager = null
        expanded = false
    }
}
