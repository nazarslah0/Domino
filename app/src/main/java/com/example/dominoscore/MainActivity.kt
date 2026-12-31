package com.example.dominoscore

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val db by lazy { Db(this) }
    private var game: Game? = null
    private var selected = 0
    private var entry = ""
    private var screen = 0
    private val tints = listOf("#9BE08A", "#FFD84D", "#B9A2FF", "#FF7F9D")

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        game = db.load()
        home()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when (screen) { 0 -> finish(); 3 -> board(); else -> home() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this)
    private fun weighted() = LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
    private fun shape(color: String) = GradientDrawable().apply { setColor(Color.parseColor(color)); cornerRadius = dp(14).toFloat() }
    private fun label(t: String, size: Float, color: Int = Color.WHITE) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color); gravity = Gravity.CENTER
    }
    private fun button(t: String, color: String = "#155E4B", tap: () -> Unit) = label(t, 20f).apply {
        background = shape(color); minHeight = dp(52); setPadding(dp(8), dp(8), dp(8), dp(8))
        setOnClickListener { tap() }
    }
    private fun LinearLayout.put(v: View, height: Int = -2) =
        addView(v, LinearLayout.LayoutParams(-1, height).apply { setMargins(dp(3), dp(4), dp(3), dp(4)) })

    private fun page(id: Int, content: LinearLayout) {
        screen = id
        content.layoutDirection = View.LAYOUT_DIRECTION_RTL
        content.setBackgroundColor(Color.parseColor("#10231E"))
        content.fitsSystemWindows = true
        setContentView(content)
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    private fun home() {
        val c = column().apply { gravity = Gravity.CENTER }
        c.put(label("اختر عدد اللاعبين", 28f))
        listOf("لاعبان", "ثلاثة لاعبين", "أربعة لاعبين").forEachIndexed { i, t -> c.put(button(t) { setup(i + 2) }, dp(72)) }
        if (game != null) c.put(button("متابعة المباراة السابقة", "#8A6D1D") { board() })
        page(0, c)
    }

    private fun setup(count: Int) {
        val c = column().apply { gravity = Gravity.CENTER }
        val defaults = listOf("اللاعب الأول", "اللاعب الثاني", "اللاعب الثالث", "اللاعب الرابع")
        val fields = List(count) { i ->
            EditText(this).apply {
                setText(game?.names?.getOrNull(i) ?: defaults[i]); setSingleLine()
                setTextColor(Color.parseColor(tints[i])); c.put(this)
            }
        }
        c.put(button("ابدأ المباراة") {
            val names = fields.map { it.text.toString().trim() }
            if (names.any { it.isEmpty() || it.length > 20 }) toast("أدخل اسماً لكل لاعب (20 حرفاً كحد أقصى)")
            else {
                val g = Game(names)
                db.save(g, true); game = g; selected = 0; entry = ""; board()
            }
        })
        page(1, c)
    }

    private fun board() {
        val g = game ?: return home()
        selected = selected.coerceIn(g.names.indices)
        val c = column()
        c.put(button("مشاركة النتيجة") {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, g.summary())
            startActivity(Intent.createChooser(send, "مشاركة النتيجة"))
        })
        val cards = column()
        g.names.indices.chunked(if (g.names.size == 2) 1 else 2).forEach { group ->
            val r = row()
            group.forEach { i ->
                val card = column().apply {
                    gravity = Gravity.CENTER
                    background = shape(tints[i]).apply { if (i == selected) setStroke(dp(6), Color.WHITE) }
                    addView(label((if (i == selected) "◀ " else "") + g.names[i], 20f, Color.BLACK))
                    addView(label(g.score(i).toString(), 52f, Color.BLACK))
                    setOnClickListener { selected = i; board() }
                }
                r.addView(card, weighted())
            }
            cards.addView(r, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        c.addView(cards, LinearLayout.LayoutParams(-1, 0, 1f))

        val shown = label("${g.names[selected]}: ${entry.ifEmpty { "0" }}", 26f)
        c.put(shown)
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("مسح", "0", "السجل")).forEach { keys ->
            val r = row()
            keys.forEach { k ->
                r.addView(button(k, "#284239") {
                    if (k == "السجل") history()
                    else {
                        entry = if (k == "مسح") "" else (entry + k).take(6)
                        shown.text = "${g.names[selected]}: ${entry.ifEmpty { "0" }}"
                    }
                }, weighted())
            }
            r.layoutDirection = View.LAYOUT_DIRECTION_LTR
            c.addView(r, -1, dp(56))
        }
        val actions = row()
        actions.addView(button("+ إضافة", "#1D8A5F") { apply(false) }, weighted())
        actions.addView(button("− خصم", "#B3364F") { apply(true) }, weighted())
        c.addView(actions, -1, dp(62))
        val more = row()
        more.addView(button("تراجع", "#8A6D1D") { if (g.events.isNotEmpty()) change { it.remove(it.events.lastIndex) } }, weighted())
        more.addView(button("مباراة جديدة", "#44514D") { home() }, weighted())
        c.addView(more, -1, dp(56))
        page(2, c)
    }

    private fun apply(subtract: Boolean) = change { it.add(selected, entry, subtract, System.currentTimeMillis()) }

    private fun change(action: (Game) -> String?) {
        val g = game ?: return
        val next = Game(g.names, g.events.toMutableList())
        val error = action(next)
        if (error != null) return toast(error)
        db.save(next, false)
        game = next; entry = ""; board()
    }

    private fun history() {
        val g = game ?: return
        val list = column()
        list.put(label("اضغط على عملية لحذفها", 20f))
        for (i in g.events.indices.reversed()) {
            val e = g.events[i]
            val before = g.events.take(i).filter { it.player == e.player }.sumOf { it.delta }
            val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(e.at)
            val sign = if (e.delta > 0) "+" else ""
            list.put(button("${g.names[e.player]}: \u200E$sign${e.delta}  (من $before إلى ${before + e.delta})  $time", "#284239") {
                AlertDialog.Builder(this).setMessage("حذف هذه العملية؟")
                    .setPositiveButton("حذف") { _, _ -> change { it.remove(i) } }
                    .setNegativeButton("إلغاء", null).show()
            })
        }
        list.put(button("رجوع") { board() })
        val c = column()
        c.addView(ScrollView(this).apply { addView(list) }, -1, -1)
        page(3, c)
    }
}
