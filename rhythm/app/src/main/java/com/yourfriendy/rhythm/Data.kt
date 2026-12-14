package com.yourfriendy.rhythm

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

data class Task(val id: String, val title: String, val mins: Int = 0)
data class Routine(val id: String, val name: String, val emoji: String, val at: Boolean, val start: Int, val end: Int, val days: Set<Int>, val tasks: List<Task>, val ci: Int = 0, val all: Boolean = false)
data class Rule(val id: String, val title: String)
data class Note(val id: String, val at: Long, val text: String)
data class Log(val date: String, val rid: String, val done: Int, val total: Int)
data class Day(val d: LocalDate, val p: Float, val has: Boolean)
data class Slot(val id: String, val start: Long, val end: Long, val label: String, val kind: Int)
data class Goals(val cap: Int = 120, val beat: Boolean = true, val prod: Int = 240)
data class Live(val start: Long, val label: String, val kind: Int)

fun uid() = java.util.UUID.randomUUID().toString().take(8)
private fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }

object Store {
    var routines by mutableStateOf(listOf<Routine>()); private set
    var logs by mutableStateOf(listOf<Log>()); private set
    var rules by mutableStateOf(listOf<Rule>()); private set
    var checks by mutableStateOf(mapOf<String, Set<String>>()); private set
    var notes by mutableStateOf(listOf<Note>()); private set
    var slots by mutableStateOf(listOf<Slot>()); private set
    var goals by mutableStateOf(Goals()); private set
    var live by mutableStateOf<Live?>(null); private set
    private lateinit var f: File

    fun init(c: Context) { f = File(c.filesDir, "rhythm.json"); runCatching { load(f.readText()) } }

    private fun load(t: String) {
        val o = JSONObject(t)
        val r = o.getJSONArray("r").objs().map { x ->
            Routine(x.getString("id"), x.getString("name"), x.getString("emoji"), x.getBoolean("at"), x.getInt("start"), x.getInt("end"),
                x.getJSONArray("days").let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() },
                x.getJSONArray("tasks").objs().map { Task(it.getString("id"), it.getString("title"), it.getInt("mins")) },
                x.optInt("ci", 0), x.optBoolean("all", false))
        }
        val l = o.getJSONArray("l").objs().map { Log(it.getString("date"), it.getString("rid"), it.getInt("done"), it.getInt("total")) }
        val ru = o.optJSONArray("rules")?.objs()?.map { Rule(it.getString("id"), it.getString("title")) } ?: emptyList()
        val ck = o.optJSONArray("checks")?.objs()?.associate { c -> c.getString("date") to c.getJSONArray("ids").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } } ?: emptyMap()
        val nt = o.optJSONArray("notes")?.objs()?.map { Note(it.getString("id"), it.getLong("at"), it.getString("text")) } ?: emptyList()
        val sl = o.optJSONArray("slots")?.objs()?.map { Slot(it.getString("id"), it.getLong("s"), it.getLong("e"), it.getString("label"), it.getInt("k")) } ?: emptyList()
        val g = o.optJSONObject("goals")?.let { Goals(it.optInt("cap", 120), it.optBoolean("beat", true), it.optInt("prod", 240)) } ?: Goals()
        val lv = o.optJSONObject("live")?.let { Live(it.getLong("s"), it.getString("label"), it.getInt("k")) }
        routines = r; logs = l; rules = ru; checks = ck; notes = nt; slots = sl; goals = g; live = lv
    }

    private fun build(): String {
        val r = routines.map { x ->
            JSONObject().put("id", x.id).put("name", x.name).put("emoji", x.emoji).put("at", x.at).put("start", x.start).put("end", x.end).put("ci", x.ci).put("all", x.all)
                .put("days", JSONArray(x.days.toList()))
                .put("tasks", JSONArray(x.tasks.map { JSONObject().put("id", it.id).put("title", it.title).put("mins", it.mins) }))
        }
        val root = JSONObject()
            .put("r", JSONArray(r))
            .put("l", JSONArray(logs.map { JSONObject().put("date", it.date).put("rid", it.rid).put("done", it.done).put("total", it.total) }))
            .put("rules", JSONArray(rules.map { JSONObject().put("id", it.id).put("title", it.title) }))
            .put("checks", JSONArray(checks.map { (d, ids) -> JSONObject().put("date", d).put("ids", JSONArray(ids.toList())) }))
            .put("notes", JSONArray(notes.map { JSONObject().put("id", it.id).put("at", it.at).put("text", it.text) }))
            .put("slots", JSONArray(slots.map { JSONObject().put("id", it.id).put("s", it.start).put("e", it.end).put("label", it.label).put("k", it.kind) }))
            .put("goals", JSONObject().put("cap", goals.cap).put("beat", goals.beat).put("prod", goals.prod))
        live?.let { root.put("live", JSONObject().put("s", it.start).put("label", it.label).put("k", it.kind)) }
        return root.toString()
    }

    private fun persist() { runCatching { val tmp = File(f.path + ".tmp"); tmp.writeText(build()); tmp.renameTo(f) } }

    fun export(): String = build()
    fun restore(t: String): Boolean = runCatching { load(t); persist() }.isSuccess

    fun save(r: Routine) { routines = if (routines.any { it.id == r.id }) routines.map { if (it.id == r.id) r else it } else routines + r; persist() }
    fun delete(id: String) { routines = routines.filter { it.id != id }; persist() }
    fun addRule(t: String) { rules = rules + Rule(uid(), t.trim()); persist() }
    fun delRule(id: String) { rules = rules.filter { it.id != id }; checks = checks.mapValues { it.value - id }; persist() }
    fun tick(d: String, id: String) { val s = checks[d] ?: emptySet(); checks = checks + (d to (if (id in s) s - id else s + id)); persist() }
    fun addNote(t: String) { notes = listOf(Note(uid(), System.currentTimeMillis(), t.trim())) + notes; persist() }
    fun editNote(id: String, t: String) { notes = notes.map { if (it.id == id) it.copy(text = t.trim()) else it }; persist() }
    fun delNote(id: String) { notes = notes.filter { it.id != id }; persist() }
    fun addSlot(label: String, kind: Int, start: Long, end: Long) { if (end <= start) return; slots = slots + Slot(uid(), start, end, label.trim().ifBlank { "Untitled" }, kind); persist() }
    fun delSlot(id: String) { slots = slots.filter { it.id != id }; persist() }
    fun startLive(label: String, kind: Int) { live = Live(System.currentTimeMillis(), label.trim().ifBlank { "Untitled" }, kind); persist() }
    fun stopLive() { val l = live ?: return; live = null; addSlot(l.label, l.kind, l.start, System.currentTimeMillis()); persist() }
    fun cancelLive() { live = null; persist() }
    fun updateGoals(g: Goals) { goals = g; persist() }
    fun log(r: Routine, done: Int) {
        val d = LocalDate.now().toString()
        logs = logs.filterNot { it.date == d && it.rid == r.id } + Log(d, r.id, done, r.tasks.size); persist()
    }
}

fun days(n: Int): List<Day> = (n - 1 downTo 0).map { i ->
    val d = LocalDate.now().minusDays(i.toLong())
    val rs = Store.routines.filter { d.dayOfWeek.value % 7 in it.days }
    val tot = rs.sumOf { it.tasks.size }
    val dn = rs.sumOf { r -> Store.logs.firstOrNull { it.date == d.toString() && it.rid == r.id }?.done ?: 0 }
    Day(d, if (tot > 0) dn.toFloat() / tot else 0f, tot > 0)
}

fun streak(): Int {
    var n = 0
    for ((i, x) in days(60).filter { it.has }.reversed().withIndex()) { if (x.p >= .8f) n++ else if (i > 0) break }
    return n
}
