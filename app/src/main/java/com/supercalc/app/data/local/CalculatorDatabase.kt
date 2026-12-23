package com.supercalc.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HistoryEntity::class,
        WorkspaceEntity::class,
        CustomConstantEntity::class,
        CustomFunctionEntity::class,
        CustomUnitEntity::class,
        MarketCacheEntity::class,
        VaultEntryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class CalculatorDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun customMathDao(): CustomMathDao
    abstract fun marketCacheDao(): MarketCacheDao
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile
        private var instance: CalculatorDatabase? = null

        fun getInstance(context: Context): CalculatorDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalculatorDatabase::class.java,
                    "calculator_ultra.db",
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
