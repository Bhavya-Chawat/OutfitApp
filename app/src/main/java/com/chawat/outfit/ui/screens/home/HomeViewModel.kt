package com.chawat.outfit.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chawat.outfit.data.local.OutfitDatabase
import com.chawat.outfit.data.local.entity.StoreWithContacts
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class StoreFilters(
    val quickFilter: QuickFilter = QuickFilter.ALL,
    val cities: Set<String> = emptySet(),
    val areas: Set<String> = emptySet(),
    val categories: Set<String> = emptySet(),
    val minRating: Int = 0,
    val isVisited: Boolean? = null,
    val isActive: Boolean? = null,
    val hasGstin: Boolean? = null,
    val hasEmail: Boolean? = null
)

enum class QuickFilter {
    ALL, MENS, LADIES, KIDS, FAMILY_STORE, BENGALURU, FAVORITES
}

enum class SortOption {
    SHOP_NAME, AREA, CITY, RATING, DATE_ADDED, RECENTLY_UPDATED
}

@OptIn(FlowPreview::class)
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val storeDao = OutfitDatabase.getDatabase(application).storeDao()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _filters = MutableStateFlow(StoreFilters())
    val filters = _filters.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.RECENTLY_UPDATED)
    val sortOption = _sortOption.asStateFlow()

    private val _sortAscending = MutableStateFlow(false)
    val sortAscending = _sortAscending.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    val distinctCities = storeDao.getDistinctCities().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val distinctAreas = storeDao.getDistinctAreas().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val stores: StateFlow<List<StoreWithContacts>> = combine(
        storeDao.getAllStoresWithContacts().onEach { _isLoading.value = false },
        _searchQuery.debounce(300),
        _filters,
        _sortOption,
        _sortAscending
    ) { allStores, query, filters, sort, asc ->
        var list = allStores

        // 1. Search Query filtering
        if (query.isNotBlank()) {
            val q = query.lowercase()
            list = list.filter { item ->
                item.store.shopName.lowercase().contains(q) ||
                item.store.area?.lowercase()?.contains(q) == true ||
                item.store.city?.lowercase()?.contains(q) == true ||
                item.store.gstin?.lowercase()?.contains(q) == true ||
                item.store.categories.any { it.lowercase().contains(q) } ||
                item.store.notes?.lowercase()?.contains(q) == true ||
                item.contacts.any { it.name?.lowercase()?.contains(q) == true || it.phone.contains(q) }
            }
        }

        // 2. Quick Filters
        list = when (filters.quickFilter) {
            QuickFilter.ALL -> list
            QuickFilter.MENS -> list.filter { it.store.categories.any { c -> c.contains("Men", true) } }
            QuickFilter.LADIES -> list.filter { it.store.categories.any { c -> c.contains("Ladies", true) } }
            QuickFilter.KIDS -> list.filter { it.store.categories.any { c -> c.contains("Kids", true) } }
            QuickFilter.FAMILY_STORE -> list.filter { it.store.categories.any { c -> c.contains("Family", true) } }
            QuickFilter.BENGALURU -> list.filter { it.store.city?.contains("Bengaluru", true) == true || it.store.city?.contains("Bangalore", true) == true }
            QuickFilter.FAVORITES -> list.filter { it.store.isFavorite }
        }

        // 3. Bottom Sheet Filters
        if (filters.cities.isNotEmpty()) {
            list = list.filter { it.store.city in filters.cities }
        }
        if (filters.areas.isNotEmpty()) {
            list = list.filter { it.store.area in filters.areas }
        }
        if (filters.categories.isNotEmpty()) {
            list = list.filter { item ->
                filters.categories.any { cat -> item.store.categories.contains(cat) }
            }
        }
        if (filters.minRating > 0) {
            list = list.filter { it.store.rating >= filters.minRating }
        }
        if (filters.isVisited != null) {
            list = list.filter { it.store.isVisited == filters.isVisited }
        }
        if (filters.isActive != null) {
            list = list.filter { it.store.isActive == filters.isActive }
        }
        if (filters.hasGstin != null) {
            val req = filters.hasGstin
            list = list.filter { (!it.store.gstin.isNullOrBlank()) == req }
        }
        if (filters.hasEmail != null) {
            val req = filters.hasEmail
            list = list.filter { (!it.store.email.isNullOrBlank()) == req }
        }

        // 4. Sorting
        list = when (sort) {
            SortOption.SHOP_NAME -> if (asc) list.sortedBy { it.store.shopName } else list.sortedByDescending { it.store.shopName }
            SortOption.AREA -> if (asc) list.sortedBy { it.store.area } else list.sortedByDescending { it.store.area }
            SortOption.CITY -> if (asc) list.sortedBy { it.store.city } else list.sortedByDescending { it.store.city }
            SortOption.RATING -> if (asc) list.sortedBy { it.store.rating } else list.sortedByDescending { it.store.rating }
            SortOption.DATE_ADDED -> if (asc) list.sortedBy { it.store.dateAdded } else list.sortedByDescending { it.store.dateAdded }
            SortOption.RECENTLY_UPDATED -> if (asc) list.sortedBy { it.store.dateUpdated } else list.sortedByDescending { it.store.dateUpdated }
        }

        list
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())


    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setQuickFilter(filter: QuickFilter) {
        _filters.value = _filters.value.copy(quickFilter = filter)
    }

    fun updateFilters(updater: (StoreFilters) -> StoreFilters) {
        _filters.value = updater(_filters.value)
    }

    fun updateSort(option: SortOption, ascending: Boolean) {
        _sortOption.value = option
        _sortAscending.value = ascending
    }

    fun toggleFavorite(storeId: Int, isFavorite: Boolean) {
        viewModelScope.launch {
            storeDao.updateFavoriteStatus(storeId, isFavorite)
        }
    }
}

class HomeViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
