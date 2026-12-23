package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CollectionDateEntity
import com.example.data.model.CollectionEntryEntity
import com.example.data.model.ReportMetaEntity
import com.example.data.model.WorkerEntity

@Database(
    entities = [
        ReportMetaEntity::class,
        CollectionDateEntity::class,
        WorkerEntity::class,
        CollectionEntryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sks_lalpur_ledger.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
