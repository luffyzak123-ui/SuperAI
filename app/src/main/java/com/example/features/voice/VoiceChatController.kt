package com.example.features.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.AiService
import com.example.data.TtsAudioData
import com.example.data.VoiceStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"

enum class VoicePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    MUTED,
    ERROR
}

class VoiceChatController(
    private val context: Context,
    private val aiService: AiService,
    private val scope: CoroutineScope
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var localTts: TextToSpeech? = null
    private var localTtsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null

    private val _phase = MutableStateFlow(VoicePhase.IDLE)
    val phase: StateFlow<VoicePhase> = _phase.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _statusNote = MutableStateFlow<String?>(null)
    val statusNote: StateFlow<String?> = _statusNote.asStateFlow()

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var autoRestartAfterSpeech = false

    init {
        initLocalTts()
    }

    private fun initLocalTts() {
        try {
            localTts = TextToSpeech(context.applicationContext) { status ->
                localTtsReady = status == TextToSpeech.SUCCESS
                if (localTtsReady) {
                    localTts?.language = Locale.getDefault()
                    localTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _phase.value = VoicePhase.SPEAKING
                        }

                        override fun onDone(utteranceId: String?) {
                            _speakingMessageId.value = null
                            if (autoRestartAfterSpeech) {
                                scope.launch(Dispatchers.Main) {
                                    startListeningInternal()
                                }
                            } else {
                                _phase.value = VoicePhase.IDLE
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _speakingMessageId.value = null
                            _phase.value = VoicePhase.IDLE
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Local TTS init failed: ${e.message}")
        }
    }

    fun startDictation(
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        autoRestartAfterSpeech = false
        stopSpeaking()
        onFinalTranscript = { text ->
            onResult(text)
            _phase.value = VoicePhase.IDLE
        }
        startListeningInternal(onError)
    }

    fun startVoiceChatTurn(
        autoLoop: Boolean,
        onUserFinishedSpeaking: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        autoRestartAfterSpeech = autoLoop
        stopSpeaking()
        onFinalTranscript = onUserFinishedSpeaking
        startListeningInternal(onError)
    }

    fun setMuted(muted: Boolean) {
        if (muted) {
            stopListening()
            _phase.value = VoicePhase.MUTED
        } else {
            startListeningInternal()
        }
    }

    fun setThinking() {
        stopListening()
        _phase.value = VoicePhase.THINKING
        _partialText.value = ""
    }

    private fun startListeningInternal(onError: ((String) -> Unit)? = null) {
        scope.launch(Dispatchers.Main) {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                val msg = "Speech recognition isn't available on this device."
                _statusNote.value = msg
                _phase.value = VoicePhase.ERROR
                onError?.invoke(msg)
                return@launch
            }
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _phase.value = VoicePhase.LISTENING
                            _statusNote.value = null
                            _partialText.value = ""
                        }

                        override fun onBeginningOfSpeech() {
                            _phase.value = VoicePhase.LISTENING
                        }

                        override fun onRmsChanged(rmsdB: Float) = Unit
                        override fun onBufferReceived(buffer: ByteArray?) = Unit
                        override fun onEndOfSpeech() {
                            if (_phase.value == VoicePhase.LISTENING) {
                                _phase.value = VoicePhase.THINKING
                            }
                        }

                        override fun onError(error: Int) {
                            val message = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that — tap to speak again."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed."
                                else -> "Voice input had a hiccup. Tap to retry."
                            }
                            _partialText.value = ""
                            _statusNote.value = message
                            _phase.value = VoicePhase.IDLE
                            onError?.invoke(message)
                        }

                        override fun onResults(results: Bundle?) {
                            val spoken = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                                .trim()
                            _partialText.value = ""
                            if (spoken.isNotEmpty()) {
                                onFinalTranscript?.invoke(spoken)
                            } else {
                                _phase.value = VoicePhase.IDLE
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                            if (partial.isNotBlank()) _partialText.value = partial
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                }
                speechRecognizer?.startListening(intent)
                _phase.value = VoicePhase.LISTENING
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _phase.value = VoicePhase.ERROR
                val msg = e.localizedMessage ?: "Couldn't start microphone."
                _statusNote.value = msg
                onError?.invoke(msg)
            }
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {
        }
        if (_phase.value == VoicePhase.LISTENING) {
            _phase.value = VoicePhase.IDLE
        }
    }

    fun speakReply(
        text: String,
        voiceStyle: VoiceStyle,
        speechSpeed: Float,
        messageId: String? = null,
        continueVoiceLoop: Boolean = false,
        onLoopNextTurn: (() -> Unit)? = null
    ) {
        if (_speakingMessageId.value == messageId && messageId != null) {
            stopSpeaking()
            return
        }
        stopSpeaking()
        autoRestartAfterSpeech = continueVoiceLoop
        _speakingMessageId.value = messageId
        _phase.value = VoicePhase.THINKING

        playbackJob = scope.launch {
            try {
                // Primary: Free human-like Gemini 3.1 Flash TTS
                val audio = aiService.synthesizeSpeech(text, voiceStyle)
                if (audio != null && audio.bytes.isNotEmpty()) {
                    _phase.value = VoicePhase.SPEAKING
                    val played = playTtsAudio(audio, speechSpeed)
                    _speakingMessageId.value = null
                    if (played && continueVoiceLoop) {
                        onLoopNextTurn?.invoke()
                    } else {
                        _phase.value = VoicePhase.IDLE
                    }
                    return@launch
                }
            } catch (e: CancellationException) {
                _speakingMessageId.value = null
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cloud TTS failed, switching to local TTS: ${e.message}")
            }

            // Fallback: Instant on-device Android TextToSpeech
            withContext(Dispatchers.Main) {
                val cleaned = AiService.cleanMarkdownForSpeech(text)
                if (localTtsReady && cleaned.isNotBlank()) {
                    _phase.value = VoicePhase.SPEAKING
                    localTts?.setSpeechRate(speechSpeed.coerceIn(0.75f, 1.4f))
                    localTts?.speak(
                        cleaned,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        UUID.randomUUID().toString()
                    )
                } else {
                    _speakingMessageId.value = null
                    _phase.value = VoicePhase.IDLE
                    _statusNote.value = "Voice playback unavailable offline."
                }
            }
        }
    }

    private suspend fun playTtsAudio(audio: TtsAudioData, speed: Float): Boolean =
        withContext(Dispatchers.IO) {
            val mime = audio.mimeType.lowercase()
            return@withContext if (mime.contains("pcm") || mime.contains("l16")) {
                playRawPcm(audio.bytes, parseSampleRate(mime) ?: 24000)
            } else {
                playEncodedAudio(audio.bytes, mime, speed)
            }
        }

    private fun parseSampleRate(mime: String): Int? {
        val match = Regex("rate=(\\d+)").find(mime) ?: return null
        return match.groupValues.getOrNull(1)?.toIntOrNull()
    }

    private fun playRawPcm(pcmBytes: ByteArray, sampleRate: Int): Boolean {
        return try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, pcmBytes.size.coerceAtMost(240_000)))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()
            var offset = 0
            val chunkSize = 8192
            while (offset < pcmBytes.size && playbackJob?.isActive == true) {
                val len = minOf(chunkSize, pcmBytes.size - offset)
                track.write(pcmBytes, offset, len)
                offset += len
            }
            track.stop()
            track.release()
            audioTrack = null
            true
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack playback failed", e)
            false
        }
    }

    private suspend fun playEncodedAudio(bytes: ByteArray, mime: String, speed: Float): Boolean {
        val ext = when {
            mime.contains("wav") -> "wav"
            mime.contains("ogg") -> "ogg"
            else -> "mp3"
        }
        val tempFile = File(context.cacheDir, "tts_${System.currentTimeMillis()}.$ext")
        return try {
            FileOutputStream(tempFile).use { it.write(bytes) }
            val player = MediaPlayer()
            mediaPlayer = player
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(tempFile.absolutePath)
            player.prepare()
            try {
                player.playbackParams = player.playbackParams.setSpeed(speed.coerceIn(0.75f, 1.4f))
            } catch (_: Exception) {
            }
            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                cont.invokeOnCancellation {
                    try {
                        player.stop()
                    } catch (_: Exception) {
                    }
                    try {
                        player.release()
                    } catch (_: Exception) {
                    }
                    if (mediaPlayer === player) mediaPlayer = null
                    tempFile.delete()
                }
                player.setOnCompletionListener {
                    player.release()
                    if (mediaPlayer === player) mediaPlayer = null
                    tempFile.delete()
                    if (cont.isActive) cont.resumeWith(Result.success(true))
                }
                player.setOnErrorListener { _, _, _ ->
                    player.release()
                    if (mediaPlayer === player) mediaPlayer = null
                    tempFile.delete()
                    if (cont.isActive) cont.resumeWith(Result.success(false))
                    true
                }
                player.start()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            Log.e(TAG, "MediaPlayer TTS playback failed", e)
            false
        }
    }

    fun stopSpeaking() {
        autoRestartAfterSpeech = false
        playbackJob?.cancel()
        playbackJob = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        try {
            localTts?.stop()
        } catch (_: Exception) {
        }
        _speakingMessageId.value = null
        if (_phase.value == VoicePhase.SPEAKING) {
            _phase.value = VoicePhase.IDLE
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            localTts?.shutdown()
            localTts = null
        } catch (_: Exception) {
        }
    }
}
