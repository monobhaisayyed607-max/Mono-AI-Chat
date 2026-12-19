package com.example.voice

import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

class MonoRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        try {
            listener?.error(SpeechRecognizer.ERROR_NO_MATCH)
        } catch (_: Throwable) {
        }
    }

    override fun onCancel(listener: Callback?) = Unit

    override fun onStopListening(listener: Callback?) {
        try {
            listener?.endOfSpeech()
        } catch (_: Throwable) {
        }
    }
}
