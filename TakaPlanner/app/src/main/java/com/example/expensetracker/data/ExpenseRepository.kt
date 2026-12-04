package com.example.expensetracker.data

import androidx.room.withTransaction
import com.example.expensetracker.planner.EntryType
import com.example.expensetracker.planner.Planner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

class ExpenseRepository(private val db: ExpenseDatabase) {
    private val dao = db.plannerDao()

    fun observeEntries(): Flow<List<EntryEntity>> = dao.observeEntries()
    fun observeVault(): Flow<List<VaultEntity>> = dao.observeVault()
    fun observeLimit(): Flow<Long> = dao.observeLimit().map { it ?: Planner.DEFAULT_LIMIT_MINOR }

    suspend fun add(type: EntryType, amountMinor: Long, note: String, date: LocalDate) {
        dao.insert(entry(type, amountMinor, note, date, null))
    }

    private fun entry(type: EntryType, amountMinor: Long, note: String, date: LocalDate, vaultId: Long?) =
        EntryEntity(
            type = type,
            amountMinor = amountMinor,
            note = note,
            dateEpochDay = date.toEpochDay(),
            createdAtMillis = System.currentTimeMillis(),
            vaultId = vaultId
        )

    suspend fun update(entry: EntryEntity) = dao.update(entry)
    suspend fun moveDay(from: LocalDate, to: LocalDate): Int = dao.moveDay(from.toEpochDay(), to.toEpochDay())

    /** Deletes an entry and reverses its vault movement. False if the vault no longer holds that money. */
    suspend fun delete(entry: EntryEntity): Boolean = applyVault(entry, removing = true)

    suspend fun restore(entry: EntryEntity): Boolean = applyVault(entry, removing = false)

    private suspend fun applyVault(entry: EntryEntity, removing: Boolean): Boolean = db.withTransaction {
        val vaultId = entry.vaultId
        if (entry.type.movesVault && vaultId != null) {
            val item = dao.vaultItem(vaultId)
            val next = Planner.vaultAfter(entry.type, entry.amountMinor, item?.amountMinor ?: 0, removing)
                ?: return@withTransaction false
            if (next == 0L) dao.deleteVaultItem(vaultId)
            else dao.putVault(VaultEntity(vaultId, item?.name ?: entry.note.ifBlank { "Savings" }, next))
        }
        if (removing) dao.delete(entry) else dao.insert(entry)
        true
    }

    suspend fun addVaultItem(name: String, amountMinor: Long, deductFromMain: Boolean, today: LocalDate) {
        db.withTransaction {
            val id = dao.putVault(VaultEntity(name = name, amountMinor = amountMinor))
            if (deductFromMain) dao.insert(entry(EntryType.TOVAULT, amountMinor, name, today, id))
        }
    }

    /** Moves savings from main into a vault item ([vaultId] null creates one). False if main is too small. */
    suspend fun moveToVault(vaultId: Long?, amountMinor: Long, today: LocalDate): Boolean = db.withTransaction {
        val balance = Planner.calculate(dao.getEntries(), limit(), today.toEpochDay()).balance
        if (amountMinor > balance) return@withTransaction false
        val item = vaultId?.let { dao.vaultItem(it) } ?: VaultEntity(name = "Savings", amountMinor = 0)
        val id = dao.putVault(item.copy(amountMinor = item.amountMinor + amountMinor))
        dao.insert(entry(EntryType.SAVEVAULT, amountMinor, item.name, today, id))
        true
    }

    suspend fun release(vaultId: Long, amountMinor: Long, today: LocalDate): Boolean = db.withTransaction {
        val item = dao.vaultItem(vaultId)
        if (item == null || amountMinor > item.amountMinor) return@withTransaction false
        val left = item.amountMinor - amountMinor
        if (left == 0L) dao.deleteVaultItem(vaultId) else dao.putVault(item.copy(amountMinor = left))
        dao.insert(entry(EntryType.FROMVAULT, amountMinor, item.name, today, vaultId))
        true
    }

    suspend fun markSpent(vaultId: Long) = dao.deleteVaultItem(vaultId)

    suspend fun setLimit(limitMinor: Long) = dao.putSettings(SettingsEntity(limitMinor = limitMinor))
    suspend fun limit(): Long = dao.getLimit() ?: Planner.DEFAULT_LIMIT_MINOR

    suspend fun getAll(): List<EntryEntity> = dao.getEntries()
    suspend fun getVault(): List<VaultEntity> = dao.getVault()

    suspend fun getMonth(month: YearMonth): List<EntryEntity> =
        dao.getBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())

    suspend fun deleteMonth(month: YearMonth): Int =
        dao.deleteBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())

    /** Wipes entries, vault and settings. */
    suspend fun reset() = replaceAll(BackupData(Planner.DEFAULT_LIMIT_MINOR, emptyList(), emptyList()))

    suspend fun snapshot(): BackupData = db.withTransaction { BackupData(limit(), getAll(), getVault()) }

    suspend fun replaceAll(data: BackupData) {
        db.withTransaction {
            dao.deleteEntries()
            dao.deleteVault()
            dao.putSettings(SettingsEntity(limitMinor = data.limitMinor))
            data.vault.forEach { dao.putVault(it) }
            data.entries.forEach { dao.insert(it) }
        }
    }
}
