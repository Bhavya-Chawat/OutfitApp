package com.chawat.outfit.data.remote

import com.chawat.outfit.data.remote.dto.GroqRequest
import com.chawat.outfit.data.remote.dto.Message
import com.chawat.outfit.data.remote.dto.ParsedStoreData
import com.chawat.outfit.data.remote.dto.ResponseFormat
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

class GroqRepository {
    private val api: GroqApi
    private val json = Json { 
        ignoreUnknownKeys = true 
        isLenient = true
    }

    init {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val contentType = "application/json".toMediaType()
        
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.groq.com/openai/v1/")
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()

        api = retrofit.create(GroqApi::class.java)
    }

    suspend fun testConnection(apiKey: String): Result<Boolean> {
        return try {
            val response = api.getModels("Bearer ${apiKey.trim()}")
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                if (response.code() == 401) {
                    Result.failure(Exception("Invalid API Key (401 Unauthorized)"))
                } else {
                    Result.failure(Exception("HTTP Error ${response.code()}: ${response.message()}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun parseCardText(apiKey: String, ocrText: String): Result<Pair<ParsedStoreData, Int>> {
        return try {
            val systemPrompt = """
                You are a highly accurate AI assistant that parses text extracted from Indian business cards.
                Your ONLY output must be a raw JSON object containing the extracted data. DO NOT include any markdown formatting or extra text.
                Follow these strict instructions:
                1. Extract 'shopName' (business name).
                2. Extract the full 'address'. Also extract 'area', 'city', 'pincode', 'state' separately if available.
                3. Auto-detect 'state': If the city is "Bengaluru" or "Bangalore", output "Karnataka" for the state. Infer other major Indian cities similarly.
                4. Extract 'gstin', 'email', 'website'.
                5. For 'categories', return an array of strings. ONLY select from these exact categories if applicable: 'Mens', 'Ladies', 'Kids', 'Family Store'. Do not invent new categories.
                6. Extract all phone numbers. Return a 'contacts' array of objects, where each object has a 'name' (if available, e.g., "Raj") and a 'phone' (e.g. "9999999999"). Treat multiple phone numbers as separate objects.
                7. Set 'notes' to null explicitly. Do not generate any notes.
                CRITICAL: YOU MUST OUTPUT ONLY VALID MINIFIED JSON. No extra whitespace. Do not include any <think> blocks, explanations, markdown formatting, or any text before or after the JSON object. Start directly with { and end with }.
            """.trimIndent()

            val request = GroqRequest(
                model = "openai/gpt-oss-20b", // User-suggested model with namespace
                messages = listOf(
                    Message(role = "system", content = systemPrompt),
                    Message(role = "user", content = ocrText)
                ),
                responseFormat = ResponseFormat(type = "json_object"),
                temperature = 0.0
            )

            val response = api.parseBusinessCard("Bearer ${apiKey.trim()}", request)
            val jsonContent = response.choices?.firstOrNull()?.message?.content
            
            if (jsonContent != null) {
                var cleanContent = jsonContent
                
                // Remove <think> reasoning blocks from Qwen
                if (cleanContent.contains("</think>")) {
                    cleanContent = cleanContent.substringAfter("</think>").trim()
                }
                
                // Remove markdown code blocks if present
                if (cleanContent.contains("```json")) {
                    cleanContent = cleanContent.substringAfter("```json").substringBeforeLast("```").trim()
                } else if (cleanContent.contains("```")) {
                    cleanContent = cleanContent.substringAfter("```").substringBeforeLast("```").trim()
                }
                
                // Fallback to finding the first { and last }
                val startIndex = cleanContent.indexOf("{")
                val endIndex = cleanContent.lastIndexOf("}")
                
                if (startIndex != -1 && endIndex != -1 && endIndex >= startIndex) {
                    cleanContent = cleanContent.substring(startIndex, endIndex + 1)
                    // Permanently fix trailing commas in AI response before passing to strict JSON parser
                    cleanContent = cleanContent.replace(Regex(",\\s*\\}"), "}").replace(Regex(",\\s*\\]"), "]")
                } else {
                    return Result.failure(Exception("AI did not return a valid JSON object. Response was: ${cleanContent.take(100)}..."))
                }
                
                val parsed = json.decodeFromString<ParsedStoreData>(cleanContent)
                val tokens = response.usage?.totalTokens ?: 0
                Result.success(Pair(parsed, tokens))
            } else {
                Result.failure(Exception("Empty response from AI"))
            }
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            Result.failure(Exception("API Error 400: $errorBody"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
