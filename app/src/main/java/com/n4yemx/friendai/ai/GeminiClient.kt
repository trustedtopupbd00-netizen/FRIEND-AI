package com.n4yemx.friendai.ai

import com.n4yemx.friendai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Talks to YOUR backend proxy (backend/worker.js), which holds the Gemini API key.
 * The request/response bodies are plain Gemini generateContent JSON.
 */
class GeminiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generate(contents: JSONArray, systemPrompt: String): JSONObject = withContext(Dispatchers.IO) {
        check(BuildConfig.BACKEND_URL.isNotBlank()) {
            "BACKEND_URL is empty. Add it to local.properties (see local.properties.example)."
        }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            .put("contents", contents)
            .put("tools", Tools.declarations)
        val req = Request.Builder()
            .url(BuildConfig.BACKEND_URL)
            .addHeader("X-App-Token", BuildConfig.APP_TOKEN)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { r ->
            val s = r.body?.string().orEmpty()
            if (!r.isSuccessful) error("Server error ${r.code}: ${s.take(200)}")
            JSONObject(s)
        }
    }
}
