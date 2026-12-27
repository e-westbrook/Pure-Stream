package com.personal.jellyfintv.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

data class VoiceSearchState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val isAvailable: Boolean = true,
)

class VoiceSearchController(
    val state: VoiceSearchState,
    val start: () -> Unit,
    val stop: () -> Unit,
)

/**
 * Provides dual-mode Android TV voice search:
 * 1) Inline SpeechRecognizer with live partial transcripts when RECORD_AUDIO is granted.
 * 2) Automatic fallback to RecognizerIntent system voice overlay (zero permission needed).
 */
@Composable
fun rememberVoiceSearchController(
    onFinalQuery: (String) -> Unit,
    onNotice: (String) -> Unit,
): VoiceSearchController {
    val context = LocalContext.current
    val currentOnFinal by rememberUpdatedState(onFinalQuery)
    val currentOnNotice by rememberUpdatedState(onNotice)

    var isListening by remember { mutableStateOf(false) }
    var partialText by remember { mutableStateOf("") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val inlineAvailable = remember(context) {
        SpeechRecognizer.isRecognitionAvailable(context)
    }

    val intentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        isListening = false
        partialText = ""
        rmsLevel = 0f
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                currentOnFinal(spoken)
            }
        }
    }

    val launchSystemOverlay: () -> Unit = remember(context, intentLauncher) {
        {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Search movies, shows, or say \"Play …\"")
            }
            val canResolve = intent.resolveActivity(context.packageManager) != null
            if (canResolve) {
                runCatching { intentLauncher.launch(intent) }.onFailure {
                    currentOnNotice("Voice search is unavailable on this device.")
                }
            } else {
                currentOnNotice("Voice search is unavailable on this device.")
            }
        }
    }

    val startInline: () -> Unit = remember(context) {
        {
            runCatching {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                        partialText = ""
                    }

                    override fun onBeginningOfSpeech() {
                        isListening = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        isListening = false
                        rmsLevel = 0f
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        partialText = ""
                        rmsLevel = 0f
                        if (error != SpeechRecognizer.ERROR_NO_MATCH &&
                            error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        ) {
                            launchSystemOverlay()
                        } else {
                            currentOnNotice("Didn't catch that. Try again.")
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        rmsLevel = 0f
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                        partialText = ""
                        if (!spoken.isNullOrEmpty()) {
                            currentOnFinal(spoken)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                        if (!partial.isNullOrEmpty()) {
                            partialText = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                }
                recognizer.startListening(listenIntent)
                isListening = true
            }.onFailure {
                isListening = false
                launchSystemOverlay()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && inlineAvailable) {
            startInline()
        } else {
            launchSystemOverlay()
        }
    }

    val stopListening: () -> Unit = remember {
        {
            runCatching { speechRecognizer?.stopListening() }
            isListening = false
            partialText = ""
            rmsLevel = 0f
        }
    }

    val startVoice: () -> Unit = remember(context, inlineAvailable) {
        {
            if (isListening) {
                stopListening()
            } else {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                when {
                    inlineAvailable && hasPermission -> startInline()
                    inlineAvailable -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    else -> launchSystemOverlay()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }

    val systemOverlayAvailable = remember(context) {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.resolveActivity(context.packageManager) != null
    }

    return VoiceSearchController(
        state = VoiceSearchState(
            isListening = isListening,
            partialTranscript = partialText,
            rmsLevel = rmsLevel,
            isAvailable = inlineAvailable || systemOverlayAvailable,
        ),
        start = startVoice,
        stop = stopListening,
    )
}
