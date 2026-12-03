package dev.questui.sample

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.util.Log
import android.view.SurfaceControl
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import kotlin.math.roundToInt
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.viewinterop.AndroidView

@Composable
internal fun HomeIconDepthSurface(
    icon: ImageBitmap, lift: State<Float>, layered: Boolean, cornerPercent: Int, modifier: Modifier, onReady: (Boolean) -> Unit,
) {
    key(cornerPercent) {
        AndroidView(modifier = modifier,
            factory = { context -> IconDepthView(context, icon, layered, cornerPercent, onReady) },
            update = { it.setLift(lift.value) },
        )
    }
}

private class IconDepthView(context: Context, icon: ImageBitmap, private val layered: Boolean, private val cornerPercent: Int, onReady: (Boolean) -> Unit) :
    SurfaceView(context), SurfaceHolder.Callback {
    private val image = icon.asAndroidBitmap()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ready = onReady
    private var depthControl: SurfaceControl? = null
    private var depthMethod: java.lang.reflect.Method? = null
    private var lastDepth: Int? = null
    private var lift = 0f

    fun setLift(value: Float) {
        lift = value
        val control = depthControl ?: return
        val operation = depthMethod ?: return
        val depth = (lift.coerceIn(0f, 1.08f) * (if (layered) 14f else 24f) * resources.displayMetrics.density).roundToInt()
        if (lastDepth == depth) return
        runCatching {
            SurfaceControl.Transaction().use { transaction ->
                operation.invoke(null, control, transaction, depth)
                transaction.apply()
            }
            lastDepth = depth
        }.onFailure {
            Log.i("QuestIconDepth", "Depth transaction failed", it)
            depthControl = null
            ready(false)
        }
    }

    init {
        setZOrderOnTop(true)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        holder.setFixedSize(HOME_ICON_TEXTURE_SIZE, HOME_ICON_TEXTURE_SIZE)
        holder.addCallback(this)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isFocusable = false
        isClickable = false
    }

    override fun surfaceCreated(holder: SurfaceHolder) = Unit

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val depthSet = runCatching {
            val control = SurfaceView::class.java.getMethod("getSurfaceControl").invoke(this) as SurfaceControl
            val operation = Class.forName("horizonos.view.SurfaceControlExt").getMethod(
                "setPoseZPixels", SurfaceControl::class.java, SurfaceControl.Transaction::class.java,
                Int::class.javaPrimitiveType,
            )
            depthControl = control
            depthMethod = operation
            setLift(lift)
            depthControl != null
        }.onFailure { Log.i("QuestIconDepth", "Depth unavailable", it) }.getOrDefault(false)

        if (!depthSet) {
            ready(false)
            return
        }
        val rendered = runCatching {
            val canvas = holder.lockCanvas() ?: return@runCatching false
            try {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                val outline = android.graphics.Path().apply {
                    val radius = minOf(width, height) * cornerPercent / 100f
                    addRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, android.graphics.Path.Direction.CW)
                }
                canvas.clipPath(outline)
                canvas.drawBitmap(image, null, Rect(0, 0, width, height), paint)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
            true
        }.getOrDefault(false)
        Log.i("QuestIconDepth", "Depth transaction submitted; frame posted=$rendered")
        ready(rendered)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        depthControl = null
        lastDepth = null
    }
}
