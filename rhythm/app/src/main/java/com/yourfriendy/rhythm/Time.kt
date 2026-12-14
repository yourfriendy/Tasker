package com.yourfriendy.rhythm

import android.app.TimePickerDialog
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

val KC = listOf(PALS[2].bg, PALS[3].bg, PALS[4].bg)
val KN = listOf("Productive", "Needed", "Wasted")
private val RED2 = Color(0xFFFF5C73)

fun Slot.mins() = ((end - start) / 60000).toInt()
fun Slot.date(): LocalDate = Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).toLocalDate()
fun dayMins(d: LocalDate, k: Int) = Store.slots.filter { it.date() == d && it.kind == k }.sumOf { it.mins() }
fun hasData(d: LocalDate) = Store.slots.any { it.date() == d }
fun hm(m: Int): String = if (m >= 60) (if (m % 60 == 0) "${m / 60}h" else "${m / 60}h ${m % 60}m") else "${m}m"
fun clock(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

@Composable fun Step(t: String, f: () -> Unit) =
    Box(Modifier.size(40.dp).clip(CircleShape).background(T.bg).clickable(onClick = f), Alignment.Center) { Text(t, fontSize = 20.sp, fontWeight = FontWeight.Bold) }

@Composable fun TimeScreen() {
    val ctx = LocalContext.current
    var off by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("") }
    var kind by remember { mutableIntStateOf(0) }
    var dur by remember { mutableStateOf("") }
    var form by remember { mutableStateOf(false) }
    var tune by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
    var endAt by remember(off) { mutableIntStateOf(if (off == 0) nowMin else 1200) }
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick = System.currentTimeMillis() } }
    val date = LocalDate.now().minusDays(off.toLong())
    val prod = dayMins(date, 0); val need = dayMins(date, 1); val waste = dayMins(date, 2)
    val logged = prod + need + waste
    val unlogged = maxOf(0, (if (off == 0) nowMin else 1440) - logged)
    val yd = date.minusDays(1)
    val yProd = dayMins(yd, 0); val yNeed = dayMins(yd, 1); val yWaste = dayMins(yd, 2)
    val g = Store.goals
    val limit = (if (g.beat && hasData(yd)) minOf(g.cap, yWaste) else g.cap).coerceAtLeast(15)
    val slots = Store.slots.filter { it.date() == date }.sortedBy { it.start }
    val labels = Store.slots.groupingBy { it.label }.eachCount().entries.sortedByDescending { it.value }.take(6).map { it.key }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 150.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column {
                Text(if (off == 0) "Where your day goes" else date.format(DateTimeFormatter.ofPattern("EEEE d MMMM")), color = mute)
                Text("Time", fontSize = 46.sp, fontWeight = XB, letterSpacing = (-1.5).sp)
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text("‹ Earlier", Modifier.clickable { off++ }.padding(vertical = 4.dp), color = T.accent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    if (off > 0) Text("Later ›", Modifier.clickable { off-- }.padding(vertical = 4.dp), color = T.accent, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).surfBg().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.Bottom) { Text(hm(logged), fontFamily = SERIF, fontSize = 52.sp, lineHeight = 52.sp); Text("  logged", color = mute, modifier = Modifier.padding(bottom = 8.dp)) }
                Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(T.bg)) {
                    listOf(prod to KC[0], need to KC[1], waste to KC[2]).forEach { (m, c) -> if (m > 0) Box(Modifier.weight(m.toFloat()).fillMaxHeight().background(c)) }
                    if (unlogged > 0) Box(Modifier.weight(unlogged.toFloat()).fillMaxHeight())
                }
                Row {
                    listOf(prod, need, waste).forEachIndexed { k, m ->
                        Column(Modifier.weight(1f)) { Text(hm(m), fontFamily = SERIF, fontSize = 26.sp); Text(KN[k], color = KC[k], fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Text("${hm(unlogged)} " + if (off == 0) "not logged yet today" else "not logged", color = mute, fontSize = 13.sp)
            }
        }
        item {
            val lv = Store.live
            if (lv != null) {
                val sec = (maxOf(0L, tick - lv.start) / 1000).toInt()
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp, 30.dp, 30.dp, 8.dp)).background(KC[lv.kind]).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tracking: ${KN[lv.kind]}", color = INK.copy(.7f))
                    Text(lv.label, color = INK, fontSize = 26.sp, fontWeight = XB)
                    Text("%d:%02d:%02d".format(sec / 3600, sec % 3600 / 60, sec % 60), fontFamily = SERIF, fontSize = 64.sp, color = INK)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Btn("Discard", Modifier.weight(1f), INK.copy(.12f), INK) { Store.cancelLive() }
                        Btn("Stop and save", Modifier.weight(1.6f), INK, Color.White) { Store.stopLive() }
                    }
                }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn(if (form) "Close" else "Log time", Modifier.fillMaxWidth(), if (form) T.surf else Color.Unspecified, if (form) T.text else Color.Unspecified) { form = !form }
                if (form) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp, 30.dp, 30.dp, 8.dp)).surfBg().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Log time", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Fld(label, { label = it }, "What did you do?", Modifier.fillMaxWidth(), card = true)
                    if (labels.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        labels.forEach { l -> Box(Modifier.clip(RoundedCornerShape(50)).background(T.bg).clickable { label = l; kind = Store.slots.last { it.label == l }.kind }.padding(14.dp, 8.dp)) { Text(l, fontSize = 13.sp) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KN.forEachIndexed { k, n -> Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (kind == k) KC[k] else T.bg).clickable { kind = k }.padding(vertical = 12.dp), Alignment.Center) { Text(n, color = if (kind == k) INK else T.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Fld(dur, { dur = it.filter(Char::isDigit).take(3) }, "min", Modifier.width(84.dp), true, card = true)
                        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(T.bg).clickable { TimePickerDialog(ctx, { _, h, m -> endAt = h * 60 + m }, endAt / 60, endAt % 60, true).show() }.padding(horizontal = 14.dp, vertical = 17.dp)) { Text("ended ${fmt(endAt)}", fontSize = 14.sp) }
                        Btn("Add", Modifier.weight(1f), on = label.isNotBlank() && (dur.toIntOrNull() ?: 0) > 0) {
                            val m = dur.toInt()
                            val endMs = date.atStartOfDay(ZoneId.systemDefault()).plusMinutes(endAt.toLong()).toInstant().toEpochMilli()
                            Store.addSlot(label, kind, endMs - m * 60000L, endMs); label = ""; dur = ""; form = false
                        }
                    }
                    Btn("Start timer instead", Modifier.fillMaxWidth(), T.bg, T.text, on = label.isNotBlank() && off == 0) { Store.startLive(label, kind); label = ""; form = false }
                }
              }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).surfBg().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Waste limit", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(if (g.beat && hasData(yd)) "Lower of your cap and yesterday's waste" else "Your daily cap", color = mute, fontSize = 13.sp)
                    }
                    Text(hm(limit), fontFamily = SERIF, fontSize = 30.sp)
                }
                val fr = (waste.toFloat() / limit).coerceIn(0f, 1f)
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(T.bg)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(maxOf(fr, .02f)).background(if (waste > limit) KC[2] else if (waste * 10 > limit * 7) PALS[5].bg else KC[0]))
                }
                Text(if (waste > limit) "Over by ${hm(waste - limit)}" else "${hm(limit - waste)} left before the limit", color = if (waste > limit) RED2 else mute)
                Row { Text("Productive goal", Modifier.weight(1f), fontWeight = FontWeight.Bold); Text("${hm(prod)} of ${hm(g.prod)}", color = mute) }
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(T.bg)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(maxOf((prod.toFloat() / maxOf(1, g.prod)).coerceIn(0f, 1f), .02f)).background(KC[0]))
                }
                Text(if (tune) "Hide goal settings" else "Adjust goals", Modifier.clickable { tune = !tune }.padding(vertical = 4.dp), color = T.accent, fontWeight = FontWeight.Bold)
                if (tune) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily cap", Modifier.weight(1f), color = mute)
                    Step("−") { Store.updateGoals(g.copy(cap = maxOf(15, g.cap - 15))) }
                    Text(hm(g.cap), Modifier.width(64.dp), textAlign = TextAlign.Center, fontFamily = SERIF, fontSize = 18.sp)
                    Step("+") { Store.updateGoals(g.copy(cap = g.cap + 15)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Productive goal", Modifier.weight(1f), color = mute)
                    Step("−") { Store.updateGoals(g.copy(prod = maxOf(30, g.prod - 30))) }
                    Text(hm(g.prod), Modifier.width(64.dp), textAlign = TextAlign.Center, fontFamily = SERIF, fontSize = 18.sp)
                    Step("+") { Store.updateGoals(g.copy(prod = g.prod + 30)) }
                }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (g.beat) KC[0] else T.bg).clickable { Store.updateGoals(g.copy(beat = !g.beat)) }.padding(vertical = 13.dp), Alignment.Center) {
                    Text("Beat yesterday: " + if (g.beat) "on" else "off", color = if (g.beat) INK else T.text, fontWeight = FontWeight.SemiBold)
                }
                }
                val under3 = g.cap > 15 && (1..3).all { val d = date.minusDays(it.toLong()); hasData(d) && dayMins(d, 2) <= g.cap }
                if (under3 && off == 0) Btn("3 days under your cap. Tighten to ${hm(maxOf(15, g.cap - 15))}", Modifier.fillMaxWidth(), KC[0], INK) { Store.updateGoals(g.copy(cap = maxOf(15, g.cap - 15))) }
            }
        }
        item {
            if (hasData(date) || hasData(yd)) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).surfBg().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (off == 0) "Today vs yesterday" else "This day vs the day before", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                listOf(Triple(0, prod, yProd), Triple(1, need, yNeed), Triple(2, waste, yWaste)).forEach { (k, a, b) ->
                    val d = a - b; val good = if (k == 2) d <= 0 else d >= 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(KC[k]))
                        Text(KN[k], Modifier.weight(1f).padding(start = 10.dp))
                        Text(hm(a), fontFamily = SERIF, fontSize = 20.sp)
                        Text((if (d > 0) "+" else if (d < 0) "−" else "") + hm(abs(d)), Modifier.width(84.dp), textAlign = TextAlign.End, color = if (d == 0) mute else if (good) KC[0] else RED2, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            val ds = (6 downTo 0).map { date.minusDays(it.toLong()) }
            val ws = ds.map { dayMins(it, 2) }
            val mx = maxOf(1, ws.max())
            val best = ds.indices.filter { hasData(ds[it]) }.map { ws[it] }.minOrNull()
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).surfBg().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Wasted time, 7 days", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ds.forEachIndexed { i, d ->
                        Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.BottomCenter) {
                                Box(Modifier.fillMaxWidth().fillMaxHeight(maxOf(.04f, ws[i].toFloat() / mx)).clip(RoundedCornerShape(8.dp)).background(if (i == 6) KC[2] else T.text.copy(.25f)))
                            }
                            Text("SMTWTFS"[d.dayOfWeek.value % 7].toString(), color = mute, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                if (best != null) Text("Lowest day this week: ${hm(best)}", color = mute, fontSize = 13.sp)
            }
        }
        if (slots.isEmpty()) item { Text("Nothing logged for this day. Start a timer or add time above.", color = mute) }
        items(slots, key = { it.id }) { s ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).surfBg().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(6.dp).height(38.dp).clip(CircleShape).background(KC[s.kind]))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(s.label, fontWeight = FontWeight.SemiBold)
                    Text("${clock(s.start)} - ${clock(s.end)}", fontFamily = SERIF, color = mute, fontSize = 14.sp)
                }
                Text(hm(s.mins()), fontFamily = SERIF, fontSize = 20.sp)
                Text(if (confirm == s.id) "Delete?" else "✕", Modifier.clickable { if (confirm == s.id) { Store.delSlot(s.id); confirm = null } else confirm = s.id }.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), color = RED2, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable fun BackupCard() {
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val t = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            if (t.isNullOrBlank()) msg = "Could not read that file." else pending = t
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).surfBg().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Backup", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("Save a copy of your routines, journal and time log. Restore it after a reinstall.", color = mute, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Btn("Back up", Modifier.weight(1f)) {
                runCatching {
                    val f = File(File(ctx.cacheDir, "backup").apply { mkdirs() }, "rhythm-backup-${LocalDate.now()}.json").apply { writeText(Store.export()) }
                    val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Save backup"))
                }.onFailure { msg = "Backup failed: ${it.message}" }
            }
            Btn("Restore", Modifier.weight(1f), T.bg, T.text) { pick.launch(arrayOf("*/*")) }
        }
        Text("Signing key of this install: ${Updater.keyId(ctx)}", color = mute, fontSize = 12.sp)
        if (pending != null) {
            Text("Replace everything in the app with this backup?", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("Cancel", Modifier.weight(1f), T.bg, T.text) { pending = null }
                Btn("Replace", Modifier.weight(1f), RED2, INK) { msg = if (Store.restore(pending ?: "")) "Restored." else "That file is not a Rhythm backup."; pending = null }
            }
        }
        if (msg.isNotEmpty()) Text(msg, color = mute, fontSize = 13.sp)
    }
}
