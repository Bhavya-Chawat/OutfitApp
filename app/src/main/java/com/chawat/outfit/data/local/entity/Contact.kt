package com.chawat.outfit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "contact",
    foreignKeys = [
        ForeignKey(
            entity = Store::class,
            parentColumns = ["id"],
            childColumns = ["storeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["storeId"])]
)
data class Contact(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val storeId: Int,
    val name: String? = null,
    val phone: String,
    val isPrimary: Boolean = false
)
