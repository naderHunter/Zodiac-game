package com.example.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun analyzeArgument(playerName: String, roleNotes: String, speechText: String): String = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is missing or invalid.")
            return@withContext "خطا: کلید API مفقود است. لطفاً کلید API گمینی را در تنظیمات وارد و یا در فایل .env قرار دهید."
        }

        val prompt = """
            شما یک آنالیزور حرفه‌ای و داور متخصص سناریوی مافیایی زودیاک هستید.
            نام بازیکن: $playerName
            یادداشت‌های گرداننده درباره او: $roleNotes
            متن صحبت بازیکن در نوبت او:
            "$speechText"

            با تکیه بر اطلاعات سناریو زودیاک و تحلیل استراتژی صحبت‌ها، تحلیل دقیقی انجام دهید و خروجی را با ساختار کاملاً فارسی و زیبا در قالب زیر ارائه دهید:
            
            1. تخمین درصد نقش: احتمال شهروند (Citizen %)، مافیا (Mafia %)، یا زودیاک (Zodiac %) بودن او چقدر است؟
            2. تحلیل استدلال‌ها و کشف مغالطات: آیا در صحبت او تناقض استدلال، مغالطه آدرس غلط، مظلوم‌نمایی یا فکت‌آفرینی دروغین وجود دارد؟
            3. ۳ نکته کلیدی صحبت او به صورت خلاصه و بولت‌پوینت‌های کوتاه.
            4. توصیه به گرداننده: تصمیم مناسب درباره این بازیکن در روند بازی چیست؟
        """.trimIndent()

        val escapedPrompt = prompt.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")

        val jsonRequest = """
            {
              "contents": [
                {
                  "parts": [
                    { "text": "$escapedPrompt" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(jsonRequest.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Unsuccessful response from Gemini: Code ${response.code}, body: $errBody")
                    return@withContext "خطا در برقراری ارتباط با وب‌سرویس هوش مصنوعی (کد ${response.code})"
                }

                val responseBody = response.body?.string() ?: return@withContext "خطا: پاسخ خالی دریافت شد"
                val jsonObject = JSONObject(responseBody)
                val candidates = jsonObject.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val candidate = candidates.getJSONObject(0)
                    val content = candidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text", "تحلیل امکان‌پذیر نبود.")
                        }
                    }
                }
                "تحلیل انجام نشد."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API", e)
            "خطا در تحلیل هوش مصنوعی: ${e.localizedMessage}. لطفاً اتصال اینترنت خود را بررسی نمایید."
        }
    }
}
