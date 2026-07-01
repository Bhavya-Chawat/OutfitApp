package com.chawat.outfit.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.chawat.outfit.data.local.entity.Contact
import com.chawat.outfit.data.local.entity.Store
import com.chawat.outfit.data.local.entity.StoreWithContacts
import kotlinx.coroutines.flow.Flow

@Dao
interface StoreDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStore(store: Store): Long

    @Update
    suspend fun updateStore(store: Store): Int

    @Delete
    suspend fun deleteStore(store: Store): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<Contact>): List<Long>

    @Update
    suspend fun updateContact(contact: Contact): Int

    @Delete
    suspend fun deleteContact(contact: Contact): Int

    @Query("DELETE FROM contact WHERE storeId = :storeId")
    suspend fun deleteContactsByStoreId(storeId: Int): Int

    @Transaction
    @Query("SELECT * FROM store WHERE id = :id LIMIT 1")
    suspend fun getStoreWithContacts(id: Int): StoreWithContacts?

    @Transaction
    @Query("SELECT * FROM store ORDER BY dateUpdated DESC")
    fun getAllStoresWithContacts(): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("""
        SELECT DISTINCT s.* FROM store s 
        LEFT JOIN contact c ON s.id = c.storeId 
        WHERE s.shopName LIKE '%' || :query || '%' 
        OR c.name LIKE '%' || :query || '%' 
        OR c.phone LIKE '%' || :query || '%' 
        OR s.area LIKE '%' || :query || '%' 
        OR s.city LIKE '%' || :query || '%' 
        OR s.gstin LIKE '%' || :query || '%' 
        OR s.categories LIKE '%' || :query || '%' 
        OR s.notes LIKE '%' || :query || '%'
        ORDER BY s.dateUpdated DESC
    """)
    fun searchStores(query: String): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE city = :city ORDER BY dateUpdated DESC")
    fun filterByCity(city: String): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE area = :area ORDER BY dateUpdated DESC")
    fun filterByArea(area: String): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE categories LIKE '%' || :category || '%' ORDER BY dateUpdated DESC")
    fun filterByCategory(category: String): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE rating >= :minRating ORDER BY rating DESC, dateUpdated DESC")
    fun filterByMinRating(minRating: Int): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE isVisited = :isVisited ORDER BY dateUpdated DESC")
    fun filterByVisited(isVisited: Boolean): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE isActive = :isActive ORDER BY dateUpdated DESC")
    fun filterByActive(isActive: Boolean): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE isFavorite = :isFavorite ORDER BY dateUpdated DESC")
    fun filterByFavorite(isFavorite: Boolean): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE gstin IS NOT NULL AND gstin != '' ORDER BY dateUpdated DESC")
    fun filterHasGstin(): Flow<List<StoreWithContacts>>

    @Transaction
    @Query("SELECT * FROM store WHERE email IS NOT NULL AND email != '' ORDER BY dateUpdated DESC")
    fun filterHasEmail(): Flow<List<StoreWithContacts>>

    @Query("""
        SELECT s.* FROM store s 
        LEFT JOIN contact c ON s.id = c.storeId 
        WHERE (s.gstin = :gstin AND s.gstin != '' AND s.gstin IS NOT NULL) 
        OR (c.phone = :phone AND c.phone != '')
        LIMIT 1
    """)
    suspend fun findDuplicate(phone: String, gstin: String?): Store?

    @Query("SELECT DISTINCT city FROM store WHERE city IS NOT NULL AND city != '' ORDER BY city ASC")
    fun getDistinctCities(): Flow<List<String>>

    @Query("SELECT DISTINCT area FROM store WHERE area IS NOT NULL AND area != '' ORDER BY area ASC")
    fun getDistinctAreas(): Flow<List<String>>

    @Query("UPDATE store SET isFavorite = :isFavorite WHERE id = :storeId")
    suspend fun updateFavoriteStatus(storeId: Int, isFavorite: Boolean): Int
}
