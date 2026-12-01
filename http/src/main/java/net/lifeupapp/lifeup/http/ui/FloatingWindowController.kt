package net.lifeupapp.lifeup.http.ui

import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.core.view.isVisible
import java.util.Locale
import com.google.android.material.color.MaterialColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.lifeupapp.lifeup.http.MainActivity
import net.lifeupapp.lifeup.http.R
import net.lifeupapp.lifeup.http.base.AppScope
import net.lifeupapp.lifeup.http.databinding.ViewFloatingServerControlBinding
import net.lifeupapp.lifeup.http.service.KtorService
import net.lifeupapp.lifeup.http.service.LifeUpService
import kotlin.math.abs

internal data class FloatingServerUiModel(
    val state: LifeUpService.RunningState,
    val startedAtElapsedMs: Long?,
    val port: Int,
    val error: Throwable?,
)

internal fun formatServiceUptime(elapsedMs: Long): String {
    val totalSeconds = (elapsedMs.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

internal fun computeServiceUptimeMs(
    state: LifeUpService.RunningState,
    startedAtElapsedMs: Long?,
    nowElapsedMs: Long,
): Long? {
    if (state != LifeUpService.RunningState.RUNNING || startedAtElapsedMs == null) {
        return null
    }
    return (nowElapsedMs - startedAtElapsedMs).coerceAtLeast(0L)
}

internal fun clampFloatingPosition(
    x: Int,
    y: Int,
    screenWidth: Int,
    screenHeight: Int,
    viewWidth: Int,
    viewHeight: Int,
    marginPx: Int = 0,
): Pair<Int, Int> {
    val maxX = (screenWidth - viewWidth - marginPx).coerceAtLeast(marginPx)
    val maxY = (screenHeight - viewHeight - marginPx).coerceAtLeast(marginPx)
    return x.coerceIn(marginPx, maxX) to y.coerceIn(marginPx, maxY)
}

object FloatingWindowController {
    private const val TAG = "FloatingWindowCtrl"

    enum class ShowResult {
        SHOWN,
        PERMISSION_REQUIRED,
        FAILED,
    }

    private val _isShowing = MutableStateFlow(false)
    val isShowing: StateFlow<Boolean> = _isShowing

    private var windowManager: WindowManager? = null
    private var binding: ViewFloatingServerControlBinding? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var stateJob: Job? = null
    private var tickerJob: Job? = null
    private var latestModel = FloatingServerUiModel(
        state = KtorService.isRunning.value,
        startedAtElapsedMs = KtorService.startedAtElapsedMs.value,
        port = KtorService.port.value,
        error = KtorService.errorMessage.value,
    )

    fun canDrawOverlays(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show(context: Context): ShowResult {
        val appContext = context.applicationContext
        if (!canDrawOverlays(appContext)) {
            return ShowResult.PERMISSION_REQUIRED
        }
        if (_isShowing.value && binding != null) {
            return ShowResult.SHOWN
        }

        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val themedContext = ContextThemeWrapper(appContext, R.style.AppTheme)
        val viewBinding = ViewFloatingServerControlBinding.inflate(LayoutInflater.from(themedContext))

        val density = appContext.resources.displayMetrics.density
        val initialX = (16 * density).toInt()
        val initialY = (148 * density).toInt()
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }

        val touchSlop = ViewConfiguration.get(themedContext).scaledTouchSlop
        val dragListener = createDragTouchListener(appContext, wm, params, viewBinding.root, touchSlop)
        viewBinding.root.setOnTouchListener(dragListener)
        viewBinding.floatingContent.setOnTouchListener(dragListener)
        viewBinding.floatingMetaText.setOnTouchListener(dragListener)
        viewBinding.floatingHeaderRow.setOnTouchListener(dragListener)
        viewBinding.floatingDetailRow.setOnTouchListener(dragListener)
        viewBinding.floatingDurationText.setOnTouchListener(dragListener)
        viewBinding.floatingToggleButton.setOnClickListener {
            when (KtorService.isRunning.value) {
                LifeUpService.RunningState.NOT_RUNNING -> KtorService.start()
                LifeUpService.RunningState.RUNNING -> KtorService.stop()
                LifeUpService.RunningState.STARTING -> Unit
            }
        }

        return try {
            wm.addView(viewBinding.root, params)
            windowManager = wm
            binding = viewBinding
            layoutParams = params
            _isShowing.value = true
            startObserving(themedContext)
            ShowResult.SHOWN
        } catch (e: Exception) {
            Log.w(TAG, "Failed to add floating window", e)
            cleanupState()
            ShowResult.FAILED
        }
    }

    fun hide() {
        val wm = windowManager
        val view = binding?.root
        cleanupState()
        if (wm != null && view != null) {
            runCatching { wm.removeViewImmediate(view) }
                .onFailure { Log.w(TAG, "Failed to remove floating window", it) }
        }
    }

    private fun cleanupState() {
        stateJob?.cancel()
        stateJob = null
        tickerJob?.cancel()
        tickerJob = null
        binding = null
        layoutParams = null
        windowManager = null
        _isShowing.value = false
    }

    private fun startObserving(context: Context) {
        stateJob?.cancel()
        stateJob = AppScope.launch(Dispatchers.Main.immediate) {
            combine(
                KtorService.isRunning,
                KtorService.startedAtElapsedMs,
                KtorService.port,
                KtorService.errorMessage,
            ) { state, startedAt, port, error ->
                FloatingServerUiModel(
                    state = state,
                    startedAtElapsedMs = startedAt,
                    port = port,
                    error = error,
                )
            }.collect { model ->
                latestModel = model
                render(context, model)
                updateTicker(model)
            }
        }
    }

    private fun updateTicker(model: FloatingServerUiModel) {
        if (model.state == LifeUpService.RunningState.RUNNING && model.startedAtElapsedMs != null) {
            if (tickerJob?.isActive != true) {
                tickerJob = AppScope.launch(Dispatchers.Main.immediate) {
                    while (isActive) {
                        renderDuration(latestModel)
                        delay(1000L)
                    }
                }
            }
        } else {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    private fun render(context: Context, model: FloatingServerUiModel) {
        val b = binding ?: return
        val isRunning = model.state == LifeUpService.RunningState.RUNNING
        val isStarting = model.state == LifeUpService.RunningState.STARTING

        val hasError = model.error != null
        val isBackgroundRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            model.error is ForegroundServiceStartNotAllowedException

        val dotColor = when {
            isRunning -> Color.parseColor("#2E7D32")
            isStarting -> Color.parseColor("#ED6C02")
            hasError -> MaterialColors.getColor(
                b.root,
                com.google.android.material.R.attr.colorError,
            )
            else -> MaterialColors.getColor(
                b.root,
                com.google.android.material.R.attr.colorOutline,
            )
        }
        b.floatingStatusDot.backgroundTintList = ColorStateList.valueOf(dotColor)

        b.floatingStatusText.text = when {
            isRunning -> context.getString(R.string.floating_window_status_running)
            isStarting -> context.getString(R.string.floating_window_status_starting)
            hasError -> context.getString(R.string.floating_window_status_error)
            else -> context.getString(R.string.floating_window_status_stopped)
        }

        b.floatingToggleButton.isEnabled = !isStarting
        b.floatingToggleButton.alpha = if (isStarting) 0.45f else 1f
        if (isRunning) {
            b.floatingToggleButton.setImageResource(R.drawable.ic_stop_small)
            b.floatingToggleButton.contentDescription =
                context.getString(R.string.floating_window_action_stop)
            b.floatingToggleButton.imageTintList = ColorStateList.valueOf(
                MaterialColors.getColor(b.root, com.google.android.material.R.attr.colorError),
            )
        } else {
            b.floatingToggleButton.setImageResource(R.drawable.ic_play_small)
            b.floatingToggleButton.contentDescription =
                context.getString(R.string.floating_window_action_start)
            b.floatingToggleButton.imageTintList = ColorStateList.valueOf(
                MaterialColors.getColor(b.root, androidx.appcompat.R.attr.colorPrimary),
            )
        }

        val detailRowVisible = isRunning || isBackgroundRestricted
        b.floatingDetailRow.isVisible = detailRowVisible

        val metaText = if (isBackgroundRestricted) {
            context.getString(R.string.floating_window_error_background_restricted)
        } else {
            null
        }
        b.floatingMetaText.isVisible = metaText != null
        if (metaText != null) {
            b.floatingMetaText.text = metaText
        }
        renderDuration(model)
    }

    private fun renderDuration(model: FloatingServerUiModel) {
        val b = binding ?: return
        val uptimeMs = computeServiceUptimeMs(
            state = model.state,
            startedAtElapsedMs = model.startedAtElapsedMs,
            nowElapsedMs = SystemClock.elapsedRealtime(),
        )
        b.floatingDurationText.isVisible = uptimeMs != null
        if (uptimeMs != null) {
            b.floatingDurationText.text = formatServiceUptime(uptimeMs)
        }
    }

    private fun createDragTouchListener(
        context: Context,
        wm: WindowManager,
        params: WindowManager.LayoutParams,
        rootView: View,
        touchSlop: Int,
    ): View.OnTouchListener {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var dragging = false

        return View.OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        val metrics = context.resources.displayMetrics
                        val marginPx = (8 * metrics.density).toInt()
                        val (clampedX, clampedY) = clampFloatingPosition(
                            x = initialX + dx,
                            y = initialY + dy,
                            screenWidth = metrics.widthPixels,
                            screenHeight = metrics.heightPixels,
                            viewWidth = rootView.width.coerceAtLeast(1),
                            viewHeight = rootView.height.coerceAtLeast(1),
                            marginPx = marginPx,
                        )
                        params.x = clampedX
                        params.y = clampedY
                        runCatching { wm.updateViewLayout(rootView, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging) {
                        openMainActivity(context)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> dragging
                else -> false
            }
        }
    }

    private fun openMainActivity(context: Context) {
        val intent = Intent(context.applicationContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Log.w(TAG, "Failed to open MainActivity from floating window", it) }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }
}
