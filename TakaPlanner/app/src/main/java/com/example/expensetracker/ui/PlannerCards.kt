@file:OptIn(ExperimentalLayoutApi::class)

package com.example.expensetracker.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.expensetracker.data.VaultEntity
import com.example.expensetracker.util.Fmt
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

// ---------------------------------------------------------------- stats

/** Today tab, one slim card: left / limit, and the total in main plus today's spending underneath. */
@Composable
fun TodaySummary(state: UiState, modifier: Modifier = Modifier) {
    val p = state.plan
    val over = p.remainingToday < 0
    val x = LocalExtra.current
    val soft = x.onHero.copy(alpha = 0.8f)
    Column(
        modifier
            .fillMaxWidth()
            .background(if (over) x.heroOver else x.hero, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(if (over) "Today over by" else "Today left", style = CT.label, color = soft)
        Row(verticalAlignment = Alignment.Bottom) {
            FitText(
                Fmt.money(abs(p.remainingToday)), CT.big,
                Modifier.weight(1f, fill = false), x.onHero, minSize = 16f
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "/ " + Fmt.money(p.todayLimit),
                style = CT.bigSub, color = soft, maxLines = 1,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitText("Total " + Fmt.money(p.balance), CT.label, Modifier.weight(1f), soft, minSize = 8f)
            FitText(
                "Spent today " + Fmt.money(p.spentToday), CT.label,
                Modifier.weight(1f), soft, TextAlign.End, minSize = 8f
            )
        }
        if (p.daysUsedUp) Text(
            "Planned days used up.",
            style = CT.label.copy(fontWeight = FontWeight.Bold),
            color = x.onHero
        )
    }
}

private class Stat(val label: String, val value: String, val bad: Boolean = false)

/** Deep dive tab: total / days on top, then every number in small two-column groups. Fits one screen. */
@Composable
fun DeepDive(state: UiState, modifier: Modifier = Modifier) {
    val p = state.plan
    val x = LocalExtra.current
    val over = p.remainingToday < 0
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(x.hero, MaterialTheme.shapes.medium)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text("Total / days", style = CT.label, color = x.onHero.copy(alpha = 0.8f))
            FitText(
                Fmt.money(p.startOfDay) + " / " + Fmt.days(max(p.daysLeft, 1.0)) + " days",
                CT.mid, Modifier.fillMaxWidth(), x.onHero, minSize = 14f
            )
        }
        StatGroup(
            "Today",
            listOf(
                Stat(if (over) "Over by" else "Left", Fmt.money(abs(p.remainingToday)), over),
                Stat("Spent today", Fmt.money(p.spentToday)),
                Stat("Today limit", Fmt.money(p.todayLimit), p.todayLimit < state.limit),
                Stat(
                    "From tomorrow",
                    p.fromTomorrow?.let { Fmt.money(it) + "/day" } ?: "n/a",
                    p.fromTomorrow != null && p.fromTomorrow < state.limit
                )
            )
        )
        StatGroup(
            "Days",
            listOf(
                Stat("Days left", Fmt.days(max(p.daysLeft, 0.0))),
                Stat("After today", Fmt.days(max(p.daysLeft - 1, 0.0))),
                Stat("Days planned", Fmt.days(p.totalDays)),
                Stat("Days passed", p.elapsedDays.toString())
            )
        )
        StatGroup(
            "Money",
            listOf(
                Stat("Main balance", Fmt.money(p.balance), p.balance < 0),
                Stat("Start of today", Fmt.money(p.startOfDay)),
                Stat("Base daily limit", Fmt.money(state.limit)),
                Stat("Above daily pace", Fmt.money(p.surplus)),
                Stat("All-time spent", Fmt.money(state.totalSpent))
            )
        )
        if (p.daysUsedUp) Text(
            "Planned days used up.",
            style = CT.label.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun StatGroup(title: String, stats: List<Stat>) {
    val x = LocalExtra.current
    val shape = MaterialTheme.shapes.medium
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, x.line, shape)
    ) {
        Text(
            title,
            style = CT.label.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
        stats.chunked(2).forEach { pair ->
            HorizontalDivider(color = x.line)
            Row(Modifier.fillMaxWidth()) {
                StatCell(pair[0], Modifier.weight(1f))
                if (pair.size > 1) StatCell(pair[1], Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCell(s: Stat, modifier: Modifier) {
    Column(modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
        Text(
            s.label, style = CT.label, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        FitText(
            s.value, CT.value, Modifier.fillMaxWidth(),
            if (s.bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            minSize = 10f
        )
    }
}

// ---------------------------------------------------------------- vault

@Composable
fun VaultCard(
    state: UiState,
    onAddItem: (String, Long, Boolean) -> Unit,
    onMove: (Long?, Long) -> Unit,
    onRelease: (Long, Long) -> Unit,
    onMarkSpent: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var deduct by rememberSaveable { mutableStateOf(false) }
    var move by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf<Long?>(null) }
    var releasing by remember { mutableStateOf<VaultEntity?>(null) }
    var spending by remember { mutableStateOf<VaultEntity?>(null) }

    // Like the web planner: the first item is selected unless "New savings item" is chosen (-1).
    val selected = if (target == -1L) null else state.vault.find { it.id == target } ?: state.vault.firstOrNull()
    val x = LocalExtra.current
    val c = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val amountKeys = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
    val newAmount = Fmt.parseAmountToMinor(amount)
    val moveAmount = Fmt.parseAmountToMinor(move)

    Column(
        modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(x.vault, shape)
                .border(1.dp, x.line, shape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Total in vault", style = CT.input, color = c.onSurfaceVariant, modifier = Modifier.weight(1f))
            FitText(
                Fmt.money(state.vault.sumOf { it.amountMinor }), CT.title,
                Modifier.widthIn(max = 200.dp), c.primary, TextAlign.End, minSize = 12f
            )
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(shape)
                .background(x.vault)
                .border(1.dp, x.line, shape)
        ) {
            if (state.vault.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Vault is empty", style = CT.label, color = c.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(state.vault, key = { it.id }) { v ->
                        Column {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp).heightIn(min = 44.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    v.name, style = CT.row, color = c.onSurface,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                FitText(
                                    Fmt.money(v.amountMinor), CT.row,
                                    Modifier.widthIn(max = 110.dp).padding(horizontal = 4.dp),
                                    c.onSurface, TextAlign.End, minSize = 9f
                                )
                                TinyAction("Release", { releasing = v })
                                TinyAction("Spent", { spending = v })
                            }
                            HorizontalDivider(color = x.line.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // Add an item
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.surface, shape)
                .border(1.dp, x.line, shape)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactField(
                    name, { name = it.take(60) }, "New item name", Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                CompactField(
                    amount, { if (Fmt.isValidAmountInput(it)) amount = it }, "Amount", Modifier.width(110.dp),
                    prefix = Fmt.CURRENCY, keyboardOptions = amountKeys
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TickRow(deduct, { deduct = it }, "Deduct from main", Modifier.weight(1f))
                CompactButton(
                    onClick = {
                        if (newAmount != null) {
                            onAddItem(name.trim(), newAmount, deduct)
                            name = ""; amount = ""; deduct = false
                        }
                    },
                    enabled = name.isNotBlank() && newAmount != null
                ) { Text("Add item") }
            }
        }

        // Move savings
        Row(
            Modifier
                .fillMaxWidth()
                .background(c.surface, shape)
                .border(1.dp, x.line, shape)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactMenu<Long>(
                label = "Move into: ${selected?.name ?: "New item"}",
                options = state.vault.map { it.id to it.name } + (-1L to "New savings item"),
                onSelect = { target = it },
                modifier = Modifier.weight(1f),
                fill = true
            )
            CompactField(
                move, { if (Fmt.isValidAmountInput(it)) move = it }, "Amount", Modifier.width(96.dp),
                prefix = Fmt.CURRENCY,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (moveAmount != null) { onMove(selected?.id, moveAmount); move = "" }
                })
            )
            CompactButton(
                onClick = { if (moveAmount != null) { onMove(selected?.id, moveAmount); move = "" } },
                enabled = moveAmount != null
            ) { Text("Move") }
        }
    }

    releasing?.let { item ->
        var text by remember(item.id) { mutableStateOf(Fmt.minorToInput(item.amountMinor)) }
        val value = Fmt.parseAmountToMinor(text)
        val valid = value != null && value <= item.amountMinor
        AlertDialog(
            onDismissRequest = { releasing = null },
            title = { Text("Release from ${item.name}", style = MaterialTheme.typography.titleMedium) },
            text = {
                AmountField(
                    text,
                    if (valid) null else "Enter up to ${Fmt.money(item.amountMinor)}",
                    { if (Fmt.isValidAmountInput(it)) text = it },
                    Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                QuietButton(
                    onClick = { if (value != null) onRelease(item.id, value); releasing = null },
                    enabled = valid
                ) { Text("Release") }
            },
            dismissButton = { QuietButton(onClick = { releasing = null }) { Text("Cancel") } }
        )
    }

    spending?.let { item ->
        AlertDialog(
            onDismissRequest = { spending = null },
            title = { Text("Mark \"${item.name}\" as spent?", style = MaterialTheme.typography.titleMedium) },
            text = { Text("This clears ${Fmt.money(item.amountMinor)} from the vault. It can't be undone.") },
            confirmButton = {
                QuietButton(onClick = { onMarkSpent(item.id); spending = null }) { Text("Mark spent") }
            },
            dismissButton = { QuietButton(onClick = { spending = null }) { Text("Cancel") } }
        )
    }
}

// ---------------------------------------------------------------- settings

@Composable
fun SettingsCard(
    limit: Long,
    hasData: Boolean,
    onLimit: (Long) -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    onDeleteAll: () -> Unit
) {
    var text by remember { mutableStateOf(Fmt.minorToInput(limit)) }
    LaunchedEffect(limit) { text = Fmt.minorToInput(limit) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) onExport(it)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        pendingImport = it
    }
    val value = Fmt.parseAmountToMinor(text)

    Panel(title = "Settings", spacing = 10) {
        AmountField(
            text, if (value == null) "Enter a number greater than 0" else null,
            { if (Fmt.isValidAmountInput(it)) text = it },
            Modifier.fillMaxWidth(), label = "Base daily limit"
        )
        PrimaryButton(
            onClick = { if (value != null) onLimit(value) },
            enabled = value != null && value != limit,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save limit") }
        HorizontalDivider(color = LocalExtra.current.line)
        Text("Backup", style = MaterialTheme.typography.titleSmall)
        SecondaryButton(
            onClick = { exporter.launch("taka-backup-${LocalDate.now()}.json") },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export backup") }
        SecondaryButton(
            onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Import backup") }
        Text(
            "Saved on this phone only. Export a backup now and then.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(color = LocalExtra.current.line)
        SecondaryButton(
            onClick = onDeleteAll,
            enabled = hasData,
            danger = true,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Delete everything") }
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace all data?", style = MaterialTheme.typography.titleMedium) },
            text = { Text("Importing replaces your current entries, vault and limit with the backup.") },
            confirmButton = {
                QuietButton(onClick = { onImport(uri); pendingImport = null }, danger = true) { Text("Replace data") }
            },
            dismissButton = { QuietButton(onClick = { pendingImport = null }) { Text("Cancel") } }
        )
    }
}
