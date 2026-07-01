package com.chawat.outfit.feature.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chawat.outfit.data.local.OutfitDatabase
import com.chawat.outfit.data.local.entity.StoreWithContacts
import com.chawat.outfit.data.preferences.SecurePreferencesManager
import com.chawat.outfit.data.remote.GroqRepository
import com.chawat.outfit.util.export.BackupManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val application: Application,
    private val securePreferencesManager: SecurePreferencesManager,
    private val groqRepository: GroqRepository
) : AndroidViewModel(application) {

    private val storeDao = OutfitDatabase.getDatabase(application).storeDao()

    private val _apiKey = MutableStateFlow("")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _testResult = MutableStateFlow<String?>(null)
    val testResult: StateFlow<String?> = _testResult.asStateFlow()

    private val _isTesting = MutableStateFlow(false)
    val isTesting: StateFlow<Boolean> = _isTesting.asStateFlow()

    private val _actionResult = MutableStateFlow<String?>(null)
    val actionResult: StateFlow<String?> = _actionResult.asStateFlow()

    init {
        viewModelScope.launch {
            val key = securePreferencesManager.apiKeyFlow.first()
            if (key != null) {
                _apiKey.value = key
            }
        }
    }
    
    val tokenUsage = securePreferencesManager.tokenUsageFlow

    fun updateApiKey(newKey: String) {
        _apiKey.value = newKey
    }

    fun saveApiKey() {
        viewModelScope.launch {
            securePreferencesManager.saveApiKey(_apiKey.value.trim())
            _actionResult.value = "API Key Saved"
        }
    }

    fun testConnection() {
        if (_apiKey.value.isBlank()) {
            _testResult.value = "Please enter and save an API key first."
            return
        }
        
        _isTesting.value = true
        _testResult.value = null
        
        viewModelScope.launch {
            val result = groqRepository.testConnection(_apiKey.value)
            if (result.isSuccess) {
                _testResult.value = "Connection Successful!"
            } else {
                _testResult.value = "Connection Failed: ${result.exceptionOrNull()?.message}"
            }
            _isTesting.value = false
        }
    }

    fun clearTestResult() {
        _testResult.value = null
    }

    fun clearActionResult() {
        _actionResult.value = null
    }

    fun fetchAllStores(onLoaded: (List<StoreWithContacts>) -> Unit) {
        viewModelScope.launch {
            val stores = storeDao.getAllStoresWithContacts().first()
            onLoaded(stores)
        }
    }

    fun backupDatabase(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.backupDatabase(application, uri)
            if (result.isSuccess) {
                _actionResult.value = "Database backed up successfully"
            } else {
                _actionResult.value = "Backup failed: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun restoreDatabase(uri: Uri, onRestoreSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = BackupManager.restoreDatabase(application, uri)
            if (result.isSuccess) {
                _actionResult.value = "Database restored successfully. Please restart the app."
                onRestoreSuccess()
            } else {
                _actionResult.value = "Restore failed: ${result.exceptionOrNull()?.message}"
            }
        }
    }
}

class SettingsViewModelFactory(
    private val application: Application,
    private val securePreferencesManager: SecurePreferencesManager,
    private val groqRepository: GroqRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(application, securePreferencesManager, groqRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
