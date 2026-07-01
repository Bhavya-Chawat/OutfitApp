package com.chawat.outfit.data.remote

import com.chawat.outfit.data.remote.dto.GroqRequest
import com.chawat.outfit.data.remote.dto.GroqResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface GroqApi {
    @POST("chat/completions")
    suspend fun parseBusinessCard(
        @Header("Authorization") authHeader: String,
        @Body request: GroqRequest
    ): GroqResponse
    
    @GET("models")
    suspend fun getModels(
        @Header("Authorization") authHeader: String
    ): Response<okhttp3.ResponseBody>
}
