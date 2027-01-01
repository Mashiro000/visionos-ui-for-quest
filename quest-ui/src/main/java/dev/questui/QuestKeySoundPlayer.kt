package dev.questui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class QuestKeySoundStyle(val id: String, val label: String, val description: String) {
    CRISP("CRISP", "清脆轻点", "轻快短促，类似主流手机键盘手感"),
    SOFT("SOFT", "温润短音", "圆润收敛，类似经典轻敲风格"),
    BLUE("BLUE", "机械青轴", "清脆段落感与回弹双声"),
    BROWN("BROWN", "机械茶轴", "微段落反馈，温和触底"),
    RED("RED", "机械红轴", "线性柔和，直上直下"),
    TOPRE("TOPRE", "静电容", "闷润低沉，类似麻将音"),
    TYPEWRITER("TYPEWRITER", "打字机", "复古金属敲击脆响"),
    BUBBLE("BUBBLE", "水滴气泡", "轻柔空灵的上扬音色"),
    WOOD("WOOD", "木质敲击", "暖色低频木鱼轻敲"),
    SYSTEM("SYSTEM", "系统默认", "调用系统按键音（受系统音效音量控制）");

    companion object {
        fun fromId(id: String?): QuestKeySoundStyle = when (id?.uppercase()) {
            "MECHANICAL" -> BLUE // Migrate legacy id
            else -> entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CRISP
        }
    }
}

enum class QuestKeySoundKind { KEY, SPACE, DELETE, RETURN, CANDIDATE }

/**
 * Low-latency synthesized key press sound player using SoundPool over USAGE_MEDIA
 * so key clicks are always audible on Meta Quest / Horizon OS even when STREAM_SYSTEM is muted.
 *
 * Also supports optional custom sound packs placed in `<filesDir>/ime_sound_pack/`
 * with filenames `key.wav`, `space.wav`, `delete.wav`, `enter.wav` (or `.ogg`).
 */
object QuestKeySoundPlayer {
    private const val SAMPLE_RATE = 44100
    private val lock = Any()
    private var pool: SoundPool? = null
    private val soundIds = HashMap<String, Int>()
    private val loadedIds = HashSet<Int>()
    private val pendingPlays = HashMap<Int, Float>()

    // Deterministic low-latency PCM mixer for synthesized key clicks (never drops clicks on Quest 3)
    private data class ActiveVoice(val pcm: ShortArray, val volume: Float, var pos: Int = 0)
    private val pcmCache = HashMap<String, ShortArray>()
    private val activeVoices = CopyOnWriteArrayList<ActiveVoice>()
    private val mixerRunning = AtomicBoolean(false)
    private val lastVoiceTimeMs = AtomicLong(0L)
    @Volatile private var mixerThread: Thread? = null

    private fun getOrSynthesizePcm(style: QuestKeySoundStyle, kind: QuestKeySoundKind): ShortArray {
        val key = "${style.id}_${kind.name}"
        synchronized(pcmCache) {
            return pcmCache.getOrPut(key) { synthesize(style, kind) }
        }
    }

    private fun ensureMixerRunning() {
        lastVoiceTimeMs.set(System.currentTimeMillis())
        if (mixerRunning.compareAndSet(false, true)) {
            mixerThread = Thread({
                var track: AudioTrack? = null
                try {
                    val chunkSamples = 256 // ~5.8ms per mix chunk for ultra-low latency
                    val minBuf = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ).coerceAtLeast(chunkSamples * 4)
                    track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                        .build()
                    track.play()

                    val mixBuf = ShortArray(chunkSamples)
                    while (mixerRunning.get()) {
                        val now = System.currentTimeMillis()
                        if (activeVoices.isEmpty() && now - lastVoiceTimeMs.get() > 15_000L) {
                            break
                        }
                        mixBuf.fill(0)
                        if (activeVoices.isNotEmpty()) {
                            val toRemove = ArrayList<ActiveVoice>()
                            for (voice in activeVoices) {
                                val remaining = voice.pcm.size - voice.pos
                                val count = minOf(chunkSamples, remaining)
                                val vol = voice.volume
                                val src = voice.pcm
                                val start = voice.pos
                                for (i in 0 until count) {
                                    val summed = mixBuf[i].toInt() + (src[start + i] * vol).toInt()
                                    mixBuf[i] = summed.coerceIn(-32767, 32767).toShort()
                                }
                                voice.pos += count
                                if (voice.pos >= voice.pcm.size) {
                                    toRemove.add(voice)
                                }
                            }
                            if (toRemove.isNotEmpty()) activeVoices.removeAll(toRemove.toSet())
                        }
                        track.write(mixBuf, 0, chunkSamples)
                    }
                } catch (_: Exception) {
                } finally {
                    mixerRunning.set(false)
                    runCatching { track?.stop() }
                    runCatching { track?.release() }
                }
            }, "QuestKeySoundMixer").apply {
                priority = Thread.MAX_PRIORITY
                isDaemon = true
                start()
            }
        }
    }

    fun customPackDir(context: Context): File =
        File(context.applicationContext.filesDir, "ime_sound_pack")

    fun hasCustomPack(context: Context): Boolean {
        val dir = customPackDir(context)
        return dir.isDirectory && listOf("key", "space", "delete", "enter").any { base ->
            File(dir, "$base.wav").isFile || File(dir, "$base.ogg").isFile
        }
    }

    private fun ensurePool(context: Context): SoundPool? {
        synchronized(lock) {
            pool?.let { return it }
            val attrs = AudioAttributes.Builder()
                // Quest 3 / Horizon OS defaults STREAM_SYSTEM to 0, while STREAM_MUSIC is audible.
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val created = runCatching {
                SoundPool.Builder()
                    .setMaxStreams(8)
                    .setAudioAttributes(attrs)
                    .build()
            }.getOrNull() ?: return null
            created.setOnLoadCompleteListener { sp, sampleId, status ->
                if (status == 0) {
                    val pendingVol = synchronized(lock) {
                        loadedIds.add(sampleId)
                        pendingPlays.remove(sampleId)
                    }
                    if (pendingVol != null && pendingVol > 0.005f) {
                        runCatching { sp.play(sampleId, pendingVol, pendingVol, 1, 0, 1.0f) }
                    }
                } else {
                    synchronized(lock) { pendingPlays.remove(sampleId) }
                }
            }
            pool = created
            return created
        }
    }

    private fun customFileFor(context: Context, kind: QuestKeySoundKind): File? {
        val dir = customPackDir(context)
        if (!dir.isDirectory) return null
        val names = when (kind) {
            QuestKeySoundKind.SPACE -> listOf("space", "key")
            QuestKeySoundKind.DELETE -> listOf("delete", "backspace", "key")
            QuestKeySoundKind.RETURN -> listOf("enter", "return", "key")
            QuestKeySoundKind.CANDIDATE -> listOf("candidate", "key")
            QuestKeySoundKind.KEY -> listOf("key")
        }
        for (name in names) {
            val wav = File(dir, "$name.wav")
            if (wav.isFile && wav.length() > 44L) return wav
            val ogg = File(dir, "$name.ogg")
            if (ogg.isFile && ogg.length() > 44L) return ogg
        }
        return null
    }

    private fun cacheKey(style: QuestKeySoundStyle, kind: QuestKeySoundKind, customFile: File?): String =
        if (customFile != null) "CUSTOM_${customFile.name}_${customFile.lastModified()}"
        else "${style.id}_${kind.name}"

    private fun preloadStyle(context: Context, soundPool: SoundPool, style: QuestKeySoundStyle) {
        if (style == QuestKeySoundStyle.SYSTEM) return
        QuestKeySoundKind.entries.forEach { kind ->
            val custom = customFileFor(context, kind)
            val key = cacheKey(style, kind, custom)
            if (key in soundIds) return@forEach
            val file = custom ?: ensureWavFile(context, style, kind) ?: return@forEach
            val id = runCatching { soundPool.load(file.absolutePath, 1) }.getOrDefault(0)
            if (id != 0) soundIds[key] = id
        }
    }

    fun play(
        context: Context,
        enabled: Boolean,
        style: QuestKeySoundStyle,
        volume: Float,
        kind: QuestKeySoundKind = QuestKeySoundKind.KEY,
    ) {
        if (!enabled || volume <= 0.005f) return
        val clamped = volume.coerceIn(0f, 1f)
        if (style == QuestKeySoundStyle.SYSTEM) {
            val am = context.getSystemService(AudioManager::class.java) ?: return
            val fx = when (kind) {
                QuestKeySoundKind.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                QuestKeySoundKind.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                QuestKeySoundKind.RETURN -> AudioManager.FX_KEYPRESS_RETURN
                QuestKeySoundKind.CANDIDATE -> AudioManager.FX_KEY_CLICK
                QuestKeySoundKind.KEY -> AudioManager.FX_KEY_CLICK
            }
            runCatching { am.playSoundEffect(fx, clamped) }
            return
        }

        val custom = customFileFor(context, kind)
        if (custom == null) {
            // Built-in synthesized sounds play directly through our warm low-latency AudioTrack mixer
            // so rapid keystrokes and post-idle taps NEVER drop a single click!
            val pcm = getOrSynthesizePcm(style, kind)
            if (activeVoices.size > 12) activeVoices.removeAt(0)
            activeVoices.add(ActiveVoice(pcm, clamped))
            ensureMixerRunning()
            return
        }

        val soundPool = ensurePool(context) ?: return
        val key = cacheKey(style, kind, custom)
        val id = synchronized(lock) {
            soundIds[key] ?: run {
                val loaded = runCatching { soundPool.load(custom.absolutePath, 1) }.getOrDefault(0)
                if (loaded != 0) soundIds[key] = loaded
                loaded
            }
        }
        if (id == 0) return
        val isReady = synchronized(lock) {
            if (id in loadedIds) {
                true
            } else {
                pendingPlays[id] = clamped
                false
            }
        }
        if (isReady) {
            runCatching { soundPool.play(id, clamped, clamped, 1, 0, 1.0f) }
        }
    }

    fun playPreview(
        context: Context,
        style: QuestKeySoundStyle,
        volume: Float,
        kind: QuestKeySoundKind = QuestKeySoundKind.KEY,
    ) {
        play(context, enabled = true, style = style, volume = volume, kind = kind)
    }

    fun warmUp(context: Context, style: QuestKeySoundStyle) {
        if (style == QuestKeySoundStyle.SYSTEM) return
        QuestKeySoundKind.entries.forEach { kind ->
            if (customFileFor(context, kind) == null) {
                getOrSynthesizePcm(style, kind)
            }
        }
        val soundPool = ensurePool(context) ?: return
        synchronized(lock) { preloadStyle(context.applicationContext, soundPool, style) }
    }

    fun release() {
        mixerRunning.set(false)
        activeVoices.clear()
        synchronized(lock) {
            runCatching { pool?.release() }
            pool = null
            soundIds.clear()
            loadedIds.clear()
            pendingPlays.clear()
        }
    }

    private fun ensureWavFile(
        context: Context,
        style: QuestKeySoundStyle,
        kind: QuestKeySoundKind,
    ): File? = runCatching {
        val dir = File(context.cacheDir, "quest_ime_sounds_v2").apply { mkdirs() }
        val file = File(dir, "${style.id.lowercase()}_${kind.name.lowercase()}.wav")
        if (file.isFile && file.length() > 44L) return file
        val samples = synthesize(style, kind)
        writeWav(file, samples)
        file
    }.getOrNull()

    private fun synthesize(style: QuestKeySoundStyle, kind: QuestKeySoundKind): ShortArray {
        val durationMs = when (style) {
            QuestKeySoundStyle.CRISP -> when (kind) {
                QuestKeySoundKind.SPACE -> 36; QuestKeySoundKind.RETURN -> 40; QuestKeySoundKind.DELETE -> 26; QuestKeySoundKind.CANDIDATE -> 28; QuestKeySoundKind.KEY -> 30
            }
            QuestKeySoundStyle.SOFT -> when (kind) {
                QuestKeySoundKind.SPACE -> 44; QuestKeySoundKind.RETURN -> 48; QuestKeySoundKind.DELETE -> 32; QuestKeySoundKind.CANDIDATE -> 34; QuestKeySoundKind.KEY -> 36
            }
            QuestKeySoundStyle.BLUE -> when (kind) {
                QuestKeySoundKind.SPACE -> 48; QuestKeySoundKind.RETURN -> 52; QuestKeySoundKind.DELETE -> 36; QuestKeySoundKind.CANDIDATE -> 32; QuestKeySoundKind.KEY -> 42
            }
            QuestKeySoundStyle.BROWN -> when (kind) {
                QuestKeySoundKind.SPACE -> 44; QuestKeySoundKind.RETURN -> 48; QuestKeySoundKind.DELETE -> 34; QuestKeySoundKind.CANDIDATE -> 30; QuestKeySoundKind.KEY -> 38
            }
            QuestKeySoundStyle.RED -> when (kind) {
                QuestKeySoundKind.SPACE -> 42; QuestKeySoundKind.RETURN -> 44; QuestKeySoundKind.DELETE -> 30; QuestKeySoundKind.CANDIDATE -> 28; QuestKeySoundKind.KEY -> 34
            }
            QuestKeySoundStyle.TOPRE -> when (kind) {
                QuestKeySoundKind.SPACE -> 54; QuestKeySoundKind.RETURN -> 58; QuestKeySoundKind.DELETE -> 40; QuestKeySoundKind.CANDIDATE -> 36; QuestKeySoundKind.KEY -> 46
            }
            QuestKeySoundStyle.TYPEWRITER -> when (kind) {
                QuestKeySoundKind.SPACE -> 56; QuestKeySoundKind.RETURN -> 72; QuestKeySoundKind.DELETE -> 42; QuestKeySoundKind.CANDIDATE -> 38; QuestKeySoundKind.KEY -> 48
            }
            QuestKeySoundStyle.BUBBLE -> when (kind) {
                QuestKeySoundKind.SPACE -> 48; QuestKeySoundKind.RETURN -> 56; QuestKeySoundKind.DELETE -> 36; QuestKeySoundKind.CANDIDATE -> 42; QuestKeySoundKind.KEY -> 40
            }
            QuestKeySoundStyle.WOOD -> when (kind) {
                QuestKeySoundKind.SPACE -> 50; QuestKeySoundKind.RETURN -> 54; QuestKeySoundKind.DELETE -> 36; QuestKeySoundKind.CANDIDATE -> 34; QuestKeySoundKind.KEY -> 42
            }
            QuestKeySoundStyle.SYSTEM -> 20
        }
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(style.ordinal * 41 + kind.ordinal * 19)

        val baseFreq = when (kind) {
            QuestKeySoundKind.SPACE -> 185.0
            QuestKeySoundKind.RETURN -> 320.0
            QuestKeySoundKind.DELETE -> 410.0
            QuestKeySoundKind.CANDIDATE -> 520.0
            QuestKeySoundKind.KEY -> 360.0
        }

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val v = when (style) {
                QuestKeySoundStyle.CRISP -> {
                    val env = exp(-t * 170.0)
                    val click = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 920.0) * 0.44
                    val tone = sin(2.0 * PI * (baseFreq * (1.0 + 0.42 * exp(-t * 420.0))) * t)
                    (tone * env * 0.66 + click) * 0.90
                }
                QuestKeySoundStyle.SOFT -> {
                    val attack = (t / 0.0020).coerceIn(0.0, 1.0)
                    val env = attack * exp(-t * 115.0)
                    val tone = sin(2.0 * PI * (baseFreq * 0.76) * t)
                    val harm = 0.24 * sin(2.0 * PI * (baseFreq * 1.52) * t)
                    val air = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 700.0) * 0.14
                    (tone + harm) * env * 0.76 + air
                }
                QuestKeySoundStyle.BLUE -> {
                    val pop = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 720.0) * 0.65
                    val click = sin(2.0 * PI * (baseFreq * 4.6) * t) * exp(-t * 1150.0) * 0.50
                    val body = sin(2.0 * PI * (baseFreq * 0.9) * t) * exp(-t * 170.0) * 0.44
                    val t2 = (t - 0.015).coerceAtLeast(0.0)
                    val rebound = if (t >= 0.015) sin(2.0 * PI * (baseFreq * 2.9) * t2) * exp(-t2 * 960.0) * 0.28 else 0.0
                    (pop + click + body + rebound) * 0.85
                }
                QuestKeySoundStyle.BROWN -> {
                    val bump = sin(2.0 * PI * (baseFreq * 1.8) * t) * exp(-t * 460.0) * 0.45
                    val thock = sin(2.0 * PI * (baseFreq * 0.72) * t) * exp(-t * 145.0) * 0.60
                    val grit = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 620.0) * 0.28
                    (bump + thock + grit) * 0.86
                }
                QuestKeySoundStyle.RED -> {
                    val attack = (t / 0.0018).coerceIn(0.0, 1.0)
                    val thud = sin(2.0 * PI * (baseFreq * 0.62) * t) * attack * exp(-t * 165.0) * 0.72
                    val brush = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 480.0) * 0.24
                    (thud + brush) * 0.88
                }
                QuestKeySoundStyle.TOPRE -> {
                    val attack = (t / 0.0024).coerceIn(0.0, 1.0)
                    val low = sin(2.0 * PI * (baseFreq * 0.48) * t) * attack * exp(-t * 110.0) * 0.75
                    val mid = sin(2.0 * PI * (baseFreq * 1.15) * t) * exp(-t * 210.0) * 0.34
                    val t2 = (t - 0.010).coerceAtLeast(0.0)
                    val cup = if (t >= 0.010) sin(2.0 * PI * (baseFreq * 0.82) * t2) * exp(-t2 * 150.0) * 0.26 else 0.0
                    (low + mid + cup) * 0.90
                }
                QuestKeySoundStyle.TYPEWRITER -> {
                    val metal = sin(2.0 * PI * (baseFreq * 5.8) * t) * exp(-t * 650.0) * 0.42
                    val clack = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 480.0) * 0.62
                    val bell = if (kind == QuestKeySoundKind.RETURN) {
                        sin(2.0 * PI * 1480.0 * t) * exp(-t * 70.0) * 0.32
                    } else 0.0
                    (metal + clack + bell) * 0.86
                }
                QuestKeySoundStyle.BUBBLE -> {
                    val sweep = baseFreq * (1.0 + 0.95 * (1.0 - exp(-t * 140.0)))
                    val attack = (t / 0.0025).coerceIn(0.0, 1.0)
                    val env = attack * exp(-t * 125.0)
                    sin(2.0 * PI * sweep * t) * env * 0.86
                }
                QuestKeySoundStyle.WOOD -> {
                    val f = baseFreq * 0.88
                    val env = exp(-t * 135.0)
                    val hollow = sin(2.0 * PI * f * t) * 0.70 + sin(2.0 * PI * (f * 2.12) * t) * exp(-t * 260.0) * 0.35
                    val tap = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 900.0) * 0.22
                    (hollow * env + tap) * 0.90
                }
                QuestKeySoundStyle.SYSTEM -> 0.0
            }
            val clamped = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt()
            out[i] = clamped.toShort()
        }
        return out
    }

    private fun writeWav(file: File, samples: ShortArray) {
        val dataBytes = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcm = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcm.putShort(s)

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcm.array())
        }
    }
}
