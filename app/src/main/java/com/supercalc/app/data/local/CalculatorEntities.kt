package com.supercalc.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history_entries")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val category: String = "basic",
    val label: String = "",
    val isFavorite: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "workspace_items")
data class WorkspaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val moduleRoute: String,
    val expression: String,
    val output: String,
    val unit: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_constants")
data class CustomConstantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val symbol: String,
    val value: Double,
    val unit: String = "",
)

@Entity(tableName = "custom_functions")
data class CustomFunctionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val expression: String,
    val description: String = "",
)

@Entity(tableName = "custom_units")
data class CustomUnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: String,
    val name: String,
    val symbol: String,
    val factorToBase: Double,
)

@Entity(tableName = "market_cache")
data class MarketCacheEntity(
    @PrimaryKey val assetKey: String,
    val category: String, // "fx", "crypto", "metal", "commodity"
    val displayName: String,
    val symbol: String,
    val price: Double,
    val change24hPct: Double = 0.0,
    val high24h: Double? = null,
    val low24h: Double? = null,
    val marketCap: Double? = null,
    val volume24h: Double? = null,
    val source: String,
    val status: String, // "LIVE_PUBLIC", "INDICATIVE", "CACHED", "PEGGED"
    val fetchedAtEpochMs: Long,
    val timeZoneId: String,
    val historyCsv: String = "", // comma-separated historical values for mini chart
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryType: String, // "NOTE", "PHOTO", "DOC"
    val folderOrAlbum: String = "General",
    val encryptedTitle: String,
    val encryptedFileName: String, // stored inside filesDir/safe_space/<name>
    val mimeType: String = "text/plain",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
