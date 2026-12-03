package dev.questui

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineZipformer2CtcModelConfig
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Requests runtime permission from a foreground Activity when opened from the IME. */
class QuestImeMicrophonePermissionActivity : ComponentActivity() {
    private val request = registerForActivityResult(ActivityResultContracts.RequestPermission()) { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) request.launch(Manifest.permission.RECORD_AUDIO)
    }
}

internal enum class DictationPhase { Idle, NeedsPermission, Starting, Listening, Processing, Finished, Error }

private object QuestLocalAsr {
    private var recognizer: OnlineRecognizer? = null
    private var failed = false

    fun getOrCreate(context: Context): OnlineRecognizer? = synchronized(this) {
        recognizer?.let { return@synchronized it }
        if (failed) return@synchronized null
        val assets = context.applicationContext.assets
        val hasAssets = runCatching {
            assets.open("quest_asr/model.int8.onnx").close()
            assets.open("quest_asr/tokens.txt").close()
            true
        }.getOrDefault(false)
        if (!hasAssets) {
            failed = true
            return@synchronized null
        }
        val created = runCatching {
            val config = OnlineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                modelConfig = OnlineModelConfig(
                    zipformer2Ctc = OnlineZipformer2CtcModelConfig(model = "quest_asr/model.int8.onnx"),
                    tokens = "quest_asr/tokens.txt",
                    numThreads = 2,
                    debug = false,
                    provider = "cpu",
                ),
                enableEndpoint = true,
                endpointConfig = EndpointConfig(
                    rule1 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 3.2f, minUtteranceLength = 0.0f),
                    rule2 = EndpointRule(mustContainNonSilence = true, minTrailingSilence = 1.6f, minUtteranceLength = 0.0f),
                    rule3 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 0.0f, minUtteranceLength = 25.0f),
                ),
                decodingMethod = "greedy_search",
            )
            OnlineRecognizer(assetManager = assets, config = config)
        }.getOrNull()
        if (created == null) {
            failed = true
        } else {
            recognizer = created
        }
        created
    }
}

internal class QuestImeDictation(
    private val context: Context,
    private val onResult: (String) -> Unit,
) {
    var phase by mutableStateOf(DictationPhase.Idle)
        private set
    var errorMessage by mutableStateOf(R.string.quest_dictation_unavailable)
        private set
    var partialText by mutableStateOf("")
        private set
    var level by mutableFloatStateOf(0f)
        private set

    val active get() = sessionJob?.isActive == true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sessionJob: Job? = null
    private val stopRequested = AtomicBoolean(false)
    private val cancelRequested = AtomicBoolean(false)
    @Volatile
    private var activeRecord: AudioRecord? = null

    fun toggle(@Suppress("UNUSED_PARAMETER") language: String) {
        if (active) {
            if (stopRequested.compareAndSet(false, true)) {
                phase = DictationPhase.Processing
                runCatching { activeRecord?.stop() }
            }
            return
        }
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            phase = DictationPhase.NeedsPermission
            partialText = ""
            level = 0f
            return
        }
        stopRequested.set(false)
        cancelRequested.set(false)
        partialText = ""
        level = 0f
        phase = DictationPhase.Starting
        sessionJob = scope.launch { runSession() }
    }

    @SuppressLint("MissingPermission")
    private suspend fun runSession() {
        val recognizer = withContext(Dispatchers.IO) { QuestLocalAsr.getOrCreate(context) }
        if (cancelRequested.get()) return
        if (recognizer == null) {
            showError(R.string.quest_dictation_unavailable)
            return
        }

        val finalText = withContext(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuffer <= 0) return@withContext null
            val bufferSize = maxOf(minBuffer * 2, sampleRate / 2 * 2)
            val record = createAudioRecord(sampleRate, bufferSize) ?: return@withContext null
            activeRecord = record
            val stream = recognizer.createStream()
            val chunk = ShortArray(1600) // 100 ms at 16 kHz
            var latestText = ""
            try {
                record.startRecording()
                if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    return@withContext null
                }
                withContext(Dispatchers.Main.immediate) {
                    if (!cancelRequested.get() && !stopRequested.get()) {
                        phase = DictationPhase.Listening
                    }
                }
                while (isActive && !cancelRequested.get() && !stopRequested.get()) {
                    val read = record.read(chunk, 0, chunk.size)
                    if (read <= 0) {
                        if (stopRequested.get() || cancelRequested.get()) break
                        continue
                    }
                    val samples = FloatArray(read)
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val s = chunk[i] / 32768.0f
                        samples[i] = s
                        sumSq += (s * s).toDouble()
                    }
                    val rms = sqrt(sumSq / read).toFloat()
                    val normalizedLevel = (rms * 6.5f).coerceIn(0f, 1f)

                    stream.acceptWaveform(samples, sampleRate)
                    while (recognizer.isReady(stream)) {
                        recognizer.decode(stream)
                    }
                    val text = recognizer.getResult(stream).text.trim()
                    val endpoint = recognizer.isEndpoint(stream)

                    withContext(Dispatchers.Main.immediate) {
                        if (!cancelRequested.get()) {
                            level = normalizedLevel
                            if (text != latestText) {
                                latestText = text
                                partialText = text
                            }
                        }
                    }

                    if (endpoint && text.isNotEmpty()) {
                        stopRequested.set(true)
                        break
                    }
                }

                if (cancelRequested.get()) return@withContext ""

                withContext(Dispatchers.Main.immediate) {
                    level = 0f
                    phase = DictationPhase.Processing
                }
                // Flush trailing silence so the final syllable decodes cleanly.
                stream.acceptWaveform(FloatArray(sampleRate / 2), sampleRate)
                stream.inputFinished()
                while (recognizer.isReady(stream)) {
                    recognizer.decode(stream)
                }
                recognizer.getResult(stream).text.trim()
            } catch (_: RuntimeException) {
                null
            } finally {
                activeRecord = null
                runCatching { record.stop() }
                runCatching { record.release() }
                runCatching { stream.release() }
            }
        }

        if (cancelRequested.get()) return
        level = 0f
        when {
            finalText == null -> showError(R.string.quest_dictation_unavailable)
            finalText.isEmpty() -> showError(R.string.quest_dictation_no_speech)
            else -> {
                partialText = finalText
                phase = DictationPhase.Finished
                onResult(finalText)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(sampleRate: Int, bufferSize: Int): AudioRecord? {
        for (source in intArrayOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)) {
            val candidate = runCatching {
                AudioRecord(
                    source,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                )
            }.getOrNull()
            if (candidate != null) {
                if (candidate.state == AudioRecord.STATE_INITIALIZED) return candidate
                runCatching { candidate.release() }
            }
        }
        return null
    }

    fun requestPermission() {
        try {
            context.startActivity(
                Intent(context, QuestImeMicrophonePermissionActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: ActivityNotFoundException) {
            showError(R.string.quest_dictation_permission)
        } catch (_: SecurityException) {
            showError(R.string.quest_dictation_permission)
        }
    }

    fun cancel() {
        cancelRequested.set(true)
        stopRequested.set(true)
        runCatching { activeRecord?.stop() }
        sessionJob?.cancel()
        sessionJob = null
        partialText = ""
        level = 0f
        phase = DictationPhase.Idle
    }

    fun release() {
        cancel()
        scope.cancel()
    }

    private fun showError(message: Int) {
        errorMessage = message
        level = 0f
        phase = DictationPhase.Error
    }
}
