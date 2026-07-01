package com.chawat.outfit.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GroqResponse(
    @SerialName("choices")
    val choices: List<Choice>? = null,
    @SerialName("usage")
    val usage: Usage? = null
)

@Serializable
data class Usage(
    @SerialName("total_tokens")
    val totalTokens: Int? = null
)

@Serializable
data class Choice(
    @SerialName("message")
    val message: MessageResponse? = null
)

@Serializable
data class MessageResponse(
    @SerialName("content")
    val content: String? = null
)

@Serializable
data class ParsedStoreData(
    @SerialName("id")
    val id: Int? = null,
    @SerialName("shopName")
    val shopName: String? = null,
    @SerialName("address")
    val address: String? = null,
    @SerialName("area")
    val area: String? = null,
    @SerialName("city")
    val city: String? = null,
    @SerialName("pincode")
    val pincode: String? = null,
    @SerialName("state")
    val state: String? = null,
    @SerialName("gstin")
    val gstin: String? = null,
    @SerialName("email")
    val email: String? = null,
    @SerialName("website")
    val website: String? = null,
    @SerialName("categories")
    val categories: List<String>? = null,
    @SerialName("contacts")
    val contacts: List<ContactDto>? = null,
    @SerialName("notes")
    val notes: String? = null
)

@Serializable
data class ContactDto(
    @SerialName("name")
    val name: String? = null,
    @SerialName("phone")
    val phone: String? = null
)
