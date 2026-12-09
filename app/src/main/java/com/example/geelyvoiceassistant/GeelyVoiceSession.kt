package com.example.geelyvoiceassistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class GeelyVoiceSession(context: Context) : VoiceInteractionSession(context), TextToSpeech.OnInitListener {

    private val safeCarController = SafeCarController(context)
    private val geminiClient = GeminiAiClient("AQ.Ab8RN6IGSGC28_NVmkOAdQgOAoCd_ptVfNRpFN3OX6lv4Ze4gQ")
    
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(context, this)
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        setupSpeechListener()
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        speak("สวัสดีครับ สั่งงานได้เลยครับ")
        startListening()
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "th-TH")
        }
        speechRecognizer?.startListening(intent)
    }

    private fun setupSpeechListener() {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: return
                handleVoiceIntent(text)
            }
            override fun onError(error: Int) {
                speak("ขออภัยครับ ลองพูดใหม่อีกครั้งนะครับ")
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun handleVoiceIntent(text: String) {
        when {
            // คำสั่งแอร์
            text.contains("ปรับแอร์") || text.contains("ตั้งอุณหภูมิ") -> {
                val temp = extractNumber(text) ?: 23.0f
                safeCarController.setDriverTemperature(temp)
                speak("ปรับอุณหภูมิแอร์เป็น $temp องศาเรียบร้อยครับ")
            }
            text.contains("พัดลม") -> {
                val speed = extractNumber(text)?.toInt() ?: 3
                safeCarController.setFanSpeed(speed)
                speak("ปรับระดับพัดลมแอร์เป็นระดับ $speed เรียบร้อยครับ")
            }

            // คำสั่งค้นหาสถานีชาร์จ EV
            text.contains("สถานีชาร์จ") || text.contains("แท่นชาร์จ") || text.contains("ตู้ชาร์จ") || text.contains("หาจุดชาร์จ") -> {
                val uri = Uri.parse("geo:0,0?q=" + Uri.encode("สถานีชาร์จรถไฟฟ้า EV"))
                val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.google.android.apps.maps")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(mapIntent)
                speak("กำลังค้นหาสถานีชาร์จรถไฟฟ้าใกล้เคียงบนแผนที่ครับ")
            }

            // คำสั่งนำทางและคำนวณระยะทาง
            text.contains("นำทางไป") || text.contains("เปิดแมพ") || text.contains("คำนวณระยะทาง") -> {
                val destination = text.replace("นำทางไป", "").replace("เปิดแมพ", "").replace("คำนวณระยะทางไป", "").replace("คำนวณระยะทาง", "").trim()
                val searchTarget = if (destination.isEmpty()) "สถานีชาร์จ" else destination
                val uri = Uri.parse("geo:0,0?q=${Uri.encode(searchTarget)}")
                val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.google.android.apps.maps")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(mapIntent)
                speak("กำลังคำนวณเส้นทางและนำทางไป $searchTarget ครับ")
            }

            // คำสั่งเช็กระดับแบตเตอรี่ / พลังงาน
            text.contains("แบต") || text.contains("พลังงาน") -> {
                val batteryStatus = safeCarController.getEvBatteryLevel()
                speak("สถานะพลังงานคงเหลือของรถขณะนี้: $batteryStatus ครับ")
            }

            // คำสั่งเปิด YouTube
            text.contains("เปิดยูทูป") || text.contains("เปิด youtube") -> {
                val launchIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (launchIntent != null) context.startActivity(launchIntent)
                speak("กำลังเปิด YouTube ครับ")
            }

            // สนทนาทั่วไปและสอบถามข้อมูลเพิ่มเติมผ่าน Gemini AI
            else -> {
                scope.launch {
                    speak("กำลังคิดคำตอบและคำนวณข้อมูลสักครู่นะครับ...")
                    val aiReply = geminiClient.queryGemini(text)
                    speak(aiReply)
                }
            }
        }
    }

    private fun extractNumber(input: String): Float? {
        val regex = Regex("""\d+(\.\d+)?""")
        return regex.find(input)?.value?.toFloatOrNull()
    }

    private fun speak(msg: String) {
        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "UtteranceID")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("th", "TH")
    }

    override fun onDestroy() {
        safeCarController.disconnect()
        speechRecognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}