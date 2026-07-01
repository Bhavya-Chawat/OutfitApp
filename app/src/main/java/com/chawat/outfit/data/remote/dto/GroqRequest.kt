package com.chawat.outfit.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GroqRequest(
    @SerialName("model")
    val model: String,
    @SerialName("messages")
    val messages: List<Message>,
    @SerialName("response_format")
    val responseFormat: ResponseFormat? = null,
    @SerialName("temperature")
    val temperature: Double
)

@Serializable
data class Message(
    @SerialName("role")
    val role: String,
    @SerialName("content")
    val content: String
)

@Serializable
data class ResponseFormat(
    @SerialName("type")
    val type: String
)
