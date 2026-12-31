package com.example.dominoscore

data class Event(val player: Int, val delta: Int, val at: Long)

class Game(val names: List<String>, val events: MutableList<Event> = mutableListOf()) {
    fun score(p: Int) = events.filter { it.player == p }.sumOf { it.delta }

    /** تعيد رسالة الخطأ، أو null عند النجاح. */
    fun add(p: Int, input: String, subtract: Boolean, at: Long): String? {
        val v = input.toIntOrNull()
        if (v == null || v <= 0 || v > 999_999) return "أدخل رقماً صحيحاً أكبر من صفر"
        val delta = if (subtract) -v else v
        if (score(p).toLong() + delta !in 0L..999_999_999L) return "الرصيد خارج الحدود"
        events.add(Event(p, delta, at))
        return null
    }

    fun remove(index: Int): String? {
        val e = events.getOrNull(index) ?: return "لا توجد عملية"
        var total = 0
        for ((i, x) in events.withIndex()) {
            if (i == index || x.player != e.player) continue
            total += x.delta
            if (total < 0) return "الحذف يجعل الرصيد سالباً"
        }
        events.removeAt(index)
        return null
    }

    fun summary() = "نتائج مباراة الدومينو\n\n" +
        names.indices.joinToString("\n") { "${names[it]}: ${score(it)} نقطة" }
}
