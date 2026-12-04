package com.example.expensetracker.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.expensetracker.planner.EntryType
import com.example.expensetracker.planner.LedgerItem
import java.time.LocalDate

/** A ledger entry. Amount is stored in minor units (poisha); date as epoch day. */
@Entity(tableName = "entries", indices = [Index("dateEpochDay")])
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    override val type: EntryType,
    override val amountMinor: Long,
    val note: String,
    override val dateEpochDay: Long,
    val createdAtMillis: Long,
    /** Vault item this entry moved money into or out of. */
    val vaultId: Long? = null
) : LedgerItem

@Entity(tableName = "vault")
data class VaultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountMinor: Long
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    val limitMinor: Long
)

fun EntryEntity.localDate(): LocalDate = LocalDate.ofEpochDay(dateEpochDay)
