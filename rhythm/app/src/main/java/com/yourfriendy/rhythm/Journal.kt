package com.yourfriendy.rhythm

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val STAMP = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm")
private val RED = Color(0xFFFF5C73)

@Composable fun Journal() {
    var off by remember { mutableIntStateOf(0) }
    var edRules by remember { mutableStateOf(false) }
    var rule by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Note?>(null) }
    var confirm by remember { mutableStateOf<String?>(null) }
    val st = rememberLazyListState(); val sc = rememberCoroutineScope()
    val date = LocalDate.now().minusDays(off.toLong()); val ds = date.toString()
    val ticked = Store.checks[ds] ?: emptySet()
    val score = Store.rules.count { it.id in ticked }
    LazyColumn(Modifier.fillMaxSize(), state = st, contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 150.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column {
                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM")), color = mute)
                Text("Journal", fontSize = 46.sp, fontWeight = XB, letterSpacing = (-1.5).sp)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp, 30.dp, 30.dp, 8.dp)).background(T.surf).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (off == 0) "Today's rules" else date.format(DateTimeFormatter.ofPattern("EEEE d MMM")), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Tick the ones you followed", color = mute, fontSize = 13.sp)
                    }
                    Text("$score/${Store.rules.size}", fontFamily = SERIF, fontSize = 34.sp)
                }
                Row(Modifier.fillMaxWidth()) {
                    Text("‹ Earlier", Modifier.clickable { off++ }.padding(vertical = 4.dp), color = T.accent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    if (off > 0) Text("Later ›", Modifier.clickable { off-- }.padding(vertical = 4.dp), color = T.accent, fontWeight = FontWeight.Bold)
                }
                if (Store.rules.isEmpty()) Text("No rules yet. Add the habits you want to hold yourself to.", color = mute)
                Store.rules.forEach { r ->
                    val on = r.id in ticked
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { Store.tick(ds, r.id) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (on) PALS[2].bg else Color.Transparent).border(2.dp, if (on) PALS[2].bg else mute, CircleShape), Alignment.Center) {
                            if (on) Text("✓", color = INK, fontWeight = FontWeight.Bold)
                        }
                        Text(r.title, Modifier.weight(1f).padding(horizontal = 14.dp), fontSize = 17.sp)
                        if (edRules) Text(if (confirm == r.id) "Delete?" else "✕", Modifier.clickable { if (confirm == r.id) { Store.delRule(r.id); confirm = null } else confirm = r.id }.padding(8.dp), color = RED, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Fld(rule, { rule = it }, "Add a rule", Modifier.weight(1f), card = true)
                    Btn("Add", Modifier.width(84.dp), on = rule.isNotBlank()) { Store.addRule(rule); rule = "" }
                }
                if (Store.rules.isNotEmpty()) Text(if (edRules) "Done editing" else "Edit rules", Modifier.clickable { edRules = !edRules; confirm = null }.padding(vertical = 4.dp), color = T.accent, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (editing != null) "Editing entry" else "New entry", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Fld(draft, { draft = it }, "Write anything about your life…", Modifier.fillMaxWidth(), multi = true)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (editing != null) Btn("Cancel", Modifier.weight(1f), T.surf, T.text) { editing = null; draft = "" }
                    Btn(if (editing != null) "Save changes" else "Save entry", Modifier.weight(1.6f), on = draft.isNotBlank()) {
                        val e = editing
                        if (e != null) Store.editNote(e.id, draft) else Store.addNote(draft)
                        draft = ""; editing = null
                    }
                }
            }
        }
        if (Store.notes.isEmpty()) item { Text("Nothing here yet. Every entry is stamped with its exact date and time.", color = mute) }
        items(Store.notes, key = { it.id }) { n ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(T.surf).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(Instant.ofEpochMilli(n.at).atZone(ZoneId.systemDefault()).format(STAMP), fontFamily = SERIF, fontSize = 15.sp, color = T.accent)
                Text(n.text, fontSize = 17.sp, lineHeight = 24.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Edit", Modifier.clickable { editing = n; draft = n.text; confirm = null; sc.launch { st.animateScrollToItem(2) } }.padding(vertical = 4.dp), color = mute, fontWeight = FontWeight.SemiBold)
                    Text(if (confirm == n.id) "Tap again to delete" else "Delete", Modifier.clickable { if (confirm == n.id) { Store.delNote(n.id); confirm = null } else confirm = n.id }.padding(vertical = 4.dp), color = RED, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
