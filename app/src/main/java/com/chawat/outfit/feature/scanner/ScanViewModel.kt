package com.chawat.outfit.feature.scanner

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chawat.outfit.data.preferences.SecurePreferencesManager
import com.chawat.outfit.data.remote.GroqRepository
import com.chawat.outfit.util.AreaMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ScanViewModel(
    application: Application,
    private val groqRepository: GroqRepository,
    private val securePreferencesManager: SecurePreferencesManager
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState

    fun resetState() {
        _uiState.value = UiState.Idle
    }



    fun processOcrText(text: String, onReviewReady: (String) -> Unit) {
        if (text.isBlank() || text.length < 5) {
            _uiState.value = UiState.Error("No readable text found on card. Please retake photo or enter manually.")
            return
        }
        
        _uiState.value = UiState.Loading("Extracting data via AI...")
        
        viewModelScope.launch {
            val apiKey = securePreferencesManager.apiKeyFlow.first()
            if (apiKey.isNullOrBlank()) {
                _uiState.value = UiState.MissingApiKey
                return@launch
            }
            
            val result = groqRepository.parseCardText(apiKey, text)
            if (result.isSuccess) {
                val pair = result.getOrNull()
                if (pair != null) {
                    var parsedData = pair.first
                    val tokens = pair.second
                    
                    securePreferencesManager.incrementTokenUsage(tokens)
                    
                    val matchedArea = AreaMatcher.extractAreaIfBangalore(parsedData.city, text)
                    if (matchedArea != null && parsedData.area.isNullOrBlank()) {
                        parsedData = parsedData.copy(area = matchedArea)
                    }
                    
                    if (parsedData.shopName.isNullOrBlank()) {
                        parsedData = parsedData.copy(shopName = text.take(50))
                    }
                    
                    val jsonString = Json.encodeToString(parsedData)
                    val encodedJsonString = java.net.URLEncoder.encode(jsonString, java.nio.charset.StandardCharsets.UTF_8.toString())
                    _uiState.value = UiState.ReviewReady(encodedJsonString)
                    onReviewReady(encodedJsonString)
                } else {
                    _uiState.value = UiState.Error("Failed to parse AI response.")
                }
            } else {
                val exception = result.exceptionOrNull()
                val message = when {
                    exception?.message?.contains("401") == true -> "Invalid API Key. Please verify your Groq token."
                    exception?.message?.contains("Unable to resolve host") == true -> "Network Error. Please check your connection."
                    else -> "API Error: ${exception?.message ?: "Unknown"}. Please try again."
                }
                _uiState.value = UiState.Error(message)
            }
        }
    }
    
    fun processImageUri(context: Context, uri: Uri, ocrText: String, onReviewReady: (String) -> Unit) {
        _uiState.value = UiState.Loading("Reading card...")
        viewModelScope.launch {
            try {
                processOcrText(ocrText, onReviewReady)
            } catch (e: Exception) {
                _uiState.value = UiState.Error("Failed to save image: ${e.message}")
            }
        }
    }
}

sealed class UiState {
    object Idle : UiState()
    data class Loading(val message: String = "Reading card...") : UiState()
    data class ReviewReady(val parsedJson: String) : UiState()
    data class Error(val message: String) : UiState()
    object MissingApiKey : UiState()
}

class ScanViewModelFactory(
    private val application: Application,
    private val groqRepository: GroqRepository,
    private val securePreferencesManager: SecurePreferencesManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ScanViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ScanViewModel(application, groqRepository, securePreferencesManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
