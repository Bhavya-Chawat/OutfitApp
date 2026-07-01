package com.chawat.outfit.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.chawat.outfit.data.local.dao.StoreDao
import com.chawat.outfit.data.local.entity.Contact
import com.chawat.outfit.data.local.entity.Store

@Database(
    entities = [Store::class, Contact::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class OutfitDatabase : RoomDatabase() {

    abstract fun storeDao(): StoreDao

    companion object {
        @Volatile
        private var INSTANCE: OutfitDatabase? = null

        fun getDatabase(context: Context): OutfitDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    OutfitDatabase::class.java,
                    "outfit_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
