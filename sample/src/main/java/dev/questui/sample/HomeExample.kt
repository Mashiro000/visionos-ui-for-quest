package dev.questui.sample

import android.content.ActivityNotFoundException
import android.icu.text.BreakIterator
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.os.Build
import android.os.VibrationEffect
import android.provider.Settings
import android.net.Uri
import dev.questui.QuestOrnamentToolbar
import dev.questui.QuestSlider
import dev.questui.sample.HomeMenuOption.*
import android.view.MotionEvent
import androidx.activity.compose.LocalActivity
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.LayerDrawable
import android.util.DisplayMetrics
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.hypot
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.launch
import java.text.Collator

internal const val HOME_MIDDLE_ROW_EXTRA_TRAVEL = .85f
private const val QUEST_VR_CATEGORY = "com.oculus.intent.category.VR"
internal const val HOME_ICON_TEXTURE_SIZE = 256
private val shellPackages = setOf("com.oculus.vrshell", "com.oculus.systemux", "com.android.systemui")

// Some Horizon utilities are updated through the store and lack the Android system flag.
private val horizonUtilities = setOf(
    "com.oculus.accountscenter", "com.oculus.helpcenter", "com.oculus.vrprivacycheckup",
    "com.meta.handseducationmodule",
)

internal data class LaunchableApp(
    val label: String,
    val icon: ImageBitmap,
    val iconLayers: AppIconLayers?,
    val component: ComponentName,
    val immersive: Boolean,
    val isSystem: Boolean,
    val fallbackInitialIcon: ImageBitmap? = null,
    val shortLabel: String = label.firstHomeLabelCharacters(),
) {
    fun launch(context: Context) {
        if (component.packageName == ANDROID_SETTINGS_PACKAGE) {
            if (openAndroidSettingsDetails(context)) return
            throw ActivityNotFoundException("Android Settings app info is unavailable")
        }
        val category = if (immersive) QUEST_VR_CATEGORY else Intent.CATEGORY_LAUNCHER
        context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(category)
            .setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
    }
}

internal data class AppIconLayers(val background: ImageBitmap, val foreground: ImageBitmap)

private fun Drawable.rasterIconLayer(inset: Int = -HOME_ICON_TEXTURE_SIZE / 4): ImageBitmap {
    val bitmap = Bitmap.createBitmap(HOME_ICON_TEXTURE_SIZE, HOME_ICON_TEXTURE_SIZE, Bitmap.Config.ARGB_8888)
    val original = copyBounds()
    try {
        // Adaptive icon layers extend outside the visible mask by default.
        setBounds(inset, inset, HOME_ICON_TEXTURE_SIZE - inset, HOME_ICON_TEXTURE_SIZE - inset)
        if (this is BitmapDrawable) setFilterBitmap(true)
        draw(Canvas(bitmap))
    } finally {
        bounds = original
    }
    return bitmap.asImageBitmap()
}

private fun Bitmap.visibleBounds(): Rect? {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    var left = width
    var top = height
    var right = 0
    var bottom = 0
    for (y in 0 until height) {
        for (x in 0 until width) {
            if (pixels[y * width + x] ushr 24 < 32) continue
            left = minOf(left, x)
            top = minOf(top, y)
            right = maxOf(right, x + 1)
            bottom = maxOf(bottom, y + 1)
        }
    }
    return if (left < right && top < bottom) Rect(left, top, right, bottom) else null
}

private fun Bitmap.fullLegacyIcon(): ImageBitmap {
    val dimension = HOME_ICON_TEXTURE_SIZE
    val source = this
    val bounds = source.visibleBounds() ?: return source.asImageBitmap()
    val width = bounds.width()
    val height = bounds.height()
    // Only trim excessive transparent padding when the visible artwork is crisp enough;
    // over-zooming small icons makes them blurry.
    if (minOf(width, height) < dimension * .42f || maxOf(width, height) >= dimension * .88f) {
        return source.asImageBitmap()
    }
    val scale = dimension.toFloat() / maxOf(width, height)
    val halfWidth = width * scale / 2f
    val halfHeight = height * scale / 2f
    val center = dimension / 2f
    val output = Bitmap.createBitmap(dimension, dimension, Bitmap.Config.ARGB_8888)
    Canvas(output).drawBitmap(
        source, bounds,
        RectF(center - halfWidth, center - halfHeight, center + halfWidth, center + halfHeight),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
    )
    return output.asImageBitmap()
}

private data class HomeIconArtwork(
    val image: ImageBitmap,
    val layers: AppIconLayers? = null,
    val fallbackInitial: ImageBitmap? = null,
)

private fun Drawable.squareArtwork(): Bitmap {
    val dimension = HOME_ICON_TEXTURE_SIZE
    val bitmap = Bitmap.createBitmap(dimension, dimension, Bitmap.Config.ARGB_8888)
    val previous = copyBounds()
    val sourceWidth = intrinsicWidth.coerceAtLeast(1)
    val sourceHeight = intrinsicHeight.coerceAtLeast(1)
    val scale = dimension.toFloat() / minOf(sourceWidth, sourceHeight)
    val width = (sourceWidth * scale).toInt()
    val height = (sourceHeight * scale).toInt()
    val left = (dimension - width) / 2
    val top = (dimension - height) / 2
    try {
        if (this is BitmapDrawable) setFilterBitmap(true)
        setBounds(left, top, left + width, top + height)
        draw(Canvas(bitmap))
    } finally {
        bounds = previous
    }
    return bitmap
}

private fun Bitmap.hasVisibleArtwork(): Boolean {
    var visible = 0
    var darkest = 255
    var brightest = 0
    var transparent = false
    for (y in 4 until height step 8) {
        for (x in 4 until width step 8) {
            val pixel = getPixel(x, y)
            if (pixel ushr 24 < 32) {
                transparent = true
                continue
            }
            val brightness = maxOf(pixel shr 16 and 255, pixel shr 8 and 255, pixel and 255)
            darkest = minOf(darkest, brightness)
            brightest = maxOf(brightest, brightness)
            visible++
        }
    }
    return visible >= 8 && (brightest - darkest >= 8 || (transparent && brightest > 0))
}

// Grayscale fingerprint of the stock Unity Android launcher icon (16 × 16).
private val unityPlaceholder = android.util.Base64.decode(
    "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAQEAAAAAAAAAAAAAAAADLlVVLgMAAAAAAAAAAAEaeNmVldl3GgEAAAAAAAAUsPSYHR2Y86sSAAAAAAAAHcvlxV5dwNe5GgAAAAAAAB3HeZHc1IZutBoAAAAAAAAdwUgLnpQKQq8aAAAAAAAAEV9EEZSLED9VEAAAAAAAAANYx6K4rJO0UAIAAAAAAAAAB0Cm3M2XOwcAAAAAAAAAAAAAEVZRDwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==",
    android.util.Base64.DEFAULT,
)

private fun Bitmap.isUnityPlaceholder(): Boolean {
    val sample = Bitmap.createScaledBitmap(this, 16, 16, true)
    var error = 0
    var matchingBrightPixels = 0
    for (index in unityPlaceholder.indices) {
        val pixel = sample.getPixel(index % 16, index / 16)
        val luma = ((pixel shr 16 and 255) * 30 + (pixel shr 8 and 255) * 59 + (pixel and 255) * 11) / 100
        val expected = unityPlaceholder[index].toInt() and 255
        error += kotlin.math.abs(luma - expected)
        if (expected > 100 && luma > 90) matchingBrightPixels++
    }
    return error <= unityPlaceholder.size * 9 && matchingBrightPixels >= 34
}

private fun loadHomeArtwork(
    resolve: android.content.pm.ResolveInfo,
    manager: android.content.pm.PackageManager,
    label: String,
    immersive: Boolean,
    systemApp: Boolean,
    otherLaunchers: List<android.content.pm.ResolveInfo>,
    fallbackCover: () -> HomeIconArtwork?,
): HomeIconArtwork {
    val info = resolve.activityInfo
    val resources = runCatching { manager.getResourcesForApplication(info.applicationInfo) }.getOrNull()
    fun resource(id: Int): Drawable? {
        if (id == 0 || resources == null) return null
        // Query default resolution first so mipmap-anydpi-v26 AdaptiveIconDrawable / VectorDrawable
        // is NEVER bypassed by a flat mipmap-xxxhdpi PNG!
        val primary = runCatching { resources.getDrawable(id, null) }.getOrNull()
        if (primary is AdaptiveIconDrawable) return primary
        val highDpi = runCatching { resources.getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null) }.getOrNull()
        if (highDpi is AdaptiveIconDrawable) return highDpi
        if (primary == null) return highDpi
        if (highDpi == null) return primary
        val primaryArea = primary.intrinsicWidth.toLong() * primary.intrinsicHeight.toLong()
        val highArea = highDpi.intrinsicWidth.toLong() * highDpi.intrinsicHeight.toLong()
        return if (highArea > primaryArea) highDpi else primary
    }

    fun namedResource(name: String, type: String): Drawable? =
        resource(resources?.getIdentifier(name, type, info.packageName) ?: 0)

    fun layeredArtwork(back: ImageBitmap, front: ImageBitmap): HomeIconArtwork {
        val bitmap = Bitmap.createBitmap(HOME_ICON_TEXTURE_SIZE, HOME_ICON_TEXTURE_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawBitmap(back.asAndroidBitmap(), 0f, 0f, null)
        canvas.drawBitmap(front.asAndroidBitmap(), 0f, 0f, null)
        return HomeIconArtwork(bitmap.asImageBitmap(), AppIconLayers(back, front))
    }

    fun systemIconLayers(background: Drawable, foreground: Drawable, foregroundRatio: Float): HomeIconArtwork? {
        val size = HOME_ICON_TEXTURE_SIZE
        val sourceInset = (size * (1f - foregroundRatio) / 2f).toInt()
        val foregroundTexture = foreground.rasterIconLayer(inset = sourceInset)
        val bitmap = foregroundTexture.asAndroidBitmap()
        val bounds = bitmap.visibleBounds() ?: return null
        val extent = maxOf(bounds.width(), bounds.height())
        // An opaque cover is already a complete icon and cannot be lifted as a glyph.
        if (extent >= size * .9f &&
            listOf(size / 8, size * 7 / 8).all { x ->
                listOf(size / 8, size * 7 / 8).all { y -> bitmap.getPixel(x, y) ushr 24 >= 224 }
            }
        ) return null
        val maxGlyphExtent = size * .54f
        val front = if (extent > maxGlyphExtent) {
            val adjustedRatio = foregroundRatio * maxGlyphExtent / extent
            foreground.rasterIconLayer(inset = (size * (1f - adjustedRatio) / 2f).toInt())
        } else foregroundTexture
        return layeredArtwork(background.rasterIconLayer(inset = 0), front)
    }

    if (info.packageName == "com.oculus.store") {
        // The adaptive foreground already contains orange artwork. Use the APK's
        // standalone bag vector so only the bag can leave the background.
        val background = namedResource("store_gradient", "drawable")
        val foreground = namedResource("store_icon", "drawable")
        if (background != null && foreground != null) {
            return layeredArtwork(background.rasterIconLayer(inset = 0), foreground.rasterIconLayer(inset = 0))
        }
    }

    if (info.packageName == "com.oculus.helpcenter") {
        // The APK's splash icon uses a 48 dp background and a 24 dp glyph.
        val background = namedResource("help_center_gradient", "drawable")
        val foreground = namedResource("help_center_icon", "drawable")
        if (background != null && foreground != null) {
            return layeredArtwork(background.rasterIconLayer(inset = 0),
                foreground.rasterIconLayer(inset = HOME_ICON_TEXTURE_SIZE / 4))
        }
    }

    val defaultIconState = manager.defaultActivityIcon.constantState
    val candidates = sequence<Drawable?> {
        // ResolveInfo.loadIcon may silently return Android's default app icon.
        if (info.packageName == "com.oculus.store") yield(namedResource("ic_launcher", "mipmap"))
        yield(resource(resolve.iconResource))
        yield(resource(info.icon))
        yield(resource(info.applicationInfo.icon))
        yield(runCatching { manager.getApplicationIcon(info.applicationInfo) }.getOrNull()
            ?.takeUnless { it.constantState == defaultIconState })
        yield(runCatching { resolve.loadIcon(manager) }.getOrNull()
            ?.takeUnless { it.constantState == defaultIconState })
        yield(namedResource("ic_launcher", "mipmap"))
        yield(namedResource("ic_launcher_round", "mipmap"))
        for (other in otherLaunchers) {
            yield(resource(other.iconResource))
            yield(resource(other.activityInfo.icon))
            yield(resource(other.activityInfo.banner))
            yield(resource(other.activityInfo.logo))
        }
        if (immersive) {
            yield(namedResource("app_icon", "mipmap"))
            yield(namedResource("icon", "drawable"))
            yield(namedResource("app_banner", "drawable"))
            yield(namedResource("launcher_banner", "drawable"))
        }
        yield(resource(info.banner))
        yield(resource(info.applicationInfo.banner))
        yield(resource(info.logo))
        yield(resource(info.applicationInfo.logo))
    }
    var firstFlatIcon: HomeIconArtwork? = null
    for (drawable in candidates.filterNotNull()) {
        if (drawable.constantState == defaultIconState) continue
        if (firstFlatIcon != null && drawable !is AdaptiveIconDrawable &&
            !(systemApp && drawable is LayerDrawable)) continue
        val bitmap = drawable.squareArtwork()
        if (!bitmap.hasVisibleArtwork() ||
            bitmap.isUnityPlaceholder() || bitmap.matchesStockEngineArtwork()) continue
        if (systemApp && drawable is LayerDrawable && drawable.numberOfLayers == 2) {
            val foregroundWidth = drawable.getLayerWidth(1)
            val backgroundWidth = drawable.getLayerWidth(0)
            val ratio = if (foregroundWidth > 0 && backgroundWidth > 0) {
                (foregroundWidth.toFloat() / backgroundWidth).coerceIn(.1f, 1f)
            } else 1f
            systemIconLayers(drawable.getDrawable(0), drawable.getDrawable(1), ratio)?.let { return it }
        }
        if (drawable is AdaptiveIconDrawable) {
            val background = drawable.background
            val foreground = drawable.foreground
            if (background != null && foreground != null) {
                val fgZero = foreground.rasterIconLayer(inset = 0).asAndroidBitmap()
                if (fgZero.isUnityPlaceholder() || fgZero.matchesStockEngineArtwork()) continue
                if (info.packageName == "com.oculus.store") return HomeIconArtwork(bitmap.asImageBitmap())
                if (systemApp) {
                    systemIconLayers(background, foreground, foregroundRatio = 1f)?.let { return it }
                }
                val front = foreground.rasterIconLayer()
                val frontBmp = front.asAndroidBitmap()
                if (frontBmp.isUnityPlaceholder() || frontBmp.matchesStockEngineArtwork()) continue
                return HomeIconArtwork(bitmap.asImageBitmap(), AppIconLayers(background.rasterIconLayer(), front))
            }
        }
        if (firstFlatIcon == null) {
            firstFlatIcon = HomeIconArtwork(if (systemApp) bitmap.asImageBitmap() else bitmap.fullLegacyIcon())
        }
    }
    firstFlatIcon?.let { return it }
    fallbackCover()?.let { return it }

    // Never allow a transparent icon: build both a guaranteed opaque Android default
    // and a clean initial-letter fallback so the Settings toggle switches instantly.
    val initialFallback = createInitialIcon(label)
    val androidDefault = manager.defaultActivityIcon
    val defaultBitmap = androidDefault.squareArtwork()
    val safeDefault = if (defaultBitmap.hasVisibleArtwork()) {
        if (androidDefault is AdaptiveIconDrawable) {
            val bg = androidDefault.background
            val fg = androidDefault.foreground
            if (bg != null && fg != null) {
                HomeIconArtwork(defaultBitmap.asImageBitmap(), AppIconLayers(bg.rasterIconLayer(), fg.rasterIconLayer()), initialFallback)
            } else HomeIconArtwork(defaultBitmap.asImageBitmap(), null, initialFallback)
        } else HomeIconArtwork(defaultBitmap.asImageBitmap(), null, initialFallback)
    } else {
        HomeIconArtwork(createAndroidBadgeFallback(), null, initialFallback)
    }
    return safeDefault
}

private fun createInitialIcon(label: String): ImageBitmap {
    val size = HOME_ICON_TEXTURE_SIZE
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val hue = (label.hashCode().toUInt() % 360u).toFloat()
    val topColor = android.graphics.Color.HSVToColor(floatArrayOf(hue, .46f, .62f))
    val bottomColor = android.graphics.Color.HSVToColor(floatArrayOf((hue + 18f) % 360f, .54f, .38f))
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(0f, 0f, 0f, size.toFloat(), topColor, bottomColor, android.graphics.Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = size * .46f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val initial = label.trim().take(1).uppercase().ifEmpty { "?" }
    canvas.drawText(initial, size / 2f, size / 2f - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)
    return bitmap.asImageBitmap()
}

private fun createAndroidBadgeFallback(): ImageBitmap {
    val size = HOME_ICON_TEXTURE_SIZE
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            android.graphics.Color.rgb(61, 220, 132),
            android.graphics.Color.rgb(34, 158, 92),
            android.graphics.Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = size * .045f
        strokeCap = Paint.Cap.ROUND
    }
    // Simple Android robot head silhouette
    val headRect = RectF(size * .25f, size * .36f, size * .75f, size * .86f)
    canvas.drawArc(headRect, 180f, 180f, true, white)
    canvas.drawLine(size * .36f, size * .40f, size * .29f, size * .27f, stroke)
    canvas.drawLine(size * .64f, size * .40f, size * .71f, size * .27f, stroke)
    val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(34, 158, 92) }
    canvas.drawCircle(size * .40f, size * .52f, size * .034f, eyePaint)
    canvas.drawCircle(size * .60f, size * .52f, size * .034f, eyePaint)
    return bitmap.asImageBitmap()
}

private fun loadBundledStoreArtwork(context: Context, packageName: String): HomeIconArtwork? {
    fun decode(name: String): ImageBitmap? = runCatching {
        context.assets.open("store_artwork/$packageName/$name.png").use {
            BitmapFactory.decodeStream(it)?.asImageBitmap()
        }
    }.getOrNull()

    val icon = decode("icon") ?: return null
    val foreground = decode("foreground")
    val background = decode("background")
    val layers = if (foreground != null && background != null) AppIconLayers(background, foreground) else null
    android.util.Log.d("QuestStoreArtwork", "Loaded bundled ${if (layers == null) "cover" else "spatial layers"} for $packageName")
    return HomeIconArtwork(icon, layers)
}

private fun loadPublicStoreCover(context: Context, packageName: String): HomeIconArtwork? = runCatching {
    context.assets.open("store_artwork/catalog/$packageName.webp").use { stream ->
        BitmapFactory.decodeStream(stream)?.let { HomeIconArtwork(it.asImageBitmap()) }
    }
}.getOrNull()

internal enum class HomeFilter(val icon: Int) {
    ALL(R.drawable.example_extra_1),
    IMMERSIVE(R.drawable.home_tab_immersive),
    ANDROID(R.drawable.home_tab_android),
    QUEST(R.drawable.home_tab_system),
}

@Suppress("DEPRECATION")
internal fun installedApps(context: Context): List<LaunchableApp> {
    val manager = context.packageManager
    val entries = linkedMapOf<String, LaunchableApp>()
    val launchers = listOf(QUEST_VR_CATEGORY, Intent.CATEGORY_LAUNCHER).map { category ->
        manager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
    }
    val launchersByPackage = launchers.flatten().filter { it.activityInfo?.exported == true }
        .groupBy { it.activityInfo.packageName }
    launchers.forEachIndexed { index, results ->
        val immersive = index == 0
        for (result in results) {
            val info = result.activityInfo ?: continue
            val isAndroidSettings = info.packageName == ANDROID_SETTINGS_PACKAGE
            // Its launcher Activity is private on Horizon OS. The app-info intent is public.
            if ((!info.exported && !isAndroidSettings) || !info.enabled || !info.applicationInfo.enabled ||
                info.packageName == context.packageName || info.packageName in shellPackages || info.packageName in entries) continue
            val rawAppLabel = runCatching { manager.getApplicationLabel(info.applicationInfo).toString().trim() }
                .getOrNull().orEmpty()
            val rawActivityLabel = runCatching { result.loadLabel(manager).toString().trim() }
                .getOrNull().orEmpty()
            val launcherActivityLabel = launchersByPackage[info.packageName].orEmpty()
                .firstOrNull { it !== result }
                ?.let { runCatching { it.loadLabel(manager).toString().trim() }.getOrNull() }
                .orEmpty()
            fun String.isHumanLabel(): Boolean =
                isNotBlank() && this != info.packageName && !contains('.') && !endsWith("Activity")
            val applicationLabel = when {
                rawAppLabel.isHumanLabel() -> rawAppLabel
                launcherActivityLabel.isHumanLabel() -> launcherActivityLabel
                rawActivityLabel.isHumanLabel() -> rawActivityLabel
                rawAppLabel.isNotBlank() -> rawAppLabel
                rawActivityLabel.isNotBlank() -> rawActivityLabel
                else -> info.packageName
            }
            val label = if (isAndroidSettings && !applicationLabel.startsWith("Android", ignoreCase = true)) {
                "Android · $applicationLabel"
            } else applicationLabel
            val systemApp = info.packageName in horizonUtilities ||
                (info.applicationInfo.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
            val artwork = loadBundledStoreArtwork(context, info.packageName)
                ?: if (immersive && !systemApp) loadPublicStoreCover(context, info.packageName) else null
            val alternateLaunchers = launchersByPackage[info.packageName].orEmpty().filter { it !== result }
            val resolvedArtwork = artwork ?: loadHomeArtwork(result, manager, label, immersive, systemApp, alternateLaunchers) {
                loadPublicStoreCover(context, info.packageName)
            }
            entries[info.packageName] = LaunchableApp(
                label,
                resolvedArtwork.image,
                resolvedArtwork.layers,
                ComponentName(info.packageName, info.name),
                immersive,
                systemApp,
                resolvedArtwork.fallbackInitial,
            )
        }
    }
    val collator = Collator.getInstance()
    return entries.values.sortedWith { a, b -> collator.compare(a.label, b.label) }
}

