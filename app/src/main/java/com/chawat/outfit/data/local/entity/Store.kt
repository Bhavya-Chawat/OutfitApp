package com.chawat.outfit.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "store")
data class Store(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val shopName: String,
    val address: String,
    val area: String? = null,
    val city: String? = null,
    val pincode: String? = null,
    val state: String? = null,
    val gstin: String? = null,
    val email: String? = null,
    val website: String? = null,
    val categories: List<String> = emptyList(),
    val rating: Int = 0,
    val notes: String? = null,
    val isVisited: Boolean = false,
    val isActive: Boolean = true,
    val isFavorite: Boolean = false,
    val priority: Priority = Priority.MEDIUM,
    val dateAdded: Long = System.currentTimeMillis(),
    val dateUpdated: Long = System.currentTimeMillis()
)
