package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CustomerVehicleEntity::class,
        ServiceOrderEntity::class,
        QuoteEntity::class,
        RemissionEntity::class,
        CashMovementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerVehicleDao(): CustomerVehicleDao
    abstract fun serviceOrderDao(): ServiceOrderDao
    abstract fun quoteDao(): QuoteDao
    abstract fun remissionDao(): RemissionDao
    abstract fun cashMovementDao(): CashMovementDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "h_serviautoz.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
