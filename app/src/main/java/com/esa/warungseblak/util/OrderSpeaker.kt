package com.esa.warungseblak.util

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

object OrderSpeaker {

    private const val TAG = "OrderSpeaker"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queue = Channel<Pair<Context, String>>(Channel.UNLIMITED)

    init {
        scope.launch {
            for ((ctx, text) in queue) {
                speakSequentially(ctx.applicationContext, text)
            }
        }
    }

    fun speak(context: Context, text: String) {
        if (text.isBlank()) return
        queue.trySend(context.applicationContext to text)
    }

    private suspend fun speakSequentially(appContext: Context, text: String) {
        withTimeoutOrNull(18_000L) {
            suspendCancellableCoroutine { cont ->
                var ttsRef: TextToSpeech? = null
                val utteranceId = UUID.randomUUID().toString()

                fun cleanupAndResume() {
                    try {
                        ttsRef?.stop()
                        ttsRef?.shutdown()
                    } catch (_: Exception) {
                    }
                    ttsRef = null
                    if (cont.isActive) {
                        cont.resume(Unit)
                    }
                }

                cont.invokeOnCancellation {
                    try {
                        ttsRef?.stop()
                        ttsRef?.shutdown()
                    } catch (_: Exception) {
                    }
                    ttsRef = null
                }

                ttsRef = TextToSpeech(appContext) { status ->
                    val tts = ttsRef
                    Log.d(TAG, "onInit status=$status for text='$text'")
                    if (tts == null || status != TextToSpeech.SUCCESS) {
                        Log.w(TAG, "TTS init failed with status=$status")
                        cleanupAndResume()
                        return@TextToSpeech
                    }

                    tts.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )

                    val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
                    val langResult = tts.setLanguage(idLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                        langResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        tts.language = Locale.getDefault()
                    }

                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            Log.d(TAG, "onStart utteranceId=$utteranceId")
                        }

                        override fun onDone(utteranceId: String?) {
                            Log.d(TAG, "onDone utteranceId=$utteranceId")
                            scope.launch { cleanupAndResume() }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            Log.w(TAG, "onError utteranceId=$utteranceId")
                            scope.launch { cleanupAndResume() }
                        }
                    })

                    val speakRes = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                    if (speakRes == TextToSpeech.ERROR) {
                        cleanupAndResume()
                    }
                }
            }
        }
    }
}
