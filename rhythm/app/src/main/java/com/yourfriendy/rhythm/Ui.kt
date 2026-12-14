package com.yourfriendy.rhythm

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

val INK = Color(0xFF14151F)
val CHALK = Color(0xFFF1F2F7)
object T {
    var dark by mutableStateOf(true)
    val bg: Color get() = if (dark) Color(0xFF0B0C12) else CHALK
    val surf: Color get() = if (dark) Color(0xFF171925) else Color.White
    val text: Color get() = if (dark) Color(0xFFF2F3F8) else INK
    val onInv: Color get() = if (dark) Color(0xFF0B0C12) else Color.White
    val nav: Color get() = if (dark) Color(0xFF232637) else INK
    val hero: Color get() = if (dark) Color(0xFF3B4BFF) else INK
    val accent: Color get() = if (dark) Color(0xFF8C97FF) else Color(0xFF3B4BFF)
    val mute: Color get() = text.copy(.55f)
    val surfHi: Color get() = if (dark) Color(0xFF1F2335) else Color.White
    val sel: Color get() = if (dark) Color(0xFF8C97FF) else INK
    val onSel: Color get() = if (dark) INK else Color.White
    val onPrimary: Color get() = if (dark) INK else Color.White
    val primary: Brush get() = if (dark) Brush.linearGradient(listOf(Color(0xFF7C8BFF), Color(0xFFB9A7FF))) else SolidColor(INK)
    val heroBrush: Brush get() = if (dark) Brush.linearGradient(listOf(Color(0xFF3B4BFF), Color(0xFF8A5CFF))) else SolidColor(INK)
    fun init(c: Context) { dark = c.getSharedPreferences("rhythm", 0).getBoolean("dark", true) }
    fun toggle(c: Context) { dark = !dark; c.getSharedPreferences("rhythm", 0).edit().putBoolean("dark", dark).apply() }
}
val mute: Color get() = T.mute
val SERIF = FontFamily.Serif
class Pal(val bg: Color, val fg: Color)
val PALS = listOf(Pal(Color(0xFF3B4BFF), Color.White), Pal(Color(0xFFFF7A2F), INK), Pal(Color(0xFF3DDC97), INK),
    Pal(Color(0xFFB9A7FF), INK), Pal(Color(0xFFFF5C8A), INK), Pal(Color(0xFFF4E04D), INK))
val Routine.pal: Pal get() = PALS[ci.coerceIn(0, 5)]
fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
fun Routine.label() = if (all) "Anytime" else if (at) "at ${fmt(start)}" else "${fmt(start)} – ${fmt(end)}"
val XB = FontWeight.ExtraBold

fun Modifier.surfBg(): Modifier = this.background(Brush.verticalGradient(listOf(T.surfHi, T.surf)))

@Composable fun Btn(t: String, m: Modifier = Modifier, bg: Color = Color.Unspecified, fg: Color = Color.Unspecified, on: Boolean = true, f: () -> Unit) {
    val prim = bg == Color.Unspecified
    val brush: Brush = if (!on) SolidColor(T.text.copy(.08f)) else if (prim) T.primary else SolidColor(bg)
    val c = if (!on) T.text.copy(.35f) else if (fg != Color.Unspecified) fg else if (prim) T.onPrimary else T.text
    Box(m.height(58.dp).clip(RoundedCornerShape(50)).background(brush).clickable(enabled = on, onClick = f), Alignment.Center) {
        Text(t, color = c, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

@Composable fun Seg(items: List<String>, sel: Int, on: (Int) -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).surfBg().padding(4.dp)) {
    items.forEachIndexed { k, n ->
        Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (k == sel) T.sel else Color.Transparent).clickable { on(k) }.padding(vertical = 11.dp), Alignment.Center) {
            Text(n, color = if (k == sel) T.onSel else mute, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable fun EmptyArt() = Column(Modifier.padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Box(Modifier.width(210.dp).height(34.dp).clip(RoundedCornerShape(17.dp, 17.dp, 17.dp, 5.dp)).background(PALS[0].bg))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(120.dp).height(34.dp).clip(RoundedCornerShape(17.dp, 17.dp, 17.dp, 5.dp)).background(PALS[1].bg))
        Box(Modifier.size(34.dp).clip(CircleShape).background(PALS[5].bg))
    }
    Box(Modifier.padding(start = 56.dp).width(140.dp).height(34.dp).clip(RoundedCornerShape(17.dp, 17.dp, 17.dp, 5.dp)).background(PALS[2].bg))
}

fun greet(): String = LocalTime.now().hour.let { if (it < 5) "Late night" else if (it < 12) "Good morning" else if (it < 18) "Good afternoon" else "Good evening" }

@Composable fun Chip(t: String, on: Boolean, m: Modifier = Modifier, f: () -> Unit) =
    Box(m.clip(RoundedCornerShape(16.dp)).background(if (on) T.sel else T.surf).clickable(onClick = f).padding(vertical = 14.dp), Alignment.Center) {
        Text(t, color = if (on) T.onSel else T.text, fontWeight = FontWeight.SemiBold)
    }

@Composable fun Fld(v: String, f: (String) -> Unit, hint: String, m: Modifier = Modifier, num: Boolean = false, multi: Boolean = false, card: Boolean = false) = TextField(
    v, f, m, placeholder = { Text(hint) }, singleLine = !multi, minLines = if (multi) 4 else 1, shape = RoundedCornerShape(18.dp),
    keyboardOptions = KeyboardOptions(keyboardType = if (num) KeyboardType.Number else KeyboardType.Text),
    colors = TextFieldDefaults.colors(focusedContainerColor = if (card) T.bg else T.surf, unfocusedContainerColor = if (card) T.bg else T.surf, focusedTextColor = T.text, focusedPlaceholderColor = T.mute, unfocusedPlaceholderColor = T.mute,
        unfocusedTextColor = T.text, cursorColor = T.text, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))

@Composable fun TabBtn(t: String, on: Boolean, f: () -> Unit) =
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (on) (if (T.dark) Color(0xFF8C97FF) else Color(0xFFF2F3F8)) else Color.Transparent).clickable(onClick = f).padding(horizontal = 11.dp, vertical = 13.dp)) {
        Text(t, color = if (on) INK else Color.White.copy(.7f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }

@Composable fun App() {
    val v = LocalView.current
    SideEffect { (v.context as? Activity)?.window?.let { w -> WindowCompat.getInsetsController(w, v).apply { isAppearanceLightStatusBars = !T.dark; isAppearanceLightNavigationBars = !T.dark } } }
    CompositionLocalProvider(LocalContentColor provides T.text) { AppBody() }
}

@Composable fun AppBody() {
    var tab by remember { mutableIntStateOf(0) }
    var run by remember { mutableStateOf<Routine?>(null) }
    var ed by remember { mutableStateOf<Routine?>(null) }
    var adding by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    Box(Modifier.fillMaxSize().background(T.bg)) {
        if (T.dark) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x336D4AFF), Color.Transparent), Offset(120f, 80f), 900f)))
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x1F29D9FF), Color.Transparent), Offset(1000f, 2000f), 1000f)))
        }
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Updater.info?.let { u ->
                Column(Modifier.padding(16.dp, 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(T.nav).clickable { Updater.act(ctx) }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Version ${u.tag} " + if (Updater.ready) "is ready to install" else "is available", Modifier.weight(1f), color = Color.White)
                        Text(if (Updater.pct >= 0) "${Updater.pct}%" else if (Updater.busy) "Installing..." else if (Updater.ready) "Install" else "Download", color = PALS[2].bg, fontWeight = FontWeight.Bold)
                    }
                    if (Updater.note.isNotEmpty()) Text(Updater.note, color = Color.White.copy(.7f), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    if (Updater.ready || Updater.note.isNotEmpty()) Text("Open in browser instead", Modifier.clickable { Updater.manual(ctx) }.padding(top = 10.dp), color = PALS[2].bg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(Modifier.weight(1f)) { Crossfade(tab, label = "tab") { t -> when (t) { 0 -> Today({ run = it }, { ed = it }) { adding = true }; 1 -> Journal(); 2 -> TimeScreen(); else -> Stats() } } }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(T.nav).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("Today", "Journal", "Time", "Stats").forEachIndexed { k, n -> TabBtn(n, tab == k) { tab = k } }
            }
            Box(Modifier.size(58.dp).clip(CircleShape).background(T.primary).clickable { adding = true }, Alignment.Center) { Text("+", fontSize = 32.sp, color = T.onPrimary, fontWeight = FontWeight.Bold) }
        }
        AnimatedVisibility(run != null, enter = fadeIn(tween(250)) + slideInVertically(tween(350)) { it / 6 }, exit = fadeOut(tween(150))) { run?.let { Run(it) { run = null } } }
        if (adding || ed != null) key(ed?.id ?: "new") { Editor(ed) { adding = false; ed = null } }
    }
}

@Composable fun NowLine(now: Int) = Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(fmt(now), Modifier.width(60.dp), fontFamily = SERIF, fontSize = 14.sp, color = T.text)
    Box(Modifier.size(10.dp).clip(CircleShape).background(T.text))
    Box(Modifier.weight(1f).height(2.dp).background(T.text))
}

val DN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
val CATS = listOf("Today", "Timed", "At time", "All day")
fun Routine.dayText() = if (days.size == 7) "Every day" else days.sorted().joinToString(" ") { DN[it] }

@Composable fun Today(run: (Routine) -> Unit, edit: (Routine) -> Unit, add: () -> Unit) {
    val ctx = LocalContext.current
    var cat by remember { mutableIntStateOf(0) }
    val now = LocalTime.now().let { it.hour * 60 + it.minute }
    val dow = LocalDate.now().dayOfWeek.value % 7; val td = LocalDate.now().toString()
    val today = Store.routines.filter { dow in it.days }
    val list = when (cat) {
        0 -> today
        1 -> Store.routines.filter { !it.at && !it.all }
        2 -> Store.routines.filter { it.at }
        else -> Store.routines.filter { it.all }
    }.sortedBy { it.start }
    val tot = today.sumOf { it.tasks.size }
    val dn = today.sumOf { r -> Store.logs.firstOrNull { it.date == td && it.rid == r.id }?.done ?: 0 }
    val nowIdx = if (cat == 0) list.indexOfFirst { it.start > now } else -2
    val rail = cat != 3
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 150.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM")), color = mute)
                    Text(greet(), fontSize = 38.sp, fontWeight = XB, letterSpacing = (-1.2).sp)
                }
                Box(Modifier.size(44.dp).clip(CircleShape).surfBg().clickable { T.toggle(ctx) }, Alignment.Center) { Text(if (T.dark) "☀" else "☾", fontSize = 18.sp) }
            }
        }
        if (tot > 0) item {
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(28.dp, 28.dp, 28.dp, 8.dp)).background(T.heroBrush).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$dn", fontFamily = SERIF, fontSize = 56.sp, color = Color.White, lineHeight = 56.sp)
                    Text(" / $tot tasks done today", color = Color.White.copy(.75f), modifier = Modifier.padding(bottom = 10.dp))
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(.25f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(maxOf(.02f, dn.toFloat() / tot)).background(Color.White))
                }
            }
        }
        item { Column { Seg(CATS, cat) { cat = it }; Spacer(Modifier.height(16.dp)) } }
        if (list.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                EmptyArt()
                val none = Store.routines.isEmpty()
                Text(if (none) "Your day is open." else "Nothing here.", fontFamily = SERIF, fontSize = 36.sp, lineHeight = 40.sp)
                Text(if (none) "Add a routine to give it shape." else if (cat == 0) "No routines are scheduled for today." else "No ${CATS[cat].lowercase()} routines yet.", color = mute, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
                Btn("Create a routine", Modifier.fillMaxWidth(), f = add)
            }
        }
        itemsIndexed(list, key = { _, r -> r.id }) { idx, r ->
            val l = Store.logs.firstOrNull { it.date == td && it.rid == r.id }
            val live = l == null && dow in r.days && !r.all && (if (r.at) now >= r.start else now in r.start until r.end)
            val p = r.pal; val fin = l != null
            val bgc = if (fin) lerp(p.bg, T.bg, .62f) else p.bg
            val fgc = if (fin) T.text else p.fg
            val h = if (r.at || r.all) 112 else ((r.end - r.start) * 1.1f).coerceIn(112f, 220f).toInt()
            Column {
                if (idx == nowIdx) NowLine(now)
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    if (rail) Column(Modifier.width(60.dp).padding(top = 6.dp)) {
                        if (r.all) Text("Anytime", fontFamily = SERIF, fontSize = 13.sp, color = mute)
                        else { Text(fmt(r.start), fontFamily = SERIF, fontSize = 18.sp); if (!r.at) Text(fmt(r.end), fontFamily = SERIF, fontSize = 13.sp, color = mute) }
                    }
                    Column(Modifier.weight(1f).padding(end = if (idx % 2 == 0) 0.dp else 22.dp).height(h.dp)
                        .clip(if (idx % 2 == 0) RoundedCornerShape(30.dp, 30.dp, 30.dp, 6.dp) else RoundedCornerShape(30.dp, 6.dp, 30.dp, 30.dp))
                        .background(bgc).clickable { run(r) }.padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.emoji, Modifier.weight(1f), fontSize = 26.sp)
                            Box(Modifier.clip(RoundedCornerShape(50)).background(if (live) INK else fgc.copy(.14f)).padding(12.dp, 6.dp)) {
                                Text(if (l != null) "Done ${l.done}/${l.total}" else if (live) "Now" else "${r.tasks.size} tasks", color = if (live) Color.White else fgc, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("⋯", Modifier.clickable { edit(r) }.padding(start = 12.dp), color = fgc, fontSize = 22.sp)
                        }
                        Column {
                            Text(r.name, color = fgc, fontSize = 26.sp, fontWeight = XB, lineHeight = 28.sp, letterSpacing = (-.5).sp)
                            if (cat != 0) Text(r.dayText(), color = fgc.copy(.7f), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        if (nowIdx == -1 && list.isNotEmpty()) item { NowLine(now) }
    }
}

@Composable fun Run(r: Routine, close: () -> Unit) {
    var i by remember { mutableIntStateOf(0) }
    val res = remember { mutableStateListOf<Boolean>() }
    val n = r.tasks.size; val fin = i >= n; val p = r.pal; val hap = LocalHapticFeedback.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        val c = (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        c?.isAppearanceLightStatusBars = p.fg == INK; c?.isAppearanceLightNavigationBars = p.fg == INK
        onDispose { c?.isAppearanceLightStatusBars = !T.dark; c?.isAppearanceLightNavigationBars = !T.dark }
    }
    val t0 = remember { System.currentTimeMillis() }
    LaunchedEffect(fin) { if (fin) { Store.log(r, res.count { it }); if (System.currentTimeMillis() - t0 > 60000) Store.addSlot(r.name, 0, t0, System.currentTimeMillis()) } }
    BackHandler { close() }
    fun go(ok: Boolean) { hap.performHapticFeedback(HapticFeedbackType.LongPress); res.add(ok); i++ }
    Column(Modifier.fillMaxSize().background(p.bg).systemBarsPadding().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(n) { k -> Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(p.fg.copy(if (k < i) 1f else if (k == i) .5f else .18f))) }
            }
            Text("✕", Modifier.clickable { close() }.padding(start = 20.dp, top = 8.dp, bottom = 8.dp), color = p.fg, fontSize = 22.sp)
        }
        if (fin) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text("${res.count { it }}/$n", fontFamily = SERIF, fontSize = 150.sp, color = p.fg, lineHeight = 150.sp)
                Text(if (res.all { it }) "Clean sweep." else "Routine complete.", fontSize = 34.sp, fontWeight = XB, color = p.fg, letterSpacing = (-1).sp)
                Text(r.name, color = p.fg.copy(.7f), modifier = Modifier.padding(top = 6.dp))
            }
            Btn("Close", Modifier.fillMaxWidth(), INK, Color.White, f = close)
        } else {
            AnimatedContent(i, Modifier.weight(1f).fillMaxWidth(), transitionSpec = {
                (slideInHorizontally(tween(380)) { it / 4 } + fadeIn(tween(380))) togetherWith (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(180)))
            }, label = "task") { k ->
                val t = r.tasks[k.coerceIn(0, n - 1)]
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${k + 1}", fontFamily = SERIF, fontSize = 96.sp, color = p.fg, lineHeight = 96.sp)
                        Text(" / $n", fontFamily = SERIF, fontSize = 24.sp, color = p.fg.copy(.6f), modifier = Modifier.padding(bottom = 14.dp))
                    }
                    Text(t.title, fontSize = 46.sp, lineHeight = 50.sp, fontWeight = XB, letterSpacing = (-1.5).sp, color = p.fg)
                    if (t.mins > 0) {
                        var left by remember { mutableIntStateOf(t.mins * 60) }
                        LaunchedEffect(Unit) { while (left > 0) { delay(1000); left-- } }
                        Text("%d:%02d".format(left / 60, left % 60), fontFamily = SERIF, fontSize = 64.sp, color = p.fg, modifier = Modifier.padding(top = 28.dp))
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(p.fg.copy(.18f))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(left.toFloat() / (t.mins * 60)).background(p.fg))
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (i > 0) Box(Modifier.size(58.dp).clip(CircleShape).background(p.fg.copy(.14f)).clickable { i--; res.removeAt(res.lastIndex) }, Alignment.Center) { Text("‹", color = p.fg, fontSize = 28.sp) }
                Box(Modifier.height(58.dp).clip(RoundedCornerShape(50)).clickable { go(false) }.padding(horizontal = 22.dp), Alignment.Center) { Text("Skip", color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                Btn(if (i == n - 1) "Finish" else "Done", Modifier.weight(1f), INK, Color.White) { go(true) }
            }
        }
    }
}

@Composable fun Editor(r0: Routine?, close: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(r0?.name ?: "") }
    var emo by remember { mutableStateOf(r0?.emoji ?: "✨") }
    var ci by remember { mutableIntStateOf(r0?.ci ?: 0) }
    var kind by remember { mutableIntStateOf(if (r0?.all == true) 2 else if (r0?.at == true) 1 else 0) }
    var st by remember { mutableIntStateOf(if (r0 != null && r0.start < 1440) r0.start else 420) }
    var en by remember { mutableIntStateOf(if (r0 != null && r0.end in 1..1439 && r0.end > r0.start) r0.end else 480) }
    var dys by remember { mutableStateOf(r0?.days ?: (0..6).toSet()) }
    val tasks = remember { mutableStateListOf<Task>().apply { addAll(r0?.tasks ?: listOf(Task(uid(), ""))) } }
    val pick: (Int, (Int) -> Unit) -> Unit = { v, f -> TimePickerDialog(ctx, { _, h, m -> f(h * 60 + m) }, v / 60, v % 60, true).show() }
    val ok = name.isNotBlank() && dys.isNotEmpty() && tasks.any { it.title.isNotBlank() } && (kind != 0 || en > st)
    BackHandler { close() }
    Column(Modifier.fillMaxSize().background(T.bg).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(if (r0 == null) "New routine" else "Edit routine", fontSize = 36.sp, fontWeight = XB, letterSpacing = (-1).sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Fld(emo, { emo = it.take(2) }, "✨", Modifier.width(76.dp)); Fld(name, { name = it }, "Routine name", Modifier.weight(1f)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PALS.forEachIndexed { k, p -> Box(Modifier.size(44.dp).clip(CircleShape).background(p.bg).then(if (k == ci) Modifier.border(3.dp, T.text, CircleShape) else Modifier).clickable { ci = k }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("From – To", "At time", "All day").forEachIndexed { k, n -> Chip(n, kind == k, Modifier.weight(1f)) { kind = k } } }
        if (kind != 2) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(fmt(st), false, Modifier.weight(1f)) { pick(st) { st = it } }
            if (kind == 0) Chip(fmt(en), false, Modifier.weight(1f)) { pick(en) { en = it } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { "SMTWTFS".forEachIndexed { d, ch -> Chip("$ch", d in dys, Modifier.weight(1f)) { dys = if (d in dys) dys - d else dys + d } } }
        Text("Tasks. Add minutes to get a timer.", color = mute)
        tasks.forEachIndexed { k, t ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Fld(t.title, { tasks[k] = t.copy(title = it) }, "Task", Modifier.weight(1f))
                Fld(if (t.mins > 0) "${t.mins}" else "", { tasks[k] = t.copy(mins = it.filter(Char::isDigit).take(3).toIntOrNull() ?: 0) }, "min", Modifier.width(76.dp), true)
                Text("✕", Modifier.clickable { tasks.removeAt(k) }.padding(6.dp), color = mute)
            }
        }
        Btn("Add task", Modifier.fillMaxWidth(), T.surf, T.text) { tasks.add(Task(uid(), "")) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Btn("Cancel", Modifier.weight(1f), T.surf, T.text) { close() }
            if (r0 != null) Btn("Delete", Modifier.weight(1f), T.surf, Color(0xFFFF5C73)) { Store.delete(r0.id); close() }
            Btn("Save", Modifier.weight(1.4f), on = ok) {
                Store.save(Routine(r0?.id ?: uid(), name.trim(), emo.ifBlank { "✨" }, kind == 1, if (kind == 2) 1440 else st, if (kind == 0) en else if (kind == 2) 1440 else st, dys, tasks.filter { it.title.isNotBlank() }.map { it.copy(title = it.title.trim()) }, ci, kind == 2)); close()
            }
        }
    }
}

@Composable fun Stats() {
    val w = days(7); val act = w.filter { it.has }
    val avg = if (act.isEmpty()) 0f else act.map { it.p }.average().toFloat()
    val since = LocalDate.now().minusDays(29).toString(); val sk = streak()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 150.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Analytics", fontSize = 46.sp, fontWeight = XB, letterSpacing = (-1.5).sp) }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp, 32.dp, 32.dp, 8.dp)).background(T.heroBrush).padding(24.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${(avg * 100).toInt()}", fontFamily = SERIF, fontSize = 112.sp, color = Color.White, lineHeight = 112.sp)
                    Text("%", fontFamily = SERIF, fontSize = 36.sp, color = Color.White.copy(.6f), modifier = Modifier.padding(bottom = 18.dp))
                }
                Text("of planned tasks done in the last 7 days", color = Color.White.copy(.7f))
                Box(Modifier.padding(top = 16.dp).clip(RoundedCornerShape(50)).background(PALS[5].bg).padding(14.dp, 8.dp)) {
                    Text(if (sk > 0) "$sk-day streak" else "Reach 80% in a day to start a streak", color = INK, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(28.dp)).surfBg().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                w.forEachIndexed { k, d ->
                    val h by animateFloatAsState(maxOf(.04f, d.p), tween(700), label = "bar")
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(h).clip(RoundedCornerShape(10.dp)).background(if (k == 6) T.accent else T.text.copy(.85f)).alpha(if (d.has) 1f else .12f))
                        }
                        Text("SMTWTFS"[d.d.dayOfWeek.value % 7].toString(), color = mute, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).surfBg().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Last 28 days, oldest first", color = mute, fontSize = 13.sp)
                days(28).chunked(7).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { d -> Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(9.dp)).background(if (d.has) T.accent.copy(.14f + .86f * d.p) else T.text.copy(.06f))) }
                    }
                }
            }
        }
        items(Store.routines, key = { it.id }) { r ->
            val l = Store.logs.filter { it.rid == r.id && it.date >= since }
            val t = l.sumOf { it.total }; val p = if (t > 0) l.sumOf { it.done }.toFloat() / t else 0f
            val a by animateFloatAsState(p, tween(800), label = "rb")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).surfBg().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${r.emoji} ${r.name}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("${(p * 100).toInt()}%", fontFamily = SERIF, fontSize = 28.sp)
                }
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(r.pal.bg.copy(.2f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(a).background(r.pal.bg)) }
                Text("${l.size} runs in 30 days", color = mute, fontSize = 12.sp)
            }
        }
        item { BackupCard() }
    }
}
