package com.example.expensetracker.planner

import kotlin.math.max
import kotlin.math.roundToLong

/** Entry kinds. [key] is the name used in JSON backups (same as the web planner). */
enum class EntryType(val key: String, val label: String) {
    SPEND("spend", "Spent"),
    EXTRA("extra", "Extra income"),
    PARENT("parent", "From parents"),
    ADJUST("adjust", "Adjustment"),
    TOVAULT("tovault", "To vault (from main)"),
    SAVEVAULT("savevault", "Savings to vault"),
    FROMVAULT("fromvault", "Released from vault");

    val movesVault: Boolean get() = this == TOVAULT || this == SAVEVAULT || this == FROMVAULT

    companion object {
        fun fromKey(key: String): EntryType? = entries.firstOrNull { it.key == key }
    }
}

/** [amountMinor] is in poisha and positive, except for ADJUST, which carries its own sign. */
interface LedgerItem {
    val type: EntryType
    val amountMinor: Long
    val dateEpochDay: Long
}

/** Effect on the main balance. */
val LedgerItem.signedMinor: Long
    get() = when (type) {
        EntryType.SPEND, EntryType.TOVAULT, EntryType.SAVEVAULT -> -amountMinor
        else -> amountMinor
    }

/** Money that changes the number of planned days. Spending, extra income and savings never do. */
val LedgerItem.dayMoneyMinor: Long
    get() = when (type) {
        EntryType.PARENT, EntryType.ADJUST, EntryType.FROMVAULT -> amountMinor
        EntryType.TOVAULT -> -amountMinor
        else -> 0L
    }

fun LedgerItem.dayEffect(limitMinor: Long): Double = dayMoneyMinor.toDouble() / limitMinor

fun spentMinor(items: List<LedgerItem>): Long =
    items.filter { it.type == EntryType.SPEND }.sumOf { it.amountMinor }

/** Everything that went out: normal spending plus deductions (negative adjustments such as rent). */
fun totalSpendingMinor(items: List<LedgerItem>): Long = items.sumOf {
    when {
        it.type == EntryType.SPEND -> it.amountMinor
        it.type == EntryType.ADJUST && it.amountMinor < 0 -> -it.amountMinor
        else -> 0L
    }
}

data class Plan(
    val balance: Long = 0,
    val totalDays: Double = 0.0,
    val elapsedDays: Long = 0,
    /** Days left, counting today. */
    val daysLeft: Double = 0.0,
    val spentToday: Long = 0,
    val startOfDay: Long = 0,
    val todayLimit: Long = 0,
    val remainingToday: Long = 0,
    /** Per day from tomorrow, assuming the rest of today's limit gets spent. */
    val fromTomorrow: Long? = null,
    /** Balance above the base-limit pace. */
    val surplus: Long = 0,
    val daysUsedUp: Boolean = false
)

object Planner {
    const val DEFAULT_LIMIT_MINOR = 200_00L

    fun calculate(items: List<LedgerItem>, limitMinor: Long, today: Long): Plan {
        val balance = items.sumOf { it.signedMinor }
        val dayMoney = items.sumOf { it.dayMoneyMinor }
        val first = items.minOfOrNull { it.dateEpochDay } ?: today
        val elapsed = max(today - first, 0L)
        val totalDays = dayMoney.toDouble() / limitMinor
        val left = totalDays - elapsed
        val todays = items.filter { it.dateEpochDay == today }
        val spent = spentMinor(todays)
        val saved = todays.filter { it.type == EntryType.SAVEVAULT }.sumOf { it.amountMinor }
        val start = balance + spent + saved
        val exactLimit = start / max(left, 1.0)
        val todayLimit = exactLimit.roundToLong()
        val remaining = todayLimit - spent
        val next = if (left > 1) ((balance - max(exactLimit - spent, 0.0)) / (left - 1)).roundToLong() else null
        val surplus = max(0L, balance - max(dayMoney - elapsed * limitMinor, 0L))
        return Plan(
            balance, totalDays, elapsed, left, spent, start, todayLimit, remaining, next, surplus,
            daysUsedUp = left <= 0 && items.isNotEmpty()
        )
    }

    /**
     * New vault item amount after an entry is removed ([removing] = true) or put back.
     * Returns null when the vault no longer holds enough money for that.
     */
    fun vaultAfter(type: EntryType, amountMinor: Long, current: Long, removing: Boolean): Long? {
        val added = when (type) {
            EntryType.TOVAULT, EntryType.SAVEVAULT -> amountMinor
            EntryType.FROMVAULT -> -amountMinor
            else -> 0L
        }
        val result = current + if (removing) -added else added
        return result.takeIf { it >= 0 }
    }
}
