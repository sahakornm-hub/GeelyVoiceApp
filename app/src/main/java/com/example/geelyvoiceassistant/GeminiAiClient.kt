package com.example.geelyvoiceassistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class GeminiAiClient(private val apiKey: String) {

    suspend fun queryGemini(userPrompt: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "YOUR_GEMINI_API_KEY") {
            return@withContext "กรุณาระบุ Gemini API Key ในโค้ดก่อนใช้งานครับ"
        }

        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 8000
                readTimeout = 8000
            }

            val systemInstruction = "คุณคือระบบ AI ผู้ช่วยประจำรถยนต์ไฟฟ้า Geely EX2 ตอบคำถามผู้ขับขี่เกี่ยวกับการเดินทาง ระยะทาง สภาพอากาศ หรือข้อมูลทั่วไปเป็นภาษาไทยแบบสั้นกระชับ เพื่อความปลอดภัยในการขับขี่"
            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", "$systemInstruction\n\nคำถาม: $userPrompt")
                            })
                        })
                    })
                })
            }

            OutputStreamWriter(connection.outputStream).use { it.write(payload.toString()) }

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val candidates = JSONObject(responseText).getJSONArray("candidates")
                if (candidates.length() > 0) {
                    val parts = candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                    return@withContext parts.getJSONObject(0).getString("text")
                }
            }
            "ขออภัยครับ ไม่สามารถรับคำตอบจากระบบ AI ได้"
        } catch (e: Exception) {
            "ระบบเชื่อมต่อ AI ขัดข้อง: ${e.localizedMessage}"
        }
    }
}