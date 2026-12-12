package com.prabhat.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private lateinit var web: WebView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecognition()
        else sendStatus("माइक्रोफोन की अनुमति नहीं मिली।")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = true
        web.settings.allowContentAccess = false
        web.webViewClient = WebViewClient()
        web.webChromeClient = WebChromeClient()
        web.addJavascriptInterface(Bridge(), "Prabhat")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.language = Locale("hi", "IN")
        }
    }

    private fun sendStatus(message: String) {
        runOnUiThread {
            val safe = message.replace("\\", "\\\\").replace("'", "\\'")
            web.evaluateJavascript("window.prabhatStatus && window.prabhatStatus('$safe')", null)
        }
    }

    private fun startRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            sendStatus("इस फोन में speech recognition सेवा उपलब्ध नहीं है।")
            return
        }
        try {
            speech?.destroy()
            speech = if (android.os.Build.VERSION.SDK_INT >= 31 &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
            } else {
                SpeechRecognizer.createSpeechRecognizer(this)
            }
            speech?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { sendStatus("सुन रहा हूँ…") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { sendStatus("आवाज़ समझ रहा हूँ…") }
                override fun onError(error: Int) {
                    sendStatus("आवाज़ नहीं समझ आई। फिर से कोशिश करें।")
                }
                override fun onResults(results: Bundle?) {
                    val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    val safe = phrase.replace("\\", "\\\\").replace("'", "\\'")
                    runOnUiThread {
                        web.evaluateJavascript("window.prabhatHeard && window.prabhatHeard('$safe')", null)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speech?.startListening(intent)
        } catch (e: Exception) {
            sendStatus("Voice शुरू नहीं हो सकी: ${e.localizedMessage ?: "त्रुटि"}")
        }
    }

    private fun openDialer(number: String) {
        val clean = number.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) {
            sendStatus("कृपया सही फोन नंबर बोलें।")
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
            sendStatus("डायलर खुल गया है। कॉल करने से पहले नंबर जाँचकर Call दबाएँ।")
        } catch (_: Exception) {
            sendStatus("डायलर नहीं खुल सका।")
        }
    }

    private fun openSms(number: String, message: String) {
        val clean = number.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) {
            sendStatus("कृपया सही फोन नंबर दें।")
            return
        }
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean"))
                .putExtra("sms_body", message)
            startActivity(intent)
            sendStatus("SMS ऐप खुल गया है। संदेश जाँचकर Send आप स्वयं दबाएँ।")
        } catch (_: Exception) {
            sendStatus("SMS ऐप नहीं खुल सका।")
        }
    }

    inner class Bridge {
        @JavascriptInterface fun listen() {
            runOnUiThread {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) startRecognition()
                else micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        @JavascriptInterface fun speak(text: String) {
            runOnUiThread {
                if (ttsReady) tts?.speak(text.take(500), TextToSpeech.QUEUE_FLUSH, null, "prabhat_reply")
            }
        }
        @JavascriptInterface fun dial(number: String) {
            runOnUiThread { openDialer(number) }
        }
        @JavascriptInterface fun sms(number: String, message: String) {
            runOnUiThread { openSms(number, message) }
        }
    }

    override fun onDestroy() {
        speech?.destroy()
        speech = null
        tts?.stop()
        tts?.shutdown()
        web.removeJavascriptInterface("Prabhat")
        web.destroy()
        super.onDestroy()
    }
}
