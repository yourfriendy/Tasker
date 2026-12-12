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
data class Routine(val id: String, val name: String, val emoji: String, val at: Boolean, val start: Int, val end: Int, val days: Set<Int>, val tasks: List<Task>, val ci: Int = 0)
data class Log(val date: String, val rid: String, val done: Int, val total: Int)
data class Day(val d: LocalDate, val p: Float, val has: Boolean)

fun uid() = java.util.UUID.randomUUID().toString().take(8)
private fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }

object Store {
    var routines by mutableStateOf(listOf<Routine>()); private set
    var logs by mutableStateOf(listOf<Log>()); private set
    private lateinit var f: File

    fun init(c: Context) {
        f = File(c.filesDir, "rhythm.json")
        runCatching {
            val o = JSONObject(f.readText())
            routines = o.getJSONArray("r").objs().map { r ->
                Routine(r.getString("id"), r.getString("name"), r.getString("emoji"), r.getBoolean("at"), r.getInt("start"), r.getInt("end"),
                    r.getJSONArray("days").let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() },
                    r.getJSONArray("tasks").objs().map { Task(it.getString("id"), it.getString("title"), it.getInt("mins")) }, r.optInt("ci", 0))
            }
            logs = o.getJSONArray("l").objs().map { Log(it.getString("date"), it.getString("rid"), it.getInt("done"), it.getInt("total")) }
        }
    }

    private fun persist() {
        val r = routines.map { x ->
            JSONObject().put("id", x.id).put("name", x.name).put("emoji", x.emoji).put("at", x.at).put("start", x.start).put("end", x.end).put("ci", x.ci)
                .put("days", JSONArray(x.days.toList()))
                .put("tasks", JSONArray(x.tasks.map { JSONObject().put("id", it.id).put("title", it.title).put("mins", it.mins) }))
        }
        val l = logs.map { JSONObject().put("date", it.date).put("rid", it.rid).put("done", it.done).put("total", it.total) }
        runCatching { f.writeText(JSONObject().put("r", JSONArray(r)).put("l", JSONArray(l)).toString()) }
    }

    fun save(r: Routine) { routines = if (routines.any { it.id == r.id }) routines.map { if (it.id == r.id) r else it } else routines + r; persist() }
    fun delete(id: String) { routines = routines.filter { it.id != id }; persist() }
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
