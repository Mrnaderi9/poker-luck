package com.example.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    private const val MODEL_NAME = "gemini-3.1-pro-preview"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generateResponse(
        prompt: String,
        systemInstruction: String = "You are an expert Poker Master and Growth Marketing Advisor. Provide strategic, actionable, and detailed insights in Persian."
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API key is empty or placeholder!")
            return@withContext "خطا: کلید API معتبر نیست یا تنظیم نشده است. لطفاً کلید Gemini API خود را در بخش Secrets وارد کنید تا بخش راهنما و مربی هوش مصنوعی فعال شود."
        }

        try {
            // Build direct JSON body using standard JSONObject to avoid serializing bugs
            val requestJson = JSONObject()

            // Contents array
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", prompt)
            partsArray.put(partObj)
            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            requestJson.put("contents", contentsArray)

            // System instruction
            val systemInstructionObj = JSONObject()
            val systemPartsArray = JSONArray()
            val systemPartObj = JSONObject()
            systemPartObj.put("text", systemInstruction)
            systemPartsArray.put(systemPartObj)
            systemInstructionObj.put("parts", systemPartsArray)
            requestJson.put("systemInstruction", systemInstructionObj)

            // Generation config with HIGH thinking level as requested!
            val generationConfigObj = JSONObject()
            val thinkingConfigObj = JSONObject()
            thinkingConfigObj.put("thinkingLevel", "HIGH")
            generationConfigObj.put("thinkingConfig", thinkingConfigObj)
            requestJson.put("generationConfig", generationConfigObj)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)

            val urlWithKey = "$BASE_URL?key=$apiKey"

            val request = Request.Builder()
                .url(urlWithKey)
                .post(requestBody)
                .header("Content-Type", "application/json")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                val errBody = response.body?.string() ?: ""
                Log.e(TAG, "API call failed code ${response.code}: $errBody")
                return@withContext "خطای سرور (${response.code}): ناموفق در برقراری ارتباط با هوش مصنوعی جمینی. لطفاً وضعیت اینترنت و کلید API خود را بررسی کنید."
            }

            val responseBody = response.body?.string() ?: ""
            val jsonResponse = JSONObject(responseBody)
            val candidates = jsonResponse.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val candidate = candidates.getJSONObject(0)
                val content = candidate.optJSONObject("content")
                if (content != null) {
                    val parts = content.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text", "پاسخی دریافت نشد.")
                    }
                }
            }

            return@withContext "خطا: ساختار پاسخ هوش مصنوعی نامعتبر بود."
        } catch (e: Exception) {
            Log.e(TAG, "Error generating response", e)
            return@withContext "خطا در اتصال به اینترنت: ${e.localizedMessage ?: "مشکل ناشناخته"}. لطفاً فیلترشکن خود را بررسی کنید."
        }
    }
}
