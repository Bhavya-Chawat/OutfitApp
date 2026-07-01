package com.chawat.outfit.feature.scanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chawat.outfit.data.local.OutfitDatabase
import com.chawat.outfit.data.local.entity.Contact
import com.chawat.outfit.data.local.entity.Store
import com.chawat.outfit.data.remote.dto.ContactDto
import com.chawat.outfit.data.remote.dto.ParsedStoreData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class ReviewViewModel(
    application: Application,
    parsedJson: String
) : AndroidViewModel(application) {

    private val storeDao = OutfitDatabase.getDatabase(application).storeDao()
    
    private val _parsedData = MutableStateFlow(
        try {
            val decoded = Json.decodeFromString<ParsedStoreData>(parsedJson)
            // Ensure at least one empty contact exists if null
            if (decoded.contacts.isNullOrEmpty()) {
                decoded.copy(contacts = listOf(ContactDto("", "")))
            } else {
                decoded
            }
        } catch (e: Exception) {
            ParsedStoreData(contacts = listOf(ContactDto("", "")))
        }
    )
    val parsedData: StateFlow<ParsedStoreData> = _parsedData.asStateFlow()

    private val _isValid = MutableStateFlow(false)
    val isValid: StateFlow<Boolean> = _isValid.asStateFlow()
    
    private val _duplicateFound = MutableStateFlow<Store?>(null)
    val duplicateFound: StateFlow<Store?> = _duplicateFound.asStateFlow()

    init {
        validate()
    }

    fun updateField(updater: (ParsedStoreData) -> ParsedStoreData) {
        _parsedData.value = updater(_parsedData.value)
        validate()
    }

    private fun validate() {
        val data = _parsedData.value
        val hasName = !data.shopName.isNullOrBlank()
        val hasAddress = !data.address.isNullOrBlank()
        val hasPhone = data.contacts?.any { !it.phone.isNullOrBlank() } == true
        
        _isValid.value = hasName && hasAddress && hasPhone
    }

    fun attemptSave(onSaved: (Int) -> Unit) {
        if (!_isValid.value) return
        val data = _parsedData.value
        
        viewModelScope.launch {
            val phone = data.contacts?.firstOrNull { !it.phone.isNullOrBlank() }?.phone ?: ""
            val gstin = data.gstin
            val dup = storeDao.findDuplicate(phone, gstin)
            if (dup != null && dup.id != data.id) {
                _duplicateFound.value = dup
            } else {
                forceSave(onSaved)
            }
        }
    }
    
    fun dismissDuplicateDialog() {
        _duplicateFound.value = null
    }

    fun forceSave(onSaved: (Int) -> Unit) {
        if (!_isValid.value) return
        
        val data = _parsedData.value
        viewModelScope.launch {
            val store = Store(
                id = data.id ?: 0,
                shopName = data.shopName ?: "",
                address = data.address ?: "",
                area = data.area,
                city = data.city,
                pincode = data.pincode,
                state = data.state,
                gstin = data.gstin,
                email = data.email,
                website = data.website,
                categories = data.categories ?: emptyList(),
                notes = data.notes
            )
            
            if (data.id != null && data.id != 0) {
                storeDao.deleteContactsByStoreId(data.id)
            }
            
            val storeId = storeDao.insertStore(store).toInt()
            
            data.contacts?.forEachIndexed { index, contactDto ->
                if (!contactDto.phone.isNullOrBlank()) {
                    val contact = Contact(
                        storeId = storeId,
                        name = contactDto.name,
                        phone = contactDto.phone ?: "",
                        isPrimary = index == 0
                    )
                    storeDao.insertContact(contact)
                }
            }
            onSaved(storeId)
        }
    }
}

class ReviewViewModelFactory(
    private val application: Application,
    private val parsedJson: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReviewViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ReviewViewModel(application, parsedJson) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
