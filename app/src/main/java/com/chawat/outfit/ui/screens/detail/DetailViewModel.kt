package com.chawat.outfit.ui.screens.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chawat.outfit.data.local.OutfitDatabase
import com.chawat.outfit.data.local.entity.StoreWithContacts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailViewModel(
    application: Application,
    private val storeId: Int
) : AndroidViewModel(application) {

    private val storeDao = OutfitDatabase.getDatabase(application).storeDao()

    private val _storeWithContacts = MutableStateFlow<StoreWithContacts?>(null)
    val storeWithContacts: StateFlow<StoreWithContacts?> = _storeWithContacts.asStateFlow()

    init {
        loadStore()
    }

    private fun loadStore() {
        viewModelScope.launch {
            _storeWithContacts.value = storeDao.getStoreWithContacts(storeId)
        }
    }

    fun updateNotes(notes: String) {
        val current = _storeWithContacts.value ?: return
        if (current.store.notes == notes) return
        
        viewModelScope.launch {
            val updatedStore = current.store.copy(notes = notes, dateUpdated = System.currentTimeMillis())
            storeDao.updateStore(updatedStore)
            _storeWithContacts.value = current.copy(store = updatedStore)
        }
    }

    fun updateRating(rating: Int) {
        val current = _storeWithContacts.value ?: return
        if (current.store.rating == rating) return
        
        viewModelScope.launch {
            val updatedStore = current.store.copy(rating = rating, dateUpdated = System.currentTimeMillis())
            storeDao.updateStore(updatedStore)
            _storeWithContacts.value = current.copy(store = updatedStore)
        }
    }

    fun toggleFavorite() {
        val current = _storeWithContacts.value ?: return
        viewModelScope.launch {
            val isFavorite = !current.store.isFavorite
            storeDao.updateFavoriteStatus(current.store.id, isFavorite)
            val updatedStore = current.store.copy(isFavorite = isFavorite, dateUpdated = System.currentTimeMillis())
            _storeWithContacts.value = current.copy(store = updatedStore)
        }
    }

    fun markContacted() {
        val current = _storeWithContacts.value ?: return
        viewModelScope.launch {
            val updatedStore = current.store.copy(dateUpdated = System.currentTimeMillis())
            storeDao.updateStore(updatedStore)
            _storeWithContacts.value = current.copy(store = updatedStore)
        }
    }

    fun deleteStore(onDeleted: () -> Unit) {
        val current = _storeWithContacts.value ?: return
        viewModelScope.launch {
            storeDao.deleteStore(current.store)
            onDeleted()
        }
    }
}

class DetailViewModelFactory(
    private val application: Application,
    private val storeId: Int
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DetailViewModel(application, storeId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
