package dev.questui.sample

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.icu.text.BreakIterator
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.questui.QuestMenuGlassStyle
import dev.questui.QuestOrnamentToolbar
import dev.questui.QuestPageControl
import dev.questui.QuestSlider
import dev.questui.LocalQuestMenuGlassStyle
import dev.questui.sample.HomeMenuOption.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.Collator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class HomeIconReturn(
    val item: HomeGridItem,
    val centerInWindow: Offset,
    val folderDrop: HomeFolderDrop? = null,
)

private class HomeFolderDrop(
    val target: HomeGridItem,
    val incoming: LaunchableApp,
    val centerOffset: Offset,
    val scale: Float,
) {
    val progress = Animatable(0f)
    var saved = false
}

private fun AppIconLayers.flatten(): ImageBitmap {
    val dimension = HOME_ICON_TEXTURE_SIZE
    val bitmap = Bitmap.createBitmap(dimension, dimension, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    for (layer in listOf(background, foreground)) {
        val scale = dimension.toFloat() / maxOf(layer.width, layer.height)
        val insetX = (dimension - layer.width * scale) / 2f
        val insetY = (dimension - layer.height * scale) / 2f
        val bounds = RectF(insetX, insetY, dimension - insetX, dimension - insetY)
        canvas.drawBitmap(layer.asAndroidBitmap(), null, bounds, paint)
    }
    return bitmap.asImageBitmap()
}

internal fun String.firstHomeLabelCharacters(): String {
    if (length <= 24) return this
    val boundaries = BreakIterator.getCharacterInstance()
    boundaries.setText(this)
    repeat(24) { if (boundaries.next() == BreakIterator.DONE) return this }
    return substring(0, boundaries.current())
}

@Composable
internal fun HomeExample(l: Language, appearance: Appearance) {
    val context = LocalContext.current
    val view = LocalView.current
    val window = LocalActivity.current as? HomeScreenExampleWindow
    val iconBounds = remember { mutableMapOf<ComponentName, ComposeRect>() }
    val hoveredIconState = remember { mutableStateOf<ComponentName?>(null) }
    val folderIconBounds = remember { mutableMapOf<ComponentName, ComposeRect>() }
    val folderHoveredIconState = remember { mutableStateOf<ComponentName?>(null) }
    var hapticFeedbackEnabled by remember {
        mutableStateOf(
            Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0,
        )
    }
    SideEffect { HomeAppCatalog.start(context) }
    val installed by HomeAppCatalog.apps.collectAsState()
    val settings = rememberHomeMenuSettings()
    val showSystemApps = settings.enabled(SYSTEM_APPS)
    val showQuickDebug = settings.enabled(QUICK_TUNING)
    val railOpacity = settings[RAIL_OPACITY]
    val blurPercent = settings[BLUR]
    val stereoEnabled = settings.enabled(STEREO)
    val disparityPercent = settings[DISPARITY]
    val ringStaggerMs = settings[RING_STAGGER_MS]
    val useInitialFallback = settings.enabled(INITIAL_FALLBACK_ICON)
    val cornerPercent = settings[ICON_ROUNDING]
    val pageOverlap = settings[PAGE_OVERLAP]
    val iconSizePercent = settings[ICON_SIZE]
    val labelSizeSp = settings[LABEL_SIZE]
    val retreatDelayPercent = settings[RETREAT_DELAY]
    val fadeTravelPercent = settings[FADE_TRAVEL]
    val verticalPaging = settings.enabled(VERTICAL_PAGING)
    var quickDebug by rememberSaveable { mutableStateOf(false) }
    var sizeTuning by rememberSaveable { mutableStateOf(true) }
    var spatialDebugToolbar by remember { mutableStateOf(false) }

    var filter by rememberSaveable { mutableStateOf(HomeFilter.ALL) }
    var displayedFilter by rememberSaveable { mutableStateOf(HomeFilter.ALL) }
    val visibleFilters = HomeFilter.entries
    val labels = visibleFilters.map { tab ->
        when (tab) {
            HomeFilter.ALL -> l("All apps", "全部应用")
            HomeFilter.IMMERSIVE -> l("VR apps", "VR 应用")
            HomeFilter.ANDROID -> l("2D apps", "2D 应用")
            HomeFilter.QUEST -> l("Quest apps", "Quest 应用")
        }
    } + l("Settings", "设置")

    val layoutRevision by HomeLayoutStore.revision.collectAsState()
    val itemsByFilter = remember(installed, showSystemApps, layoutRevision) {
        val all = installed.orEmpty()
        HomeFilter.entries.associateWith { category ->
            val raw = when (category) {
                HomeFilter.ALL -> all.filter { showSystemApps || !it.isSystem }
                HomeFilter.QUEST -> all.filter { it.isSystem }
                HomeFilter.IMMERSIVE -> all.filter { (showSystemApps || !it.isSystem) && it.immersive }
                HomeFilter.ANDROID -> all.filter { (showSystemApps || !it.isSystem) && !it.immersive }
            }
            HomeLayoutStore.applyLayout(context, category.name, raw)
        }
    }

    val iconOrder = HomeIconOrder.entries[settings[ICON_ORDER]]
    var usageRefresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        usageRefresh++
        onPauseOrDispose {}
    }
    val useUsageSort = iconOrder == HomeIconOrder.USAGE
    val usageDuration by produceState(emptyMap<String, Long>(), useUsageSort, usageRefresh) {
        if (useUsageSort) {
            value = withContext(Dispatchers.IO) { queryUsageDurationByPackage(context, HomeUsageWindowDays) }
        }
    }

    val layoutLocked = settings.enabled(LOCK_LAYOUT)
    val showDropGuides = settings.enabled(SHOW_DROP_GUIDES) && !layoutLocked
    val canReorderDesktop = iconOrder == HomeIconOrder.MANUAL
    val currentItems = itemsByFilter[displayedFilter].orEmpty()
    val pages = remember(currentItems, iconOrder, canReorderDesktop, useUsageSort, usageDuration) {
        val byName = compareBy<HomeGridItem, String>(Collator.getInstance()) { it.label }
        val ordered = if (canReorderDesktop) currentItems else when (iconOrder) {
            HomeIconOrder.MANUAL -> currentItems
            HomeIconOrder.NAME_ASCENDING -> currentItems.sortedWith(byName)
            HomeIconOrder.NAME_DESCENDING -> currentItems.sortedWith(byName.reversed())
            HomeIconOrder.FOLDERS_FIRST ->
                currentItems.sortedWith(compareBy<HomeGridItem> { it !is HomeGridItem.Folder }.then(byName))
            HomeIconOrder.USAGE -> if (useUsageSort && usageDuration.isNotEmpty()) {
                val itemUsage = currentItems.associateWith { item ->
                    when (item) {
                        is HomeGridItem.App -> usageDuration[item.app.component.packageName] ?: 0L
                        is HomeGridItem.Folder -> item.apps.distinctBy { it.component.packageName }
                            .sumOf { usageDuration[it.component.packageName] ?: 0L }
                    }
                }
                currentItems.sortedByDescending { itemUsage.getValue(it) }
            } else currentItems
        }
        ordered.chunked(13)
    }

    val pager = rememberPagerState { pages.size.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var entranceCycle by remember { mutableIntStateOf(0) }

    var editMode by rememberSaveable { mutableStateOf(false) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var openFolderAnchorBounds by remember { mutableStateOf<ComposeRect?>(null) }
    var folderGridTopInWindow by remember { mutableStateOf<Float?>(null) }
    var draggedItem by remember { mutableStateOf<HomeGridItem?>(null) }
    var dragPointerWindow by remember { mutableStateOf(Offset.Zero) }
    var mergeCandidateId by remember { mutableStateOf<String?>(null) }
    var mergeReadyId by remember { mutableStateOf<String?>(null) }
    var swapCandidateId by remember { mutableStateOf<String?>(null) }
    var returningIcon by remember { mutableStateOf<HomeIconReturn?>(null) }
    var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }
    var lastReorderAtMs by remember { mutableLongStateOf(0L) }
    var rootOffsetInWindow by remember { mutableStateOf(Offset.Zero) }
    var pagerBoxOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    val settledSlotCenterX = remember { FloatArray(13) { Float.NaN } }
    val settledSlotCenterY = remember { FloatArray(13) { Float.NaN } }
    var settledLabelBaselineFromIconBottom by remember { mutableFloatStateOf(0f) }
    val itemWindowBounds = remember { mutableStateMapOf<String, ComposeRect>() }
    val onDragMoveRef = remember { mutableStateOf<(HomeGridItem, Offset) -> Unit>({ _, _ -> }) }
    val onDragEndRef = remember { mutableStateOf<() -> Unit>({}) }

    val openFolder = remember(openFolderId, currentItems) {
        openFolderId?.let { fid ->
            currentItems.firstOrNull { it is HomeGridItem.Folder && it.folderId == fid } as? HomeGridItem.Folder
        }
    }
    LaunchedEffect(openFolderId, openFolder) {
        if (openFolderId != null && openFolder == null) openFolderId = null
    }
    LaunchedEffect(filter, iconOrder, layoutLocked) {
        openFolderId = null
        if (layoutLocked) editMode = false
        draggedItem = null
        mergeCandidateId = null
        mergeReadyId = null
        swapCandidateId = null
        returningIcon = null
    }
    LaunchedEffect(currentItems, returningIcon) {
        val landing = returningIcon
        if (landing?.folderDrop?.saved == true && currentItems.none { it.id == landing.item.id }) {
            returningIcon = null
        }
    }
    LaunchedEffect(mergeCandidateId, draggedItem?.id) {
        val candidate = mergeCandidateId
        if (candidate != null && draggedItem is HomeGridItem.App && candidate != draggedItem?.id) {
            delay(110L)
            mergeReadyId = candidate
        } else {
            mergeReadyId = null
        }
    }
    LaunchedEffect(swapCandidateId, draggedItem?.id, mergeCandidateId, mergeReadyId) {
        val target = swapCandidateId
        val dragging = draggedItem
        if (target == null || dragging == null || target == dragging.id ||
            mergeCandidateId != null || mergeReadyId != null
        ) return@LaunchedEffect
        val dwellMs = if (dragging is HomeGridItem.App) 360L else 180L
        delay(dwellMs)
        val now = SystemClock.uptimeMillis()
        if (draggedItem?.id == dragging.id &&
            swapCandidateId == target &&
            mergeCandidateId == null &&
            mergeReadyId == null &&
            now - lastReorderAtMs > 280L
        ) {
            lastReorderAtMs = now
            HomeLayoutStore.reorder(context, displayedFilter.name, currentItems, dragging.id, target)
            swapCandidateId = null
        }
    }

    val editFloatTransition = rememberInfiniteTransition(label = "EditFloat")
    val editPhase by editFloatTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "EditFloatPhase",
    )

    val folderBackdropProgress by animateFloatAsState(
        targetValue = if (openFolder != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "FolderBackdrop",
    )
    val railVisibleAlpha by animateFloatAsState(
        targetValue = if (editMode || openFolder != null) 0f else 1f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "RailAlpha",
    )

    var actionMenuApp by remember { mutableStateOf<LaunchableApp?>(null) }
    val homeHazeState = remember { HazeState() }
    val openAppMenu: (LaunchableApp) -> Unit = { app -> actionMenuApp = app }
    val performUninstallApp: (LaunchableApp) -> Unit = { app ->
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.component.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            scope.launch { snackbar.showSnackbar(l("Unable to uninstall app", "无法卸载该应用")) }
        }
    }
    val launchApp: (LaunchableApp) -> Unit = { app ->
        try {
            launchAppWithPreset(context, app)
        } catch (_: ActivityNotFoundException) {
            HomeAppCatalog.refresh()
            scope.launch { snackbar.showSnackbar(l("App could not open", "无法打开应用")) }
        } catch (_: SecurityException) {
            scope.launch { snackbar.showSnackbar(l("App could not open", "无法打开应用")) }
        }
    }

    DisposableEffect(lifecycleOwner) {
        var stopped = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> stopped = true
                Lifecycle.Event.ON_START -> {
                    hapticFeedbackEnabled = Settings.System.getInt(
                        context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1,
                    ) != 0
                    if (stopped) {
                        stopped = false
                        entranceCycle++
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(showSystemApps) { pager.scrollToPage(0) }
    LaunchedEffect(filter, pages.size) {
        if (pager.currentPage >= pages.size) pager.scrollToPage(0)
    }

    CompositionLocalProvider(
        LocalQuestMenuGlassStyle provides QuestMenuGlassStyle(baseColor = appearance.tint),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .onGloballyPositioned { coords -> rootOffsetInWindow = coords.positionInWindow() }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val dragging = draggedItem
                            if (dragging != null) {
                                val pressedChange = event.changes.firstOrNull { it.pressed }
                                if (pressedChange != null) {
                                    onDragMoveRef.value(dragging, rootOffsetInWindow + pressedChange.position)
                                    event.changes.forEach { it.consume() }
                                } else if (
                                    event.type == PointerEventType.Release ||
                                    event.changes.any { it.changedToUpIgnoreConsumed() }
                                ) {
                                    event.changes.forEach { it.consume() }
                                    onDragEndRef.value()
                                }
                            }
                        }
                    }
                },
        ) {
            val reserved = CollapsedRailWidth
            val gridViewport = maxWidth.coerceAtMost(1280.dp)
            val width = (gridViewport - reserved * 2 - 36.dp).coerceIn(150.dp, 1200.dp)
            val baseCell = width / 5
            val baseRowHeight = (maxHeight * .285f).coerceIn(82.dp, 208.dp)
            val toolbarSpace = when {
                !showQuickDebug -> 0.dp
                spatialDebugToolbar -> ExampleToolbarHeight / 2
                else -> ExampleToolbarHeight
            }
            val pageControlHeight = 32.dp
            val pagerHeight = (maxHeight - toolbarSpace - pageControlHeight).coerceAtLeast(1.dp)
            val cell = baseCell * (settings[COLUMN_SPACING] / 100f)
            val rowHeight = (baseRowHeight * (settings[ROW_SPACING] / 100f)).coerceAtMost(pagerHeight / 3)
            val maxIconSize = (baseCell * .68f).coerceIn(24.dp, 136.dp).coerceAtMost(baseRowHeight - 42.dp)
            val iconSize = (maxIconSize * (iconSizePercent / 100f)).coerceAtMost(
                minOf(cell - 4.dp, rowHeight - (labelSizeSp + 12).dp).coerceAtLeast(1.dp),
            )
            val labelGap = 8.dp
            val labelWidth = cell - 8.dp
            val labelFontSize = labelSizeSp.sp
            val labelLineHeight = (labelSizeSp + 4).sp
            val density = LocalDensity.current
            val cellPx = with(density) { cell.toPx() }
            val iconPx = with(density) { iconSize.toPx() }
            val labelGapPx = with(density) { labelGap.toPx() }
            val labelSizePx = with(density) { labelFontSize.toPx() }
            val labelWidthPx = with(density) { labelWidth.toPx() }
            val labelLineHeightPx = with(density) { labelLineHeight.toPx() }
            val rowHeightPx = with(density) { rowHeight.toPx() }
            val labelHeight = with(density) { labelLineHeight.toDp() }
            val verticalOverlap = (rowHeight - iconSize - labelGap - labelHeight).coerceAtLeast(0.dp)
            val featherWidthPx = iconPx * .396f
            val maxDisparityPx = with(density) { 8.dp.toPx() }
            val maxBlurPx = with(density) { (.22f * blurPercent).dp.toPx() }
            val entranceMaxBlurPx = with(density) { 18.dp.toPx() }
            val blurCache = remember { HashMap<Int, BlurEffect>(16) }
            fun cachedBlur(px: Float): BlurEffect? {
                if (px < 1.5f) return null
                val bucket = ((px / 2f).toInt().coerceAtLeast(1) * 2).coerceAtMost(32)
                return blurCache.getOrPut(bucket) { BlurEffect(bucket.toFloat(), bucket.toFloat(), TileMode.Decal) }
            }

            val entranceSlots = remember { List(13) { Animatable(0f) } }
            val exitSlots = remember { List(13) { Animatable(0f) } }
            var exitingItems by remember { mutableStateOf<List<HomeGridItem>>(emptyList()) }
            var entranceActive by remember { mutableStateOf(false) }
            var overlayReady by remember { mutableStateOf(false) }
            val hasApps = installed != null && pages.isNotEmpty()

            fun slotDistance(slot: Int): Float {
                val r = when {
                    slot < 4 -> 0
                    slot < 9 -> 1
                    else -> 2
                }
                val c = when (r) {
                    0 -> slot
                    1 -> slot - 4
                    else -> slot - 9
                }
                val s = if (r == 1) 5 else 4
                val dx = (c + .5f) - (s / 2f)
                val dy = (r - 1).toFloat()
                return hypot(dx, dy * 1.12f)
            }

            LaunchedEffect(entranceCycle, filter, installed != null) {
                if (installed == null) {
                    entranceActive = false
                    exitingItems = emptyList()
                    entranceSlots.forEach { it.snapTo(1f) }
                    exitSlots.forEach { it.snapTo(0f) }
                    displayedFilter = filter
                    return@LaunchedEffect
                }
                entranceActive = true
                val isCategorySwitch = filter != displayedFilter
                if (isCategorySwitch) {
                    val outgoing = pages.getOrNull(pager.currentPage).orEmpty()
                    entranceSlots.forEach { it.snapTo(0f) }
                    exitSlots.forEach { it.snapTo(1f) }
                    exitingItems = outgoing
                    displayedFilter = filter
                    if (pager.currentPage != 0) pager.scrollToPage(0)
                } else {
                    exitingItems = emptyList()
                    exitSlots.forEach { it.snapTo(0f) }
                    entranceSlots.forEach { it.snapTo(0f) }
                }

                if (stereoEnabled && supportsHomeStereoRetreat) {
                    withTimeoutOrNull(180L) {
                        snapshotFlow { overlayReady }.first { it }
                    }
                } else {
                    withFrameNanos { }
                    withFrameNanos { }
                }

                val exitJobs = if (isCategorySwitch && exitingItems.isNotEmpty()) {
                    List(13) { slot ->
                        val dist = slotDistance(slot)
                        launch {
                            delay((dist * (ringStaggerMs * .22f)).toLong())
                            exitSlots[slot].animateTo(
                                0f,
                                animationSpec = tween(durationMillis = 140, easing = FastOutLinearInEasing),
                            )
                        }
                    }
                } else emptyList()

                if (isCategorySwitch && exitJobs.isNotEmpty()) {
                    exitJobs.forEach { it.join() }
                    exitingItems = emptyList()
                }

                val baseEnterDelay = if (isCategorySwitch) 0L else 20L
                val enterJobs = List(13) { slot ->
                    val dist = slotDistance(slot)
                    launch {
                        delay(baseEnterDelay + (dist * ringStaggerMs.toFloat()).toLong())
                        entranceSlots[slot].animateTo(
                            1f,
                            animationSpec = spring(dampingRatio = .78f, stiffness = 260f),
                        )
                    }
                }
                enterJobs.forEach { it.join() }
                entranceActive = false
            }

            val isFolderBackdropActive = openFolder != null || folderBackdropProgress > 0.005f
            val stereoFolderBackdrop = stereoEnabled && supportsHomeStereoRetreat && hasApps &&
                !editMode && draggedItem == null && isFolderBackdropActive
            val overlayActive = stereoEnabled && supportsHomeStereoRetreat && hasApps &&
                !editMode && draggedItem == null &&
                (pager.isScrollInProgress || entranceActive || isFolderBackdropActive)
            val overlayAnimating = overlayActive && (
                pager.isScrollInProgress ||
                    entranceActive ||
                    (folderBackdropProgress > 0.001f && folderBackdropProgress < 0.999f)
                )
            LaunchedEffect(overlayActive) {
                if (!overlayActive) overlayReady = false
            }
            LaunchedEffect(pager.isScrollInProgress, entranceActive, openFolder != null) {
                if (pager.isScrollInProgress || entranceActive || openFolder != null) {
                    hoveredIconState.value = null
                }
                if (openFolder == null) {
                    folderHoveredIconState.value = null
                    folderIconBounds.clear()
                }
            }

            DisposableEffect(window, view, pager) {
                fun triggerHoverHaptic(event: MotionEvent) {
                    if (!hapticFeedbackEnabled) return
                    @Suppress("DEPRECATION")
                    val vibrator = event.device?.let {
                        if (Build.VERSION.SDK_INT >= 31) it.vibratorManager.defaultVibrator else it.vibrator
                    }
                    if (vibrator?.hasVibrator() == true) {
                        val sent = runCatching {
                            vibrator.vibrate(VibrationEffect.createOneShot(24, 120))
                        }.isSuccess
                        if (!sent) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    } else {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
                window?.onIconHoverEvent = { event ->
                    val point = Offset(event.x, event.y)
                    if (openFolderId != null) {
                        if (hoveredIconState.value != null) hoveredIconState.value = null
                        val hit = if (event.actionMasked == MotionEvent.ACTION_HOVER_EXIT) null else {
                            folderIconBounds.entries.lastOrNull { (_, bounds) ->
                                val radius = minOf(bounds.width, bounds.height) / 2f
                                bounds.contains(point) && (point - bounds.center).getDistanceSquared() <= radius * radius
                            }?.key
                        }
                        if (hit != folderHoveredIconState.value) {
                            folderHoveredIconState.value = hit
                            if (hit != null) triggerHoverHaptic(event)
                        }
                    } else if (pager.isScrollInProgress || entranceActive) {
                        if (hoveredIconState.value != null) hoveredIconState.value = null
                    } else {
                        val hit = if (event.actionMasked == MotionEvent.ACTION_HOVER_EXIT) null else {
                            iconBounds.entries.lastOrNull { (_, bounds) ->
                                val radius = minOf(bounds.width, bounds.height) / 2f
                                bounds.contains(point) && (point - bounds.center).getDistanceSquared() <= radius * radius
                            }?.key
                        }
                        if (hit != hoveredIconState.value) {
                            hoveredIconState.value = hit
                            if (hit != null) triggerHoverHaptic(event)
                        }
                    }
                }
                onDispose { window?.onIconHoverEvent = null }
            }

            fun rowOffsetPx(rowIndex: Int, pageOffset: Float): Float =
                if (!verticalPaging && rowIndex == 1) pageOffset * cellPx * HOME_MIDDLE_ROW_EXTRA_TRAVEL else 0f

            fun computeTileVisuals(
                page: Int,
                rowIndex: Int,
                columnIndex: Int,
                slots: Int,
                viewport: Float,
                moving: Boolean,
                out: TileVisuals,
            ) {
                val slotIndex = when (rowIndex) {
                    0 -> columnIndex
                    1 -> 4 + columnIndex
                    else -> 9 + columnIndex
                }
                val gridDx = (columnIndex + .5f) - (slots / 2f)
                val gridDy = (rowIndex - 1).toFloat()
                val radialDistance = hypot(gridDx, gridDy * 1.12f)
                val pageOffset = page - pager.currentPage - pager.currentPageOffsetFraction
                val pageShift = pageOffset * (viewport + pager.layoutInfo.pageSpacing)
                val center = if (verticalPaging) {
                    (rowIndex + .5f) * rowHeightPx - (labelGapPx + labelLineHeightPx) / 2f + pageShift
                } else {
                    viewport / 2f + gridDx * cellPx + pageShift + rowOffsetPx(rowIndex, pageOffset)
                }
                val farEdge = viewport - center
                val middleEnd = viewport * if (verticalPaging) .05f else .10f
                val outerEnd = if (verticalPaging) middleEnd else viewport * .20f
                val delayPx = minOf(viewport * retreatDelayPercent / 100f, middleEnd)
                val verticalRest = (rowHeightPx - labelGapPx - labelLineHeightPx) / 2f
                val middleRest = if (verticalPaging) verticalRest else (viewport - 4f * cellPx) / 2f
                val outerRest = if (verticalPaging) verticalRest else (viewport - 3f * cellPx) / 2f
                val originalTravel = minOf(
                    viewport * .10f, middleRest - middleEnd, outerRest - outerEnd,
                ).coerceAtLeast(1f)
                val middleStart = middleEnd - delayPx + originalTravel
                val incoming = page != pager.settledPage
                val requestedTravel = viewport * fadeTravelPercent / 100f
                val entryEnd = middleEnd - delayPx
                val travel = if (incoming) {
                    minOf(requestedTravel, (middleRest - entryEnd).coerceAtLeast(0f))
                } else requestedTravel
                val start = when {
                    incoming -> entryEnd + travel
                    rowIndex == 1 -> middleStart
                    else -> outerEnd - delayPx + originalTravel
                }
                val edge = if (moving) {
                    val distance = minOf(center, farEdge)
                    if (travel == 0f) {
                        if (distance < start) 1f else 0f
                    } else {
                        val fadeProgress = (start - distance) / travel
                        val boundaryProgress = 1f - distance /
                            minOf(featherWidthPx, start.coerceAtLeast(1f))
                        maxOf(fadeProgress, boundaryProgress).coerceIn(0f, 1f)
                    }
                } else 0f
                val fade = edge * edge * (3f - 2f * edge)

                val e = if (page == pager.currentPage && slotIndex in entranceSlots.indices) entranceSlots[slotIndex].value else 1f
                val inv = 1f - e
                val invPos = inv.coerceAtLeast(0f)
                val pagingDisparity = if (stereoEnabled) maxDisparityPx * disparityPercent / 100f * edge else 0f
                val baseOpacity = if (!moving && page != pager.currentPage) 0f else 1f - fade
                val animAlpha = (e * 1.45f).coerceIn(0f, 1f)
                val animScale = (1f + (.14f + .02f * radialDistance) * inv).coerceIn(.88f, 1.25f)
                val animBlur = entranceMaxBlurPx * 0.65f * invPos * invPos
                val animDisparity = if (stereoEnabled && kotlin.math.abs(inv) > .001f) {
                    -(maxDisparityPx * (disparityPercent / 100f).coerceAtLeast(.5f) * 1.6f) * inv
                } else 0f
                val animTx = gridDx * cellPx * .10f * inv
                val animTy = gridDy * rowHeightPx * .08f * inv
                out.opacity = baseOpacity * animAlpha
                out.scale = (1f - .40f * fade) * animScale
                out.blurPx = maxBlurPx * fade + animBlur
                out.disparity = pagingDisparity + animDisparity
                out.tx = rowOffsetPx(rowIndex, pageOffset) + animTx
                out.ty = animTy
            }

            val labelStackHeightPx = labelGapPx + maxOf(labelLineHeightPx, labelSizePx * 1.25f)
            fun desktopSlotOffset(slot: Int): Offset {
                val row = when {
                    slot < 4 -> 0
                    slot < 9 -> 1
                    else -> 2
                }
                val column = when (row) {
                    0 -> slot
                    1 -> slot - 4
                    else -> slot - 9
                }
                val columns = if (row == 1) 5 else 4
                return Offset(
                    (column + 0.5f - columns / 2f) * cellPx,
                    (row + 0.5f) * rowHeightPx - labelStackHeightPx / 2f,
                )
            }
            fun desktopSlotCenter(slot: Int): Offset =
                pagerBoxOriginInWindow + Offset(constraints.maxWidth / 2f, 0f) + desktopSlotOffset(slot)

            val handleDragMove: (HomeGridItem, Offset) -> Unit = { dragging, pointerWin ->
                dragPointerWindow = pointerWin
                if (pager.isScrollInProgress) {
                    mergeCandidateId = null
                    swapCandidateId = null
                } else {
                    val currentPageItems = pages.getOrNull(pager.currentPage).orEmpty()
                    var bestMergeId: String? = null
                    var bestMergeDist = Float.MAX_VALUE
                    var bestSwapId: String? = null
                    var bestSwapDist = Float.MAX_VALUE
                    val mergeThreshold = iconPx * 0.72f
                    val swapOuterThreshold = cellPx * 0.56f

                    for (candidate in currentPageItems) {
                        if (candidate.id == dragging.id) continue
                        val bounds = itemWindowBounds[candidate.id] ?: continue
                        val dist = (pointerWin - bounds.center).getDistance()
                        if (dragging is HomeGridItem.App && dist < mergeThreshold && dist < bestMergeDist) {
                            bestMergeDist = dist
                            bestMergeId = candidate.id
                        }
                        val allowSwapHere = if (dragging is HomeGridItem.App) {
                            dist >= mergeThreshold && dist < swapOuterThreshold
                        } else {
                            dist < swapOuterThreshold
                        }
                        if (allowSwapHere && dist < bestSwapDist) {
                            bestSwapDist = dist
                            bestSwapId = candidate.id
                        }
                    }

                    if (bestMergeId != null) {
                        mergeCandidateId = bestMergeId
                        swapCandidateId = null
                    } else {
                        mergeCandidateId = null
                        swapCandidateId = if (canReorderDesktop) bestSwapId else null
                    }
                }
            }

            val handleDragEnd: () -> Unit = {
                val dragging = draggedItem
                val pageItems = pages.getOrNull(pager.currentPage).orEmpty()
                val mergeTargetId = mergeReadyId?.takeIf { it == mergeCandidateId }
                val mergeTarget = pageItems.firstOrNull { it.id == mergeTargetId }
                if (dragging != null) {
                    val drop = if (dragging is HomeGridItem.App && mergeTarget != null && !pager.isScrollInProgress) {
                        val oldCount = (mergeTarget as? HomeGridItem.Folder)?.apps?.size ?: 1
                        val (centers, radius) = HomeLayoutStore.miniIconLayout(minOf(oldCount + 1, 4), iconPx)
                        val miniCenter = centers.getOrNull(oldCount)
                        HomeFolderDrop(
                            target = mergeTarget,
                            incoming = dragging.app,
                            centerOffset = miniCenter?.let {
                                Offset(it.first - iconPx / 2f, it.second - iconPx / 2f)
                            } ?: Offset.Zero,
                            scale = if (miniCenter != null) 2f * radius / iconPx else 0f,
                        )
                    } else null
                    val dropCenter = drop?.let { pending ->
                        val slot = pageItems.indexOfFirst { it.id == pending.target.id }
                        itemWindowBounds[pending.target.id]?.center ?: desktopSlotCenter(slot)
                    }
                    if (drop != null && dropCenter != null) {
                        returningIcon = HomeIconReturn(dragging, dropCenter, drop)
                    } else {
                        val page = pager.currentPage
                        val slot = pageItems.indexOfFirst { it.id == dragging.id }
                        if (slot >= 0) {
                            val nextSlot = pageItems.size
                            val nearVacancy = nextSlot < 13 &&
                                (dragPointerWindow + dragGrabOffset - desktopSlotCenter(nextSlot)).getDistance() <=
                                minOf(iconPx * 0.65f, cellPx / 2f)
                            val landingSlot = if (canReorderDesktop && nearVacancy && slot < pageItems.lastIndex) {
                                HomeLayoutStore.reorder(context, displayedFilter.name, currentItems, dragging.id, pageItems.last().id)
                                pageItems.lastIndex
                            } else slot
                            returningIcon = HomeIconReturn(dragging, desktopSlotCenter(landingSlot))
                        } else if (canReorderDesktop && currentItems.any { it.id == dragging.id }) {
                            val moved = HomeLayoutStore.moveToPageEnd(
                                context = context,
                                filterKey = displayedFilter.name,
                                items = currentItems,
                                itemId = dragging.id,
                                targetPage = page,
                            )
                            val index = moved.indexOfFirst { it.id == dragging.id }
                            if (index / 13 == page) {
                                returningIcon = HomeIconReturn(dragging, desktopSlotCenter(index % 13))
                            }
                        }
                    }
                }
                draggedItem = null
                mergeCandidateId = null
                mergeReadyId = null
                swapCandidateId = null
            }

            SideEffect {
                onDragMoveRef.value = handleDragMove
                onDragEndRef.value = handleDragEnd
            }

            val rootWPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val rootHPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val edgeZonePx = with(density) { 88.dp.toPx() }.coerceAtMost((if (verticalPaging) rootHPx else rootWPx) * 0.18f)
            val dragLocalPos = dragPointerWindow - rootOffsetInWindow
            val edgeTurnDir = when {
                draggedItem == null || openFolder != null || pages.size <= 1 -> 0
                verticalPaging && dragLocalPos.y <= edgeZonePx && pager.currentPage > 0 -> -1
                verticalPaging && dragLocalPos.y >= rootHPx - edgeZonePx && pager.currentPage < pages.lastIndex -> 1
                !verticalPaging && dragLocalPos.x <= edgeZonePx && pager.currentPage > 0 -> -1
                !verticalPaging && dragLocalPos.x >= rootWPx - edgeZonePx && pager.currentPage < pages.lastIndex -> 1
                else -> 0
            }
            LaunchedEffect(edgeTurnDir, draggedItem?.id, pages.size) {
                if (edgeTurnDir == 0 || draggedItem == null) return@LaunchedEffect
                delay(460L)
                while (draggedItem != null) {
                    val targetPage = (pager.currentPage + edgeTurnDir).coerceIn(0, pages.lastIndex)
                    if (targetPage == pager.currentPage) break
                    mergeCandidateId = null
                    mergeReadyId = null
                    if (hapticFeedbackEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    pager.animateScrollToPage(targetPage)
                    delay(640L)
                }
            }
            val prevEdgeAlpha by animateFloatAsState(
                targetValue = if (edgeTurnDir < 0) 1f else 0f,
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "PrevEdgeAlpha",
            )
            val nextEdgeAlpha by animateFloatAsState(
                targetValue = if (edgeTurnDir > 0) 1f else 0f,
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "NextEdgeAlpha",
            )

            val mainBackdropBlurPx = with(density) { 18.dp.toPx() * folderBackdropProgress }
            val use2DBackdropRetreat = !(stereoFolderBackdrop && overlayReady)
            val editModeTopShift by animateDpAsState(
                targetValue = if (editMode) 28.dp else 0.dp,
                animationSpec = spring(dampingRatio = 1f, stiffness = 360f),
                label = "EditModeTopShift",
            )

            Column(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .padding(top = editModeTopShift.coerceAtLeast(0.dp), bottom = toolbarSpace.coerceAtLeast(0.dp))
                    .graphicsLayer {
                        if (use2DBackdropRetreat) {
                            val s = 1f - 0.08f * folderBackdropProgress
                            scaleX = s
                            scaleY = s
                            alpha = 1f - 0.58f * folderBackdropProgress
                            renderEffect = if (mainBackdropBlurPx >= 1.5f) cachedBlur(mainBackdropBlurPx) else null
                        } else {
                            scaleX = 1f
                            scaleY = 1f
                            alpha = 1f
                            renderEffect = null
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val pagerModifier = Modifier.fillMaxWidth().height(rowHeight * 3).graphicsLayer {
                    alpha = if (overlayActive && overlayReady) 0f else 1f
                    compositingStrategy = if (pager.isScrollInProgress && !(overlayActive && overlayReady)) {
                        CompositingStrategy.Offscreen
                    } else CompositingStrategy.Auto
                }.drawWithCache {
                    val axisSize = (if (verticalPaging) size.height else size.width).coerceAtLeast(1f)
                    val feather = (featherWidthPx / axisSize).coerceAtMost(.10f)
                    val stops = arrayOf(
                        0f to Color.Transparent, feather to Color.Black,
                        1f - feather to Color.Black, 1f to Color.Transparent,
                    )
                    val mask = if (verticalPaging) Brush.verticalGradient(*stops, endY = axisSize)
                    else Brush.horizontalGradient(*stops, endX = axisSize)
                    onDrawWithContent {
                        drawContent()
                        if (pager.isScrollInProgress && !(overlayActive && overlayReady) && feather > 0f) {
                            drawRect(mask, blendMode = BlendMode.DstIn)
                        }
                    }
                }

                val pageContent: @Composable PagerScope.(Int) -> Unit = { page ->
                    val current = pages.getOrNull(page).orEmpty()
                    if (current.isEmpty()) {
                        Box(Modifier.fillMaxWidth().height(rowHeight * 3), contentAlignment = Alignment.Center) {
                            Text(
                                if (installed == null) l("Loading apps…", "正在读取应用…")
                                else l("No launchable apps", "没有可启动的应用"),
                                color = Color.White,
                            )
                        }
                    } else {
                        Box(Modifier.fillMaxWidth().height(rowHeight * 3).drawBehind {
                            if (editMode && showDropGuides && canReorderDesktop && page == pager.currentPage && openFolder == null) {
                                val lastGuide = current.size.coerceAtMost(12)
                                for (slot in 0..lastGuide) {
                                    val center = Offset(size.width / 2f, 0f) + desktopSlotOffset(slot)
                                    drawHomeDropGuide(center, iconPx, cellPx, occupied = slot < current.size)
                                }
                            }
                        }) {
                            current.forEachIndexed { idx, item ->
                                val rowIndex = when {
                                    idx < 4 -> 0
                                    idx < 9 -> 1
                                    else -> 2
                                }
                                val columnIndex = when (rowIndex) {
                                    0 -> idx
                                    1 -> idx - 4
                                    else -> idx - 9
                                }
                                val slots = if (rowIndex == 1) 5 else 4
                                val gridDx = (columnIndex + 0.5f) - (slots / 2f)
                                val slotTargetX = gridDx * cellPx
                                val slotTargetY = rowIndex * rowHeightPx
                                key(item.id) {
                                    val tileBounds = itemWindowBounds[item.id]
                                    val repulseTarget = remember(
                                        draggedItem?.id,
                                        dragPointerWindow,
                                        mergeCandidateId,
                                        mergeReadyId,
                                        tileBounds,
                                        cellPx,
                                    ) {
                                        val dragging = draggedItem
                                        if (dragging == null ||
                                            dragging.id == item.id ||
                                            mergeCandidateId == item.id ||
                                            mergeReadyId == item.id ||
                                            tileBounds == null
                                        ) {
                                            Offset.Zero
                                        } else {
                                            val delta = tileBounds.center - dragPointerWindow
                                            val dist = delta.getDistance()
                                            val radius = cellPx * 2.45f
                                            if (dist > 1f && dist < radius) {
                                                val norm = (1f - dist / radius).coerceIn(0f, 1f)
                                                val strength = norm * (1.35f - 0.35f * norm)
                                                val maxPush = with(density) { 24.dp.toPx() }
                                                (delta / dist) * (maxPush * strength)
                                            } else Offset.Zero
                                        }
                                    }
                                    val tileSlotIndex = idx
                                    HomeGridItemTile(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .offset { IntOffset(slotTargetX.roundToInt(), slotTargetY.roundToInt()) },
                                        item = item,
                                        page = page,
                                        rowIndex = rowIndex,
                                        columnIndex = columnIndex,
                                        slots = slots,
                                        slotTargetX = slotTargetX,
                                        slotTargetY = slotTargetY,
                                        cell = cell,
                                        rowHeight = rowHeight,
                                        iconSize = iconSize,
                                        labelGap = labelGap,
                                        labelWidth = labelWidth,
                                        labelFontSize = labelFontSize,
                                        labelLineHeight = labelLineHeight,
                                        cornerPercent = cornerPercent,
                                        useInitialFallback = useInitialFallback,
                                        editMode = editMode,
                                        interactionEnabled = !isFolderBackdropActive && returningIcon?.folderDrop == null,
                                        dragEnabled = !layoutLocked,
                                        editPhase = editPhase,
                                        isDraggedSource = draggedItem?.id == item.id || returningIcon?.item?.id == item.id,
                                        isMergeTarget = mergeReadyId == item.id,
                                        folderDrop = returningIcon?.folderDrop?.takeIf { it.target.id == item.id },
                                        isOpenFolderSource = openFolder?.id == item.id,
                                        repulseTarget = repulseTarget,
                                        hoveredIconState = hoveredIconState,
                                        isScrolling = { pager.isScrollInProgress },
                                        isCurrentPage = { page == pager.currentPage },
                                        isEntranceActive = { entranceActive },
                                        isOverlayHidden = { overlayActive && overlayReady },
                                        viewportProvider = { pager.layoutInfo.pageSize.toFloat().coerceAtLeast(1f) },
                                        computeVisuals = ::computeTileVisuals,
                                        cachedBlur = ::cachedBlur,
                                        onBoundsChanged = { comp, rect ->
                                            iconBounds[comp] = rect
                                            itemWindowBounds[item.id] = rect
                                        },
                                        onSettledIconAnchor = { iconRect ->
                                            if (tileSlotIndex in settledSlotCenterX.indices && !editMode) {
                                                settledSlotCenterX[tileSlotIndex] = iconRect.center.x - pagerBoxOriginInWindow.x
                                                settledSlotCenterY[tileSlotIndex] = iconRect.center.y - pagerBoxOriginInWindow.y
                                            }
                                        },
                                        onLabelBaselineMeasured = { baselineFromIconBottom ->
                                            if (baselineFromIconBottom > 0f) {
                                                settledLabelBaselineFromIconBottom = baselineFromIconBottom
                                            }
                                        },
                                        onDisposeTile = { comp ->
                                            iconBounds.remove(comp)
                                            itemWindowBounds.remove(item.id)
                                            if (hoveredIconState.value == comp) hoveredIconState.value = null
                                        },
                                        onEnterEditAndDragStart = { startWinPos, iconCenter ->
                                            if (openFolder != null || layoutLocked) return@HomeGridItemTile
                                            editMode = true
                                            hoveredIconState.value = null
                                            returningIcon = null
                                            draggedItem = item
                                            dragPointerWindow = startWinPos
                                            dragGrabOffset = iconCenter - startWinPos
                                            mergeCandidateId = null
                                            mergeReadyId = null
                                            swapCandidateId = null
                                        },
                                        onOpenAppMenu = openAppMenu,
                                        onOpenItem = {
                                            if (openFolder != null) return@HomeGridItemTile
                                            when (item) {
                                                is HomeGridItem.App -> if (!editMode) launchApp(item.app)
                                                is HomeGridItem.Folder -> {
                                                    openFolderAnchorBounds = itemWindowBounds[item.id]
                                                    folderGridTopInWindow = pagerBoxOriginInWindow.y
                                                    openFolderId = item.folderId
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(rowHeight * 3)
                        .onGloballyPositioned { coords -> pagerBoxOriginInWindow = coords.positionInWindow() },
                ) {
                    if (!overlayActive && exitingItems.isNotEmpty() && !pager.isScrollInProgress) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = reserved).clearAndSetSemantics {},
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            listOf(exitingItems.take(4), exitingItems.drop(4).take(5), exitingItems.drop(9))
                                .forEachIndexed { rowIndex, row ->
                                    val slots = if (rowIndex == 1) 5 else 4
                                    Row(Modifier.width(cell * slots).height(rowHeight)) {
                                        row.forEachIndexed { columnIndex, item ->
                                            val slotIndex = when (rowIndex) {
                                                0 -> columnIndex
                                                1 -> 4 + columnIndex
                                                else -> 9 + columnIndex
                                            }
                                            val gridDx = (columnIndex + .5f) - (slots / 2f)
                                            val gridDy = (rowIndex - 1).toFloat()
                                            Column(
                                                Modifier.size(cell, rowHeight).graphicsLayer {
                                                    val e = exitSlots[slotIndex].value.coerceIn(0f, 1f)
                                                    val inv = 1f - e
                                                    alpha = e
                                                    val scale = (1f - .30f * inv).coerceIn(.65f, 1f)
                                                    scaleX = scale
                                                    scaleY = scale
                                                    translationX = -gridDx * cellPx * .24f * inv
                                                    translationY = -gridDy * rowHeightPx * .22f * inv
                                                    renderEffect = if (e > .01f) cachedBlur(entranceMaxBlurPx * .85f * inv) else null
                                                },
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                when (item) {
                                                    is HomeGridItem.App -> {
                                                        val app = item.app
                                                        val tileShape = remember(cornerPercent) { RoundedCornerShape(percent = cornerPercent) }
                                                        val showInitial = useInitialFallback && app.fallbackInitialIcon != null
                                                        val bitmap = if (showInitial) app.fallbackInitialIcon!! else app.icon
                                                        val layers = if (showInitial) null else app.iconLayers
                                                        LayeredIcon(layers?.background ?: bitmap, layers?.foreground, tileShape, Modifier.size(iconSize))
                                                    }

                                                    is HomeGridItem.Folder -> HomeFolderIcon(item, iconSize, useInitialFallback)
                                                }
                                                Spacer(Modifier.height(labelGap))
                                                Box(Modifier.width(labelWidth).height(labelHeight), contentAlignment = Alignment.Center) {
                                                    HomeAppLabel(item.label, item.shortLabel, labelFontSize, labelLineHeight, false)
                                                }
                                            }
                                        }
                                    }
                                }
                        }
                    }

                    key(verticalPaging) {
                        if (verticalPaging) {
                            VerticalPager(
                                state = pager,
                                userScrollEnabled = draggedItem == null && returningIcon == null && openFolder == null,
                                beyondViewportPageCount = 1,
                                modifier = pagerModifier.hazeSource(homeHazeState),
                                pageSpacing = -verticalOverlap,
                                pageContent = pageContent,
                            )
                        } else {
                            HorizontalPager(
                                state = pager,
                                userScrollEnabled = draggedItem == null && returningIcon == null && openFolder == null,
                                beyondViewportPageCount = 1,
                                modifier = pagerModifier.hazeSource(homeHazeState),
                                pageSpacing = cell * (-pageOverlap / 100f),
                                pageContent = pageContent,
                            )
                        }
                    }

                    if (stereoEnabled && supportsHomeStereoRetreat && hasApps) {
                        val stereoVisuals = remember { TileVisuals() }
                        val collectStereoFrame = remember(
                            pages, exitingItems, verticalPaging, cellPx, rowHeightPx, iconPx, cornerPercent,
                            labelSizePx, labelWidthPx, labelGapPx, labelLineHeightPx,
                            settledLabelBaselineFromIconBottom,
                            featherWidthPx, maxDisparityPx, maxBlurPx, entranceMaxBlurPx,
                            stereoEnabled, disparityPercent, retreatDelayPercent, fadeTravelPercent,
                            useInitialFallback, openFolder?.id, folderBackdropProgress,
                        ) {
                            collect@{ viewW: Int, viewH: Int, out: HomeStereoBatchState ->
                                val moving = pager.isScrollInProgress && !entranceActive
                                val viewport = (if (verticalPaging) viewH else viewW).toFloat().coerceAtLeast(1f)
                                out.reset(if (moving) featherWidthPx else 0f, verticalPaging)
                                val curPage = pager.currentPage.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
                                val firstPage = if (moving) (curPage - 1).coerceAtLeast(0) else curPage
                                val lastPage = if (moving) (curPage + 1).coerceAtMost(pages.lastIndex) else curPage
                                val lineH = maxOf(labelLineHeightPx, labelSizePx * 1.25f)
                                val contentBlockH = iconPx + labelGapPx + lineH
                                val iconCenterOffsetInRow = (rowHeightPx - contentBlockH) / 2f + iconPx / 2f

                                if (exitingItems.isNotEmpty()) {
                                    for (idx in exitingItems.indices) {
                                        if (idx >= exitSlots.size) break
                                        val e = exitSlots[idx].value.coerceIn(0f, 1f)
                                        if (e <= .008f) continue
                                        val inv = 1f - e
                                        val item = exitingItems[idx]
                                        val r = when {
                                            idx < 4 -> 0
                                            idx < 9 -> 1
                                            else -> 2
                                        }
                                        val c = when (r) {
                                            0 -> idx
                                            1 -> idx - 4
                                            else -> idx - 9
                                        }
                                        val slots = if (r == 1) 5 else 4
                                        val gridDx = (c + .5f) - (slots / 2f)
                                        val gridDy = (r - 1).toFloat()
                                        val tile = out.nextTile()
                                        tile.cacheKey = "exit" to item.id
                                        when (item) {
                                            is HomeGridItem.App -> {
                                                val app = item.app
                                                val showInitial = useInitialFallback && app.fallbackInitialIcon != null
                                                tile.icon = (if (showInitial) app.fallbackInitialIcon!! else (app.iconLayers?.background ?: app.icon)).asAndroidBitmap()
                                                tile.foreground = if (showInitial) null else app.iconLayers?.foreground?.asAndroidBitmap()
                                                tile.cornerPercent = cornerPercent
                                            }
                                            is HomeGridItem.Folder -> {
                                                tile.icon = HomeLayoutStore.getOrRenderFolderBitmap(item, useInitialFallback)
                                                tile.foreground = null
                                                tile.cornerPercent = 50
                                            }
                                        }
                                        tile.label = item.shortLabel
                                        val baseX = viewW / 2f + gridDx * cellPx
                                        val baseY = r * rowHeightPx + iconCenterOffsetInRow
                                        tile.centerX = baseX - gridDx * cellPx * .10f * inv
                                        tile.centerY = baseY - gridDy * rowHeightPx * .08f * inv
                                        tile.iconSize = iconPx
                                        tile.labelSizePx = labelSizePx
                                        tile.labelLineHeightPx = labelLineHeightPx
                                        tile.labelBaselinePx = 0f
                                        tile.labelBaselineFromIconBottomPx = 0f
                                        tile.labelWidthPx = labelWidthPx
                                        tile.labelGapPx = labelGapPx
                                        tile.opacity = e
                                        tile.scale = (1f - .20f * inv).coerceIn(.75f, 1f)
                                        tile.blurPx = entranceMaxBlurPx * .65f * inv
                                        tile.disparityPx = if (stereoEnabled) {
                                            (maxDisparityPx * (disparityPercent / 100f).coerceAtLeast(.5f) * 1.4f) * inv
                                        } else 0f
                                    }
                                    return@collect
                                }

                                for (p in firstPage..lastPage) {
                                    val list = pages.getOrNull(p) ?: continue
                                    val pageOffset = p - pager.currentPage - pager.currentPageOffsetFraction
                                    val pageShift = pageOffset * (viewport + pager.layoutInfo.pageSpacing)
                                    for (idx in list.indices) {
                                        val item = list[idx]
                                        val r = when {
                                            idx < 4 -> 0
                                            idx < 9 -> 1
                                            else -> 2
                                        }
                                        val c = when (r) {
                                            0 -> idx
                                            1 -> idx - 4
                                            else -> idx - 9
                                        }
                                        val s = if (r == 1) 5 else 4
                                        val gridDx = (c + .5f) - (s / 2f)
                                        val fp = folderBackdropProgress.coerceIn(0f, 1f)
                                        if (fp > 0.001f && openFolder?.id == item.id) continue
                                        computeTileVisuals(p, r, c, s, viewport, moving, stereoVisuals)
                                        if (stereoVisuals.opacity <= .008f) continue
                                        val tile = out.nextTile()
                                        tile.cacheKey = item.id
                                        when (item) {
                                            is HomeGridItem.App -> {
                                                val app = item.app
                                                val showInitial = useInitialFallback && app.fallbackInitialIcon != null
                                                tile.icon = (if (showInitial) app.fallbackInitialIcon!! else (app.iconLayers?.background ?: app.icon)).asAndroidBitmap()
                                                tile.foreground = if (showInitial) null else app.iconLayers?.foreground?.asAndroidBitmap()
                                                tile.cornerPercent = cornerPercent
                                            }
                                            is HomeGridItem.Folder -> {
                                                tile.icon = HomeLayoutStore.getOrRenderFolderBitmap(item, useInitialFallback)
                                                tile.foreground = null
                                                tile.cornerPercent = 50
                                            }
                                        }
                                        tile.label = item.shortLabel
                                        val baseX = viewW / 2f + gridDx * cellPx
                                        val baseY = r * rowHeightPx + iconCenterOffsetInRow
                                        val gridCenterY = rowHeightPx * 1.5f
                                        val retreatContract = 1f - 0.08f * fp
                                        val retreatedX = viewW / 2f + (baseX - viewW / 2f) * retreatContract
                                        val retreatedY = gridCenterY + (baseY - gridCenterY) * retreatContract
                                        val folderBlurPx = if (fp > 0.001f) with(density) { 16.dp.toPx() } * fp else 0f
                                        val folderDisparityPx = if (fp > 0.001f && stereoEnabled) {
                                            maxDisparityPx * (disparityPercent / 100f).coerceAtLeast(0.6f) * 2.2f * fp
                                        } else 0f
                                        tile.centerX = retreatedX + (if (verticalPaging) 0f else pageShift) + stereoVisuals.tx
                                        tile.centerY = retreatedY + (if (verticalPaging) pageShift else 0f) + stereoVisuals.ty
                                        tile.iconSize = iconPx
                                        tile.labelSizePx = labelSizePx
                                        tile.labelLineHeightPx = labelLineHeightPx
                                        tile.labelBaselinePx = 0f
                                        tile.labelBaselineFromIconBottomPx = 0f
                                        tile.labelWidthPx = labelWidthPx
                                        tile.labelGapPx = labelGapPx
                                        tile.opacity = stereoVisuals.opacity * (1f - 0.56f * fp)
                                        tile.scale = stereoVisuals.scale * (1f - 0.10f * fp)
                                        tile.blurPx = maxOf(stereoVisuals.blurPx, folderBlurPx)
                                        tile.disparityPx = stereoVisuals.disparity + folderDisparityPx
                                    }
                                }
                            }
                        }
                        val stereoRenderKey = remember(
                            displayedFilter, pager.currentPage, pages, openFolder?.id, folderBackdropProgress,
                            iconSizePercent, labelSizeSp, cornerPercent, useInitialFallback,
                            stereoEnabled, disparityPercent, layoutRevision,
                        ) {
                            listOf(
                                displayedFilter, pager.currentPage, pages, openFolder?.id, folderBackdropProgress,
                                iconSizePercent, labelSizeSp, cornerPercent, useInitialFallback,
                                stereoEnabled, disparityPercent, layoutRevision,
                            )
                        }
                        HomeStereoBatchOverlay(
                            modifier = Modifier.matchParentSize(),
                            active = overlayActive,
                            animating = overlayAnimating,
                            renderKey = stereoRenderKey,
                            collectFrame = collectStereoFrame,
                            onReady = { overlayReady = it },
                        )
                    }
                }

                Box(
                    Modifier
                        .padding(horizontal = reserved)
                        .height(pageControlHeight)
                        .graphicsLayer { alpha = (1f - folderBackdropProgress * 1.4f).coerceIn(0f, 1f) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (pages.size > 1) {
                        QuestPageControl(
                            pageCount = pages.size,
                            currentPage = pager.currentPage,
                            onPageSelect = { index ->
                                if (!isFolderBackdropActive) scope.launch { pager.animateScrollToPage(index) }
                            },
                        )
                    }
                }
            }

            if (editMode && openFolder == null) {
                ExampleAccessory(
                    "home-edit-done",
                    homeEditDonePlacement(),
                    Modifier.align(Alignment.TopCenter).padding(top = 6.dp).zIndex(12f),
                ) {
                    HomeEditDonePill(
                        label = l("Done", "完成"),
                        tint = appearance.floatingColor,
                        onClick = { editMode = false },
                    )
                }
            }

            if (prevEdgeAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(if (verticalPaging) Alignment.TopCenter else Alignment.CenterStart)
                        .padding(if (verticalPaging) PaddingValues(top = 22.dp) else PaddingValues(start = 18.dp))
                        .size(44.dp)
                        .zIndex(14f)
                        .graphicsLayer {
                            alpha = prevEdgeAlpha
                            val s = 0.86f + 0.14f * prevEdgeAlpha
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .visionCircularGlassShell(alpha = prevEdgeAlpha, elevatedShadow = true),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (verticalPaging) Icons.Rounded.KeyboardArrowUp else Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = l("Previous page", "上一页"),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            if (nextEdgeAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(if (verticalPaging) Alignment.BottomCenter else Alignment.CenterEnd)
                        .padding(if (verticalPaging) PaddingValues(bottom = 22.dp) else PaddingValues(end = 18.dp))
                        .size(44.dp)
                        .zIndex(14f)
                        .graphicsLayer {
                            alpha = nextEdgeAlpha
                            val s = 0.86f + 0.14f * nextEdgeAlpha
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .visionCircularGlassShell(alpha = nextEdgeAlpha, elevatedShadow = true),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (verticalPaging) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = l("Next page", "下一页"),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            val dragOverlayItem = draggedItem ?: returningIcon?.item
            if (dragOverlayItem != null) {
                val landing = returningIcon
                key(dragOverlayItem.id) {
                    HomeDraggedIcon(
                        item = dragOverlayItem,
                        iconSize = iconSize,
                        cornerPercent = cornerPercent,
                        useInitialFallback = useInitialFallback,
                        mergeReady = mergeReadyId != null,
                        rebound = settings[DRAG_REBOUND] / 100f,
                        centerInRoot = { dragPointerWindow + dragGrabOffset - rootOffsetInWindow },
                        landingCenterInRoot = landing?.let {
                            val drop = it.folderDrop
                            val center = itemWindowBounds[drop?.target?.id ?: it.item.id]?.center
                                ?.takeUnless { pager.isScrollInProgress }
                            (center ?: it.centerInWindow) + (drop?.centerOffset ?: Offset.Zero) - rootOffsetInWindow
                        },
                        folderDropProgress = landing?.folderDrop?.progress,
                        folderDropScale = landing?.folderDrop?.scale ?: 1f,
                        onLanded = {
                            if (returningIcon === landing && landing != null) {
                                val drop = landing.folderDrop
                                if (drop != null) {
                                    drop.saved = HomeLayoutStore.mergeIntoFolder(
                                        context = context,
                                        filterKey = displayedFilter.name,
                                        items = currentItems,
                                        draggedId = landing.item.id,
                                        targetId = drop.target.id,
                                        defaultFolderName = l("Folder", "文件夹"),
                                    ) != null
                                }
                                if (drop?.saved != true) returningIcon = null
                            }
                        },
                    )
                }
            }

            val mainGridTopPx = folderGridTopInWindow?.minus(rootOffsetInWindow.y)
            HomeFolderOverlay(
                folder = openFolder,
                anchorBounds = openFolderAnchorBounds,
                rootOffset = rootOffsetInWindow,
                mainGridTopPx = mainGridTopPx,
                showDropGuides = showDropGuides,
                cell = cell,
                rowHeight = rowHeight,
                iconSize = iconSize,
                labelGap = labelGap,
                labelFontSize = labelFontSize,
                labelLineHeight = labelLineHeight,
                cornerPercent = cornerPercent,
                useInitialFallback = useInitialFallback,
                editMode = editMode,
                dragEnabled = !layoutLocked,
                exitMargin = settings[FOLDER_DRAG_MARGIN].dp,
                rebound = settings[DRAG_REBOUND] / 100f,
                hoveredIconState = folderHoveredIconState,
                onIconBoundsChanged = { comp, rect -> folderIconBounds[comp] = rect },
                onDisposeIcon = { comp ->
                    folderIconBounds.remove(comp)
                    if (folderHoveredIconState.value == comp) folderHoveredIconState.value = null
                },
                onDismiss = { openFolderId = null },
                onLaunchApp = launchApp,
                onRenameFolder = { fid, newName ->
                    HomeLayoutStore.renameFolder(context, displayedFilter.name, currentItems, fid, newName)
                },
                onReorderInsideFolder = { fid, fromComp, toComp ->
                    HomeLayoutStore.reorderInsideFolder(context, displayedFilter.name, currentItems, fid, fromComp, toComp)
                },
                onMoveToFolderPageEnd = { fid, comp, targetPage, allowSamePage ->
                    HomeLayoutStore.moveAppToFolderPageEnd(
                        context, displayedFilter.name, currentItems, fid, comp, targetPage,
                        allowSamePage = allowSamePage,
                    )
                },
                onDragOutOfFolder = { fid, app, pointer, grabOffset ->
                    HomeLayoutStore.removeAppFromFolder(context, displayedFilter.name, currentItems, fid, app.component)
                    openFolderId = null
                    editMode = true
                    returningIcon = null
                    draggedItem = HomeGridItem.App(app)
                    dragPointerWindow = rootOffsetInWindow + pointer
                    dragGrabOffset = grabOffset
                    mergeCandidateId = null
                    mergeReadyId = null
                    swapCandidateId = null
                },
                onOpenAppMenu = openAppMenu,
            )

            if (showQuickDebug) {
                ExampleAccessory(
                    "home-quick-tuning",
                    toolbarPlacement(symbols = false),
                    Modifier.align(Alignment.BottomCenter),
                    onSpatialChanged = { spatialDebugToolbar = it },
                ) {
                    QuestOrnamentToolbar(
                        Modifier.width(if (quickDebug) 476.dp else 180.dp),
                        appearance.floatingColor,
                        Arrangement.Center,
                        if (quickDebug) 14.dp else 8.dp,
                    ) {
                        if (quickDebug) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { sizeTuning = !sizeTuning }) {
                                    Text(if (sizeTuning) l("Effect", "效果") else l("Size", "尺寸"), color = Color.White, fontSize = 14.sp)
                                }
                                Box(Modifier.weight(1f)) { HomeQuickTuning(l, settings, sizeTuning) }
                                TextButton(onClick = { quickDebug = false }) {
                                    Text(l("Hide", "收起"), color = Color.White, fontSize = 14.sp)
                                }
                            }
                        } else {
                            TextButton(onClick = { quickDebug = true }) {
                                Text(l("Quick tuning", "快捷调试"), color = Color.White, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            if (railVisibleAlpha > 0.01f) {
                var railExpanded by remember { mutableStateOf(false) }
                val railSunk = appearance.tabBarSinkWhenCollapsed && !railExpanded
                ExampleAccessory(
                    "home-tab-bar",
                    railPlacement(labels.size, 0.dp, outsideParent = false, shadowPadding = 0.dp, sunk = railSunk),
                    Modifier.align(Alignment.CenterStart).graphicsLayer { alpha = railVisibleAlpha },
                    shadowPadding = 0.dp,
                ) {
                    AnimatedExampleRail(
                        appearance = appearance,
                        labels = labels,
                        selected = visibleFilters.indexOf(filter).coerceAtLeast(0),
                        shadowElevation = 0.dp,
                        backgroundOpacity = railOpacity.takeIf { it >= 0 }?.div(100f),
                        onExpandedChange = { railExpanded = it },
                        select = { index ->
                            if (editMode || openFolder != null) return@AnimatedExampleRail
                            if (index == visibleFilters.size) {
                                context.startActivity(
                                    Intent(context, HomeMenuSettingsWindow::class.java)
                                        .setData(Uri.parse("quest-ui://home/settings"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT),
                                )
                            } else {
                                filter = visibleFilters[index]
                            }
                        },
                    ) { index ->
                        val tab = visibleFilters.getOrNull(index)
                        Image(painterResource(tab?.icon ?: R.drawable.home_tab_settings), null, Modifier.size(24.dp))
                    }
                }
            }

            actionMenuApp?.let { targetApp ->
                val pkg = targetApp.component.packageName
                var isFav by remember(pkg) { mutableStateOf(HomeAppPrefs.isFavorite(context, pkg)) }
                var currentPreset by remember(pkg) { mutableStateOf(HomeAppPrefs.getWindowPreset(context, pkg)) }
                HomeAppActionMenuOverlay(
                    l = l,
                    app = targetApp,
                    hazeState = homeHazeState,
                    canUninstall = !targetApp.isSystem && pkg != context.packageName,
                    isFavorite = isFav,
                    currentPreset = currentPreset,
                    onOpenAppInfo = { openAppDetailsSettings(context, pkg) },
                    onToggleFavorite = {
                        isFav = HomeAppPrefs.toggleFavorite(context, pkg)
                        scope.launch {
                            snackbar.showSnackbar(
                                if (isFav) l("Added ${targetApp.label} to favorites", "已收藏「${targetApp.label}」")
                                else l("Removed ${targetApp.label} from favorites", "已取消收藏「${targetApp.label}」"),
                            )
                        }
                    },
                    onSelectWindowPreset = { preset, launchNow ->
                        currentPreset = preset
                        HomeAppPrefs.setWindowPreset(context, pkg, preset)
                        scope.launch {
                            snackbar.showSnackbar(
                                l("Window size set to ${preset.label(l)}", "已设置「${targetApp.label}」窗口大小：${preset.label(l)}"),
                            )
                        }
                        if (launchNow) launchAppWithPreset(context, targetApp, preset)
                    },
                    onUninstall = { performUninstallApp(targetApp) },
                    onDismiss = { actionMenuApp = null },
                )
            }

            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
    }
}

private class TileVisuals {
    var opacity: Float = 1f
    var scale: Float = 1f
    var blurPx: Float = 0f
    var disparity: Float = 0f
    var tx: Float = 0f
    var ty: Float = 0f
}

@Composable
private fun HomeGridItemTile(
    modifier: Modifier = Modifier,
    item: HomeGridItem,
    page: Int,
    rowIndex: Int,
    columnIndex: Int,
    slots: Int,
    slotTargetX: Float,
    slotTargetY: Float,
    cell: Dp,
    rowHeight: Dp,
    iconSize: Dp,
    labelGap: Dp,
    labelWidth: Dp,
    labelFontSize: TextUnit,
    labelLineHeight: TextUnit,
    cornerPercent: Int,
    useInitialFallback: Boolean,
    editMode: Boolean,
    interactionEnabled: Boolean,
    dragEnabled: Boolean,
    editPhase: Float,
    isDraggedSource: Boolean,
    isMergeTarget: Boolean,
    folderDrop: HomeFolderDrop?,
    isOpenFolderSource: Boolean,
    repulseTarget: Offset,
    hoveredIconState: State<ComponentName?>,
    isScrolling: () -> Boolean,
    isCurrentPage: () -> Boolean,
    isEntranceActive: () -> Boolean,
    isOverlayHidden: () -> Boolean,
    viewportProvider: () -> Float,
    computeVisuals: (Int, Int, Int, Int, Float, Boolean, TileVisuals) -> Unit,
    cachedBlur: (Float) -> BlurEffect?,
    onBoundsChanged: (ComponentName, ComposeRect) -> Unit,
    onSettledIconAnchor: (ComposeRect) -> Unit,
    onLabelBaselineMeasured: (Float) -> Unit,
    onDisposeTile: (ComponentName) -> Unit,
    onEnterEditAndDragStart: (Offset, Offset) -> Unit,
    onOpenAppMenu: (LaunchableApp) -> Unit,
    onOpenItem: () -> Unit,
) {
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    val appItem = item as? HomeGridItem.App
    val folderItem = item as? HomeGridItem.Folder
    val tileCorner = if (folderItem != null) 50 else cornerPercent
    val tileShape = remember(tileCorner) { RoundedCornerShape(percent = tileCorner) }
    val hovered by remember(item.componentKey, hoveredIconState, editMode) {
        derivedStateOf { !editMode && hoveredIconState.value == item.componentKey }
    }
    val visuals = remember { TileVisuals() }
    val slotCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val iconCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val labelCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var lastFirstBaselinePx by remember { mutableFloatStateOf(0f) }
    val iconPxLocal = with(density) { iconSize.toPx() }
    val labelGapPxLocal = with(density) { labelGap.toPx() }
    val labelHeightPxLocal = with(density) { maxOf(labelLineHeight.toPx(), labelFontSize.toPx() * 1.25f) }

    fun computeStableIconRect(slotCoords: LayoutCoordinates): ComposeRect {
        val slotRect = slotCoords.boundsInWindow()
        val contentH = iconPxLocal + labelGapPxLocal + labelHeightPxLocal
        val iconTop = slotRect.top + (slotRect.height - contentH) / 2f
        val iconLeft = slotRect.center.x - iconPxLocal / 2f
        return ComposeRect(iconLeft, iconTop, iconLeft + iconPxLocal, iconTop + iconPxLocal)
    }

    fun reportLabelBaseline() {
        val ic = iconCoordsRef[0]?.takeIf { it.isAttached } ?: return
        val lc = labelCoordsRef[0]?.takeIf { it.isAttached } ?: return
        val fb = lastFirstBaselinePx
        if (fb > 0f && !isScrolling() && !isEntranceActive() && isCurrentPage() && !editMode) {
            val iconBottom = ic.boundsInWindow().bottom
            val labelTop = lc.positionInWindow().y
            onLabelBaselineMeasured((labelTop - iconBottom) + fb)
        }
    }

    val settledOnPage by remember(page) {
        derivedStateOf { !isScrolling() && !isEntranceActive() && isCurrentPage() }
    }
    LaunchedEffect(settledOnPage, editMode) {
        if (settledOnPage) {
            slotCoordsRef[0]?.takeIf { it.isAttached }?.let { onBoundsChanged(item.componentKey, computeStableIconRect(it)) }
            if (!editMode) {
                iconCoordsRef[0]?.takeIf { it.isAttached }?.let { onSettledIconAnchor(it.boundsInWindow()) }
                reportLabelBaseline()
            }
        }
    }
    DisposableEffect(item.componentKey) {
        onDispose { onDisposeTile(item.componentKey) }
    }

    val lift = rememberIconLift(hovered, dampingRatio = .82f)
    val canLiftSpatially = remember(page, editMode) {
        { !editMode && !isScrolling() && isCurrentPage() && !isEntranceActive() }
    }

    val glideX = remember { Animatable(slotTargetX) }
    val glideY = remember { Animatable(slotTargetY) }
    LaunchedEffect(slotTargetX, slotTargetY) {
        coroutineScope {
            launch { glideX.animateTo(slotTargetX, spring(dampingRatio = 0.78f, stiffness = 360f)) }
            launch { glideY.animateTo(slotTargetY, spring(dampingRatio = 0.78f, stiffness = 360f)) }
        }
    }

    val repulseX by animateFloatAsState(
        targetValue = repulseTarget.x,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
        label = "TileRepulseX",
    )
    val repulseY by animateFloatAsState(
        targetValue = repulseTarget.y,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
        label = "TileRepulseY",
    )
    val mergeProgress by animateFloatAsState(
        targetValue = if (isMergeTarget) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f),
        label = "TileMergeProgress",
    )

    val phaseOffset = remember(item.id) { (item.id.hashCode() and 0xFF) * 0.09f }
    val floatAmpPx = with(density) { 2.6.dp.toPx() }
    val editFloatY = if (editMode && !isDraggedSource && !isMergeTarget && folderDrop == null) {
        sin(editPhase + phaseOffset) * floatAmpPx
    } else 0f
    val editTiltDeg = if (editMode && !isDraggedSource && !isMergeTarget && folderDrop == null) {
        cos(editPhase + phaseOffset * 1.7f) * 1.35f
    } else 0f

    Box(
        modifier
            .size(cell, rowHeight)
            .onGloballyPositioned { coords ->
                slotCoordsRef[0] = coords
                if (!isScrolling() && !isEntranceActive() && isCurrentPage()) {
                    onBoundsChanged(item.componentKey, computeStableIconRect(coords))
                }
            },
    ) {
        Column(
            Modifier.fillMaxSize().graphicsLayer {
                if (isOverlayHidden()) return@graphicsLayer
                val moving = isScrolling()
                val viewport = viewportProvider()
                computeVisuals(page, rowIndex, columnIndex, slots, viewport, moving, visuals)
                alpha = when {
                    isDraggedSource || isOpenFolderSource -> 0f
                    else -> visuals.opacity
                }
                scaleX = visuals.scale
                scaleY = visuals.scale
                val slotGlideX = glideX.value - slotTargetX
                val slotGlideY = glideY.value - slotTargetY
                translationX = visuals.tx + repulseX + slotGlideX
                translationY = visuals.ty + repulseY + slotGlideY + editFloatY
                rotationZ = editTiltDeg
                renderEffect = if (visuals.opacity > .01f && visuals.blurPx >= 1.5f) cachedBlur(visuals.blurPx) else null
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val dragModifier = if (editMode) {
                Modifier.pointerInput(item.id, editMode) {
                    detectDragGestures(
                        onDragStart = { localOffset ->
                            val coords = iconCoordsRef[0]?.takeIf { it.isAttached } ?: return@detectDragGestures
                            val center = Offset(coords.size.width / 2f, coords.size.height / 2f)
                            onEnterEditAndDragStart(coords.localToWindow(localOffset), coords.localToWindow(center))
                        },
                        onDrag = { change, _ -> change.consume() },
                    )
                }
            } else {
                Modifier.pointerInput(item.id, editMode) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { localOffset ->
                            val coords = iconCoordsRef[0]?.takeIf { it.isAttached } ?: return@detectDragGesturesAfterLongPress
                            val center = Offset(coords.size.width / 2f, coords.size.height / 2f)
                            onEnterEditAndDragStart(coords.localToWindow(localOffset), coords.localToWindow(center))
                        },
                        onDrag = { change, _ -> change.consume() },
                    )
                }
            }

            Box(
                Modifier
                    .size(iconSize)
                    .onGloballyPositioned { coords ->
                        iconCoordsRef[0] = coords
                        if (!isScrolling() && !isEntranceActive() && isCurrentPage() && !editMode) {
                            onSettledIconAnchor(coords.boundsInWindow())
                            reportLabelBaseline()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (appItem != null && mergeProgress > 0.01f && folderDrop == null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 0.92f + 0.26f * mergeProgress
                                scaleX = s
                                scaleY = s
                                alpha = mergeProgress
                            }
                            .clip(CircleShape)
                            .visionCircularGlassShell(alpha = mergeProgress, elevatedShadow = true),
                    )
                }

                if (folderDrop != null) {
                    val preview = folderItem ?: HomeGridItem.Folder(item.id, item.label, listOf(checkNotNull(appItem).app))
                    HomeFolderIcon(
                        folder = preview,
                        size = iconSize,
                        useInitialFallback = useInitialFallback,
                        incomingApp = folderDrop.incoming,
                        dropProgress = { folderDrop.progress.value },
                        forming = appItem != null,
                    )
                } else when (item) {
                    is HomeGridItem.App -> {
                        val innerScale = 1f - 0.16f * mergeProgress
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = innerScale
                                    scaleY = innerScale
                                },
                        ) {
                            HomeAppIcon(
                                item.app, iconSize, tileShape, tileCorner, lift.progress, lift.lifted,
                                canLiftSpatially = canLiftSpatially,
                                useInitialFallback = useInitialFallback,
                            )
                        }
                    }

                    is HomeGridItem.Folder -> {
                        HomeFolderIcon(
                            folder = item,
                            size = iconSize,
                            useInitialFallback = useInitialFallback,
                            mergeHoverScale = 1f + 0.18f * mergeProgress,
                        )
                    }
                }

                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(tileShape)
                        .then(if (interactionEnabled && dragEnabled) dragModifier else Modifier)
                        .clickable(
                            enabled = interactionEnabled,
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenItem,
                        )
                        .semantics { contentDescription = item.label },
                )

                if (editMode && appItem != null && mergeProgress < 0.05f && !isDraggedSource) {
                    HomeMoreBadge(
                        onClick = { onOpenAppMenu(appItem.app) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = (-4).dp, y = (-4).dp),
                    )
                }
            }
            Spacer(Modifier.height(labelGap))
            val labelBoxHeight = with(density) { maxOf(labelLineHeight.toPx(), labelFontSize.toPx() * 1.25f).toDp() }
            Box(
                Modifier
                    .width(labelWidth)
                    .height(labelBoxHeight),
                contentAlignment = Alignment.Center,
            ) {
                HomeAppLabel(
                    item.label, item.shortLabel, labelFontSize, labelLineHeight,
                    hovered && !isScrolling() && !isEntranceActive(),
                )
            }
        }
    }
}

@Composable
private fun HomeQuickTuning(l: Language, settings: HomeMenuSettings, sizes: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (sizes) {
            HomeTuningSlider(Modifier.weight(1f), l("Icon size", "图标大小"), ICON_SIZE, settings)
            HomeTuningSlider(Modifier.weight(1f), l("Label size", "名称字号"), LABEL_SIZE, settings, " sp")
        } else {
            HomeTuningSlider(Modifier.weight(1f), l("Blur", "模糊"), BLUR, settings)
            HomeTuningSlider(Modifier.weight(1f), l("Icon rounding", "图标圆角"), ICON_ROUNDING, settings)
            if (!settings.enabled(VERTICAL_PAGING)) {
                HomeTuningSlider(Modifier.weight(1f), l("Page overlap", "页间重叠"), PAGE_OVERLAP, settings)
            }
        }
    }
}

@Composable
private fun HomeTuningSlider(
    modifier: Modifier, label: String, option: HomeMenuOption, settings: HomeMenuSettings, suffix: String = "%",
) {
    Column(modifier) {
        Text("$label · ${settings[option]}$suffix", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        QuestSlider(
            settings[option].toFloat(), { settings[option] = it.toInt() },
            valueRange = option.range.first.toFloat()..option.range.last.toFloat(),
            onValueChangeFinished = { settings.save(option) },
            modifier = Modifier.height(44.dp).semantics { contentDescription = label },
        )
    }
}

@Composable
private fun HomeAppLabel(
    label: String,
    shortLabel: String,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    hovered: Boolean,
    onTextPositioned: ((LayoutCoordinates) -> Unit)? = null,
    onBaselineMeasured: ((Float) -> Unit)? = null,
) {
    val density = LocalDensity.current
    val textSizePx = with(density) { fontSize.toPx() }
    val lineHeightPx = with(density) { lineHeight.toPx() }
    val alignedPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            typeface = homeLabelTypeface
        }
    }
    var measuredWidthPx by remember { mutableFloatStateOf(0f) }
    val overflows = remember(shortLabel, textSizePx, measuredWidthPx) {
        if (measuredWidthPx <= 0f) false else {
            alignedPaint.textSize = textSizePx
            alignedPaint.measureText(shortLabel) > measuredWidthPx + 0.5f
        }
    }
    val truncated = shortLabel.length < label.length
    val scrolling = hovered && (overflows || truncated)

    if (!scrolling) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    measuredWidthPx = coords.size.width.toFloat()
                    onTextPositioned?.invoke(coords)
                },
        ) {
            drawIntoCanvas { canvas ->
                drawHomeAlignedLabel(
                    canvas = canvas.nativeCanvas,
                    paint = alignedPaint,
                    text = shortLabel,
                    centerX = size.width / 2f,
                    topY = 0f,
                    maxWidthPx = size.width,
                    lineHeightPx = lineHeightPx,
                    textSizePx = textSizePx,
                )
            }
        }
        return
    }

    val style = MaterialTheme.typography.bodyMedium.copy(
        fontSize = fontSize, lineHeight = lineHeight, fontWeight = FontWeight.Medium, letterSpacing = 0.sp,
    )
    val widthLimit = if (truncated) {
        val width = rememberTextMeasurer().measure(shortLabel, style = style, maxLines = 1, softWrap = false).size.width
        with(density) { width.toDp() }
    } else Dp.Unspecified
    Text(
        label,
        modifier = Modifier
            .widthIn(max = widthLimit)
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val fade = (12.dp.toPx() / size.width.coerceAtLeast(1f)).coerceAtMost(.25f)
                val mask = Brush.horizontalGradient(
                    0f to Color.Transparent, fade to Color.Black,
                    1f - fade to Color.Black, 1f to Color.Transparent,
                    endX = size.width.coerceAtLeast(1f),
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(mask, blendMode = BlendMode.DstIn)
                }
            }
            .basicMarquee(iterations = Int.MAX_VALUE),
        color = Color.White,
        textAlign = if (overflows) TextAlign.Start else TextAlign.Center,
        style = style,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { layout -> onBaselineMeasured?.invoke(layout.firstBaseline) },
    )
}

@Composable
internal fun HomeDraggedIcon(
    item: HomeGridItem,
    iconSize: Dp,
    cornerPercent: Int,
    useInitialFallback: Boolean,
    mergeReady: Boolean,
    rebound: Float,
    centerInRoot: () -> Offset,
    landingCenterInRoot: Offset?,
    folderDropProgress: Animatable<Float, AnimationVector1D>? = null,
    folderDropScale: Float = 1f,
    onLanded: () -> Unit,
) {
    val iconPx = with(LocalDensity.current) { iconSize.toPx() }
    val lift = remember { Animatable(0f) }
    val returnProgress = remember { Animatable(0f) }
    val landingProgress = folderDropProgress ?: returnProgress
    val latestOnLanded by rememberUpdatedState(onLanded)
    val isLanding = landingCenterInRoot != null
    LaunchedEffect(isLanding, mergeReady, folderDropProgress) {
        if (folderDropProgress != null) {
            coroutineScope {
                launch { lift.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
                landingProgress.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            }
            latestOnLanded()
        } else if (isLanding) {
            val distance = (checkNotNull(landingCenterInRoot) - centerInRoot()).getDistance()
            val travel = (distance / iconPx.coerceAtLeast(1f)).coerceAtMost(5f)
            val damping = 1f - rebound * (0.62f - travel * 0.038f)
            coroutineScope {
                launch { lift.animateTo(0f, tween(220, easing = FastOutSlowInEasing)) }
                landingProgress.animateTo(
                    1f,
                    spring(
                        dampingRatio = damping,
                        stiffness = 490f - travel * 45f,
                        visibilityThreshold = (0.5f / distance.coerceAtLeast(1f)).coerceAtMost(0.03f),
                    ),
                )
            }
            latestOnLanded()
        } else {
            landingProgress.snapTo(0f)
            lift.animateTo(
                if (mergeReady) 0.55f else 1f,
                spring(dampingRatio = 0.82f, stiffness = 420f),
            )
        }
    }

    val app = (item as? HomeGridItem.App)?.app
    val corner = if (app == null) 50 else cornerPercent
    val shape = remember(corner) { RoundedCornerShape(percent = corner) }
    val bitmap = remember(item, useInitialFallback) {
        when (item) {
            is HomeGridItem.App ->
                item.app.fallbackInitialIcon?.takeIf { useInitialFallback }
                    ?: item.app.iconLayers?.flatten() ?: item.app.icon
            is HomeGridItem.Folder ->
                HomeLayoutStore.getOrRenderFolderBitmap(item, useInitialFallback).asImageBitmap()
        }
    }
    var depthReady by remember(bitmap) { mutableStateOf(false) }
    val drawSize = if (folderDropProgress == null) iconSize else {
        iconSize * (1f + (folderDropScale - 1f) * folderDropProgress.value).coerceAtLeast(0.01f)
    }
    Box(
        Modifier
            .offset {
                val start = centerInRoot()
                val center = landingCenterInRoot?.let {
                    start + (it - start) * landingProgress.value
                } ?: start
                val halfIconPx = drawSize.toPx() / 2f
                IntOffset((center.x - halfIconPx).roundToInt(), (center.y - halfIconPx).roundToInt())
            }
            .size(drawSize)
            .zIndex(32f),
    ) {
        if (!depthReady) {
            LayeredIcon(bitmap, null, shape, Modifier.fillMaxSize().graphicsLayer {
                val amount = lift.value
                translationY = -8.dp.toPx() * amount
                val scale = 1f + 0.08f * amount
                scaleX = scale
                scaleY = scale
                this.shape = shape
                shadowElevation = 12.dp.toPx() * amount
            })
        }
        HomeIconDepthSurface(bitmap, lift.asState(), false, corner, Modifier.matchParentSize()) {
            depthReady = it
        }
    }
}

@Composable
internal fun HomeAppIcon(
    app: LaunchableApp,
    size: Dp,
    iconShape: Shape,
    cornerPercent: Int,
    lift: State<Float>,
    lifted: Boolean,
    canLiftSpatially: () -> Boolean,
    useInitialFallback: Boolean = true,
) {
    var spatial by remember { mutableStateOf(false) }
    val keepSurface by remember(lift) { derivedStateOf { lift.value > .001f } }
    val raised = lifted || keepSurface
    val allowSpatialLift = raised && canLiftSpatially()
    LaunchedEffect(raised, allowSpatialLift) { if (!raised || !allowSpatialLift) spatial = false }
    val showInitial = useInitialFallback && app.fallbackInitialIcon != null
    val baseIcon = if (showInitial) app.fallbackInitialIcon!! else app.icon
    val layers = if (showInitial) null else app.iconLayers
    if (!raised) {
        LayeredIcon(layers?.background ?: baseIcon, layers?.foreground, iconShape, Modifier.size(size))
        return
    }

    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (layers != null) {
            Image(
                layers.background, null, Modifier.fillMaxSize().clip(iconShape),
                filterQuality = FilterQuality.High,
            )
        }
        if (layers == null) {
            Box(Modifier.fillMaxSize().drawBehind {
                val amount = lift.value.coerceIn(0f, 1f)
                val shadowCenter = center + Offset(2.dp.toPx(), 5.dp.toPx()) * amount
                val radius = this.size.minDimension * .55f
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color.Black.copy(alpha = .19f),
                        .62f to Color.Black.copy(alpha = .14f),
                        1f to Color.Transparent,
                        center = shadowCenter, radius = radius,
                    ),
                    radius = radius, center = shadowCenter, alpha = amount,
                )
            })
        } else {
            Image(
                layers.foreground, null,
                Modifier.fillMaxSize().graphicsLayer {
                    val amount = lift.value.coerceIn(0f, 1f)
                    alpha = amount * .18f
                    translationX = 3.dp.toPx() * amount
                    translationY = 5.dp.toPx() * amount
                }.blur(6.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
                colorFilter = ColorFilter.tint(Color.Black), filterQuality = FilterQuality.High,
            )
        }
        Image(
            layers?.foreground ?: baseIcon, null,
            Modifier.fillMaxSize().graphicsLayer {
                val amount = lift.value.coerceIn(0f, 1.08f)
                translationY = -8.dp.toPx() * amount
                alpha = if (spatial && allowSpatialLift) 0f else 1f
                shape = iconShape
                clip = true
            },
            filterQuality = FilterQuality.High,
        )
        if (raised && allowSpatialLift) {
            HomeIconDepthSurface(layers?.foreground ?: baseIcon, lift, layers != null, cornerPercent, Modifier.matchParentSize()) { spatial = it }
        }
    }
}
