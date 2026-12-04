package com.example.expensetracker.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.data.Backup
import com.example.expensetracker.data.EntryEntity
import com.example.expensetracker.data.ExpenseDatabase
import com.example.expensetracker.data.ExpenseRepository
import com.example.expensetracker.data.VaultEntity
import com.example.expensetracker.pdf.PdfExporter
import com.example.expensetracker.planner.EntryType
import com.example.expensetracker.planner.Plan
import com.example.expensetracker.planner.Planner
import com.example.expensetracker.planner.spentMinor
import com.example.expensetracker.util.Fmt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/** The choices in the "Type" menu. [sign] is only negative for deductions. */
enum class EntryChoice(val label: String, val type: EntryType, val sign: Int = 1) {
    SPENT("Spent", EntryType.SPEND),
    PARENTS("Received from parents (+days)", EntryType.PARENT),
    EXTRA("Extra income (no day change)", EntryType.EXTRA),
    DEDUCT("Deduct, e.g. rent (-balance, -days)", EntryType.ADJUST, -1),
    ADD("Add adjustment (+balance, +days)", EntryType.ADJUST)
}

data class DayGroup(val date: LocalDate, val spent: Long, val items: List<EntryEntity>)
data class MonthGroup(val month: YearMonth, val spent: Long, val days: List<DayGroup>) {
    val items: List<EntryEntity> get() = days.flatMap { it.items }
}

data class UiState(
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val choice: EntryChoice = EntryChoice.SPENT,
    val amountText: String = "",
    val note: String = "",
    val amountError: String? = null,
    val plan: Plan = Plan(),
    val limit: Long = Planner.DEFAULT_LIMIT_MINOR,
    val entries: List<EntryEntity> = emptyList(),
    val vault: List<VaultEntity> = emptyList(),
    val dayEntries: List<EntryEntity> = emptyList(),
    val daySpent: Long = 0,
    val months: List<MonthGroup> = emptyList(),
    val totalSpent: Long = 0,
    val expandedMonths: Set<YearMonth> = emptySet(),
    val expandedDays: Set<LocalDate> = emptySet(),
    val busy: Boolean = false,
    val savedPdf: Uri? = null
)

sealed interface UiEvent {
    data class Deleted(val entry: EntryEntity) : UiEvent
    data class Message(val text: String) : UiEvent
}

private data class Form(
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val choice: EntryChoice = EntryChoice.SPENT,
    val amountText: String = "",
    val note: String = "",
    val amountError: String? = null,
    val expandedMonths: Set<YearMonth> = setOf(YearMonth.now()),
    val expandedDays: Set<LocalDate> = emptySet(),
    val busy: Boolean = false,
    val savedPdf: Uri? = null
)

class ExpenseViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = ExpenseRepository(ExpenseDatabase.get(app))
    private val form = MutableStateFlow(Form())
    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<UiState> =
        combine(repo.observeEntries(), repo.observeVault(), repo.observeLimit(), form) { entries, vault, limit, f ->
            val dayItems = entries.filter { it.dateEpochDay == f.selectedDate.toEpochDay() }
            val months = entries
                .groupBy { YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) }
                .entries
                .sortedByDescending { it.key }
                .map { (month, list) ->
                    MonthGroup(
                        month = month,
                        spent = spentMinor(list),
                        days = list.groupBy { it.dateEpochDay }
                            .entries
                            .sortedByDescending { it.key }
                            .map { (day, items) -> DayGroup(LocalDate.ofEpochDay(day), spentMinor(items), items) }
                    )
                }
            UiState(
                today = f.today,
                selectedDate = f.selectedDate,
                choice = f.choice,
                amountText = f.amountText,
                note = f.note,
                amountError = f.amountError,
                plan = Planner.calculate(entries, limit, f.today.toEpochDay()),
                limit = limit,
                entries = entries,
                vault = vault,
                dayEntries = dayItems,
                daySpent = spentMinor(dayItems),
                months = months,
                totalSpent = spentMinor(entries),
                expandedMonths = f.expandedMonths,
                expandedDays = f.expandedDays,
                busy = f.busy,
                savedPdf = f.savedPdf
            )
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        // Keeps "today" correct if the app stays open past midnight.
        viewModelScope.launch {
            while (true) {
                refresh()
                delay(30_000)
            }
        }
    }

    fun refresh() {
        val now = LocalDate.now()
        form.update { f ->
            if (f.today == now) f else f.copy(
                today = now,
                selectedDate = if (f.selectedDate == f.today) now else f.selectedDate
            )
        }
    }

    private fun message(text: String) {
        _events.trySend(UiEvent.Message(text))
    }

    /** Runs a database or file action and reports failures instead of crashing. */
    private fun act(failure: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message("$failure. Please try again.")
            }
        }
    }

    // ---- form ----
    fun onChoice(choice: EntryChoice) = form.update { it.copy(choice = choice) }

    fun onAmountChange(text: String) {
        if (Fmt.isValidAmountInput(text)) form.update { it.copy(amountText = text, amountError = null) }
    }

    fun onNoteChange(text: String) = form.update { it.copy(note = text.take(100)) }

    fun onDateSelected(date: LocalDate) = form.update { it.copy(selectedDate = date) }

    fun goToToday() = form.update { it.copy(selectedDate = it.today) }

    fun addEntry() {
        val f = form.value
        val minor = Fmt.parseAmountToMinor(f.amountText)
        if (minor == null) {
            val error = if (f.amountText.isBlank()) "Enter an amount" else "Enter a number greater than 0"
            form.update { it.copy(amountError = error) }
            return
        }
        // Clear first, so a double tap cannot add the entry twice.
        form.update { it.copy(amountText = "", note = "", amountError = null) }
        act("Could not add the entry") {
            repo.add(f.choice.type, minor * f.choice.sign, f.note.trim(), f.selectedDate)
            message("Entry added")
        }
    }

    fun updateEntry(entry: EntryEntity) = act("Could not save the change") {
        repo.update(entry)
        message("Entry updated")
    }

    fun deleteEntry(entry: EntryEntity) = act("Could not delete the entry") {
        if (repo.delete(entry)) _events.send(UiEvent.Deleted(entry))
        else message("The vault no longer holds this money, so this entry stays")
    }

    fun undoDelete(entry: EntryEntity) = act("Could not undo") {
        if (!repo.restore(entry)) message("Could not undo: the vault amount has changed")
    }

    fun moveDay(from: LocalDate, to: LocalDate) = act("Could not change the date") {
        val n = repo.moveDay(from, to)
        message("Moved $n entries to ${to.format(Fmt.dateField)}")
    }

    // ---- vault ----
    fun addVaultItem(name: String, amountMinor: Long, deduct: Boolean) = act("Could not add the item") {
        repo.addVaultItem(name, amountMinor, deduct, LocalDate.now())
    }

    fun moveToVault(vaultId: Long?, amountMinor: Long) = act("Could not move the money") {
        if (amountMinor <= 0) message("There is nothing to move")
        else if (repo.moveToVault(vaultId, amountMinor, LocalDate.now())) message("Moved to vault")
        else message("Not enough in main balance")
    }

    fun release(vaultId: Long, amountMinor: Long) = act("Could not release the money") {
        if (!repo.release(vaultId, amountMinor, LocalDate.now())) message("That is more than the item holds")
    }

    fun markSpent(vaultId: Long) = act("Could not clear the item") { repo.markSpent(vaultId) }

    // ---- settings and data ----
    fun setLimit(limitMinor: Long) = act("Could not save the limit") {
        repo.setLimit(limitMinor)
        message("Base limit saved")
    }

    fun deleteMonth(month: YearMonth) = act("Could not delete the month") {
        val n = repo.deleteMonth(month)
        message("Deleted $n entries from ${month.format(Fmt.monthYear)}")
    }

    fun reset() = act("Could not reset") {
        repo.reset()
        message("Everything deleted")
    }

    fun exportBackup(uri: Uri) = act("Could not save the backup") {
        val data = repo.snapshot()
        withContext(Dispatchers.IO) {
            val out = checkNotNull(getApplication<Application>().contentResolver.openOutputStream(uri, "wt"))
            out.bufferedWriter().use { it.write(Backup.toJson(data)) }
        }
        message("Backup saved")
    }

    fun importBackup(uri: Uri) = act("That file is not a readable backup") {
        val data = withContext(Dispatchers.IO) {
            val input = checkNotNull(getApplication<Application>().contentResolver.openInputStream(uri))
            Backup.fromJson(input.bufferedReader().use { it.readText() })
        }
        repo.replaceAll(data)
        message("Backup restored")
    }

    // ---- drill-down ----
    fun toggleMonth(month: YearMonth) = form.update { it.copy(expandedMonths = it.expandedMonths.toggle(month)) }

    fun toggleDay(day: LocalDate) = form.update { it.copy(expandedDays = it.expandedDays.toggle(day)) }

    private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

    // ---- PDF ----
    fun exportMonth(month: YearMonth) = runExport(
        title = "Planner Report - ${month.format(Fmt.monthYear)}",
        fileName = "Taka_$month.pdf",
        includeVault = false
    ) { repo.getMonth(month) }

    fun exportAll() = runExport(
        title = "Taka Planner - All Entries",
        fileName = "Taka_All_${LocalDate.now()}.pdf",
        includeVault = true
    ) { repo.getAll() }

    private fun runExport(
        title: String,
        fileName: String,
        includeVault: Boolean,
        load: suspend () -> List<EntryEntity>
    ) {
        if (form.value.busy) return
        form.update { it.copy(busy = true) }
        act("Could not create the PDF") {
            try {
                val rows = load()
                val vault = if (includeVault) repo.getVault() else emptyList()
                if (rows.isEmpty() && vault.isEmpty()) {
                    message("Nothing to export")
                } else {
                    val uri = withContext(Dispatchers.IO) {
                        PdfExporter.export(getApplication(), title, fileName, rows, vault)
                    }
                    form.update { it.copy(savedPdf = uri) }
                }
            } finally {
                form.update { it.copy(busy = false) }
            }
        }
    }

    fun dismissSavedPdf() = form.update { it.copy(savedPdf = null) }
}
