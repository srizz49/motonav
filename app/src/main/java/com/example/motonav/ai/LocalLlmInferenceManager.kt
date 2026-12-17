package com.example.motonav.ai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

sealed class LocalLlmStatus {
    data object NotDownloaded : LocalLlmStatus()
    data class Importing(val progressPercent: Int) : LocalLlmStatus()
    data object Loading : LocalLlmStatus()
    data class Ready(val modelName: String, val sizeMb: Long) : LocalLlmStatus()
    data class UnsupportedDevice(val reason: String) : LocalLlmStatus()
    data class Error(val message: String) : LocalLlmStatus()
}

/**
 * Manages on-device LLM inference using MediaPipe LlmInference (no cloud APIs, no Gemini API).
 * Target model: Quantized Llama-3.2-1B-Instruct int4 (.task, ~700-950 MB) placed in filesDir/llm_models/.
 */
class LocalLlmInferenceManager(private val context: Context) {

    companion object {
        private const val TAG = "MotoNav.LocalLlm"
        const val MODEL_FILENAME = "motonav_llama3_2_1b_q4.task"
        const val MODEL_DISPLAY_NAME = "Llama-3.2-1B-Instruct (4-bit MediaPipe .task)"
        private const val MIN_VALID_MODEL_BYTES = 50L * 1024L * 1024L // 50 MB sanity floor
        private const val MIN_TOTAL_RAM_BYTES = 3_000_000_000L // ~3 GB device RAM minimum
        private const val MIN_FREE_RAM_BYTES = 900_000_000L // ~900 MB free RAM to load cleanly
    }

    private val modelDir = File(context.filesDir, "llm_models").apply { mkdirs() }
    val modelFile = File(modelDir, MODEL_FILENAME)

    private var llmInference: LlmInference? = null

    private val _status = MutableStateFlow<LocalLlmStatus>(LocalLlmStatus.NotDownloaded)
    val status: StateFlow<LocalLlmStatus> = _status.asStateFlow()

    init {
        refreshStatus()
    }

    fun getDeviceRamInfo(): Pair<Long, Long> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        return Pair(memInfo.availMem, memInfo.totalMem)
    }

    fun isModelPresent(): Boolean = modelFile.exists() && modelFile.length() >= MIN_VALID_MODEL_BYTES

    fun refreshStatus() {
        val (avail, total) = getDeviceRamInfo()
        when {
            llmInference != null -> {
                _status.value = LocalLlmStatus.Ready(MODEL_DISPLAY_NAME, modelFile.length() / (1024L * 1024L))
            }
            total in 1 until MIN_TOTAL_RAM_BYTES -> {
                _status.value = LocalLlmStatus.UnsupportedDevice(
                    "Device has ${total / (1024 * 1024)} MB RAM (~3+ GB required for local LLM). Using MotoNav On-Device Knowledge Engine."
                )
            }
            !isModelPresent() -> {
                _status.value = LocalLlmStatus.NotDownloaded
            }
            else -> {
                _status.value = LocalLlmStatus.Ready(MODEL_DISPLAY_NAME, modelFile.length() / (1024L * 1024L))
            }
        }
    }

    /**
     * Imports a user-selected local .task model file once into app private storage (never re-copies if present).
     */
    suspend fun importModelFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        if (isModelPresent()) {
            refreshStatus()
            return@withContext Result.success(Unit)
        }
        val tmpFile = File(modelDir, "$MODEL_FILENAME.tmp")
        try {
            _status.value = LocalLlmStatus.Importing(0)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        copied += read
                        val mb = (copied / (1024L * 1024L)).toInt()
                        _status.value = LocalLlmStatus.Importing(mb.coerceAtMost(99))
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected model file."))

            if (tmpFile.length() < MIN_VALID_MODEL_BYTES) {
                tmpFile.delete()
                _status.value = LocalLlmStatus.Error("Selected file is too small to be a valid MediaPipe .task LLM.")
                return@withContext Result.failure(IllegalArgumentException("Invalid .task model file."))
            }
            if (modelFile.exists()) modelFile.delete()
            tmpFile.renameTo(modelFile)
            loadModelIfNeeded()
            Result.success(Unit)
        } catch (e: Exception) {
            tmpFile.delete()
            _status.value = LocalLlmStatus.Error(e.message ?: "Model import failed")
            Result.failure(e)
        }
    }

    suspend fun loadModelIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        if (llmInference != null) return@withContext true
        if (!isModelPresent()) {
            _status.value = LocalLlmStatus.NotDownloaded
            return@withContext false
        }
        val (avail, total) = getDeviceRamInfo()
        if (total in 1 until MIN_TOTAL_RAM_BYTES || avail in 1 until MIN_FREE_RAM_BYTES) {
            _status.value = LocalLlmStatus.UnsupportedDevice(
                "Insufficient free RAM (${avail / (1024 * 1024)} MB free) to load local LLM safely. Using On-Device Knowledge Engine."
            )
            return@withContext false
        }

        return@withContext try {
            _status.value = LocalLlmStatus.Loading
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelFile.absolutePath)
                .setMaxTokens(512)
                .setMaxTopK(40)
                .build()
            llmInference = LlmInference.createFromOptions(context.applicationContext, options)
            _status.value = LocalLlmStatus.Ready(MODEL_DISPLAY_NAME, modelFile.length() / (1024L * 1024L))
            Log.d(TAG, "MediaPipe LlmInference loaded cleanly from ${modelFile.absolutePath}")
            true
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to initialize MediaPipe LlmInference: ${e.message}")
            llmInference = null
            _status.value = LocalLlmStatus.Error("Local LLM init failed (${e.message}). Using On-Device Knowledge Engine.")
            false
        }
    }

    /**
     * Generates a streaming response on Dispatchers.IO via MediaPipe LlmInference.
     */
    suspend fun generateStreaming(
        prompt: String,
        onPartialToken: (String) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        if (!loadModelIfNeeded()) return@withContext null
        val engine = llmInference ?: return@withContext null

        return@withContext try {
            suspendCancellableCoroutine { cont ->
                val full = StringBuilder()
                engine.generateResponseAsync(prompt) { partialResult, done ->
                    if (!partialResult.isNullOrEmpty()) {
                        full.append(partialResult)
                        onPartialToken(full.toString())
                    }
                    if (done && cont.isActive) {
                        cont.resume(full.toString().trim().ifBlank { null })
                    }
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Streaming inference error: ${e.message}")
            null
        }
    }

    fun release() {
        try {
            llmInference?.close()
        } catch (_: Exception) {
        } finally {
            llmInference = null
            refreshStatus()
        }
    }
}
