package com.supercalc.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_entries ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Update
    suspend fun update(entry: HistoryEntity)

    @Delete
    suspend fun delete(entry: HistoryEntity)

    @Query("DELETE FROM history_entries")
    suspend fun clearAll()
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspace_items ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WorkspaceEntity): Long

    @Delete
    suspend fun delete(item: WorkspaceEntity)

    @Query("DELETE FROM workspace_items")
    suspend fun clearAll()
}

@Dao
interface CustomMathDao {
    @Query("SELECT * FROM custom_constants ORDER BY name ASC")
    fun observeConstants(): Flow<List<CustomConstantEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConstant(c: CustomConstantEntity)

    @Delete
    suspend fun deleteConstant(c: CustomConstantEntity)

    @Query("SELECT * FROM custom_functions ORDER BY name ASC")
    fun observeFunctions(): Flow<List<CustomFunctionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFunction(f: CustomFunctionEntity)

    @Delete
    suspend fun deleteFunction(f: CustomFunctionEntity)

    @Query("SELECT * FROM custom_units ORDER BY name ASC")
    fun observeUnits(): Flow<List<CustomUnitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnit(u: CustomUnitEntity)

    @Delete
    suspend fun deleteUnit(u: CustomUnitEntity)
}

@Dao
interface MarketCacheDao {
    @Query("SELECT * FROM market_cache ORDER BY symbol ASC")
    fun observeAll(): Flow<List<MarketCacheEntity>>

    @Query("SELECT * FROM market_cache WHERE category = :category ORDER BY symbol ASC")
    fun observeByCategory(category: String): Flow<List<MarketCacheEntity>>

    @Query("SELECT * FROM market_cache WHERE category = :category")
    suspend fun getByCategory(category: String): List<MarketCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MarketCacheEntity>)

    @Query("DELETE FROM market_cache")
    suspend fun clearAll()
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries")
    suspend fun getAllOnce(): List<VaultEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: VaultEntryEntity): Long

    @Update
    suspend fun update(entry: VaultEntryEntity)

    @Delete
    suspend fun delete(entry: VaultEntryEntity)

    @Query("DELETE FROM vault_entries")
    suspend fun clearAll()
}
