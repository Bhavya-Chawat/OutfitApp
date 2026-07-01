package com.chawat.outfit.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class StoreWithContacts(
    @Embedded val store: Store,
    @Relation(
        parentColumn = "id",
        entityColumn = "storeId"
    )
    val contacts: List<Contact>
)
