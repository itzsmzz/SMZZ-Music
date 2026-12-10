package app.vitune.android.service

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.media3.common.Player
import app.vitune.android.preferences.PlayerPreferences

/** SMZZ Dynamic Island: music-only camera pill with artwork-reactive Material styling. */
internal object DynamicIslandOverlay {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var root: FrameLayout? = null
    private var ambientArtwork: ImageView? = null
    private var artworkView: ImageView? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var progressView: ProgressBar? = null
    private var controls: LinearLayout? = null
    private var waveform: TextView? = null
    private var waveformAnimator: ObjectAnimator? = null
    private var expanded = false
    private var params: WindowManager.LayoutParams? = null
    private var activePlayer: Player? = null
    private var accentColor: Int = Color.rgb(150, 190, 255)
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
            mainHandler.postDelayed(this, 350L)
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

            val nextAccent = artwork?.let(::extractAccent) ?: Color.rgb(150, 190, 255)
            if (nextAccent != accentColor) {
                accentColor = nextAccent
                applyAccent()
            }
            artworkView?.setImageBitmap(artwork)
            ambientArtwork?.setImageBitmap(artwork)
            titleView?.text = player.mediaMetadata.title?.toString()
                ?.takeIf { it.isNotBlank() } ?: "Now playing"
            artistView?.text = player.mediaMetadata.artist?.toString().orEmpty()
            updateProgress(player)

            val view = root ?: return@post
            val layout = params ?: return@post
            if (view.parent == null) {
                runCatching { windowManager?.addView(view, layout) }
                    .onFailure { clearViews() }
            }
            mainHandler.removeCallbacks(progressTick)
            mainHandler.postDelayed(progressTick, 350L)
        }
    }

    private fun createWindow(context: Context): Boolean = runCatching {
        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val density = context.resources.displayMetrics.density
        val radius = 34f * density

        val shell = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                setColor(Color.rgb(8, 9, 12))
                cornerRadius = radius
                setStroke((1f * density).toInt().coerceAtLeast(1), Color.argb(115, 255, 255, 255))
            }
            clipToOutline = true
            elevation = 22f * density
            isClickable = true
            setOnClickListener { setExpanded(!expanded) }
        }

        val ambient = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.42f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRenderEffect(
                    RenderEffect.createBlurEffect(30f * density, 30f * density, Shader.TileMode.CLAMP)
                )
            }
        }
        shell.addView(ambient, FrameLayout.LayoutParams(-1, 1))

        val scrim = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.argb(175, 5, 7, 12), Color.argb(220, 5, 7, 12))
            )
        }
        shell.addView(scrim, FrameLayout.LayoutParams(-1, 1))
        // Keep backdrop layers from forcing the wrap-content window to full-screen height.
        shell.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            val targetHeight = view.height.coerceAtLeast(1)
            if (ambient.layoutParams.height != targetHeight) {
                ambient.layoutParams = ambient.layoutParams.apply { height = targetHeight }
            }
            if (scrim.layoutParams.height != targetHeight) {
                scrim.layoutParams = scrim.layoutParams.apply { height = targetHeight }
            }
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * density).toInt(), (9 * density).toInt(), (12 * density).toInt(), (9 * density).toInt())
            background = GradientDrawable().apply {
                setColor(Color.argb(105, 15, 17, 22))
                cornerRadius = radius
            }
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val cover = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                setColor(Color.DKGRAY)
                cornerRadius = 12f * density
            }
            clipToOutline = true
        }
        topRow.addView(cover, LinearLayout.LayoutParams((42 * density).toInt(), (42 * density).toInt()))

        val textColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10 * density).toInt(), 0, (7 * density).toInt(), 0)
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

        // The small centered lens detail visually frames the phone's punch-hole.
        val lens = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(12, 16, 27))
                setStroke((1 * density).toInt().coerceAtLeast(1), Color.argb(100, 255, 255, 255))
            }
        }
        topRow.addView(lens, LinearLayout.LayoutParams((9 * density).toInt(), (9 * density).toInt()).apply {
            marginEnd = (8 * density).toInt()
        })

        val wave = TextView(context).apply {
            text = "▂ ▅ ▃ ▇ ▄ ▂"
            textSize = 12f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        }
        topRow.addView(wave, LinearLayout.LayoutParams((65 * density).toInt(), (42 * density).toInt()))
        content.addView(topRow)

        val progress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(accentColor)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.argb(65, 255, 255, 255))
        }
        content.addView(progress, LinearLayout.LayoutParams(-1, (3 * density).toInt()).apply {
            topMargin = (8 * density).toInt()
        })

        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            alpha = 0f
            setPadding(0, (10 * density).toInt(), 0, (2 * density).toInt())
        }
        fun actionButton(symbol: String, action: () -> Unit) = TextView(context).apply {
            text = symbol
            textSize = 23f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            isClickable = true
            setPadding((20 * density).toInt(), (5 * density).toInt(), (20 * density).toInt(), (5 * density).toInt())
            setOnClickListener { action() }
        }
        actionRow.addView(actionButton("⏮") { previousAction?.invoke() })
        actionRow.addView(actionButton("Ⅱ") { toggleAction?.invoke() })
        actionRow.addView(actionButton("⏭") { nextAction?.invoke() })
        content.addView(actionRow)
        shell.addView(content, FrameLayout.LayoutParams(-1, -2))

        root = shell
        ambientArtwork = ambient
        artworkView = cover
        titleView = title
        artistView = artist
        progressView = progress
        controls = actionRow
        waveform = wave
        waveformAnimator = ObjectAnimator.ofFloat(wave, View.ALPHA, 0.48f, 1f).apply {
            duration = 720L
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
        val compactWidth = (238 * density).toInt()
        params = WindowManager.LayoutParams(
            compactWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (7 * density).toInt()
        }
        true
    }.getOrElse {
        clearViews()
        false
    }

    private fun setExpanded(value: Boolean) {
        if (expanded == value) return
        expanded = value
        val view = root ?: return
        val layout = params ?: return
        val density = view.resources.displayMetrics.density
        layout.width = if (value) {
            (view.resources.displayMetrics.widthPixels - (28 * density).toInt())
                .coerceAtMost((390 * density).toInt())
        } else {
            (238 * density).toInt()
        }
        controls?.let { row ->
            if (value) {
                row.visibility = View.VISIBLE
                row.alpha = 0f
                row.animate().alpha(1f).setDuration(220L).start()
            } else {
                row.animate().alpha(0f).setDuration(130L).withEndAction {
                    if (!expanded) row.visibility = View.GONE
                }.start()
            }
        }
        view.animate().scaleY(if (value) 1.025f else 1f).setDuration(220L).start()
        runCatching { windowManager?.updateViewLayout(view, layout) }
    }

    private fun applyAccent() {
        progressView?.progressTintList =
            android.content.res.ColorStateList.valueOf(accentColor)
        waveform?.setTextColor(accentColor)
        root?.background = GradientDrawable().apply {
            setColor(Color.rgb(8, 9, 12))
            cornerRadius = 34f * (root?.resources?.displayMetrics?.density ?: 1f)
            setStroke(1, Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
        }
    }

    private fun extractAccent(bitmap: Bitmap): Int = runCatching {
        val sample = Bitmap.createScaledBitmap(bitmap, 1, 1, true)
        val pixel = sample.getPixel(0, 0)
        if (sample !== bitmap) sample.recycle()
        val r = (Color.red(pixel) * 0.72f + 255f * 0.28f).toInt().coerceIn(0, 255)
        val g = (Color.green(pixel) * 0.72f + 255f * 0.28f).toInt().coerceIn(0, 255)
        val b = (Color.blue(pixel) * 0.72f + 255f * 0.28f).toInt().coerceIn(0, 255)
        Color.rgb(r, g, b)
    }.getOrDefault(Color.rgb(150, 190, 255))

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
        ambientArtwork = null
        artworkView = null
        titleView = null
        artistView = null
        progressView = null
        controls = null
        waveform = null
        params = null
        windowManager = null
        expanded = false
    }
}
