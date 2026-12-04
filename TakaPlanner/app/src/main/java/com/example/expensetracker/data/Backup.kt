package com.example.expensetracker.data

import com.example.expensetracker.planner.EntryType
import com.example.expensetracker.planner.Planner
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

data class BackupData(val limitMinor: Long, val entries: List<EntryEntity>, val vault: List<VaultEntity>)

/** JSON backups in the same format as the web planner, so files move both ways. */
object Backup {
    private fun taka(minor: Long): BigDecimal = BigDecimal.valueOf(minor, 2)

    private fun minor(o: JSONObject, key: String): Long =
        BigDecimal(o.get(key).toString()).movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()

    fun toJson(data: BackupData): String {
        val entries = JSONArray()
        data.entries.forEach { e ->
            entries.put(
                JSONObject()
                    .put("id", e.id)
                    .put("type", e.type.key)
                    .put("amt", taka(e.amountMinor))
                    .put("date", LocalDate.ofEpochDay(e.dateEpochDay).toString())
                    .put("note", e.note)
                    .put("created", e.createdAtMillis)
                    .put("vaultId", e.vaultId ?: JSONObject.NULL)
            )
        }
        val vault = JSONArray()
        data.vault.forEach { v ->
            vault.put(JSONObject().put("id", v.id).put("name", v.name).put("amt", taka(v.amountMinor)))
        }
        return JSONObject()
            .put("limit", taka(data.limitMinor))
            .put("entries", entries)
            .put("vault", vault)
            .toString()
    }

    /** Throws if the text is not a planner backup. */
    fun fromJson(text: String): BackupData {
        val root = JSONObject(text)
        val rawEntries = root.getJSONArray("entries")
        val rawVault = root.getJSONArray("vault")

        // Ids are renumbered: the web planner uses fractional ids.
        val vaultIds = HashMap<String, Long>()
        val vault = (0 until rawVault.length()).map { i ->
            val o = rawVault.getJSONObject(i)
            val id = i + 1L
            vaultIds[o.get("id").toString()] = id
            VaultEntity(id, o.getString("name"), minor(o, "amt"))
        }
        // Emptied items still need a stable id so their history can be undone. These start far below
        // zero so they never collide with an id the database hands out later.
        var nextId = -1000L
        val byName = HashMap<String, Long>()
        vault.forEach { byName.putIfAbsent(it.name, it.id) }

        val entries = (0 until rawEntries.length()).map { i ->
            val o = rawEntries.getJSONObject(i)
            val type = requireNotNull(EntryType.fromKey(o.getString("type"))) { "Unknown entry type" }
            val note = o.optString("note", "")
            val vaultId = if (!type.movesVault) null else {
                val saved = if (o.isNull("vaultId")) null else o.get("vaultId").toString()
                if (saved != null) vaultIds.getOrPut(saved) { nextId-- }
                else byName.getOrPut(note) { nextId-- }
            }
            EntryEntity(
                id = i + 1L,
                type = type,
                amountMinor = minor(o, "amt"),
                note = note,
                dateEpochDay = LocalDate.parse(o.getString("date")).toEpochDay(),
                createdAtMillis = o.optLong("created", i.toLong()),
                vaultId = vaultId
            )
        }
        val limit = if (root.has("limit")) minor(root, "limit") else 0L
        return BackupData(if (limit > 0) limit else Planner.DEFAULT_LIMIT_MINOR, entries, vault)
    }
}
