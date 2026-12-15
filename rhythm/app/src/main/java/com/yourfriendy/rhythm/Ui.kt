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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// ---------- design tokens: graphite canvas, ONE accent (citrus), ONE status colour (coral) ----------
val INK = Color(0xFF14151F)
val CHALK = Color(0xFFF4F4F1)
val SERIF = FontFamily.Serif
val XB = FontWeight.ExtraBold
val mute: Color get() = T.mute

object T {
    var dark by mutableStateOf(true)
    val bg: Color get() = if (dark) Color(0xFF0C0E1A) else Color(0xFFF3F4FB)
    val surf: Color get() = if (dark) Color(0xFF141829) else Color.White
    val surfHi: Color get() = if (dark) Color(0xFF1D2238) else Color(0xFFE9ECF8)
    val text: Color get() = if (dark) Color(0xFFEEF0FA) else Color(0xFF151832)
    val mute: Color get() = text.copy(.58f)
    val hair: Color get() = if (dark) Color.White.copy(.08f) else Color(0xFF151832).copy(.08f)
    val fill: Color get() = Color(0xFF9AA8FF)
    val fillBrush: Brush get() = Brush.linearGradient(listOf(Color(0xFF8EA2FF), Color(0xFFBA9DFF)))
    val onAccent: Color get() = Color(0xFF0B0D1C)
    val accent: Color get() = if (dark) Color(0xFFAEBBFF) else Color(0xFF4A5BE0)
    val good: Color get() = Color(0xFF6FE3B8)
    val bad: Color get() = Color(0xFFFF8A9B)
    val nav: Color get() = if (dark) Color(0xFF1D2238) else Color(0xFF151832)
    fun init(c: Context) { dark = c.getSharedPreferences("rhythm", 0).getBoolean("dark", true) }
    fun toggle(c: Context) { dark = !dark; c.getSharedPreferences("rhythm", 0).edit().putBoolean("dark", dark).apply() }
}

class Pal(val bg: Color, val fg: Color)
val PALS = listOf(Pal(Color(0xFF7C8CFF), INK), Pal(Color(0xFFFFB38A), INK), Pal(Color(0xFF6FE3B8), INK),
    Pal(Color(0xFFC7A5FF), INK), Pal(Color(0xFFFF8FB1), INK), Pal(Color(0xFFF7D774), INK))
val Routine.pal: Pal get() = PALS[ci.coerceIn(0, 5)]
fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
fun Routine.label() = if (all) "Anytime" else if (at) "at ${fmt(start)}" else "${fmt(start)} to ${fmt(end)}"
val DN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
val CATS = listOf("Today", "Timed", "At time", "All day")
fun Routine.dayText() = if (days.size == 7) "Every day" else days.sorted().joinToString(" ") { DN[it] }
fun greet(): String = LocalTime.now().hour.let { if (it < 5) "Late night" else if (it < 12) "Good morning" else if (it < 18) "Good afternoon" else "Good evening" }

fun Modifier.surfBg(): Modifier = this.background(T.surf)
fun Modifier.card(r: Dp = 24.dp): Modifier { val s = RoundedCornerShape(r); return this.clip(s).background(T.surf).border(1.dp, T.hair, s) }

// ---------- primitives ----------
@Composable fun Dur(m: Int, big: TextUnit = 40.sp, color: Color = T.text) {
    val unit = big * 0.4f
    val h = m / 60; val mm = m % 60
    val s = buildAnnotatedString {
        if (h > 0) {
            withStyle(SpanStyle(fontSize = big, fontFamily = SERIF)) { append("$h") }
            withStyle(SpanStyle(fontSize = unit, color = color.copy(.55f))) { append("h ") }
        }
        if (mm > 0 || h == 0) {
            withStyle(SpanStyle(fontSize = big, fontFamily = SERIF)) { append("$mm") }
            withStyle(SpanStyle(fontSize = unit, color = color.copy(.55f))) { append("m") }
        }
    }
    Text(s, color = color)
}

@Composable fun Btn(t: String, m: Modifier = Modifier, bg: Color = Color.Unspecified, fg: Color = Color.Unspecified, on: Boolean = true, f: () -> Unit) {
    val prim = bg == Color.Unspecified
    val fillC = if (!on) T.text.copy(.08f) else if (prim) T.fill else bg
    val fillB: Brush = if (on && prim) T.fillBrush else SolidColor(fillC)
    val c = if (!on) T.text.copy(.35f) else if (fg != Color.Unspecified) fg else if (prim) T.onAccent else T.text
    val s = RoundedCornerShape(50)
    Box(m.height(56.dp).clip(s).background(fillB).then(if (!prim && on) Modifier.border(1.dp, T.hair, s) else Modifier).clickable(enabled = on, onClick = f), Alignment.Center) {
        Text(t, color = c, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable fun Chip(t: String, on: Boolean, m: Modifier = Modifier, f: () -> Unit) {
    val s = RoundedCornerShape(16.dp)
    Box(m.clip(s).background(if (on) T.accent.copy(.16f) else T.surf).border(1.dp, if (on) T.accent else T.hair, s).clickable(onClick = f).padding(vertical = 14.dp), Alignment.Center) {
        Text(t, color = if (on) T.accent else T.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable fun Fld(v: String, f: (String) -> Unit, hint: String, m: Modifier = Modifier, num: Boolean = false, multi: Boolean = false, card: Boolean = false) = TextField(
    v, f, m.border(1.dp, T.hair, RoundedCornerShape(18.dp)), placeholder = { Text(hint) }, singleLine = !multi, minLines = if (multi) 4 else 1, shape = RoundedCornerShape(18.dp),
    keyboardOptions = KeyboardOptions(keyboardType = if (num) KeyboardType.Number else KeyboardType.Text),
    colors = TextFieldDefaults.colors(focusedContainerColor = if (card) T.bg else T.surf, unfocusedContainerColor = if (card) T.bg else T.surf, focusedTextColor = T.text,
        focusedPlaceholderColor = T.mute, unfocusedPlaceholderColor = T.mute, unfocusedTextColor = T.text, cursorColor = T.accent,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))

@Composable fun Seg(items: List<String>, sel: Int, on: (Int) -> Unit) = Row(Modifier.fillMaxWidth().card(50.dp).padding(4.dp)) {
    items.forEachIndexed { k, n ->
        Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (k == sel) T.surfHi else Color.Transparent).clickable { on(k) }.padding(vertical = 11.dp), Alignment.Center) {
            Text(n, color = if (k == sel) T.text else mute, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable fun Label(t: String) = Text(t.uppercase(), color = mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)

@Composable fun RoundIcon(ic: androidx.compose.ui.graphics.vector.ImageVector, f: () -> Unit) =
    Box(Modifier.size(44.dp).clip(CircleShape).background(T.surf).border(1.dp, T.hair, CircleShape).clickable(onClick = f), Alignment.Center) { Icon(ic, null, Modifier.size(20.dp), tint = T.text) }

@Composable fun EmptyArt() = Column(Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Box(Modifier.width(200.dp).height(32.dp).clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 5.dp)).background(T.fill))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(112.dp).height(32.dp).clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 5.dp)).background(T.surfHi))
        Box(Modifier.size(32.dp).clip(CircleShape).background(T.fill.copy(.35f)))
    }
    Box(Modifier.padding(start = 52.dp).width(132.dp).height(32.dp).clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 5.dp)).background(T.surfHi))
}

// ---------- app shell ----------
@Composable fun App() {
    val v = LocalView.current
    SideEffect { (v.context as? Activity)?.window?.let { w -> WindowCompat.getInsetsController(w, v).apply { isAppearanceLightStatusBars = !T.dark; isAppearanceLightNavigationBars = !T.dark } } }
    CompositionLocalProvider(LocalContentColor provides T.text) { AppBody() }
}

@Composable fun NavBar(tab: Int, on: (Int) -> Unit) {
    val items = listOf("Today" to Icons.Rounded.Today, "Journal" to Icons.Rounded.MenuBook, "Time" to Icons.Rounded.Timer, "Stats" to Icons.Rounded.BarChart)
    val s = RoundedCornerShape(50)
    Row(Modifier.clip(s).background(T.nav).border(1.dp, T.hair, s).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { k, (n, ic) ->
            val sel = k == tab
            Row(Modifier.clip(s).then(if (sel) Modifier.background(T.fillBrush) else Modifier).clickable { on(k) }.padding(horizontal = if (sel) 16.dp else 13.dp, vertical = 12.dp).animateContentSize(),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(ic, null, Modifier.size(20.dp), tint = if (sel) T.onAccent else Color.White.copy(.65f))
                if (sel) Text(n, color = T.onAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable fun AppBody() {
    var tab by remember { mutableIntStateOf(0) }
    var run by remember { mutableStateOf<Routine?>(null) }
    var ed by remember { mutableStateOf<Routine?>(null) }
    var adding by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    Box(Modifier.fillMaxSize().background(T.bg)) {
        if (T.dark) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x2E8EA2FF), Color.Transparent), Offset(100f, 60f), 950f)))
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x24BA9DFF), Color.Transparent), Offset(1000f, 2100f), 1100f)))
        }
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Updater.info?.let { u ->
                Column(Modifier.padding(16.dp, 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(T.nav).clickable { Updater.act(ctx) }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Version ${u.tag} " + if (Updater.ready) "is ready to install" else "is available", Modifier.weight(1f), color = Color.White)
                        Text(if (Updater.pct >= 0) "${Updater.pct}%" else if (Updater.busy) "Installing..." else if (Updater.ready) "Install" else "Download", color = T.fill, fontWeight = FontWeight.Bold)
                    }
                    if (Updater.note.isNotEmpty()) Text(Updater.note, color = Color.White.copy(.7f), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    if (Updater.ready || Updater.note.isNotEmpty()) Text("Open in browser instead", Modifier.clickable { Updater.manual(ctx) }.padding(top = 10.dp), color = T.fill, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(Modifier.weight(1f)) { Crossfade(tab, label = "tab") { t -> when (t) { 0 -> Today({ run = it }, { ed = it }) { adding = true }; 1 -> Journal(); 2 -> TimeScreen(); else -> Stats() } } }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            NavBar(tab) { tab = it }
            Box(Modifier.size(58.dp).clip(CircleShape).background(T.fillBrush).clickable { adding = true }, Alignment.Center) { Icon(Icons.Rounded.Add, null, Modifier.size(28.dp), tint = T.onAccent) }
        }
        AnimatedVisibility(run != null, enter = fadeIn(tween(250)) + slideInVertically(tween(350)) { it / 6 }, exit = fadeOut(tween(150))) { run?.let { Run(it) { run = null } } }
        if (adding || ed != null) key(ed?.id ?: "new") { Editor(ed) { adding = false; ed = null } }
    }
}

// ---------- Today ----------
@Composable fun NowLine(now: Int) = Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(fmt(now), Modifier.width(56.dp), fontFamily = SERIF, fontSize = 14.sp, color = T.accent)
    Box(Modifier.size(8.dp).clip(CircleShape).background(T.accent))
    Box(Modifier.weight(1f).height(1.dp).background(T.accent.copy(.6f)))
}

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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 150.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM")), color = mute, fontSize = 14.sp)
                    Text(greet(), fontSize = 34.sp, fontWeight = XB, letterSpacing = (-1).sp)
                }
                RoundIcon(if (T.dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode) { T.toggle(ctx) }
            }
        }
        if (tot > 0) item {
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).card(24.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$dn", fontFamily = SERIF, fontSize = 48.sp, lineHeight = 48.sp)
                    Text("  of $tot tasks done today", color = mute, fontSize = 14.sp, modifier = Modifier.padding(bottom = 7.dp))
                }
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(T.text.copy(.08f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(maxOf(.02f, dn.toFloat() / tot)).background(T.fill))
                }
            }
        }
        item { Column { Seg(CATS, cat) { cat = it }; Spacer(Modifier.height(20.dp)) } }
        if (list.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                EmptyArt()
                val none = Store.routines.isEmpty()
                Text(if (none) "Your day is open." else "Nothing here.", fontFamily = SERIF, fontSize = 32.sp, lineHeight = 36.sp)
                Text(if (none) "Add a routine to give it shape." else if (cat == 0) "No routines are scheduled for today." else "No ${CATS[cat].lowercase()} routines yet.", color = mute, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
                Btn("Create a routine", Modifier.fillMaxWidth(), f = add)
            }
        }
        itemsIndexed(list, key = { _, r -> r.id }) { idx, r ->
            val l = Store.logs.firstOrNull { it.date == td && it.rid == r.id }
            val live = l == null && dow in r.days && !r.all && (if (r.at) now >= r.start else now in r.start until r.end)
            val fin = l != null
            val shape = if (live) RoundedCornerShape(26.dp, 26.dp, 26.dp, 6.dp) else RoundedCornerShape(24.dp)
            val fg = if (live) T.onAccent else T.text
            Column {
                if (idx == nowIdx) NowLine(now)
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    if (rail) Column(Modifier.width(56.dp).padding(top = 20.dp)) {
                        if (r.all) Text("Anytime", fontFamily = SERIF, fontSize = 12.sp, color = mute)
                        else { Text(fmt(r.start), fontFamily = SERIF, fontSize = 16.sp); if (!r.at) Text(fmt(r.end), fontFamily = SERIF, fontSize = 12.sp, color = mute) }
                    }
                    Column(Modifier.weight(1f).alpha(if (fin) .6f else 1f).clip(shape).then(if (live) Modifier.background(T.fillBrush) else Modifier.background(T.surf)).border(1.dp, if (live) Color.Transparent else T.hair, shape)
                        .clickable { run(r) }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (live) T.onAccent.copy(.1f) else r.pal.bg.copy(.22f)), Alignment.Center) {
                                Text(r.emoji.ifBlank { r.name.take(1).uppercase() }, fontSize = 20.sp, color = fg, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text(r.name, color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(if (l != null) "Done ${l.done} of ${l.total}" else (if (cat == 0) r.label() else r.dayText()) + ", ${r.tasks.size} tasks", color = fg.copy(.62f), fontSize = 13.sp)
                            }
                            if (fin) Box(Modifier.size(28.dp).clip(CircleShape).background(T.fill), Alignment.Center) { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = T.onAccent) }
                            else Icon(Icons.Rounded.MoreHoriz, null, Modifier.clickable { edit(r) }.padding(6.dp), tint = fg.copy(.6f))
                        }
                        if (live) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Due now", color = fg.copy(.7f), fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Box(Modifier.clip(RoundedCornerShape(50)).background(INK).padding(18.dp, 10.dp)) { Text("Start", color = Color.White, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
        if (nowIdx == -1 && list.isNotEmpty()) item { NowLine(now) }
    }
}

// ---------- Runner ----------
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
                repeat(n) { k -> Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(p.fg.copy(if (k < i) 1f else if (k == i) .5f else .18f))) }
            }
            Icon(Icons.Rounded.Close, null, Modifier.padding(start = 12.dp).clickable { close() }.padding(6.dp).size(24.dp), tint = p.fg)
        }
        if (fin) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text("${res.count { it }}/$n", fontFamily = SERIF, fontSize = 150.sp, color = p.fg, lineHeight = 150.sp)
                Text(if (res.all { it }) "Clean sweep." else "Routine complete.", fontSize = 32.sp, fontWeight = XB, color = p.fg, letterSpacing = (-1).sp)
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
                    Text(t.title, fontSize = 44.sp, lineHeight = 48.sp, fontWeight = XB, letterSpacing = (-1.5).sp, color = p.fg)
                    if (t.mins > 0) {
                        var left by remember { mutableIntStateOf(t.mins * 60) }
                        LaunchedEffect(Unit) { while (left > 0) { delay(1000); left-- } }
                        Text("%d:%02d".format(left / 60, left % 60), fontSize = 56.sp, fontWeight = FontWeight.Light, color = p.fg, modifier = Modifier.padding(top = 28.dp))
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(p.fg.copy(.18f))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(left.toFloat() / (t.mins * 60)).background(p.fg))
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (i > 0) Box(Modifier.size(56.dp).clip(CircleShape).background(p.fg.copy(.14f)).clickable { i--; res.removeAt(res.lastIndex) }, Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, null, Modifier.size(28.dp), tint = p.fg) }
                Box(Modifier.height(56.dp).clip(RoundedCornerShape(50)).clickable { go(false) }.padding(horizontal = 22.dp), Alignment.Center) { Text("Skip", color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                Btn(if (i == n - 1) "Finish" else "Done", Modifier.weight(1f), INK, Color.White) { go(true) }
            }
        }
    }
}

// ---------- Editor ----------
@Composable fun Editor(r0: Routine?, close: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(r0?.name ?: "") }
    var emo by remember { mutableStateOf(r0?.emoji ?: "") }
    var ci by remember { mutableIntStateOf(r0?.ci ?: 0) }
    var kind by remember { mutableIntStateOf(if (r0?.all == true) 2 else if (r0?.at == true) 1 else 0) }
    var st by remember { mutableIntStateOf(if (r0 != null && r0.start < 1440) r0.start else 420) }
    var en by remember { mutableIntStateOf(if (r0 != null && r0.end in 1..1439 && r0.end > r0.start) r0.end else 480) }
    var dys by remember { mutableStateOf(r0?.days ?: (0..6).toSet()) }
    val tasks = remember { mutableStateListOf<Task>().apply { addAll(r0?.tasks ?: listOf(Task(uid(), ""))) } }
    val pick: (Int, (Int) -> Unit) -> Unit = { v, f -> TimePickerDialog(ctx, { _, h, m -> f(h * 60 + m) }, v / 60, v % 60, true).show() }
    val ok = name.isNotBlank() && dys.isNotEmpty() && tasks.any { it.title.isNotBlank() } && (kind != 0 || en > st)
    BackHandler { close() }
    Column(Modifier.fillMaxSize().background(T.bg).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (r0 == null) "New routine" else "Edit routine", Modifier.weight(1f), fontSize = 30.sp, fontWeight = XB, letterSpacing = (-1).sp)
            RoundIcon(Icons.Rounded.Close) { close() }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Fld(emo, { emo = it.take(2) }, "Icon", Modifier.width(76.dp)); Fld(name, { name = it }, "Routine name", Modifier.weight(1f)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Colour")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PALS.forEachIndexed { k, p -> Box(Modifier.size(40.dp).clip(CircleShape).background(p.bg).then(if (k == ci) Modifier.border(3.dp, T.text, CircleShape) else Modifier).clickable { ci = k }) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("When")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("From to", "At time", "All day").forEachIndexed { k, n -> Chip(n, kind == k, Modifier.weight(1f)) { kind = k } } }
            if (kind != 2) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(fmt(st), false, Modifier.weight(1f)) { pick(st) { st = it } }
                if (kind == 0) Chip(fmt(en), false, Modifier.weight(1f)) { pick(en) { en = it } }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Repeat")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { "SMTWTFS".forEachIndexed { d, ch -> Chip("$ch", d in dys, Modifier.weight(1f)) { dys = if (d in dys) dys - d else dys + d } } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Tasks, minutes optional")
            tasks.forEachIndexed { k, t ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Fld(t.title, { tasks[k] = t.copy(title = it) }, "Task", Modifier.weight(1f))
                    Fld(if (t.mins > 0) "${t.mins}" else "", { tasks[k] = t.copy(mins = it.filter(Char::isDigit).take(3).toIntOrNull() ?: 0) }, "min", Modifier.width(76.dp), true)
                    Icon(Icons.Rounded.Close, null, Modifier.clickable { tasks.removeAt(k) }.padding(6.dp).size(20.dp), tint = mute)
                }
            }
            Btn("Add task", Modifier.fillMaxWidth(), T.surf, T.text) { tasks.add(Task(uid(), "")) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (r0 != null) Btn("Delete", Modifier.weight(1f), T.surf, T.bad) { Store.delete(r0.id); close() }
            Btn("Save", Modifier.weight(1.6f), on = ok) {
                Store.save(Routine(r0?.id ?: uid(), name.trim(), emo.trim(), kind == 1, if (kind == 2) 1440 else st, if (kind == 0) en else if (kind == 2) 1440 else st, dys, tasks.filter { it.title.isNotBlank() }.map { it.copy(title = it.title.trim()) }, ci, kind == 2)); close()
            }
        }
    }
}

// ---------- Stats ----------
@Composable fun Stats() {
    val w = days(7); val act = w.filter { it.has }
    val avg = if (act.isEmpty()) 0f else act.map { it.p }.average().toFloat()
    val since = LocalDate.now().minusDays(29).toString(); val sk = streak()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 150.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Analytics", fontSize = 34.sp, fontWeight = XB, letterSpacing = (-1).sp, modifier = Modifier.padding(bottom = 6.dp)) }
        item {
            Column(Modifier.fillMaxWidth().card(28.dp).padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Last 7 days", color = mute, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${(avg * 100).toInt()}", fontFamily = SERIF, fontSize = 88.sp, color = T.accent, lineHeight = 88.sp)
                    Text("%", fontFamily = SERIF, fontSize = 34.sp, color = mute, modifier = Modifier.padding(bottom = 14.dp))
                }
                Text("of planned tasks done", color = mute)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(20.dp), tint = if (sk > 0) T.accent else mute)
                    Text(if (sk > 0) "$sk-day streak" else "Hit 80% in a day to start a streak", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().height(170.dp).card(24.dp).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                w.forEachIndexed { k, d ->
                    val h by animateFloatAsState(maxOf(.04f, d.p), tween(700), label = "bar")
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(h).clip(RoundedCornerShape(8.dp)).background(if (k == 6) T.fill else T.text.copy(.22f)).alpha(if (d.has) 1f else .4f))
                        }
                        Text("SMTWTFS"[d.d.dayOfWeek.value % 7].toString(), color = mute, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().card(24.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Last 28 days", color = mute, fontSize = 13.sp)
                days(28).chunked(7).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { d -> Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(if (d.has) T.accent.copy(.15f + .85f * d.p) else T.text.copy(.05f))) }
                    }
                }
            }
        }
        items(Store.routines, key = { it.id }) { r ->
            val l = Store.logs.filter { it.rid == r.id && it.date >= since }
            val t = l.sumOf { it.total }; val p = if (t > 0) l.sumOf { it.done }.toFloat() / t else 0f
            val a by animateFloatAsState(p, tween(800), label = "rb")
            Column(Modifier.fillMaxWidth().card(22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.padding(bottom = 7.dp).size(10.dp).clip(CircleShape).background(r.pal.bg))
                    Text(r.name, Modifier.weight(1f).padding(start = 10.dp), fontWeight = FontWeight.SemiBold)
                    Text("${(p * 100).toInt()}%", fontFamily = SERIF, fontSize = 24.sp)
                }
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(T.text.copy(.08f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(a).background(T.fill)) }
                Text("${l.size} runs in 30 days", color = mute, fontSize = 12.sp)
            }
        }
        item { BackupCard() }
    }
}
