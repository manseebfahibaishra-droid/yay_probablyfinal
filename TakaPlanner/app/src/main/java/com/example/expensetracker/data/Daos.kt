package com.example.expensetracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannerDao {
    // ---- entries ----
    @Query("SELECT * FROM entries ORDER BY dateEpochDay DESC, createdAtMillis DESC, id DESC")
    fun observeEntries(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries ORDER BY dateEpochDay ASC, createdAtMillis ASC, id ASC")
    suspend fun getEntries(): List<EntryEntity>

    @Query(
        "SELECT * FROM entries WHERE dateEpochDay BETWEEN :start AND :end " +
            "ORDER BY dateEpochDay ASC, createdAtMillis ASC, id ASC"
    )
    suspend fun getBetween(start: Long, end: Long): List<EntryEntity>

    // REPLACE lets "Undo" restore a deleted row with its original id.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: EntryEntity): Long

    @Update
    suspend fun update(entry: EntryEntity)

    @Delete
    suspend fun delete(entry: EntryEntity)

    @Query("UPDATE entries SET dateEpochDay = :to WHERE dateEpochDay = :from")
    suspend fun moveDay(from: Long, to: Long): Int

    @Query("DELETE FROM entries WHERE dateEpochDay BETWEEN :start AND :end")
    suspend fun deleteBetween(start: Long, end: Long): Int

    @Query("DELETE FROM entries")
    suspend fun deleteEntries(): Int

    // ---- vault ----
    @Query("SELECT * FROM vault ORDER BY id")
    fun observeVault(): Flow<List<VaultEntity>>

    @Query("SELECT * FROM vault ORDER BY id")
    suspend fun getVault(): List<VaultEntity>

    @Query("SELECT * FROM vault WHERE id = :id")
    suspend fun vaultItem(id: Long): VaultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putVault(item: VaultEntity): Long

    @Query("DELETE FROM vault WHERE id = :id")
    suspend fun deleteVaultItem(id: Long)

    @Query("DELETE FROM vault")
    suspend fun deleteVault()

    // ---- settings ----
    @Query("SELECT limitMinor FROM settings WHERE id = 0")
    fun observeLimit(): Flow<Long?>

    @Query("SELECT limitMinor FROM settings WHERE id = 0")
    suspend fun getLimit(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSettings(settings: SettingsEntity)
}
