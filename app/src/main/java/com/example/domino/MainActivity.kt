package com.example.domino

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*

private val Blue = Color(0xFF4169E1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // يحفظ سبب الإغلاق ويعرضه عند الفتح التالي
        val crash = getSharedPreferences("crash", MODE_PRIVATE)
        val system = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            crash.edit().putString("log", e.stackTraceToString()).commit()
            system?.uncaughtException(t, e)
        }
        crash.getString("log", null)?.let { log ->
            crash.edit().remove("log").commit()
            setContentView(android.widget.ScrollView(this).apply {
                fitsSystemWindows = true
                addView(android.widget.TextView(context).apply {
                    text = log
                    setTextIsSelectable(true)
                    textDirection = android.view.View.TEXT_DIRECTION_LTR
                    setPadding(32, 120, 32, 32)
                })
            })
            return
        }
        val prefs = getSharedPreferences("domino", MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Blue)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Screen(prefs) }
            }
        }
    }
}

@Composable
fun Screen(prefs: SharedPreferences) {
    var count by remember { mutableStateOf(prefs.getInt("count", 2)) }
    var target by remember { mutableStateOf(prefs.getInt("target", 101)) }
    var names by remember { mutableStateOf(prefs.getString("names", "لاعب ١|لاعب ٢|لاعب ٣|لاعب ٤")!!.split("|")) }
    var wins by remember { mutableStateOf(prefs.getString("wins", "0,0,0,0")!!.split(",").map { it.toInt() }) }
    var rounds by remember {
        mutableStateOf(prefs.getString("rounds", "")!!.split(";").filter { it.isNotEmpty() }
            .map { r -> r.split(",").map { it.toInt() } })
    }
    var editing by remember { mutableStateOf<Int?>(null) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var chooser by remember { mutableStateOf("") }  // "players" | "target" | "custom" | "history" | "reset"

    SideEffect {
        prefs.edit().putInt("count", count).putInt("target", target)
            .putString("names", names.joinToString("|"))
            .putString("wins", wins.joinToString(","))
            .putString("rounds", rounds.joinToString(";") { it.joinToString(",") }).apply()
    }

    fun total(i: Int) = rounds.sumOf { it[i] }
    fun addWin(i: Int, d: Int) { wins = wins.mapIndexed { x, w -> if (x == i) w + d else w } }
    fun add(player: Int, points: Int, all: Boolean) {
        rounds = rounds + listOf(List(4) { if (it < count && (all || it == player)) points else 0 })
        val best = (0 until count).maxOf { total(it) }
        val leaders = (0 until count).filter { total(it) == best }
        // عند التعادل يستمر اللعب
        if (target > 0 && best >= target && leaders.size == 1) { winner = leaders[0]; addWin(leaders[0], 1) }
    }

    Box(Modifier.fillMaxSize()) {
        val res = LocalContext.current.resources
        val bg = remember { android.graphics.BitmapFactory.decodeResource(res, R.drawable.bg)?.asImageBitmap() }
        if (bg != null) Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(Modifier.fillMaxSize().background(Color(0xFF4A0A12)))
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Chip("‹ " + if (target == 0) "∞" else "$target") { chooser = if (chooser == "target") "" else "target" }
                Chip("$count ›") { chooser = "players" }
            }
            if (chooser == "target") Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0, 100, 101, 120, 150, 200).forEach { v ->
                    Chip(if (v == 0) "∞" else "$v") { target = v; chooser = "" }
                }
                Chip("...") { chooser = "custom" }
            }
            Spacer(Modifier.height(16.dp))
            val grid = listOf((0 until count).toList())  // عمود لكل لاعب
            val gap = if (count == 4) 8.dp else 16.dp
            grid.forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { i ->
                        Box(Modifier.weight(1f).height(100.dp).clip(RoundedCornerShape(14.dp))
                            .background(Blue).clickable { editing = i }) {
                            Text("${wins[i]}", Modifier.align(Alignment.CenterEnd).padding(horizontal = 6.dp),
                                Color.White.copy(alpha = .25f), 72.sp, fontWeight = FontWeight.Bold)
                            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(names[i], color = Color.White, fontSize = if (count == 4) 16.sp else 20.sp, maxLines = 1)
                                Text("+", color = Color.White, fontSize = 36.sp)
                            }
                        }
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text("Domino Apunte", color = Color(0xFFE0B35A), fontSize = 40.sp, fontFamily = FontFamily.Cursive)
                val list = rememberLazyListState()
                LaunchedEffect(rounds.size) { if (rounds.isNotEmpty()) list.animateScrollToItem(rounds.lastIndex) }
                LazyColumn(Modifier.fillMaxSize(), state = list) {
                    itemsIndexed(rounds) { n, round ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            for (i in 0 until count) {
                                Column(Modifier.weight(1f)) {
                                    Box(Modifier.fillMaxWidth().height(48.dp)) {
                                        Text("${round[i]}", Modifier.align(Alignment.Center), Color.White, 26.sp)
                                        if (i == 0) Text("${n + 1}", Modifier.align(Alignment.CenterStart),
                                            Color.LightGray, 14.sp)
                                        if (i == count - 1) Text("✕",
                                            Modifier.align(Alignment.CenterEnd)
                                                .clickable { rounds = rounds.filterIndexed { x, _ -> x != n } }
                                                .padding(4.dp),
                                            Color.Red, 22.sp)
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(Blue))
                                }
                            }
                        }
                    }
                }
            }
            grid.forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { i ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    if (target > 0) Text("$target\\", Modifier.padding(bottom = 8.dp), Color.White, 16.sp)
                                    Text("${total(i)}", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Chip("السجل") { chooser = "history" }
                OutlinedButton({ chooser = "reset" }, border = BorderStroke(2.dp, Color.Red)) {
                    Text("إعادة التشغيل", color = Color.Red, fontSize = 20.sp)
                }
            }
        }
    }

    editing?.let { i ->
        NumberDialog(names[i], onRename = { n -> names = names.mapIndexed { x, old -> if (x == i) n else old } },
            allLabel = if (count == 2) "للاثنين" else "للكل", onDismiss = { editing = null }) { p, all ->
            add(i, p, all); editing = null
        }
    }
    if (chooser == "custom") NumberDialog("النتيجة المطلوبة", onDismiss = { chooser = "" }) { p, _ -> target = p; chooser = "" }

    if (chooser == "players") Popup("عدد اللاعبين", { chooser = "" }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(2, 3, 4).forEach { n ->
                Chip("$n") { if (n != count) { count = n; rounds = emptyList() }; chooser = "" }
            }
        }
    }
    if (chooser == "history") Popup("السجل", { chooser = "" }) {
        Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
            if (rounds.isEmpty()) Text("ماكو جولات بعد")
            rounds.forEachIndexed { n, r -> Text("${n + 1})  " + (0 until count).joinToString("  |  ") { "${names[it]}: ${r[it]}" }) }
        }
        if (rounds.isNotEmpty()) TextButton({ rounds = rounds.dropLast(1) }) { Text("تراجع عن آخر جولة") }
    }
    if (chooser == "reset") Popup("إعادة التشغيل", { chooser = "" }) {
        TextButton({ rounds = emptyList(); chooser = "" }) { Text("تصفير النقاط فقط") }
        TextButton({ rounds = emptyList(); wins = List(4) { 0 }; chooser = "" }) { Text("تصفير النقاط وعدد الفوز") }
    }
    winner?.let { w ->
        AlertDialog(onDismissRequest = {},
            title = { Text("🏆 فاز ${names[w]}") },
            text = { Text("وصل إلى ${total(w)} نقطة") },
            confirmButton = { TextButton({ rounds = emptyList(); winner = null }) { Text("لعبة جديدة") } },
            dismissButton = { TextButton({ rounds = rounds.dropLast(1); addWin(w, -1); winner = null }) { Text("تراجع") } })
    }
}

@Composable
fun Chip(text: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.Black)
        .border(1.dp, Blue, RoundedCornerShape(12.dp)).clickable(onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 8.dp)) {
        Text(text, color = Color.White, fontSize = 22.sp)
    }
}

@Composable
fun Popup(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Column(content = content) },
        confirmButton = { TextButton(onDismiss) { Text("إغلاق") } })
}

@Composable
fun NumberDialog(
    title: String, onRename: ((String) -> Unit)? = null, allLabel: String? = null,
    onDismiss: () -> Unit, onOk: (Int, Boolean) -> Unit
) {
    var value by remember { mutableStateOf("") }
    var rename by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(title) }
    AlertDialog(onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (rename) OutlinedTextField(name, {
                    name = it.replace("|", "")
                    if (name.isNotBlank()) onRename?.invoke(name)
                }, Modifier.weight(1f), singleLine = true)
                else Text(name, Modifier.weight(1f))
                if (onRename != null) TextButton({ rename = !rename }) { Text("✎", fontSize = 24.sp) }
            }
        },
        text = {
            OutlinedTextField(value, { value = it.filter(Char::isDigit).take(4) }, singleLine = true,
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        },
        confirmButton = { TextButton({ onOk(value.toIntOrNull() ?: 0, false) }) { Text("موافق", fontSize = 20.sp) } },
        dismissButton = allLabel?.let { label ->
            { TextButton({ onOk(value.toIntOrNull() ?: 0, true) }) { Text(label, fontSize = 20.sp) } }
        })
}
