package com.yourfriendy.rhythm

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

val BG = Color(0xFF0A0A14)
val VIO = Color(0xFF8B7BFF)
val CYAN = Color(0xFF29D9FF)
fun hue(n: String) = Math.floorMod(n.fold(11) { a, c -> a + c.code * 37 }, 360).toFloat()
fun acc(n: String) = Color.hsv(hue(n), .55f, 1f)
fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
fun Routine.label() = if (at) "at ${fmt(start)}" else "${fmt(start)} – ${fmt(end)}"
fun Modifier.glass(r: Dp = 24.dp) = clip(RoundedCornerShape(r)).background(Color.White.copy(.07f)).border(1.dp, Color.White.copy(.1f), RoundedCornerShape(r))
val dim = Color.White.copy(.55f)

@Composable fun Ring(p: Float, sz: Dp, label: String? = null, c: Color = VIO) {
    val a by animateFloatAsState(p, tween(900), label = "ring")
    Box(Modifier.size(sz), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.minDimension * .09f; val tl = Offset(w / 2, w / 2); val sd = Size(size.width - w, size.height - w)
            drawArc(Color.White.copy(.1f), 0f, 360f, false, tl, sd, style = Stroke(w))
            drawArc(Brush.sweepGradient(listOf(c, CYAN, c)), -90f, 360f * a, false, tl, sd, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text(label ?: "${(p * 100).toInt()}%", fontSize = (sz.value / 5).sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

@Composable fun Go(t: String, m: Modifier = Modifier, on: Boolean = true, ghost: Boolean = false, f: () -> Unit) {
    val bg = if (ghost) Brush.linearGradient(listOf(Color.White.copy(.1f), Color.White.copy(.1f))) else Brush.linearGradient(listOf(VIO, CYAN))
    Box(m.clip(RoundedCornerShape(18.dp)).background(bg).alpha(if (on) 1f else .35f).clickable(enabled = on, onClick = f).padding(vertical = 17.dp), Alignment.Center) {
        Text(t, color = if (ghost) Color.White else BG, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable fun Fld(v: String, f: (String) -> Unit, hint: String, m: Modifier = Modifier, num: Boolean = false) = TextField(
    v, f, m, placeholder = { Text(hint) }, singleLine = true, shape = RoundedCornerShape(16.dp),
    keyboardOptions = KeyboardOptions(keyboardType = if (num) KeyboardType.Number else KeyboardType.Text),
    colors = TextFieldDefaults.colors(focusedContainerColor = Color.White.copy(.08f), unfocusedContainerColor = Color.White.copy(.08f),
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))

@Composable fun Chip(t: String, on: Boolean, m: Modifier = Modifier, f: () -> Unit) = Box(
    m.clip(RoundedCornerShape(14.dp)).background(if (on) VIO else Color.White.copy(.08f)).clickable(onClick = f).padding(vertical = 12.dp, horizontal = 14.dp), Alignment.Center
) { Text(t, color = if (on) BG else Color.White, fontWeight = FontWeight.SemiBold) }

@Composable fun App() {
    var tab by remember { mutableIntStateOf(0) }
    var run by remember { mutableStateOf<Routine?>(null) }
    var ed by remember { mutableStateOf<Routine?>(null) }
    var adding by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    Box(Modifier.fillMaxSize().background(BG)) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x556D4AFF), Color.Transparent), Offset(900f, 0f), 1300f)))
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x2229D9FF), Color.Transparent), Offset(0f, 1500f), 1100f)))
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Updater.info?.let { (v, _) ->
                Row(Modifier.padding(16.dp, 8.dp).fillMaxWidth().glass(16.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Update $v available", Modifier.weight(1f), fontSize = 14.sp)
                    Text(if (Updater.pct < 0) "Install" else "${Updater.pct}%", color = CYAN, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { Updater.install(ctx) })
                }
            }
            Box(Modifier.weight(1f)) { Crossfade(tab, label = "tab") { t -> if (t == 0) Today({ run = it }, { ed = it }) else Stats() } }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xE60A0A14)).navigationBarsPadding().padding(14.dp), Arrangement.SpaceAround, Alignment.CenterVertically) {
            Text("Today", Modifier.clickable { tab = 0 }.padding(12.dp), color = if (tab == 0) Color.White else dim, fontWeight = FontWeight.Bold)
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(VIO, CYAN))).clickable { adding = true }, Alignment.Center) { Text("+", fontSize = 32.sp, color = BG, fontWeight = FontWeight.Bold) }
            Text("Stats", Modifier.clickable { tab = 1 }.padding(12.dp), color = if (tab == 1) Color.White else dim, fontWeight = FontWeight.Bold)
        }
        AnimatedVisibility(run != null, enter = fadeIn(tween(350)) + scaleIn(tween(350), .92f), exit = fadeOut(tween(200))) { run?.let { Run(it) { run = null } } }
        if (adding || ed != null) key(ed?.id ?: "new") { Editor(ed) { adding = false; ed = null } }
    }
}

@Composable fun Today(run: (Routine) -> Unit, edit: (Routine) -> Unit) {
    val now = LocalTime.now().let { it.hour * 60 + it.minute }
    val dow = LocalDate.now().dayOfWeek.value % 7; val td = LocalDate.now().toString()
    val list = Store.routines.filter { dow in it.days }.sortedBy { it.start }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 140.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.padding(bottom = 8.dp)) {
                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d")), color = dim)
                Text("Today", fontSize = 42.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        if (list.isEmpty()) item { Column(Modifier.fillMaxWidth().glass().padding(36.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("✨", fontSize = 40.sp); Text("No routines today", fontWeight = FontWeight.Bold); Text("Tap + to create one", color = dim) } }
        items(list, key = { it.id }) { r ->
            val l = Store.logs.firstOrNull { it.date == td && it.rid == r.id }
            val live = l == null && (if (r.at) now >= r.start else now in r.start until r.end)
            val c = acc(r.name)
            Row(Modifier.fillMaxWidth().glass().then(if (live) Modifier.border(1.5.dp, c, RoundedCornerShape(24.dp)) else Modifier).clickable { run(r) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(c.copy(.6f), Color.hsv((hue(r.name) + 50) % 360, .6f, .9f).copy(.35f)))), Alignment.Center) { Text(r.emoji, fontSize = 26.sp) }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(r.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                    Text("${r.label()} · ${r.tasks.size} tasks", color = dim, fontSize = 13.sp)
                }
                Text(if (l != null) "✓ ${l.done}/${l.total}" else if (live) "Now" else "Start", color = c, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("⋯", Modifier.clickable { edit(r) }.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), fontSize = 22.sp, color = dim)
            }
        }
    }
}

@Composable fun Run(r: Routine, close: () -> Unit) {
    var i by remember { mutableIntStateOf(0) }
    val res = remember { mutableStateListOf<Boolean>() }
    val n = r.tasks.size; val fin = i >= n; val h = hue(r.name); val c = acc(r.name)
    val hap = LocalHapticFeedback.current
    LaunchedEffect(fin) { if (fin) Store.log(r, res.count { it }) }
    BackHandler { close() }
    fun go(ok: Boolean) { hap.performHapticFeedback(HapticFeedbackType.LongPress); res.add(ok); i++ }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.hsv(h, .65f, .38f), BG))).systemBarsPadding().padding(24.dp)) {
        Row(Modifier.fillMaxWidth().padding(end = 44.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(n) { k -> Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(when { k < i -> if (res[k]) c else Color.White.copy(.4f); k == i -> Color.White; else -> Color.White.copy(.15f) })) }
        }
        Text("✕", Modifier.align(Alignment.TopEnd).clickable { close() }, fontSize = 22.sp, color = dim)
        if (fin) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Ring(res.count { it }.toFloat() / n, 170.dp, c = c)
            Text(if (res.all { it }) "All done 🎉" else "Routine complete", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("${res.count { it }} of $n tasks · ${r.name}", color = dim)
            Go("Close", Modifier.padding(top = 16.dp).fillMaxWidth()) { close() }
        } else {
            AnimatedContent(i, Modifier.align(Alignment.Center), transitionSpec = { (slideInHorizontally(tween(400)) { it / 3 } + fadeIn(tween(400))) togetherWith (slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(200))) }, label = "task") { k ->
                val t = r.tasks[k.coerceIn(0, n - 1)]
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("${r.emoji} ${r.name} · ${k + 1}/$n", color = dim)
                    Text(t.title, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = Color.White)
                    if (t.mins > 0) {
                        var left by remember { mutableIntStateOf(t.mins * 60) }
                        LaunchedEffect(Unit) { while (left > 0) { delay(1000); left-- } }
                        Ring(left.toFloat() / (t.mins * 60), 150.dp, "%d:%02d".format(left / 60, left % 60), c)
                    }
                }
            }
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (i > 0) Go("‹", Modifier.width(64.dp), ghost = true) { i--; res.removeAt(res.lastIndex) }
                Go("Skip", Modifier.weight(1f), ghost = true) { go(false) }
                Go(if (i == n - 1) "Finish" else "Done", Modifier.weight(1.6f)) { go(true) }
            }
        }
    }
}

@Composable fun Editor(r0: Routine?, close: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(r0?.name ?: "") }
    var emo by remember { mutableStateOf(r0?.emoji ?: "✨") }
    var at by remember { mutableStateOf(r0?.at ?: false) }
    var st by remember { mutableIntStateOf(r0?.start ?: 420) }
    var en by remember { mutableIntStateOf(r0?.end ?: 480) }
    var dys by remember { mutableStateOf(r0?.days ?: (0..6).toSet()) }
    val tasks = remember { mutableStateListOf<Task>().apply { addAll(r0?.tasks ?: listOf(Task(uid(), ""))) } }
    val pick: (Int, (Int) -> Unit) -> Unit = { v, f -> TimePickerDialog(ctx, { _, h, m -> f(h * 60 + m) }, v / 60, v % 60, true).show() }
    val ok = name.isNotBlank() && dys.isNotEmpty() && tasks.any { it.title.isNotBlank() }
    BackHandler { close() }
    Column(Modifier.fillMaxSize().background(BG).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(if (r0 == null) "New routine" else "Edit routine", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Fld(emo, { emo = it.take(2) }, "✨", Modifier.width(76.dp)); Fld(name, { name = it }, "Routine name", Modifier.weight(1f)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("From – To", !at, Modifier.weight(1f)) { at = false }; Chip("At time", at, Modifier.weight(1f)) { at = true } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(fmt(st), false, Modifier.weight(1f)) { pick(st) { st = it } }
            if (!at) Chip(fmt(en), false, Modifier.weight(1f)) { pick(en) { en = it } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { "SMTWTFS".forEachIndexed { d, ch -> Chip("$ch", d in dys, Modifier.weight(1f)) { dys = if (d in dys) dys - d else dys + d } } }
        Text("Tasks · optional minutes start a timer", color = dim)
        tasks.forEachIndexed { k, t ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Fld(t.title, { tasks[k] = t.copy(title = it) }, "Task", Modifier.weight(1f))
                Fld(if (t.mins > 0) "${t.mins}" else "", { tasks[k] = t.copy(mins = it.filter(Char::isDigit).take(3).toIntOrNull() ?: 0) }, "min", Modifier.width(76.dp), true)
                Text("✕", Modifier.clickable { tasks.removeAt(k) }.padding(6.dp), color = dim)
            }
        }
        Go("+ Add task", Modifier.fillMaxWidth(), ghost = true) { tasks.add(Task(uid(), "")) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Go("Cancel", Modifier.weight(1f), ghost = true) { close() }
            if (r0 != null) Go("Delete", Modifier.weight(1f), ghost = true) { Store.delete(r0.id); close() }
            Go("Save", Modifier.weight(1.4f), ok) {
                Store.save(Routine(r0?.id ?: uid(), name.trim(), emo.ifBlank { "✨" }, at, st, if (at) st else en, dys, tasks.filter { it.title.isNotBlank() }.map { it.copy(title = it.title.trim()) })); close()
            }
        }
    }
}

@Composable fun Stats() {
    val w = days(7); val act = w.filter { it.has }
    val avg = if (act.isEmpty()) 0f else act.map { it.p }.average().toFloat()
    val since = LocalDate.now().minusDays(29).toString()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 140.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Analytics", fontSize = 42.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
        item {
            Row(Modifier.fillMaxWidth().glass().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                Ring(avg, 120.dp)
                Column { Text("${streak()}🔥", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Color.White); Text("day streak (≥80%)", color = dim); Text("7-day adherence", color = dim) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().height(180.dp).glass().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                w.forEach { d ->
                    val h by animateFloatAsState(maxOf(.04f, d.p), tween(800), label = "bar")
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(h).clip(RoundedCornerShape(10.dp)).background(Brush.verticalGradient(listOf(CYAN, VIO))).alpha(if (d.has) 1f else .2f))
                        }
                        Text("SMTWTFS"[d.d.dayOfWeek.value % 7].toString(), color = dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().glass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Last 28 days", color = dim)
                days(28).chunked(7).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { d -> Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(if (d.has) VIO.copy(.12f + .88f * d.p) else Color.White.copy(.04f))) }
                    }
                }
            }
        }
        item { Text("By routine · 30 days", color = dim) }
        items(Store.routines, key = { it.id }) { r ->
            val l = Store.logs.filter { it.rid == r.id && it.date >= since }
            val t = l.sumOf { it.total }; val p = if (t > 0) l.sumOf { it.done }.toFloat() / t else 0f
            val a by animateFloatAsState(p, tween(800), label = "rb")
            Column(Modifier.fillMaxWidth().glass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row { Text("${r.emoji} ${r.name}", Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.SemiBold); Text("${(p * 100).toInt()}%", color = acc(r.name), fontWeight = FontWeight.Bold) }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(.1f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(a).clip(CircleShape).background(acc(r.name))) }
                Text("${l.size} runs", color = dim, fontSize = 12.sp)
            }
        }
    }
}
