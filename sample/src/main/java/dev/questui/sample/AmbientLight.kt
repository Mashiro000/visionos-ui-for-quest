package dev.questui.sample

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.Image
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal const val HEADSET_CAMERA = "horizonos.permission.HEADSET_CAMERA"

internal fun Context.supportsAmbientLight(): Boolean {
    if (!Build.MANUFACTURER.equals("Oculus", true) && !Build.MANUFACTURER.equals("Meta", true)) return false
    return runCatching { packageManager.getPermissionInfo(HEADSET_CAMERA, 0) }.isSuccess
}

private object AmbientLight {
    var color by mutableStateOf<Color?>(null)
        private set
    private var subscribers = 0
    private var sampler: AmbientCameraSampler? = null

    fun acquire(context: Context) {
        subscribers++
        if (subscribers == 1) {
            val active = AmbientCameraSampler(context.applicationContext) { color = it }
            sampler = active
            active.start()
        }
    }

    fun release() {
        if (--subscribers == 0) {
            sampler?.close()
            sampler = null
        }
    }
}

@Composable
internal fun rememberAmbientLight(enabled: Boolean): Color? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(context, lifecycle, enabled) {
        var acquired = false
        fun sync(active: Boolean) {
            val acquire = active && enabled && context.supportsAmbientLight() &&
                context.checkSelfPermission(HEADSET_CAMERA) == PackageManager.PERMISSION_GRANTED
            if (acquire == acquired) return
            acquired = acquire
            if (acquire) AmbientLight.acquire(context) else AmbientLight.release()
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) sync(true)
            if (event == Lifecycle.Event.ON_PAUSE) sync(false)
        }
        lifecycle.addObserver(observer)
        sync(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        onDispose {
            lifecycle.removeObserver(observer)
            sync(false)
        }
    }
    return if (enabled && context.checkSelfPermission(HEADSET_CAMERA) == PackageManager.PERMISSION_GRANTED) {
        AmbientLight.color
    } else null
}

private class AmbientCameraSampler(
    private val context: Context,
    private val publish: (Color?) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("QuestAmbientLight").apply { start() }
    private val worker = Handler(thread.looper)
    @Volatile private var closed = false
    private var camera: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var reader: ImageReader? = null
    private var sampledAt = -1500L

    @SuppressLint("MissingPermission")
    fun start() {
        worker.post {
            runCatching {
                val manager = context.getSystemService(CameraManager::class.java)
                val source = CameraCharacteristics.Key("com.meta.extra_metadata.camera_source", Int::class.javaObjectType)
                val id = manager.cameraIdList.first { id ->
                    runCatching { manager.getCameraCharacteristics(id).get(source) == 0 }.getOrDefault(false)
                }
                val size = manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(ImageFormat.YUV_420_888)
                    ?.minByOrNull { it.width.toLong() * it.height }
                    ?: error("No YUV output")
                if (closed) return@post
                val output = ImageReader.newInstance(size.width, size.height, ImageFormat.YUV_420_888, 2)
                reader = output
                output.setOnImageAvailableListener({ stream ->
                    runCatching {
                        stream.acquireLatestImage()?.use { image ->
                            val now = SystemClock.uptimeMillis()
                            if (!closed && now - sampledAt >= 1500L) {
                                sampledAt = now
                                image.ambientTint()?.let(::report)
                            }
                        }
                    }
                }, worker)
                manager.openCamera(id, object : CameraDevice.StateCallback() {
                    override fun onOpened(device: CameraDevice) {
                        if (closed) device.close() else {
                            camera = device
                            configure(device, output)
                        }
                    }

                    override fun onDisconnected(device: CameraDevice) {
                        device.close()
                        fail()
                    }

                    override fun onError(device: CameraDevice, error: Int) {
                        device.close()
                        fail()
                    }
                }, worker)
            }.onFailure { fail() }
        }
    }

    @Suppress("DEPRECATION")
    private fun configure(device: CameraDevice, output: ImageReader) {
        runCatching {
            device.createCaptureSession(listOf(output.surface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(value: CameraCaptureSession) {
                    if (closed) {
                        value.close()
                        return
                    }
                    session = value
                    runCatching {
                        val request = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                        request.addTarget(output.surface)
                        value.setRepeatingRequest(request.build(), null, worker)
                    }.onFailure { fail() }
                }

                override fun onConfigureFailed(value: CameraCaptureSession) {
                    value.close()
                    fail()
                }
            }, worker)
        }.onFailure { fail() }
    }

    private fun report(color: Color?) {
        main.post { if (!closed) publish(color) }
    }

    private fun fail() {
        disposeCamera()
        report(null)
    }

    fun close() {
        closed = true
        worker.post {
            disposeCamera()
            thread.quitSafely()
        }
    }

    private fun disposeCamera() {
        session?.close()
        camera?.close()
        reader?.close()
        session = null
        camera = null
        reader = null
    }
}

private fun Image.ambientTint(): Color? {
    val channels = planes
    if (channels.size < 3) return null
    var red = 0f
    var green = 0f
    var blue = 0f
    var count = 0
    for (row in 1..9) {
        for (column in 1..12) {
            val x = width * column / 13
            val y = height * row / 10
            val luma = channels[0].read(x, y) ?: continue
            val u = (channels[1].read(x / 2, y / 2) ?: continue) - 128
            val v = (channels[2].read(x / 2, y / 2) ?: continue) - 128
            red += (luma + 1.402f * v).coerceIn(0f, 255f)
            green += (luma - 0.344136f * u - 0.714136f * v).coerceIn(0f, 255f)
            blue += (luma + 1.772f * u).coerceIn(0f, 255f)
            count++
        }
    }
    if (count == 0) return null
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV((red / count).toInt(), (green / count).toInt(), (blue / count).toInt(), hsv)
    hsv[1] = (hsv[1] * 0.72f).coerceIn(0f, 0.38f)
    hsv[2] = (0.16f + hsv[2] * 0.22f).coerceIn(0.16f, 0.36f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun Image.Plane.read(x: Int, y: Int): Int? {
    val index = y * rowStride + x * pixelStride
    return if (index < buffer.limit()) buffer.get(index).toInt() and 0xFF else null
}
